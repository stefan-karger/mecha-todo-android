package stefankarger.mechatodo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.domain.DailyIndicators
import stefankarger.mechatodo.domain.LinkState

@RunWith(AndroidJUnit4::class)
class DailyIndicatorRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun linkAndComboStayVisibleSideBySideOrWrappedInANarrowWindow() {
        composeRule.setContent {
            MaterialTheme {
                Box(Modifier.width(140.dp)) { DailyIndicatorRow(DailyIndicators(LinkState.Active, 5)) }
            }
        }

        composeRule.onNodeWithText("LINK ACTIVE").assertIsDisplayed()
        composeRule.onNodeWithText("COMBO 4/5").assertIsDisplayed()
    }
}
