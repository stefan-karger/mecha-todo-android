package stefankarger.mechatodo.ui

import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.cancellation.CancellationException
import stefankarger.mechatodo.MechaTodoApplication
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.AddResult
import stefankarger.mechatodo.data.CompletionResult
import stefankarger.mechatodo.data.DeleteResult
import stefankarger.mechatodo.data.RestoreResult
import stefankarger.mechatodo.data.Todo
import stefankarger.mechatodo.data.EditResult
import stefankarger.mechatodo.data.EraseResult
import stefankarger.mechatodo.data.HistoryLimits
import stefankarger.mechatodo.data.StartupResult
import stefankarger.mechatodo.data.TaskSnapshot
import stefankarger.mechatodo.data.TodoRepository
import stefankarger.mechatodo.data.TodoStatus
import stefankarger.mechatodo.domain.TodoText

sealed interface ScreenState {
    data object Opening : ScreenState
    data class Ready(val snapshot: TaskSnapshot) : ScreenState
    data class LocalDataProblem(val reason: ProblemReason) : ScreenState
    data object UnsupportedClock : ScreenState
}

/** Why the blocking LocalDataProblem screen shows (IDEA section 7 and R3). */
enum class ProblemReason {
    /** The stored data could not be opened or trusted. */
    OpenFailed,

    /** A read failed after opening. */
    LoadFailed,

    /** A read failed right after a change was saved: the change is kept. */
    LoadFailedAfterSave,

    /** The data needs a newer app version. */
    NewerVersion,

    /** Erasure committed, but reading the fresh dataset failed. */
    ErasedReloadFailed,

    /** Deleting or recreating an unreadable database did not finish. */
    ResetIncomplete,
}

/** The one open inline editor. [original] is the saved text when editing started. */
data class EditState(
    val id: String,
    val original: String,
    val value: TextFieldValue,
    @param:StringRes val error: Int? = null,
    val saving: Boolean = false,
    /** False for an editor restored after a restart: it must not open the keyboard by itself. */
    val focus: Boolean = true,
) {
    val changed: Boolean get() = value.text != original
}

/** An action that would leave a changed editor; the user chooses Save, Discard or Keep editing. */
sealed interface Interruption {
    data class OpenEditor(val id: String, val text: String) : Interruption
    data class SetCompleted(val id: String, val completed: Boolean) : Interruption
    data class Delete(val id: String) : Interruption
    data object Leave : Interruption
}

enum class InterruptionChoice { Save, Discard, KeepEditing }

/**
 * The one live Undo offer: the exact deleted record, its dataset session, its commit order and a
 * deadline on the monotonic elapsedRealtime clock. It lives in memory only (IDEA section 8).
 */
data class UndoOffer(val snapshot: Todo, val session: Long, val sequence: Long, val deadline: Long)

/** Asks the screen once to open a section and bring a restored editor into view. */
data class RevealRequest(val todoId: String, val status: TodoStatus)

/** One queued draft write. Writes from an older generation or dataset session are dropped. */
private data class DraftWrite(val todoId: String?, val text: String, val generation: Long, val session: Long)

/** The latest ordinary status message. A new one replaces the previous one; there is no queue. */
sealed interface Feedback {
    data class Message(@param:StringRes val text: Int) : Feedback
    data class Completed(val result: CompletionResult.Completed) : Feedback
}

/**
 * Screen state for the single task destination.
 *
 * [completionHoldMillis] is how long a changed row keeps its pending check before the committed
 * lists appear, 240 ms like Web V1, or 0 when system animations are off.
 */
