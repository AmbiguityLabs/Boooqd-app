package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("boooqd", appName)
    }

    @Test(timeout = 60_000L)
    fun `app launches and navigates across all tabs and top search bar without bottom search`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_thumb_search_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("nav_tab_browse").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("browse_mode_explore").assertIsDisplayed()

        composeTestRule.onNodeWithTag("nav_tab_upload").assertIsDisplayed()
        composeTestRule.onNodeWithTag("nav_tab_upload").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_library").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("nav_tab_profile").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_hub").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hub_menu_explore").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_menu_demand").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("header_search_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("spotlight_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("spotlight_close_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("nav_tab_home").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("bottom_nav_folded_dots").assertDoesNotExist()
    }

    @Test
    fun `crashLogStore persists sanitized crash reports caps history and marks read`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.openshelf.data.CrashLogStore.clearLogs(context)
        com.example.openshelf.data.CrashLogStore.updateLastScreen("Tab: LIBRARY")

        val recorded = com.example.openshelf.data.CrashLogStore.recordCrashSync(
            context = context,
            threadName = "main",
            throwable = IllegalStateException("Boom Bearer secret_tok_999?apikey=key_123"),
        )
        org.junit.Assert.assertNotNull(recorded)

        val loaded = com.example.openshelf.data.CrashLogStore.loadLogs(context)
        assertEquals(1, loaded.size)
        assertEquals("Tab: LIBRARY", loaded.first().lastScreen)
        org.junit.Assert.assertTrue(loaded.first().isUnread)
        org.junit.Assert.assertFalse(loaded.first().message.contains("secret_tok_999"))
        org.junit.Assert.assertFalse(loaded.first().message.contains("key_123"))

        com.example.openshelf.data.CrashLogStore.markAllRead(context)
        org.junit.Assert.assertFalse(com.example.openshelf.data.CrashLogStore.hasUnreadCrash(context))

        com.example.openshelf.data.CrashLogStore.clearLogs(context)
        org.junit.Assert.assertTrue(com.example.openshelf.data.CrashLogStore.loadLogs(context).isEmpty())
    }
}
