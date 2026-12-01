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
import java.time.ZoneOffset
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class AddTodoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "add-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = object : Clock() {
                override fun getZone() = ZoneOffset.UTC
                override fun withZone(zone: java.time.ZoneId) = this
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
    fun addStoresNormalizedTextWithIncreasingCreationOrder() = runTest {
        repository.open()

        assertEquals(AddResult.Added(TodoStatus.Active), repository.addTodo("  Repair\n left   arm "))
        assertEquals(AddResult.Added(TodoStatus.Active), repository.addTodo("Repair left arm"))

        val active = snapshot().active
        assertEquals(listOf("Repair left arm", "Repair left arm"), active.map { it.text })
        assertEquals(listOf(0L, 1L), active.map { it.creationOrder })
        assertEquals(listOf("id-0", "id-1"), active.map { it.id })
        assertEquals(now.toEpochMilli(), active[0].createdAt)
        assertEquals(now.toEpochMilli(), active[0].updatedAt)
        assertEquals(null, active[0].completionOrder)
        assertEquals(null, active[0].completedAt)
    }

    @Test
    fun theNinthTaskAtLevelZeroGoesToStandby() = runTest {
        repository.open()

        repeat(8) { assertEquals(AddResult.Added(TodoStatus.Active), repository.addTodo("Task $it")) }
        assertEquals(AddResult.Added(TodoStatus.Standby), repository.addTodo("Task 8"))

        val snapshot = snapshot()
        assertEquals(8, snapshot.active.size)
        assertEquals(listOf("Task 8"), snapshot.standby.map { it.text })
        assertEquals(8, snapshot.activeCapacity)
    }

    @Test
    fun invalidTextIsNotStored() = runTest {
        repository.open()

        assertEquals(AddResult.Invalid(TodoText.Reason.Empty), repository.addTodo(" \n "))
        assertEquals(AddResult.Invalid(TodoText.Reason.TooLong), repository.addTodo("x".repeat(281)))

        assertEquals(0, snapshot().active.size)
    }

    @Test
    fun anUnsupportedClockRejectsTheAddWithoutChangingData() = runTest {
        repository.open()
        repository.addTodo("Before")
        now = Instant.ofEpochMilli(-1)

        assertEquals(AddResult.UnsupportedClock, repository.addTodo("After"))

        now = Instant.parse("2026-12-01T11:00:00Z")
        assertEquals(listOf("Before"), snapshot().active.map { it.text })
        assertEquals(AddResult.Added(TodoStatus.Active), repository.addTodo("Next"))
        assertEquals(listOf(0L, 1L), snapshot().active.map { it.creationOrder })
    }

    @Test
    fun aClockMovedBackwardsDoesNotReorderTasks() = runTest {
        repository.open()
        repository.addTodo("First")
        now = now.minusSeconds(86_400)
        repository.addTodo("Second")

        assertEquals(listOf("First", "Second"), snapshot().active.map { it.text })
    }
}