class TodoViewModel(
    private val repository: TodoRepository,
    private val completionHoldMillis: () -> Long = { 0 },
    private val undoTimeoutMillis: () -> Long = { UNDO_BASE_MILLIS },
    private val elapsedRealtime: () -> Long = SystemClock::elapsedRealtime,
) : ViewModel() {
    private val _state = MutableStateFlow<ScreenState>(ScreenState.Opening)
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    /** Composer text including any IME composition, kept while the screen lives. */
    var composer by mutableStateOf(TextFieldValue(""))
        private set

    /** Validation or write error for the composer, shown until the text changes. */
    @get:StringRes
    var composerError by mutableStateOf<Int?>(null)
        private set

    var feedback by mutableStateOf<Feedback?>(null)
        private set

    /** True while an Add is being written; the composer is read-only meanwhile. */
    var adding by mutableStateOf(false)
        private set

    /** Rows with a completion write in flight, mapped to the checked state the user asked for. */
    var pendingChecks by mutableStateOf<Map<String, Boolean>>(emptyMap())
        private set

    var editing by mutableStateOf<EditState?>(null)
        private set

    var interruption by mutableStateOf<Interruption?>(null)
        private set

    var undoOffer by mutableStateOf<UndoOffer?>(null)
        private set

    /** Rows whose deletion is being written; they stay visible until the commit. */
    var deleting by mutableStateOf<Set<String>>(emptySet())
        private set

    private var undoExpiry: Job? = null

    /** A persistent, nonmodal warning that unfinished text may not survive a restart. */
    @get:StringRes
    var draftWarning by mutableStateOf<Int?>(null)
        private set

    var reveal by mutableStateOf<RevealRequest?>(null)
        private set

    // Draft writes are serialized with Add, Save, Cancel and Delete through one lock. Each slot
    // keeps only its latest pending value; a generation bump after a clearing operation makes
    // every older queued value obsolete, so cleared text can never come back (IDEA section 6).
    private val draftLock = Mutex()
    private val composerDraft = MutableStateFlow<DraftWrite?>(null)
    private val editDraft = MutableStateFlow<DraftWrite?>(null)
    private var composerGeneration = 0L
    private var editGeneration = 0L
    private var composerDraftFailed = false
    private var editDraftFailed = false
    private var draftClearFailed = false

    private var standbyOpen = false
    private var completedOpen = false
    private var standbyVisible = HistoryLimits.PAGE
    private var completedVisible = HistoryLimits.PAGE
    private val historyLimits = MutableStateFlow(HistoryLimits(0, 0))

    private var snapshotJob: Job? = null
    private var draftWriters: Job? = null

    /** True between a committed change and the next snapshot, so a failed read can say it was saved. */
    private var committedSinceSnapshot = false
    private var readRetried = false
    private var erasedPendingReload = false

    var erasing by mutableStateOf(false)
        private set

    /** Increases after every committed erasure, so the screen can reset its disclosures. */
    var eraseCount by mutableIntStateOf(0)
        private set
    private val dayChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private var holds = 0
    private var heldSnapshot: TaskSnapshot? = null

    init {
        open()
    }

    /** Collapsed history is not queried; an opened section shows its visible prefix. */
    fun setHistoryOpen(standby: Boolean, completed: Boolean) {
        standbyOpen = standby
        completedOpen = completed
        updateHistoryLimits()
    }

    /** "Show 20 more": the next 20 oldest Standby tasks. */
    fun showMoreStandby() {
        standbyVisible += HistoryLimits.PAGE
        updateHistoryLimits()
    }

    /** "Show 20 older": the next 20 older Completed tasks. */
    fun showMoreCompleted() {
        completedVisible += HistoryLimits.PAGE
        updateHistoryLimits()
    }

    private fun updateHistoryLimits() {
        historyLimits.value = HistoryLimits(
            standby = if (standbyOpen) standbyVisible else 0,
            completed = if (completedOpen) completedVisible else 0,
        )
    }

    /** Recomputes the daily indicators, for example on foreground entry, a clock change or midnight. */
    fun refreshDay() {
        dayChanges.tryEmit(Unit)
    }

    /**
     * After a failed read, Retry first reads again on the open connection; if that fails too, or
     * the data could not be opened at all, it follows the full startup path, which drops Undo.
     */
    fun retry() {
        val current = _state.value
        val readFailure = current is ScreenState.LocalDataProblem &&
            (current.reason == ProblemReason.LoadFailed || current.reason == ProblemReason.LoadFailedAfterSave)
        if (readFailure && repository.isOpen && !readRetried) {
            readRetried = true
            collectSnapshots()
            return
        }
        readRetried = false
        clearUndo()
        repository.close()
        open()
    }

    /**
     * Confirmed erasure of every task, award, progression value and both drafts. Draft writes wait
     * while it runs. On success every editor, draft, Undo offer and queued write of the old dataset
     * is dropped; a rollback keeps tasks and typed text (IDEA section 7).
     */
    fun eraseLocalData() {
        if (erasing) return
        erasing = true
        viewModelScope.launch {
            val result = draftLock.withLock { repository.eraseLocalData() }
            erasing = false
            when (result) {
                EraseResult.Erased -> {
                    resetAfterErase()
                    feedback = Feedback.Message(R.string.feedback_erased)
                    erasedPendingReload = true
                    open()
                }
                EraseResult.RolledBack -> feedback = Feedback.Message(R.string.erase_rolled_back)
                EraseResult.Incomplete -> _state.value = ScreenState.LocalDataProblem(ProblemReason.ResetIncomplete)
                EraseResult.UnsupportedClock -> feedback = Feedback.Message(R.string.unsupported_clock)
            }
        }
    }

    private fun resetAfterErase() {
        snapshotJob?.cancel()
        clearUndo()
        composer = TextFieldValue("")
        composerError = null
        composerGeneration++
        editing = null
        editGeneration++
        interruption = null
        reveal = null
        pendingChecks = emptyMap()
        composerDraftFailed = false
        editDraftFailed = false
        draftClearFailed = false
        updateDraftWarning()
        standbyVisible = HistoryLimits.PAGE
        completedVisible = HistoryLimits.PAGE
        eraseCount++
    }

    /**
     * Deletes a task at once and offers Undo. A changed editor on the same task asks first. Only
     * the newest successful deletion in commit order offers Undo; a failed deletion keeps the
     * existing offer.
     */
    fun deleteTask(id: String) {
        if (id in deleting || id in pendingChecks) return
        val current = editing
        if (current?.id == id) {
            if (current.changed) {
                interruption = Interruption.Delete(id)
                return
            }
            discardEditor()
        }
        deleting = deleting + id
        viewModelScope.launch {
            val result = repository.deleteTodo(id)
            deleting = deleting - id
            feedback = when (result) {
                is DeleteResult.Deleted -> {
                    committedSinceSnapshot = true
                    offerUndo(result)
                    Feedback.Message(if (result.hadAward) R.string.feedback_deleted_retained else R.string.feedback_deleted)
                }
                DeleteResult.Conflict -> Feedback.Message(R.string.list_changed)
                DeleteResult.UnsupportedClock -> Feedback.Message(R.string.unsupported_clock)
                DeleteResult.WriteFailed -> Feedback.Message(R.string.write_failed)
            }
        }
    }

    /**
     * Restores the offered deletion. A tap before the deadline stays eligible while waiting for
     * the database; the offer is consumed first, so a failed Undo is not offered again.
     */
    fun undo() {
        val offer = undoOffer ?: return
        clearUndo()
        if (elapsedRealtime() >= offer.deadline) return
        viewModelScope.launch {
            feedback = when (repository.restoreTodo(offer.snapshot, offer.session)) {
                RestoreResult.Restored -> {
                    committedSinceSnapshot = true
                    Feedback.Message(R.string.feedback_restored)
                }
                RestoreResult.Conflict -> Feedback.Message(R.string.list_changed)
                RestoreResult.WriteFailed -> Feedback.Message(R.string.write_failed)
            }
        }
    }

    /** Drops an expired offer, for example when the app returns from the background. */
    fun checkUndoExpiry() {
        val offer = undoOffer ?: return
        if (elapsedRealtime() >= offer.deadline) clearUndo()
    }

    private fun offerUndo(result: DeleteResult.Deleted) {
        val existing = undoOffer
        if (existing != null && existing.sequence > result.commitSequence) return
        val offer = UndoOffer(result.snapshot, result.session, result.commitSequence, elapsedRealtime() + undoTimeoutMillis())
        undoOffer = offer
        undoExpiry?.cancel()
        undoExpiry = viewModelScope.launch {
            delay(offer.deadline - elapsedRealtime())
            if (undoOffer == offer) undoOffer = null
        }
    }

    private fun clearUndo() {
        undoExpiry?.cancel()
        undoOffer = null
    }

    fun onComposerChange(value: TextFieldValue) {
        if (value.text != composer.text) {
            composerError = null
            composerDraft.value = DraftWrite(null, value.text, composerGeneration, repository.session)
        }
        composer = value
    }

    /** Tries to store the latest unfinished text when the app leaves the foreground. */
    fun flushDrafts() {
        viewModelScope.launch {
            composerDraft.value?.let { writeComposerDraft(it) }
            editDraft.value?.let { writeEditDraft(it) }
        }
    }

    fun consumeReveal() {
        reveal = null
    }

    private suspend fun writeComposerDraft(write: DraftWrite) = draftLock.withLock {
        if (write.generation != composerGeneration || write.session != repository.session) return@withLock
        composerDraftFailed = !attempt { repository.writeComposerDraft(write.text) }
        updateDraftWarning()
    }

    private suspend fun writeEditDraft(write: DraftWrite) = draftLock.withLock {
        if (write.generation != editGeneration || write.session != repository.session) return@withLock
        editDraftFailed = !attempt { repository.writeEditDraft(write.todoId!!, write.text) }
        updateDraftWarning()
    }

    /** Closes the editor without saving and clears its stored draft; a failed clear only warns (Q29). */
    private fun discardEditor() {
        editing = null
        editGeneration++
        editDraftFailed = false
        viewModelScope.launch {
            draftLock.withLock { draftClearFailed = !attempt { repository.clearEditDraft() } }
            updateDraftWarning()
        }
    }

    private fun updateDraftWarning() {
        draftWarning = when {
            draftClearFailed -> R.string.draft_clear_failed
            composerDraftFailed || editDraftFailed -> R.string.draft_save_failed
            else -> null
        }
    }

    private suspend fun attempt(write: suspend () -> Unit): Boolean = try {
        write()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        false
    }

    private fun startDraftWriters(): Job = viewModelScope.launch {
        launch {
            composerDraft.filterNotNull().conflate().collect {
                writeComposerDraft(it)
                delay(DRAFT_WRITE_INTERVAL_MILLIS)
            }
        }
        launch {
            editDraft.filterNotNull().conflate().collect {
                writeEditDraft(it)
                delay(DRAFT_WRITE_INTERVAL_MILLIS)
            }
        }
    }

    /**
     * Restores the last stored drafts after the data is trusted. A restored edit uses the task's
     * current state, opens its section with enough history and does not open the keyboard.
     */
    private suspend fun restoreDrafts() {
        val drafts = try {
            repository.loadDrafts()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return
        }
        drafts.composer?.let { if (composer.text.isEmpty()) composer = TextFieldValue(it, TextRange(it.length)) }
        val restored = drafts.edit ?: return
        if (editing != null) return
        val todo = restored.todo
        editing = EditState(todo.id, todo.text, TextFieldValue(restored.rawText, TextRange(restored.rawText.length)), focus = false)
        val needed = (restored.position / HistoryLimits.PAGE + 1) * HistoryLimits.PAGE
        when (todo.status) {
            TodoStatus.Standby -> standbyVisible = maxOf(standbyVisible, needed)
            TodoStatus.Completed -> completedVisible = maxOf(completedVisible, needed)
            TodoStatus.Active -> Unit
        }
        reveal = RevealRequest(todo.id, todo.status)
    }

    /** Adds the composer text. [onAdded] runs after a committed Add, for example to hide the keyboard. */
    fun add(onAdded: () -> Unit = {}) {
        if (adding) return
        adding = true
        viewModelScope.launch {
            val result = draftLock.withLock {
                repository.addTodo(composer.text).also {
                    if (it is AddResult.Added) {
                        composerGeneration++
                        composerDraftFailed = false
                    }
                }
            }
            updateDraftWarning()
            adding = false
            when (result) {
                is AddResult.Added -> {
                    committedSinceSnapshot = true
                    composer = TextFieldValue("")
                    feedback = Feedback.Message(
                        if (result.status == TodoStatus.Standby) R.string.feedback_added_standby else R.string.feedback_added,
                    )
                    onAdded()
                }
                is AddResult.Invalid -> composerError = when (result.reason) {
                    TodoText.Reason.Empty -> R.string.error_empty
                    TodoText.Reason.TooLong -> R.string.error_too_long
                }
                AddResult.UnsupportedClock -> composerError = R.string.unsupported_clock
                AddResult.LimitReached -> composerError = R.string.limit_reached
                AddResult.WriteFailed -> composerError = R.string.write_failed
            }
        }
    }

    /** Opens the inline editor for a task. A changed editor elsewhere asks first (IDEA section 9). */
    fun startEdit(id: String, text: String) {
        val current = editing
        if (current?.id == id) return
        if (current != null && current.changed) {
            interruption = Interruption.OpenEditor(id, text)
            return
        }
        if (current != null) discardEditor()
        editing = EditState(id, text, TextFieldValue(text, TextRange(text.length)))
    }

    fun onEditChange(value: TextFieldValue) {
        val current = editing ?: return
        if (value.text != current.value.text) {
            editDraft.value = DraftWrite(current.id, value.text, editGeneration, repository.session)
        }
        editing = current.copy(value = value, error = if (value.text != current.value.text) null else current.error)
    }

    /** Explicit Cancel or Escape discards without asking. */
    fun cancelEdit() {
        if (editing != null) discardEditor()
    }

    /** Back: a changed editor asks first; an unchanged one simply closes. */
    fun back() {
        val current = editing ?: return
        if (current.changed) interruption = Interruption.Leave else discardEditor()
    }

    /**
     * Saves the open editor. [then] runs only after a successful save; a failed validation or
     * write keeps the editor with its input and error and drops [then].
     */
    fun saveEdit(then: () -> Unit = {}) {
        val current = editing ?: return
        if (current.saving) return
        if (!current.changed) {
            discardEditor()
            then()
            return
        }
        editing = current.copy(saving = true)
        viewModelScope.launch {
            val result = draftLock.withLock {
                repository.editTodo(current.id, current.value.text).also {
                    if (it == EditResult.Saved) {
                        editGeneration++
                        editDraftFailed = false
                    }
                }
            }
            updateDraftWarning()
            val latest = editing
            when (result) {
                EditResult.Saved -> {
                    committedSinceSnapshot = true
                    if (latest?.id == current.id) editing = null
                    then()
                }
                is EditResult.Invalid -> if (latest?.id == current.id) {
                    editing = latest.copy(saving = false, error = when (result.reason) {
                        TodoText.Reason.Empty -> R.string.error_empty
                        TodoText.Reason.TooLong -> R.string.error_too_long
                    })
                }
                EditResult.Conflict -> {
                    if (latest?.id == current.id) editing = null
                    feedback = Feedback.Message(R.string.list_changed)
                }
                EditResult.UnsupportedClock -> if (latest?.id == current.id) {
                    editing = latest.copy(saving = false, error = R.string.unsupported_clock)
                }
                EditResult.WriteFailed -> if (latest?.id == current.id) {
                    editing = latest.copy(saving = false, error = R.string.write_failed)
                }
            }
        }
    }

    fun resolveInterruption(choice: InterruptionChoice) {
        val action = interruption ?: return
        interruption = null
        when (choice) {
            InterruptionChoice.KeepEditing -> Unit
            InterruptionChoice.Discard -> {
                discardEditor()
                continueWith(action)
            }
            InterruptionChoice.Save -> saveEdit { continueWith(action) }
        }
    }

    private fun continueWith(action: Interruption) {
        when (action) {
            is Interruption.OpenEditor -> startEdit(action.id, action.text)
            is Interruption.SetCompleted -> setCompleted(action.id, action.completed)
            is Interruption.Delete -> deleteTask(action.id)
            Interruption.Leave -> Unit
        }
    }

    /**
     * Requests the desired completion state. The row shows the requested check at once; XP, counts
     * and promotions appear only after the commit (IDEA section 9).
     */
    fun setCompleted(id: String, completed: Boolean) {
        if (id in pendingChecks) return
        val current = editing
        if (current?.id == id) {
            if (current.changed) {
                interruption = Interruption.SetCompleted(id, completed)
                return
            }
            discardEditor()
        }
        pendingChecks = pendingChecks + (id to completed)
        holds++
        viewModelScope.launch {
            val result = repository.setTodoCompleted(id, completed)
            val changed = (result is CompletionResult.Completed && result.changed) ||
                (result is CompletionResult.Reopened && result.changed)
            if (changed) {
                committedSinceSnapshot = true
                delay(completionHoldMillis())
            }
            pendingChecks = pendingChecks - id
            releaseHold()
            feedback = when (result) {
                is CompletionResult.Completed -> Feedback.Completed(result)
                is CompletionResult.Reopened -> Feedback.Message(R.string.feedback_reopened)
                CompletionResult.Conflict -> Feedback.Message(R.string.list_changed)
                CompletionResult.UnsupportedClock -> Feedback.Message(R.string.unsupported_clock)
                CompletionResult.LimitReached -> Feedback.Message(R.string.limit_reached)
                CompletionResult.WriteFailed -> Feedback.Message(R.string.write_failed)
            }
        }
    }

    private fun releaseHold() {
        holds--
        if (holds == 0) {
            heldSnapshot?.let { _state.value = ScreenState.Ready(it) }
            heldSnapshot = null
        }
    }

    private fun open() {
        snapshotJob?.cancel()
        _state.value = ScreenState.Opening
        snapshotJob = viewModelScope.launch {
            when (repository.open()) {
                StartupResult.Ready -> {
                    restoreDrafts()
                    updateHistoryLimits()
                    draftWriters?.cancel()
                    draftWriters = startDraftWriters()
                    collectSnapshotsInCurrentJob()
                }
                StartupResult.LocalDataProblem -> _state.value = ScreenState.LocalDataProblem(
                    if (erasedPendingReload) ProblemReason.ErasedReloadFailed else ProblemReason.OpenFailed,
                )
                StartupResult.NewerVersion -> _state.value = ScreenState.LocalDataProblem(ProblemReason.NewerVersion)
                StartupResult.UnsupportedClock -> _state.value = ScreenState.UnsupportedClock
            }
        }
    }

    private fun collectSnapshots() {
        snapshotJob?.cancel()
        snapshotJob = viewModelScope.launch { collectSnapshotsInCurrentJob() }
    }

    /** One committed screen value per change; a failed read replaces the stale list with the problem screen (R3). */
    private suspend fun collectSnapshotsInCurrentJob() {
        repository.snapshots(dayChanges, historyLimits)
            .catch {
                _state.value = ScreenState.LocalDataProblem(
                    when {
                        erasedPendingReload -> ProblemReason.ErasedReloadFailed
                        committedSinceSnapshot -> ProblemReason.LoadFailedAfterSave
                        else -> ProblemReason.LoadFailed
                    },
                )
            }
            .collect { snapshot ->
                committedSinceSnapshot = false
                erasedPendingReload = false
                readRetried = false
                if (holds > 0) heldSnapshot = snapshot else _state.value = ScreenState.Ready(snapshot)
            }
    }

    companion object {
        private const val COMPLETION_HOLD_MILLIS = 240L
        private const val DRAFT_WRITE_INTERVAL_MILLIS = 300L
        const val UNDO_BASE_MILLIS = 5_000L

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as MechaTodoApplication
                val accessibility = app.getSystemService(AccessibilityManager::class.java)
                TodoViewModel(
                    repository = app.repository,
                    completionHoldMillis = {
                        val scale = Settings.Global.getFloat(
                            app.contentResolver,
                            Settings.Global.ANIMATOR_DURATION_SCALE,
                            1f,
                        )
                        if (scale == 0f) 0 else COMPLETION_HOLD_MILLIS
                    },
                    // The 5-second Undo window grows when the user asked for more time to act (Q3).
                    undoTimeoutMillis = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            accessibility.getRecommendedTimeoutMillis(
                                UNDO_BASE_MILLIS.toInt(),
                                AccessibilityManager.FLAG_CONTENT_TEXT or AccessibilityManager.FLAG_CONTENT_CONTROLS,
                            ).toLong()
                        } else {
                            UNDO_BASE_MILLIS
                        }
                    },
                )
            }
        }
    }
}
