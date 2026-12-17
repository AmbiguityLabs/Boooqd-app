package com.example.openshelf.data

import android.net.Uri
import com.example.openshelf.model.HfAccountInfo
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.QuotaBucket
import com.example.openshelf.model.RemoteAppConfig
import com.example.openshelf.model.UploadCompleteResponse
import com.example.openshelf.model.UploadInitResponse
import com.example.openshelf.model.UploadPlan
import com.example.openshelf.model.UserQuota
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okio.BufferedSink
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.pow

/**
 * Cloudflare Worker REST client matching BookvoidBd `src/api/worker.ts` (PDFGate v5.1.1).
 */
class OpenShelfWorkerClient(
    private val http: BoooqdHttpClient,
    private val cache: BoooqdCache,
) {
    private val baseUrl: String
        get() = OpenShelfConfig.WORKER_BASE_URL.trimEnd('/')

    private fun workerRequest(
        path: String,
        accessToken: String? = null,
        method: String = "GET",
        body: RequestBody? = null,
    ): Request {
        val builder = Request.Builder()
            .url(if (path.startsWith("http")) path else "$baseUrl$path")
            .header("Accept", "application/json")
        if (!accessToken.isNullOrBlank()) {
            builder.header("Authorization", "Bearer $accessToken")
        }
        return when (method.uppercase()) {
            "GET" -> builder.get().build()
            "DELETE" -> builder.delete(body).build()
            "PUT" -> builder.put(body ?: ByteArray(0).toRequestBody()).build()
            else -> builder.post(body ?: BoooqdHttpClient.jsonBody("{}")).build()
        }
    }

    suspend fun getAppConfig(forceRefresh: Boolean = false): RemoteAppConfig {
        if (forceRefresh) cache.invalidate("app_config")
        return cache.cached(
            key = "app_config",
            ttlMs = 5 * 60_000L,
            staleWhileRevalidateMs = 15 * 60_000L,
        ) {
            val req = workerRequest("/app/config")
            val res = http.executeJsonChecked(req, http.apiClient)
            val o = JSONObject(res.body)
            val resumable = o.optJSONObject("resumable")
            val read = o.optJSONObject("read")
            val quotas = o.optJSONObject("quotas")
            RemoteAppConfig(
                ok = o.optBooleanOrFalse("ok", true),
                version = o.optCleanString("version"),
                maxUploadMb = o.optIntNullable("max_upload_mb") ?: 500,
                proxyMaxMb = o.optIntNullable("proxy_max_mb") ?: 95,
                allowAnon = o.optBooleanOrFalse("allow_anon", false),
                edgeCache = o.optBooleanOrFalse("edge_cache", true),
                deviceCacheSec = o.optIntNullable("device_cache_sec") ?: (7 * 24 * 3600),
                turnstileSitekey = o.optCleanString("turnstile_sitekey"),
                googleClientId = o.optNullableString("google_client_id"),
                turnstileDownload = o.optBooleanOrFalse("turnstile_download", false),
                turnstileRead = o.optBooleanOrFalse("turnstile_read", false),
                turnstileUpload = o.optBooleanOrFalse("turnstile_upload", false),
                uploadTtlSec = resumable?.optIntNullable("upload_ttl_sec") ?: (6 * 3600),
                downloadTtlSec = resumable?.optIntNullable("download_ttl_sec") ?: (12 * 3600),
                readStrictRange = read?.optBooleanOrFalse("strict_range", true) ?: true,
                readMaxChunkMb = read?.optDoubleOrZero("max_chunk_mb")?.takeIf { it > 0.0 } ?: 1.0,
                readTicketTtlSec = read?.optIntNullable("ticket_ttl_sec") ?: (2 * 3600),
                quotaDlPerDay = quotas?.optIntNullable("dl_per_day") ?: 30,
                quotaViewPerDay = quotas?.optIntNullable("view_per_day") ?: 100,
                quotaUploadsPerUserDay = quotas?.optIntNullable("uploads_per_user_day") ?: 20,
                quotaMaxPending = quotas?.optIntNullable("max_pending") ?: 10,
            )
        }
    }

    suspend fun getMyQuota(
        userId: String,
        accessToken: String,
        forceRefresh: Boolean = false,
    ): UserQuota {
        val key = cache.userCacheKey(userId, "quota")
        if (forceRefresh) cache.invalidate(key)
        return cache.cached(
            key = key,
            ttlMs = 45_000L,
        ) {
            val req = workerRequest("/me/quota", accessToken = accessToken)
            val res = http.executeJsonChecked(req, http.apiClient)
            val o = JSONObject(res.body)
            val dl = o.optJSONObject("downloads")
            val vw = o.optJSONObject("views")
            val up = o.optJSONObject("uploads")
            val pend = o.optJSONObject("pending")
            UserQuota(
                downloads = QuotaBucket(
                    used = dl?.optIntNullable("used") ?: 0,
                    limit = dl?.optIntNullable("limit") ?: 0,
                ),
                views = QuotaBucket(
                    used = vw?.optIntNullable("used") ?: 0,
                    limit = vw?.optIntNullable("limit") ?: 0,
                ),
                uploads = QuotaBucket(
                    used = up?.optIntNullable("used") ?: 0,
                    limit = up?.optIntNullable("limit") ?: 0,
                ),
                unlimited = o.optBooleanOrFalse("unlimited", false),
                pendingCount = pend?.optIntNullable("count") ?: 0,
                pendingLimit = pend?.optIntNullable("limit") ?: 0,
            )
        }
    }

    suspend fun requestPdfTicket(
        bookId: String,
        scope: String,
        accessToken: String?,
        turnstileToken: String = "",
    ): PdfTicket {
        if (accessToken.isNullOrBlank()) {
            throw AppApiException(statusCode = 401, message = "ডাউনলোড বা পড়ার জন্য প্রথমে লগইন করুন।")
        }
        val payload = JSONObject()
            .put("book_id", bookId)
            .put("scope", scope)
            .put("turnstile", turnstileToken)
        val req = workerRequest(
            path = "/download/ticket",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(payload),
        )
        val res = http.executeJsonChecked(req, http.apiClient)
        val o = JSONObject(res.body)
        val rawUrl = o.optCleanString("url")
        if (rawUrl.isEmpty()) {
            throw AppApiException(statusCode = 500, message = "সার্ভার থেকে ফাইলের লিংক পাওয়া যায়নি।")
        }
        val extractedToken = o.optNullableString("token") ?: extractTicketParam(rawUrl)
        val absoluteUrl = if (rawUrl.startsWith("http")) rawUrl else "$baseUrl${if (rawUrl.startsWith("/")) "" else "/"}$rawUrl"
        cache.invalidate("quota:")
        cache.invalidate("u:")
        return PdfTicket(
            url = absoluteUrl,
            scope = o.optCleanString("scope", scope),
            bookId = o.optCleanString("book_id", bookId),
            sizeBytes = o.optLongOrZero("size_bytes").takeIf { it > 0L },
            sha256 = o.optNullableString("sha256"),
            lastPage = o.optIntNullable("last_page") ?: 1,
            readStrict = o.optBooleanOrFalse("read_strict", false),
            maxChunkBytes = o.optLongOrZero("max_chunk_bytes").takeIf { it > 0L } ?: (1024L * 1024L),
            exp = o.optLongOrZero("exp"),
            token = extractedToken,
            format = o.optCleanString("format", "pdf"),
            mimeType = o.optNullableString("mime_type"),
            extension = o.optNullableString("extension"),
            allowFullRead = o.optBooleanOrFalse("allow_full_read", false),
        )
    }

    suspend fun recordBookEvent(
        bookId: String,
        action: String,
        lastPage: Int? = null,
        accessToken: String? = null,
    ) {
        if (accessToken.isNullOrBlank()) return
        runCatching {
            val payload = JSONObject()
                .put("book_id", bookId)
                .put("action", action)
            if (lastPage != null) {
                payload.put("last_page", lastPage.coerceIn(1, 100_000))
            }
            val req = workerRequest(
                path = "/book/event",
                accessToken = accessToken,
                method = "POST",
                body = BoooqdHttpClient.jsonBody(payload),
            )
            http.executeText(req, http.apiClient)
        }
    }

    suspend fun initUpload(
        name: String,
        sizeBytes: Long,
        sha256: String,
        headBase64: String,
        rightsConfirmed: Boolean,
        categoryId: Int?,
        tagIds: List<Int>,
        isPrivate: Boolean,
        title: String,
        author: String,
        categoryName: String,
        description: String?,
        accessToken: String,
        turnstileToken: String = "",
    ): UploadInitResponse {
        val payload = JSONObject()
            .put("name", name)
            .put("size", sizeBytes)
            .put("sha256", sha256)
            .put("head", headBase64)
            .put("rights_confirmed", rightsConfirmed)
            .put("is_private", isPrivate)
            .put("title", title)
            .put("author", author)
            .put("category", categoryName)
            .put("turnstile", turnstileToken)
        if (categoryId != null) payload.put("category_id", categoryId)
        if (tagIds.isNotEmpty()) payload.put("tag_ids", JSONArray(tagIds))
        if (!description.isNullOrBlank()) payload.put("description", description)

        val req = workerRequest(
            path = "/upload/init",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(payload),
        )
        val res = http.executeJsonChecked(req, http.apiClient)
        val root = JSONObject(res.body)
        val planObj = root.optJSONObject("plan")
            ?: throw AppApiException(statusCode = 500, message = "Upload plan missing from server response.")

        val mode = planObj.optCleanString("mode")
        val plan: UploadPlan = when (mode) {
            "exists" -> UploadPlan.Exists
            "single" -> {
                val headersObj = planObj.optJSONObject("headers")
                val headers = LinkedHashMap<String, String>()
                if (headersObj != null) {
                    val keys = headersObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        headers[k] = headersObj.optString(k, "")
                    }
                }
                UploadPlan.Single(
                    url = planObj.optCleanString("url"),
                    headers = headers,
                    canProxy = planObj.optBooleanOrFalse("canProxy", false),
                    psig = planObj.optNullableString("psig"),
                    pexp = planObj.optLongOrZero("pexp"),
                    proxyMax = planObj.optLongOrZero("proxyMax"),
                )
            }
            "multi" -> {
                val chunkBytes = planObj.optLongOrZero("chunk")
                    .takeIf { it > 0L }
                    ?: planObj.optLongOrZero("chunk_bytes")
                UploadPlan.Multi(
                    chunkBytes = chunkBytes,
                    urls = planObj.optJSONArray("urls")?.toStringList().orEmpty(),
                    canProxy = planObj.optBooleanOrFalse("canProxy", false),
                    psigs = planObj.optJSONArray("psigs")?.toStringList().orEmpty(),
                    pexp = planObj.optLongOrZero("pexp"),
                    proxyMax = planObj.optLongOrZero("proxyMax"),
                )
            }
            else -> throw AppApiException(statusCode = 500, message = "Unsupported upload plan mode: $mode")
        }

        return UploadInitResponse(
            token = root.optCleanString("token"),
            sessionExp = root.optLongOrZero("session_exp"),
            plan = plan,
        )
    }

    fun buildUploadProxyUrl(targetUrl: String, psig: String?, pexp: Long, canProxy: Boolean): String? {
        if (!canProxy || psig.isNullOrBlank() || pexp <= 0L) return null
        val encTarget = URLEncoder.encode(targetUrl, "UTF-8")
        val encSig = URLEncoder.encode(psig, "UTF-8")
        return "$baseUrl/upload/part?u=$encTarget&s=$encSig&e=$pexp"
    }

    suspend fun uploadPartWithRetry(
        partIndex: Int,
        data: ByteArray,
        offset: Int,
        length: Int,
        directUrl: String,
        proxyUrl: String?,
        preferProxy: AtomicBoolean,
        forwardHeaders: Map<String, String> = emptyMap(),
        maxRetries: Int = 4,
        onPartProgress: (Long) -> Unit,
    ): String {
        var lastError: Throwable? = null
        for (attempt in 0..maxRetries) {
            if (attempt > 0) {
                val backoffMs = (500.0 * 2.0.pow((attempt - 1).toDouble())).toLong() + (0..220).random()
                delay(backoffMs)
            }

            val useProxy = proxyUrl != null && preferProxy.get()
            val url = if (useProxy && proxyUrl != null) proxyUrl else directUrl
            try {
                return executeSinglePut(
                    url = url,
                    data = data,
                    offset = offset,
                    length = length,
                    headers = if (useProxy) emptyMap() else forwardHeaders,
                    forwardHeadersJson = if (useProxy && forwardHeaders.isNotEmpty()) {
                        JSONObject(forwardHeaders).toString()
                    } else {
                        null
                    },
                    onPartProgress = onPartProgress,
                )
            } catch (err: Throwable) {
                val status = (err as? AppApiException)?.statusCode ?: 0
                if (status == 410) {
                    throw AppApiException(410, detail = null, message = "আপলোড সেশনের মেয়াদ শেষ হয়ে গেছে। নতুন করে আপলোড শুরু করুন।")
                }
                if (!useProxy && proxyUrl != null && (err is IOException || status == 0 || status == 403)) {
                    preferProxy.set(true)
                    onPartProgress(0L)
                    try {
                        return executeSinglePut(
                            url = proxyUrl,
                            data = data,
                            offset = offset,
                            length = length,
                            headers = emptyMap(),
                            forwardHeadersJson = if (forwardHeaders.isNotEmpty()) JSONObject(forwardHeaders).toString() else null,
                            onPartProgress = onPartProgress,
                        )
                    } catch (proxyErr: Throwable) {
                        lastError = proxyErr
                        continue
                    }
                }
                lastError = err
            }
        }
        throw lastError ?: AppApiException(502, message = "পার্ট ${partIndex + 1} আপলোড ব্যর্থ হয়েছে।")
    }

    private suspend fun executeSinglePut(
        url: String,
        data: ByteArray,
        offset: Int,
        length: Int,
        headers: Map<String, String>,
        forwardHeadersJson: String?,
        onPartProgress: (Long) -> Unit,
    ): String {
        val body = ProgressByteArrayRequestBody(data, offset, length, onPartProgress)
        val reqBuilder = Request.Builder().url(url).put(body)
        headers.forEach { (k, v) ->
            if (!k.equals("content-length", ignoreCase = true) && !k.equals("host", ignoreCase = true)) {
                reqBuilder.header(k, v)
            }
        }
        if (!forwardHeadersJson.isNullOrBlank()) {
            reqBuilder.header("X-Forward-Headers", forwardHeadersJson)
        }
        val res = http.executeText(reqBuilder.build(), http.transferClient)
        if (res.statusCode !in 200..299) {
            throw http.parseApiException(res.statusCode, res.body)
        }
        onPartProgress(length.toLong())
        var etag = res.headers["etag"].orEmpty()
        if (etag.isBlank() && res.body.isNotBlank()) {
            etag = runCatching { JSONObject(res.body).optCleanString("etag") }.getOrDefault("")
        }
        return normalizeEtag(etag)
    }

    suspend fun completeUpload(
        token: String,
        etags: List<String>,
        accessToken: String?,
    ): UploadCompleteResponse {
        val payload = JSONObject()
            .put("token", token)
            .put("etags", JSONArray(etags))
        val req = workerRequest(
            path = "/upload/complete",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(payload),
        )
        val res = http.executeJsonChecked(req, http.apiClient)
        val o = JSONObject(res.body)
        cache.invalidateCatalogCaches()
        cache.invalidate("quota:")
        cache.emitBooksChanged()
        return UploadCompleteResponse(
            ok = o.optBooleanOrFalse("ok", true),
            bookId = o.optCleanString("book_id"),
            status = o.optCleanString("status", "pending"),
            isPrivate = o.optBooleanOrFalse("is_private", false),
            repo = o.optCleanString("repo"),
            path = o.optCleanString("path"),
            size = o.optLongOrZero("size"),
            sha256 = o.optCleanString("sha256"),
            name = o.optCleanString("name"),
            url = o.optCleanString("url"),
        )
    }

    suspend fun uploadBookCover(
        accessToken: String,
        bookId: String,
        coverBytes: ByteArray,
        mimeType: String = "image/jpeg",
    ): String {
        val ext = if (mimeType.contains("webp", ignoreCase = true)) "webp" else "jpg"
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("book_id", bookId)
            .addFormDataPart(
                "file",
                "cover.$ext",
                coverBytes.toRequestBody(mimeType.toMediaType()),
            )
            .build()
        val req = workerRequest(
            path = "/cover/upload",
            accessToken = accessToken,
            method = "POST",
            body = body,
        )
        val res = http.executeJsonChecked(req, http.transferClient)
        val o = JSONObject(res.body)
        val rawUrl = o.optCleanString("cover_url")
        if (rawUrl.isEmpty()) {
            throw AppApiException(500, message = "কভার আপলোড সম্পন্ন হয়নি।")
        }
        cache.invalidate("book:$bookId")
        cache.invalidate("uploader:")
        cache.invalidate("authors:")
        cache.invalidate("collections:")
        cache.emitBooksChanged()
        return OpenShelfConfig.normalizeWorkerCoverUrl(rawUrl) ?: rawUrl
    }

    suspend fun deleteBookCover(accessToken: String, bookId: String) {
        val req = workerRequest(
            path = "/cover/delete",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(JSONObject().put("book_id", bookId)),
        )
        http.executeJsonChecked(req, http.apiClient)
        cache.invalidate("book:$bookId")
        cache.invalidate("uploader:")
        cache.invalidate("authors:")
        cache.invalidate("collections:")
        cache.emitBooksChanged()
    }

    suspend fun setBookVisibility(
        accessToken: String,
        bookId: String,
        isPrivate: Boolean,
    ): Boolean {
        val req = workerRequest(
            path = "/book/visibility",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(
                JSONObject()
                    .put("book_id", bookId)
                    .put("is_private", isPrivate),
            ),
        )
        val res = http.executeJsonChecked(req, http.apiClient)
        val actual = JSONObject(res.body).optBooleanOrFalse("is_private", isPrivate)
        cache.invalidate("book:$bookId")
        cache.invalidate("uploader:")
        cache.emitBooksChanged()
        return actual
    }

    suspend fun deleteOwnBook(accessToken: String, bookId: String) {
        val req = workerRequest(
            path = "/book/delete",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(JSONObject().put("book_id", bookId)),
        )
        http.executeJsonChecked(req, http.apiClient)
        cache.invalidate("book:$bookId")
        cache.invalidate("uploader:")
        cache.invalidate("quota:")
        cache.emitBooksChanged()
    }

    suspend fun adminApproveBook(accessToken: String, bookId: String) {
        val req = workerRequest(
            path = "/admin/approve",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(JSONObject().put("book_id", bookId)),
        )
        http.executeJsonChecked(req, http.apiClient)
        cache.invalidate("book:$bookId")
        cache.invalidate("admin:")
        cache.emitBooksChanged()
    }

    suspend fun adminRejectBook(accessToken: String, bookId: String, reason: String) {
        val req = workerRequest(
            path = "/admin/reject",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(
                JSONObject()
                    .put("book_id", bookId)
                    .put("reason", reason),
            ),
        )
        http.executeJsonChecked(req, http.apiClient)
        cache.invalidate("book:$bookId")
        cache.invalidate("admin:")
        cache.emitBooksChanged()
    }

    suspend fun adminDeleteBook(accessToken: String, bookId: String) {
        val req = workerRequest(
            path = "/admin/delete",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(JSONObject().put("book_id", bookId)),
        )
        http.executeJsonChecked(req, http.apiClient)
        cache.invalidate("book:$bookId")
        cache.invalidate("admin:")
        cache.emitBooksChanged()
    }

    suspend fun listHfAccounts(accessToken: String): List<HfAccountInfo> {
        val req = workerRequest(path = "/admin/hf-accounts", accessToken = accessToken)
        val res = http.executeJsonChecked(req, http.apiClient)
        val arr = JSONObject(res.body).optJSONArray("accounts") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val repo = o.optCleanString("repo")
            if (repo.isEmpty()) return@mapNotNull null
            HfAccountInfo(
                label = o.optCleanString("label", repo),
                repo = repo,
                isActive = o.optBooleanOrFalse("active", true),
                createdAt = o.optCleanString("created_at"),
            )
        }
    }

    suspend fun saveHfAccount(
        accessToken: String,
        repo: String,
        token: String? = null,
        label: String? = null,
        capacityGb: Double? = null,
        usedGb: Double? = null,
        active: Boolean? = null,
    ) {
        val payload = JSONObject().put("repo", repo.trim())
        if (!token.isNullOrBlank()) payload.put("token", token.trim())
        if (!label.isNullOrBlank()) payload.put("label", label.trim())
        if (capacityGb != null) payload.put("capacity_gb", capacityGb)
        if (usedGb != null) payload.put("used_gb", usedGb)
        if (active != null) payload.put("active", active)

        val req = workerRequest(
            path = "/admin/hf-account",
            accessToken = accessToken,
            method = "POST",
            body = BoooqdHttpClient.jsonBody(payload),
        )
        http.executeJsonChecked(req, http.apiClient)
    }

    private fun extractTicketParam(url: String): String? = runCatching {
        Uri.parse(url).getQueryParameter("t")?.takeIf { it.isNotBlank() }
    }.getOrNull()

    private fun normalizeEtag(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        return if (trimmed.startsWith("\"") && trimmed.endsWith("\"")) trimmed else "\"${trimmed.trim('"')}\""
    }

    private class ProgressByteArrayRequestBody(
        private val bytes: ByteArray,
        private val offset: Int,
        private val length: Int,
        private val onProgress: (Long) -> Unit,
    ) : RequestBody() {
        override fun contentType() = BoooqdHttpClient.OCTET_MEDIA_TYPE
        override fun contentLength(): Long = length.toLong()

        override fun writeTo(sink: BufferedSink) {
            var written = 0
            val step = 32 * 1024
            while (written < length) {
                val count = minOf(step, length - written)
                sink.write(bytes, offset + written, count)
                written += count
                onProgress(written.toLong())
            }
        }
    }
}
