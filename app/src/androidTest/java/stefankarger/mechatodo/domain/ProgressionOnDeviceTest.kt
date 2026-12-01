package stefankarger.mechatodo.domain

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** Runs the Web progression fixture on ART, whose Math.pow may differ from the JVM's. */
@RunWith(AndroidJUnit4::class)
class ProgressionOnDeviceTest {
    @Test
    fun everyThresholdAndLevelLookupMatchesTheWebFixture() {
        val lines = javaClass.classLoader!!.getResource("progression-v1.txt")!!.readText()
            .lines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split(" ") }
        assertEquals(lines.single { it[0] == "exponent" }[1].toDouble().toRawBits(), xpCurveExponent().toRawBits())
        for (line in lines) when (line[0]) {
            "threshold" -> assertEquals("level ${line[1]}", line[2].toLong(), totalXpForLevel(line[1].toLong()))
            "level" -> assertEquals("xp ${line[1]}", line[2].toLong(), levelForTotalXp(line[1].toLong()))
        }
    }
}
