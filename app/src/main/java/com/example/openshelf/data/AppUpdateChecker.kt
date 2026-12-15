package com.example.openshelf.data

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val latestVersionName: String,
    val latestVersionCode: Int,
    val apkDownloadUrl: String,
    val releasePageUrl: String,
    val isUpdateAvailable: Boolean,
    val certMatches: Boolean,
    val expectedCertSha256: String,
)

object AppUpdateChecker {
    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val versionCodeRegex = Regex("""VERSION_CODE:(\d+)""")
    private val certShaRegex = Regex("""CERT_SHA256:([A-Fa-f0-9:]+)""")

    fun isConfigured(): Boolean = BuildConfig.UPDATE_REPO.isNotBlank()

    fun installedSigningSha256(context: Context): String? {
        return runCatching {
            val pm = context.packageManager
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(
                    context.packageName,
                    PackageManager.GET_SIGNATURES,
                ).signatures
            }
            val firstCert = signatures?.firstOrNull() ?: return null
            val digest = MessageDigest.getInstance("SHA-256").digest(firstCert.toByteArray())
            digest.joinToString(":") { b -> "%02X".format(b) }
        }.getOrNull()
    }

    suspend fun checkLatestRelease(context: Context): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val repo = BuildConfig.UPDATE_REPO.trim()
            check(repo.isNotBlank()) { "Update repository is not configured for this build." }

            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "boooqd-android/${BuildConfig.VERSION_NAME}")
                .build()

            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Release lookup failed (HTTP ${resp.code})")
                }
                val payload = resp.body?.string().orEmpty()
                val json = JSONObject(payload)
                val tagName = json.optString("tag_name").ifBlank { "1.0" }
                val cleanVersionName = tagName.removePrefix("v")
                val releasePageUrl = json.optString("html_url")
                val body = json.optString("body")

                val parsedVc = versionCodeRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: cleanVersionName.substringAfterLast('.').toIntOrNull()
                    ?: BuildConfig.VERSION_CODE
                val expectedSha = certShaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()

                val assets = json.optJSONArray("assets")
                var apkUrl = ""
                if (assets != null) {
                    var fallbackApk = ""
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val name = asset.optString("name")
                        val downloadUrl = asset.optString("browser_download_url")
                        if (name.equals("app-release.apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                            apkUrl = downloadUrl
                            break
                        }
                        if (fallbackApk.isBlank() && name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                            fallbackApk = downloadUrl
                        }
                    }
                    if (apkUrl.isBlank()) apkUrl = fallbackApk
                }

                val installedSha = installedSigningSha256(context)
                val certMatches = if (expectedSha.isNotBlank() && !installedSha.isNullOrBlank()) {
                    expectedSha.equals(installedSha, ignoreCase = true)
                } else {
                    true
                }

                AppUpdateInfo(
                    latestVersionName = cleanVersionName,
                    latestVersionCode = parsedVc,
                    apkDownloadUrl = apkUrl.ifBlank { releasePageUrl },
                    releasePageUrl = releasePageUrl,
                    isUpdateAvailable = parsedVc > BuildConfig.VERSION_CODE,
                    certMatches = certMatches,
                    expectedCertSha256 = expectedSha,
                )
            }
        }
    }
}
