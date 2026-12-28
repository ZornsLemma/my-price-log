package app.zornslemma.mypricelog

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import app.zornslemma.mypricelog.app.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A deliberately shallow smoke test of the home screen.
 *
 * It exists to catch the kind of breakage that stops the app coming up at all (a crash during
 * Application/Activity startup, a broken database query, a navigation or first-composition failure)
 * without pinning down the exact layout or data. It launches the real [MainActivity] through the
 * real [app.zornslemma.mypricelog.app.MyApplication], so it exercises first-run demo data seeding,
 * the Room flows and the home screen's "stay blank until the data arrives" startup behaviour.
 *
 * The assertions are intentionally data-agnostic: the menu button is part of the home screen
 * scaffold and is rendered regardless of what data the emulator currently holds, so the test is
 * equally valid on a fresh install and on a device with real data. We wait (rather than sleep)
 * because the home screen is blank until its data has loaded.
 */
@RunWith(AndroidJUnit4::class)
class HomeScreenSmokeTest {

    @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreenRendersAfterColdLaunch() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val menuDescription = context.getString(R.string.content_description_menu)
        val expandDescription = context.getString(R.string.content_description_expand)
        val noDataSetsMessage = context.getString(R.string.message_no_data_sets)
        val noDataSetSelectedMessage = context.getString(R.string.message_no_data_set_selected)

        // The home screen deliberately composes nothing until its data has loaded, so wait for the
        // top bar rather than asserting immediately. A generous timeout keeps this reliable on a
        // slow/cold emulator.
        composeTestRule.waitUntil(timeoutMillis = 20_000) {
            composeTestRule
                .onAllNodesWithContentDescription(menuDescription)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.onNodeWithContentDescription(menuDescription).assertIsDisplayed()

        // Once the scaffold is up, the content area shows either the store selector (a data set is
        // selected) or an explanatory message (no data set). Either is fine; assert that one of
        // them rendered so we know we got past the scaffold to the actual content.
        val contentShown =
            composeTestRule
                .onAllNodesWithContentDescription(expandDescription)
                .fetchSemanticsNodes()
                .isNotEmpty() ||
                composeTestRule
                    .onAllNodesWithText(noDataSetsMessage)
                    .fetchSemanticsNodes()
                    .isNotEmpty() ||
                composeTestRule
                    .onAllNodesWithText(noDataSetSelectedMessage)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
        assertTrue("Expected the home screen content to be rendered", contentShown)
    }
}
