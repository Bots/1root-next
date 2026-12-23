package dev.bots.weback.ui

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.bots.weback.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeBackUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun passSplash() {
        if (rule.onAllNodesWithText("Continue").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Continue").performClick()
        }
    }

    @Test
    fun splashContinueReachesRootScreen() {
        passSplash()
        assertTrue(rule.onAllNodesWithText("Root").fetchSemanticsNodes().isNotEmpty())
        assertTrue(rule.onAllNodesWithText("Details").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun detailsTabIsReachable() {
        passSplash()
        rule.onNodeWithText("Details").performClick()
        rule.onNodeWithText("Details").assertExists()
    }
}
