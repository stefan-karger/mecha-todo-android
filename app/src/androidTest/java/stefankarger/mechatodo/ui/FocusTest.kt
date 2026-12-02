package stefankarger.mechatodo.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import org.junit.Assert.assertEquals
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

/** Focus moves to a stable control when the focused row leaves its section (IDEA section 10). */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class FocusTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ ->
            object : Statement() {
                override fun evaluate() {
                    resetAppData()
                    seedTasks(listOf("Water plants", "Send update"))
                    base.evaluate()
                }
            }
        }
        .around(composeRule)

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun waitFor(text: String, present: Boolean) = composeRule.waitUntil(10_000) {
        composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() == present
    }

    /** Keyboard users are not in touch mode; only then can clickable controls hold focus. */
    private fun keyboardMode() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.setInTouchMode(false)
        // A real key press leaves touch mode the way a keyboard user does; Shift alone changes nothing.
        instrumentation.sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_SHIFT_LEFT)
        composeRule.waitForIdle()
    }

    /** Requests focus until it holds; leaving touch mode can take a frame on older platforms. */
    private fun focus(node: SemanticsNodeInteraction) {
        composeRule.waitUntil(5_000) {
            node.performSemanticsAction(SemanticsActions.RequestFocus)
            node.fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true
        }
    }

    private fun activeHeader() = composeRule.onNode(hasText(string(R.string.section_active)), useUnmergedTree = false)

    @Test
    fun deletingTheFocusedRowMovesFocusToItsSectionHeader() {
        waitFor("Water plants", present = true)
        val delete = composeRule.onNode(hasContentDescription(string(R.string.delete_task, "Water plants")))
        keyboardMode()
        focus(delete)
        delete.performKeyInput { pressKey(Key.Enter) }

        waitFor("Water plants", present = false)
        composeRule.waitForIdle()
        activeHeader().assertIsFocused()
    }

    @Test
    fun completingTheFocusedRowMovesFocusToItsSectionHeader() {
        waitFor("Send update", present = true)
        val complete = composeRule.onNode(hasContentDescription(string(R.string.complete_task, "Send update")))
        keyboardMode()
        focus(complete)
        complete.performKeyInput { pressKey(Key.Enter) }

        waitFor("Send update", present = false)
        composeRule.waitForIdle()
        activeHeader().assertIsFocused()
    }

    @Test
    fun tabLeavesTheComposerWithoutTypingATab() {
        waitFor("Water plants", present = true)
        val composer = composeRule.onNode(hasSetTextAction() and hasText(string(R.string.composer_label)))
        keyboardMode()
        focus(composer)
        composer.performKeyInput { pressKey(Key.Tab) }

        composeRule.waitForIdle()
        composeRule.onNode(hasText(string(R.string.add)) and hasClickAction()).assertIsFocused()
        assertEquals("", composer.fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text ?: "")
    }
}
