package stefankarger.mechatodo.ui

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import stefankarger.mechatodo.MainActivity
import stefankarger.mechatodo.R
import stefankarger.mechatodo.resetAppData

/** The inline editor and its interruption guard (IDEA section 9, Q4 and Q13). */
@RunWith(AndroidJUnit4::class)
class InlineEditTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ -> object : Statement() { override fun evaluate() { resetAppData(); base.evaluate() } } }
        .around(composeRule)

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.waitForText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun AndroidComposeTestRule<ActivityScenarioRule<MainActivity>, MainActivity>.waitForNoText(text: String) =
        waitUntil(timeoutMillis = 10_000) { onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }

    /** Scrolls the task list to [text] first: on small screens the open keyboard can push a row out of the list. */
    private fun task(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(text))
        return composeRule.onNodeWithText(text)
    }

    private fun editor(task: String) = composeRule.onNode(hasSetTextAction() and hasText(string(R.string.edit_task, task)))

    @Before
    fun addTwoTasks() {
        composeRule.waitForText(string(R.string.empty_active))
        val composer = composeRule.onNode(hasSetTextAction() and hasText(string(R.string.composer_label)))
        for (task in listOf("Water plants", "Send update")) {
            composer.performTextInput(task)
            composer.performImeAction()
            composeRule.waitForText(task)
        }
    }

    @Test
    fun tappingATaskOpensTheEditorAndDoneSaves() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("Water the plants")
        editor("Water plants").performImeAction()

        composeRule.waitForText("Water the plants")
        composeRule.waitForNoText(string(R.string.save))
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun escapeDiscardsWithoutAsking() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("Changed")
        editor("Water plants").performKeyInput { pressKey(Key.Escape) }

        composeRule.waitForNoText(string(R.string.save))
        composeRule.onNodeWithText("Water plants").assertExists()
        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertDoesNotExist()
    }

    @Test
    fun anUnchangedEditorNeedsNoGuard() {
        composeRule.onNodeWithText("Water plants").performClick()
        task("Send update").performClick()

        editor("Send update").assertExists()
        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertDoesNotExist()
    }

    @Test
    fun aChangedEditorAsksBeforeAnotherEditorOpens() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("Changed")
        task("Send update").performClick()

        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertExists()
        composeRule.onNodeWithText(string(R.string.keep_editing)).performClick()
        editor("Water plants").assertExists()

        task("Send update").performClick()
        composeRule.onNodeWithText(string(R.string.discard)).performClick()
        editor("Send update").assertExists()
        composeRule.onNodeWithText("Water plants").assertExists()
    }

    @Test
    fun savingFromTheGuardThenCompletesTheEditedTask() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("Water the plants")
        composeRule.onNode(hasContentDescription(string(R.string.complete_task, "Water plants"))).performClick()

        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertExists()
        composeRule.onNode(hasText(string(R.string.save)) and hasAnyAncestor(isDialog())).performClick()

        composeRule.waitForText("TASK COMPLETE · +10 XP · LEVEL 1")
        composeRule.onNodeWithText("Water the plants").assertDoesNotExist()
    }

    @Test
    fun anEmptyEditShowsTheErrorAndKeepsTheEditor() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("   ")
        editor("Water plants").performImeAction()

        composeRule.waitForText(string(R.string.error_empty))
        editor("Water plants").assertExists()
    }

    @Test
    fun deletingShowsALabelledUndoThatRestoresTheTask() {
        composeRule.onNode(hasContentDescription(string(R.string.delete_task, "Water plants"))).performClick()

        composeRule.waitForText(string(R.string.deleted_label, "Water plants"))
        composeRule.onNodeWithText("TASK DELETED").assertExists()
        composeRule.onNode(hasContentDescription(string(R.string.undo_delete_of, "Water plants"))).performClick()

        composeRule.waitForText("TASK RESTORED")
        composeRule.onNodeWithText("Water plants").assertExists()
    }

    @Test
    fun deletingAChangedEditedTaskAsksFirst() {
        composeRule.onNodeWithText("Water plants").performClick()
        editor("Water plants").performTextReplacement("Changed")
        composeRule.onNode(hasContentDescription(string(R.string.delete_task, "Water plants"))).performClick()

        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertExists()
        composeRule.onNodeWithText(string(R.string.discard)).performClick()

        composeRule.waitForText(string(R.string.deleted_label, "Water plants"))
    }
}
