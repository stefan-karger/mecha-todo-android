package stefankarger.mechatodo.domain

import java.time.Instant
import java.time.ZoneId

/** Largest stored integer the product supports, equal to JavaScript's Number.MAX_SAFE_INTEGER. */
const val MAX_SUPPORTED_INTEGER = 9_007_199_254_740_991L

fun isSupportedInteger(value: Long): Boolean = value in 0..MAX_SUPPORTED_INTEGER

/**
 * A clock reading is supported when it is a storable timestamp and its local date has a
 * four-digit year, so every day key written from it stays valid (IDEA section 4).
 */
fun isSupportedClock(epochMillis: Long, zone: ZoneId): Boolean {
    if (!isSupportedInteger(epochMillis)) return false
    val year = Instant.ofEpochMilli(epochMillis).atZone(zone).year
    return year in 0..9999
}
