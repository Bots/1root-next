package dev.bots.weback.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.bots.weback.core.Profile
import dev.bots.weback.core.ProfileCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfilePickerTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val match = Profile(
        id = "S948USQS7BZL5",
        release = "6.12.69-android16-6",
        models = listOf("SM-S948U"),
        family = "S26",
        verified = true,
        methods = listOf("99491"),
        verifiedMethods = listOf("99491"),
    )
    private val other = Profile(
        id = "A556E-6.1",
        release = "6.1.0",
        models = listOf("SM-A556E"),
        family = "A55",
        beta = "beta",
        tablet = true,
        methods = listOf("98260"),
    )
    private val catalog = ProfileCatalog(profiles = listOf(match, other))

    private fun show(onSelect: (Profile) -> Unit = {}, onDismiss: () -> Unit = {}) {
        rule.setContent {
            WeBackTheme {
                ProfilePickerDialog(
                    catalog = catalog,
                    currentProfileId = match.id,
                    deviceRelease = match.release,
                    deviceModel = "SM-S948U",
                    onSelect = onSelect,
                    onDismiss = onDismiss,
                )
            }
        }
    }

    @Test
    fun showsFamiliesAndBadges() {
        show()
        rule.onNodeWithText("S26").assertExists()
        rule.onNodeWithText("A55").assertExists()
        rule.onNodeWithText("VERIFIED").assertExists()
        rule.onNodeWithText("UNTESTED").assertExists()
        rule.onNodeWithText("NEW").assertExists()
        rule.onNodeWithText("TABLET").assertExists()
    }

    @Test
    fun searchFiltersProfiles() {
        show()
        rule.onNode(hasSetTextAction()).performTextInput("A55")
        rule.onNodeWithTag("profile-A556E-6.1").assertExists()
        rule.onNodeWithTag("profile-S948USQS7BZL5").assertDoesNotExist()
    }

    @Test
    fun matchingProfileSelectsDirectly() {
        var selected: Profile? = null
        show(onSelect = { selected = it })
        rule.onNodeWithTag("profile-S948USQS7BZL5").performClick()
        rule.onNodeWithText("Use profile").assertExists()
        rule.onNodeWithText("Use anyway").performClick()
        assertEquals(match, selected)
    }

    @Test
    fun mismatchedProfileShowsWarning() {
        var selected: Profile? = null
        show(onSelect = { selected = it })
        rule.onNodeWithTag("profile-A556E-6.1").performClick()
        rule.onNodeWithText("Profile mismatch").assertExists()
        rule.onNodeWithText("Use anyway").performClick()
        assertEquals(other, selected)
    }

    @Test
    fun mismatchCancelClearsPending() {
        var selected: Profile? = null
        show(onSelect = { selected = it })
        rule.onNodeWithTag("profile-A556E-6.1").performClick()
        rule.onNodeWithText("Cancel").performClick()
        rule.onNodeWithText("Profile mismatch").assertDoesNotExist()
        assertNull(selected)
    }
}
