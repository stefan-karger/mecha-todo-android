package stefankarger.mechatodo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.domain.TodoText
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class EditTodoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "edit-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = object : Clock() {
                override fun getZone(): ZoneId = ZoneOffset.UTC
                override fun withZone(zone: ZoneId) = this
                override fun instant() = now
            },
            zone = { ZoneOffset.UTC },
            newId = { "id-${nextId++}" },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    private suspend fun snapshot() = repository.snapshots().first()

    @Test
    fun savingChangesOnlyTheNormalizedTextAndTheUpdateTime() = runTest {
        repository.open()
        repository.addTodo("Water plants")
        val before = snapshot().active.single()
        now = now.plusSeconds(60)

        assertEquals(EditResult.Saved, repository.editTodo("id-0", "  Water\n the   plants "))

        val after = snapshot().active.single()
        assertEquals("Water the plants", after.text)
        assertEquals(before.copy(text = "Water the plants", updatedAt = now.toEpochMilli()), after)
    }

    @Test
    fun editingACompletedTaskKeepsItCompletedWithItsAward() = runTest {
        repository.open()
        repository.addTodo("Water plants")
        repository.setTodoCompleted("id-0", true)

        assertEquals(EditResult.Saved, repository.editTodo("id-0", "Water the plants"))

        val snapshot = snapshot()
        assertEquals("Water the plants", snapshot.completed.single().text)
        assertEquals(10L, snapshot.progression.lifetimeXp)
    }

    @Test
    fun theLastSuccessfulWriteWins() = runTest {
        repository.open()
        repository.addTodo("First")
        repository.editTodo("id-0", "Second")
        repository.editTodo("id-0", "Third")

        assertEquals("Third", snapshot().active.single().text)
    }

    @Test
    fun aBackwardClockNeverMovesTheUpdateTimeBack() = runTest {
        repository.open()
        repository.addTodo("First")
        now = now.minusSeconds(3_600)

        repository.editTodo("id-0", "Second")

        assertEquals(Instant.parse("2026-12-01T10:00:00Z").toEpochMilli(), snapshot().active.single().updatedAt)
    }

    @Test
    fun invalidTextAndMissingTasksChangeNothing() = runTest {
        repository.open()
        repository.addTodo("First")

        assertEquals(EditResult.Invalid(TodoText.Reason.Empty), repository.editTodo("id-0", "   "))
        assertEquals(EditResult.Conflict, repository.editTodo("missing", "Recreated?"))

        assertEquals(listOf("First"), snapshot().active.map { it.text })
    }
}
