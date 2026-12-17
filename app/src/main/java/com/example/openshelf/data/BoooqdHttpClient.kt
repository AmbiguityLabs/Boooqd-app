package com.example.openshelf.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class HttpTextResponse(
    val statusCode: Int,
    val body: String,
    val headers: Map<String, String>,
)

/**
 * Shared OkHttp pool + typed error extractor for Supabase PostgREST, Auth, and Cloudflare Worker.
 */
class BoooqdHttpClient(context: Context) {
    private val appContext = context.applicationContext
    private val connectionPool = ConnectionPool(8, 2, TimeUnit.MINUTES)

    val apiClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(connectionPool)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .writeTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    val transferClient: OkHttpClient = OkHttpClient.Builder()
        .connectionPool(connectionPool)
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    suspend fun executeText(
        request: Request,
        client: OkHttpClient = apiClient,
    ): HttpTextResponse = withContext(Dispatchers.IO) {
        val response = awaitResponse(client.newCall(request))
        response.use { res ->
            val text = res.body?.string().orEmpty()
            val hdrMap = LinkedHashMap<String, String>()
            for (name in res.headers.names()) {
                hdrMap[name.lowercase()] = res.headers[name].orEmpty()
            }
            HttpTextResponse(
                statusCode = res.code,
                body = text,
                headers = hdrMap,
            )
        }
    }

    suspend fun executeRaw(
        request: Request,
        client: OkHttpClient = transferClient,
    ): Response = withContext(Dispatchers.IO) {
        awaitResponse(client.newCall(request))
    }

    suspend fun executeJsonChecked(
        request: Request,
        client: OkHttpClient = apiClient,
    ): HttpTextResponse {
        val res = executeText(request, client)
        if (res.statusCode !in 200..299) {
            throw parseApiException(res.statusCode, res.body)
        }
        return res
    }

    fun parseApiException(statusCode: Int, rawBody: String): AppApiException {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) {
            return AppApiException(statusCode = statusCode, detail = null, message = "HTTP $statusCode")
        }
        return runCatching {
            val obj = JSONObject(trimmed)
            val code = obj.optNullableString("code") ?: obj.optNullableString("error_code")
            val detail = obj.optNullableString("detail")
                ?: obj.optNullableString("error_description")
                ?: obj.optNullableString("msg")
                ?: obj.optNullableString("message")
                ?: obj.optNullableString("error")
            val message = obj.optNullableString("message") ?: detail ?: "HTTP $statusCode"
            AppApiException(
                statusCode = statusCode,
                code = code,
                detail = detail,
                message = message,
            )
        }.getOrElse {
            AppApiException(
                statusCode = statusCode,
                detail = trimmed.take(240),
                message = trimmed.take(240),
            )
        }
    }

    private suspend fun awaitResponse(call: Call): Response =
        suspendCancellableCoroutine { cont ->
            cont.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (cont.isActive) cont.resumeWithException(e)
                }

                override fun onResponse(call: Call, response: Response) {
                    if (cont.isActive) cont.resume(response) else response.close()
                }
            })
        }

    companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        val OCTET_MEDIA_TYPE = "application/octet-stream".toMediaType()

        fun jsonBody(json: String) = json.toRequestBody(JSON_MEDIA_TYPE)
        fun jsonBody(obj: JSONObject) = obj.toString().toRequestBody(JSON_MEDIA_TYPE)
    }
}

fun JSONObject.optNullableString(key: String): String? {
    if (!has(key) || isNull(key)) return null
    val v = optString(key, "").trim()
    return v.takeIf { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
}

fun JSONObject.optCleanString(key: String, default: String = ""): String =
    optNullableString(key) ?: default

fun JSONObject.optIntNullable(key: String): Int? {
    if (!has(key) || isNull(key)) return null
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toInt()
        is String -> raw.trim().toIntOrNull()
        else -> null
    }
}

fun JSONObject.optLongOrZero(key: String): Long {
    if (!has(key) || isNull(key)) return 0L
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toLong()
        is String -> raw.trim().toLongOrNull() ?: 0L
        else -> 0L
    }
}

fun JSONObject.optDoubleOrZero(key: String): Double {
    if (!has(key) || isNull(key)) return 0.0
    val raw = opt(key)
    return when (raw) {
        is Number -> raw.toDouble()
        is String -> raw.trim().toDoubleOrNull() ?: 0.0
        else -> 0.0
    }
}

fun JSONObject.optBooleanOrFalse(key: String, default: Boolean = false): Boolean {
    if (!has(key) || isNull(key)) return default
    val raw = opt(key)
    return when (raw) {
        is Boolean -> raw
        is Number -> raw.toInt() != 0
        is String -> raw.trim().equals("true", ignoreCase = true) || raw.trim() == "1"
        else -> default
    }
}

fun JSONArray.toStringList(): List<String> {
    if (length() == 0) return emptyList()
    val out = ArrayList<String>(length())
    for (i in 0 until length()) {
        val v = optString(i, "").trim()
        if (v.isNotEmpty() && !v.equals("null", ignoreCase = true)) {
            out.add(v)
        }
    }
    return out
}
