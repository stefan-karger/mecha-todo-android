package stefankarger.mechatodo.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** Parity with Web V1 tests/domain/rewards.spec.ts and IDEA section 3.3. */
class RewardsTest {
    @Test
    fun `every ordinal through 25 gets the base award and the exact combo`() {
        val combos = mapOf(5L to 2, 10L to 4, 15L to 6, 20L to 8)
        for (ordinal in 1L..25L) {
            val award = calculateAward(todayMaxOrdinal = ordinal - 1, yesterdayHasAward = false)
            assertEquals(ordinal, award.dailyOrdinal)
            assertEquals(10, award.baseXp)
            assertEquals(0, award.linkBonus)
            assertEquals("ordinal $ordinal", combos[ordinal] ?: 0, award.comboBonus)
            assertEquals(10 + (combos[ordinal] ?: 0), award.totalXp)
        }
    }

    @Test
    fun `link applies only to the first award of today after an award yesterday`() {
        assertEquals(AwardValues(1, 10, 5, 0), calculateAward(0, yesterdayHasAward = true))
        assertEquals(AwardValues(2, 10, 0, 0), calculateAward(1, yesterdayHasAward = true))
        assertEquals(AwardValues(1, 10, 0, 0), calculateAward(0, yesterdayHasAward = false))
    }

    @Test
    fun `link and combo never meet in one award`() {
        for (ordinal in 0L..30L) {
            val award = calculateAward(ordinal, yesterdayHasAward = true)
            assertEquals(false, award.linkBonus > 0 && award.comboBonus > 0)
        }
    }

    @Test
    fun `the ordinal follows the highest stored ordinal across gaps`() {
        assertEquals(AwardValues(5, 10, 0, 2), calculateAward(todayMaxOrdinal = 4, yesterdayHasAward = false))
        assertEquals(AwardValues(8, 10, 0, 0), calculateAward(todayMaxOrdinal = 7, yesterdayHasAward = false))
    }

    @Test
    fun `day keys are fixed width and yesterday is calendar based`() {
        assertEquals("2026-03-01", dayKey(LocalDate.of(2026, 3, 1)))
        assertEquals("2024-02-29", yesterdayKey(LocalDate.of(2024, 3, 1)))
        assertEquals("2025-12-31", yesterdayKey(LocalDate.of(2026, 1, 1)))
        assertEquals("0001-01-01", dayKey(LocalDate.of(1, 1, 1)))
        assertEquals("9999-12-31", dayKey(LocalDate.of(9999, 12, 31)))
    }

    @Test
    fun `yesterday is right across a daylight saving change`() {
        // Europe/Berlin springs forward on 2026-03-29; that day has 23 hours.
        assertEquals("2026-03-29", yesterdayKey(LocalDate.of(2026, 3, 30)))
        assertEquals("2026-10-24", yesterdayKey(LocalDate.of(2026, 10, 25)))
    }

    @Test
    fun `link is ready before the first award of a day that follows a day with awards`() {
        assertEquals(DailyIndicators(LinkState.Ready, null), dailyIndicators(0, false, yesterdayHasAward = true))
        assertEquals(DailyIndicators(null, null), dailyIndicators(0, false, yesterdayHasAward = false))
    }

    @Test
    fun `link stays active all day and the combo hint shows alongside it`() {
        assertEquals(DailyIndicators(LinkState.Active, null), dailyIndicators(1, true, true))
        assertEquals(DailyIndicators(LinkState.Active, 5), dailyIndicators(4, true, true))
    }

    @Test
    fun `the combo hint shows only one short of a milestone and never after 20`() {
        val hints = (0L..25L).associateWith { dailyIndicators(it, false, false).comboTarget }
        assertEquals(mapOf(4L to 5L, 9L to 10L, 14L to 15L, 19L to 20L), hints.filterValues { it != null })
    }

    @Test
    fun `the combo hint follows the highest ordinal, so a gap cannot promise a bonus`() {
        // Awards with ordinals 1, 2 and 4 exist: the next ordinal is 5, so COMBO 4/5 is true.
        assertEquals(5L, dailyIndicators(4, false, false).comboTarget)
        // Awards with ordinals 1 to 3 and 5 exist: the next ordinal is 6, which earns nothing.
        assertEquals(null, dailyIndicators(5, false, false).comboTarget)
    }
}
