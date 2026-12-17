package com.example.openshelf.data

import java.net.URI

/**
 * Live backend configuration mirrored from AmbiguityLabs/BookvoidBd (`src/api/config.ts`).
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
    const val MAX_UPLOAD_PDF_BYTES = 500L * 1024L * 1024L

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
}
