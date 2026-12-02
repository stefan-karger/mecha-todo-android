package stefankarger.mechatodo.data

import android.content.Context
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

/**
 * Deep history (IDEA section 12): file-backed datasets validate, open, change and page without
 * failing or running out of memory. Timings and memory go to logcat under the tag LargeDataset.
 */
@RunWith(AndroidJUnit4::class)
class LargeDatasetTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "large-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = Clock.systemUTC(),
            zone = { ZoneOffset.UTC },
            newId = { "new-${nextId++}" },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    @Test
    fun thousandTasksWithTenThousandAwards() = measure(todos = 1_000, awards = 10_000)

    @Test
    fun tenThousandTasksWithHundredThousandAwards() = measure(todos = 10_000, awards = 100_000)

    private fun measure(todos: Int, awards: Int) = runBlocking {
        val label = "$todos todos / $awards awards"
        // A fresh database file with schema and metadata, then the fixture written into it.
        assertEquals(StartupResult.Ready, repository.open())
        repository.close()
        val write = timed { LargeFixture.write(repository.databaseFile, todos, awards, LocalDate.now(ZoneOffset.UTC)) }
        val sizeKb = repository.databaseFile.length() / 1024

        val open = timed { assertEquals(StartupResult.Ready, runBlocking { repository.open() }) }
        var snapshot: TaskSnapshot? = null
        val first = timed { snapshot = runBlocking { repository.snapshots().first() } }
        val standby = todos / 10
        assertEquals(16, snapshot!!.active.size)
        assertEquals(standby, snapshot!!.standbyCount)
        assertEquals(todos - 16 - standby, snapshot!!.completedCount)

        val add = timed { runBlocking { repository.addTodo("Large dataset task") } }
        val complete = timed { runBlocking { repository.setTodoCompleted("active-0", true) } }
        val delete = timed { runBlocking { repository.deleteTodo("active-1") } }

        // Page the Completed history 50 times, 20 more each time, as "Show 20 more" does.
        var deepest = 0
        val paging = timed {
            for (page in 1..50) {
                val limits = HistoryLimits(HistoryLimits.PAGE, page * HistoryLimits.PAGE)
                deepest = runBlocking { repository.snapshots(limits = flowOf(limits)).first() }.completed.size
            }
        }
        assertEquals(minOf(1_000, todos - 16 - standby + 1), deepest)

        // Reopening runs the full validation again, now including the changes.
        repository.close()
        val reopen = timed { assertEquals(StartupResult.Ready, runBlocking { repository.open() }) }

        Runtime.getRuntime().gc()
        val heapKb = (Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) / 1024
        val pssKb = Debug.getPss()
        val line = "$label: file ${sizeKb} KB, write ${write} ms, open+validate ${open} ms, first snapshot ${first} ms, " +
            "add ${add} ms, complete ${complete} ms, delete ${delete} ms, 50 history pages ${paging} ms, " +
            "reopen ${reopen} ms, heap ${heapKb} KB, PSS ${pssKb} KB"
        Log.i("LargeDataset", line)
        println(line)
        // Generous bounds: the work runs off the main thread; these only catch pathological slowness.
        assertTrue("open took $open ms", open < 30_000)
        assertTrue("first snapshot took $first ms", first < 5_000)
        assertTrue("paging took $paging ms", paging < 30_000)
    }

    private inline fun timed(block: () -> Unit): Long {
        val start = SystemClock.elapsedRealtime()
        block()
        return SystemClock.elapsedRealtime() - start
    }
}
