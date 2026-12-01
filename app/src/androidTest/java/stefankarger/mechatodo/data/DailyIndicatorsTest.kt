package stefankarger.mechatodo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.domain.DailyIndicators
import stefankarger.mechatodo.domain.LinkState
import java.io.File
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.UUID

/** Daily LINK and COMBO indicators read from stored awards and the current calendar (IDEA section 4). */
@RunWith(AndroidJUnit4::class)
class DailyIndicatorsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var zone: ZoneId = ZoneOffset.UTC
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "daily-test-${UUID.randomUUID()}").apply { mkdirs() }
        repository = TodoRepository(
            context = context,
            databaseFile = File(directory, DATABASE_FILE_NAME),
            clock = object : Clock() {
                override fun getZone(): ZoneId = zone
                override fun withZone(zone: ZoneId) = this
                override fun instant() = now
            },
            zone = { zone },
            newId = { "id-${nextId++}" },
        )
    }

    @After
    fun tearDown() {
        repository.close()
        directory.deleteRecursively()
    }

    private suspend fun daily() = repository.snapshots().first().daily

    private suspend fun completeNew() {
        val id = "id-$nextId"
        repository.addTodo("Task")
        repository.setTodoCompleted(id, true)
    }

    @Test
    fun linkIsReadyTheDayAfterAnAwardAndActiveOnceEarned() = runTest {
        repository.open()
        completeNew()
        assertEquals(DailyIndicators(null, null), daily())

        now = Instant.parse("2026-12-02T08:00:00Z")
        assertEquals(DailyIndicators(LinkState.Ready, null), daily())

        completeNew()
        assertEquals(DailyIndicators(LinkState.Active, null), daily())
    }

    @Test
    fun linkActiveAndTheComboHintShowTogether() = runTest {
        repository.open()
        completeNew()
        now = Instant.parse("2026-12-02T08:00:00Z")
        repeat(4) { completeNew() }

        assertEquals(DailyIndicators(LinkState.Active, 5), daily())

        completeNew()
        assertEquals(DailyIndicators(LinkState.Active, null), daily())
    }

    @Test
    fun aDayChangeRefreshesTheSnapshotWithoutADatabaseChange() = runTest {
        repository.open()
        completeNew()
        val dayChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
        val emissions = Channel<DailyIndicators?>(Channel.UNLIMITED)
        val job = launch { repository.snapshots(dayChanges).collect { emissions.send(it.daily) } }

        assertEquals(DailyIndicators(null, null), emissions.receive())
        now = Instant.parse("2026-12-02T00:00:01Z")
        dayChanges.emit(Unit)
        assertEquals(DailyIndicators(LinkState.Ready, null), emissions.receive())
        job.cancel()
    }

    @Test
    fun aTimezoneChangeMovesTodayWithoutRewritingStoredDays() = runTest {
        repository.open()
        now = Instant.parse("2026-12-01T23:30:00Z")
        completeNew()

        zone = ZoneOffset.ofHours(2)
        assertEquals(DailyIndicators(LinkState.Ready, null), daily())

        zone = ZoneOffset.UTC
        assertEquals(DailyIndicators(null, null), daily())
    }
}
