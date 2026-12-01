package stefankarger.mechatodo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** Parity with Web V1 tests/domain/capacity.spec.ts. */
class CapacityTest {
    @Test
    fun `capacity grows every five levels through the cap`() {
        val expected = mapOf(
            0L to 8, 4L to 8, 5L to 9, 9L to 9, 10L to 10, 35L to 15, 39L to 15,
            40L to 16, 41L to 16, 1_000L to 16, 115_101_208_233L to 16,
        )
        for ((level, capacity) in expected) assertEquals("level $level", capacity, activeCapacity(level))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `negative levels are rejected`() {
        activeCapacity(-1)
    }
}
