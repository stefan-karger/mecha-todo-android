package stefankarger.mechatodo.data

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.withContext
import stefankarger.mechatodo.domain.DailyIndicators
import stefankarger.mechatodo.domain.MAX_SUPPORTED_INTEGER
import stefankarger.mechatodo.domain.dailyIndicators
import stefankarger.mechatodo.domain.Progression
import stefankarger.mechatodo.domain.RewardRulesV1
import stefankarger.mechatodo.domain.calculateAward
import stefankarger.mechatodo.domain.dayKey
import stefankarger.mechatodo.domain.levelForTotalXp
import stefankarger.mechatodo.domain.progressionForTotalXp
import stefankarger.mechatodo.domain.yesterdayKey
import stefankarger.mechatodo.domain.TodoText
import stefankarger.mechatodo.domain.activeCapacity
import stefankarger.mechatodo.domain.isSupportedClock
import stefankarger.mechatodo.domain.isSupportedInteger
import stefankarger.mechatodo.domain.normalizeTodoText
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException

enum class StartupResult { Ready, LocalDataProblem, UnsupportedClock, NewerVersion }

/** Outcome of confirmed erasure (IDEA section 7, Confirmed erasure). */
enum class EraseResult {
    /** All local data is gone and a fresh dataset is open. */
    Erased,

    /** The healthy-database transaction rolled back; every task and award is unchanged. */
    RolledBack,

    /** Deleting or recreating an unreadable file did not finish. */
    Incomplete,

    /** The device clock is unsupported, so nothing was deleted. */
    UnsupportedClock,
}

/**
 * How many history rows each section shows. 0 means the section is collapsed and not queried
 * (IDEA section 6, Committed reads and pagination).
 */
data class HistoryLimits(val standby: Int, val completed: Int) {
    companion object {
        const val PAGE = 20
        val Default = HistoryLimits(PAGE, PAGE)
    }
}

/** One consistent read of everything the task screen shows. History lists are visible prefixes. */
data class TaskSnapshot(
    val active: List<Todo>,
    val standby: List<Todo>,
    val standbyCount: Int,
    val completed: List<Todo>,
    val completedCount: Int,
    val progression: Progression,
    /** Today's LINK and COMBO display, or null when the device clock is unsupported. */
    val daily: DailyIndicators?,
) {
    val activeCapacity: Int get() = activeCapacity(progression.level)
    val hasMoreStandby: Boolean get() = standbyCount > standby.size
    val hasMoreCompleted: Boolean get() = completedCount > completed.size
}

sealed interface AddResult {
    data class Added(val status: TodoStatus) : AddResult
    data class Invalid(val reason: TodoText.Reason) : AddResult
    data object UnsupportedClock : AddResult
    data object LimitReached : AddResult
    data object WriteFailed : AddResult
}

sealed interface EditResult {
    data object Saved : EditResult
    data class Invalid(val reason: TodoText.Reason) : EditResult
    data object Conflict : EditResult
    data object UnsupportedClock : EditResult
    data object WriteFailed : EditResult
}

sealed interface DeleteResult {
    /**
     * The task was deleted. [snapshot] is the exact record for Undo; [commitSequence] orders
     * deletions by commit so only the newest one offers Undo (IDEA section 8).
     */
    data class Deleted(
        val snapshot: Todo,
        val hadAward: Boolean,
        val promoted: Int,
        val session: Long,
        val commitSequence: Long,
    ) : DeleteResult

    data object Conflict : DeleteResult
    data object UnsupportedClock : DeleteResult
    data object WriteFailed : DeleteResult
}

enum class RestoreResult { Restored, Conflict, WriteFailed }

/** Drafts restored at startup. A malformed or orphaned row is treated as absent (R1). */
data class Drafts(val composer: String?, val edit: RestoredEdit?)

/** An unfinished edit whose task still exists, with the task's current state. */
data class RestoredEdit(val todo: Todo, val rawText: String, val position: Int)

