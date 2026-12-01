package stefankarger.mechatodo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Parity with Web V1 tests/domain/ranks.spec.ts and badge.spec.ts. */
class RanksTest {
    @Test
    fun `base ranks change every five levels and Marshal starts at 40`() {
        val expected = listOf(
            0L to BaseRank.Cadet, 4L to BaseRank.Cadet, 5L to BaseRank.Specialist, 9L to BaseRank.Specialist,
            10L to BaseRank.Sergeant, 15L to BaseRank.Lieutenant, 20L to BaseRank.Captain, 25L to BaseRank.Major,
            30L to BaseRank.Colonel, 35L to BaseRank.General, 39L to BaseRank.General, 40L to BaseRank.Marshal,
            49L to BaseRank.Marshal, 1_000_000L to BaseRank.Marshal,
        )
        for ((level, rank) in expected) assertEquals("level $level", rank, identityForLevel(level).rank)
    }

    @Test
    fun `designations start at 50, last ten levels each and end at Zulu`() {
        assertNull(identityForLevel(39).designation)
        assertNull(identityForLevel(49).designation)
        DESIGNATIONS.forEachIndexed { index, name ->
            val start = 50L + index * 10
            assertEquals(name, identityForLevel(start).designation)
            if (index < DESIGNATIONS.lastIndex) assertEquals(name, identityForLevel(start + 9).designation)
        }
        assertEquals("Zulu", identityForLevel(300).designation)
        assertEquals("Zulu", identityForLevel(115_101_208_233).designation)
    }

    @Test
    fun `designation spelling is canonical`() {
        assertEquals(26, DESIGNATIONS.size)
        assertEquals("Alfa", DESIGNATIONS[0])
        assertEquals("Juliett", DESIGNATIONS[9])
        assertEquals("X-ray", DESIGNATIONS[23])
        assertEquals("Zulu", DESIGNATIONS[25])
    }

    @Test
    fun `the next named milestone is the next rank, then each designation, then none`() {
        assertEquals(NamedMilestone.Rank(BaseRank.Specialist, 5), nextNamedMilestone(0))
        assertEquals(NamedMilestone.Rank(BaseRank.Marshal, 40), nextNamedMilestone(39))
        assertEquals(NamedMilestone.Designation("Alfa", 50), nextNamedMilestone(40))
        assertEquals(NamedMilestone.Designation("Bravo", 60), nextNamedMilestone(50))
        assertEquals(NamedMilestone.Designation("Zulu", 300), nextNamedMilestone(299))
        assertNull(nextNamedMilestone(300))
    }

    @Test
    fun `pips count levels within a base rank and Marshal has none`() {
        assertEquals(listOf(0, 1, 2, 3, 4, 0), (0L..5L).map(::pipsForLevel))
        assertEquals(4, pipsForLevel(39))
        assertEquals(0, pipsForLevel(40))
        assertEquals(0, pipsForLevel(44))
        assertEquals(0, pipsForLevel(53))
    }
}
