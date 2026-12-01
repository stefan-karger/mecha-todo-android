package stefankarger.mechatodo.ui

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import stefankarger.mechatodo.MainActivity
import stefankarger.mechatodo.R
import stefankarger.mechatodo.resetAppData

@RunWith(AndroidJUnit4::class)
class ReadyScreenTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    /** Resets the app's database before the activity starts. */
    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ -> object : Statement() { override fun evaluate() { resetAppData(); base.evaluate() } } }
        .around(composeRule)

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun appOpensItsStorageAndShowsTheEmptyActiveSection() {
        composeRule.waitForText(string(R.string.empty_active))

        composeRule.onNodeWithText(string(R.string.section_active)).assertExists()
        composeRule.onNodeWithText("0 / 8").assertExists()
    }

    @Test
    fun addingNineTasksPutsTheNinthIntoStandby() {
        composeRule.waitForText(string(R.string.empty_active))

        repeat(9) { index ->
            composeRule.onNode(hasSetTextAction()).performTextInput("Task number $index")
            composeRule.onNodeWithText(string(R.string.add)).performClick()
            composeRule.waitForText(if (index < 8) "${index + 1} / 8" else string(R.string.feedback_added_standby))
        }

        composeRule.onNodeWithText("Task number 8").assertDoesNotExist()
        val list = composeRule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText(string(R.string.section_standby)))
        composeRule.onNodeWithText(string(R.string.section_standby)).performClick()
        list.performScrollToNode(hasText("Task number 8"))
        composeRule.onNodeWithText("Task number 8").assertExists()
        composeRule.onNodeWithText("8 / 8").assertExists()
    }

    @Test
    fun anEmptyTaskShowsTheValidationMessageAndKeepsInput() {
        composeRule.waitForText(string(R.string.empty_active))

        composeRule.onNode(hasSetTextAction()).performTextInput("   ")
        composeRule.onNodeWithText(string(R.string.add)).performClick()

        composeRule.waitForText(string(R.string.error_empty))
        composeRule.onNodeWithText(string(R.string.empty_active)).assertExists()
    }
}
