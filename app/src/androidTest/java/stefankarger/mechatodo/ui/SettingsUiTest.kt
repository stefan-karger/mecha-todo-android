package stefankarger.mechatodo.ui

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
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

/** Settings over the task screen (IDEA section 9) and state that survives a configuration change. */
@RunWith(AndroidJUnit4::class)
class SettingsUiTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ -> object : Statement() { override fun evaluate() { resetAppData(); base.evaluate() } } }
        .around(composeRule)

    private fun string(id: Int, vararg args: Any) = composeRule.activity.getString(id, *args)

    private fun waitForText(text: String) =
        composeRule.waitUntil(10_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isNotEmpty() }

    private fun waitForNoText(text: String) =
        composeRule.waitUntil(10_000) { composeRule.onAllNodes(hasText(text)).fetchSemanticsNodes().isEmpty() }

    private val composer get() = composeRule.onNode(hasSetTextAction() and hasText(string(R.string.composer_label)))

    private fun openSettings() {
        composeRule.onNodeWithContentDescription(string(R.string.settings)).performClick()
        waitForText(string(R.string.progression))
    }

    /** Scrolls the Settings column to the first node containing [text] and returns that node. */
    private fun scrollTo(text: String): SemanticsNodeInteraction {
        composeRule.onNode(hasScrollAction() and hasAnyAncestor(isDialog())).performScrollToNode(hasText(text, substring = true))
        return composeRule.onAllNodes(hasText(text, substring = true) and hasAnyAncestor(isDialog())).onFirst()
    }

    private fun eraseButtons() =
        composeRule.onAllNodes(hasText(string(R.string.erase_local_data)) and hasClickAction() and hasAnyAncestor(isDialog()))

    @Before
    fun addATask() {
        waitForText(string(R.string.empty_active))
        composer.performTextInput("Water plants")
        composer.performImeAction()
        waitForText("Water plants")
    }

    @Test
    fun settingsShowsProgressionDataPolicySupportAndVersions() {
        openSettings()

        composeRule.onNodeWithText(string(R.string.rank_cadet)).assertExists()
        composeRule.onNodeWithText(string(R.string.lifetime_xp)).assertExists()
        composeRule.onNodeWithText(string(R.string.next_rank)).assertExists()
        // The long sections start closed, so every section heading is reachable without their text.
        composeRule.onNodeWithText(string(R.string.device_local_data_1)).assertDoesNotExist()
        composeRule.onNodeWithText("Stefan Eideloth-Karger", substring = true).assertDoesNotExist()
        scrollTo(string(R.string.device_local_data)).performClick()
        scrollTo(string(R.string.device_local_data_1)).assertExists()
        scrollTo(string(R.string.privacy_policy)).performClick()
        scrollTo("Stefan Eideloth-Karger").assertExists()
        scrollTo(string(R.string.open_policy_online)).assertExists()
        scrollTo(string(R.string.support)).performClick()
        scrollTo(string(R.string.support_text, "support@stefan-karger.de")).assertExists()
        scrollTo(string(R.string.versions)).performClick()
        scrollTo(string(R.string.version_schema)).assertExists()
        eraseButtons().onFirst().performScrollTo().performClick()
        scrollTo(string(R.string.erase_settings_text)).assertExists()
    }

    @Test
    fun closeAndBackLeaveAnOpenEditorAsItWas() {
        composeRule.onNodeWithText("Water plants").performClick()
        val editor = composeRule.onNode(hasSetTextAction() and hasText(string(R.string.edit_task, "Water plants")))
        editor.performTextInput(" today")

        openSettings()
        composeRule.onNodeWithContentDescription(string(R.string.close_settings)).performClick()
        waitForNoText(string(R.string.progression))
        composeRule.onNodeWithText("Water plants today").assertExists()

        openSettings()
        // The editor got focus back, so its keyboard may be open: the first Back then closes the keyboard.
        repeat(2) {
            if (composeRule.onAllNodes(hasText(string(R.string.progression))).fetchSemanticsNodes().isNotEmpty()) {
                Espresso.pressBack()
                composeRule.waitForIdle()
            }
        }
        waitForNoText(string(R.string.progression))
        composeRule.onNodeWithText("Water plants today").assertExists()
        composeRule.onNodeWithText(string(R.string.unsaved_title)).assertDoesNotExist()
    }

    @Test
    fun erasingFromSettingsStartsFresh() {
        openSettings()
        eraseButtons().onFirst().performScrollTo().performClick() // Opens the section.
        eraseButtons().onLast().performScrollTo().performClick()
        waitForText(string(R.string.erase_title))
        // The confirming button belongs to the dialog above Settings, so it comes last.
        eraseButtons().onLast().performClick()

        waitForText("LOCAL DATA ERASED")
        composeRule.onNodeWithText(string(R.string.progression)).assertDoesNotExist()
        composeRule.onNodeWithText("Water plants").assertDoesNotExist()
        composeRule.onNodeWithText(string(R.string.empty_active)).assertExists()
    }

    @Test
    fun aConfigurationChangeKeepsTypedInputLiveUndoAndOpenSettings() = withLongActionTimeout {
        composer.performTextInput("Half typed")
        composeRule.onNode(hasContentDescription(string(R.string.delete_task, "Water plants"))).performClick()
        waitForText("TASK DELETED")
        openSettings()

        composeRule.activityRule.scenario.recreate()

        waitForText(string(R.string.progression))
        composeRule.onNodeWithContentDescription(string(R.string.close_settings)).performClick()
        waitForNoText(string(R.string.progression))
        composeRule.onNodeWithText("Half typed").assertExists()
        composeRule.onNode(hasContentDescription(string(R.string.undo_delete_of, "Water plants"))).performClick()
        waitForText("Water plants")
    }

    /**
     * Raises the system "time to take action" accessibility setting, which the Undo deadline
     * follows, so a slow emulator cannot let the offer expire mid-test.
     */
    private fun withLongActionTimeout(block: () -> Unit) {
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.executeShellCommand("settings put secure accessibility_interactive_ui_timeout_ms 60000").close()
        try {
            block()
        } finally {
            automation.executeShellCommand("settings delete secure accessibility_interactive_ui_timeout_ms").close()
        }
    }
}
