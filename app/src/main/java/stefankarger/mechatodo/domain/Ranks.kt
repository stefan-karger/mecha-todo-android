package stefankarger.mechatodo.domain

/** The nine base ranks in order. Display names live in string resources (IDEA section 3.5). */
enum class BaseRank { Cadet, Specialist, Sergeant, Lieutenant, Captain, Major, Colonel, General, Marshal }

/** Spelling-alphabet designations, identical in every language. Spelling is canonical. */
val DESIGNATIONS = listOf(
    "Alfa", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot", "Golf", "Hotel", "India",
    "Juliett", "Kilo", "Lima", "Mike", "November", "Oscar", "Papa", "Quebec", "Romeo",
    "Sierra", "Tango", "Uniform", "Victor", "Whiskey", "X-ray", "Yankee", "Zulu",
)

private const val LEVELS_PER_BASE_RANK = 5
private const val MARSHAL_LEVEL = 40L
private const val FIRST_DESIGNATION_LEVEL = 50L
private const val LEVELS_PER_DESIGNATION = 10L
private const val FINAL_DESIGNATION_LEVEL = 300L

/** Rank and optional designation. Only Marshal from level 50 carries a designation. */
data class ProgressionIdentity(val rank: BaseRank, val designation: String?)

sealed interface NamedMilestone {
    val level: Long

    data class Rank(val rank: BaseRank, override val level: Long) : NamedMilestone
    data class Designation(val designation: String, override val level: Long) : NamedMilestone
}

fun identityForLevel(level: Long): ProgressionIdentity {
    require(level >= 0) { "Level must be nonnegative" }
    if (level < MARSHAL_LEVEL) return ProgressionIdentity(BaseRank.entries[(level / LEVELS_PER_BASE_RANK).toInt()], null)
    if (level < FIRST_DESIGNATION_LEVEL) return ProgressionIdentity(BaseRank.Marshal, null)
    val index = if (level >= FINAL_DESIGNATION_LEVEL) {
        DESIGNATIONS.lastIndex
    } else {
        ((level - FIRST_DESIGNATION_LEVEL) / LEVELS_PER_DESIGNATION).toInt()
    }
    return ProgressionIdentity(BaseRank.Marshal, DESIGNATIONS[index])
}

/** The next named rank or designation, or null at Zulu ("Named progression: Final"). */
fun nextNamedMilestone(level: Long): NamedMilestone? {
    require(level >= 0) { "Level must be nonnegative" }
    if (level < MARSHAL_LEVEL) {
        val next = (level / LEVELS_PER_BASE_RANK).toInt() + 1
        return NamedMilestone.Rank(BaseRank.entries[next], next.toLong() * LEVELS_PER_BASE_RANK)
    }
    if (level < FIRST_DESIGNATION_LEVEL) return NamedMilestone.Designation(DESIGNATIONS[0], FIRST_DESIGNATION_LEVEL)
    if (level >= FINAL_DESIGNATION_LEVEL) return null
    val next = ((level - FIRST_DESIGNATION_LEVEL) / LEVELS_PER_DESIGNATION).toInt() + 1
    return NamedMilestone.Designation(DESIGNATIONS[next], FIRST_DESIGNATION_LEVEL + next * LEVELS_PER_DESIGNATION)
}

/** Progress pips under a base-rank badge: level modulo five. Every Marshal has none. */
fun pipsForLevel(level: Long): Int = if (level >= MARSHAL_LEVEL) 0 else (level % LEVELS_PER_BASE_RANK).toInt()
