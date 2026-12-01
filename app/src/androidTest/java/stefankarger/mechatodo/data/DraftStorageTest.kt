package stefankarger.mechatodo.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

/** Optional composer and edit drafts in Room (IDEA section 6, Derived data and drafts; R1). */
@RunWith(AndroidJUnit4::class)
class DraftStorageTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var file: File
    private lateinit var repository: TodoRepository
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "draft-test-${UUID.randomUUID()}").apply { mkdirs() }
        file = File(directory, DATABASE_FILE_NAME)
        repository = TodoRepository(
            context = context,
            databaseFile = file,
            clock = Clock.systemUTC(),
            zone = { ZoneOffset.UTC },
            newId = { "id-%02d".format(nextId++) },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    /** Changes rows behind Room's back, the way external damage would. */
    private suspend fun rawSql(vararg statements: String) {
        repository.close()
        withContext(Dispatchers.IO) {
            SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READWRITE).use { db ->
                statements.forEach { db.execSQL(it) }
            }
        }
        repository.open()
    }

    @Test
    fun theComposerDraftKeepsRawTextAndEmptyTextClearsIt() = runTest {
        repository.open()
        repository.writeComposerDraft("  two\n lines  ")
        assertEquals("  two\n lines  ", repository.loadDrafts().composer)

        repository.writeComposerDraft("")
        assertNull(repository.loadDrafts().composer)
    }

    @Test
    fun addClearsTheComposerDraftInItsTransaction() = runTest {
        repository.open()
        repository.writeComposerDraft("Water plants")

        repository.addTodo("Water plants")

        assertNull(repository.loadDrafts().composer)
    }

    @Test
    fun saveAndDeleteClearOnlyTheirOwnEditDraft() = runTest {
        repository.open()
        repository.addTodo("First")
        repository.addTodo("Second")
        repository.writeEditDraft("id-00", "First, changed")

        repository.deleteTodo("id-01")
        assertEquals("First, changed", repository.loadDrafts().edit!!.rawText)

        repository.editTodo("id-00", "First, saved")
        assertNull(repository.loadDrafts().edit)

        repository.writeEditDraft("id-00", "Again")
        repository.deleteTodo("id-00")
        assertNull(repository.loadDrafts().edit)
    }

    @Test
    fun aRestoredEditCarriesTheTaskCurrentStateAndItsHistoryPosition() = runTest {
        repository.open()
        repeat(38) { repository.addTodo("Task $it") }
        repository.writeEditDraft("id-33", "Draft text")

        val restored = repository.loadDrafts().edit!!

        assertEquals(TodoStatus.Standby, restored.todo.status)
        assertEquals("Task 33", restored.todo.text)
        assertEquals("Draft text", restored.rawText)
        assertEquals(25, restored.position)
    }

    @Test
    fun malformedOrOrphanedDraftsAreTreatedAsAbsentAndReplacedByTheNextWrite() = runTest {
        repository.open()
        repository.addTodo("Task")
        rawSql(
            "INSERT INTO composer_draft (id, rawText) VALUES (0, X'00FF')",
            "INSERT INTO edit_draft (id, todoId, rawText) VALUES (0, 'missing-task', 'text')",
        )

        val drafts = repository.loadDrafts()
        assertNull(drafts.composer)
        assertNull(drafts.edit)

        repository.writeComposerDraft("Fresh")
        assertEquals("Fresh", repository.loadDrafts().composer)
    }

    @Test
    fun extraDraftRowsMakeTheSlotAbsentUntilTheNextWrite() = runTest {
        repository.open()
        rawSql(
            "INSERT INTO composer_draft (id, rawText) VALUES (0, 'one')",
            "INSERT INTO composer_draft (id, rawText) VALUES (5, 'two')",
        )

        assertNull(repository.loadDrafts().composer)

        repository.writeComposerDraft("Fresh")
        assertEquals("Fresh", repository.loadDrafts().composer)
    }

    @Test
    fun draftWritesDoNotTriggerATaskSnapshot() = runTest {
        repository.open()
        val emissions = Channel<TaskSnapshot>(Channel.UNLIMITED)
        val job = launch { repository.snapshots().collect { emissions.send(it) } }
        emissions.receive()

        repository.writeComposerDraft("typing")
        repository.writeEditDraft("id-00", "typing")

        assertNull(withTimeoutOrNull(500) { emissions.receive() })
        job.cancel()
    }
}
