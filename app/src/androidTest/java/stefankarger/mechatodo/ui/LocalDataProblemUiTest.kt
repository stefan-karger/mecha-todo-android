package stefankarger.mechatodo.ui

import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import stefankarger.mechatodo.MainActivity
import stefankarger.mechatodo.MechaTodoApplication
import stefankarger.mechatodo.R
import stefankarger.mechatodo.resetAppData

@RunWith(AndroidJUnit4::class)
class LocalDataProblemUiTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    /** Puts a foreign file where the app keeps its database before the activity starts. */
    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ ->
            object : Statement() {
                override fun evaluate() {
                    resetAppData()
                    ApplicationProvider.getApplicationContext<MechaTodoApplication>()
                        .repository.databaseFile.writeText("This is not a database. ".repeat(20))
                    base.evaluate()
                }
            }
        }
        .around(composeRule)

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun waitForText(text: String) =
        composeRule.waitUntil(10_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun anUnreadableFileShowsTheProblemAndConfirmedErasureStartsFresh() {
        waitForText(string(R.string.local_data_problem))
        composeRule.onNodeWithText(string(R.string.local_data_problem_hint)).assertExists()

        composeRule.onNodeWithText(string(R.string.erase_local_data)).performClick()
        composeRule.onNodeWithText(string(R.string.erase_title)).assertExists()
        composeRule.onNode(hasText(string(R.string.erase_local_data)) and hasAnyAncestor(isDialog())).performClick()

        waitForText(string(R.string.empty_active))
        composeRule.onNodeWithText("LOCAL DATA ERASED").assertExists()
    }

    @Test
    fun cancellingTheConfirmationChangesNothing() {
        waitForText(string(R.string.local_data_problem))

        composeRule.onNodeWithText(string(R.string.erase_local_data)).performClick()
        composeRule.onNodeWithText(string(R.string.cancel)).performClick()

        composeRule.onNodeWithText(string(R.string.local_data_problem)).assertExists()
    }
}
