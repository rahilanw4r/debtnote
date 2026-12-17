package com.bootscreen.debtnote

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainNavigationTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun onboardingNavigationAndAddEntryControlsWork() {
        // CI runs on a software-emulated CPU, so the first screen and database can be very slow.
        clickText("Continue", timeoutMillis = FIRST_SCREEN_TIMEOUT_MS)
        clickText("Get started")
        assertTextEventually("Your money, at a glance", timeoutMillis = FIRST_SCREEN_TIMEOUT_MS)

        clickText("Borrowed")
        assertTextEventually("Nothing borrowed yet")
        clickDescription("Add entry")
        assertTextEventually("Add borrowed money")
        clickText("Cancel")

        clickText("Lent")
        assertTextEventually("No money lent yet")

        waitForText("Calendar")
        composeRule.onAllNodesWithText("Calendar").onLast().performClick()
        assertTextEventually("See what is due and when.")

        clickDescription("Settings")
        assertTextEventually("Privacy & security")

        // Exercise instant Dark (AMOLED) mode transition and restore the system theme.
        clickText("Dark")
        assertTextEventually("About DebtNote")
        clickText("System default")

        clickText("Privacy policy")
        assertTextEventually("DebtNote is designed to keep your financial records on your device.")
        clickText("Close")

        clickText("Developer information")
        assertTextEventually("Developer: Rahil Anwar")
        clickText("Close")
    }

    private fun waitForText(text: String, timeoutMillis: Long = STEP_TIMEOUT_MS) {
        try {
            composeRule.waitUntil(timeoutMillis) {
                composeRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            throw AssertionError("Timed out after ${timeoutMillis}ms waiting for text \"$text\"", e)
        }
    }

    private fun assertTextEventually(text: String, timeoutMillis: Long = STEP_TIMEOUT_MS) {
        waitForText(text, timeoutMillis)
        scrollToIfScrollable(text)
        composeRule.onNodeWithText(text).assertIsDisplayed()
    }

    private fun clickText(text: String, timeoutMillis: Long = STEP_TIMEOUT_MS) {
        waitForText(text, timeoutMillis)
        scrollToIfScrollable(text)
        composeRule.onNodeWithText(text).performClick()
    }

    /** Scrolls only on screens with a scroll container (e.g. Settings); onboarding and dialogs do not scroll. */
    private fun scrollToIfScrollable(text: String) {
        try {
            composeRule.onNodeWithText(text).performScrollTo()
        } catch (_: AssertionError) {
            // No scrollable parent: the node is already positioned on screen.
        }
    }

    private fun clickDescription(description: String, timeoutMillis: Long = STEP_TIMEOUT_MS) {
        try {
            composeRule.waitUntil(timeoutMillis) {
                composeRule.onAllNodesWithContentDescription(description).fetchSemanticsNodes().isNotEmpty()
            }
        } catch (e: Throwable) {
            throw AssertionError("Timed out after ${timeoutMillis}ms waiting for description \"$description\"", e)
        }
        composeRule.onNodeWithContentDescription(description).performClick()
    }

    private companion object {
        const val FIRST_SCREEN_TIMEOUT_MS = 120_000L
        const val STEP_TIMEOUT_MS = 60_000L
    }
}
