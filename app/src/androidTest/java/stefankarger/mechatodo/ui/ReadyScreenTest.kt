package stefankarger.mechatodo.ui

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.MainActivity
import stefankarger.mechatodo.R

@RunWith(AndroidJUnit4::class)
class ReadyScreenTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun appOpensItsStorageAndShowsTheEmptyActiveSection() {
        val empty = composeRule.activity.getString(R.string.empty_active)

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(androidx.compose.ui.test.hasText(empty)).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithText(composeRule.activity.getString(R.string.section_active)).assertExists()
    }
}
