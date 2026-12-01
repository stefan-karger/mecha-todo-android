package stefankarger.mechatodo.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

/** Startup trust: every stored value is checked before Ready, and nothing is repaired (IDEA section 7). */
@RunWith(AndroidJUnit4::class)
class StartupValidationTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var file: File
    private lateinit var repository: TodoRepository
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "startup-test-${UUID.randomUUID()}").apply { mkdirs() }
        file = File(directory, DATABASE_FILE_NAME)
        repository = TodoRepository(
            context = context,
            databaseFile = file,
            clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC),
            zone = { ZoneOffset.UTC },
            newId = { "id-%02d".format(nextId++) },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    /** Creates valid data: [count] tasks, the first one completed. */
    private suspend fun createValidData(count: Int = 3) {
        repository.open()
        repeat(count) { repository.addTodo("Task $it") }
        repository.setTodoCompleted("id-00", true)
        repository.close()
    }

    private fun sql(vararg statements: String) =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db -> statements.forEach(db::execSQL) }

    private fun todoCount(): Long =
        SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { db ->
            db.rawQuery("SELECT COUNT(*) FROM todos", null).use { it.moveToFirst(); it.getLong(0) }
        }

    private suspend fun expectAfter(result: StartupResult, vararg statements: String) {
        createValidData()
        sql(*statements)
        assertEquals(statements.joinToString(), result, repository.open())
    }

    @Test
    fun aRealNumberInAnIntegerColumnIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE todos SET creationOrder = 1.5 WHERE id = 'id-01'")
    }

    @Test
    fun textThatSqliteStoredAsAnIntegerIsAValidInteger() = runTest {
        expectAfter(StartupResult.Ready, "UPDATE todos SET createdAt = '123' WHERE id = 'id-01'")
    }

    @Test
    fun textThatIsNotNormalizedIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE todos SET text = '  spaced  ' WHERE id = 'id-01'")
    }

    @Test
    fun aCompletedTaskWithoutItsAwardIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "DELETE FROM completion_awards")
    }

    @Test
    fun anAwardWithAWrongTotalIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE completion_awards SET totalXp = 99")
    }

    @Test
    fun anAwardWithAnImpossibleDayIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE completion_awards SET dayKey = '2026-02-30'")
    }

    @Test
    fun anAwardWithAComboAtTheWrongOrdinalIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE completion_awards SET comboBonus = 2, totalXp = 12")
    }

    @Test
    fun anUpdateTimeBeforeTheCreationTimeIsNotTrusted() = runTest {
        expectAfter(StartupResult.LocalDataProblem, "UPDATE todos SET updatedAt = createdAt - 1 WHERE id = 'id-01'")
    }

    @Test
    fun aMalformedRecordBeyondTheFirstPageIsFound() = runTest {
        createValidData(count = 60)
        sql("UPDATE todos SET status = 'archived' WHERE id = 'id-59'")

        assertEquals(StartupResult.LocalDataProblem, repository.open())
        assertEquals(60L, todoCount())
    }

    @Test
    fun aCounterThatFellBehindIsRaisedWithoutChangingAnyOrder() = runTest {
        createValidData()
        sql("UPDATE app_meta SET nextCreationOrder = 0, nextCompletionOrder = 0")

        assertEquals(StartupResult.Ready, repository.open())
        repository.addTodo("New")
        val snapshot = repository.snapshots().first()
        assertEquals(listOf(1L, 2L, 3L), snapshot.active.map { it.creationOrder })
    }

    @Test
    fun aNewerSchemaVersionIsReportedAndThePreservedFileKeepsItsData() = runTest {
        expectAfter(StartupResult.NewerVersion, "PRAGMA user_version = 2")
        assertEquals(3L, todoCount())
    }

    @Test
    fun newerRewardRulesAreReportedAsNewerData() = runTest {
        expectAfter(StartupResult.NewerVersion, "UPDATE app_meta SET rulesVersion = 2")
    }
}
