package stefankarger.mechatodo

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import stefankarger.mechatodo.data.StoreFixture
import java.time.LocalDate
import java.time.ZoneId

/**
 * Not a check: seeds the installed app with the store-screenshot data (ticket 18). Run it alone
 * with the APKs left installed, then open the app and capture:
 *
 *   gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=stefankarger.mechatodo.StoreScreenshotSeed
 *     -Pandroid.testInstrumentationRunnerArguments.storeLanguage=de -Pandroid.testInstrumentationRunnerArguments.storeScenario=Full
 *     -Pandroid.injected.androidTest.leaveApksInstalledAfterRun=true
 */
@RunWith(AndroidJUnit4::class)
class StoreScreenshotSeed {
    @Test
    fun seed() {
        val language = InstrumentationRegistry.getArguments().getString("storeLanguage") ?: "en"
        val texts = if (language == "de") StoreFixture.German else StoreFixture.English
        val scenario = StoreFixture.Scenario.valueOf(InstrumentationRegistry.getArguments().getString("storeScenario") ?: "Day")
        resetAppData()
        val repository = ApplicationProvider.getApplicationContext<MechaTodoApplication>().repository
        runBlocking { repository.open() }
        repository.close()
        val zone = ZoneId.systemDefault()
        StoreFixture.write(repository.databaseFile, texts, scenario, LocalDate.now(zone), zone, System.currentTimeMillis())
    }
}
