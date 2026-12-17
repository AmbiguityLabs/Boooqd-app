package com.example.openshelf.data

import com.example.BuildConfig
import java.net.URI
import java.util.Locale

/**
 * Exact backend configuration and URL normalization matching BookvoidBd `src/api/config.ts`.
 */
object OpenShelfConfig {
    const val WORKER_BASE_URL: String = "https://api.boooqd.com"
    const val SUPABASE_URL: String = "https://msuetondmaoivismldpy.supabase.co"
    const val SUPABASE_ANON_KEY: String =
        "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Im1zdWV0b25kbWFvaXZpc21sZHB5Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3OTI5MTgwODMsImV4cCI6MjEwODQ5NDA4M30.WfZtHf2N6mV7uGnXQIVWRbSjK4jEcgPN_z_TrNgMpWo"

    const val OAUTH_REDIRECT_URI: String = "boooqd://auth/callback"

    /**
     * Lean column projection for public book catalog & listings.
     * Deliberately excludes sensitive `file_url` / internal paths as required by the blueprint.
     */
    const val BOOK_PUBLIC_COLUMNS: String =
        "id,slug,title,author,category,category_id,description,language,pages,size_bytes,cover_url," +
            "status,uploader_id,is_featured,featured_order,is_private,view_count,download_count," +
            "like_count,bookmark_count,rating_count,rating_avg,created_at,approved_at"

    const val BOOK_DETAIL_COLUMNS: String =
        "$BOOK_PUBLIC_COLUMNS,reject_reason,sha256,updated_at"

    private val LEGACY_COVERS_PREFIX = Regex("^/covers/", RegexOption.IGNORE_CASE)
    private val COVER_UUID_PATH = Regex("^/cover/[0-9a-f-]{36}$", RegexOption.IGNORE_CASE)

    fun resolveGoogleClientId(
        siteClientId: String? = null,
        workerClientId: String? = null,
    ): String {
        val candidates = listOf(
            siteClientId,
            workerClientId,
            BuildConfig.GOOGLE_WEB_CLIENT_ID_OVERRIDE,
        )
        for (c in candidates) {
            val trimmed = c?.trim().orEmpty()
            if (trimmed.isNotEmpty()) return trimmed
        }
        return ""
    }

    /**
     * Rewrites legacy `*.workers.dev/cover(s)/...` or mistaken `/covers/...` URLs
     * to `https://api.boooqd.com/cover/:uuid`.
     */
    fun normalizeWorkerCoverUrl(rawUrl: String?): String? {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("data:image/", ignoreCase = true)) return trimmed
        return try {
            val uri = URI(trimmed)
            val host = uri.host?.lowercase(Locale.US).orEmpty()
            val rawPath = uri.rawPath.orEmpty()
            val fixedPath = rawPath.replace(LEGACY_COVERS_PREFIX, "/cover/")
            val queryPart = uri.rawQuery?.let { "?$it" }.orEmpty()
            val workerHost = URI(WORKER_BASE_URL).host?.lowercase(Locale.US).orEmpty()
            when {
                COVER_UUID_PATH.matches(fixedPath) && host.endsWith(".workers.dev") ->
                    "$WORKER_BASE_URL$fixedPath$queryPart"
                COVER_UUID_PATH.matches(fixedPath) && host == workerHost ->
                    "$WORKER_BASE_URL$fixedPath$queryPart"
                uri.scheme.equals("http", ignoreCase = true) && host == "api.boooqd.com" ->
                    "$WORKER_BASE_URL$fixedPath$queryPart"
                else -> trimmed
            }
        } catch (_: Throwable) {
            trimmed
        }
    }

    fun canonicalBookPageUrl(bookId: String): String =
        "https://boooqd.com/book/${bookId.trim()}"

    fun workerCoverUrlForBook(bookId: String): String =
        "$WORKER_BASE_URL/cover/${bookId.trim()}"
}
