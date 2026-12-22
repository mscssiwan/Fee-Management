package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertTrue("Expected non-blank app_name", appName.isNotBlank())
    }

    @Test
    fun `main activity boots auth screen and navigates all tabs`() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("enter_demo_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("enter_demo_btn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithTag("nav_overdue").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("rail_overdue").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithTag("sidebar_overdue").fetchSemanticsNodes().isNotEmpty()
        }

        fun clickTab(suffix: String) {
            val navTag = "nav_$suffix"
            val railTag = "rail_$suffix"
            val sideTag = "sidebar_$suffix"
            when {
                composeRule.onAllNodesWithTag(navTag).fetchSemanticsNodes().isNotEmpty() ->
                    composeRule.onNodeWithTag(navTag).assertIsDisplayed().performClick()
                composeRule.onAllNodesWithTag(railTag).fetchSemanticsNodes().isNotEmpty() ->
                    composeRule.onNodeWithTag(railTag).assertIsDisplayed().performClick()
                else ->
                    composeRule.onNodeWithTag(sideTag).assertIsDisplayed().performClick()
            }
            composeRule.waitForIdle()
        }

        clickTab("classes")
        clickTab("ledger")
        clickTab("overdue")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("reminder_window_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reminder_window_banner").assertIsDisplayed()

        clickTab("admin")
        clickTab("dashboard")
        composeRule.onNodeWithTag("topbar_settings_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }
}
