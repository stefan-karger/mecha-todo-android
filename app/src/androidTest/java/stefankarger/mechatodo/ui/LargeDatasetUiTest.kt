package stefankarger.mechatodo.ui

import android.os.SystemClock
import android.util.Log
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Rule
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import stefankarger.mechatodo.MainActivity
import stefankarger.mechatodo.MechaTodoApplication
import stefankarger.mechatodo.R
import stefankarger.mechatodo.data.LargeFixture
import stefankarger.mechatodo.resetAppData
import java.time.LocalDate
import java.time.ZoneOffset

/** The real app starts on 10,000 tasks and 100,000 awards and pages its history without stalling. */
@RunWith(AndroidJUnit4::class)
class LargeDatasetUiTest {
    private val composeRule = createAndroidComposeRule<MainActivity>()

    @get:Rule
    val rules: TestRule = RuleChain
        .outerRule { base, _ ->
            object : Statement() {
                override fun evaluate() {
                    resetAppData()
                    val repository = ApplicationProvider.getApplicationContext<MechaTodoApplication>().repository
                    runBlocking { repository.open() }
                    repository.close()
                    LargeFixture.write(repository.databaseFile, todos = 10_000, awards = 100_000, today = LocalDate.now(ZoneOffset.UTC))
                    try {
                        base.evaluate()
                    } finally {
                        resetAppData()
                    }
                }
            }
        }
        .around(composeRule)

    private fun string(id: Int) = composeRule.activity.getString(id)

    private fun waitFor(text: String, timeout: Long = 30_000) =
        composeRule.waitUntil(timeout) { composeRule.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }

    @Test
    fun startsAndPagesTheCompletedHistory() {
        val start = SystemClock.elapsedRealtime()
        waitFor("Fixture task", timeout = 60_000)
        val ready = SystemClock.elapsedRealtime() - start

        val list = composeRule.onNode(hasScrollToNodeAction())
        list.performScrollToNode(hasText(string(R.string.section_completed)))
        composeRule.onNode(hasText(string(R.string.section_completed)) and hasClickAction()).performClick()
        val more = hasText(string(R.string.show_more_completed)) and hasClickAction()
        val paging = SystemClock.elapsedRealtime()
        // The button is the last list item, so it exists only after scrolling to it.
        repeat(10) {
            list.performScrollToNode(more)
            composeRule.onNode(more).performClick()
            composeRule.waitForIdle()
        }
        list.performScrollToNode(more)
        val pages = SystemClock.elapsedRealtime() - paging
        Log.i("LargeDataset", "UI: ready after $ready ms, 10 history pages in $pages ms")
    }
}
