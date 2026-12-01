package stefankarger.mechatodo.data

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import stefankarger.mechatodo.domain.MAX_SUPPORTED_INTEGER
import stefankarger.mechatodo.domain.TodoText
import stefankarger.mechatodo.domain.activeCapacity
import stefankarger.mechatodo.domain.isSupportedClock
import stefankarger.mechatodo.domain.isSupportedInteger
import stefankarger.mechatodo.domain.normalizeTodoText
import java.io.File
import java.time.Clock
import java.time.ZoneId
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

enum class StartupResult { Ready, LocalDataProblem, UnsupportedClock }

data class TaskSnapshot(
    val active: List<Todo>,
    val standby: List<Todo>,
    val completed: List<Todo>,
    val activeCapacity: Int,
)

sealed interface AddResult {
    data class Added(val status: TodoStatus) : AddResult
    data class Invalid(val reason: TodoText.Reason) : AddResult
    data object UnsupportedClock : AddResult
    data object LimitReached : AddResult
    data object WriteFailed : AddResult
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

    /** Opens and validates the database. Returns at once when it is already open and trusted. */
    suspend fun open(): StartupResult = withContext(Dispatchers.IO) {
        if (database != null) return@withContext StartupResult.Ready
        val fileExisted = databaseFile.exists()
        if (fileExisted && !hasSqliteHeader(databaseFile)) {
            return@withContext problem("not an SQLite file")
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
            validate(db.openHelper.writableDatabase)
            database = db
            StartupResult.Ready
        } catch (e: CancellationException) {
            db.close()
            throw e
        } catch (e: Exception) {
            db.close()
            problem(e::class.java.simpleName)
        }
    }

    /** Closes the database so the next [open] reads the file again, for example on Retry. */
    fun close() {
        database?.close()
        database = null
    }

    /** Emits a consistent snapshot of the task lists now and after every change to them. */
    fun snapshots(): Flow<TaskSnapshot> {
        val db = requireDatabase()
        return db.invalidationTracker.createFlow("todos", "app_meta").map {
            db.withTransaction {
                val dao = db.todoDao()
                TaskSnapshot(
                    active = dao.openTodos(TodoStatus.Active),
                    standby = dao.openTodos(TodoStatus.Standby),
                    completed = dao.completedTodos(),
                    activeCapacity = activeCapacity(level = 0),
                )
            }
        }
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
                val status = if (dao.count(TodoStatus.Active) < activeCapacity(level = 0)) {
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
                AddResult.Added(status)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Add failed: ${e::class.java.simpleName}")
            AddResult.WriteFailed
        }
    }

    private fun requireDatabase(): MechaTodoDatabase =
        checkNotNull(database) { "Repository is not open" }

    private fun problem(category: String): StartupResult {
        Log.w(TAG, "Local data problem: $category")
        return StartupResult.LocalDataProblem
    }

    private companion object {
        const val TAG = "MechaTodo"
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

        /** Checks the file structure and the core metadata row before any typed mapping. */
        fun validate(db: SupportSQLiteDatabase) {
            db.query("PRAGMA quick_check").use { cursor ->
                check(cursor.moveToFirst() && cursor.getString(0) == "ok" && !cursor.moveToNext()) {
                    "quick_check failed"
                }
            }
            db.query(
                "SELECT typeof(id), typeof(createdAt), typeof(rulesVersion), typeof(nextCreationOrder), " +
                    "typeof(nextCompletionOrder), id, createdAt, rulesVersion, nextCreationOrder, " +
                    "nextCompletionOrder FROM app_meta",
            ).use { cursor ->
                check(cursor.count == 1) { "expected one metadata row" }
                cursor.moveToFirst()
                for (column in 0..4) check(cursor.getString(column) == "integer") { "metadata type" }
                check(cursor.getLong(5) == 0L) { "metadata id" }
                check(isSupportedInteger(cursor.getLong(6))) { "metadata createdAt" }
                check(cursor.getLong(7) == REWARD_RULES_VERSION.toLong()) { "metadata rules version" }
                check(isSupportedInteger(cursor.getLong(8))) { "metadata creation counter" }
                check(isSupportedInteger(cursor.getLong(9))) { "metadata completion counter" }
            }
        }
    }
}
