package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
    fun `clean workspace boots empty, navigates tabs, adds class and student, searches, and deletes`() {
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

        // Verify all tabs load and Dashboard starts completely empty (no pre-filled sample students)
        clickTab("ledger")
        clickTab("overdue")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("reminder_window_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reminder_window_banner").assertIsDisplayed()
        clickTab("admin")
        clickTab("dashboard")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("0 students", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Create Class 5 - A in Classes tab
        clickTab("classes")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("classes_add_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("classes_add_btn").performClick()
        composeRule.onNodeWithTag("new_class_name_input").performTextInput("Class 5")
        composeRule.onNodeWithTag("new_class_fee_input").performTextClearance()
        composeRule.onNodeWithTag("new_class_fee_input").performTextInput("1500")
        composeRule.onNodeWithTag("confirm_new_class_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("class_section_card_class 5|A").fetchSemanticsNodes().isNotEmpty()
        }

        // Add student with Admission Number in Ledger tab
        clickTab("ledger")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_student_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_student_btn").performClick()
        composeRule.onNodeWithTag("add_student_name_input").performTextInput("Rohan Sharma")
        composeRule.onNodeWithTag("add_student_adm_input").performTextInput("ADM-2026-09")
        composeRule.onNodeWithTag("add_student_parent_input").performTextInput("Rajesh Sharma")
        composeRule.onNodeWithTag("add_student_mobile_input").performTextInput("9876543210")
        composeRule.onNodeWithTag("add_student_class_input").performTextClearance()
        composeRule.onNodeWithTag("add_student_class_input").performTextInput("Class 5")
        composeRule.onNodeWithTag("add_student_fee_input").performTextClearance()
        composeRule.onNodeWithTag("add_student_fee_input").performTextInput("1500")
        composeRule.onNodeWithTag("confirm_add_student_btn").performClick()
        composeRule.waitForIdle()

        // Dashboard universal search by Admission No, Father Name, and Mobile Number
        clickTab("dashboard")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dashboard_search_input").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("dashboard_search_input").performTextInput("ADM-2026-09")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("1 matching student(s)", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_search_clear_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_search_input").performTextClearance()
        composeRule.onNodeWithTag("dashboard_search_input").performTextInput("Rajesh")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("1 matching student(s)", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_search_clear_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dashboard_search_input").performTextClearance()
        composeRule.onNodeWithTag("dashboard_search_input").performTextInput("9876543210")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("1 matching student(s)", substring = true).fetchSemanticsNodes().isNotEmpty()
        }

        // Scroll search result card above bottom bar and delete student directly
        composeRule.onNodeWithTag("dashboard_search_input").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_delete_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("confirm_delete_student_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("confirm_delete_student_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("dashboard_search_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("dashboard_search_clear_btn").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("0 students", substring = true).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
