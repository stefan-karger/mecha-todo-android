package stefankarger.mechatodo.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

/** A version 2 of the same schema, used only to prove that a failing migration rolls back. */
@Database(
    entities = [AppMeta::class, Todo::class, CompletionAward::class, ComposerDraft::class, EditDraft::class],
    version = 2,
    exportSchema = false,
)
@TypeConverters(StatusConverter::class)
abstract class FailingMigrationDatabase : RoomDatabase()

/** Confirmed erasure and migration rollback through the real files (IDEA section 7). */
@RunWith(AndroidJUnit4::class)
class EraseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var file: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "erase-test-${UUID.randomUUID()}").apply { mkdirs() }
        file = File(directory, DATABASE_FILE_NAME)
        repository = TodoRepository(
            context = context,
            databaseFile = file,
            clock = object : Clock() {
                override fun getZone(): ZoneId = ZoneOffset.UTC
                override fun withZone(zone: ZoneId) = this
                override fun instant() = now
            },
            zone = { ZoneOffset.UTC },
            newId = { "id-%02d".format(nextId++) },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    private fun rowCount(table: String): Long =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT COUNT(*) FROM $table", null).use { it.moveToFirst(); it.getLong(0) }
        }

    @Test
    fun aHealthyEraseRemovesEverythingAndStartsANewDatasetSession() = runTest {
        repository.open()
        repeat(3) { repository.addTodo("Task $it") }
        repository.setTodoCompleted("id-00", true)
        val deleted = repository.deleteTodo("id-01") as DeleteResult.Deleted
        repository.writeComposerDraft("Draft")
        repository.writeEditDraft("id-02", "Edit")
        now = Instant.parse("2026-12-02T08:00:00Z")

        assertEquals(EraseResult.Erased, repository.eraseLocalData())

        val snapshot = repository.snapshots().first()
        assertEquals(0, snapshot.active.size + snapshot.standbyCount + snapshot.completedCount)
        assertEquals(0L, snapshot.progression.lifetimeXp)
        assertNull(repository.loadDrafts().composer)
        assertNull(repository.loadDrafts().edit)
        assertEquals(RestoreResult.Conflict, repository.restoreTodo(deleted.snapshot, deleted.session))
        repository.close()
        assertEquals(0L, rowCount("completion_awards"))
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT createdAt, nextCreationOrder, nextCompletionOrder FROM app_meta", null).use {
                it.moveToFirst()
                assertEquals(now.toEpochMilli(), it.getLong(0))
                assertEquals(0L, it.getLong(1))
                assertEquals(0L, it.getLong(2))
            }
        }
    }

    @Test
    fun anUnsupportedClockErasesNothing() = runTest {
        repository.open()
        repository.addTodo("Keep me")
        now = Instant.ofEpochMilli(-1)

        assertEquals(EraseResult.UnsupportedClock, repository.eraseLocalData())

        now = Instant.parse("2026-12-01T11:00:00Z")
        assertEquals(1, repository.snapshots().first().active.size)
    }

    @Test
    fun erasingAnUnreadableFileDeletesExactlyTheDatabaseFiles() = runTest {
        file.writeText("not a database")
        val unrelated = File(directory, "notes.txt").apply { writeText("keep") }
        assertEquals(StartupResult.LocalDataProblem, repository.open())

        assertEquals(EraseResult.Erased, repository.eraseLocalData())

        assertTrue(repository.isOpen)
        assertEquals(0, repository.snapshots().first().active.size)
        assertEquals("keep", unrelated.readText())
    }

    @Test
    fun aFailingMigrationRollsBackAndKeepsVersionOneData() = runTest {
        repository.open()
        repository.addTodo("Keep me")
        repository.close()

        val upgraded = Room.databaseBuilder(context, FailingMigrationDatabase::class.java, file.path)
            .openHelperFactory(PreservingOpenHelperFactory(fileExisted = true))
            .addMigrations(object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("UPDATE todos SET text = 'changed'")
                    throw IllegalStateException("migration failed")
                }
            })
            .build()
        val failure = runCatching { upgraded.openHelper.writableDatabase }
        upgraded.close()

        assertTrue(failure.isFailure)
        assertEquals(StartupResult.Ready, repository.open())
        assertEquals(listOf("Keep me"), repository.snapshots().first().active.map { it.text })
    }
}
