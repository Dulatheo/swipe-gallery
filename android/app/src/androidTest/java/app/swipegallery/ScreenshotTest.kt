package app.swipegallery

import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.swipegallery.app.MainActivity
import app.swipegallery.domain.format.Formatters
import java.io.File
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Captures every screen on the demo library into the app's external files (`shots/`).
 * Runs only with the instrumentation argument `screenshots=1`; `variant` names the files.
 * Language, dark mode and font size are set on the device before the run (see README).
 */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class ScreenshotTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private val variant = InstrumentationRegistry.getArguments().getString("variant") ?: "default"

    @Before
    fun onlyOnDemand() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("screenshots") == "1")
    }

    private fun launch(vararg extras: Pair<String, Any>): ActivityScenario<MainActivity> {
        val intent = Intent(context, MainActivity::class.java).putExtra("demo", true).putExtra("demoRun", System.nanoTime().toString())
        extras.forEach { (key, value) ->
            when (value) {
                is Int -> intent.putExtra(key, value)
                is Boolean -> intent.putExtra(key, value)
                is String -> intent.putExtra(key, value)
            }
        }
        return ActivityScenario.launch(intent)
    }

    private fun snap(name: String) {
        Thread.sleep(SETTLE_MILLIS)
        compose.waitForIdle()
        // A system capture: PixelCopy (captureToImage) times out on emulators now and then.
        val bitmap = checkNotNull(instrumentation.uiAutomation.takeScreenshot()) { "no screenshot" }
        val dir = File(context.getExternalFilesDir(null), "shots").apply { mkdirs() }
        File(dir, "${name}_$variant.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun waitForTag(tag: String) = compose.waitUntilAtLeastOneExists(hasTestTag(tag), TIMEOUT)

    /** The library is loaded (buttons exist but do nothing before that). */
    private fun waitForProgress(done: Int, total: Int) = compose.waitUntilAtLeastOneExists(
        hasText(context.getString(R.string.main_progress, Formatters.count(done), Formatters.count(total))),
        TIMEOUT
    )

    @Test
    fun screens() {
        launch("demoPending" to 3, "demoAlbums" to true).use {
            waitForTag("card")
            snap("02-main")
            compose.onNodeWithTag("albumButton").performClick()
            snap("03-albums")
        }
        launch("demoCount" to 10).use {
            waitForProgress(0, 10)
            repeat(4) {
                compose.onNodeWithTag("keepButton").performClick()
                waitForProgress(it + 1, 10)
            }
            snap("04-video")
        }
        launch("demoPending" to 7).use {
            waitForProgress(7, 24)
            compose.onNodeWithTag("confirmButton").performClick()
            waitForTag("reviewKeep")
            snap("05-review")
            compose.onNodeWithTag("reviewKeep").performClick()
            snap("06-keepAlert")
        }
        launch("demoPending" to 7).use {
            waitForProgress(7, 24)
            compose.onNodeWithTag("confirmButton").performClick()
            val select = context.getString(R.string.review_select)
            compose.waitUntilAtLeastOneExists(hasText(select), TIMEOUT)
            compose.onNodeWithText(select).performClick()
            compose.onAllNodesWithTag("reviewItem").onFirst().performClick()
            snap("07-select")
            compose.onNodeWithTag("reviewDelete").performClick()
            compose.waitUntilAtLeastOneExists(hasText(context.getString(R.string.done_title)), TIMEOUT)
            snap("08-done")
        }
        launch("demoCount" to 2, "demoPending" to 1).use {
            waitForProgress(1, 2)
            compose.onNodeWithTag("keepButton").performClick()
            compose.waitUntilAtLeastOneExists(hasText(context.getString(R.string.all_done_title)), TIMEOUT)
            snap("09-allSorted")
        }
        for ((index, access) in listOf("NotDetermined", "Denied", "Limited").withIndex()) {
            launch("demoAccess" to access).use { snap("1${index + 1}-$access") }
        }
    }

    private companion object {
        const val TIMEOUT = 20_000L
        const val SETTLE_MILLIS = 1_500L
    }
}
