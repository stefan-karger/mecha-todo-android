package stefankarger.mechatodo.domain

import kotlin.math.roundToLong

/** ln(499) / ln(99): 5,000 XP at level 100, equal to 500 base-only completions. */
private val XP_CURVE_EXPONENT = Math.log(499.0) / Math.log(99.0)

/**
 * Highest level whose threshold the search may evaluate. The level for the largest supported XP
 * is 115,101,208,233, so binary bracketing never passes 2^37, whose threshold still fits in Long.
 */
const val MAX_THRESHOLD_LEVEL = 1L shl 37

/**
 * Cumulative XP needed for [level], like Web V1's Math.round(10 * (1 + (level - 1)^p)).
 * Math.pow matches the Web fixture on the JVM and on Android; StrictMath.pow (fdlibm) differed by
 * one unit at levels from 2^36. roundToLong rounds ties toward positive infinity like JavaScript's
 * Math.round.
 */
fun totalXpForLevel(level: Long): Long {
    require(level in 0..MAX_THRESHOLD_LEVEL) { "Level out of range" }
    if (level == 0L) return 0
    return (10.0 * (1.0 + Math.pow((level - 1).toDouble(), XP_CURVE_EXPONENT))).roundToLong()
}

/** The greatest level whose threshold is at most [lifetimeXp], by bracketing and binary search. */
fun levelForTotalXp(lifetimeXp: Long): Long {
    require(isSupportedInteger(lifetimeXp)) { "Lifetime XP out of range" }
    var lower = 0L
    var upper = 1L
    while (totalXpForLevel(upper) <= lifetimeXp) {
        lower = upper
        upper *= 2
    }
    while (lower + 1 < upper) {
        val candidate = lower + (upper - lower) / 2
        if (totalXpForLevel(candidate) <= lifetimeXp) lower = candidate else upper = candidate
    }
    return lower
}

data class Progression(
    val level: Long,
    val lifetimeXp: Long,
    val currentLevelXp: Long,
    val nextLevelXp: Long,
) {
    /** XP earned inside the current level, shown in the HUD instead of Lifetime XP. */
    val xpForCurrentLevel: Long get() = lifetimeXp - currentLevelXp
    val xpForNextLevel: Long get() = nextLevelXp - currentLevelXp
    val progress: Float get() = (xpForCurrentLevel.toDouble() / xpForNextLevel).coerceIn(0.0, 1.0).toFloat()
}

fun progressionForTotalXp(lifetimeXp: Long): Progression {
    val level = levelForTotalXp(lifetimeXp)
    return Progression(level, lifetimeXp, totalXpForLevel(level), totalXpForLevel(level + 1))
}

/** Exposed for parity tests against the Web fixture. */
internal fun xpCurveExponent(): Double = XP_CURVE_EXPONENT
