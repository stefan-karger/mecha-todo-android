package stefankarger.mechatodo.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.domain.progressionForTotalXp
import stefankarger.mechatodo.domain.totalXpForLevel
import java.io.File

@RunWith(AndroidJUnit4::class)
class RankIdentityTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun marshalDesignationIsSpokenOnceWithoutTheSeparator() {
        composeRule.setContent { MaterialTheme { Hud(progressionForTotalXp(totalXpForLevel(50))) } }

        composeRule.onNode(hasContentDescription("Level 50, Marshal, designation Alfa:", substring = true)).assertExists()
    }

    /**
     * Renders every base-rank badge with its pips at two sizes and saves the image to the app files
     * directory as badges.png, for visual review against the approved Web geometry.
     */
    @Test
    fun allBadgesRenderForReview() {
        val levels = listOf(0L, 6L, 12L, 18L, 24L, 25L, 30L, 39L, 40L, 300L)
        composeRule.setContent {
            MaterialTheme {
                Column(Modifier.testTag("badges").background(MaterialTheme.colorScheme.surface).padding(8.dp)) {
                    Row { levels.forEach { RankBadge(it, 32.dp, Modifier.padding(4.dp)) } }
                    Row { levels.take(5).forEach { RankBadge(it, 96.dp, Modifier.padding(4.dp)) } }
                    Row { levels.drop(5).forEach { RankBadge(it, 96.dp, Modifier.padding(4.dp)) } }
                }
            }
        }

        val bitmap = composeRule.onNodeWithTag("badges").captureToImage().asAndroidBitmap()
        val file = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "badges.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue(file.length() > 0)
    }
}