sealed interface CompletionResult {
    /**
     * The task is Completed. [award] is the new award of a first completion, or null when the task
     * was already credited. Progression values come from the committing transaction.
     */
    data class Completed(
        val award: CompletionAward?,
        val changed: Boolean,
        val before: Progression,
        val after: Progression,
        val promoted: Int,
    ) : CompletionResult

    data class Reopened(val changed: Boolean) : CompletionResult
    data object Conflict : CompletionResult
    data object UnsupportedClock : CompletionResult
    data object LimitReached : CompletionResult
    data object WriteFailed : CompletionResult
}

/**
 * Owns the app's single database and every rule that spans its tables.
 *
 * Opening never deletes, repairs or recreates an existing file: anything it cannot trust becomes a
 * [StartupResult.LocalDataProblem] and the file stays as it was (IDEA section 7).
 */
class TodoRepository(
    private val context: Context,
    val databaseFile: File,
    private val clock: Clock,
    private val zone: () -> ZoneId,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {
    private var database: MechaTodoDatabase? = null
    private val commitSequence = AtomicLong()

    /**
     * Identity of the open dataset. It changes on every open and close, so an Undo snapshot from
     * before a reopen or reset can never be restored into a different dataset session.
     */
    @Volatile
    var session: Long = 0
        private set

    /** Opens and validates the database. Returns at once when it is already open and trusted. */
    suspend fun open(): StartupResult = withContext(Dispatchers.IO) {
        if (database != null) return@withContext StartupResult.Ready
        val fileExisted = databaseFile.exists()
        if (fileExisted && !hasSqliteHeader(databaseFile)) {
            return@withContext problem("not an SQLite file")
        }
        if (fileExisted && schemaVersion(databaseFile) > MECHA_TODO_SCHEMA_VERSION) {
            return@withContext StartupResult.NewerVersion
        }
        val createdAt = clock.millis()
        if (!fileExisted && !isSupportedClock(createdAt, zone())) {
            return@withContext StartupResult.UnsupportedClock
        }
        val db = Room.databaseBuilder(context, MechaTodoDatabase::class.java, databaseFile.path)
            .openHelperFactory(PreservingOpenHelperFactory(fileExisted))
            .addCallback(insertMetadataOnCreate(createdAt))
            .build()
        try {
            val sqlite = db.openHelper.writableDatabase
            sqlite.beginTransaction()
            try {
                validateAuthoritativeData(sqlite)
                sqlite.setTransactionSuccessful()
            } finally {
                sqlite.endTransaction()
            }
            database = db
            session++
            StartupResult.Ready
        } catch (e: CancellationException) {
            db.close()
            throw e
        } catch (e: NewerDataException) {
            db.close()
            StartupResult.NewerVersion
        } catch (e: Exception) {
            db.close()
            problem(e.message?.takeIf { e is UntrustedDataException } ?: e::class.java.simpleName)
        }
    }

    val isOpen: Boolean get() = database != null

    /**
     * Confirmed erasure. A trusted database is reset in one transaction; an unreadable one is
     * closed and exactly its file and SQLite sidecars are deleted before a fresh one is created.
     * The clock is checked first, so nothing is deleted when fresh metadata could not be written.
     * Either way a new dataset session starts, which invalidates Undo and queued draft writes.
     */
    suspend fun eraseLocalData(): EraseResult = withContext(Dispatchers.IO) {
        val now = clock.millis()
        if (!isSupportedClock(now, zone())) return@withContext EraseResult.UnsupportedClock
        val db = database
        if (db != null) {
            try {
                db.withTransaction {
                    val dao = db.todoDao()
                    dao.deleteAllTodos()
                    dao.deleteAllAwards()
                    dao.clearComposerDraft()
                    dao.clearEditDraft()
                    dao.deleteMeta()
                    dao.insertMeta(AppMeta(0, now, RewardRulesV1.VERSION, 0, 0))
                }
                session++
                EraseResult.Erased
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Erase rolled back: ${e::class.java.simpleName}")
                EraseResult.RolledBack
            }
        } else {
            close()
            val deleted = DATABASE_FILE_SUFFIXES.all { suffix ->
                val file = File(databaseFile.path + suffix)
                !file.exists() || file.delete()
            }
            if (deleted && open() == StartupResult.Ready) EraseResult.Erased else EraseResult.Incomplete
        }
    }

    /** Closes the database so the next [open] reads the file again, for example on Retry. */
    fun close() {
        database?.close()
        database = null
        session++
    }

    /**
     * Emits a consistent snapshot of the task lists now, after every change to them, and whenever
     * [dayChanges] emits, so the daily indicators follow the current calendar day.
     */
    fun snapshots(
        dayChanges: Flow<Unit> = emptyFlow(),
        limits: Flow<HistoryLimits> = flowOf(HistoryLimits.Default),
    ): Flow<TaskSnapshot> {
        val db = requireDatabase()
        val tableChanges = db.invalidationTracker.createFlow("todos", "app_meta", "completion_awards").map { }
        return combine(merge(tableChanges, dayChanges), limits) { _, limits -> limits }.conflate().map { limits ->
            db.withTransaction {
                val dao = db.todoDao()
                TaskSnapshot(
                    active = dao.openTodos(TodoStatus.Active),
                    standby = if (limits.standby > 0) dao.openTodos(TodoStatus.Standby, limits.standby) else emptyList(),
                    standbyCount = dao.count(TodoStatus.Standby),
                    completed = if (limits.completed > 0) dao.completedTodos(limits.completed) else emptyList(),
                    completedCount = dao.count(TodoStatus.Completed),
                    progression = progressionForTotalXp(lifetimeXp(dao)),
                    daily = readDailyIndicators(dao),
                )
            }
        }
    }

    /** Uses the current calendar, not a date captured at startup (IDEA section 4). */
    private suspend fun readDailyIndicators(dao: TodoDao): DailyIndicators? {
        val now = clock.millis()
        val zoneId = zone()
        if (!isSupportedClock(now, zoneId)) return null
        val today = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        val key = dayKey(today)
        return dailyIndicators(
            todayMaxOrdinal = dao.maxOrdinal(key) ?: 0,
            todayHasLinkAward = dao.hasLinkAwardOn(key),
            yesterdayHasAward = dao.hasAwardOn(yesterdayKey(today)),
        )
    }

    /** Adds a task to Active while Active is below capacity, otherwise to Standby (IDEA section 6, Add). */
    suspend fun addTodo(rawText: String): AddResult {
        val text = normalizeTodoText(rawText)
        if (text is TodoText.Invalid) return AddResult.Invalid(text.reason)
        val db = requireDatabase()
        return try {
            db.withTransaction {
                val dao = db.todoDao()
                val now = clock.millis()
                if (!isSupportedClock(now, zone())) return@withTransaction AddResult.UnsupportedClock
                val order = dao.meta().nextCreationOrder
                if (order >= MAX_SUPPORTED_INTEGER) return@withTransaction AddResult.LimitReached
                val capacity = activeCapacity(levelForTotalXp(lifetimeXp(dao)))
                val status = if (dao.count(TodoStatus.Active) < capacity) {
                    TodoStatus.Active
                } else {
                    TodoStatus.Standby
                }
                dao.insert(
                    Todo(
                        id = newId(),
                        text = text.value,
                        status = status,
                        creationOrder = order,
                        completionOrder = null,
                        createdAt = now,
                        updatedAt = now,
                        completedAt = null,
                    ),
                )
                dao.setNextCreationOrder(order + 1)
                dao.clearComposerDraft()
                AddResult.Added(status)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Add failed: ${e::class.java.simpleName}")
            AddResult.WriteFailed
        }
    }

    /**
     * Saves new text for an existing task. Only the text and the clamped update time change; the
     * last successful write wins. A missing task is a conflict and is never recreated (IDEA section 6).
     */
    suspend fun editTodo(id: String, rawText: String): EditResult {
        val text = normalizeTodoText(rawText)
        if (text is TodoText.Invalid) return EditResult.Invalid(text.reason)
        val db = requireDatabase()
        return try {
            db.withTransaction {
                val dao = db.todoDao()
                val todo = dao.todo(id) ?: return@withTransaction EditResult.Conflict
                val now = clock.millis()
                if (!isSupportedClock(now, zone())) return@withTransaction EditResult.UnsupportedClock
                dao.update(todo.copy(text = text.value, updatedAt = clampedUpdate(todo, now)))
                dao.clearEditDraftFor(id)
                EditResult.Saved
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Edit failed: ${e::class.java.simpleName}")
            EditResult.WriteFailed
        }
    }

    /**
     * Sets the desired completion state (IDEA section 6). A first completion inserts the one
     * immutable award; completing again or reopening never changes it. Every changed completion
     * promotes the oldest Standby tasks into free Active slots, using the level after the award.
     */
    suspend fun setTodoCompleted(id: String, completed: Boolean): CompletionResult {
        val db = requireDatabase()
        return try {
            db.withTransaction {
                val dao = db.todoDao()
                val todo = dao.todo(id) ?: return@withTransaction CompletionResult.Conflict
                val existingAward = dao.award(id)
                if (!completed) {
                    if (todo.status != TodoStatus.Completed) return@withTransaction CompletionResult.Reopened(false)
                    if (existingAward == null) return@withTransaction CompletionResult.Conflict
                    val now = clock.millis()
                    if (!isSupportedClock(now, zone())) return@withTransaction CompletionResult.UnsupportedClock
                    dao.update(
                        todo.copy(
                            status = TodoStatus.Active,
                            completionOrder = null,
                            completedAt = null,
                            updatedAt = clampedUpdate(todo, now),
                        ),
                    )
                    return@withTransaction CompletionResult.Reopened(true)
                }

                val before = progressionForTotalXp(lifetimeXp(dao))
                if (todo.status == TodoStatus.Completed) {
                    if (existingAward == null) return@withTransaction CompletionResult.Conflict
                    return@withTransaction CompletionResult.Completed(null, false, before, before, 0)
                }

                // Sample time and zone only now, after waiting for the writer (IDEA section 4).
                val now = clock.millis()
                val zoneId = zone()
                if (!isSupportedClock(now, zoneId)) return@withTransaction CompletionResult.UnsupportedClock
                val completionOrder = dao.meta().nextCompletionOrder
                if (completionOrder >= MAX_SUPPORTED_INTEGER) return@withTransaction CompletionResult.LimitReached

                val award = if (existingAward == null) {
                    val date = Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
                    val key = dayKey(date)
                    val values = calculateAward(dao.maxOrdinal(key) ?: 0, dao.hasAwardOn(yesterdayKey(date)))
                    if (values.dailyOrdinal > MAX_SUPPORTED_INTEGER ||
                        before.lifetimeXp > MAX_SUPPORTED_INTEGER - values.totalXp
                    ) {
                        return@withTransaction CompletionResult.LimitReached
                    }
                    CompletionAward(
                        todoId = id,
                        awardedAt = now,
                        dayKey = key,
                        dailyOrdinal = values.dailyOrdinal,
                        baseXp = values.baseXp,
                        linkBonus = values.linkBonus,
                        comboBonus = values.comboBonus,
                        totalXp = values.totalXp,
                        rulesVersion = RewardRulesV1.VERSION,
                    ).also { dao.insertAward(it) }
                } else {
                    null
                }

                dao.update(
                    todo.copy(
                        status = TodoStatus.Completed,
                        completionOrder = completionOrder,
                        completedAt = now,
                        updatedAt = clampedUpdate(todo, now),
                    ),
                )
                dao.setNextCompletionOrder(completionOrder + 1)
                val after = progressionForTotalXp(before.lifetimeXp + (award?.totalXp ?: 0))
                val promoted = promoteOldestStandby(dao, activeCapacity(after.level), now)
                CompletionResult.Completed(award, true, before, after, promoted)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Completion failed: ${e::class.java.simpleName}")
            CompletionResult.WriteFailed
        }
    }

    /**
     * Deletes a task at once. Its award and XP stay; only an Active deletion promotes the oldest
     * Standby tasks into the freed slot (IDEA section 6, Delete).
     */
    suspend fun deleteTodo(id: String): DeleteResult {
        val db = requireDatabase()
        return try {
            db.withTransaction {
                val dao = db.todoDao()
                val todo = dao.todo(id) ?: return@withTransaction DeleteResult.Conflict
                val now = clock.millis()
                if (todo.status == TodoStatus.Active && !isSupportedClock(now, zone())) {
                    return@withTransaction DeleteResult.UnsupportedClock
                }
                val hadAward = dao.award(id) != null
                dao.delete(todo)
                dao.clearEditDraftFor(id)
                val promoted = if (todo.status == TodoStatus.Active) {
                    promoteOldestStandby(dao, activeCapacity(levelForTotalXp(lifetimeXp(dao))), now)
                } else {
                    0
                }
                DeleteResult.Deleted(todo, hadAward, promoted, session, commitSequence.incrementAndGet())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Delete failed: ${e::class.java.simpleName}")
            DeleteResult.WriteFailed
        }
    }

    /**
     * Puts back the exact deleted record: status, both orders and all timestamps. It never creates
     * an award and never reverses later promotions. A snapshot from another dataset session, or one
     * whose ID or order is taken, is a conflict and is never forced back in.
     */
    suspend fun restoreTodo(snapshot: Todo, snapshotSession: Long): RestoreResult {
        val db = requireDatabase()
        return try {
            db.withTransaction {
                val dao = db.todoDao()
                val conflict = snapshotSession != session ||
                    dao.todo(snapshot.id) != null ||
                    dao.creationOrderUsed(snapshot.creationOrder) ||
                    snapshot.completionOrder?.let { dao.completionOrderUsed(it) } == true ||
                    (snapshot.status == TodoStatus.Completed && dao.award(snapshot.id) == null)
                if (conflict) return@withTransaction RestoreResult.Conflict
                dao.insert(snapshot)
                RestoreResult.Restored
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Restore failed: ${e::class.java.simpleName}")
            RestoreResult.WriteFailed
        }
    }

    /**
     * Stores the composer text, replacing whatever the slot held. Empty text clears the slot.
     * Throws when the write fails, so the caller can warn that the text may not survive a restart.
     */
    suspend fun writeComposerDraft(rawText: String) {
        val db = requireDatabase()
        db.withTransaction {
            val dao = db.todoDao()
            dao.clearComposerDraft()
            if (rawText.isNotEmpty()) dao.insertComposerDraft(ComposerDraft(0, rawText))
        }
    }

    /** Stores the one unfinished edit, replacing whatever the slot held. Throws on failure. */
    suspend fun writeEditDraft(todoId: String, rawText: String) {
        val db = requireDatabase()
        db.withTransaction {
            val dao = db.todoDao()
            dao.clearEditDraft()
            dao.insertEditDraft(EditDraft(0, todoId, rawText))
        }
    }

    /** Removes the unfinished edit after Cancel or Discard. Throws on failure. */
    suspend fun clearEditDraft() {
        requireDatabase().todoDao().clearEditDraft()
    }

    /**
     * Reads both drafts after the authoritative data is trusted. Each row is checked by its raw
     * SQLite types first; a malformed row, extra rows, or an edit whose task no longer exists are
     * treated as absent, without a warning (IDEA section 6, R1).
     */
    suspend fun loadDrafts(): Drafts = withContext(Dispatchers.IO) {
        val db = requireDatabase()
        db.withTransaction {
            val sqlite = db.openHelper.writableDatabase
            val composer = sqlite.query("SELECT typeof(id), typeof(rawText), id, rawText FROM composer_draft").use { c ->
                if (c.count == 1 && c.moveToFirst() && c.getString(0) == "integer" && c.getString(1) == "text" && c.getLong(2) == 0L) {
                    c.getString(3)
                } else {
                    null
                }
            }
            val edit = sqlite.query(
                "SELECT typeof(id), typeof(todoId), typeof(rawText), id, todoId, rawText FROM edit_draft",
            ).use { c ->
                if (c.count == 1 && c.moveToFirst() && c.getString(0) == "integer" && c.getString(1) == "text" &&
                    c.getString(2) == "text" && c.getLong(3) == 0L && c.getString(4).isNotEmpty()
                ) {
                    c.getString(4) to c.getString(5)
                } else {
                    null
                }
            }
            val dao = db.todoDao()
            val restored = edit?.let { (todoId, rawText) ->
                dao.todo(todoId)?.let { todo ->
                    val position = when (todo.status) {
                        TodoStatus.Active -> 0
                        TodoStatus.Standby -> dao.standbyBefore(todo.creationOrder, todo.id)
                        TodoStatus.Completed -> dao.completedBefore(todo.completionOrder ?: 0, todo.id)
                    }
                    RestoredEdit(todo, rawText, position)
                }
            }
            Drafts(composer, restored)
        }
    }

    /** Fills free Active slots from the oldest Standby tasks. Returns how many moved. */
    private suspend fun promoteOldestStandby(dao: TodoDao, capacity: Int, now: Long): Int {
        val free = capacity - dao.count(TodoStatus.Active)
        if (free <= 0) return 0
        val promoted = dao.oldestStandby(free)
        promoted.forEach { dao.update(it.copy(status = TodoStatus.Active, updatedAt = clampedUpdate(it, now))) }
        return promoted.size
    }

    private fun requireDatabase(): MechaTodoDatabase =
        checkNotNull(database) { "Repository is not open" }

    private fun problem(category: String): StartupResult {
        Log.w(TAG, "Local data problem: $category")
        return StartupResult.LocalDataProblem
    }

    private companion object {
        const val TAG = "MechaTodo"

        /** Update times never go backwards; actual event times stay raw (IDEA section 4, Q5). */
        fun clampedUpdate(todo: Todo, now: Long): Long = maxOf(todo.updatedAt, todo.createdAt, now)

        /** Lifetime XP from SUM(totalXp), refused when it leaves the supported range. */
        suspend fun lifetimeXp(dao: TodoDao): Long =
            dao.lifetimeXp().also { check(isSupportedInteger(it)) { "Lifetime XP out of range" } }
        val SQLITE_HEADER = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)

        fun hasSqliteHeader(file: File): Boolean {
            if (file.length() < 100) return false
            val header = ByteArray(SQLITE_HEADER.size)
            file.inputStream().use { input -> if (input.read(header) != header.size) return false }
            return header.contentEquals(SQLITE_HEADER)
        }

        /** Runs inside the schema-creation transaction, so a new file never lacks its metadata. */
        fun insertMetadataOnCreate(createdAt: Long) = object : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO app_meta (id, createdAt, rulesVersion, nextCreationOrder, nextCompletionOrder) " +
                        "VALUES (0, ?, ?, 0, 0)",
                    arrayOf<Any>(createdAt, REWARD_RULES_VERSION),
                )
            }
        }

        /** The configured database file plus SQLite's journal and WAL sidecars, nothing else. */
        val DATABASE_FILE_SUFFIXES = listOf("", "-journal", "-wal", "-shm")

        /** SQLite's user_version, stored big-endian at byte 60 of the header. Room keeps the schema version there. */
        fun schemaVersion(file: File): Int {
            val header = ByteArray(64)
            file.inputStream().use { input -> if (input.read(header) != header.size) return 0 }
            return ((header[60].toInt() and 0xFF) shl 24) or ((header[61].toInt() and 0xFF) shl 16) or
                ((header[62].toInt() and 0xFF) shl 8) or (header[63].toInt() and 0xFF)
        }
    }
}
