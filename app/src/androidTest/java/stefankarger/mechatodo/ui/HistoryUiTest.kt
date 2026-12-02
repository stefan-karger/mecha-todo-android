package stefankarger.mechatodo.ui

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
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
import stefankarger.mechatodo.seedTasks

@RunWith(AndroidJUnit4::class)
class HistoryUiTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    /** Eight Active tasks and 21 Standby tasks, seeded before the activity starts. */
    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ ->
            object : Statement() {
                override fun evaluate() {
                    resetAppData()
                    seedTasks((1..29).map { "Task %02d".format(it) })
                    base.evaluate()
                }
            }
        }
        .around(composeRule)

    private fun string(id: Int) = composeRule.activity.getString(id)

    @Test
    fun standbyLoadsTwentyAndShowMoreRevealsTheRest() {
        composeRule.waitUntil(10_000) { composeRule.onAllNodes(hasText("Task 01")).fetchSemanticsNodes().isNotEmpty() }
        val list = composeRule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText(string(R.string.section_standby)))
        composeRule.onNodeWithText("21").assertExists()
        composeRule.onNodeWithText(string(R.string.section_standby)).performClick()

        // Opening Standby reloads the list, so the button can be briefly absent after the scroll.
        composeRule.waitUntil(10_000) {
            list.performScrollToNode(hasText(string(R.string.show_more_standby)))
            composeRule.onAllNodesWithText(string(R.string.show_more_standby)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Task 29").assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.show_more_standby)).performClick()

        list.performScrollToNode(hasText("Task 29"))
        composeRule.onNodeWithText(string(R.string.show_more_standby)).assertDoesNotExist()
    }
}
