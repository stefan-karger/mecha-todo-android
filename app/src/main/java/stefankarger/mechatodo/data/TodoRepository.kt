package stefankarger.mechatodo.data

import android.content.Context
import android.util.Log
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import stefankarger.mechatodo.domain.isSupportedClock
import stefankarger.mechatodo.domain.isSupportedInteger
import java.io.File
import java.time.Clock
import java.time.ZoneId
import kotlin.coroutines.cancellation.CancellationException

enum class StartupResult { Ready, LocalDataProblem, UnsupportedClock }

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
