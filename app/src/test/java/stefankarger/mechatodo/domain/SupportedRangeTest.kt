package stefankarger.mechatodo.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class SupportedRangeTest {
    private val utc = ZoneOffset.UTC

    @Test
    fun `integers from zero to the safe maximum are supported`() {
        assertTrue(isSupportedInteger(0))
        assertTrue(isSupportedInteger(MAX_SUPPORTED_INTEGER))
        assertFalse(isSupportedInteger(-1))
        assertFalse(isSupportedInteger(MAX_SUPPORTED_INTEGER + 1))
    }

    @Test
    fun `a clock before the epoch is unsupported`() {
        assertTrue(isSupportedClock(0, utc))
        assertFalse(isSupportedClock(-1, utc))
    }

    @Test
    fun `the last millisecond of year 9999 is supported in its zone`() {
        val last = Instant.parse("9999-12-31T23:59:59.999Z").toEpochMilli()
        assertTrue(isSupportedClock(last, utc))
        assertFalse(isSupportedClock(last + 1, utc))
    }

    @Test
    fun `the local year decides, not the UTC year`() {
        val utcNoon = Instant.parse("9999-12-31T12:00:00Z").toEpochMilli()
        assertTrue(isSupportedClock(utcNoon, utc))
        assertFalse(isSupportedClock(utcNoon, ZoneId.of("Pacific/Kiritimati")))
    }

    @Test
    fun `the safe integer maximum is beyond the supported calendar`() {
        assertFalse(isSupportedClock(MAX_SUPPORTED_INTEGER, utc))
    }
}
