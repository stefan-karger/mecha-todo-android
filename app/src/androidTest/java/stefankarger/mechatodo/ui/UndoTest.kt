package stefankarger.mechatodo.ui

import android.content.Context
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
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.DATABASE_FILE_NAME
import stefankarger.mechatodo.data.TodoRepository
import java.io.File
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

/** The Undo offer, its monotonic deadline and commit-order replacement (IDEA section 8). */
@RunWith(AndroidJUnit4::class)
class UndoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private lateinit var viewModel: TodoViewModel
    private var elapsed = 1_000_000L
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "undo-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = Clock.systemUTC(),
            zone = { ZoneOffset.UTC },
            newId = { "id-${nextId++}" },
        )
        onMain {
            viewModel = TodoViewModel(
                repository = repository,
                undoTimeoutMillis = { 9_000 },
                elapsedRealtime = { elapsed },
            )
        }
        waitUntil { viewModel.state.value is ScreenState.Ready }
        runBlocking { repeat(3) { repository.addTodo("Task $it") } }
    }

    @After
    fun tearDown() {
        // Stop the ViewModel first, so none of its coroutines reads the closed repository in a later test.
        InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModel.viewModelScope.cancel() }
        repository.close()
        directory.deleteRecursively()
    }

    private fun onMain(block: () -> Unit) = InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun waitUntil(condition: () -> Boolean) {
        val end = System.currentTimeMillis() + 10_000
        while (!condition()) {
            check(System.currentTimeMillis() < end) { "Condition not met" }
            Thread.sleep(10)
        }
    }

    private fun activeIds() = (viewModel.state.value as ScreenState.Ready).snapshot.active.map { it.id }

    @Test
    fun deletionOffersUndoWithTheAccessibilityAdjustedDeadline() {
        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.undoOffer != null }

        assertEquals("id-0", viewModel.undoOffer!!.snapshot.id)
        assertEquals(elapsed + 9_000, viewModel.undoOffer!!.deadline)
        assertEquals(Feedback.Message(R.string.feedback_deleted), viewModel.feedback)
    }

    @Test
    fun undoBeforeTheDeadlineRestoresTheTask() {
        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.undoOffer != null && "id-0" !in activeIds() }

        elapsed += 8_999
        onMain { viewModel.undo() }

        waitUntil { "id-0" in activeIds() }
        assertNull(viewModel.undoOffer)
        assertEquals(Feedback.Message(R.string.feedback_restored), viewModel.feedback)
    }

    @Test
    fun anExpiredOfferIsDroppedOnReturnAndCannotRestore() {
        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.undoOffer != null }

        elapsed += 9_000
        onMain { viewModel.checkUndoExpiry() }
        assertNull(viewModel.undoOffer)
        onMain { viewModel.undo() }

        Thread.sleep(300)
        assertEquals(listOf("id-1", "id-2"), activeIds())
    }

    @Test
    fun aNewerDeletionReplacesTheOfferAndAFailedOneDoesNot() {
        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.undoOffer?.snapshot?.id == "id-0" }
        onMain { viewModel.deleteTask("id-1") }
        waitUntil { viewModel.undoOffer?.snapshot?.id == "id-1" }

        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.feedback == Feedback.Message(R.string.list_changed) }

        assertEquals("id-1", viewModel.undoOffer!!.snapshot.id)
    }

    @Test
    fun retryDiscardsTheOffer() {
        onMain { viewModel.deleteTask("id-0") }
        waitUntil { viewModel.undoOffer != null }

        onMain { viewModel.retry() }

        assertNull(viewModel.undoOffer)
    }
}
