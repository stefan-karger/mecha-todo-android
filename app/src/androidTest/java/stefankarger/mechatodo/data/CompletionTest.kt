package stefankarger.mechatodo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

/** Completion, reopening and promotion through real Room transactions (IDEA sections 3 and 6). */
@RunWith(AndroidJUnit4::class)
class CompletionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var directory: File
    private lateinit var repository: TodoRepository
    private var now = Instant.parse("2026-12-01T10:00:00Z")
    private var nextId = 0

    @Before
    fun setUp() {
        directory = File(context.cacheDir, "completion-test-${UUID.randomUUID()}").apply { mkdirs() }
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

    private suspend fun add(count: Int): List<String> {
        val ids = (nextId until nextId + count).map { "id-$it" }
        repeat(count) { index -> repository.addTodo("Task $index") }
        return ids
    }

    private suspend fun complete(id: String) = repository.setTodoCompleted(id, true) as CompletionResult.Completed

    @Test
    fun aFirstCompletionAwardsTenXpAndMovesTheTaskToCompleted() = runTest {
        repository.open()
        val (id) = add(1)

        val result = complete(id)

        assertEquals(10, result.award!!.totalXp)
        assertEquals("2026-12-01", result.award!!.dayKey)
        assertEquals(1L, result.award!!.dailyOrdinal)
        assertEquals(1, result.award!!.rulesVersion)
        assertEquals(1L, result.after.level)
        val snapshot = snapshot()
        assertEquals(listOf(id), snapshot.completed.map { it.id })
        assertEquals(0L, snapshot.completed[0].completionOrder)
        assertEquals(now.toEpochMilli(), snapshot.completed[0].completedAt)
        assertEquals(10L, snapshot.progression.lifetimeXp)
    }

    @Test
    fun repeatingACompletionIsAlreadyCreditedAndUnchanged() = runTest {
        repository.open()
        val (id) = add(1)
        complete(id)

        val again = complete(id)

        assertNull(again.award)
        assertEquals(false, again.changed)
        assertEquals(10L, snapshot().progression.lifetimeXp)
    }

    @Test
    fun reopeningKeepsTheAwardAndCompletingAgainGetsANewOrderWithoutXp() = runTest {
        repository.open()
        val (id) = add(1)
        complete(id)

        assertEquals(CompletionResult.Reopened(true), repository.setTodoCompleted(id, false))
        val reopened = snapshot().active.single()
        assertEquals(null, reopened.completionOrder)
        assertEquals(null, reopened.completedAt)
        assertEquals(CompletionResult.Reopened(false), repository.setTodoCompleted(id, false))

        val again = complete(id)
        assertNull(again.award)
        assertEquals(true, again.changed)
        assertEquals(1L, snapshot().completed.single().completionOrder)
        assertEquals(10L, snapshot().progression.lifetimeXp)
    }

    @Test
    fun reopeningMayPutActiveAboveCapacity() = runTest {
        repository.open()
        val ids = add(9)
        complete(ids[0])
        assertEquals(8, snapshot().active.size)

        repository.setTodoCompleted(ids[0], false)

        val snapshot = snapshot()
        assertEquals(9, snapshot.active.size)
        assertEquals(8, snapshot.activeCapacity)
        assertEquals(0, snapshot.standby.size)
    }

    @Test
    fun completingAnActiveTaskPromotesTheOldestStandbyTask() = runTest {
        repository.open()
        val ids = add(10)

        assertEquals(1, complete(ids[0]).promoted)

        val snapshot = snapshot()
        assertEquals(ids.subList(1, 9), snapshot.active.map { it.id })
        assertEquals(listOf(ids[9]), snapshot.standby.map { it.id })
    }

    @Test
    fun completingAStandbyTaskThatRaisesCapacityPromotesTheOldestStandbyTask() = runTest {
        repository.open()
        val ids = add(17)
        repeat(7) { complete(ids[it]) }
        val before = snapshot()
        assertEquals(72L, before.progression.lifetimeXp)
        assertEquals(listOf(ids[15], ids[16]), before.standby.map { it.id })

        val result = complete(ids[16])

        assertEquals(5L, result.after.level)
        assertEquals(1, result.promoted)
        val after = snapshot()
        assertEquals(9, after.activeCapacity)
        assertTrue(after.active.any { it.id == ids[15] })
        assertEquals(0, after.standby.size)
    }

    @Test
    fun linkAndComboFollowTheStoredDays() = runTest {
        repository.open()
        val ids = add(7)
        assertEquals(0, complete(ids[0]).award!!.linkBonus)

        now = Instant.parse("2026-12-02T09:00:00Z")
        val first = complete(ids[1]).award!!
        assertEquals(5, first.linkBonus)
        assertEquals(15, first.totalXp)
        assertEquals(0, complete(ids[2]).award!!.linkBonus)
        complete(ids[3])
        complete(ids[4])
        val fifth = complete(ids[5]).award!!
        assertEquals(5L, fifth.dailyOrdinal)
        assertEquals(2, fifth.comboBonus)
        assertEquals(10L + 15 + 10 + 10 + 10 + 12, snapshot().progression.lifetimeXp)
    }

    @Test
    fun aBackwardClockClampsUpdatedAtButKeepsTheRealCompletionTime() = runTest {
        repository.open()
        val (id) = add(1)
        val created = now.toEpochMilli()
        now = now.minusSeconds(86_400)

        val award = complete(id).award!!

        val todo = snapshot().completed.single()
        assertEquals(now.toEpochMilli(), todo.completedAt)
        assertEquals(created, todo.updatedAt)
        assertEquals(now.toEpochMilli(), award.awardedAt)
        assertEquals("2026-11-30", award.dayKey)
    }

    @Test
    fun concurrentCompletionsOfOneTaskCreateExactlyOneAward() = runTest {
        repository.open()
        val (id) = add(1)

        val results = (1..4).map { async { repository.setTodoCompleted(id, true) } }.awaitAll()

        assertEquals(1, results.count { it is CompletionResult.Completed && it.award != null })
        assertEquals(10L, snapshot().progression.lifetimeXp)
    }

    @Test
    fun anUnsupportedClockRejectsTheCompletion() = runTest {
        repository.open()
        val (id) = add(1)
        now = Instant.ofEpochMilli(-1)

        assertEquals(CompletionResult.UnsupportedClock, repository.setTodoCompleted(id, true))

        assertEquals(0L, snapshot().progression.lifetimeXp)
        assertEquals(1, snapshot().active.size)
    }

    @Test
    fun aMissingTaskIsAConflict() = runTest {
        repository.open()

        assertEquals(CompletionResult.Conflict, repository.setTodoCompleted("missing", true))
    }
}
