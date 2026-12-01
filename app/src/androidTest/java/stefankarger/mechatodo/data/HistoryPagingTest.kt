package stefankarger.mechatodo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.ZoneOffset
import java.util.UUID

/** Visible history prefixes and counts from one consistent read (IDEA section 6). */
@RunWith(AndroidJUnit4::class)
class HistoryPagingTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "history-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = Clock.systemUTC(),
            zone = { ZoneOffset.UTC },
            newId = { "id-%03d".format(nextId++) },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    private suspend fun snapshot(limits: HistoryLimits = HistoryLimits.Default) =
        repository.snapshots(limits = flowOf(limits)).first()

    private suspend fun addStandby(count: Int) = repeat(8 + count) { repository.addTodo("Task $it") }

    @Test
    fun standbyShowsTwentyAtATimeAndExactlyTwentyHasNoMore() = runTest {
        repository.open()
        for ((total, shown, more) in listOf(Triple(19, 19, false), Triple(20, 20, false), Triple(21, 20, true))) {
            repository.close()
            directory.listFiles()?.forEach { it.delete() }
            nextId = 0
            repository.open()
            addStandby(total)

            val snapshot = snapshot()

            assertEquals("total $total", shown, snapshot.standby.size)
            assertEquals("total $total", total, snapshot.standbyCount)
            assertEquals("total $total", more, snapshot.hasMoreStandby)
        }
    }

    @Test
    fun showingMoreLoadsTheNextOldestTasks() = runTest {
        repository.open()
        addStandby(41)

        val first = snapshot()
        val second = snapshot(HistoryLimits(40, 20))
        val third = snapshot(HistoryLimits(60, 20))

        assertEquals("id-008", first.standby.first().id)
        assertEquals((8 until 48).map { "id-%03d".format(it) }, second.standby.map { it.id })
        assertEquals(true, second.hasMoreStandby)
        assertEquals(41, third.standby.size)
        assertEquals(false, third.hasMoreStandby)
    }

    @Test
    fun completedShowsTheNewestFirst() = runTest {
        repository.open()
        repeat(25) { repository.addTodo("Task $it") }
        repeat(25) { repository.setTodoCompleted("id-%03d".format(it), true) }

        val snapshot = snapshot()

        assertEquals(20, snapshot.completed.size)
        assertEquals(25, snapshot.completedCount)
        assertEquals("id-024", snapshot.completed.first().id)
        assertEquals(true, snapshot.hasMoreCompleted)
    }

    @Test
    fun collapsedSectionsReturnCountsButNoRows() = runTest {
        repository.open()
        addStandby(5)
        repository.setTodoCompleted("id-000", true)

        val snapshot = snapshot(HistoryLimits(0, 0))

        assertEquals(emptyList<Todo>(), snapshot.standby)
        assertEquals(4, snapshot.standbyCount)
        assertEquals(emptyList<Todo>(), snapshot.completed)
        assertEquals(1, snapshot.completedCount)
        assertEquals(8, snapshot.active.size)
    }
}
