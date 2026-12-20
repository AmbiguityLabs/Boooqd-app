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
        composeTestRule.mainClock.advanceTimeBy(180L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("browse_mode_explore").assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.waitForIdle()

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
        composeTestRule.onNodeWithTag("hub_menu_authors").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hub_menu_collections").performClick()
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

    @Test
    fun `apiClient parses PDFGate v6 app config and user quota`() {
        val cfgJson = org.json.JSONObject(
            """
            {
              "ok": true,
              "version": "PDFGate v6.0.0",
              "supported_formats": [{"ext": "pdf"}, {"ext": "epub"}],
              "max_upload_mb": 250,
              "max_cover_mb": 5,
              "proxy_max_mb": 95,
              "allow_anon": false,
              "edge_cache": true,
              "device_cache_sec": 604800,
              "turnstile_sitekey": "0xTEST",
              "turnstile_download": true,
              "turnstile_read": false,
              "turnstile_upload": false,
              "resumable": { "upload_ttl_sec": 21600, "download_ttl_sec": 43200 },
              "read": { "strict_range": true, "epub_allow_full_read": true, "epub_full_read_max_mb": 50, "max_chunk_mb": 1, "ticket_ttl_sec": 7200 },
              "quotas": { "dl_per_day": 30, "view_per_day": null, "uploads_per_user_day": 20, "max_pending": 5, "storage_limit_mb": null }
            }
            """.trimIndent(),
        )
        val cfg = com.example.openshelf.data.OpenShelfApiClient.parseWorkerAppConfig(cfgJson)
        assertEquals("PDFGate v6.0.0", cfg.version)
        assertEquals(250, cfg.maxUploadMb)
        assertEquals(5, cfg.maxCoverMb)
        assertEquals(1, cfg.maxChunkMb)
        assertEquals(604_800L, cfg.deviceCacheSec)
        assertEquals("0xTEST", cfg.turnstileSitekey)
        assertEquals(30, cfg.dlPerDay)
        org.junit.Assert.assertNull(cfg.viewPerDay)
        assertEquals(listOf("pdf", "epub"), cfg.supportedFormats)

        val quotaJson = org.json.JSONObject(
            """
            {
              "ok": true,
              "role": "moderator",
              "banned": false,
              "unlimited": false,
              "downloads": { "used": 2, "limit": 30 },
              "views": { "used": 10, "limit": 100 },
              "uploads": { "used": 1, "limit": 20 },
              "pending": { "count": 3, "limit": 5 },
              "storage": { "used_bytes": 1048576, "used_mb": 1, "limit_bytes": null, "limit_mb": null }
            }
            """.trimIndent(),
        )
        val quota = com.example.openshelf.data.OpenShelfApiClient.parseUserQuota(quotaJson)
        assertEquals("moderator", quota.role)
        org.junit.Assert.assertFalse(quota.banned)
        assertEquals(2, quota.downloads.used)
        assertEquals(3, quota.pending.used)
        assertEquals(5, quota.pending.limit)
        assertEquals(1048576L, quota.storageUsedBytes)
        org.junit.Assert.assertNull(quota.storageLimitBytes)
    }

    @Test
    fun `crashLogStore recovers gracefully from corrupted JSON file`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = java.io.File(context.filesDir, "boooqd_crash_logs.json")
        file.writeText("{not valid json [[[")
        val loaded = com.example.openshelf.data.CrashLogStore.loadLogs(context)
        org.junit.Assert.assertTrue(loaded.isEmpty())
        com.example.openshelf.data.CrashLogStore.clearLogs(context)
    }

    @Test
    fun `hardwareProfile keeps disk cache budgets bounded under mobile limits`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val caps = com.example.openshelf.core.HardwareProfile.init(context)
        val totalDiskBytes = caps.coilDiskCacheBytes +
            caps.httpDiskCacheBytes +
            caps.streamDiskCacheMaxBytes +
            caps.tempPdfCacheMaxBytes
        org.junit.Assert.assertTrue(
            "Expected total disk cache budget <= 400 MB, got ${totalDiskBytes / (1024L * 1024L)} MB",
            totalDiskBytes <= 400L * 1024L * 1024L,
        )
        org.junit.Assert.assertTrue(caps.coilDiskCacheBytes in (16L * 1024L * 1024L)..(96L * 1024L * 1024L))
        org.junit.Assert.assertTrue(caps.httpDiskCacheBytes in (8L * 1024L * 1024L)..(32L * 1024L * 1024L))
    }

    @Test
    fun `apiClient construction does not eagerly create http cache directory on main thread`() {
        val tempRoot = java.io.File(
            ApplicationProvider.getApplicationContext<Context>().cacheDir,
            "lazy_cache_probe_${System.nanoTime()}",
        )
        try {
            com.example.openshelf.data.OpenShelfApiClient(tempRoot)
            val cacheDir = java.io.File(tempRoot, "boooqd_http_cache")
            org.junit.Assert.assertFalse(
                "Expected boooqd_http_cache not to be created eagerly on constructor call",
                cacheDir.exists(),
            )
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun `intent buses enforce https web links and block private app file uris`() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        org.junit.Assert.assertFalse(
            WebLinkIntentBus.isAllowedWebLink(android.net.Uri.parse("http://boooqd.com/books/1")),
        )
        org.junit.Assert.assertFalse(
            WebLinkIntentBus.isAllowedWebLink(android.net.Uri.parse("https://evil.example/books/1")),
        )
        org.junit.Assert.assertTrue(
            WebLinkIntentBus.isAllowedWebLink(android.net.Uri.parse("https://boooqd.com/books/1")),
        )
        org.junit.Assert.assertTrue(
            WebLinkIntentBus.isAllowedWebLink(android.net.Uri.parse("https://www.boooqd.com/books/1")),
        )

        val privateFile = java.io.File(context.filesDir, "secret.json")
        org.junit.Assert.assertFalse(PdfIntentBus.isSafeIncomingUri(context, android.net.Uri.fromFile(privateFile)))
        val contentUri = android.net.Uri.parse("content://com.other.provider/doc.pdf")
        org.junit.Assert.assertTrue(PdfIntentBus.isSafeIncomingUri(context, contentUri))
    }
}
