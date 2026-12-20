package com.example.openshelf.data

import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.model.AdminStats
import com.example.openshelf.model.Announcement
import com.example.openshelf.model.AppNotification
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveEmbeddedMeta
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.Category
import com.example.openshelf.model.CloudPageMark
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.HfAccountsSummary
import com.example.openshelf.model.HfStorageAccount
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.QuotaBucket
import com.example.openshelf.model.TopUserSummary
import com.example.openshelf.model.UserProfile
import com.example.openshelf.model.UserQuota
import com.example.openshelf.model.UserSession
import com.example.openshelf.model.WorkerAppConfig
import com.example.openshelf.model.WorkerHealthStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import java.io.FileInputStream
import java.net.URLEncoder
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import kotlin.coroutines.cancellation.CancellationException

class OpenShelfApiException(val statusCode: Int, message: String) : Exception(message)

class DuplicateBookUploadException(
    val existingBookId: String?,
    val existingBook: Book?,
    val statusCode: Int = 409,
    message: String,
) : Exception(message)

sealed class AuthRefreshResult {
    data class Success(val session: UserSession) : AuthRefreshResult()
    data class InvalidToken(val message: String) : AuthRefreshResult()
    data class TransientError(val message: String) : AuthRefreshResult()
}

data class CleanTicketRequest(
    val cleanUrl: String,
    val ticketToken: String?,
)

sealed class ParsedUploadPlan {
    data object Exists : ParsedUploadPlan()
    data class Multi(
        val chunkBytes: Long,
        val urls: List<String>,
        val canProxy: Boolean,
        val psigs: List<String>,
        val pexp: Long,
        val proxyMaxBytes: Long,
        val headers: Map<String, String>,
    ) : ParsedUploadPlan()

    data class Single(
        val url: String,
        val headers: Map<String, String>,
        val canProxy: Boolean,
        val psig: String,
        val pexp: Long,
        val proxyMaxBytes: Long,
    ) : ParsedUploadPlan()
}

/**
 * Live Supabase PostgREST + Native Google ID Token Auth + PDFGate Worker (api.boooqd.com) API client.
 * Tuned with HTTP/2 connection pooling, 20MB disk response cache, and 128KB buffered streaming I/O.
 */
class OpenShelfApiClient(private val cacheDir: File? = null) {

    companion object {
        private val HEX_LOWER = "0123456789abcdef".toCharArray()
        private val JWT_EXP_REGEX = Regex(""""exp"\s*:\s*(\d+)""")
        private val UUID_REGEX = Regex("^[0-9a-fA-F-]{36}$")
        private val MULTI_WS_REGEX = Regex("""\s+""")
        private val TRAILING_PAREN_REGEX = Regex("""\s*\([^)]*\)\s*$""")
        private val POSTGREST_FILTER_UNSAFE_REGEX = Regex("""[%,()\\*'"`]""")

        internal fun normalizeCollectionKind(raw: String?): String =
            when (raw?.trim()?.lowercase()) {
                "somogro", "series", "curated", "reading_list" -> raw.trim().lowercase()
                "personal", "", null -> "reading_list"
                else -> "reading_list"
            }

        internal fun normalizeCollectionAccentTone(raw: String?): String =
            when (raw?.trim()?.lowercase()) {
                "evergreen", "rust", "indigo", "amber", "crimson" -> raw.trim().lowercase()
                "teal", "emerald" -> "evergreen"
                "cobalt", "slate" -> "indigo"
                "terracotta" -> "rust"
                "plum", "rose" -> "crimson"
                else -> "evergreen"
            }

        internal fun sanitizeFilterQuery(raw: String): String =
            raw.trim()
                .replace(POSTGREST_FILTER_UNSAFE_REGEX, " ")
                .replace(MULTI_WS_REGEX, " ")
                .trim()
        private val BASE64_URL_LOOKUP = IntArray(256) { -1 }.apply {
            for (i in 0..25) {
                this['A'.code + i] = i
                this['a'.code + i] = 26 + i
            }
            for (i in 0..9) {
                this['0'.code + i] = 52 + i
            }
            this['-'.code] = 62
            this['+'.code] = 62
            this['_'.code] = 63
            this['/'.code] = 63
        }

        fun decodeBase64UrlToUtf8(input: String): String? {
            val cleaned = input.trim().trimEnd('=')
            if (cleaned.isEmpty()) return ""
            val out = ByteArray((cleaned.length * 3) / 4 + 1)
            var outLen = 0
            var buffer = 0
            var bitsCollected = 0
            for (ch in cleaned) {
                val code = ch.code
                if (code >= 256) return null
                val val6 = BASE64_URL_LOOKUP[code]
                if (val6 < 0) return null
                buffer = (buffer shl 6) or val6
                bitsCollected += 6
                if (bitsCollected >= 8) {
                    bitsCollected -= 8
                    out[outLen++] = ((buffer ushr bitsCollected) and 0xFF).toByte()
                }
            }
            return String(out, 0, outLen, Charsets.UTF_8)
        }

        fun isJwtExpiringSoon(
            accessToken: String,
            bufferSec: Long = 60L,
            nowEpochSec: Long = System.currentTimeMillis() / 1000L,
        ): Boolean {
            if (accessToken.isBlank()) return true
            val parts = accessToken.split('.')
            if (parts.size < 2) return true
            val payload = decodeBase64UrlToUtf8(parts[1]) ?: return true
            val expMatch = JWT_EXP_REGEX.find(payload) ?: return false
            val exp = expMatch.groupValues[1].toLongOrNull() ?: return false
            return exp <= nowEpochSec + bufferSec
        }

        fun extractJwtClaim(accessToken: String, claimKey: String): String? {
            if (accessToken.isBlank()) return null
            val parts = accessToken.split('.')
            if (parts.size < 2) return null
            val payload = decodeBase64UrlToUtf8(parts[1]) ?: return null
            val fromJson = runCatching {
                JSONObject(payload).optNullableStringInternal(claimKey)
            }.getOrNull()
            if (!fromJson.isNullOrBlank()) return fromJson
            val pattern = Regex(""""${Regex.escape(claimKey)}"\s*:\s*"([^"\\]+)"""")
            return pattern.find(payload)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
        }

        fun resolveWorkerUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim()
            if (trimmed.isEmpty()) return trimmed
            return if (trimmed.startsWith("/")) {
                "${OpenShelfConfig.WORKER_BASE_URL.trimEnd('/')}$trimmed"
            } else {
                trimmed
            }
        }

        fun isWorkerDomainUrl(rawUrl: String): Boolean {
            val parsed = resolveWorkerUrl(rawUrl).toHttpUrlOrNull() ?: return false
            if (!parsed.scheme.equals("https", ignoreCase = true)) return false
            val host = parsed.host.lowercase()
            val configuredHost = OpenShelfConfig.WORKER_BASE_URL.toHttpUrlOrNull()?.host?.lowercase().orEmpty()
            return (configuredHost.isNotEmpty() && host == configuredHost) ||
                host == "api.boooqd.com" ||
                host == OpenShelfConfig.LEGACY_WORKER_HOST
        }

        fun extractWorkerPhotoId(rawUrl: String): String? {
            val parsed = resolveWorkerUrl(rawUrl).toHttpUrlOrNull() ?: return null
            if (!isWorkerDomainUrl(parsed.toString())) return null
            val segs = parsed.pathSegments
            if (segs.size < 2 || !segs[0].equals("photo", ignoreCase = true)) return null
            val id = segs[1].trim()
            return id.takeIf { it.isNotEmpty() && !it.equals("upload", true) && !it.equals("delete", true) }
        }

        @Volatile
        var activeAccessToken: String? = null

        fun applyWorkerHeadersIfNeeded(
            request: Request,
            nativeAppKey: String = OpenShelfConfig.nativeAppKey,
        ): Request {
            if (!isWorkerDomainUrl(request.url.toString())) return request
            val cleanAppKey = nativeAppKey.trim()
            val needsAppKey = cleanAppKey.isNotEmpty() && request.header("X-App-Key") == null
            val hasOrigin = request.header("Origin") != null
            val hasReferer = request.header("Referer") != null
            val coverAuthToken = activeAccessToken?.trim()?.takeIf {
                it.isNotEmpty() && it != OpenShelfConfig.SUPABASE_ANON_KEY
            }
            val needsCoverAuth = request.url.encodedPath.startsWith("/cover/") &&
                request.header("Authorization") == null &&
                coverAuthToken != null
            if (!needsAppKey && hasOrigin && hasReferer && !needsCoverAuth) return request
            return request.newBuilder().apply {
                if (needsAppKey) header("X-App-Key", cleanAppKey)
                if (!hasOrigin) header("Origin", OpenShelfConfig.WEB_BASE_URL)
                if (!hasReferer) header("Referer", "${OpenShelfConfig.WEB_BASE_URL}/")
                if (needsCoverAuth && coverAuthToken != null) {
                    header("Authorization", "Bearer $coverAuthToken")
                }
            }.build()
        }

        fun isProtectedOrPrivateFileUrl(url: String): Boolean {
            val lower = url.trim().lowercase()
            if (lower.isEmpty()) return false
            return lower.contains("huggingface.co/datasets/") ||
                lower.contains("hf.co/datasets/") ||
                (isWorkerDomainUrl(url) && lower.contains("/file/"))
        }

        fun extractCleanTicketRequest(rawUrl: String, explicitToken: String? = null): CleanTicketRequest {
            val resolved = resolveWorkerUrl(rawUrl)
            val parsed = resolved.toHttpUrlOrNull() ?: return CleanTicketRequest(resolved, explicitToken?.takeIf { it.isNotBlank() })
            val queryTok = parsed.queryParameter("t")?.takeIf { it.isNotBlank() }
            val tok = explicitToken?.trim()?.takeIf { it.isNotBlank() } ?: queryTok
            if (queryTok.isNullOrBlank()) {
                return CleanTicketRequest(cleanUrl = resolved, ticketToken = tok)
            }
            val cleanBuilder = parsed.newBuilder().removeAllQueryParameters("t")
            return CleanTicketRequest(cleanUrl = cleanBuilder.build().toString(), ticketToken = tok)
        }

        fun parseContentRangeTotal(contentRange: String?): Long? {
            if (contentRange.isNullOrBlank()) return null
            val slashIdx = contentRange.lastIndexOf('/')
            if (slashIdx < 0 || slashIdx + 1 >= contentRange.length) return null
            val tail = contentRange.substring(slashIdx + 1).trim()
            if (tail == "*") return null
            return tail.toLongOrNull()?.takeIf { it > 0L }
        }

        fun isTicketStillValid(
            ticket: PdfTicket,
            cachedAtEpochSec: Long,
            nowEpochSec: Long = System.currentTimeMillis() / 1000L,
            bufferSec: Long = 60L,
        ): Boolean {
            if (ticket.url.isBlank()) return false
            return if (ticket.exp > 0L) {
                ticket.exp > nowEpochSec + bufferSec
            } else {
                (nowEpochSec - cachedAtEpochSec) < 900L
            }
        }

        const val DEFAULT_WORKER_CHUNK_BYTES: Long = 1L * 1024L * 1024L
        const val WORKER_MAX_CHUNK_BYTES: Long = 2L * 1024L * 1024L

        fun clampWorkerChunkBytes(rawBytes: Long): Long =
            rawBytes.coerceIn(64L * 1024L, WORKER_MAX_CHUNK_BYTES)

        fun parseWorkerAppConfig(json: JSONObject): WorkerAppConfig {
            val resumable = json.optJSONObject("resumable")
            val read = json.optJSONObject("read")
            val quotas = json.optJSONObject("quotas")
            val formatsArr = json.optJSONArray("supported_formats")
            val formats = if (formatsArr != null) {
                buildList {
                    for (i in 0 until formatsArr.length()) {
                        val item = formatsArr.opt(i)
                        val ext = when (item) {
                            is JSONObject -> item.optString("ext").trim()
                            is String -> item.trim()
                            else -> ""
                        }
                        if (ext.isNotEmpty()) add(ext.lowercase(java.util.Locale.ROOT))
                    }
                }
            } else {
                emptyList()
            }
            fun optNullableInt(obj: JSONObject?, key: String): Int? =
                if (obj == null || !obj.has(key) || obj.isNull(key)) null else obj.optInt(key)
            fun optNullableLong(obj: JSONObject?, key: String): Long? =
                if (obj == null || !obj.has(key) || obj.isNull(key)) null else obj.optLong(key)
            return WorkerAppConfig(
                version = json.optString("version", "PDFGate v6.0.0").ifBlank { "PDFGate v6.0.0" },
                maxUploadMb = json.optInt("max_upload_mb", 250).coerceAtLeast(1),
                maxCoverMb = json.optInt("max_cover_mb", 5).coerceAtLeast(1),
                proxyMaxMb = json.optInt("proxy_max_mb", 95).coerceAtLeast(1),
                allowAnon = json.optBoolean("allow_anon", false),
                edgeCache = json.optBoolean("edge_cache", true),
                deviceCacheSec = json.optLong("device_cache_sec", OpenShelfConfig.DEFAULT_DEVICE_CACHE_SEC).coerceAtLeast(0L),
                turnstileSitekey = json.optNullableStringInternal("turnstile_sitekey"),
                turnstileDownload = json.optBoolean("turnstile_download", true),
                turnstileRead = json.optBoolean("turnstile_read", false),
                turnstileUpload = json.optBoolean("turnstile_upload", false),
                uploadTtlSec = resumable?.optLong("upload_ttl_sec", 21_600L) ?: 21_600L,
                downloadTtlSec = resumable?.optLong("download_ttl_sec", 43_200L) ?: 43_200L,
                strictRange = read?.optBoolean("strict_range", true) ?: true,
                epubAllowFullRead = read?.optBoolean("epub_allow_full_read", true) ?: true,
                epubFullReadMaxMb = read?.optInt("epub_full_read_max_mb", 50) ?: 50,
                maxChunkMb = (read?.optInt("max_chunk_mb", 1) ?: 1).coerceAtLeast(1),
                ticketTtlSec = read?.optLong("ticket_ttl_sec", 7_200L) ?: 7_200L,
                dlPerDay = optNullableInt(quotas, "dl_per_day"),
                viewPerDay = optNullableInt(quotas, "view_per_day"),
                uploadsPerUserDay = quotas?.optInt("uploads_per_user_day", 20) ?: 20,
                maxPending = quotas?.optInt("max_pending", 5) ?: 5,
                storageLimitMb = optNullableLong(quotas, "storage_limit_mb"),
                supportedFormats = formats,
            )
        }

        fun parseUserQuota(j: JSONObject): UserQuota {
            fun bucket(key: String, usedKey: String = "used"): QuotaBucket {
                val o = j.optJSONObject(key)
                val used = o?.optInt(usedKey, 0) ?: 0
                val limit = if (o == null || o.isNull("limit")) 0 else o.optInt("limit", 0)
                return QuotaBucket(used = used, limit = limit)
            }
            val storage = j.optJSONObject("storage")
            return UserQuota(
                downloads = bucket("downloads"),
                views = bucket("views"),
                uploads = bucket("uploads"),
                pending = bucket("pending", usedKey = "count"),
                unlimited = j.optBoolean("unlimited", false),
                role = j.optString("role", "user").ifBlank { "user" },
                banned = j.optBoolean("banned", false),
                storageUsedBytes = storage?.optLong("used_bytes", 0L)?.coerceAtLeast(0L) ?: 0L,
                storageLimitBytes = if (storage == null || !storage.has("limit_bytes") || storage.isNull("limit_bytes")) {
                    null
                } else {
                    storage.optLong("limit_bytes", 0L).takeIf { it > 0L }
                },
            )
        }

        fun concurrentWindowForScope(scope: String): Int =
            if (scope.trim().equals("download", ignoreCase = true)) 2 else 3

        private const val BASE64_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

        /**
         * Pure-Kotlin RFC 4648 Base64 encoder (no android.util.Base64 dependency so JVM unit tests run directly).
         */
        fun encodeBase64(bytes: ByteArray): String {
            if (bytes.isEmpty()) return ""
            val out = StringBuilder(((bytes.size + 2) / 3) * 4)
            var i = 0
            while (i < bytes.size) {
                val b0 = bytes[i].toInt() and 0xFF
                val hasB1 = i + 1 < bytes.size
                val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
                val hasB2 = i + 2 < bytes.size
                val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

                val triple = (b0 shl 16) or (b1 shl 8) or b2
                out.append(BASE64_ALPHABET[(triple ushr 18) and 0x3F])
                out.append(BASE64_ALPHABET[(triple ushr 12) and 0x3F])
                out.append(if (hasB1) BASE64_ALPHABET[(triple ushr 6) and 0x3F] else '=')
                out.append(if (hasB2) BASE64_ALPHABET[triple and 0x3F] else '=')
                i += 3
            }
            return out.toString()
        }

        fun decodeHexToBytes(hex: String): ByteArray? {
            val clean = hex.trim()
            if (clean.isEmpty() || clean.length % 2 != 0) return null
            val out = ByteArray(clean.length / 2)
            for (i in out.indices) {
                val hi = Character.digit(clean[i * 2], 16)
                val lo = Character.digit(clean[i * 2 + 1], 16)
                if (hi < 0 || lo < 0) return null
                out[i] = ((hi shl 4) or lo).toByte()
            }
            return out
        }

        fun hexToBase64(hex: String): String? {
            val bytes = decodeHexToBytes(hex) ?: return null
            return encodeBase64(bytes)
        }

        private fun bytesToHexLower(bytes: ByteArray): String {
            val out = CharArray(bytes.size * 2)
            for (i in bytes.indices) {
                val v = bytes[i].toInt() and 0xFF
                out[i * 2] = HEX_LOWER[v ushr 4]
                out[i * 2 + 1] = HEX_LOWER[v and 0x0F]
            }
            return String(out)
        }

        /**
         * Parses `PDFGate v5.1.1` `/upload/init` response `plan` (`exists` | `multi` | `single`).
         */
        fun parseUploadPlan(plan: JSONObject?): ParsedUploadPlan {
            if (plan == null) return ParsedUploadPlan.Exists
            val mode = plan.optString("mode").trim().lowercase()
            if (mode == "exists" || mode == "dedup") {
                return ParsedUploadPlan.Exists
            }
            val proxyMax = plan.optLong("proxyMax", 95L * 1024L * 1024L).coerceAtLeast(1024L * 1024L)
            val headersObj = plan.optJSONObject("headers")
            val parsedHeaders = LinkedHashMap<String, String>()
            if (headersObj != null) {
                val keys = headersObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = headersObj.opt(k)
                    if (v != null && v != JSONObject.NULL) {
                        parsedHeaders[k] = v.toString()
                    }
                }
            }

            if (mode == "multi" || plan.has("urls")) {
                val chunk = plan.optLong("chunk", 0L).coerceAtLeast(0L)
                val urlsArr = plan.optJSONArray("urls")
                val urls = if (urlsArr != null) {
                    List(urlsArr.length()) { idx -> urlsArr.optString(idx).trim() }.filter { it.isNotEmpty() }
                } else {
                    emptyList()
                }
                val psigsArr = plan.optJSONArray("psigs")
                val psigs = if (psigsArr != null) {
                    List(psigsArr.length()) { idx -> psigsArr.optString(idx).trim() }
                } else {
                    emptyList()
                }
                if (urls.isNotEmpty() && chunk > 0L) {
                    return ParsedUploadPlan.Multi(
                        chunkBytes = chunk,
                        urls = urls,
                        canProxy = plan.optBoolean("canProxy", false),
                        psigs = psigs,
                        pexp = plan.optLong("pexp", 0L),
                        proxyMaxBytes = proxyMax,
                        headers = parsedHeaders,
                    )
                }
            }

            val singleUrl = plan.optString("url")
                .ifBlank { plan.optString("uploadUrl") }
                .ifBlank { plan.optString("signedUrl") }
                .trim()
            return ParsedUploadPlan.Single(
                url = singleUrl,
                headers = parsedHeaders,
                canProxy = plan.optBoolean("canProxy", false),
                psig = plan.optString("psig").trim(),
                pexp = plan.optLong("pexp", 0L),
                proxyMaxBytes = proxyMax,
            )
        }

        private val poolLock = Any()
        private val sharedConnectionPool = ConnectionPool(12, 5, TimeUnit.MINUTES)
        private val sharedDispatcher = Dispatcher().apply {
            maxRequests = 48
            maxRequestsPerHost = 16
        }

        @Volatile
        private var uncachedSharedClient: OkHttpClient? = null

        @Volatile
        private var cachedSharedClient: OkHttpClient? = null

        /**
         * Process-wide shared OkHttpClient reusing a single HTTP/2 ConnectionPool, Dispatcher,
         * and single-owner disk HTTP cache across ViewModel, Workers, Coil covers, and UpdateChecker.
         */
        fun sharedHttpClient(
            cacheDir: File? = null,
            cacheBytes: Long = com.example.openshelf.core.HardwareProfile.snapshot().httpDiskCacheBytes,
        ): OkHttpClient {
            cachedSharedClient?.let { return it }
            synchronized(poolLock) {
                cachedSharedClient?.let { return it }
                val base = uncachedSharedClient ?: OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(25, TimeUnit.SECONDS)
                    .writeTimeout(25, TimeUnit.SECONDS)
                    .followRedirects(true)
                    .followSslRedirects(false)
                    .retryOnConnectionFailure(true)
                    .connectionPool(sharedConnectionPool)
                    .dispatcher(sharedDispatcher)
                    .addNetworkInterceptor { chain ->
                        chain.proceed(applyWorkerHeadersIfNeeded(chain.request()))
                    }
                    .build()
                    .also { uncachedSharedClient = it }

                if (cacheDir == null) return base

                val httpCacheDir = File(cacheDir, "boooqd_http_cache").apply { mkdirs() }
                return base.newBuilder()
                    .cache(Cache(httpCacheDir, cacheBytes.coerceAtLeast(16L * 1024L * 1024L)))
                    .build()
                    .also { cachedSharedClient = it }
            }
        }

        private fun isPrivateOrLocalAddress(addr: java.net.InetAddress): Boolean {
            val b = addr.address
            val isUniqueLocalIpv6 = b.size == 16 && (b[0].toInt() and 0xFE) == 0xFC
            val isCarrierNatIpv4 = b.size == 4 && (b[0].toInt() and 0xFF) == 100 && (b[1].toInt() and 0xC0) == 64
            return addr.isLoopbackAddress ||
                addr.isAnyLocalAddress ||
                addr.isLinkLocalAddress ||
                addr.isSiteLocalAddress ||
                addr.isMulticastAddress ||
                isUniqueLocalIpv6 ||
                isCarrierNatIpv4
        }

        private fun verifyResolvedHostIsPublic(url: okhttp3.HttpUrl) {
            val addresses = runCatching { java.net.InetAddress.getAllByName(url.host) }.getOrNull()
                ?: throw OpenShelfApiException(400, "Could not resolve website address.")
            if (addresses.isEmpty() || addresses.any { isPrivateOrLocalAddress(it) }) {
                throw OpenShelfApiException(400, "Local or private network URLs are not allowed.")
            }
        }

