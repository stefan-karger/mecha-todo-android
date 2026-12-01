package stefankarger.mechatodo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Parity with Web V1 progression. The fixture comes from the Web formula in Node
 * (app/src/test/fixtures/progression-v1.mjs): thresholds for levels 0 to 1,000, around every
 * power of two up to 2^37 and at the highest reachable level, plus level lookups at every
 * threshold and threshold minus one.
 */
class ProgressionTest {
    private val fixture = javaClass.classLoader!!.getResource("progression-v1.txt")!!.readText()
        .lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split(" ") }

    @Test
    fun `the exponent matches JavaScript bit for bit`() {
        val expected = fixture.single { it[0] == "exponent" }[1].toDouble()
        assertEquals(expected.toRawBits(), xpCurveExponent().toRawBits())
    }

    @Test
    fun `every threshold matches the Web formula`() {
        val thresholds = fixture.filter { it[0] == "threshold" }
        assertEquals(true, thresholds.size > 1_000)
        for ((_, level, xp) in thresholds) assertEquals("level $level", xp.toLong(), totalXpForLevel(level.toLong()))
    }

    @Test
    fun `every level lookup matches the Web search`() {
        for ((_, xp, level) in fixture.filter { it[0] == "level" }) {
            assertEquals("xp $xp", level.toLong(), levelForTotalXp(xp.toLong()))
        }
    }

    @Test
    fun `the spec table holds`() {
        val table = mapOf(
            0L to 0L, 1L to 10L, 2L to 20L, 3L to 36L, 4L to 54L, 5L to 75L, 10L to 205L, 20L to 546L,
            50L to 1_938L, 100L to 5_000L, 300L to 22_249L, 1_000L to 113_620L,
        )
        for ((level, xp) in table) assertEquals("level $level", xp, totalXpForLevel(level))
    }

    @Test
    fun `66 XP is level 4 with 12 of 21 XP`() {
        val progression = progressionForTotalXp(66)
        assertEquals(4L, progression.level)
        assertEquals(12L, progression.xpForCurrentLevel)
        assertEquals(21L, progression.xpForNextLevel)
    }

    @Test
    fun `the maximum supported XP has a next threshold beyond it`() {
        val progression = progressionForTotalXp(MAX_SUPPORTED_INTEGER)
        assertEquals(115_101_208_233L, progression.level)
        assertEquals(9_007_199_254_745_338L, progression.nextLevelXp)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `levels beyond the search bound are rejected`() {
        totalXpForLevel(MAX_THRESHOLD_LEVEL + 1)
    }
}
