package app.swipegallery

import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.swipegallery.app.MainActivity
import app.swipegallery.domain.format.Formatters
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** End-to-end flows on the generated demo library (see `DemoHooks`), in the device language. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
class SwipeGalleryUiTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @After
    fun tearDown() {
        scenario?.close()
    }

    private fun launch(vararg extras: Pair<String, Any>) {
        val intent =
            Intent(context, MainActivity::class.java)
                .putExtra("demo", true)
                .putExtra("demoRun", System.nanoTime().toString()) // a fresh library for every test
        extras.forEach { (key, value) ->
            when (value) {
                is Int -> intent.putExtra(key, value)
                is Boolean -> intent.putExtra(key, value)
                is String -> intent.putExtra(key, value)
            }
        }
        scenario = ActivityScenario.launch(intent)
    }

    private fun text(@StringRes id: Int, vararg args: Any) = context.getString(id, *args)

    private fun progress(done: Int, total: Int) = text(R.string.main_progress, Formatters.count(done), Formatters.count(total))

    private fun waitForText(value: String) = compose.waitUntilAtLeastOneExists(hasText(value), TIMEOUT)

    private fun waitForTag(tag: String) = compose.waitUntilAtLeastOneExists(hasTestTag(tag), TIMEOUT)

    private fun tap(tag: String) = compose.onNodeWithTag(tag).performClick()

    // Sorting

    @Test
    fun swipesDecideAndUndoButtonUndoes() {
        launch("demoCount" to 10)
        waitForTag("card")
        waitForText(progress(0, 10))

        compose.onNodeWithTag("card").performTouchInput { swipeRight() }
        waitForText(progress(1, 10))
        compose.onNodeWithTag("card").performTouchInput { swipeLeft() }
        waitForText(progress(2, 10))

        tap("undoButton")
        waitForText(progress(1, 10))
    }

    @Test
    fun buttonsDecide() {
        launch("demoCount" to 10)
        waitForTag("card")
        tap("deleteButton")
        waitForText(progress(1, 10))
        tap("deleteButton")
        waitForText(progress(2, 10))
        tap("keepButton")
        waitForText(progress(3, 10))
    }

    @Test
    fun lastCardShowsAllSorted() {
        launch("demoCount" to 2)
        waitForTag("card")
        tap("keepButton")
        waitForText(progress(1, 2))
        tap("keepButton")
        waitForText(text(R.string.all_done_title))
    }

    // Review sheet

    @Test
    fun deleteAllShowsDoneAndRemovesItems() {
        launch("demoPending" to 3)
        waitForText(progress(3, 24))
        tap("confirmButton")
        waitForTag("reviewDelete")
        tap("reviewDelete")

        waitForText(text(R.string.done_title))
        compose.onNodeWithText(text(R.string.done_cta)).performClick()
        waitForText(progress(0, 21))
    }

    @Test
    fun keepAllAsksAndReturnsItemsToSorting() {
        launch("demoPending" to 2)
        waitForText(progress(2, 24))
        tap("confirmButton")
        waitForTag("reviewKeep")
        tap("reviewKeep")
        waitForText(text(R.string.keep_alert_confirm))
        compose.onNodeWithText(text(R.string.keep_alert_confirm)).performClick()

        waitForText(progress(0, 24))
    }

    @Test
    fun deleteSelectedOnly() {
        launch("demoPending" to 3)
        waitForText(progress(3, 24))
        tap("confirmButton")
        waitForText(text(R.string.review_select))
        compose.onNodeWithText(text(R.string.review_select)).performClick()
        waitForTag("reviewItem")
        compose.onAllNodesWithTag("reviewItem").onFirst().performClick()
        tap("reviewDelete")

        waitForText(text(R.string.done_title))
        compose.onNodeWithText(text(R.string.done_cta)).performClick()
        waitForText(progress(2, 23))
    }

    // Albums

    @Test
    fun albumMenuSwitchesAlbums() {
        launch("demoAlbums" to true)
        waitForTag("card")
        tap("albumButton")
        waitForText("Trips")
        compose.onNodeWithText("Trips").performClick()
        waitForText(progress(0, 6))

        tap("albumButton")
        waitForText(text(R.string.album_all))
        compose.onNodeWithText(text(R.string.album_all)).performClick()
        waitForText(progress(0, 24))
    }

    // Access

    @Test
    fun onboardingAsksForAccess() {
        launch("demoAccess" to "NotDetermined")
        waitForText(text(R.string.onboarding_title))
        compose.onNodeWithText(text(R.string.onboarding_cta)).performClick()
        waitForTag("card")
    }

    @Test
    fun deniedAccessExplainsAndOffersSettings() {
        launch("demoAccess" to "Denied")
        waitForText(text(R.string.permission_denied_title))
        compose.onNodeWithText(text(R.string.permission_open_settings)).assertExists()
    }

    private companion object {
        const val TIMEOUT = 20_000L
    }
}
