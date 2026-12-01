package stefankarger.mechatodo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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

/** Deletion and exact-snapshot Undo through real Room transactions (IDEA sections 6 and 8). */
@RunWith(AndroidJUnit4::class)
class DeleteTodoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "delete-test-${UUID.randomUUID()}").apply { mkdirs() }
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

    private suspend fun add(count: Int) = (0 until count).map { repository.addTodo("Task $it"); "id-${nextId - 1}" }

    private suspend fun delete(id: String) = repository.deleteTodo(id) as DeleteResult.Deleted

    @Test
    fun deletingAnyStatusKeepsTheAwardAndXp() = runTest {
        repository.open()
        val ids = add(10)
        repository.setTodoCompleted(ids[0], true)

        assertEquals(true, delete(ids[0]).hadAward)
        assertEquals(false, delete(ids[9]).hadAward)
        assertEquals(false, delete(ids[1]).hadAward)

        assertEquals(10L, snapshot().progression.lifetimeXp)
    }

    @Test
    fun onlyAnActiveDeletionPromotesTheOldestStandbyTask() = runTest {
        repository.open()
        val ids = add(10)

        assertEquals(0, delete(ids[9]).promoted)
        assertEquals(1, delete(ids[0]).promoted)

        val snapshot = snapshot()
        assertEquals(ids.subList(1, 9), snapshot.active.map { it.id })
        assertEquals(0, snapshot.standby.size)
    }

    @Test
    fun undoRestoresTheExactRecordWithoutReversingPromotions() = runTest {
        repository.open()
        val ids = add(9)
        val deleted = delete(ids[0])
        assertEquals(listOf(ids[8]), snapshot().active.filter { it.id == ids[8] }.map { it.id })

        assertEquals(RestoreResult.Restored, repository.restoreTodo(deleted.snapshot, deleted.session))

        val snapshot = snapshot()
        assertEquals(deleted.snapshot, snapshot.active.first())
        assertEquals(9, snapshot.active.size)
        assertEquals(0, snapshot.standby.size)
    }

    @Test
    fun undoOfACompletedTaskKeepsItsSingleAward() = runTest {
        repository.open()
        val (id) = add(1)
        repository.setTodoCompleted(id, true)
        val deleted = delete(id)

        assertEquals(RestoreResult.Restored, repository.restoreTodo(deleted.snapshot, deleted.session))

        val snapshot = snapshot()
        assertEquals(deleted.snapshot, snapshot.completed.single())
        assertEquals(10L, snapshot.progression.lifetimeXp)
    }

    @Test
    fun aSnapshotIsNeverForcedBackOverAnExistingRecordOrIntoANewSession() = runTest {
        repository.open()
        val ids = add(2)
        val first = delete(ids[0])
        assertEquals(RestoreResult.Restored, repository.restoreTodo(first.snapshot, first.session))
        assertEquals(RestoreResult.Conflict, repository.restoreTodo(first.snapshot, first.session))

        val second = delete(ids[1])
        repository.close()
        repository.open()
        assertEquals(RestoreResult.Conflict, repository.restoreTodo(second.snapshot, second.session))
        assertEquals(listOf(ids[0]), snapshot().active.map { it.id })
    }

    @Test
    fun deletionsCarryIncreasingCommitOrder() = runTest {
        repository.open()
        val ids = add(3)

        val sequences = ids.map { delete(it).commitSequence }

        assertTrue(sequences.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun deletingAMissingTaskIsAConflict() = runTest {
        repository.open()

        assertEquals(DeleteResult.Conflict, repository.deleteTodo("missing"))
    }
}
