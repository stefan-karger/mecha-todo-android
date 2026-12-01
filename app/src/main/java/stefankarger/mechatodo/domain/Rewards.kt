package stefankarger.mechatodo.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Reward rules version 1 (Web V1 src/config/rules-v1.ts). They never change for stored awards. */
object RewardRulesV1 {
    const val VERSION = 1
    const val BASE_XP = 10
    const val LINK_BONUS = 5
    val COMBO_BONUS: Map<Long, Int> = mapOf(5L to 2, 10L to 4, 15L to 6, 20L to 8)
}

/** The values of one new completion award, before it is stored. */
data class AwardValues(
    val dailyOrdinal: Long,
    val baseXp: Int,
    val linkBonus: Int,
    val comboBonus: Int,
) {
    val totalXp: Int get() = baseXp + linkBonus + comboBonus
}

/**
 * Calculates a first-completion award (IDEA section 3.3). The ordinal follows today's highest
 * stored ordinal, not the number of awards, because valid data can contain gaps.
 */
fun calculateAward(todayMaxOrdinal: Long, yesterdayHasAward: Boolean): AwardValues {
    val ordinal = todayMaxOrdinal + 1
    return AwardValues(
        dailyOrdinal = ordinal,
        baseXp = RewardRulesV1.BASE_XP,
        linkBonus = if (ordinal == 1L && yesterdayHasAward) RewardRulesV1.LINK_BONUS else 0,
        comboBonus = RewardRulesV1.COMBO_BONUS[ordinal] ?: 0,
    )
}

/** Fixed Gregorian YYYY-MM-DD key, independent of the user's locale and calendar. */
fun dayKey(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)

/** The previous calendar day, safe across daylight-saving changes. */
fun yesterdayKey(date: LocalDate): String = dayKey(date.minusDays(1))

enum class LinkState { Ready, Active }

/** What the HUD shows for today: LINK state and the upcoming COMBO milestone, independently. */
data class DailyIndicators(val link: LinkState?, val comboTarget: Long?)

/**
 * LINK READY when yesterday has an award and today has none; LINK ACTIVE when an award today has
 * LINK. The COMBO hint uses today's highest stored ordinal, so a valid gap never promises a bonus
 * the next completion would not earn (IDEA section 4, Q16). Both can show together (Q7).
 */
fun dailyIndicators(todayMaxOrdinal: Long, todayHasLinkAward: Boolean, yesterdayHasAward: Boolean): DailyIndicators {
    val link = when {
        todayHasLinkAward -> LinkState.Active
        todayMaxOrdinal == 0L && yesterdayHasAward -> LinkState.Ready
        else -> null
    }
    val next = todayMaxOrdinal + 1
    return DailyIndicators(link, if (RewardRulesV1.COMBO_BONUS.containsKey(next)) next else null)
}
