package stefankarger.mechatodo.ui

import android.content.Context
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.data.DATABASE_FILE_NAME
import stefankarger.mechatodo.data.TodoRepository
import stefankarger.mechatodo.data.TodoStatus
import java.io.File
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

/** Draft persistence, ownership races and restoration through the ViewModel (IDEA sections 6 and 8). */
@RunWith(AndroidJUnit4::class)
class DraftViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var nextId = 0
    private val viewModels = mutableListOf<TodoViewModel>()

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "draft-vm-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = Clock.systemUTC(),
            zone = { ZoneOffset.UTC },
            newId = { "id-%02d".format(nextId++) },
        )
    }

    @After
    fun tearDown() {
        // Stop the ViewModel first, so none of its coroutines reads the closed repository in a later test.
        InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModels.forEach { it.viewModelScope.cancel() } }
        repository.close()
        directory.deleteRecursively()
    }

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "Condition not met" }
            Thread.sleep(20)
        }
    }

    private fun newViewModel(): TodoViewModel {
        lateinit var viewModel: TodoViewModel
        onMain { viewModel = TodoViewModel(repository) }
        viewModels += viewModel
        waitUntil { viewModel.state.value is ScreenState.Ready }
        return viewModel
    }

    private fun storedDrafts() = runBlocking { repository.loadDrafts() }

    @Test
    fun typingIsStoredAsTheComposerDraft() {
        val viewModel = newViewModel()

        onMain { viewModel.onComposerChange(TextFieldValue("Water plants")) }

        waitUntil { storedDrafts().composer == "Water plants" }
    }

    @Test
    fun aQueuedDraftNeverReturnsAfterASuccessfulAdd() {
        val viewModel = newViewModel()

        onMain {
            viewModel.onComposerChange(TextFieldValue("Water plants"))
            viewModel.add()
        }
        waitUntil { !viewModel.adding && viewModel.composer.text.isEmpty() }
        Thread.sleep(800)

        assertNull(storedDrafts().composer)
    }

    @Test
    fun cancellingAnEditorClearsItsStoredDraft() {
        runBlocking { repository.open(); repository.addTodo("Task") }
        val viewModel = newViewModel()
        onMain {
            viewModel.startEdit("id-00", "Task")
            viewModel.onEditChange(TextFieldValue("Task, changed"))
        }
        waitUntil { storedDrafts().edit?.rawText == "Task, changed" }

        onMain { viewModel.cancelEdit() }

        waitUntil { storedDrafts().edit == null }
    }

    @Test
    fun bothDraftsAreRestoredAndADeepEditIsRevealedWithoutFocus() {
        runBlocking {
            repository.open()
            repeat(38) { repository.addTodo("Task $it") }
            repository.writeComposerDraft("Unfinished task")
            repository.writeEditDraft("id-33", "Task 33, changed")
        }

        val viewModel = newViewModel()

        assertEquals("Unfinished task", viewModel.composer.text)
        val editing = viewModel.editing!!
        assertEquals("id-33", editing.id)
        assertEquals("Task 33", editing.original)
        assertEquals("Task 33, changed", editing.value.text)
        assertEquals(false, editing.focus)
        assertEquals(RevealRequest("id-33", TodoStatus.Standby), viewModel.reveal)

        onMain { viewModel.setHistoryOpen(standby = true, completed = false) }
        waitUntil {
            (viewModel.state.value as ScreenState.Ready).snapshot.standby.any { it.id == "id-33" }
        }
    }
}
