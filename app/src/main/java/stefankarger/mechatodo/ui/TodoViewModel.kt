package stefankarger.mechatodo.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import stefankarger.mechatodo.MechaTodoApplication
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.AddResult
import stefankarger.mechatodo.data.StartupResult
import stefankarger.mechatodo.data.TaskSnapshot
import stefankarger.mechatodo.data.TodoRepository
import stefankarger.mechatodo.data.TodoStatus
import stefankarger.mechatodo.domain.TodoText

sealed interface ScreenState {
    data object Opening : ScreenState
    data class Ready(val snapshot: TaskSnapshot) : ScreenState
    data object LocalDataProblem : ScreenState
    data object UnsupportedClock : ScreenState
}

class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    private val _state = MutableStateFlow<ScreenState>(ScreenState.Opening)
    val state: StateFlow<ScreenState> = _state.asStateFlow()

    /** Composer text including any IME composition, kept while the screen lives. */
    var composer by mutableStateOf(TextFieldValue(""))
        private set

    /** Validation or write error for the composer, shown until the text changes. */
    @get:StringRes
    var composerError by mutableStateOf<Int?>(null)
        private set

    /** The latest ordinary status message. A new one replaces the previous one. */
    @get:StringRes
    var feedback by mutableStateOf<Int?>(null)
        private set

    /** True while an Add is being written; the composer is read-only meanwhile. */
    var adding by mutableStateOf(false)
        private set

    private var snapshotJob: Job? = null

    init {
        open()
    }

    fun retry() {
        repository.close()
        open()
    }

    fun onComposerChange(value: TextFieldValue) {
        if (value.text != composer.text) composerError = null
        composer = value
    }

    /** Adds the composer text. [onAdded] runs after a committed Add, for example to hide the keyboard. */
    fun add(onAdded: () -> Unit = {}) {
        if (adding) return
        adding = true
        viewModelScope.launch {
            val result = repository.addTodo(composer.text)
            adding = false
            when (result) {
                is AddResult.Added -> {
                    composer = TextFieldValue("")
                    feedback = if (result.status == TodoStatus.Standby) {
                        R.string.feedback_added_standby
                    } else {
                        R.string.feedback_added
                    }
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

    private fun open() {
        snapshotJob?.cancel()
        _state.value = ScreenState.Opening
        snapshotJob = viewModelScope.launch {
            when (repository.open()) {
                StartupResult.Ready -> repository.snapshots()
                    .catch { _state.value = ScreenState.LocalDataProblem }
                    .collect { _state.value = ScreenState.Ready(it) }
                StartupResult.LocalDataProblem -> _state.value = ScreenState.LocalDataProblem
                StartupResult.UnsupportedClock -> _state.value = ScreenState.UnsupportedClock
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                TodoViewModel((this[APPLICATION_KEY] as MechaTodoApplication).repository)
            }
        }
    }
}
