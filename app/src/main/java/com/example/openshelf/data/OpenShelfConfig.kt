package com.example.openshelf.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import com.example.BuildConfig
import java.net.URI

/**
 * Live backend configuration aligned with PDFGate v6.0.0 (`https://api.boooqd.com`).
 */
object OpenShelfConfig {
    const val WORKER_BASE_URL = "https://api.boooqd.com"
    const val WEB_BASE_URL = "https://boooqd.com"
    const val SUPABASE_URL = "https://msuetondmaoivismldpy.supabase.co"
    const val SUPABASE_ANON_KEY =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo"

    /**
     * Public Google OAuth 2.0 Web Client ID currently active on the live Supabase Auth server
     * (`msuetondmaoivismldpy.supabase.co`). OAuth Client IDs are public identifiers (not secrets).
     */
    const val DEFAULT_GOOGLE_WEB_CLIENT_ID =
        "693976604874-mc1hpb6k87m0nilkdjufhllr8sri94tv.apps.googleusercontent.com"

    const val OAUTH_REDIRECT_SCHEME = "com.boooqd.app"
    const val OAUTH_REDIRECT_HOST = "auth-callback"
    const val OAUTH_REDIRECT_URI = "$OAUTH_REDIRECT_SCHEME://$OAUTH_REDIRECT_HOST"

    // PDFGate v6.0.0 defaults (can be superseded dynamically by GET /app/config)
    const val MAX_UPLOAD_PDF_BYTES = 250L * 1024L * 1024L
    const val MAX_COVER_BYTES = 5L * 1024L * 1024L
    const val DEFAULT_PROXY_MAX_BYTES = 95L * 1024L * 1024L
    const val DEFAULT_READ_CHUNK_BYTES = 1L * 1024L * 1024L
    const val DEFAULT_DEVICE_CACHE_SEC = 604_800L

    /**
     * Optional native app key injected via `.env` / AI Studio Secrets (`NATIVE_APP_KEY`).
     * Sent as `X-App-Key` on PDFGate Worker requests when configured.
     */
    val nativeAppKey: String
        get() = BuildConfig.NATIVE_APP_KEY.trim()

    val ADMIN_EMAILS: Set<String> = setOf(
        "sb2127061@gmail.com",
    )

    fun isAdminEmail(email: String?): Boolean {
        val clean = email?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
        return clean.isNotEmpty() && clean in ADMIN_EMAILS
    }

    private val COVER_UUID_REGEX = Regex("""^/cover/[0-9a-f-]{36}$""", RegexOption.IGNORE_CASE)
    private val COVERS_PREFIX_REGEX = Regex("""^/covers/""", RegexOption.IGNORE_CASE)

    /**
     * Exact port of `normalizeWorkerCoverUrl` from BookvoidBd:
     * rewrites legacy `*.workers.dev/cover(s)/...` URLs to active `https://api.boooqd.com/cover/...`.
     */
    fun normalizeWorkerCoverUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return try {
            val uri = URI(trimmed)
            val rawPath = uri.path ?: return trimmed
            val fixedPath = rawPath.replaceFirst(COVERS_PREFIX_REGEX, "/cover/")
            val query = uri.rawQuery?.let { "?$it" }.orEmpty()
            val host = uri.host.orEmpty().lowercase()
            if (COVER_UUID_REGEX.matches(fixedPath) && (host.endsWith(".workers.dev") || host == "api.boooqd.com")) {
                "$WORKER_BASE_URL$fixedPath$query"
            } else if (uri.scheme == "http" && host == "api.boooqd.com") {
                "https://api.boooqd.com$fixedPath$query"
            } else {
                trimmed
            }
        } catch (_: Exception) {
            trimmed
        }
    }

    /**
     * Opens [url] in an external web browser (explicitly excluding this app's own package
     * so `Open by default` App Links on `boooqd.com` never loop back into MainActivity).
     */
    fun openExternalWebsite(context: Context, url: String = WEB_BASE_URL) {
        val targetUri = Uri.parse(url)
        val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.org"))
        val browserPkg = runCatching {
            val defaultHandler = context.packageManager.resolveActivity(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo?.packageName
            if (!defaultHandler.isNullOrBlank() && defaultHandler != context.packageName) {
                defaultHandler
            } else {
                context.packageManager.queryIntentActivities(probeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                    .firstOrNull { it.activityInfo?.packageName != null && it.activityInfo.packageName != context.packageName }
                    ?.activityInfo?.packageName
            }
        }.getOrNull()

        val viewIntent = Intent(Intent.ACTION_VIEW, targetUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (!browserPkg.isNullOrBlank()) {
                setPackage(browserPkg)
            }
        }
        runCatching { context.startActivity(viewIntent) }
            .onFailure {
                runCatching {
                    context.startActivity(
                        Intent.createChooser(Intent(Intent.ACTION_VIEW, targetUri), url)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
    }
}
