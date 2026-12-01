package stefankarger.mechatodo.domain

/** Placement target for Active: 8 at level 0, one more every five levels, at most 16 (IDEA section 3.2). */
fun activeCapacity(level: Long): Int {
    require(level >= 0) { "Level must be nonnegative" }
    return minOf(8 + level / 5, 16L).toInt()
}