        internal fun validateSafePublicLinkUrl(rawUrl: String): okhttp3.HttpUrl {
            val trimmed = rawUrl.trim()
            val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
                trimmed
            } else {
                "https://$trimmed"
            }
            val parsedUrl = normalized.toHttpUrlOrNull()
                ?: throw OpenShelfApiException(400, "Please enter a valid website URL.")
            if (parsedUrl.scheme != "https" && parsedUrl.scheme != "http") {
                throw OpenShelfApiException(400, "Only web links are supported.")
            }
            if (parsedUrl.username.isNotEmpty() || parsedUrl.password.isNotEmpty()) {
                throw OpenShelfApiException(400, "Website URL cannot contain embedded credentials.")
            }
            val host = parsedUrl.host.trim().lowercase(java.util.Locale.US)
            if (host.isEmpty() ||
                host == "localhost" ||
                host.endsWith(".localhost") ||
                host.endsWith(".local") ||
                host == "metadata.google.internal"
            ) {
                throw OpenShelfApiException(400, "Local or private network URLs are not allowed.")
            }
            val isIpLiteral = host.all { it in '0'..'9' || it == '.' } || host.contains(':')
            if (isIpLiteral) {
                val addr = runCatching { java.net.InetAddress.getByName(host) }.getOrNull()
                    ?: throw OpenShelfApiException(400, "Invalid website address.")
                if (isPrivateOrLocalAddress(addr)) {
                    throw OpenShelfApiException(400, "Local or private network URLs are not allowed.")
                }
            }
            return parsedUrl
        }

        internal const val BOOK_COVER_SELECT_COLUMNS = "id,cover_url"
        internal const val BOOK_LIST_SELECT_COLUMNS =
            "id,title,author,category,description,language,pages,size_bytes,cover_url,is_featured," +
                "view_count,download_count,like_count,rating_count,rating_avg," +
                "published_year,edition_label,author_avatar_url,uploader_id,is_private,created_at"
        internal const val BOOK_UPLOADER_SELECT_COLUMNS =
            "$BOOK_LIST_SELECT_COLUMNS,status,reject_reason"
        internal const val BOOK_DETAIL_SELECT_COLUMNS =
            "$BOOK_LIST_SELECT_COLUMNS,file_url,status"
        internal const val PROFILE_SELECT_COLUMNS = "id,display_name,username,bio,avatar_url,role,created_at"
        internal const val CATEGORY_SELECT_COLUMNS = "id,name,slug,kind,is_active,sort_order"
        internal const val NOTIFICATION_SELECT_COLUMNS = "id,title,body,is_read,created_at"
        internal const val REPORT_SELECT_COLUMNS = "id,target_type,target_id,reason,details,status,created_at"
        internal const val COLLECTION_SELECT_COLUMNS =
            "id,owner_id,name,description,kind,author_focus,accent_tone,cover_url,is_public,save_count"
        internal const val COLLECTION_BOOK_SELECT_COLUMNS = "collection_id,book_id,position"
        internal const val COLLECTION_PREVIEW_COVER_LIMIT = 8

        private const val BOOK_CACHE_TTL_MS = 5 * 60 * 1000L
        private const val COVER_CACHE_TTL_MS = 10 * 60 * 1000L
        private const val TAXONOMY_CACHE_TTL_MS = 15 * 60 * 1000L
        private const val DIRECTORY_CACHE_TTL_MS = 10 * 60 * 1000L
        private const val PROFILE_CACHE_TTL_MS = 5 * 60 * 1000L
        private const val REQUESTS_CACHE_TTL_MS = 2 * 60 * 1000L
        private const val ANNOUNCEMENT_CACHE_TTL_MS = 5 * 60 * 1000L
    }

    private data class TimedCacheEntry<T>(
        val value: T,
        val cachedAtMs: Long,
    )

    internal var cacheClockMs: () -> Long = { System.currentTimeMillis() }

    private val bookDetailCache = ConcurrentHashMap<String, TimedCacheEntry<Book>>()
    private val bookSummaryCache = ConcurrentHashMap<String, TimedCacheEntry<Book>>()
    private val bookCoverCache = ConcurrentHashMap<String, TimedCacheEntry<String>>()
    private val relatedBooksCache = ConcurrentHashMap<String, TimedCacheEntry<List<Book>>>()
    private val tagsCache = ConcurrentHashMap<Int, TimedCacheEntry<List<BookTag>>>()
    private val userProfileCache = ConcurrentHashMap<String, TimedCacheEntry<UserProfile>>()
    private val publicProfileCache = ConcurrentHashMap<String, TimedCacheEntry<UserProfile>>()
    private val publicUploaderBooksCache = ConcurrentHashMap<String, TimedCacheEntry<List<Book>>>()
    private val myUploadsCache = ConcurrentHashMap<String, TimedCacheEntry<List<Book>>>()

    @Volatile
    private var categoriesCache: TimedCacheEntry<List<Category>>? = null

    @Volatile
    private var publicAuthorsCache: TimedCacheEntry<List<CreatedAuthorEntry>>? = null

    @Volatile
    private var publicCollectionsCache: TimedCacheEntry<List<BookCollection>>? = null

    private val bookRequestsCache = ConcurrentHashMap<Int, TimedCacheEntry<List<BookRequest>>>()
    private val topUsersCache = ConcurrentHashMap<Int, TimedCacheEntry<List<TopUserSummary>>>()

    @Volatile
    private var announcementCache: TimedCacheEntry<Announcement?>? = null

    private val singleFlightScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val inFlightRequests = ConcurrentHashMap<String, Deferred<Any?>>()

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> coalesceInFlight(key: String, block: suspend () -> T): T {
        val existing = inFlightRequests[key]
        if (existing != null) {
            return existing.await() as T
        }
        val created = singleFlightScope.async(start = CoroutineStart.LAZY) {
            block()
        }
        val winner = inFlightRequests.putIfAbsent(key, created)
        if (winner != null) {
            created.cancel()
            return winner.await() as T
        }
        return try {
            created.await()
        } finally {
            inFlightRequests.remove(key, created)
        }
    }

    private fun <T> TimedCacheEntry<T>?.freshOrNull(ttlMs: Long): T? {
        val entry = this ?: return null
        val age = cacheClockMs() - entry.cachedAtMs
        return if (age in 0L..ttlMs) entry.value else null
    }

    internal fun warmBookCaches(books: List<Book>) {
        if (books.isEmpty()) return
        val now = cacheClockMs()
        for (book in books) {
            if (book.id.isBlank()) continue
            if (!book.isPrivate && book.status.equals("approved", ignoreCase = true)) {
                bookSummaryCache[book.id] = TimedCacheEntry(book, now)
                if (book.description != null && book.fileUrl.isNotBlank()) {
                    bookDetailCache["${book.id}|anon"] = TimedCacheEntry(book, now)
                }
            }
            val cover = OpenShelfConfig.normalizeWorkerCoverUrl(book.coverUrl)
            if (!cover.isNullOrBlank() && !book.isPrivate) {
                bookCoverCache[book.id] = TimedCacheEntry(cover, now)
            }
        }
    }

    internal fun getCachedBookSummary(bookId: String): Book? =
        bookSummaryCache[bookId].freshOrNull(BOOK_CACHE_TTL_MS)

    internal fun getCachedBookDetail(bookId: String, authed: Boolean = false): Book? {
        val key = if (authed) "$bookId|auth" else "$bookId|anon"
        return bookDetailCache[key].freshOrNull(BOOK_CACHE_TTL_MS)
            ?: if (authed) bookDetailCache["$bookId|anon"].freshOrNull(BOOK_CACHE_TTL_MS) else null
    }

    internal fun getCachedBookCover(bookId: String): String? =
        bookCoverCache[bookId].freshOrNull(COVER_CACHE_TTL_MS)

    fun invalidateBookCaches(bookId: String? = null) {
        if (bookId.isNullOrBlank()) {
            bookDetailCache.clear()
            bookSummaryCache.clear()
            bookCoverCache.clear()
            relatedBooksCache.clear()
            publicCollectionsCache = null
            publicUploaderBooksCache.clear()
            myUploadsCache.clear()
        } else {
            bookDetailCache.remove("$bookId|anon")
            bookDetailCache.remove("$bookId|auth")
            bookSummaryCache.remove(bookId)
            bookCoverCache.remove(bookId)
            val prefix = "$bookId|"
            val relatedIt = relatedBooksCache.keys.iterator()
            while (relatedIt.hasNext()) {
                if (relatedIt.next().startsWith(prefix)) relatedIt.remove()
            }
            publicCollectionsCache = null
            publicUploaderBooksCache.clear()
            myUploadsCache.clear()
        }
    }

    fun invalidateCatalogMetadataCaches() {
        categoriesCache = null
        tagsCache.clear()
        publicAuthorsCache = null
        publicCollectionsCache = null
    }

    fun clearSessionCaches() {
        userProfileCache.clear()
        myUploadsCache.clear()
        val it = bookDetailCache.keys.iterator()
        while (it.hasNext()) {
            if (it.next().endsWith("|auth")) it.remove()
        }
    }

    private val client: OkHttpClient by lazy { sharedHttpClient(cacheDir) }

    internal val httpClient: OkHttpClient
        get() = client

    private val largeTransferClient: OkHttpClient by lazy {
        client.newBuilder()
            .cache(null)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.MINUTES)
            .writeTimeout(15, TimeUnit.MINUTES)
            .callTimeout(45, TimeUnit.MINUTES)
            .build()
    }

    private val uploadControlClient: OkHttpClient by lazy {
        client.newBuilder()
            .cache(null)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(240, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .callTimeout(5, TimeUnit.MINUTES)
            .build()
    }

    internal fun resolveTransferMediaType(headersMap: Map<String, String>): MediaType? {
        val signedCt = headersMap.entries
            .firstOrNull { it.key.equals("content-type", ignoreCase = true) }
            ?.value
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null
        return runCatching { signedCt.toMediaType() }.getOrNull()
    }

    internal class ProgressRequestBody(
        private val file: File,
        private val mediaType: MediaType?,
        private val onBytesWritten: (written: Long, total: Long) -> Unit,
    ) : RequestBody() {
        override fun contentType(): MediaType? = mediaType
        override fun contentLength(): Long = file.length()
        override fun writeTo(sink: BufferedSink) {
            val total = file.length().coerceAtLeast(1L)
            val buffer = ByteArray(131072)
            var written = 0L
            var lastNotify = 0L
            FileInputStream(file).use { input ->
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (read == 0) continue
                    sink.write(buffer, 0, read)
                    written += read
                    val now = System.currentTimeMillis()
                    if (now - lastNotify >= 80L || written >= total) {
                        lastNotify = now
                        onBytesWritten(written, total)
                    }
                }
            }
        }
    }

    internal class SliceProgressRequestBody(
        private val file: File,
        private val offset: Long,
        private val sliceLength: Long,
        private val mediaType: MediaType?,
        private val onBytesWritten: (written: Long, total: Long) -> Unit,
    ) : RequestBody() {
        override fun contentType(): MediaType? = mediaType
        override fun contentLength(): Long = sliceLength
        override fun writeTo(sink: BufferedSink) {
            val total = sliceLength.coerceAtLeast(1L)
            val buffer = ByteArray(131072)
            var remaining = sliceLength
            var written = 0L
            var lastNotify = 0L
            java.io.RandomAccessFile(file, "r").use { raf ->
                raf.seek(offset)
                while (remaining > 0L) {
                    val toRead = minOf(buffer.size.toLong(), remaining).toInt()
                    val read = raf.read(buffer, 0, toRead)
                    if (read < 0) break
                    if (read == 0) continue
                    sink.write(buffer, 0, read)
                    remaining -= read
                    written += read
                    val now = System.currentTimeMillis()
                    if (now - lastNotify >= 80L || written >= total) {
                        lastNotify = now
                        onBytesWritten(written, total)
                    }
                }
            }
        }
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    // --- Catalog Queries ---

    suspend fun fetchBooks(
        query: String = "",
        category: String? = null,
        language: String? = null,
        author: String? = null,
        sort: BookSort = BookSort.POPULAR,
        limit: Int = 24,
        offset: Int = 0,
    ): List<Book> = withContext(Dispatchers.IO) {
        val trimmedQuery = query.trim()
        val singleFlightKey =
            "books|${sort.name}|${category.orEmpty()}|${language.orEmpty()}|${author.orEmpty()}|$trimmedQuery|$limit|$offset"
        coalesceInFlight(singleFlightKey) {
            val urlBuilder = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", BOOK_LIST_SELECT_COLUMNS)
                .addQueryParameter("status", "eq.approved")
                .addQueryParameter("is_private", "eq.false")
                .addQueryParameter("order", sort.apiOrder)
                .addQueryParameter("limit", limit.toString())
                .addQueryParameter("offset", offset.toString())

            if (!category.isNullOrBlank()) {
                urlBuilder.addQueryParameter("category", "eq.$category")
            }
            if (!language.isNullOrBlank()) {
                urlBuilder.addQueryParameter("language", "eq.$language")
            }
            if (!author.isNullOrBlank()) {
                urlBuilder.addQueryParameter("author", "eq.$author")
            }
            val q = sanitizeFilterQuery(trimmedQuery)
            if (q.isNotEmpty()) {
                urlBuilder.addQueryParameter("or", "(title.ilike.*$q*,author.ilike.*$q*,category.ilike.*$q*)")
            }

            val arr = executeSupabaseGetArray(urlBuilder.build().toString())
            val parsed = parseBookList(arr).filterNot { it.isPrivate }
            warmBookCaches(parsed)
            parsed
        }
    }

    suspend fun fetchBookById(
        bookId: String,
        accessToken: String? = null,
        forceRefresh: Boolean = false,
    ): Book? = withContext(Dispatchers.IO) {
        val cleanId = bookId.trim()
        if (cleanId.isEmpty()) return@withContext null
        val isAuthed = !accessToken.isNullOrBlank()
        val cacheKey = if (!isAuthed) "$cleanId|anon" else "$cleanId|auth"
        if (!forceRefresh) {
            bookDetailCache[cacheKey].freshOrNull(BOOK_CACHE_TTL_MS)?.let { return@withContext it }
            if (isAuthed) {
                bookDetailCache["$cleanId|anon"].freshOrNull(BOOK_CACHE_TTL_MS)?.let { return@withContext it }
            }
        }
        val fetchBlock: suspend () -> Book? = {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", BOOK_DETAIL_SELECT_COLUMNS)
                .addQueryParameter("id", "eq.$cleanId")
                .addQueryParameter("limit", "1")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            val book = if (arr.length() > 0) parseBook(arr.getJSONObject(0)) else null
            if (book != null) {
                val now = cacheClockMs()
                bookDetailCache[cacheKey] = TimedCacheEntry(book, now)
                if (!book.isPrivate && book.status.equals("approved", ignoreCase = true)) {
                    bookDetailCache["$cleanId|anon"] = TimedCacheEntry(book, now)
                    bookSummaryCache[cleanId] = TimedCacheEntry(book, now)
                }
                val normCover = OpenShelfConfig.normalizeWorkerCoverUrl(book.coverUrl)
                if (!normCover.isNullOrBlank() && !book.isPrivate) {
                    bookCoverCache[cleanId] = TimedCacheEntry(normCover, now)
                }
            }
            book
        }
        if (forceRefresh) fetchBlock() else coalesceInFlight("book|$cleanId|$isAuthed", fetchBlock)
    }

    suspend fun findExistingBookBySha256OrMetadata(
        sha256: String?,
        title: String? = null,
        author: String? = null,
        accessToken: String? = null,
        allowTitleFallback: Boolean = false,
    ): Book? = withContext(Dispatchers.IO) {
        val cleanSha = sha256?.trim()?.lowercase(java.util.Locale.ROOT).orEmpty()
        if (cleanSha.length == 64 && cleanSha.all { it in '0'..'9' || it in 'a'..'f' }) {
            val shaUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", BOOK_DETAIL_SELECT_COLUMNS)
                .addQueryParameter("sha256", "eq.$cleanSha")
                .addQueryParameter("limit", "1")
                .build().toString()
            val bySha = runCatching { executeSupabaseGetArray(shaUrl, accessToken) }.getOrNull()
                ?: if (!accessToken.isNullOrBlank()) {
                    runCatching { executeSupabaseGetArray(shaUrl, null) }.getOrNull()
                } else null
            if (bySha != null && bySha.length() > 0) {
                return@withContext parseBook(bySha.getJSONObject(0))
            }
        }

        val cleanTitle = sanitizeFilterQuery(title.orEmpty())
        if (allowTitleFallback && cleanTitle.length >= 2) {
            val cleanAuthor = sanitizeFilterQuery(author.orEmpty())
            val builder = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", BOOK_DETAIL_SELECT_COLUMNS)
                .addQueryParameter("title", "ilike.$cleanTitle")
                .addQueryParameter("limit", "1")
            if (cleanAuthor.length >= 2 && !cleanAuthor.equals("Unknown", ignoreCase = true)) {
                builder.addQueryParameter("author", "ilike.*$cleanAuthor*")
            }
            val exactArr = runCatching { executeSupabaseGetArray(builder.build().toString(), accessToken) }.getOrNull()
            if (exactArr != null && exactArr.length() > 0) {
                return@withContext parseBook(exactArr.getJSONObject(0))
            }
        }
        null
    }

    suspend fun fetchBooksByIds(
        bookIds: List<String>,
        forceRefresh: Boolean = false,
        accessToken: String? = null,
    ): List<Book> = withContext(Dispatchers.IO) {
        val cleanIds = bookIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return@withContext emptyList()
        val resolved = LinkedHashMap<String, Book>(cleanIds.size)
        val missingIds = ArrayList<String>()
        val cacheScope = if (accessToken.isNullOrBlank()) "anon" else "auth"
        for (id in cleanIds) {
            val cached = if (!forceRefresh) {
                bookDetailCache["$id|$cacheScope"].freshOrNull(BOOK_CACHE_TTL_MS)
                    ?: bookDetailCache["$id|anon"].freshOrNull(BOOK_CACHE_TTL_MS)
                    ?: bookSummaryCache[id].freshOrNull(BOOK_CACHE_TTL_MS)
            } else null
            if (cached != null) {
                resolved[id] = cached
            } else {
                missingIds.add(id)
            }
        }
        if (missingIds.isNotEmpty()) {
            val fetched = coroutineScope {
                missingIds.chunked(50).map { chunk ->
                    async {
                        val inClause = chunk.joinToString(",")
                        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                            .addQueryParameter("select", BOOK_LIST_SELECT_COLUMNS)
                            .addQueryParameter("id", "in.($inClause)")
                            .addQueryParameter("limit", chunk.size.toString())
                            .build().toString()
                        parseBookList(executeSupabaseGetArray(url, accessToken))
                    }
                }.awaitAll().flatten()
            }
            warmBookCaches(fetched)
            for (b in fetched) {
                resolved[b.id] = b
            }
        }
        cleanIds.mapNotNull { resolved[it] }
    }

    suspend fun fetchBookCoversByIds(
        bookIds: List<String>,
        forceRefresh: Boolean = false,
    ): Map<String, String> = withContext(Dispatchers.IO) {
        val cleanIds = bookIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanIds.isEmpty()) return@withContext emptyMap()
        val out = LinkedHashMap<String, String>(cleanIds.size)
        val missingIds = ArrayList<String>()
        for (id in cleanIds) {
            val cached = if (!forceRefresh) bookCoverCache[id].freshOrNull(COVER_CACHE_TTL_MS) else null
            if (!cached.isNullOrBlank()) {
                out[id] = cached
            } else {
                missingIds.add(id)
            }
        }
        if (missingIds.isNotEmpty()) {
            val chunks = coroutineScope {
                missingIds.chunked(80).map { chunk ->
                    async {
                        val inClause = chunk.joinToString(",")
                        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                            .addQueryParameter("select", BOOK_COVER_SELECT_COLUMNS)
                            .addQueryParameter("id", "in.($inClause)")
                            .addQueryParameter("limit", chunk.size.toString())
                            .build().toString()
                        runCatching { executeSupabaseGetArray(url) }.getOrElse { JSONArray() }
                    }
                }.awaitAll()
            }
            val now = cacheClockMs()
            for (arr in chunks) {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id")
                    val cover = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url"))
                    if (id.isNotBlank() && !cover.isNullOrBlank()) {
                        out[id] = cover
                        bookCoverCache[id] = TimedCacheEntry(cover, now)
                    }
                }
            }
        }
        out
    }

    suspend fun fetchRelatedBooks(
        book: Book,
        limit: Int = 6,
        forceRefresh: Boolean = false,
    ): List<Book> = withContext(Dispatchers.IO) {
        val key = "${book.id}|${book.category.trim().lowercase()}|$limit"
        if (!forceRefresh) {
            relatedBooksCache[key].freshOrNull(BOOK_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val rpcList = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/related_books")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${OpenShelfConfig.SUPABASE_ANON_KEY}")
                .post(
                    JSONObject()
                        .put("p_book", book.id)
                        .put("p_limit", limit)
                        .toString()
                        .toRequestBody(jsonMediaType)
                )
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                parseBookList(JSONArray(resp.body?.string().orEmpty())).filterNot { it.isPrivate }
            }
        }.getOrNull()
        if (rpcList != null) {
            warmBookCaches(rpcList)
            relatedBooksCache[key] = TimedCacheEntry(rpcList, cacheClockMs())
            return@withContext rpcList
        }
        if (book.category.isBlank()) return@withContext emptyList()
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
            .addQueryParameter("select", BOOK_LIST_SELECT_COLUMNS)
            .addQueryParameter("status", "eq.approved")
            .addQueryParameter("is_private", "eq.false")
            .addQueryParameter("category", "eq.${book.category}")
            .addQueryParameter("id", "neq.${book.id}")
            .addQueryParameter("order", "download_count.desc")
            .addQueryParameter("limit", limit.toString())
            .build().toString()
        val list = parseBookList(executeSupabaseGetArray(url))
        warmBookCaches(list)
        relatedBooksCache[key] = TimedCacheEntry(list, cacheClockMs())
        list
    }

    suspend fun fetchCategories(forceRefresh: Boolean = false): List<Category> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            categoriesCache.freshOrNull(TAXONOMY_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val fetchBlock: suspend () -> List<Category> = {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories".toHttpUrl().newBuilder()
                .addQueryParameter("select", CATEGORY_SELECT_COLUMNS)
                .addQueryParameter("is_active", "eq.true")
                .addQueryParameter("order", "sort_order.asc,name.asc")
                .addQueryParameter("limit", "60")
                .build().toString()
            val arr = executeSupabaseGetArray(url)
            val out = ArrayList<Category>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Category(
                        id = o.optInt("id"),
                        name = o.optString("name"),
                        slug = o.optString("slug"),
                        description = null,
                        kind = o.optString("kind", "general"),
                        isActive = o.optBoolean("is_active", true),
                        sortOrder = o.optInt("sort_order", 0),
                    )
                )
            }
            if (out.isNotEmpty()) {
                categoriesCache = TimedCacheEntry(out, cacheClockMs())
            }
            out
        }
        if (forceRefresh) fetchBlock() else coalesceInFlight("categories", fetchBlock)
    }

    suspend fun fetchTags(limit: Int = 80, forceRefresh: Boolean = false): List<BookTag> = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(1, 150)
        if (!forceRefresh) {
            tagsCache[safeLimit].freshOrNull(DIRECTORY_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val fetchBlock: suspend () -> List<BookTag> = {
            runCatching {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/tags".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "id,slug,name,kind")
                    .addQueryParameter("order", "id.desc")
                    .addQueryParameter("limit", safeLimit.toString())
                    .build().toString()
                val arr = executeSupabaseGetArray(url)
                val out = ArrayList<BookTag>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name").trim()
                    val slug = o.optString("slug").trim()
                    if (name.isNotEmpty() && slug.isNotEmpty()) {
                        out.add(
                            BookTag(
                                id = o.optLong("id", 0L),
                                slug = slug,
                                name = name,
                                kind = o.optString("kind", "general"),
                            ),
                        )
                    }
                }
                if (out.isNotEmpty()) {
                    tagsCache[safeLimit] = TimedCacheEntry(out, cacheClockMs())
                }
                out
            }.getOrDefault(emptyList())
        }
        if (forceRefresh) fetchBlock() else coalesceInFlight("tags|$safeLimit", fetchBlock)
    }

    /**
     * Best-effort registration of a user-defined niche into `public.categories`.
     * Returns the persisted [Category] (with real DB `id`) if RLS allows insert or if it already exists,
     * or `null` gracefully without failing the upload if RLS restricts category creation.
     */
    suspend fun ensureOrCreateCategory(
        rawName: String,
        accessToken: String,
    ): Category? = withContext(Dispatchers.IO) {
        val cleanName = HashtagUtils.normalizeNicheName(rawName)
        if (cleanName.isBlank()) return@withContext null
        val slug = HashtagUtils.toSafeAsciiSlug(cleanName, prefix = "niche")

        val safeName = sanitizeFilterQuery(cleanName)
        val safeSlug = sanitizeFilterQuery(slug)

        suspend fun lookupExistingCategory(): Category? = runCatching {
            val lookupUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories".toHttpUrl().newBuilder()
                .addQueryParameter("select", CATEGORY_SELECT_COLUMNS)
                .addQueryParameter("is_active", "eq.true")
                .apply {
                    if (safeName.isNotEmpty()) {
                        addQueryParameter("or", "(slug.eq.$safeSlug,name.ilike.$safeName)")
                    } else {
                        addQueryParameter("slug", "eq.$safeSlug")
                    }
                }
                .addQueryParameter("limit", "1")
                .build().toString()
            val existing = executeSupabaseGetArray(lookupUrl)
            if (existing.length() > 0) {
                val o = existing.getJSONObject(0)
                Category(
                    id = o.optInt("id"),
                    name = o.optString("name", cleanName),
                    slug = o.optString("slug", slug),
                    description = null,
                    sortOrder = o.optInt("sort_order", 0),
                )
            } else {
                null
            }
        }.getOrNull()

        lookupExistingCategory()?.let { return@withContext it }

        val created = runCatching {
            val payload = JSONObject().apply {
                put("name", cleanName)
                put("slug", slug)
                put("kind", "topic")
                put("is_active", true)
            }
            val insertUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories".toHttpUrl().newBuilder()
                .addQueryParameter("on_conflict", "slug")
                .build().toString()
            val req = Request.Builder()
                .url(insertUrl)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=ignore-duplicates,return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val arr = JSONArray(body)
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    categoriesCache = null
                    Category(
                        id = o.optInt("id"),
                        name = o.optString("name", cleanName),
                        slug = o.optString("slug", slug),
                        description = o.optNullableString("description"),
                        sortOrder = o.optInt("sort_order", 0),
                    )
                } else {
                    null
                }
            }
        }.getOrNull()

        created ?: lookupExistingCategory()
    }

    /**
     * Resolves user hashtags into persisted `public.tags` rows in parallel so up to 5 tag IDs can
     * be sent directly to `/upload/init` (`tag_ids`), and any extras can be bulk-linked after upload.
     */
    suspend fun resolveOrUpsertTags(
        rawHashtags: List<String>,
        accessToken: String,
    ): List<BookTag> = withContext(Dispatchers.IO) {
        if (rawHashtags.isEmpty()) return@withContext emptyList()
        val normalized = rawHashtags
            .map(HashtagUtils::normalizeTagName)
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .take(15)
        if (normalized.isEmpty()) return@withContext emptyList()

        val sem = Semaphore(4)
        coroutineScope {
            normalized.map { tagName ->
                async {
                    sem.withPermit {
                        val slug = HashtagUtils.toSafeAsciiSlug(tagName, prefix = "tag")
                        runCatching {
                            val payload = JSONObject().apply {
                                put("slug", slug)
                                put("name", tagName.take(60))
                                put("kind", "topic")
                            }
                            val upsertUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/tags".toHttpUrl().newBuilder()
                                .addQueryParameter("on_conflict", "slug")
                                .build().toString()
                            val req = Request.Builder()
                                .url(upsertUrl)
                                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                                .header("Authorization", "Bearer $accessToken")
                                .header("Prefer", "resolution=merge-duplicates,return=representation")
                                .post(payload.toString().toRequestBody(jsonMediaType))
                                .build()
                            client.newCall(req).execute().use { resp ->
                                if (!resp.isSuccessful) return@use null
                                val arr = JSONArray(resp.body?.string().orEmpty())
                                if (arr.length() > 0) {
                                    val o = arr.getJSONObject(0)
                                    BookTag(
                                        id = o.optLong("id", 0L),
                                        slug = o.optString("slug", slug),
                                        name = o.optString("name", tagName),
                                        kind = o.optString("kind", "topic"),
                                    )
                                } else null
                            }
                        }.getOrNull() ?: runCatching {
                            val lookupUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/tags".toHttpUrl().newBuilder()
                                .addQueryParameter("select", "id,slug,name,kind")
                                .addQueryParameter("slug", "eq.$slug")
                                .addQueryParameter("limit", "1")
                                .build().toString()
                            val arr = executeSupabaseGetArray(lookupUrl)
                            if (arr.length() > 0) {
                                val o = arr.getJSONObject(0)
                                BookTag(
                                    id = o.optLong("id", 0L),
                                    slug = o.optString("slug", slug),
                                    name = o.optString("name", tagName),
                                    kind = o.optString("kind", "topic"),
                                )
                            } else null
                        }.getOrNull()
                    }
                }
            }.awaitAll().filterNotNull().filter { it.id > 0L }
        }
    }

    /**
     * Best-effort bulk link of resolved tags into `public.book_tags`.
     */
    suspend fun attachTagsToBook(
        bookId: String,
        rawHashtags: List<String>,
        accessToken: String,
        preResolvedTags: List<BookTag>? = null,
    ): List<BookTag> = withContext(Dispatchers.IO) {
        if (bookId.isBlank()) return@withContext emptyList()
        val tagsToAttach = (preResolvedTags ?: resolveOrUpsertTags(rawHashtags, accessToken))
            .filter { it.id > 0L }
            .distinctBy { it.id }
        if (tagsToAttach.isEmpty()) return@withContext emptyList()

        val bulkPayload = JSONArray().apply {
            for (tag in tagsToAttach) {
                put(
                    JSONObject().apply {
                        put("book_id", bookId)
                        put("tag_id", tag.id)
                    },
                )
            }
        }
        val ok = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_tags")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(bulkPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)

        if (ok) {
            tagsCache.clear()
            tagsToAttach
        } else emptyList()
    }

    suspend fun fetchPublicCollections(
        allBooksById: Map<String, Book>,
        forceRefresh: Boolean = false,
    ): List<BookCollection> =
        withContext(Dispatchers.IO) {
            if (!forceRefresh) {
                publicCollectionsCache.freshOrNull(BOOK_CACHE_TTL_MS)?.let { cachedCols ->
                    return@withContext cachedCols.map { col ->
                        val refreshedCovers = BooklistAssignmentLogic.buildPreviewCoversFromBooks(
                            bookIds = col.bookIds,
                            booksById = allBooksById,
                            fallbackExistingCovers = col.previewCovers,
                        )
                        if (refreshedCovers != col.previewCovers) col.copy(previewCovers = refreshedCovers) else col
                    }
                }
            }
            val fetchBlock: suspend () -> List<BookCollection> = {
                val rpcList = runCatching {
                    val req = Request.Builder()
                        .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_public_collections")
                        .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer ${OpenShelfConfig.SUPABASE_ANON_KEY}")
                        .post(
                            JSONObject()
                                .put("p_sort", "featured")
                                .put("p_limit", 30)
                                .put("p_offset", 0)
                                .toString()
                                .toRequestBody(jsonMediaType)
                        )
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use null
                        val arr = JSONArray(resp.body?.string().orEmpty())
                        (0 until arr.length()).map { i ->
                            val o = arr.getJSONObject(i)
                            val prevArr = o.optJSONArray("preview_covers")
                            val bookIds = ArrayList<String>()
                            val covers = ArrayList<String>()
                            if (prevArr != null) {
                                for (j in 0 until prevArr.length()) {
                                    val item = prevArr.optJSONObject(j) ?: continue
                                    val bid = item.optString("book_id")
                                    if (bid.isNotEmpty()) bookIds.add(bid)
                                    val cov = OpenShelfConfig.normalizeWorkerCoverUrl(item.optNullableString("cover_url"))
                                        ?: allBooksById[bid]?.coverUrl?.takeIf { it.isNotBlank() }
                                    if (!cov.isNullOrBlank()) covers.add(cov)
                                }
                            }
                            val distinctIds = bookIds.distinct()
                            BookCollection(
                                id = o.optString("id"),
                                name = o.optString("name"),
                                description = o.optNullableString("description"),
                                kind = o.optString("kind", "somogro"),
                                authorFocus = o.optNullableString("author_focus"),
                                accentTone = o.optString("accent_tone", "evergreen"),
                                coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                                isPublic = o.optBoolean("is_public", true),
                                ownerId = o.optNullableString("owner_id").orEmpty(),
                                saveCount = o.optInt("save_count", 0),
                                iSaved = o.optBoolean("i_saved", false),
                                bookIds = distinctIds,
                                previewCovers = covers.distinct().take(COLLECTION_PREVIEW_COVER_LIMIT),
                                bookCount = o.optInt("book_count", distinctIds.size),
                            )
                        }
                    }
                }.getOrNull()
                if (rpcList != null) {
                    if (rpcList.isNotEmpty()) {
                        publicCollectionsCache = TimedCacheEntry(rpcList, cacheClockMs())
                    }
                    rpcList
                } else {
                val colUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                    .addQueryParameter("select", COLLECTION_SELECT_COLUMNS)
                    .addQueryParameter("is_public", "eq.true")
                    .addQueryParameter("order", "updated_at.desc")
                    .addQueryParameter("limit", "30")
                    .build().toString()
                val colArr = executeSupabaseGetArray(colUrl)
                if (colArr.length() == 0) {
                    emptyList()
                } else {
                    val colIds = ArrayList<String>(colArr.length())
                    for (i in 0 until colArr.length()) {
                        val cid = colArr.getJSONObject(i).optString("id").trim()
                        if (cid.isNotEmpty()) colIds.add(cid)
                    }

                    val joinUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                        .addQueryParameter("select", COLLECTION_BOOK_SELECT_COLUMNS)
                        .apply {
                            if (colIds.isNotEmpty()) {
                                addQueryParameter("collection_id", "in.(${colIds.joinToString(",")})")
                            }
                        }
                        .addQueryParameter("order", "position.asc")
                        .addQueryParameter("limit", "400")
                        .build().toString()
                    val joinArr = runCatching { executeSupabaseGetArray(joinUrl) }.getOrElse { JSONArray() }

                    val colToBooks = HashMap<String, MutableList<String>>()
                    for (i in 0 until joinArr.length()) {
                        val j = joinArr.getJSONObject(i)
                        val cid = j.optString("collection_id")
                        val bid = j.optString("book_id")
                        if (cid.isNotEmpty() && bid.isNotEmpty()) {
                            colToBooks.getOrPut(cid) { mutableListOf() }.add(bid)
                        }
                    }

                    val missingPreviewIds = colToBooks.values
                        .flatMap { it.take(COLLECTION_PREVIEW_COVER_LIMIT) }
                        .distinct()
                        .filterNot { allBooksById.containsKey(it) }
                    val extraCoversById = if (missingPreviewIds.isNotEmpty()) {
                        runCatching { fetchBookCoversByIds(missingPreviewIds) }
                            .getOrDefault(emptyMap())
                    } else {
                        emptyMap()
                    }

                    val out = ArrayList<BookCollection>(colArr.length())
                    for (i in 0 until colArr.length()) {
                        val o = colArr.getJSONObject(i)
                        val id = o.optString("id")
                        val ids = colToBooks[id].orEmpty().distinct()
                        val covers = ids
                            .mapNotNull { bid ->
                                allBooksById[bid]?.coverUrl?.takeIf { it.isNotBlank() } ?: extraCoversById[bid]
                            }
                            .distinct()
                            .take(COLLECTION_PREVIEW_COVER_LIMIT)
                        out.add(
                            BookCollection(
                                id = id,
                                name = o.optString("name"),
                                description = o.optNullableString("description"),
                                kind = o.optString("kind", "somogro"),
                                authorFocus = o.optNullableString("author_focus"),
                                accentTone = o.optString("accent_tone", "evergreen"),
                                coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                                isPublic = o.optBoolean("is_public", true),
                                ownerId = o.optNullableString("owner_id").orEmpty(),
                                saveCount = o.optInt("save_count", 0),
                                bookIds = ids,
                                previewCovers = covers,
                                bookCount = ids.size,
                            )
                        )
                    }
                    if (out.isNotEmpty()) {
                        publicCollectionsCache = TimedCacheEntry(out, cacheClockMs())
                    }
                    out
                }
                }
            }
            val cols = if (forceRefresh) fetchBlock() else coalesceInFlight("public_collections", fetchBlock)
            cols.map { col ->
                val refreshedCovers = BooklistAssignmentLogic.buildPreviewCoversFromBooks(
                    bookIds = col.bookIds,
                    booksById = allBooksById,
                    fallbackExistingCovers = col.previewCovers,
                )
                if (refreshedCovers != col.previewCovers) col.copy(previewCovers = refreshedCovers) else col
            }
        }

    suspend fun fetchBookRequests(
        limit: Int = 40,
        forceRefresh: Boolean = false,
    ): List<BookRequest> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            bookRequestsCache[limit].freshOrNull(REQUESTS_CACHE_TTL_MS)?.let { return@withContext it }
        }
        coalesceInFlight("book_requests|$limit") {
            if (!forceRefresh) {
                bookRequestsCache[limit].freshOrNull(REQUESTS_CACHE_TTL_MS)?.let { return@coalesceInFlight it }
            }
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id,requester_id,title,author,category_id,note,cover_url,status,reject_reason,fulfilled_book_id,vote_count,created_at")
                .addQueryParameter("order", "vote_count.desc,created_at.desc")
                .addQueryParameter("limit", limit.toString())
                .build().toString()
            val arr = executeSupabaseGetArray(url)
            val out = ArrayList<BookRequest>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val stripped = BookArchiveMetaCodec.stripRequestCoverTag(o.optNullableString("note"))
                val coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(
                    o.optNullableString("cover_url") ?: stripped.coverUrl
                )
                out.add(
                    BookRequest(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        author = o.optString("author"),
                        requesterId = o.optNullableString("requester_id"),
                        categoryId = if (o.isNull("category_id")) null else o.optInt("category_id"),
                        note = stripped.cleanNote,
                        coverUrl = coverUrl,
                        status = o.optString("status", "open"),
                        rejectReason = o.optNullableString("reject_reason"),
                        fulfilledBookId = o.optNullableString("fulfilled_book_id"),
                        voteCount = o.optInt("vote_count", 0),
                        createdAt = o.optString("created_at"),
                        resourceLink = stripped.resourceLink,
                        customNiche = stripped.customNiche,
                        referenceImageUrls = stripped.referenceImageUrls,
                    )
                )
            }
            bookRequestsCache[limit] = TimedCacheEntry(out, cacheClockMs())
            out
        }
    }

    suspend fun fetchReviews(bookId: String): List<BookReview> = withContext(Dispatchers.IO) {
        val arr = runCatching {
            val feedUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/review_feed".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id,book_id,user_id,rating,body,display_name,created_at")
                .addQueryParameter("book_id", "eq.$bookId")
                .addQueryParameter("order", "created_at.desc")
                .addQueryParameter("limit", "30")
                .build().toString()
            executeSupabaseGetArray(feedUrl)
        }.getOrElse {
            val fallbackUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_reviews".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id,book_id,user_id,rating,body,created_at")
                .addQueryParameter("book_id", "eq.$bookId")
                .addQueryParameter("status", "eq.visible")
                .addQueryParameter("order", "created_at.desc")
                .addQueryParameter("limit", "30")
                .build().toString()
            executeSupabaseGetArray(fallbackUrl)
        }
        val out = ArrayList<BookReview>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(
                BookReview(
                    id = o.optString("id"),
                    bookId = o.optString("book_id"),
                    authorName = o.optNullableString("display_name")
                        ?: o.optNullableString("reviewer_name")
                        ?: o.optNullableString("author_name")
                        ?: "Reader",
                    rating = o.optInt("rating", 5).coerceIn(1, 5),
                    body = o.optString("body"),
                    createdAt = o.optString("created_at"),
                )
            )
        }
        out
    }

    suspend fun fetchTopUsers(
        limit: Int = 20,
        forceRefresh: Boolean = false,
    ): List<TopUserSummary> = withContext(Dispatchers.IO) {
        val safeLimit = limit.coerceIn(5, 40)
        if (!forceRefresh) {
            topUsersCache[safeLimit].freshOrNull(DIRECTORY_CACHE_TTL_MS)?.let { return@withContext it }
        }
        coalesceInFlight("top_users|$safeLimit") {
            if (!forceRefresh) {
                topUsersCache[safeLimit].freshOrNull(DIRECTORY_CACHE_TTL_MS)?.let { return@coalesceInFlight it }
            }
            val booksUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", "uploader_id,download_count,view_count,like_count,rating_avg,rating_count")
                .addQueryParameter("status", "eq.approved")
                .addQueryParameter("is_private", "eq.false")
                .addQueryParameter("uploader_id", "not.is.null")
                .addQueryParameter("order", "download_count.desc")
                .addQueryParameter("limit", "150")
                .build().toString()

            val booksArr = runCatching { executeSupabaseGetArray(booksUrl) }.getOrElse { JSONArray() }
            data class UserAgg(
                var books: Int = 0,
                var downloads: Int = 0,
                var views: Int = 0,
                var likes: Int = 0,
                var ratingWeightedSum: Double = 0.0,
                var ratingWeightTotal: Int = 0,
            )

            val statsByUid = LinkedHashMap<String, UserAgg>()
            for (i in 0 until booksArr.length()) {
                val o = booksArr.getJSONObject(i)
                val uid = o.optNullableString("uploader_id") ?: continue
                val agg = statsByUid.getOrPut(uid) { UserAgg() }
                agg.books += 1
                agg.downloads += o.optInt("download_count", 0)
                agg.views += o.optInt("view_count", 0)
                agg.likes += o.optInt("like_count", 0)
                val rCount = o.optInt("rating_count", 0)
                val rAvg = o.optDouble("rating_avg", 0.0)
                if (rCount > 0 && rAvg > 0.0) {
                    agg.ratingWeightedSum += rAvg * rCount
                    agg.ratingWeightTotal += rCount
                }
            }

            if (statsByUid.isEmpty()) {
                topUsersCache[safeLimit] = TimedCacheEntry(emptyList(), cacheClockMs())
                return@coalesceInFlight emptyList()
            }

            val rankedUids = statsByUid.entries
                .sortedByDescending { (_, a) -> (a.books * 120) + (a.downloads * 2) + (a.views / 4) + (a.likes * 5) }
                .take(safeLimit)
                .map { it.key }

            val inClause = rankedUids.joinToString(",")
            val publicProfilesUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/public_profiles".toHttpUrl().newBuilder()
                .addQueryParameter("select", PROFILE_SELECT_COLUMNS)
                .addQueryParameter("id", "in.($inClause)")
                .addQueryParameter("limit", rankedUids.size.toString())
                .build().toString()

            val profArr = runCatching { executeSupabaseGetArray(publicProfilesUrl) }
                .getOrNull()
                ?.takeIf { it.length() > 0 }
                ?: runCatching {
                    val profilesUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                        .addQueryParameter("select", PROFILE_SELECT_COLUMNS)
                        .addQueryParameter("id", "in.($inClause)")
                        .addQueryParameter("limit", rankedUids.size.toString())
                        .build().toString()
                    executeSupabaseGetArray(profilesUrl)
                }.getOrElse { JSONArray() }
            val profileById = HashMap<String, UserProfile>(profArr.length())
            for (i in 0 until profArr.length()) {
                val p = parseProfile(profArr.getJSONObject(i))
                if (p.id.isNotBlank()) profileById[p.id] = p
            }

            val ranked = rankedUids.mapNotNull { uid ->
                val agg = statsByUid[uid] ?: return@mapNotNull null
                val prof = profileById[uid] ?: return@mapNotNull null
                TopUserSummary(
                    id = prof.id,
                    displayName = prof.displayName,
                    username = prof.username,
                    avatarUrl = prof.avatarUrl,
                    bio = prof.bio,
                    role = prof.role,
                    bookCount = agg.books,
                    totalDownloads = agg.downloads,
                    totalViews = agg.views,
                    totalLikes = agg.likes,
                    avgRating = if (agg.ratingWeightTotal > 0) agg.ratingWeightedSum / agg.ratingWeightTotal else 0.0,
                )
            }
            topUsersCache[safeLimit] = TimedCacheEntry(ranked, cacheClockMs())
            ranked
        }
    }

    // --- Authenticated Write Operations (Supabase PostgREST) ---

    suspend fun submitReview(
        bookId: String,
        session: UserSession,
        rating: Int,
        body: String,
    ) = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("book_id", bookId)
            put("user_id", session.userId)
            put("rating", rating.coerceIn(1, 5))
            put("body", body.trim())
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_reviews".toHttpUrl().newBuilder()
            .addQueryParameter("on_conflict", "book_id,user_id")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not post review"))
            }
        }
    }

    data class LinkMetadataResult(
        val url: String,
        val title: String? = null,
        val author: String? = null,
        val description: String? = null,
        val imageUrl: String? = null,
        val imageUrls: List<String> = emptyList(),
        val siteName: String? = null,
    )

    suspend fun fetchLinkMetadata(rawUrl: String): LinkMetadataResult = withContext(Dispatchers.IO) {
        val parsedUrl = validateSafePublicLinkUrl(rawUrl)
        verifyResolvedHostIsPublic(parsedUrl)
        val req = Request.Builder()
            .url(parsedUrl)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Mobile Safari/537.36")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val finalUrl = validateSafePublicLinkUrl(resp.request.url.toString())
            verifyResolvedHostIsPublic(finalUrl)
            val contentType = resp.header("Content-Type").orEmpty().lowercase(java.util.Locale.US)
            if (!resp.isSuccessful) {
                return@withContext LinkMetadataResult(
                    url = finalUrl.toString(),
                    title = finalUrl.pathSegments.lastOrNull()?.takeIf { it.isNotBlank() }
                        ?.substringBeforeLast('.')
                        ?.replace(Regex("[-_]+"), " ")
                        ?.trim(),
                    siteName = finalUrl.host.removePrefix("www."),
                )
            }
            if (contentType.startsWith("image/")) {
                val directImg = finalUrl.toString()
                return@withContext LinkMetadataResult(
                    url = directImg,
                    title = finalUrl.pathSegments.lastOrNull()?.substringBeforeLast('.')?.replace(Regex("[-_]+"), " ")?.trim(),
                    imageUrl = directImg,
                    imageUrls = listOf(directImg),
                    siteName = finalUrl.host.removePrefix("www."),
                )
            }
            if (!contentType.contains("html") && !contentType.contains("xml")) {
                val guessedTitle = finalUrl.pathSegments.lastOrNull()?.takeIf { it.isNotBlank() }
                    ?.substringBeforeLast('.')
                    ?.replace(Regex("[-_]+"), " ")
                    ?.trim()
                return@withContext LinkMetadataResult(
                    url = finalUrl.toString(),
                    title = guessedTitle,
                    siteName = finalUrl.host.removePrefix("www."),
                )
            }
            val maxMetaBytes = 524_288
            val slice = resp.body?.byteStream()?.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (total < maxMetaBytes) {
                    val toRead = minOf(buf.size, maxMetaBytes - total)
                    val read = input.read(buf, 0, toRead)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toByteArray()
            } ?: ByteArray(0)
            val html = String(slice, Charsets.UTF_8)

            fun findMeta(attr: String, key: String): String? {
                val p1 = Regex(
                    """<meta[^>]*$attr\s*=\s*["']${Regex.escape(key)}["'][^>]*content\s*=\s*["']([^"']+)["']""",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
                )
                val p2 = Regex(
                    """<meta[^>]*content\s*=\s*["']([^"']+)["'][^>]*$attr\s*=\s*["']${Regex.escape(key)}["']""",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
                )
                val raw = p1.find(html)?.groupValues?.getOrNull(1)
                    ?: p2.find(html)?.groupValues?.getOrNull(1)
                    ?: return null
                return decodeHtmlEntities(raw).trim().takeIf { it.isNotEmpty() }
            }

            fun findAllMeta(attr: String, key: String): List<String> {
                val p1 = Regex(
                    """<meta[^>]*$attr\s*=\s*["']${Regex.escape(key)}["'][^>]*content\s*=\s*["']([^"']+)["']""",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
                )
                val p2 = Regex(
                    """<meta[^>]*content\s*=\s*["']([^"']+)["'][^>]*$attr\s*=\s*["']${Regex.escape(key)}["']""",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
                )
                return (p1.findAll(html) + p2.findAll(html))
                    .mapNotNull { m -> m.groupValues.getOrNull(1)?.let { decodeHtmlEntities(it).trim() }?.takeIf { it.isNotEmpty() } }
                    .toList()
            }

            val htmlTitle = Regex(
                """<title[^>]*>([\s\S]*?)</title>""",
                RegexOption.IGNORE_CASE,
            ).find(html)?.groupValues?.getOrNull(1)?.let { decodeHtmlEntities(it).replace(Regex("""\s+"""), " ").trim() }
                ?.takeIf { it.isNotEmpty() }

            val title = findMeta("property", "og:title")
                ?: findMeta("name", "twitter:title")
                ?: findMeta("name", "citation_title")
                ?: htmlTitle
            val author = findMeta("name", "author")
                ?: findMeta("property", "article:author")
                ?: findMeta("property", "book:author")
                ?: findMeta("name", "citation_author")
            val desc = findMeta("property", "og:description")
                ?: findMeta("name", "twitter:description")
                ?: findMeta("name", "description")

            // Collect ALL images found across metadata, JSON-LD, link tags, and <img> tags
            val collectedImages = LinkedHashSet<String>()
            fun addImageCandidate(rawCandidate: String?) {
                val cleaned = rawCandidate?.let { decodeHtmlEntities(it).trim() }?.takeIf { it.isNotEmpty() } ?: return
                if (cleaned.startsWith("data:", true) || cleaned.startsWith("blob:", true)) return
                val absUrl = if (cleaned.startsWith("//")) {
                    "${finalUrl.scheme}:$cleaned"
                } else {
                    runCatching { finalUrl.resolve(cleaned)?.toString() }.getOrNull() ?: cleaned
                }
                if (!absUrl.startsWith("http://", true) && !absUrl.startsWith("https://", true)) return
                val low = absUrl.lowercase(java.util.Locale.US)
                val pathOnly = low.substringBefore('?').substringBefore('#')
                if (pathOnly.endsWith(".svg") || pathOnly.endsWith(".ico")) return
                if (low.contains("1x1") || low.contains("pixel") || low.contains("spacer") ||
                    low.contains("blank.gif") || low.contains("transparent.png") ||
                    low.contains("doubleclick") || low.contains("google-analytics") ||
                    low.contains("facebook.com/tr") || low.contains("gravatar.com/avatar")
                ) {
                    return
                }
                collectedImages.add(absUrl)
            }

            // 1. OpenGraph / Twitter / schema meta tags first (highest cover accuracy)
            listOf(
                findAllMeta("property", "og:image:secure_url"),
                findAllMeta("property", "og:image"),
                findAllMeta("property", "og:image:url"),
                findAllMeta("name", "twitter:image"),
                findAllMeta("name", "twitter:image:src"),
                findAllMeta("itemprop", "image"),
            ).flatten().forEach(::addImageCandidate)

            // 2. <link rel="image_src" href="...">
            Regex(
                """<link[^>]*rel\s*=\s*["']image_src["'][^>]*href\s*=\s*["']([^"']+)["']""",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
            ).findAll(html).forEach { addImageCandidate(it.groupValues.getOrNull(1)) }

            // 3. JSON-LD "image" URLs
            Regex(
                """"image"\s*:\s*["'](https?://[^"']+\.(?:jpg|jpeg|png|webp|avif|gif)(?:\?[^"']*)?)["']""",
                RegexOption.IGNORE_CASE,
            ).findAll(html).forEach { addImageCandidate(it.groupValues.getOrNull(1)) }

            // 4. All <img> elements (data-src, data-original, data-lazy-src, src, highest-res srcset)
            val imgTagRegex = Regex("""<img\b([^>]+)>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            val attrRegex = Regex("""\b(data-src|data-original|data-lazy-src|data-hi-res-src|src|srcset|data-srcset|width|height)\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            imgTagRegex.findAll(html).forEach { imgMatch ->
                val attrsText = imgMatch.groupValues[1]
                val attrs = mutableMapOf<String, String>()
                attrRegex.findAll(attrsText).forEach { am ->
                    attrs[am.groupValues[1].lowercase(java.util.Locale.US)] = am.groupValues[2]
                }
                val wNum = attrs["width"]?.filter { it.isDigit() }?.toIntOrNull()
                val hNum = attrs["height"]?.filter { it.isDigit() }?.toIntOrNull()
                if ((wNum != null && wNum in 1..44) || (hNum != null && hNum in 1..44)) {
                    return@forEach
                }
                val srcsetRaw = attrs["data-srcset"] ?: attrs["srcset"]
                if (!srcsetRaw.isNullOrBlank()) {
                    val bestFromSrcset = srcsetRaw.split(',')
                        .mapNotNull { entry ->
                            val parts = entry.trim().split(Regex("""\s+"""))
                            val candidate = parts.firstOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                            val descriptor = parts.getOrNull(1)?.filter { it.isDigit() }?.toIntOrNull() ?: 0
                            candidate to descriptor
                        }
                        .maxByOrNull { it.second }
                        ?.first
                    if (bestFromSrcset != null) {
                        addImageCandidate(bestFromSrcset)
                    }
                }
                addImageCandidate(attrs["data-hi-res-src"])
                addImageCandidate(attrs["data-original"])
                addImageCandidate(attrs["data-lazy-src"])
                addImageCandidate(attrs["data-src"])
                addImageCandidate(attrs["src"])
            }

            val finalImages = collectedImages.take(24)
            val siteName = findMeta("property", "og:site_name")
                ?: finalUrl.host.removePrefix("www.")

            LinkMetadataResult(
                url = finalUrl.toString(),
                title = title?.take(180),
                author = author?.take(120),
                description = desc?.take(500),
                imageUrl = finalImages.firstOrNull(),
                imageUrls = finalImages,
                siteName = siteName?.take(60),
            )
        }
    }

    private fun decodeHtmlEntities(src: String): String {
        var out = src
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        out = Regex("""&#(\d+);""").replace(out) { m ->
            m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
        }
        out = Regex("""&#x([0-9a-fA-F]+);""").replace(out) { m ->
            m.groupValues[1].toIntOrNull(16)?.toChar()?.toString() ?: m.value
        }
        return out
    }

    suspend fun submitBookRequest(
        session: UserSession,
        title: String,
        author: String,
        categoryId: Int?,
        note: String?,
        resourceLink: String? = null,
        customNiche: String? = null,
        coverUrl: String? = null,
        referenceImageUrls: List<String> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        val encodedNote = BookArchiveMetaCodec.encodeRequestNote(
            baseNote = note,
            resourceLink = resourceLink,
            customNiche = customNiche,
            coverUrl = coverUrl,
            referenceImageUrls = referenceImageUrls,
        )
        val payload = JSONObject().apply {
            put("requester_id", session.userId)
            put("title", title.trim())
            put("author", author.trim())
            if (categoryId != null) put("category_id", categoryId)
            if (!encodedNote.isNullOrBlank()) put("note", encodedNote)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not submit request"))
            }
        }
        bookRequestsCache.clear()
    }

    suspend fun updateBookRequest(
        session: UserSession,
        requestId: String,
        title: String,
        author: String,
        categoryId: Int?,
        note: String?,
        resourceLink: String? = null,
        customNiche: String? = null,
        coverUrl: String? = null,
        referenceImageUrls: List<String> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        val encodedNote = BookArchiveMetaCodec.encodeRequestNote(
            baseNote = note,
            resourceLink = resourceLink,
            customNiche = customNiche,
            coverUrl = coverUrl,
            referenceImageUrls = referenceImageUrls,
        )
        val payload = JSONObject().apply {
            put("title", title.trim())
            put("author", author.trim())
            if (categoryId != null) put("category_id", categoryId) else put("category_id", JSONObject.NULL)
            put("note", if (!encodedNote.isNullOrBlank()) encodedNote else JSONObject.NULL)
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests".toHttpUrl().newBuilder()
            .addQueryParameter("id", "eq.$requestId")
            .addQueryParameter("requester_id", "eq.${session.userId}")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Prefer", "return=minimal")
            .patch(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update request"))
            }
        }
        bookRequestsCache.clear()
    }

    suspend fun deleteBookRequest(
        requestId: String,
        session: UserSession,
    ) = withContext(Dispatchers.IO) {
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests".toHttpUrl().newBuilder()
            .addQueryParameter("id", "eq.$requestId")
            .addQueryParameter("requester_id", "eq.${session.userId}")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .delete()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not delete request"))
            }
        }
        bookRequestsCache.clear()
    }

    suspend fun toggleRequestVote(
        requestId: String,
        session: UserSession,
        upvote: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (upvote) {
            val payload = JSONObject().apply {
                put("request_id", requestId)
                put("user_id", session.userId)
            }
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/request_votes")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${session.accessToken}")
                .header("Prefer", "return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 409) {
                    throw OpenShelfApiException(resp.code, "Vote failed")
                }
            }
        } else {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/request_votes".toHttpUrl().newBuilder()
                .addQueryParameter("request_id", "eq.$requestId")
                .addQueryParameter("user_id", "eq.${session.userId}")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${session.accessToken}")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Unvote failed"))
                }
            }
        }
        bookRequestsCache.clear()
    }

    // --- Supabase Native Google ID Token & PKCE OAuth ---

    /**
     * Resolves the active public Google Web Client ID dynamically from the Worker `/app/config`,
     * Supabase `site_settings`, or Supabase Google OAuth authorize redirect location.
     */
    suspend fun fetchPublicGoogleClientId(): String? = withContext(Dispatchers.IO) {
        // 1. Cloudflare Worker /app/config (mirroring src/api/config.ts)
        runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/app/config")
                .header("Origin", OpenShelfConfig.WEB_BASE_URL)
                .header("Referer", "${OpenShelfConfig.WEB_BASE_URL}/")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val cid = JSONObject(resp.body?.string().orEmpty()).optString("google_client_id").trim()
                    if (cid.endsWith(".apps.googleusercontent.com")) return@withContext cid
                }
            }
        }

        // 2. Supabase public site_settings row
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/site_settings".toHttpUrl().newBuilder()
                .addQueryParameter("select", "key,value")
                .addQueryParameter("key", "eq.google_client_id")
                .addQueryParameter("limit", "1")
                .build().toString()
            val arr = executeSupabaseGetArray(url)
            if (arr.length() > 0) {
                val cid = arr.getJSONObject(0).optString("value").trim()
                if (cid.endsWith(".apps.googleusercontent.com")) return@withContext cid
            }
        }

        // 3. Extract active client_id straight from Supabase GoTrue's Google OAuth Location redirect
        runCatching {
            val noRedirectClient = client.newBuilder()
                .followRedirects(false)
                .connectTimeout(4, TimeUnit.SECONDS)
                .readTimeout(4, TimeUnit.SECONDS)
                .build()
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/authorize?provider=google")
                .get()
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location")?.trim().orEmpty()
                if (location.isNotEmpty()) {
                    val cid = location.toHttpUrl().queryParameter("client_id")?.trim().orEmpty()
                    if (cid.endsWith(".apps.googleusercontent.com")) return@withContext cid
                }
            }
        }

        null
    }

    suspend fun signInWithGoogleIdToken(
        idToken: String,
        rawNonce: String,
        fallbackEmail: String = "",
        fallbackName: String = "",
    ): UserSession = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("provider", "google")
            put("id_token", idToken)
            put("nonce", rawNonce)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=id_token")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Google sign-in failed"))
            }
            parseAuthSession(JSONObject(body), fallbackEmail, fallbackName)
        }
    }

    suspend fun signInWithEmailPassword(
        email: String,
        password: String,
    ): UserSession = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        val payload = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=password")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Invalid email or password"))
            }
            parseAuthSession(JSONObject(body), cleanEmail, "")
        }
    }

    suspend fun signUpWithEmailPassword(
        email: String,
        password: String,
        displayName: String = "",
    ): UserSession = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim()
        val payload = JSONObject().apply {
            put("email", cleanEmail)
            put("password", password)
            if (cleanName.isNotEmpty()) {
                put(
                    "data",
                    JSONObject().apply {
                        put("full_name", cleanName)
                        put("display_name", cleanName)
                    },
                )
            }
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/signup")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Could not create account"))
            }
            val json = JSONObject(body)
            if (json.optString("access_token").isBlank()) {
                throw OpenShelfApiException(
                    202,
                    "Account created! Please verify your email inbox, then sign in.",
                )
            }
            parseAuthSession(json, cleanEmail, cleanName)
        }
    }

    suspend fun refreshAuthSessionDetailed(refreshToken: String): AuthRefreshResult = withContext(Dispatchers.IO) {
        if (refreshToken.isBlank()) {
            return@withContext AuthRefreshResult.InvalidToken("Missing refresh token")
        }
        val payload = JSONObject().apply {
            put("refresh_token", refreshToken)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/auth/v1/token?grant_type=refresh_token")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        try {
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful) {
                    return@withContext AuthRefreshResult.Success(parseAuthSession(JSONObject(body), "", ""))
                }
                val msg = parseErrorBody(body, "Your session expired. Please sign in again.")
                if (resp.code == 400 || resp.code == 401 || resp.code == 403 || resp.code == 422) {
                    AuthRefreshResult.InvalidToken(msg)
                } else {
                    AuthRefreshResult.TransientError(msg)
                }
            }
        } catch (e: Exception) {
            AuthRefreshResult.TransientError("Couldn't verify your session right now. Please check your connection.")
        }
    }

    // --- PDFGate v6.0.0 Worker (api.boooqd.com) Config, Tickets & PDF Streaming ---

    suspend fun fetchWorkerAppConfig(): WorkerAppConfig? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/app/config")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                parseWorkerAppConfig(JSONObject(resp.body?.string().orEmpty()))
            }
        }.getOrNull()
    }

    suspend fun requestPdfTicket(
        bookId: String,
        scope: String,
        accessToken: String,
        turnstileToken: String = "",
    ): PdfTicket = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            throw OpenShelfApiException(401, "লগইন করুন")
        }
        val payload = JSONObject().apply {
            put("book_id", bookId)
            put("scope", scope)
            if (turnstileToken.isNotBlank()) put("turnstile", turnstileToken.trim())
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/download/ticket")
            .header("Authorization", "Bearer $cleanToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Couldn't open this book right now. Please try again."))
            }
            val json = JSONObject(body)
            val rawUrl = json.optString("url")
            val url = resolveWorkerUrl(rawUrl)
            if (url.isBlank()) throw OpenShelfApiException(500, "This book isn't available to open right now.")
            val sizeBytes = if (json.has("size_bytes") && !json.isNull("size_bytes")) {
                json.optLong("size_bytes", 0L).takeIf { it > 0L }
            } else null
            val resolvedScope = json.optString("scope", scope).ifBlank { scope }
            val maxChunk = json.optLong("max_chunk_bytes", DEFAULT_WORKER_CHUNK_BYTES)
                .takeIf { it > 0L }
                ?.let { clampWorkerChunkBytes(it) }
                ?: DEFAULT_WORKER_CHUNK_BYTES
            val deviceCacheSec = json.optLong("device_cache_sec", OpenShelfConfig.DEFAULT_DEVICE_CACHE_SEC)
                .coerceAtLeast(0L)
            val resolvedMime = json.optNullableString("mime_type")
            val resolvedExt = json.optNullableString("extension")
            val resolvedFormat = json.optNullableString("format")
                ?.let { com.example.openshelf.core.BookFormatSupport.normalizeFormatToken(it) }
                ?.takeIf { it.isNotBlank() }
                ?: com.example.openshelf.core.BookFormatSupport.normalizeFormatToken(resolvedExt).takeIf { it.isNotBlank() }
                ?: com.example.openshelf.core.BookFormatSupport.normalizeFormatToken(resolvedMime).takeIf { it.isNotBlank() }
                ?: "pdf"
            PdfTicket(
                url = url,
                scope = resolvedScope,
                bookId = json.optString("book_id", bookId).ifBlank { bookId },
                sizeBytes = sizeBytes,
                sha256 = json.optNullableString("sha256"),
                lastPage = json.optInt("last_page", 1).coerceAtLeast(1),
                readStrict = json.optBoolean("read_strict", resolvedScope == "read"),
                maxChunkBytes = maxChunk,
                deviceCacheSec = deviceCacheSec,
                exp = json.optLong("exp", 0L),
                token = json.optNullableString("token"),
                format = resolvedFormat,
                mimeType = resolvedMime,
                extension = resolvedExt,
                allowFullRead = json.optBoolean("allow_full_read", false),
            )
        }
    }

    suspend fun reportBookEvent(
        bookId: String,
        action: String,
        accessToken: String,
        lastPage: Int? = null,
    ) = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        val cleanAction = action.trim().lowercase(java.util.Locale.ROOT)
        if (bookId.isBlank() || cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            return@withContext
        }
        if (cleanAction !in setOf("read", "view", "download")) return@withContext
        runCatching {
            val payload = JSONObject().apply {
                put("book_id", bookId)
                put("action", cleanAction)
                if (cleanAction == "read") {
                    put("last_page", (lastPage ?: 1).coerceIn(1, 100_000))
                }
            }
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/book/event")
                .header("Authorization", "Bearer $cleanToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun reportReadingProgress(bookId: String, lastPage: Int, accessToken: String) =
        reportBookEvent(
            bookId = bookId,
            action = "read",
            accessToken = accessToken,
            lastPage = lastPage,
        )

    suspend fun fetchAdminHfAccounts(accessToken: String): HfAccountsSummary = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            throw OpenShelfApiException(401, "Admin sign-in required")
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/admin/hf-accounts")
            .header("Authorization", "Bearer $cleanToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Could not load HF storage accounts (${resp.code})"))
            }
            val json = JSONObject(body)
            val arr = json.optJSONArray("accounts") ?: JSONArray()
            val accounts = (0 until arr.length()).mapNotNull { idx ->
                val o = arr.optJSONObject(idx) ?: return@mapNotNull null
                HfStorageAccount(
                    slot = o.optInt("slot", idx + 1),
                    keyId = o.optString("key_id", ""),
                    envVar = o.optString("env_var", ""),
                    repo = o.optString("repo", ""),
                    label = o.optString("label", ""),
                    source = o.optString("source", ""),
                    status = o.optString("status", "ok"),
                    active = o.optBoolean("active", true),
                    error = o.optNullableString("error"),
                    bookCount = o.optInt("book_count", 0),
                    usedBytes = o.optLong("used_bytes", 0L),
                    capacityBytes = o.optLong("capacity_bytes", 0L),
                    usedGb = o.optDouble("used_gb", 0.0),
                    freeGb = o.optDouble("free_gb", 0.0),
                    usableFreeGb = o.optDouble("usable_free_gb", 0.0),
                    usagePct = o.optDouble("usage_pct", 0.0),
                    createdAt = o.optNullableString("created_at"),
                )
            }
            HfAccountsSummary(
                reservePct = json.optInt("reserve_pct", 20),
                secretSource = json.optString("secret_source", "none"),
                totalKeys = json.optInt("total_keys", accounts.size),
                activeKeys = json.optInt("active_keys", accounts.count { it.active && it.status.equals("ok", true) }),
                invalidKeys = json.optInt("invalid_keys", accounts.count { !it.status.equals("ok", true) }),
                accounts = accounts,
            )
        }
    }

    suspend fun upsertAdminHfAccount(
        accessToken: String,
        token: String? = null,
        repo: String? = null,
        capacityGb: Double? = null,
        usedGb: Double? = null,
        label: String? = null,
        active: Boolean? = null,
    ): String = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            throw OpenShelfApiException(401, "Admin sign-in required")
        }
        val payload = JSONObject().apply {
            token?.trim()?.takeIf { it.isNotEmpty() }?.let { put("token", it) }
            repo?.trim()?.takeIf { it.isNotEmpty() }?.let { put("repo", it) }
            if (capacityGb != null && capacityGb > 0.0) put("capacity_gb", capacityGb)
            if (usedGb != null && usedGb >= 0.0) put("used_gb", usedGb)
            label?.trim()?.takeIf { it.isNotEmpty() }?.let { put("label", it.take(60)) }
            if (active != null) put("active", active)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/admin/hf-account")
            .header("Authorization", "Bearer $cleanToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        uploadControlClient.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Could not save HF account (${resp.code})"))
            }
            val json = runCatching { JSONObject(body) }.getOrNull()
            json?.optString("repo").orEmpty().ifBlank { repo.orEmpty() }
        }
    }

    suspend fun fetchWorkerHealth(healthKey: String): WorkerHealthStatus = withContext(Dispatchers.IO) {
        val cleanKey = healthKey.trim()
        if (cleanKey.isBlank()) {
            throw OpenShelfApiException(400, "Health key is required")
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/health")
            .header("X-Health-Key", cleanKey)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val msg = if (resp.code == 404) {
                    "Invalid Health Key or /health disabled (404)"
                } else {
                    parseErrorBody(body, "Health check failed (${resp.code})")
                }
                throw OpenShelfApiException(resp.code, msg)
            }
            val j = JSONObject(body)
            WorkerHealthStatus(
                ok = j.optBoolean("ok", false),
                version = j.optString("version", ""),
                domainLock = j.optBoolean("domain_lock", false),
                edgeCacheR2Only = j.optBoolean("edge_cache_r2_only", false),
                fastRpc = j.optBoolean("fast_rpc", false),
                tokenV2Encrypted = j.optBoolean("token_v2_encrypted", false),
                r2 = j.optBoolean("r2", false),
                r2Books = j.optBoolean("r2_books", false),
                r2BudgetMb = j.optInt("r2_budget_mb", 0),
                r2MaxMb = j.optInt("r2_max_mb", 0),
                r2PromoteHits = j.optInt("r2_promote_hits", 0),
                r2IdleDays = j.optInt("r2_idle_days", 0),
                r2Evict = j.optString("r2_evict", ""),
                hfReservePct = j.optInt("hf_reserve_pct", 20),
                hfTokenSource = j.optString("hf_token_source", "none"),
                hfKeysConfigured = j.optInt("hf_keys_configured", 0),
                kv = j.optBoolean("kv", false),
                rlIp = j.optBoolean("rl_ip", false),
                rlUser = j.optBoolean("rl_user", false),
                turnstile = j.optBoolean("turnstile", false),
                jwksCached = j.optInt("jwks_cached", 0),
                timestamp = j.optString("timestamp", ""),
            )
        }
    }

    suspend fun downloadPdfWithTicket(
        ticket: PdfTicket,
        targetFile: File,
        accessToken: String? = null,
        resumeFromBytes: Long = 0L,
        onByteProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val resolvedRawUrl = resolveWorkerUrl(ticket.url)
        val cleanReq = extractCleanTicketRequest(resolvedRawUrl, ticket.token)
        val primaryHeaders = if (!cleanReq.ticketToken.isNullOrBlank()) {
            mapOf("X-Read-Ticket" to cleanReq.ticketToken)
        } else {
            emptyMap()
        }

        try {
            return@withContext executeTicketDownloadAttempt(
                ticket = ticket,
                targetUrl = cleanReq.cleanUrl,
                headers = primaryHeaders,
                targetFile = targetFile,
                resumeFromBytes = resumeFromBytes,
                onByteProgress = onByteProgress,
                onProgress = onProgress,
            )
        } catch (e: OpenShelfApiException) {
            if (e.statusCode != 401 && e.statusCode != 403) throw e
            val cleanAuthToken = accessToken?.trim()?.takeIf {
                it.isNotBlank() && it != OpenShelfConfig.SUPABASE_ANON_KEY
            }
            val canAttachBearer = cleanAuthToken != null && isWorkerDomainUrl(resolvedRawUrl)
            val hasFallbackDiff = (cleanReq.cleanUrl != resolvedRawUrl) || canAttachBearer
            if (!hasFallbackDiff) throw e

            val fallbackHeaders = LinkedHashMap<String, String>(primaryHeaders)
            if (canAttachBearer && cleanAuthToken != null) {
                fallbackHeaders["Authorization"] = "Bearer $cleanAuthToken"
            }
            return@withContext executeTicketDownloadAttempt(
                ticket = ticket,
                targetUrl = resolvedRawUrl,
                headers = fallbackHeaders,
                targetFile = targetFile,
                resumeFromBytes = resumeFromBytes,
                onByteProgress = onByteProgress,
                onProgress = onProgress,
            )
        }
    }

    private suspend fun executeTicketDownloadAttempt(
        ticket: PdfTicket,
        targetUrl: String,
        headers: Map<String, String>,
        targetFile: File,
        resumeFromBytes: Long = 0L,
        onByteProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        onProgress: (Float) -> Unit,
    ): File {
        val preferFullDirectGet = (!ticket.readStrict && ticket.scope != "read") ||
            (ticket.allowFullRead && (!ticket.readStrict || ticket.format.lowercase(java.util.Locale.US) != "pdf"))
        if (preferFullDirectGet) {
            try {
                return downloadPdfToFile(
                    url = targetUrl,
                    targetFile = targetFile,
                    headers = headers,
                    resumeFromBytes = resumeFromBytes,
                    onByteProgress = onByteProgress,
                    onProgress = onProgress,
                )
            } catch (e: OpenShelfApiException) {
                if (e.statusCode != 403 && e.statusCode != 416) throw e
            }
        }

        return downloadPdfInRangeChunks(
            url = targetUrl,
            headers = headers,
            scope = ticket.scope,
            knownSizeBytes = ticket.sizeBytes,
            maxChunkBytes = ticket.maxChunkBytes,
            targetFile = targetFile,
            resumeFromBytes = resumeFromBytes,
            onByteProgress = onByteProgress,
            onProgress = onProgress,
        )
    }

    private suspend fun downloadPdfInRangeChunks(
        url: String,
        headers: Map<String, String>,
        scope: String,
        knownSizeBytes: Long?,
        maxChunkBytes: Long,
        targetFile: File,
        resumeFromBytes: Long = 0L,
        onByteProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        onProgress: (Float) -> Unit,
    ): File {
        val step = clampWorkerChunkBytes(maxChunkBytes)
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        val canResume = resumeFromBytes > 0L && tempFile.exists() && tempFile.length() > 0L
        var offset = if (canResume) tempFile.length() else 0L
        if (!canResume && tempFile.exists()) {
            tempFile.delete()
        }

        // Avoid sending un-ranged HEAD requests (triggers Worker READ_STRICT_RANGE 403);
        // Content-Range on chunk 0 provides totalBytes automatically when knownSizeBytes is null.
        var totalBytes = knownSizeBytes?.takeIf { it > 0L }
        if (offset > 0L && totalBytes != null) {
            onByteProgress?.invoke(offset, totalBytes)
            onProgress((offset.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
        }

        fun fetchSingleRangeSlice(start: Long, end: Long): Triple<Int, Long?, ByteArray> {
            val reqBuilder = Request.Builder()
                .url(url)
                .header("Range", "bytes=$start-$end")
            headers.forEach { (k, v) -> reqBuilder.header(k, v) }
            largeTransferClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (resp.code == 416 && start > 0L) {
                    return Triple(416, start, ByteArray(0))
                }
                if (!resp.isSuccessful) {
                    val detail = parseErrorBody(resp.body?.string(), "Couldn't download this book right now.")
                    throw OpenShelfApiException(resp.code, detail)
                }
                val body = resp.body ?: throw OpenShelfApiException(500, "Couldn't load the book content.")
                val crTotal = if (resp.code == 206) parseContentRangeTotal(resp.header("Content-Range")) else null
                val maxSliceBytes = if (resp.code == 206) {
                    maxOf((end - start + 1L) * 2L, 16L * 1024L * 1024L)
                } else {
                    64L * 1024L * 1024L
                }
                val bytes = body.byteStream().use { input ->
                    val out = java.io.ByteArrayOutputStream()
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        total += read
                        if (total > maxSliceBytes) {
                            throw OpenShelfApiException(502, "Downloaded slice exceeded safe memory limit.")
                        }
                        out.write(buf, 0, read)
                    }
                    out.toByteArray()
                }
                return Triple(resp.code, crTotal, bytes)
            }
        }

        var succeeded = false
        var wasCancelled = false
        try {
            FileOutputStream(tempFile, canResume).use { output ->
                var lastProgressTick = 0L

                // First probe chunk sequentially when totalBytes isn't known yet
                if (totalBytes == null) {
                    currentCoroutineContext().ensureActive()
                    val end = offset + step - 1L
                    val (code, crTotal, bytes) = fetchSingleRangeSlice(offset, end)
                    if (code == 416 && offset > 0L) {
                        totalBytes = offset
                    } else if (code == 200) {
                        output.write(bytes)
                        offset = bytes.size.toLong()
                        totalBytes = offset
                    } else if (bytes.isEmpty()) {
                        if (offset > 0L) totalBytes = offset
                        else throw OpenShelfApiException(500, "PDF stream interrupted unexpectedly")
                    } else {
                        output.write(bytes)
                        offset += bytes.size.toLong()
                        totalBytes = crTotal ?: if (bytes.size.toLong() < step) offset else null
                    }
                    val knownTotal = totalBytes
                    onByteProgress?.invoke(offset, knownTotal ?: 0L)
                    if (knownTotal != null && knownTotal > 0L) {
                        onProgress((offset.toFloat() / knownTotal.toFloat()).coerceIn(0f, 1f))
                    }
                }

                // Scope-aware concurrent sliding window (2 for download = FAIR_DL_CONCURRENCY, 3 for read = FAIR_READ_CONCURRENCY)
                val concurrentWindow = concurrentWindowForScope(scope)
                while (true) {
                    currentCoroutineContext().ensureActive()
                    val knownTotal = totalBytes
                    if (knownTotal != null && offset >= knownTotal) break
                    if (knownTotal != null) {
                        val batchRanges = mutableListOf<Pair<Long, Long>>()
                        var cursor = offset
                        while (batchRanges.size < concurrentWindow && cursor < knownTotal) {
                            val end = minOf(cursor + step - 1L, knownTotal - 1L)
                            batchRanges.add(cursor to end)
                            cursor = end + 1L
                        }
                        if (batchRanges.isEmpty()) break

                        val fetchedSlices = coroutineScope {
                            batchRanges.map { (s, e) ->
                                async(Dispatchers.IO) { fetchSingleRangeSlice(s, e) }
                            }.awaitAll()
                        }

                        var hitFullResponse = false
                        for ((idx, res) in fetchedSlices.withIndex()) {
                            val (code, _, bytes) = res
                            val expectedStart = batchRanges[idx].first
                            if (code == 200 && expectedStart == 0L) {
                                output.write(bytes)
                                offset = bytes.size.toLong()
                                totalBytes = offset
                                hitFullResponse = true
                                break
                            }
                            if (code == 416 && expectedStart >= offset) {
                                totalBytes = offset
                                hitFullResponse = true
                                break
                            }
                            if (bytes.isEmpty()) {
                                throw OpenShelfApiException(500, "PDF stream interrupted unexpectedly")
                            }
                            output.write(bytes)
                            offset += bytes.size.toLong()
                        }
                        val now = System.currentTimeMillis()
                        if (now - lastProgressTick >= 80L || offset >= (totalBytes ?: offset)) {
                            lastProgressTick = now
                            val t = totalBytes ?: offset
                            onByteProgress?.invoke(offset, t)
                            if (t > 0L) onProgress((offset.toFloat() / t.toFloat()).coerceIn(0f, 1f))
                        }
                        if (hitFullResponse) break
                    } else {
                        val end = offset + step - 1L
                        val (code, crTotal, bytes) = fetchSingleRangeSlice(offset, end)
                        if (code == 416 && offset > 0L) {
                            totalBytes = offset
                            break
                        }
                        if (bytes.isEmpty()) {
                            totalBytes = offset
                            break
                        }
                        output.write(bytes)
                        offset += bytes.size.toLong()
                        totalBytes = crTotal ?: if (bytes.size.toLong() < step) offset else null
                        val t = totalBytes ?: 0L
                        onByteProgress?.invoke(offset, t)
                        if (t > 0L) onProgress((offset.toFloat() / t.toFloat()).coerceIn(0f, 1f))
                    }
                }
            }

            if (!tempFile.exists() || tempFile.length() == 0L) {
                throw OpenShelfApiException(500, "Downloaded PDF file is empty")
            }
            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            succeeded = true
            val finalSize = targetFile.length()
            onByteProgress?.invoke(finalSize, finalSize)
            onProgress(1f)
            return targetFile
        } catch (ce: CancellationException) {
            wasCancelled = true
            throw ce
        } finally {
            // Preserve partial file on pause/cancellation or when valid bytes were already written for retry
            if (!succeeded && !wasCancelled && tempFile.exists() && tempFile.length() == 0L) {
                tempFile.delete()
            }
        }
    }

    suspend fun downloadPdfToFile(
        url: String,
        targetFile: File,
        headers: Map<String, String> = emptyMap(),
        resumeFromBytes: Long = 0L,
        onByteProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")
        val existingOffset = if (resumeFromBytes > 0L && tempFile.exists() && tempFile.length() > 0L) {
            tempFile.length()
        } else {
            if (tempFile.exists()) tempFile.delete()
            0L
        }

        val reqBuilder = Request.Builder().url(url).get()
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }
        if (existingOffset > 0L) {
            reqBuilder.header("Range", "bytes=$existingOffset-")
        }

        var succeeded = false
        var wasCancelled = false
        try {
            largeTransferClient.newCall(reqBuilder.build()).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(
                        resp.code,
                        parseErrorBody(resp.body?.string(), "Couldn't download this book right now."),
                    )
                }
                val body = resp.body ?: throw OpenShelfApiException(500, "Couldn't load the book content.")
                val isAppending = resp.code == 206 && existingOffset > 0L
                val startingBytes = if (isAppending) existingOffset else 0L
                val total = if (isAppending) {
                    parseContentRangeTotal(resp.header("Content-Range"))
                        ?: (body.contentLength().takeIf { it > 0L }?.let { startingBytes + it } ?: 0L)
                } else {
                    body.contentLength().coerceAtLeast(0L)
                }

                body.byteStream().use { input ->
                    FileOutputStream(tempFile, isAppending).use { output ->
                        val buf = ByteArray(131072)
                        var readTotal = startingBytes
                        var lastProgressTick = 0L
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val n = input.read(buf)
                            if (n <= 0) break
                            output.write(buf, 0, n)
                            readTotal += n
                            val now = System.currentTimeMillis()
                            if (now - lastProgressTick >= 80L || (total > 0L && readTotal >= total)) {
                                lastProgressTick = now
                                onByteProgress?.invoke(readTotal, total)
                                if (total > 0L) {
                                    onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }
                succeeded = true
                val finalSize = targetFile.length()
                onByteProgress?.invoke(finalSize, finalSize)
                onProgress(1f)
                targetFile
            }
        } catch (ce: CancellationException) {
            wasCancelled = true
            throw ce
        } finally {
            if (!succeeded && !wasCancelled && tempFile.exists() && tempFile.length() == 0L) {
                tempFile.delete()
            }
        }
    }

    // --- Helpers ---

    private fun executeSupabaseGetArray(url: String, accessToken: String? = null): JSONArray {
        val authToken = accessToken?.takeIf { it.isNotBlank() } ?: OpenShelfConfig.SUPABASE_ANON_KEY
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $authToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Network error (${resp.code})"))
            }
            return JSONArray(body)
        }
    }

    private fun parseBookList(arr: JSONArray): List<Book> {
        val out = ArrayList<Book>(arr.length())
        for (i in 0 until arr.length()) {
            out.add(parseBook(arr.getJSONObject(i)))
        }
        return out
    }

    private fun parseBook(o: JSONObject): Book {
        val stripped = BookArchiveMetaCodec.stripBookArchiveMetaTag(o.optNullableString("description"))
        val meta = stripped.embeddedMeta
        val publishedYear = (if (o.isNull("published_year")) null else o.optInt("published_year").takeIf { it > 0 })
            ?: meta?.publishedYear
        val publishedDate = o.optNullableString("published_date") ?: meta?.publishedDate
        val editionNumber = (if (o.isNull("edition_number")) null else o.optInt("edition_number").takeIf { it > 0 })
            ?: meta?.editionNumber
        val editionLabel = o.optNullableString("edition_label") ?: meta?.editionLabel
        val parentBookId = o.optNullableString("parent_book_id") ?: meta?.parentBookId
        val workGroupId = o.optNullableString("work_group_id") ?: meta?.workGroupId
        val rawAvatar = o.optNullableString("author_avatar_url") ?: meta?.authorAvatarUrl
        val rejection = o.optNullableString("rejection_reason") ?: o.optNullableString("reject_reason")
        val metaTags = meta?.tags.orEmpty()
        val resolvedFileUrl = o.optString("file_url")
        val resolvedFormat = (
            o.optNullableString("format")
                ?: o.optNullableString("file_format")
                ?: o.optNullableString("extension")
                ?: o.optNullableString("mime_type")
            )?.let { com.example.openshelf.core.BookFormatSupport.normalizeFormatToken(it) }
            ?.takeIf { it.isNotBlank() }
            ?: com.example.openshelf.core.BookFormatSupport.extractExtensionFromPathOrUrl(resolvedFileUrl).takeIf { it.isNotBlank() }
        return Book(
            id = o.optString("id"),
            title = o.optString("title"),
            author = o.optString("author", "Unknown"),
            category = o.optString("category", ""),
            description = stripped.cleanDescription,
            language = o.optString("language", "bn"),
            pages = if (o.isNull("pages")) null else o.optInt("pages").takeIf { it > 0 },
            sizeBytes = o.optLong("size_bytes", 0L),
            fileUrl = resolvedFileUrl,
            coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
            isFeatured = o.optBoolean("is_featured", false),
            viewCount = o.optInt("view_count", 0),
            downloadCount = o.optInt("download_count", 0),
            likeCount = o.optInt("like_count", 0),
            bookmarkCount = o.optInt("bookmark_count", 0),
            ratingCount = o.optInt("rating_count", 0),
            ratingAvg = o.optDouble("rating_avg", 0.0),
            publishedYear = publishedYear,
            publishedDate = publishedDate,
            editionNumber = editionNumber,
            editionLabel = editionLabel,
            parentBookId = parentBookId,
            workGroupId = workGroupId,
            tags = metaTags,
            authorAvatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(rawAvatar),
            createdAt = o.optString("created_at"),
            uploaderId = o.optNullableString("uploader_id"),
            status = o.optString("status", "approved"),
            isPrivate = o.optBoolean("is_private", false),
            rejectionReason = rejection,
            format = resolvedFormat,
        )
    }

    // --- Announcements, Profiles, Quotas, Notifications, Cloud Sync, Reports ---

    suspend fun fetchActiveAnnouncement(forceRefresh: Boolean = false): Announcement? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            announcementCache?.let { entry ->
                val age = cacheClockMs() - entry.cachedAtMs
                if (age in 0L..ANNOUNCEMENT_CACHE_TTL_MS) return@withContext entry.value
            }
        }
        coalesceInFlight("active_announcement") {
            if (!forceRefresh) {
                announcementCache?.let { entry ->
                    val age = cacheClockMs() - entry.cachedAtMs
                    if (age in 0L..ANNOUNCEMENT_CACHE_TTL_MS) return@coalesceInFlight entry.value
                }
            }
            suspend fun queryWithColumns(columns: String): JSONArray {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/announcements".toHttpUrl().newBuilder()
                    .addQueryParameter("select", columns)
                    .addQueryParameter("is_active", "eq.true")
                    .addQueryParameter("order", "created_at.desc")
                    .addQueryParameter("limit", "1")
                    .build().toString()
                return executeSupabaseGetArray(url)
            }
            val result = runCatching {
                val arr = try {
                    queryWithColumns("id,title,body,level")
                } catch (e: OpenShelfApiException) {
                    if (e.statusCode == 400) queryWithColumns("id,title,message,kind") else throw e
                }
                if (arr.length() == 0) return@runCatching null
                val o = arr.getJSONObject(0)
                Announcement(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    message = o.optString("body").ifBlank { o.optString("message") },
                    kind = o.optString("level").ifBlank { o.optString("kind", "info") },
                )
            }.getOrNull()
            announcementCache = TimedCacheEntry(result, cacheClockMs())
            result
        }
    }

    suspend fun fetchUserProfile(
        userId: String,
        accessToken: String,
        forceRefresh: Boolean = false,
    ): UserProfile? = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            userProfileCache[userId].freshOrNull(PROFILE_CACHE_TTL_MS)?.let { return@withContext it }
        }
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                .addQueryParameter("select", PROFILE_SELECT_COLUMNS)
                .addQueryParameter("id", "eq.$userId")
                .addQueryParameter("limit", "1")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                val profile = if (arr.length() == 0) null else parseProfile(arr.getJSONObject(0))
                if (profile != null) {
                    userProfileCache[userId] = TimedCacheEntry(profile, cacheClockMs())
                }
                profile
            }
        }.getOrNull()
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        username: String?,
        bio: String?,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("display_name", displayName.trim())
            if (!username.isNullOrBlank()) put("username", username.trim().lowercase())
            put("bio", bio?.trim().orEmpty())
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
            .addQueryParameter("id", "eq.$userId")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Prefer", "return=minimal")
            .patch(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update profile"))
            }
        }
        userProfileCache.remove(userId)
        publicProfileCache.clear()
    }

    suspend fun fetchPublicProfile(
        idOrUsername: String,
        accessToken: String? = null,
        forceRefresh: Boolean = false,
    ): UserProfile? = withContext(Dispatchers.IO) {
        val clean = idOrUsername.trim().removePrefix("@")
        if (clean.isEmpty()) return@withContext null
        val key = "${clean.lowercase(java.util.Locale.ROOT)}|${!accessToken.isNullOrBlank()}"
        if (!forceRefresh) {
            publicProfileCache[key].freshOrNull(PROFILE_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val profile: UserProfile? = runCatching {
            val rpcReq = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_public_profile")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${accessToken?.takeIf { it.isNotBlank() } ?: OpenShelfConfig.SUPABASE_ANON_KEY}")
                .post(JSONObject().put("p_id_or_username", clean).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(rpcReq).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string()?.trim().orEmpty()
                if (raw.isBlank() || raw == "null") return@use null
                parseProfile(JSONObject(raw))
            }
        }.getOrNull() ?: runCatching {
            val isUuid = UUID_REGEX.matches(clean)
            val viewUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/public_profiles".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id,username,display_name,avatar_url,bio,role,created_at")
                .addQueryParameter(if (isUuid) "id" else "username", "eq.$clean")
                .addQueryParameter("limit", "1")
                .build().toString()
            val arr = executeSupabaseGetArray(viewUrl, accessToken)
            if (arr.length() > 0) parseProfile(arr.getJSONObject(0)) else null
        }.getOrNull() ?: runCatching {
            val isUuid = UUID_REGEX.matches(clean)
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                .addQueryParameter("select", PROFILE_SELECT_COLUMNS)
                .addQueryParameter(if (isUuid) "id" else "username", "eq.$clean")
                .addQueryParameter("limit", "1")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            if (arr.length() == 0) null else parseProfile(arr.getJSONObject(0))
        }.getOrNull()

        if (profile != null) {
            val now = cacheClockMs()
            publicProfileCache[key] = TimedCacheEntry(profile, now)
            if (profile.id.isNotBlank()) {
                publicProfileCache["${profile.id.lowercase(java.util.Locale.ROOT)}|${!accessToken.isNullOrBlank()}"] = TimedCacheEntry(profile, now)
            }
            profile.username?.takeIf { it.isNotBlank() }?.let { uname ->
                publicProfileCache["${uname.lowercase(java.util.Locale.ROOT)}|${!accessToken.isNullOrBlank()}"] = TimedCacheEntry(profile, now)
            }
        }
        profile
    }

    suspend fun fetchPublicUploaderBooks(
        uploaderId: String,
        forceRefresh: Boolean = false,
    ): List<Book> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            publicUploaderBooksCache[uploaderId].freshOrNull(BOOK_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
            .addQueryParameter("select", BOOK_LIST_SELECT_COLUMNS)
            .addQueryParameter("uploader_id", "eq.$uploaderId")
            .addQueryParameter("status", "eq.approved")
            .addQueryParameter("is_private", "eq.false")
            .addQueryParameter("order", "created_at.desc")
            .addQueryParameter("limit", "40")
            .build().toString()
        val list = parseBookList(executeSupabaseGetArray(url)).filterNot { it.isPrivate }
        warmBookCaches(list)
        publicUploaderBooksCache[uploaderId] = TimedCacheEntry(list, cacheClockMs())
        list
    }

    suspend fun fetchMyUploads(
        userId: String,
        accessToken: String,
        forceRefresh: Boolean = false,
    ): List<Book> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            myUploadsCache[userId].freshOrNull(BOOK_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
            .addQueryParameter("select", BOOK_UPLOADER_SELECT_COLUMNS)
            .addQueryParameter("uploader_id", "eq.$userId")
            .addQueryParameter("order", "created_at.desc")
            .addQueryParameter("limit", "50")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            val list = parseBookList(JSONArray(resp.body?.string().orEmpty()))
            myUploadsCache[userId] = TimedCacheEntry(list, cacheClockMs())
            warmBookCaches(list.filter { !it.isPrivate && it.status.equals("approved", ignoreCase = true) })
            list
        }
    }

    suspend fun fetchMyQuota(accessToken: String): UserQuota? = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/me/quota")
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                parseUserQuota(JSONObject(resp.body?.string().orEmpty()))
            }
        }.getOrNull()
    }

    suspend fun fetchUserNotifications(userId: String, accessToken: String): List<AppNotification> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/notifications".toHttpUrl().newBuilder()
                    .addQueryParameter("select", NOTIFICATION_SELECT_COLUMNS)
                    .addQueryParameter("user_id", "eq.$userId")
                    .addQueryParameter("order", "created_at.desc")
                    .addQueryParameter("limit", "30")
                    .build().toString()
                val req = Request.Builder()
                    .url(url)
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .get()
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val arr = JSONArray(resp.body?.string().orEmpty())
                    (0 until arr.length()).map { i ->
                        val o = arr.getJSONObject(i)
                        AppNotification(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            body = o.optString("body"),
                            isRead = o.optBoolean("is_read", false),
                            createdAt = o.optString("created_at"),
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }

    suspend fun markAllNotificationsRead(userId: String, accessToken: String) = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/notifications".toHttpUrl().newBuilder()
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("is_read", "eq.false")
                .build().toString()
            val payload = JSONObject().put("is_read", true)
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun syncBookmarkToCloud(userId: String, bookId: String, on: Boolean, accessToken: String) =
        withContext(Dispatchers.IO) {
            runCatching {
                if (on) {
                    val payload = JSONObject().put("user_id", userId).put("book_id", bookId)
                    val req = Request.Builder()
                        .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/bookmarks")
                        .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer $accessToken")
                        .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not save bookmark"))
                        }
                    }
                } else {
                    val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/bookmarks".toHttpUrl().newBuilder()
                        .addQueryParameter("user_id", "eq.$userId")
                        .addQueryParameter("book_id", "eq.$bookId")
                        .build().toString()
                    val req = Request.Builder()
                        .url(url)
                        .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer $accessToken")
                        .delete()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not remove bookmark"))
                        }
                    }
                }
            }
        }

    suspend fun syncLikeToCloud(userId: String, bookId: String, on: Boolean, accessToken: String) =
        withContext(Dispatchers.IO) {
            runCatching {
                if (on) {
                    val payload = JSONObject().put("user_id", userId).put("book_id", bookId)
                    val req = Request.Builder()
                        .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_likes")
                        .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer $accessToken")
                        .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                        .post(payload.toString().toRequestBody(jsonMediaType))
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not save like"))
                        }
                    }
                } else {
                    val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_likes".toHttpUrl().newBuilder()
                        .addQueryParameter("user_id", "eq.$userId")
                        .addQueryParameter("book_id", "eq.$bookId")
                        .build().toString()
                    val req = Request.Builder()
                        .url(url)
                        .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                        .header("Authorization", "Bearer $accessToken")
                        .delete()
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) {
                            throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not remove like"))
                        }
                    }
                }
            }
        }

    suspend fun submitBookReport(
        bookId: String,
        reason: String,
        details: String,
        session: UserSession,
    ) = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("target_type", "book")
            put("target_id", bookId)
            put("reporter_id", session.userId)
            put("reason", reason.trim())
            if (details.isNotBlank()) put("details", details.trim())
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer ${session.accessToken}")
            .header("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not submit report"))
            }
        }
    }

    // --- Book Upload Workflow (`/upload/init` -> Direct/Proxy PUT -> `/upload/complete` -> `/cover/upload`) ---

    suspend fun uploadBookToLibrary(
        pdfFile: File,
        coverFile: File?,
        title: String,
        author: String,
        category: String,
        categoryId: Int?,
        language: String,
        description: String,
        publishedYear: Int?,
        editionLabel: String?,
        isPrivate: Boolean,
        accessToken: String,
        hashtags: List<String> = emptyList(),
        precomputedSha256: String? = null,
        precomputedHeadHex: String? = null,
        authorAvatarUrl: String? = null,
        publishedDate: String? = null,
        editionNumber: Int? = null,
        parentBookId: String? = null,
        workGroupId: String? = null,
        turnstileToken: String = "",
        getFreshAccessToken: (suspend () -> String)? = null,
        onProgress: (Float) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        onProgress(0.06f)

        val detectedFormat = com.example.openshelf.core.BookFormatSupport.resolveBookFormat(
            fileName = pdfFile.name,
            file = pdfFile,
        )
        var tempTrimmedPdf: File? = null
        val uploadPdfFile: File
        val trimmedFromOriginal: Boolean
        if (detectedFormat == "pdf") {
            val magicOffset = findPdfMagicOffset(pdfFile)
            if (magicOffset > 0) {
                val trimmed = File.createTempFile("boooqd_trim_", ".pdf", cacheDir?.apply { mkdirs() })
                tempTrimmedPdf = trimmed
                copyFileFromOffset(pdfFile, magicOffset.toLong(), trimmed)
                uploadPdfFile = trimmed
                trimmedFromOriginal = true
            } else {
                uploadPdfFile = pdfFile
                trimmedFromOriginal = false
            }
        } else {
            uploadPdfFile = pdfFile
            trimmedFromOriginal = false
        }

        try {
            val sha256: String
            if (detectedFormat == "pdf") {
                val probe = com.example.openshelf.core.BoooqdNativeCore.probeAndHashPdfFile(uploadPdfFile)
                if (!probe.isValidHeader) {
                    throw OpenShelfApiException(400, "Invalid PDF file header")
                }
                if (com.example.openshelf.core.BookFormatSupport.isPdfPasswordProtectedToOpen(uploadPdfFile)) {
                    throw OpenShelfApiException(400, "Password-protected PDFs cannot be uploaded")
                }
                sha256 = if (!trimmedFromOriginal && precomputedSha256?.length == 64) {
                    precomputedSha256
                } else {
                    probe.sha256Hex.ifBlank { computeFileSha256Hex(uploadPdfFile) }
                }
            } else {
                if (!com.example.openshelf.core.BookFormatSupport.supportsUploadFile(uploadPdfFile, pdfFile.name)) {
                    throw OpenShelfApiException(400, "Unsupported book file format")
                }
                sha256 = if (precomputedSha256?.length == 64) {
                    precomputedSha256
                } else {
                    computeFileSha256Hex(uploadPdfFile)
                }
            }
            if (uploadPdfFile.length() > OpenShelfConfig.MAX_UPLOAD_PDF_BYTES) {
                throw OpenShelfApiException(413, "File exceeds the 250 MB upload limit")
            }
            val headBytes4Kb = com.example.openshelf.core.BookFormatSupport.readFileHeadBytes(uploadPdfFile, 4096)
            val tailBytes4Kb = com.example.openshelf.core.BookFormatSupport.readFileTailBytes(uploadPdfFile, 4096)
            val headBase64 = encodeBase64(headBytes4Kb)
            val tailBase64 = encodeBase64(tailBytes4Kb)
            onProgress(0.14f)

            val initToken = getFreshAccessToken?.invoke()?.takeIf { it.isNotBlank() } ?: accessToken
            val cleanCategory = HashtagUtils.normalizeNicheName(category)

            // Resolve category_id and tag_ids in parallel before /upload/init so Worker embeds book_tags in insertBook()
            val (resolvedCategoryId, resolvedTags) = coroutineScope {
                val catDef = async {
                    if (categoryId != null && categoryId > 0) {
                        categoryId
                    } else if (cleanCategory.isNotBlank()) {
                        ensureOrCreateCategory(cleanCategory, initToken)?.id?.takeIf { it > 0 }
                    } else {
                        null
                    }
                }
                val tagsDef = async {
                    if (hashtags.isNotEmpty()) {
                        runCatching { resolveOrUpsertTags(hashtags, initToken) }.getOrDefault(emptyList())
                    } else {
                        emptyList()
                    }
                }
                catDef.await() to tagsDef.await()
            }

            val baseDescription = HashtagUtils.composeDescriptionWithHashtags(description, hashtags)
            val embeddedMeta = BookArchiveEmbeddedMeta(
                publishedYear = publishedYear,
                publishedDate = publishedDate?.trim()?.takeIf { it.isNotBlank() },
                editionNumber = editionNumber?.takeIf { it > 0 },
                editionLabel = editionLabel?.trim()?.takeIf { it.isNotBlank() },
                parentBookId = parentBookId?.trim()?.takeIf { it.isNotBlank() },
                workGroupId = workGroupId?.trim()?.takeIf { it.isNotBlank() },
                authorAvatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(authorAvatarUrl),
                tags = hashtags.map(HashtagUtils::normalizeTagName).filter { it.isNotBlank() },
            )
            val finalDescription = BookArchiveMetaCodec.encodeBookArchiveDescription(
                baseDescription = baseDescription,
                meta = embeddedMeta,
            ).orEmpty()
            val safeAuthor = author.trim().ifBlank { "Unknown" }
            val rawName = pdfFile.name.trim().ifBlank { "book.$detectedFormat" }
            val existingNameExt = com.example.openshelf.core.BookFormatSupport.extractExtensionFromPathOrUrl(rawName)
            val uploadFileName = if (existingNameExt.isNotEmpty()) rawName else "$rawName.$detectedFormat"
            val initTagIds = resolvedTags.map { it.id }.filter { it > 0L }.distinct().take(5)
            val remainingTags = resolvedTags.filter { it.id > 0L && it.id !in initTagIds }
            onProgress(0.18f)

            // Matches PDFGate v6.0.0 uploadInit contract (Base64 head + tail for STRICT_EOF + up to 5 unique tag_ids)
            val initPayload = JSONObject().apply {
                put("name", uploadFileName.take(255))
                put("size", uploadPdfFile.length())
                put("sha256", sha256.trim().lowercase(java.util.Locale.ROOT))
                put("head", headBase64)
                if (tailBase64.isNotEmpty()) put("tail", tailBase64)
                put("rights_confirmed", true)
                put("title", title.trim().take(200))
                put("author", safeAuthor.take(100))
                put("category", cleanCategory.ifBlank { "General" }.take(50))
                if (resolvedCategoryId != null) put("category_id", resolvedCategoryId)
                if (initTagIds.isNotEmpty()) put("tag_ids", JSONArray(initTagIds))
                if (finalDescription.isNotBlank()) put("description", finalDescription.take(1000))
                put("is_private", isPrivate)
                if (turnstileToken.isNotBlank()) put("turnstile", turnstileToken.trim())
            }

            val initReq = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/upload/init")
                .header("Authorization", "Bearer $initToken")
                .post(initPayload.toString().toRequestBody(jsonMediaType))
                .build()

            val initJson = uploadControlClient.newCall(initReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = parseErrorBody(body, "Upload init failed (${resp.code})")
                    if (isDuplicateBookResponse(resp.code, errMsg, body)) {
                        val embedded = extractBookFromJson(body)
                        val existingId = embedded?.id?.takeIf { it.isNotBlank() }
                            ?: extractBookIdFromJson(body)
                        val resolved = embedded?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
                            ?: existingId?.let { runCatching { fetchBookById(it, initToken) }.getOrNull() }
                            ?: runCatching {
                                findExistingBookBySha256OrMetadata(
                                    sha256 = sha256,
                                    title = title,
                                    author = safeAuthor,
                                    accessToken = initToken,
                                    allowTitleFallback = true,
                                )
                            }.getOrNull()
                        throw DuplicateBookUploadException(
                            existingBookId = resolved?.id ?: existingId,
                            existingBook = resolved,
                            statusCode = resp.code,
                            message = errMsg,
                        )
                    }
                    throw OpenShelfApiException(resp.code, errMsg)
                }
                JSONObject(body)
            }

            val uploadToken = initJson.optString("token")
            val parsedPlan = parseUploadPlan(initJson.optJSONObject("plan"))
            val etags = mutableListOf<String>()
            onProgress(0.24f)

        fun extractEtagFromResponse(resp: okhttp3.Response, bodyStr: String?): String? {
            val headerTag = resp.header("ETag")?.trim()?.trim('"')?.takeIf { it.isNotBlank() }
            if (headerTag != null) return headerTag
            if (bodyStr.isNullOrBlank()) return null
            return runCatching {
                JSONObject(bodyStr).optNullableString("etag")?.trim()?.trim('"')?.takeIf { it.isNotBlank() }
            }.getOrNull()
        }

        suspend fun executePutWithRetry(
            label: String,
            buildRequest: () -> Request,
        ): Result<String?> {
            val backoffMs = longArrayOf(1500L, 3500L, 7000L)
            var lastCode = 500
            var lastMsg = "$label transfer failed"
            for (attempt in 0..backoffMs.size) {
                currentCoroutineContext().ensureActive()
                val attemptRes = runCatching {
                    largeTransferClient.newCall(buildRequest()).execute().use { r ->
                        val bodyStr = r.body?.string()
                        if (r.isSuccessful) {
                            true to extractEtagFromResponse(r, bodyStr)
                        } else {
                            lastCode = r.code
                            lastMsg = parseErrorBody(bodyStr, "$label transfer failed (${r.code})")
                            false to null
                        }
                    }
                }
                if (attemptRes.isSuccess) {
                    val (ok, etag) = attemptRes.getOrThrow()
                    if (ok) return Result.success(etag)
                    val retryableHttp = lastCode == 408 || lastCode == 429 || lastCode >= 500
                    if (!retryableHttp || attempt >= backoffMs.size) {
                        return Result.failure(OpenShelfApiException(lastCode, lastMsg))
                    }
                } else {
                    val err = attemptRes.exceptionOrNull()
                    if (err is CancellationException) throw err
                    lastCode = 503
                    lastMsg = err?.message ?: "$label transfer interrupted"
                    if (attempt >= backoffMs.size) {
                        return Result.failure(OpenShelfApiException(lastCode, lastMsg))
                    }
                }
                delay(backoffMs[attempt])
            }
            return Result.failure(OpenShelfApiException(lastCode, lastMsg))
        }

        fun buildDirectPutRequest(url: String, headers: Map<String, String>, body: RequestBody): Request {
            val b = Request.Builder().url(url).put(body)
            for ((k, v) in headers) {
                val lk = k.lowercase()
                if (lk == "content-length" || lk == "host" || lk == "content-type") continue
                b.header(k, v)
            }
            return b.build()
        }

        fun buildProxyPutRequest(
            targetUrl: String,
            psig: String,
            pexp: Long,
            headers: Map<String, String>,
            body: RequestBody,
        ): Request {
            val encUrl = URLEncoder.encode(targetUrl, "UTF-8")
            val encSig = URLEncoder.encode(psig, "UTF-8")
            val proxyUrl = "${OpenShelfConfig.WORKER_BASE_URL}/upload/part?u=$encUrl&s=$encSig&e=$pexp"
            val b = Request.Builder().url(proxyUrl).put(body)
            if (headers.isNotEmpty()) {
                val hdrJson = JSONObject().apply {
                    headers.forEach { (k, v) -> put(k, v) }
                }.toString()
                b.header("X-Forward-Headers", hdrJson)
            }
            return b.build()
        }

        when (parsedPlan) {
            is ParsedUploadPlan.Exists -> Unit
            is ParsedUploadPlan.Multi -> {
                val totalFileBytes = uploadPdfFile.length().coerceAtLeast(1L)
                val partCount = parsedPlan.urls.size
                val partEtags = arrayOfNulls<String>(partCount)
                val partProgress = LongArray(partCount)
                val totalWrittenAtomic = AtomicLong(0L)
                val sem = Semaphore(3)

                fun reportMultiProgress(partIdx: Int, written: Long) {
                    val prev = partProgress[partIdx]
                    val delta = written - prev
                    if (delta != 0L) {
                        partProgress[partIdx] = written
                        val sum = totalWrittenAtomic.addAndGet(delta).coerceIn(0L, totalFileBytes)
                        val frac = (sum.toFloat() / totalFileBytes.toFloat()).coerceIn(0f, 1f)
                        onProgress(0.24f + frac * 0.62f)
                    }
                }

                val transferMediaType = resolveTransferMediaType(parsedPlan.headers)

                coroutineScope {
                    (0 until partCount).map { idx ->
                        async {
                            sem.withPermit {
                                currentCoroutineContext().ensureActive()
                                val partUrl = parsedPlan.urls[idx]
                                val start = idx.toLong() * parsedPlan.chunkBytes
                                val partLen = minOf(parsedPlan.chunkBytes, totalFileBytes - start).coerceAtLeast(0L)
                                if (partLen <= 0L) {
                                    throw OpenShelfApiException(400, "Invalid upload slice for part ${idx + 1}")
                                }
                                val partSig = parsedPlan.psigs.getOrNull(idx).orEmpty()

                                val directRes = executePutWithRetry("Part ${idx + 1}") {
                                    val partBody = SliceProgressRequestBody(uploadPdfFile, start, partLen, transferMediaType) { written, _ ->
                                        reportMultiProgress(idx, written)
                                    }
                                    buildDirectPutRequest(partUrl, parsedPlan.headers, partBody)
                                }

                                val partEtag = if (directRes.isSuccess) {
                                    directRes.getOrNull()
                                } else if (parsedPlan.canProxy && partSig.isNotBlank() && partLen <= parsedPlan.proxyMaxBytes) {
                                    reportMultiProgress(idx, 0L)
                                    val proxyRes = executePutWithRetry("Part ${idx + 1} (proxy)") {
                                        val proxyPartBody = SliceProgressRequestBody(uploadPdfFile, start, partLen, transferMediaType) { written, _ ->
                                            reportMultiProgress(idx, written)
                                        }
                                        buildProxyPutRequest(partUrl, partSig, parsedPlan.pexp, parsedPlan.headers, proxyPartBody)
                                    }
                                    proxyRes.getOrThrow()
                                } else {
                                    throw (directRes.exceptionOrNull() ?: OpenShelfApiException(500, "Could not transfer PDF part ${idx + 1}"))
                                }

                                reportMultiProgress(idx, partLen)
                                val cleanEtag = partEtag?.trim()?.takeIf { it.isNotEmpty() }
                                    ?: throw OpenShelfApiException(502, "Missing ETag from storage for part ${idx + 1}")
                                partEtags[idx] = cleanEtag
                            }
                        }
                    }.awaitAll()
                }
                etags.addAll(partEtags.filterNotNull())
            }
            is ParsedUploadPlan.Single -> {
                if (parsedPlan.url.isBlank()) {
                    throw OpenShelfApiException(500, "Server did not return an upload URL for this file")
                }
                val transferMediaType = resolveTransferMediaType(parsedPlan.headers)

                val directRes = executePutWithRetry("Direct PDF") {
                    val putBody = ProgressRequestBody(uploadPdfFile, transferMediaType) { written, total ->
                        val frac = if (total > 0L) (written.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                        onProgress(0.24f + frac * 0.62f)
                    }
                    buildDirectPutRequest(parsedPlan.url, parsedPlan.headers, putBody)
                }

                if (directRes.isSuccess) {
                    directRes.getOrNull()?.let { etags.add(it) }
                } else if (parsedPlan.canProxy && parsedPlan.psig.isNotBlank()) {
                    if (uploadPdfFile.length() > parsedPlan.proxyMaxBytes) {
                        val maxMb = (parsedPlan.proxyMaxBytes / (1024L * 1024L)).coerceAtLeast(1L)
                        throw OpenShelfApiException(413, "File exceeds $maxMb MB proxy limit when direct upload is blocked")
                    }
                    val proxyRes = executePutWithRetry("Proxy PDF") {
                        val proxyBody = ProgressRequestBody(uploadPdfFile, transferMediaType) { written, total ->
                            val frac = if (total > 0L) (written.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            onProgress(0.24f + frac * 0.62f)
                        }
                        buildProxyPutRequest(
                            parsedPlan.url,
                            parsedPlan.psig,
                            parsedPlan.pexp,
                            parsedPlan.headers,
                            proxyBody,
                        )
                    }
                    proxyRes.getOrThrow()?.let { etags.add(it) }
                } else {
                    throw (directRes.exceptionOrNull() ?: OpenShelfApiException(500, "Could not transfer PDF to storage"))
                }
            }
        }
        onProgress(0.86f)

        val completeToken = getFreshAccessToken?.invoke()?.takeIf { it.isNotBlank() } ?: initToken
        val completePayload = JSONObject().apply {
            put("token", uploadToken)
            if (parsedPlan is ParsedUploadPlan.Multi || etags.isNotEmpty()) {
                put("etags", JSONArray(etags))
            }
        }
        val completeReq = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/upload/complete")
            .header("Authorization", "Bearer $completeToken")
            .post(completePayload.toString().toRequestBody(jsonMediaType))
            .build()

        val bookId = uploadControlClient.newCall(completeReq).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                val errMsg = parseErrorBody(body, "Upload completion failed")
                if (isDuplicateBookResponse(resp.code, errMsg, body)) {
                    val embedded = extractBookFromJson(body)
                    val existingId = embedded?.id?.takeIf { it.isNotBlank() }
                        ?: extractBookIdFromJson(body)
                    val resolved = embedded?.takeIf { it.id.isNotBlank() && it.title.isNotBlank() }
                        ?: existingId?.let { runCatching { fetchBookById(it, completeToken) }.getOrNull() }
                        ?: runCatching {
                            findExistingBookBySha256OrMetadata(
                                sha256 = sha256,
                                title = title,
                                author = safeAuthor,
                                accessToken = completeToken,
                                allowTitleFallback = true,
                            )
                        }.getOrNull()
                    throw DuplicateBookUploadException(
                        existingBookId = resolved?.id ?: existingId,
                        existingBook = resolved,
                        statusCode = resp.code,
                        message = errMsg,
                    )
                }
                throw OpenShelfApiException(resp.code, errMsg)
            }
            val j = JSONObject(body)
            j.optString("book_id").ifBlank { j.optJSONObject("book")?.optString("id").orEmpty() }
        }
        onProgress(0.90f)

        if (bookId.isNotBlank()) {
            coroutineScope {
                val coverJob = if (coverFile != null && coverFile.exists()) {
                    async { runCatching { uploadBookCoverImage(bookId, coverFile, completeToken) } }
                } else null
                val extraTagsJob = if (remainingTags.isNotEmpty()) {
                    async { runCatching { attachTagsToBook(bookId, emptyList(), completeToken, remainingTags) } }
                } else null
                val metaJob = async {
                    runCatching {
                        patchUploadedBookMetadata(
                            bookId = bookId,
                            language = language,
                            publishedYear = publishedYear,
                            publishedDate = publishedDate,
                            editionNumber = editionNumber,
                            editionLabel = editionLabel,
                            parentBookId = parentBookId,
                            workGroupId = workGroupId,
                            authorAvatarUrl = authorAvatarUrl,
                            accessToken = completeToken,
                        )
                    }
                }
                val authorJob = if (!safeAuthor.equals("Unknown", ignoreCase = true)) {
                    async { runCatching { ensureOrCreateAuthor(safeAuthor, authorAvatarUrl, completeToken) } }
                } else null
                coverJob?.await()
                extraTagsJob?.await()
                metaJob.await()
                authorJob?.await()
            }
        }
        onProgress(1f)
        bookId
        } finally {
            runCatching { tempTrimmedPdf?.delete() }
        }
    }

    suspend fun uploadBookCoverImage(
        bookId: String,
        imageFile: File,
        accessToken: String,
        maxCoverBytes: Long = OpenShelfConfig.MAX_COVER_BYTES,
    ): String? =
        withContext(Dispatchers.IO) {
            val limit = maxCoverBytes.coerceAtLeast(256L * 1024L)
            if (!imageFile.exists() || imageFile.length() <= 0L || imageFile.length() > limit) {
                return@withContext null
            }
            val mime = when {
                imageFile.name.endsWith(".webp", true) -> "image/webp"
                imageFile.name.endsWith(".png", true) -> "image/png"
                else -> "image/jpeg"
            }
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("book_id", bookId)
                .addFormDataPart("file", imageFile.name, imageFile.asRequestBody(mime.toMediaType()))
                .build()
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/cover/upload")
                .header("Authorization", "Bearer $accessToken")
                .post(body)
                .build()
            uploadControlClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val url = JSONObject(resp.body?.string().orEmpty()).optNullableString("cover_url")
                if (!url.isNullOrBlank()) invalidateBookCaches(bookId)
                url
            }
        }

    suspend fun deleteBookCoverImage(bookId: String, accessToken: String): Boolean =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("book_id", bookId)
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/cover/delete")
                .header("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not delete cover"))
                }
                invalidateBookCaches(bookId)
                true
            }
        }

    suspend fun uploadPublicPhoto(
        imageFile: File,
        accessToken: String,
        purpose: String = "requests",
        maxBytes: Long = OpenShelfConfig.MAX_COVER_BYTES,
    ): String = withContext(Dispatchers.IO) {
        val cleanToken = accessToken.trim()
        if (cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            throw OpenShelfApiException(401, "Sign-in required to upload photos")
        }
        val lowerName = imageFile.name.lowercase(java.util.Locale.ROOT)
        if (lowerName.endsWith(".svg") || lowerName.endsWith(".svgz")) {
            throw OpenShelfApiException(415, "SVG images are not supported")
        }
        val limit = maxBytes.coerceAtLeast(256L * 1024L).coerceAtMost(5L * 1024L * 1024L)
        if (!imageFile.exists() || imageFile.length() <= 0L) {
            throw OpenShelfApiException(400, "Selected photo file is empty")
        }
        if (imageFile.length() > limit) {
            throw OpenShelfApiException(413, "Photo exceeds 5 MB limit")
        }
        val mime = when {
            lowerName.endsWith(".webp") -> "image/webp"
            lowerName.endsWith(".png") -> "image/png"
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") -> "image/jpeg"
            else -> throw OpenShelfApiException(415, "Only JPG, PNG, and WebP photos are supported")
        }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", imageFile.name, imageFile.asRequestBody(mime.toMediaType()))
            .apply {
                purpose.trim().takeIf { it.isNotEmpty() }?.let {
                    addFormDataPart("purpose", it)
                }
            }
            .build()
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/photo/upload")
            .header("Authorization", "Bearer $cleanToken")
            .post(body)
            .build()
        uploadControlClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(raw, "Could not upload photo (${resp.code})"))
            }
            val url = JSONObject(raw).optNullableString("photo_url")
            if (url.isNullOrBlank()) {
                throw OpenShelfApiException(502, "Server did not return a photo URL")
            }
            url
        }
    }

    suspend fun deletePublicPhoto(
        photoId: String,
        accessToken: String,
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanId = photoId.trim()
        val cleanToken = accessToken.trim()
        if (cleanId.isEmpty() || cleanToken.isBlank() || cleanToken == OpenShelfConfig.SUPABASE_ANON_KEY) {
            return@withContext false
        }
        val payload = JSONObject().put("photo_id", cleanId)
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/photo/delete")
            .header("Authorization", "Bearer $cleanToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            resp.isSuccessful
        }
    }

    private suspend fun patchUploadedBookMetadata(
        bookId: String,
        language: String,
        publishedYear: Int?,
        publishedDate: String?,
        editionNumber: Int?,
        editionLabel: String?,
        parentBookId: String?,
        workGroupId: String?,
        authorAvatarUrl: String?,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        val corePatch = JSONObject().apply {
            if (language.isNotBlank()) put("language", language.trim().lowercase())
            if (publishedYear != null) put("published_year", publishedYear)
            if (!editionLabel.isNullOrBlank()) put("edition_label", editionLabel.trim())
            if (!authorAvatarUrl.isNullOrBlank()) put("author_avatar_url", authorAvatarUrl.trim())
        }
        val fullPatch = JSONObject(corePatch.toString()).apply {
            if (!publishedDate.isNullOrBlank()) put("published_date", publishedDate.trim())
            if (editionNumber != null && editionNumber > 0) put("edition_number", editionNumber)
            if (!parentBookId.isNullOrBlank()) put("parent_book_id", parentBookId.trim())
            if (!workGroupId.isNullOrBlank()) put("work_group_id", workGroupId.trim())
        }
        if (fullPatch.length() == 0) return@withContext

        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
            .addQueryParameter("id", "eq.$bookId")
            .build().toString()
        fun sendPatch(obj: JSONObject): Boolean {
            if (obj.length() == 0) return true
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(obj.toString().toRequestBody(jsonMediaType))
                .build()
            return runCatching { uploadControlClient.newCall(req).execute().use { it.isSuccessful } }.getOrDefault(false)
        }
        if (!sendPatch(fullPatch) && corePatch.length() > 0) {
            sendPatch(corePatch)
        }
    }

    suspend fun fetchPublicAuthors(forceRefresh: Boolean = false): List<CreatedAuthorEntry> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            publicAuthorsCache.freshOrNull(DIRECTORY_CACHE_TTL_MS)?.let { return@withContext it }
        }
        val fetchBlock: suspend () -> List<CreatedAuthorEntry> = {
            runCatching {
                val primaryUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "name,avatar_url,bio,book_count")
                    .addQueryParameter("limit", "120")
                    .build().toString()
                val arr = try {
                    executeSupabaseGetArray(primaryUrl)
                } catch (_: Exception) {
                    val fallbackUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors".toHttpUrl().newBuilder()
                        .addQueryParameter("select", "name,avatar_url")
                        .addQueryParameter("limit", "120")
                        .build().toString()
                    executeSupabaseGetArray(fallbackUrl)
                }
                val list = (0 until arr.length()).mapNotNull { i ->
                    val o = arr.getJSONObject(i)
                    val name = o.optString("name").trim()
                    if (name.isBlank()) return@mapNotNull null
                    val rawAvatar = o.optNullableString("avatar_url")
                    CreatedAuthorEntry(
                        name = name,
                        avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(rawAvatar),
                        bio = o.optNullableString("bio"),
                        bookCount = o.optInt("book_count", 0),
                    )
                }
                if (list.isNotEmpty()) {
                    publicAuthorsCache = TimedCacheEntry(list, cacheClockMs())
                }
                list
            }.getOrDefault(emptyList())
        }
        if (forceRefresh) fetchBlock() else coalesceInFlight("public_authors", fetchBlock)
    }

    suspend fun ensureOrCreateAuthor(
        rawName: String,
        avatarUrl: String?,
        accessToken: String,
    ): CreatedAuthorEntry? = withContext(Dispatchers.IO) {
        val cleanName = rawName.trim().replace(MULTI_WS_REGEX, " ")
        if (cleanName.isBlank() || cleanName.equals("Unknown", ignoreCase = true)) return@withContext null
        val normName = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
        val normalizedAvatar = OpenShelfConfig.normalizeWorkerCoverUrl(avatarUrl)

        runCatching {
            val safeNorm = sanitizeFilterQuery(normName)
            val safeName = sanitizeFilterQuery(cleanName)
            if (safeNorm.isNotEmpty() || safeName.isNotEmpty()) {
                val filterValue = listOfNotNull(
                    safeNorm.takeIf { it.isNotEmpty() }?.let { "normalized_name.eq.$it" },
                    safeName.takeIf { it.isNotEmpty() }?.let { "name.ilike.$it" },
                ).joinToString(",")
                val lookupUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "name,avatar_url,bio,book_count")
                    .addQueryParameter("or", "($filterValue)")
                    .addQueryParameter("limit", "1")
                    .build().toString()
                val arr = executeSupabaseGetArray(lookupUrl)
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    return@withContext CreatedAuthorEntry(
                        name = o.optString("name", cleanName),
                        avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(
                            o.optNullableString("avatar_url") ?: normalizedAvatar,
                        ),
                        bio = o.optNullableString("bio"),
                        bookCount = o.optInt("book_count", 0),
                    )
                }
            }
        }

        runCatching {
            val payload = JSONObject().apply {
                put("name", cleanName)
                if (!normalizedAvatar.isNullOrBlank()) put("avatar_url", normalizedAvatar)
            }
            val insertUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors".toHttpUrl().newBuilder()
                .addQueryParameter("on_conflict", "normalized_name")
                .build().toString()
            val req = Request.Builder()
                .url(insertUrl)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=merge-duplicates,return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            uploadControlClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                if (arr.length() > 0) {
                    val o = arr.getJSONObject(0)
                    publicAuthorsCache = null
                    return@withContext CreatedAuthorEntry(
                        name = o.optString("name", cleanName),
                        avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("avatar_url") ?: normalizedAvatar),
                        bio = o.optNullableString("bio"),
                        bookCount = o.optInt("book_count", 0),
                    )
                }
                null
            }
        }

        publicAuthorsCache = null
        CreatedAuthorEntry(name = cleanName, avatarUrl = normalizedAvatar)
    }

    suspend fun approveBookAsAdminBestEffort(
        bookId: String,
        accessToken: String,
    ): Boolean = withContext(Dispatchers.IO) {
        if (bookId.isBlank() || accessToken.isBlank()) return@withContext false
        val workerOk = runCatching {
            adminApproveBook(bookId, accessToken)
            true
        }.getOrDefault(false)
        if (workerOk) return@withContext true

        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$bookId")
                .build().toString()
            val payload = JSONObject()
                .put("status", "approved")
                .put("reject_reason", JSONObject.NULL)
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            uploadControlClient.newCall(req).execute().use {
                if (it.isSuccessful) invalidateBookCaches(bookId)
                it.isSuccessful
            }
        }.getOrDefault(false)
    }

    // --- Owner Book Controls & Admin Moderation ---

    suspend fun setBookVisibility(bookId: String, isPrivate: Boolean, accessToken: String) =
        withContext(Dispatchers.IO) {
            val payload = JSONObject().put("book_id", bookId).put("is_private", isPrivate)
            val req = Request.Builder()
                .url("${OpenShelfConfig.WORKER_BASE_URL}/book/visibility")
                .header("Authorization", "Bearer $accessToken")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update visibility"))
                }
            }
            invalidateBookCaches(bookId)
        }

    suspend fun deleteOwnBook(bookId: String, accessToken: String) = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("book_id", bookId)
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/book/delete")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not delete book"))
            }
        }
        invalidateBookCaches(bookId)
    }

    suspend fun fetchPendingBooks(accessToken: String): List<Book> = withContext(Dispatchers.IO) {
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
            .addQueryParameter("select", BOOK_UPLOADER_SELECT_COLUMNS)
            .addQueryParameter("status", "eq.pending")
            .addQueryParameter("order", "created_at.desc")
            .addQueryParameter("limit", "40")
            .build().toString()
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@use emptyList()
            parseBookList(JSONArray(resp.body?.string().orEmpty()))
        }
    }

    suspend fun adminApproveBook(bookId: String, accessToken: String) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/admin/approve")
            .header("Authorization", "Bearer $accessToken")
            .post(JSONObject().put("book_id", bookId).toString().toRequestBody(jsonMediaType))
            .build()
        uploadControlClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Approve failed"))
            }
        }
        invalidateBookCaches(bookId)
    }

    suspend fun adminRejectBook(bookId: String, reason: String, accessToken: String) = withContext(Dispatchers.IO) {
        val payload = JSONObject().put("book_id", bookId).put("reason", reason.trim())
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/admin/reject")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Reject failed"))
            }
        }
        invalidateBookCaches(bookId)
    }

    suspend fun adminDeleteBook(bookId: String, accessToken: String) = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/admin/delete")
            .header("Authorization", "Bearer $accessToken")
            .post(JSONObject().put("book_id", bookId).toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Delete failed"))
            }
        }
        invalidateBookCaches(bookId)
    }

    suspend fun fetchAdminReports(accessToken: String): List<BookReport> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports".toHttpUrl().newBuilder()
                .addQueryParameter("select", REPORT_SELECT_COLUMNS)
                .addQueryParameter("target_type", "eq.book")
                .addQueryParameter("status", "eq.open")
                .addQueryParameter("order", "created_at.desc")
                .addQueryParameter("limit", "40")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use emptyList()
                val arr = JSONArray(resp.body?.string().orEmpty())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BookReport(
                        id = o.optString("id"),
                        bookId = o.optString("target_id").ifBlank { o.optString("book_id") },
                        reason = o.optString("reason"),
                        details = o.optNullableString("details"),
                        status = o.optString("status", "open"),
                        createdAt = o.optString("created_at"),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun adminResolveReport(reportId: String, status: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$reportId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(JSONObject().put("status", status).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not resolve report"))
                }
            }
        }

    // --- Cloud Hydration, Collections, Page Marks, Social Follows, Editions & Admin Parity ---

    suspend fun fetchUserBookmarks(userId: String, accessToken: String): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/bookmarks".toHttpUrl().newBuilder()
                .addQueryParameter("select", "book_id")
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("limit", "500")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            (0 until arr.length()).mapNotNull { arr.getJSONObject(it).optNullableString("book_id") }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun fetchUserLikedBookIds(userId: String, accessToken: String): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_likes".toHttpUrl().newBuilder()
                .addQueryParameter("select", "book_id")
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("limit", "500")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            (0 until arr.length()).mapNotNull { arr.getJSONObject(it).optNullableString("book_id") }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun fetchUserVotedRequestIds(userId: String, accessToken: String): Set<String> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/request_votes".toHttpUrl().newBuilder()
                .addQueryParameter("select", "request_id")
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("limit", "200")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            (0 until arr.length()).mapNotNull { arr.getJSONObject(it).optNullableString("request_id") }.toSet()
        }.getOrDefault(emptySet())
    }

    suspend fun fetchContinueReading(userId: String, accessToken: String): Map<String, Int> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/reading_progress".toHttpUrl().newBuilder()
                .addQueryParameter("select", "book_id,last_page")
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("order", "updated_at.desc")
                .addQueryParameter("limit", "100")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            val out = LinkedHashMap<String, Int>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val bid = o.optNullableString("book_id") ?: continue
                val page = o.optInt("last_page", 1).coerceAtLeast(1)
                out[bid] = page
            }
            out
        }.getOrDefault(emptyMap())
    }

    suspend fun fetchMyCollections(
        userId: String,
        accessToken: String,
        coverLookup: Map<String, String?> = emptyMap(),
    ): Pair<List<BookCollection>, List<BookCollection>> = withContext(Dispatchers.IO) {
        val ownedUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
            .addQueryParameter("select", COLLECTION_SELECT_COLUMNS)
            .addQueryParameter("owner_id", "eq.$userId")
            .addQueryParameter("order", "updated_at.desc")
            .addQueryParameter("limit", "100")
            .build().toString()
        val ownedArr = executeSupabaseGetArray(ownedUrl, accessToken)

        val savedJoinUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_saves".toHttpUrl().newBuilder()
            .addQueryParameter("select", "collection_id")
            .addQueryParameter("user_id", "eq.$userId")
            .addQueryParameter("limit", "100")
            .build().toString()
        val savedJoinArr = runCatching { executeSupabaseGetArray(savedJoinUrl, accessToken) }.getOrElse { JSONArray() }
        val savedColIds = (0 until savedJoinArr.length())
            .mapNotNull { savedJoinArr.getJSONObject(it).optNullableString("collection_id") }
            .distinct()

        val savedColsArr = if (savedColIds.isNotEmpty()) {
            val savedUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                .addQueryParameter("select", COLLECTION_SELECT_COLUMNS)
                .addQueryParameter("id", "in.(${savedColIds.joinToString(",")})")
                .addQueryParameter("limit", savedColIds.size.toString())
                .build().toString()
            runCatching { executeSupabaseGetArray(savedUrl, accessToken) }.getOrElse { JSONArray() }
        } else {
            JSONArray()
        }

        val allIds = LinkedHashSet<String>()
        for (i in 0 until ownedArr.length()) {
            ownedArr.getJSONObject(i).optNullableString("id")?.let { allIds.add(it) }
        }
        allIds.addAll(savedColIds)

        val colToBooks = HashMap<String, MutableList<String>>()
        if (allIds.isNotEmpty()) {
            val booksJoinUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                .addQueryParameter("select", COLLECTION_BOOK_SELECT_COLUMNS)
                .addQueryParameter("collection_id", "in.(${allIds.joinToString(",")})")
                .addQueryParameter("order", "position.asc")
                .addQueryParameter("limit", "1000")
                .build().toString()
            val cbArr = runCatching { executeSupabaseGetArray(booksJoinUrl, accessToken) }.getOrElse { JSONArray() }
            for (i in 0 until cbArr.length()) {
                val j = cbArr.getJSONObject(i)
                val cid = j.optString("collection_id")
                val bid = j.optString("book_id")
                if (cid.isNotEmpty() && bid.isNotEmpty()) {
                    colToBooks.getOrPut(cid) { mutableListOf() }.add(bid)
                }
            }
        }

        fun parseColArray(arr: JSONArray, savedFlag: Boolean): List<BookCollection> {
            val list = ArrayList<BookCollection>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val cid = o.optString("id")
                val ids = colToBooks[cid].orEmpty().distinct()
                val covers = BooklistAssignmentLogic.buildPreviewCovers(ids, coverLookup)
                list.add(
                    BookCollection(
                        id = cid,
                        name = o.optString("name"),
                        description = o.optNullableString("description"),
                        kind = o.optString("kind", "reading_list"),
                        authorFocus = o.optNullableString("author_focus"),
                        accentTone = o.optString("accent_tone", "evergreen"),
                        coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                        isPublic = o.optBoolean("is_public", false),
                        ownerId = o.optNullableString("owner_id").orEmpty(),
                        saveCount = o.optInt("save_count", 0),
                        iSaved = savedFlag || savedColIds.contains(cid),
                        bookIds = ids,
                        previewCovers = covers,
                        bookCount = maxOf(ids.size, o.optInt("book_count", ids.size)),
                        isLocal = false,
                    )
                )
            }
            return list
        }

        parseColArray(ownedArr, savedFlag = false) to parseColArray(savedColsArr, savedFlag = true)
    }

    suspend fun toggleCollectionSave(
        collectionId: String,
        userId: String,
        currentlySaved: Boolean,
        accessToken: String,
    ): Pair<Boolean, Int?> = withContext(Dispatchers.IO) {
        val rpcRes = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/toggle_collection_save")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .post(JSONObject().put("p_collection_id", collectionId).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val j = JSONObject(resp.body?.string().orEmpty())
                val saved = j.optBoolean("saved", !currentlySaved)
                val cnt = if (j.has("save_count")) j.optInt("save_count", 0) else null
                saved to cnt
            }
        }.getOrNull()
        if (rpcRes != null) {
            publicCollectionsCache = null
            return@withContext rpcRes
        }

        if (currentlySaved) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_saves".toHttpUrl().newBuilder()
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("collection_id", "eq.$collectionId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not remove saved booklist"))
                }
            }
            publicCollectionsCache = null
            false to null
        } else {
            val payload = JSONObject().put("user_id", userId).put("collection_id", collectionId)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_saves")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 409) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not save collection"))
                }
            }
            publicCollectionsCache = null
            true to null
        }
    }

    suspend fun createCloudCollection(
        userId: String,
        name: String,
        description: String?,
        kind: String,
        isPublic: Boolean,
        accessToken: String,
        accentTone: String = "evergreen",
    ): BookCollection = withContext(Dispatchers.IO) {
        val safeKind = normalizeCollectionKind(kind)
        val safeTone = normalizeCollectionAccentTone(accentTone)
        val payload = JSONObject().apply {
            put("owner_id", userId)
            put("name", name.trim())
            if (!description.isNullOrBlank()) put("description", description.trim())
            put("kind", safeKind)
            put("accent_tone", safeTone)
            put("is_public", isPublic)
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections"
        val req = Request.Builder()
            .url(url)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Prefer", "return=representation")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        fun parseCreatedCollection(rawJson: String): BookCollection {
            val arr = JSONArray(rawJson)
            if (arr.length() == 0) {
                throw OpenShelfApiException(500, "Server returned an empty booklist response")
            }
            val o = arr.getJSONObject(0)
            publicCollectionsCache = null
            return BookCollection(
                id = o.optString("id"),
                name = o.optString("name", name.trim()),
                description = o.optNullableString("description"),
                kind = o.optString("kind", safeKind),
                authorFocus = o.optNullableString("author_focus"),
                accentTone = o.optString("accent_tone", safeTone),
                coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                isPublic = o.optBoolean("is_public", isPublic),
                ownerId = o.optNullableString("owner_id") ?: userId,
                saveCount = o.optInt("save_count", 0),
                bookIds = emptyList(),
                previewCovers = emptyList(),
                bookCount = 0,
                isLocal = false,
            )
        }

        client.newCall(req).execute().use { resp ->
            val rawBody = resp.body?.string().orEmpty()
            if (resp.isSuccessful) {
                return@use parseCreatedCollection(rawBody)
            }
            if (resp.code == 400) {
                val minimalPayload = JSONObject().apply {
                    put("owner_id", userId)
                    put("name", name.trim())
                    if (!description.isNullOrBlank()) put("description", description.trim())
                    put("kind", safeKind)
                    put("is_public", isPublic)
                }
                val retryReq = Request.Builder()
                    .url(url)
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "return=representation")
                    .post(minimalPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(retryReq).execute().use { retryResp ->
                    val retryBody = retryResp.body?.string().orEmpty()
                    if (retryResp.isSuccessful) {
                        return@use parseCreatedCollection(retryBody)
                    }
                    throw OpenShelfApiException(
                        retryResp.code,
                        parseErrorBody(retryBody, "Could not create booklist"),
                    )
                }
            }
            throw OpenShelfApiException(
                resp.code,
                parseErrorBody(rawBody, "Could not create booklist"),
            )
        }
    }

    suspend fun addBookToCloudCollection(collectionId: String, bookId: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            if (!UUID_REGEX.matches(collectionId) || !UUID_REGEX.matches(bookId)) {
                return@withContext
            }
            val payload = JSONObject().put("collection_id", collectionId).put("book_id", bookId)
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                .addQueryParameter("on_conflict", "collection_id,book_id")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 409) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not add book to booklist"))
                }
            }
            publicCollectionsCache = null
        }

    suspend fun removeBookFromCloudCollection(collectionId: String, bookId: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                .addQueryParameter("collection_id", "eq.$collectionId")
                .addQueryParameter("book_id", "eq.$bookId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not remove book from booklist"))
                }
            }
            publicCollectionsCache = null
        }

    suspend fun renameCloudCollection(collectionId: String, newName: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$collectionId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(JSONObject().put("name", newName.trim()).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not rename booklist"))
                }
            }
            publicCollectionsCache = null
        }

    suspend fun deleteCloudCollection(collectionId: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$collectionId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not delete booklist"))
                }
            }
            publicCollectionsCache = null
        }

    suspend fun updateCloudCollection(
        collectionId: String,
        name: String,
        description: String?,
        accentTone: String?,
        isPublic: Boolean? = null,
        accessToken: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$collectionId")
                .build().toString()
            val fullPayload = JSONObject().apply {
                put("name", name.trim())
                if (description.isNullOrBlank()) put("description", JSONObject.NULL) else put("description", description.trim())
                if (!accentTone.isNullOrBlank()) put("accent_tone", normalizeCollectionAccentTone(accentTone))
                if (isPublic != null) put("is_public", isPublic)
            }
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(fullPayload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    val bodyStr = resp.body?.string()
                    if (resp.code == 400) {
                        val minPayload = JSONObject().apply {
                            put("name", name.trim())
                            if (description.isNullOrBlank()) put("description", JSONObject.NULL) else put("description", description.trim())
                        }
                        val retryReq = Request.Builder()
                            .url(url)
                            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                            .header("Authorization", "Bearer $accessToken")
                            .header("Prefer", "return=minimal")
                            .patch(minPayload.toString().toRequestBody(jsonMediaType))
                            .build()
                        client.newCall(retryReq).execute().use { retryResp ->
                            if (!retryResp.isSuccessful) {
                                throw OpenShelfApiException(retryResp.code, parseErrorBody(retryResp.body?.string(), "Could not update booklist"))
                            }
                        }
                    } else {
                        throw OpenShelfApiException(resp.code, parseErrorBody(bodyStr, "Could not update booklist"))
                    }
                }
            }
            publicCollectionsCache = null
        }
    }

    suspend fun replaceCloudCollectionBooks(
        collectionId: String,
        orderedBookIds: List<String>,
        accessToken: String,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!UUID_REGEX.matches(collectionId)) {
                throw OpenShelfApiException(400, "Invalid cloud booklist id")
            }
            val cleanIds = orderedBookIds.filter { UUID_REGEX.matches(it) }.distinct()
            val delUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                .addQueryParameter("collection_id", "eq.$collectionId")
                .build().toString()
            val delReq = Request.Builder()
                .url(delUrl)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(delReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update booklist items"))
                }
            }
            if (cleanIds.isNotEmpty()) {
                val rowsWithPos = JSONArray().apply {
                    cleanIds.forEachIndexed { idx, bid ->
                        put(JSONObject().apply {
                            put("collection_id", collectionId)
                            put("book_id", bid)
                            put("position", idx + 1)
                        })
                    }
                }
                val insertUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                    .addQueryParameter("on_conflict", "collection_id,book_id")
                    .build().toString()
                val insertReq = Request.Builder()
                    .url(insertUrl)
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                    .post(rowsWithPos.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(insertReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        val errStr = resp.body?.string()
                        if (resp.code == 400) {
                            val rowsNoPos = JSONArray().apply {
                                cleanIds.forEach { bid ->
                                    put(JSONObject().apply {
                                        put("collection_id", collectionId)
                                        put("book_id", bid)
                                    })
                                }
                            }
                            val fallbackReq = Request.Builder()
                                .url(insertUrl)
                                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                                .header("Authorization", "Bearer $accessToken")
                                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                                .post(rowsNoPos.toString().toRequestBody(jsonMediaType))
                                .build()
                            client.newCall(fallbackReq).execute().use { fbResp ->
                                if (!fbResp.isSuccessful) {
                                    throw OpenShelfApiException(fbResp.code, parseErrorBody(fbResp.body?.string(), "Could not save booklist items"))
                                }
                            }
                        } else {
                            throw OpenShelfApiException(resp.code, parseErrorBody(errStr, "Could not save booklist items"))
                        }
                    }
                }
            }
            publicCollectionsCache = null
        }
    }

    /**
     * Calls PDFGate v6.0.0 `POST /book/update` (strictly whitelisted fields).
     */
    suspend fun updateBookViaWorker(
        bookId: String,
        title: String? = null,
        author: String? = null,
        description: String? = null,
        categoryId: Int? = null,
        tagIds: List<Long>? = null,
        accessToken: String,
    ): Book? = withContext(Dispatchers.IO) {
        val payload = JSONObject().apply {
            put("book_id", bookId)
            title?.trim()?.takeIf { it.isNotEmpty() }?.let { put("title", it.take(200)) }
            if (author != null) {
                val clean = author.trim()
                put("author", if (clean.isEmpty()) JSONObject.NULL else clean.take(100))
            }
            if (description != null) {
                val clean = description.trim()
                put("description", if (clean.isEmpty()) JSONObject.NULL else clean.take(1000))
            }
            if (categoryId != null && categoryId > 0) {
                put("category_id", categoryId)
            }
            if (tagIds != null) {
                put("tag_ids", JSONArray(tagIds.filter { it > 0L }.distinct().take(5)))
            }
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.WORKER_BASE_URL}/book/update")
            .header("Authorization", "Bearer $accessToken")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            val body = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(body, "Could not update book details"))
            }
            invalidateBookCaches(bookId)
            val bookJson = runCatching { JSONObject(body).optJSONObject("book") }.getOrNull()
            bookJson?.let(::parseBook)
        }
    }

    suspend fun updateBookMetadata(
        bookId: String,
        title: String,
        author: String,
        category: String,
        description: String?,
        language: String,
        accessToken: String,
    ): Result<Book?> = withContext(Dispatchers.IO) {
        runCatching {
            val workerUpdated = runCatching {
                updateBookViaWorker(
                    bookId = bookId,
                    title = title,
                    author = author,
                    description = description.orEmpty(),
                    accessToken = accessToken,
                )
            }.getOrNull()
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$bookId")
                .addQueryParameter("select", BOOK_DETAIL_SELECT_COLUMNS)
                .build().toString()
            val payload = JSONObject().apply {
                if (workerUpdated == null) {
                    put("title", title.trim().take(200))
                    put("author", author.trim().take(100))
                    if (description.isNullOrBlank()) put("description", JSONObject.NULL) else put("description", description.trim().take(1000))
                }
                put("category", category.trim().take(50))
                put("language", language.trim().ifBlank { "bn" })
            }
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=representation")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    if (workerUpdated != null) return@use workerUpdated
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update book details"))
                }
                val arr = JSONArray(resp.body?.string().orEmpty())
                invalidateBookCaches(bookId)
                if (arr.length() > 0) parseBook(arr.getJSONObject(0)) else workerUpdated
            }
        }
    }

    // --- Cloud Page Marks (Bookmarks & Highlights on PDF pages) ---

    suspend fun fetchBookPageMarks(bookId: String, userId: String, accessToken: String): List<CloudPageMark> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "id,book_id,page_number,mark_type,color,note,rect")
                    .addQueryParameter("user_id", "eq.$userId")
                    .addQueryParameter("book_id", "eq.$bookId")
                    .addQueryParameter("order", "page_number.asc,created_at.asc")
                    .addQueryParameter("limit", "400")
                    .build().toString()
                val arr = executeSupabaseGetArray(url, accessToken)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val rectObj = o.optJSONObject("rect")
                    CloudPageMark(
                        id = o.optString("id"),
                        bookId = o.optString("book_id", bookId),
                        pageNumber = o.optInt("page_number", 1).coerceAtLeast(1),
                        markType = o.optString("mark_type", "bookmark"),
                        color = o.optString("color", "amber"),
                        note = o.optNullableString("note"),
                        rectJson = rectObj?.toString(),
                    )
                }
            }.getOrDefault(emptyList())
        }

    suspend fun upsertCloudPageBookmark(
        userId: String,
        bookId: String,
        pageNumberOneBased: Int,
        color: String = "amber",
        note: String? = null,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val safePage = pageNumberOneBased.coerceAtLeast(1)
            val safeColor = when (color.lowercase()) {
                "amber", "emerald", "sky", "rose" -> color.lowercase()
                else -> "amber"
            }
            val cleanNote = note?.trim()?.take(500)?.ifBlank { null }

            val checkUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id")
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("book_id", "eq.$bookId")
                .addQueryParameter("page_number", "eq.$safePage")
                .addQueryParameter("mark_type", "eq.bookmark")
                .addQueryParameter("limit", "1")
                .build().toString()
            val existingArr = runCatching { executeSupabaseGetArray(checkUrl, accessToken) }.getOrNull()
            val existingId = if (existingArr != null && existingArr.length() > 0) {
                existingArr.getJSONObject(0).optNullableString("id")
            } else {
                null
            }

            if (existingId != null) {
                val patchUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks".toHttpUrl().newBuilder()
                    .addQueryParameter("id", "eq.$existingId")
                    .addQueryParameter("user_id", "eq.$userId")
                    .build().toString()
                val patchPayload = JSONObject().apply {
                    put("color", safeColor)
                    put("note", cleanNote ?: JSONObject.NULL)
                }
                val patchReq = Request.Builder()
                    .url(patchUrl)
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "return=minimal")
                    .patch(patchPayload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(patchReq).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update page bookmark"))
                    }
                }
            } else {
                val payload = JSONObject().apply {
                    put("user_id", userId)
                    put("book_id", bookId)
                    put("page_number", safePage)
                    put("mark_type", "bookmark")
                    put("color", safeColor)
                    if (cleanNote != null) put("note", cleanNote)
                    put("rect", JSONObject.NULL)
                }
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks")
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .header("Prefer", "return=minimal")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) {
                        throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not save page bookmark"))
                    }
                }
            }
        }
    }

    suspend fun deleteCloudPageBookmark(
        userId: String,
        bookId: String,
        pageNumberOneBased: Int,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks".toHttpUrl().newBuilder()
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("book_id", "eq.$bookId")
                .addQueryParameter("page_number", "eq.${pageNumberOneBased.coerceAtLeast(1)}")
                .addQueryParameter("mark_type", "eq.bookmark")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().close()
        }
    }

    suspend fun createCloudPageHighlight(
        userId: String,
        bookId: String,
        pageNumberOneBased: Int,
        color: String,
        note: String?,
        rect: JSONObject,
        accessToken: String,
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val safeColor = when (color.lowercase()) {
                "amber", "emerald", "sky", "rose" -> color.lowercase()
                else -> "amber"
            }
            val payload = JSONObject().apply {
                put("user_id", userId)
                put("book_id", bookId)
                put("page_number", pageNumberOneBased.coerceAtLeast(1))
                put("mark_type", "highlight")
                put("color", safeColor)
                if (!note.isNullOrBlank()) put("note", note.trim().take(500))
                put("rect", rect)
            }
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=representation")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                if (arr.length() > 0) arr.getJSONObject(0).optNullableString("id") else null
            }
        }.getOrNull()
    }

    suspend fun deleteCloudPageMark(markId: String, accessToken: String) = withContext(Dispatchers.IO) {
        runCatching {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$markId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().close()
        }
    }

    // --- Creator Follows, Author Follows, Author Bio/Photo, Public Owner Collections, Editions ---

    suspend fun fetchCreatorFollowState(
        creatorId: String,
        viewerUserId: String?,
        accessToken: String?,
    ): Pair<Int, Boolean> = withContext(Dispatchers.IO) {
        val rpcRes = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_creator_follow_state")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${accessToken?.takeIf { it.isNotBlank() } ?: OpenShelfConfig.SUPABASE_ANON_KEY}")
                .post(JSONObject().put("p_creator_id", creatorId).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val j = JSONObject(resp.body?.string().orEmpty())
                j.optInt("follower_count", 0) to j.optBoolean("i_follow", false)
            }
        }.getOrNull()
        if (rpcRes != null) return@withContext rpcRes

        runCatching {
            val countUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows".toHttpUrl().newBuilder()
                .addQueryParameter("select", "follower_id")
                .addQueryParameter("creator_id", "eq.$creatorId")
                .build().toString()
            val arr = executeSupabaseGetArray(countUrl, accessToken)
            val followers = arr.length()
            val iFollow = !viewerUserId.isNullOrBlank() &&
                (0 until followers).any { arr.getJSONObject(it).optString("follower_id") == viewerUserId }
            followers to iFollow
        }.getOrDefault(0 to false)
    }

    suspend fun toggleCreatorFollow(
        creatorId: String,
        viewerUserId: String,
        currentlyFollowing: Boolean,
        accessToken: String,
    ): Boolean = withContext(Dispatchers.IO) {
        if (currentlyFollowing) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows".toHttpUrl().newBuilder()
                .addQueryParameter("follower_id", "eq.$viewerUserId")
                .addQueryParameter("creator_id", "eq.$creatorId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not unfollow creator"))
                }
            }
            publicProfileCache.clear()
            false
        } else {
            val payload = JSONObject().put("follower_id", viewerUserId).put("creator_id", creatorId)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/creator_follows")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=ignore-duplicates,return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 409) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not follow creator"))
                }
            }
            publicProfileCache.clear()
            true
        }
    }

    suspend fun fetchPublicCollectionsByOwner(
        ownerId: String,
        accessToken: String? = null,
        coverLookup: Map<String, String?> = emptyMap(),
    ): List<BookCollection> = withContext(Dispatchers.IO) {
        val rpcList = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/get_public_collections_by_owner")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer ${accessToken?.takeIf { it.isNotBlank() } ?: OpenShelfConfig.SUPABASE_ANON_KEY}")
                .post(JSONObject().put("p_owner_id", ownerId).put("p_limit", 24).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val arr = JSONArray(resp.body?.string().orEmpty())
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val prevArr = o.optJSONArray("preview_covers")
                    val bookIds = ArrayList<String>()
                    val covers = ArrayList<String>()
                    if (prevArr != null) {
                        for (j in 0 until prevArr.length()) {
                            val item = prevArr.optJSONObject(j) ?: continue
                            val bid = item.optString("book_id")
                            if (bid.isNotEmpty()) bookIds.add(bid)
                            val cov = OpenShelfConfig.normalizeWorkerCoverUrl(item.optNullableString("cover_url"))
                            if (!cov.isNullOrBlank()) covers.add(cov)
                        }
                    }
                    BookCollection(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        description = o.optNullableString("description"),
                        kind = o.optString("kind", "somogro"),
                        authorFocus = o.optNullableString("author_focus"),
                        accentTone = o.optString("accent_tone", "evergreen"),
                        coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                        isPublic = o.optBoolean("is_public", true),
                        ownerId = o.optNullableString("owner_id") ?: ownerId,
                        saveCount = o.optInt("save_count", 0),
                        iSaved = o.optBoolean("i_saved", false),
                        bookIds = bookIds.distinct(),
                        previewCovers = covers.distinct().take(COLLECTION_PREVIEW_COVER_LIMIT),
                        bookCount = o.optInt("book_count", bookIds.size),
                    )
                }
            }
        }.getOrNull()
        if (rpcList != null) return@withContext rpcList

        runCatching {
            val colUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                .addQueryParameter("select", COLLECTION_SELECT_COLUMNS)
                .addQueryParameter("owner_id", "eq.$ownerId")
                .addQueryParameter("is_public", "eq.true")
                .addQueryParameter("order", "updated_at.desc")
                .addQueryParameter("limit", "24")
                .build().toString()
            val arr = executeSupabaseGetArray(colUrl, accessToken)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BookCollection(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optNullableString("description"),
                    kind = o.optString("kind", "somogro"),
                    authorFocus = o.optNullableString("author_focus"),
                    accentTone = o.optString("accent_tone", "evergreen"),
                    coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                    isPublic = o.optBoolean("is_public", true),
                    ownerId = o.optNullableString("owner_id") ?: ownerId,
                    saveCount = o.optInt("save_count", 0),
                    bookIds = emptyList(),
                    previewCovers = coverLookup.values.filterNotNull().take(0),
                    bookCount = o.optInt("book_count", 0),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchBookPublicCollections(bookId: String, accessToken: String? = null): List<BookCollection> =
        withContext(Dispatchers.IO) {
            runCatching {
                val joinUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "collection_id")
                    .addQueryParameter("book_id", "eq.$bookId")
                    .addQueryParameter("limit", "30")
                    .build().toString()
                val joinArr = executeSupabaseGetArray(joinUrl, accessToken)
                val colIds = (0 until joinArr.length())
                    .mapNotNull { joinArr.getJSONObject(it).optNullableString("collection_id") }
                    .distinct()
                if (colIds.isEmpty()) return@withContext emptyList()
                val colUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections".toHttpUrl().newBuilder()
                    .addQueryParameter("select", COLLECTION_SELECT_COLUMNS)
                    .addQueryParameter("id", "in.(${colIds.joinToString(",")})")
                    .addQueryParameter("is_public", "eq.true")
                    .addQueryParameter("limit", colIds.size.toString())
                    .build().toString()
                val arr = executeSupabaseGetArray(colUrl, accessToken)
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BookCollection(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        description = o.optNullableString("description"),
                        kind = o.optString("kind", "somogro"),
                        authorFocus = o.optNullableString("author_focus"),
                        accentTone = o.optString("accent_tone", "evergreen"),
                        coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                        isPublic = true,
                        ownerId = o.optNullableString("owner_id").orEmpty(),
                        saveCount = o.optInt("save_count", 0),
                    )
                }
            }.getOrDefault(emptyList())
        }

    suspend fun fetchUserAuthorFollows(userId: String, accessToken: String): Pair<Set<String>, Set<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows".toHttpUrl().newBuilder()
                    .addQueryParameter("select", "normalized_author_name,author_name,notify_new_books")
                    .addQueryParameter("user_id", "eq.$userId")
                    .addQueryParameter("limit", "400")
                    .build().toString()
                val arr = executeSupabaseGetArray(url, accessToken)
                val followed = LinkedHashSet<String>()
                val notified = LinkedHashSet<String>()
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val key = BookArchiveMetaCodec.normalizeAuthorKey(
                        o.optNullableString("normalized_author_name") ?: o.optNullableString("author_name")
                    )
                    if (key.isNotEmpty()) {
                        followed.add(key)
                        if (o.optBoolean("notify_new_books", false)) {
                            notified.add(key)
                        }
                    }
                }
                followed.toSet() to notified.toSet()
            }.getOrDefault(emptySet<String>() to emptySet())
        }

    suspend fun toggleAuthorFollowDB(
        userId: String,
        authorName: String,
        follow: Boolean,
        notifyNewBooks: Boolean,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        val norm = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
        if (norm.isEmpty()) return@withContext
        if (follow) {
            val payload = JSONObject().apply {
                put("user_id", userId)
                put("normalized_author_name", norm)
                put("author_name", authorName.trim())
                put("notify_new_books", notifyNewBooks)
            }
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows".toHttpUrl().newBuilder()
                .addQueryParameter("on_conflict", "user_id,normalized_author_name")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "resolution=merge-duplicates,return=minimal")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not follow author"))
                }
            }
        } else {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows".toHttpUrl().newBuilder()
                .addQueryParameter("user_id", "eq.$userId")
                .addQueryParameter("normalized_author_name", "eq.$norm")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .delete()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not unfollow author"))
                }
            }
        }
    }

    suspend fun toggleAuthorNotifyDB(
        userId: String,
        authorName: String,
        notifyNewBooks: Boolean,
        accessToken: String,
    ) = toggleAuthorFollowDB(
        userId = userId,
        authorName = authorName,
        follow = true,
        notifyNewBooks = notifyNewBooks,
        accessToken = accessToken,
    )

    suspend fun saveAuthorMeta(
        authorName: String,
        avatarUrl: String?,
        bio: String?,
        accessToken: String,
    ): CreatedAuthorEntry = withContext(Dispatchers.IO) {
        val cleanName = authorName.trim().replace(MULTI_WS_REGEX, " ")
        val normalizedAvatar = OpenShelfConfig.normalizeWorkerCoverUrl(avatarUrl)
        val cleanBio = bio?.trim()?.take(2000)?.ifBlank { null }
        val payload = JSONObject().apply {
            put("name", cleanName)
            put("avatar_url", normalizedAvatar ?: JSONObject.NULL)
            put("bio", cleanBio ?: JSONObject.NULL)
        }
        val insertUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors".toHttpUrl().newBuilder()
            .addQueryParameter("on_conflict", "normalized_name")
            .build().toString()
        val req = Request.Builder()
            .url(insertUrl)
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Prefer", "resolution=merge-duplicates,return=representation")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not save author details"))
            }
            publicAuthorsCache = null
            val arr = runCatching { JSONArray(resp.body?.string().orEmpty()) }.getOrNull()
            if (arr != null && arr.length() > 0) {
                val o = arr.getJSONObject(0)
                return@use CreatedAuthorEntry(
                    name = o.optString("name", cleanName),
                    avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("avatar_url") ?: normalizedAvatar),
                    bio = o.optNullableString("bio") ?: cleanBio,
                    bookCount = o.optInt("book_count", 0),
                )
            }
            CreatedAuthorEntry(name = cleanName, avatarUrl = normalizedAvatar, bio = cleanBio)
        }
    }

    suspend fun fetchBookEditions(book: Book, accessToken: String? = null): List<Book> = withContext(Dispatchers.IO) {
        val baseTitleKey = BookArchiveMetaCodec.normalizeWorkTitleKey(book.title)
        val authorKey = BookArchiveMetaCodec.normalizeAuthorKey(book.author)
        val safeTitle = sanitizeFilterQuery(
            book.title.replace(TRAILING_PAREN_REGEX, "")
        ).take(60)
        val outMap = LinkedHashMap<String, Book>()
        outMap[book.id] = book

        if (safeTitle.length >= 2) {
            runCatching {
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                    .addQueryParameter("select", BOOK_LIST_SELECT_COLUMNS)
                    .addQueryParameter("status", "eq.approved")
                    .addQueryParameter("is_private", "eq.false")
                    .apply {
                        val rootId = book.parentBookId?.takeIf { it.isNotBlank() }
                        if (rootId != null) {
                            addQueryParameter("or", "(id.eq.$rootId,title.ilike.*$safeTitle*)")
                        } else {
                            addQueryParameter("title", "ilike.*$safeTitle*")
                        }
                    }
                    .addQueryParameter("limit", "40")
                    .build().toString()
                val candidates = parseBookList(executeSupabaseGetArray(url, accessToken))
                for (cand in candidates) {
                    val sameWorkGroup = !book.workGroupId.isNullOrBlank() && cand.workGroupId == book.workGroupId
                    val linkedByParent = cand.id == book.parentBookId ||
                        cand.parentBookId == book.id ||
                        (!book.parentBookId.isNullOrBlank() && cand.parentBookId == book.parentBookId)
                    val sameNormalizedWork = BookArchiveMetaCodec.normalizeWorkTitleKey(cand.title) == baseTitleKey &&
                        (authorKey.isEmpty() || BookArchiveMetaCodec.normalizeAuthorKey(cand.author) == authorKey)
                    if (sameWorkGroup || linkedByParent || sameNormalizedWork) {
                        outMap[cand.id] = cand
                    }
                }
            }
        }

        outMap.values.sortedWith(
            compareBy<Book>(
                { it.editionNumber ?: 1 },
                { it.publishedYear ?: Int.MAX_VALUE },
                { it.createdAt },
            )
        )
    }

    // --- Admin Stats & Moderation Parity ---

    suspend fun fetchAdminStats(accessToken: String): AdminStats = withContext(Dispatchers.IO) {
        val rpc = runCatching {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/admin_stats")
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .post("{}".toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val j = JSONObject(resp.body?.string().orEmpty())
                val byStatus = j.optJSONObject("books_by_status")
                AdminStats(
                    totalBooks = j.optInt("total_books", 0).let {
                        if (it > 0 || byStatus == null) it
                        else (byStatus.optInt("approved") + byStatus.optInt("pending") + byStatus.optInt("rejected"))
                    },
                    approvedBooks = j.optInt("approved_books", byStatus?.optInt("approved", 0) ?: 0),
                    pendingBooks = j.optInt("pending_books", byStatus?.optInt("pending", 0) ?: 0),
                    totalUsers = j.optInt("total_users", j.optInt("users", 0)),
                    totalViews = j.optInt("total_views", 0),
                    totalDownloads = j.optInt("total_downloads", 0),
                    totalReports = j.optInt("total_reports", j.optInt("open_reports", 0)),
                )
            }
        }.getOrNull()
        if (rpc != null) return@withContext rpc

        fun headCount(path: String): Int = runCatching {
            val req = Request.Builder()
                .url(path)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "count=exact")
                .head()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use 0
                val cr = resp.header("Content-Range")
                parseContentRangeTotal(cr)?.toInt() ?: 0
            }
        }.getOrDefault(0)

        coroutineScope {
            val totalBooksD = async { headCount("${OpenShelfConfig.SUPABASE_URL}/rest/v1/books?select=id") }
            val approvedBooksD = async { headCount("${OpenShelfConfig.SUPABASE_URL}/rest/v1/books?select=id&status=eq.approved") }
            val pendingBooksD = async { headCount("${OpenShelfConfig.SUPABASE_URL}/rest/v1/books?select=id&status=eq.pending") }
            val totalUsersD = async { headCount("${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?select=id") }
            val totalReportsD = async { headCount("${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports?select=id&status=eq.open") }
            AdminStats(
                totalBooks = totalBooksD.await(),
                approvedBooks = approvedBooksD.await(),
                pendingBooks = pendingBooksD.await(),
                totalUsers = totalUsersD.await(),
                totalReports = totalReportsD.await(),
            )
        }
    }

    suspend fun fetchAdminCatalogBooks(query: String = "", accessToken: String): List<Book> =
        withContext(Dispatchers.IO) {
            val q = sanitizeFilterQuery(query)
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books".toHttpUrl().newBuilder()
                .addQueryParameter("select", BOOK_UPLOADER_SELECT_COLUMNS)
                .apply {
                    if (q.isNotEmpty()) {
                        addQueryParameter("or", "(title.ilike.*$q*,author.ilike.*$q*,category.ilike.*$q*)")
                    }
                }
                .addQueryParameter("order", "created_at.desc")
                .addQueryParameter("limit", "60")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            parseBookList(arr)
        }

    suspend fun adminFulfillRequest(requestId: String, bookId: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val rpcOk = runCatching {
                val payload = JSONObject().put("p_request", requestId).put("p_book", bookId)
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/fulfill_request")
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (rpcOk) {
                bookRequestsCache.clear()
                return@withContext
            }

            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$requestId")
                .build().toString()
            val payload = JSONObject().put("status", "fulfilled").put("fulfilled_book_id", bookId)
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not fulfill request"))
                }
            }
            bookRequestsCache.clear()
        }

    suspend fun adminRejectRequest(requestId: String, reason: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val cleanReason = reason.trim().ifBlank { "Does not meet archive guidelines" }
            val rpcOk = runCatching {
                val payload = JSONObject().put("p_request", requestId).put("p_reason", cleanReason)
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/reject_request")
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (rpcOk) {
                bookRequestsCache.clear()
                return@withContext
            }

            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$requestId")
                .build().toString()
            val payload = JSONObject().put("status", "rejected").put("reject_reason", cleanReason)
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not reject request"))
                }
            }
            bookRequestsCache.clear()
        }

    suspend fun adminGetAllCategories(accessToken: String): List<Category> = withContext(Dispatchers.IO) {
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories".toHttpUrl().newBuilder()
            .addQueryParameter("select", CATEGORY_SELECT_COLUMNS)
            .addQueryParameter("order", "sort_order.asc,name.asc")
            .addQueryParameter("limit", "100")
            .build().toString()
        val arr = executeSupabaseGetArray(url, accessToken)
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Category(
                id = o.optInt("id"),
                name = o.optString("name"),
                slug = o.optString("slug"),
                description = null,
                kind = o.optString("kind", "general"),
                isActive = o.optBoolean("is_active", true),
                sortOrder = o.optInt("sort_order", 0),
            )
        }
    }

    suspend fun adminCreateCategory(
        name: String,
        slug: String,
        kind: String,
        accessToken: String,
    ) = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        val cleanSlug = HashtagUtils.toSafeAsciiSlug(slug.ifBlank { cleanName }, prefix = "cat")
        val payload = JSONObject().apply {
            put("name", cleanName)
            put("slug", cleanSlug)
            put("kind", if (kind == "topic") "topic" else "general")
            put("is_active", true)
        }
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories")
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $accessToken")
            .header("Prefer", "return=minimal")
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not create category"))
            }
        }
        categoriesCache = null
    }

    suspend fun adminUpdateCategoryActive(categoryId: Int, isActive: Boolean, accessToken: String) =
        withContext(Dispatchers.IO) {
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$categoryId")
                .build().toString()
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(JSONObject().put("is_active", isActive).toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not update category"))
                }
            }
            categoriesCache = null
        }

    suspend fun adminGetAllUsers(query: String = "", accessToken: String): List<UserProfile> =
        withContext(Dispatchers.IO) {
            val q = sanitizeFilterQuery(query)
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                .addQueryParameter("select", "id,username,display_name,bio,avatar_url,role,banned,banned_reason,created_at")
                .apply {
                    if (q.isNotEmpty()) {
                        addQueryParameter("or", "(display_name.ilike.*$q*,username.ilike.*$q*)")
                    }
                }
                .addQueryParameter("order", "created_at.desc")
                .addQueryParameter("limit", "60")
                .build().toString()
            val arr = executeSupabaseGetArray(url, accessToken)
            (0 until arr.length()).map { parseProfile(arr.getJSONObject(it)) }
        }

    suspend fun adminBanUser(targetUserId: String, reason: String?, accessToken: String) =
        withContext(Dispatchers.IO) {
            val cleanReason = reason?.trim()?.takeIf { it.isNotBlank() }
            val rpcOk = runCatching {
                val payload = JSONObject().put("target", targetUserId).apply {
                    if (cleanReason != null) put("reason", cleanReason)
                }
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/ban_user")
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (rpcOk) return@withContext

            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$targetUserId")
                .build().toString()
            val payload = JSONObject().put("banned", true).apply {
                if (cleanReason != null) put("banned_reason", cleanReason)
            }
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not restrict reader"))
                }
            }
        }

    suspend fun adminUnbanUser(targetUserId: String, accessToken: String) =
        withContext(Dispatchers.IO) {
            val rpcOk = runCatching {
                val payload = JSONObject().put("target", targetUserId)
                val req = Request.Builder()
                    .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/unban_user")
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $accessToken")
                    .post(payload.toString().toRequestBody(jsonMediaType))
                    .build()
                client.newCall(req).execute().use { it.isSuccessful }
            }.getOrDefault(false)
            if (rpcOk) return@withContext

            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles".toHttpUrl().newBuilder()
                .addQueryParameter("id", "eq.$targetUserId")
                .build().toString()
            val payload = JSONObject().put("banned", false).put("banned_reason", JSONObject.NULL)
            val req = Request.Builder()
                .url(url)
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $accessToken")
                .header("Prefer", "return=minimal")
                .patch(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw OpenShelfApiException(resp.code, parseErrorBody(resp.body?.string(), "Could not restore reader"))
                }
            }
        }

    private fun parseProfile(o: JSONObject): UserProfile = UserProfile(
        id = o.optString("id"),
        displayName = o.optString("display_name").ifBlank { o.optString("username", "Reader") },
        username = o.optNullableString("username"),
        bio = o.optNullableString("bio"),
        avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("avatar_url")),
        role = o.optString("role", "reader"),
        createdAt = o.optString("created_at"),
        banned = o.optBoolean("banned", false),
        bannedReason = o.optNullableString("banned_reason"),
        followerCount = o.optInt("follower_count", 0),
        iFollow = o.optBoolean("i_follow", false),
    )

    private fun computeFileSha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(65536)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return bytesToHexLower(md.digest())
    }

    private fun findPdfMagicOffset(file: File): Int {
        val probe = ByteArray(4096)
        var filled = 0
        file.inputStream().use { input ->
            while (filled < probe.size) {
                val n = input.read(probe, filled, probe.size - filled)
                if (n <= 0) break
                filled += n
            }
        }
        val magic = "%PDF-".encodeToByteArray()
        if (filled < magic.size) return 0
        for (i in 0..(filled - magic.size)) {
            var hit = true
            for (j in magic.indices) {
                if (probe[i + j] != magic[j]) {
                    hit = false
                    break
                }
            }
            if (hit) return i
        }
        return 0
    }

    private fun copyFileFromOffset(source: File, startOffset: Long, target: File) {
        FileInputStream(source).use { input ->
            if (startOffset > 0L) {
                var remaining = startOffset
                while (remaining > 0L) {
                    val skipped = input.skip(remaining)
                    if (skipped <= 0L) {
                        if (input.read() < 0) break
                        remaining--
                    } else {
                        remaining -= skipped
                    }
                }
            }
            FileOutputStream(target).use { output ->
                val buf = ByteArray(131072)
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    output.write(buf, 0, n)
                }
            }
        }
    }

    private fun readPdfMagicHeadHex(file: File, maxBytes: Int): String {
        val bytes = readPdfMagicHeadBytes(file, maxBytes)
        return bytesToHexLower(bytes)
    }

    private fun readPdfMagicHeadBytes(file: File, maxBytes: Int): ByteArray {
        val probe = ByteArray(4096)
        var filled = 0
        file.inputStream().use { input ->
            while (filled < probe.size) {
                val n = input.read(probe, filled, probe.size - filled)
                if (n <= 0) break
                filled += n
            }
        }
        val magic = "%PDF-".encodeToByteArray()
        var magicIdx = 0
        if (filled >= magic.size) {
            for (i in 0..(filled - magic.size)) {
                var hit = true
                for (j in magic.indices) {
                    if (probe[i + j] != magic[j]) {
                        hit = false
                        break
                    }
                }
                if (hit) {
                    magicIdx = i
                    break
                }
            }
        }
        val len = (filled - magicIdx).coerceAtLeast(0).coerceAtMost(maxBytes)
        return probe.copyOfRange(magicIdx, magicIdx + len)
    }

    private fun parseAuthSession(
        json: JSONObject,
        fallbackEmail: String,
        fallbackName: String = "",
    ): UserSession {
        val token = json.getString("access_token")
        val refreshToken = json.optString("refresh_token")
        val userObj = json.optJSONObject("user")
        val uid = userObj?.optString("id").orEmpty()
            .ifBlank { extractJwtClaim(token, "sub").orEmpty() }
        val email = userObj?.optString("email").orEmpty()
            .ifBlank { extractJwtClaim(token, "email").orEmpty() }
            .ifBlank { fallbackEmail }
        val meta = userObj?.optJSONObject("user_metadata")
        val displayName = meta?.optString("full_name")
            ?.ifBlank { meta.optString("name") }
            ?.ifBlank { meta.optString("display_name") }
            ?.ifBlank { fallbackName }
            ?.ifBlank { email.substringBefore("@") }
            ?: fallbackName.ifBlank { email.substringBefore("@") }
        return UserSession(
            accessToken = token,
            userId = uid,
            email = email,
            displayName = displayName,
            refreshToken = refreshToken,
        )
    }

    private fun parseErrorBody(body: String?, fallback: String): String {
        val trimmed = body?.trim().orEmpty()
        if (trimmed.isEmpty()) return fallback
        return runCatching {
            val j = JSONObject(trimmed)
            j.optNullableString("detail")
                ?: j.optNullableString("error_description")
                ?: j.optNullableString("msg")
                ?: j.optNullableString("message")
                ?: j.optNullableString("error")
                ?: fallback
        }.getOrElse {
            if (!trimmed.startsWith("<")) {
                "$fallback: ${trimmed.take(160)}"
            } else {
                fallback
            }
        }
    }

    private fun isDuplicateBookResponse(statusCode: Int, parsedMessage: String?, rawBody: String?): Boolean {
        if (statusCode == 409) return true
        val combined = "${parsedMessage.orEmpty()}\n${rawBody.orEmpty()}".lowercase(java.util.Locale.ROOT)
        return combined.contains("already exist") ||
            combined.contains("duplicate") ||
            combined.contains("already uploaded") ||
            combined.contains("already in library") ||
            combined.contains("already in database") ||
            combined.contains("same sha") ||
            combined.contains("আগেই") ||
            combined.contains("ইতিমধ্যেই")
    }

    private fun extractBookIdFromJson(rawBody: String?): String? {
        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val j = JSONObject(trimmed)
            fun probe(obj: JSONObject?): String? {
                if (obj == null) return null
                return obj.optNullableString("existing_book_id")
                    ?: obj.optNullableString("existingBookId")
                    ?: obj.optNullableString("book_id")
                    ?: obj.optNullableString("bookId")
                    ?: obj.optJSONObject("existing_book")?.optNullableString("id")
                    ?: obj.optJSONObject("existingBook")?.optNullableString("id")
                    ?: obj.optJSONObject("book")?.optNullableString("id")
                    ?: obj.optNullableString("id")
            }
            probe(j) ?: probe(j.optJSONObject("data"))
        }.getOrNull()
    }

    private fun extractBookFromJson(rawBody: String?): Book? {
        val trimmed = rawBody?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        return runCatching {
            val j = JSONObject(trimmed)
            val candidate = j.optJSONObject("existing_book")
                ?: j.optJSONObject("existingBook")
                ?: j.optJSONObject("book")
                ?: j.optJSONObject("data")?.optJSONObject("book")
                ?: j.takeIf { it.has("id") && it.has("title") }
            candidate?.takeIf { !it.optNullableString("id").isNullOrBlank() && !it.optNullableString("title").isNullOrBlank() }
                ?.let(::parseBook)
        }.getOrNull()
    }

    private fun JSONObject.optNullableString(key: String): String? = optNullableStringInternal(key)
}

private fun JSONObject.optNullableStringInternal(key: String): String? {
    if (isNull(key)) return null
    return optString(key).takeIf { it.isNotBlank() }
}
