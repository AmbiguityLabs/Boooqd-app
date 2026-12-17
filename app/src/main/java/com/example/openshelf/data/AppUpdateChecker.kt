package com.example.openshelf.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.openshelf.ui.viewmodel.AppUpdateInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

object AppUpdateChecker {
    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun buildInstallPermissionIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun openSystemApkInstaller(context: Context, apkFile: File): Boolean {
        if (!apkFile.exists()) return false
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${BuildConfig.APPLICATION_ID}.fileprovider",
                apkFile,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    suspend fun checkForUpdate(http: BoooqdHttpClient): AppUpdateInfo = withContext(Dispatchers.IO) {
        val customFeed = BuildConfig.UPDATE_FEED_URL.trim()
        val url = if (customFeed.isNotEmpty()) {
            customFeed
        } else {
            val repo = BuildConfig.UPDATE_REPO.trim().ifEmpty { "AmbiguityLabs/Boooqd-app" }
            "https://api.github.com/repos/$repo/releases/latest"
        }

        val req = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .get()
            .build()

        val res = http.executeJsonChecked(req, http.apiClient)
        val obj = JSONObject(res.body)

        // Support either custom feed JSON or GitHub Releases API JSON
        if (obj.has("versionCode") || obj.has("latestVersionName")) {
            val remoteCode = obj.optInt("versionCode", 0)
            val remoteName = obj.optString("latestVersionName", obj.optString("versionName", ""))
                .trim()
                .removePrefix("v")
            val apkUrl = obj.optString("apkDownloadUrl", obj.optString("url", "")).trim()
            val notes = obj.optString("releaseNotes", "").takeIf { it.isNotBlank() && it != "null" }
            val published = obj.optString("publishedAt", "").takeIf { it.isNotBlank() && it != "null" }
            val sizeBytes = if (obj.has("apkSizeBytes")) {
                obj.optLong("apkSizeBytes", 0L)
            } else {
                obj.optLong("assetSizeBytes", 0L)
            }
            val pageUrl = obj.optString("releasePageUrl", "").takeIf { it.isNotBlank() && it != "null" }
            val available = isNewerRelease(remoteCode, remoteName) && apkUrl.isNotBlank()
            return@withContext AppUpdateInfo(
                versionCode = remoteCode,
                versionName = remoteName,
                apkDownloadUrl = apkUrl,
                releaseNotes = notes,
                publishedAt = published,
                assetSizeBytes = sizeBytes,
                releasePageUrl = pageUrl,
                isUpdateAvailable = available,
            )
        }

        val tag = obj.optString("tag_name", obj.optString("name", "")).trim().removePrefix("v")
        val bodyNotes = obj.optString("body", "").takeIf { it.isNotBlank() && it != "null" }
        val publishedAt = obj.optString("published_at", "").takeIf { it.isNotBlank() && it != "null" }
        val htmlUrl = obj.optString("html_url", "").takeIf { it.isNotBlank() && it != "null" }

        val assets = obj.optJSONArray("assets")
        var apkUrl = ""
        var apkSize = 0L
        if (assets != null) {
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                val assetName = asset.optString("name", "")
                if (assetName.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = asset.optString("browser_download_url", "").trim()
                    apkSize = asset.optLong("size", 0L)
                    break
                }
            }
        }

        val parsedCode = extractVersionCodeFromTagOrNotes(tag, bodyNotes)
        val available = isNewerRelease(parsedCode, tag) && apkUrl.isNotBlank()
        AppUpdateInfo(
            versionCode = parsedCode,
            versionName = tag,
            apkDownloadUrl = apkUrl,
            releaseNotes = bodyNotes,
            publishedAt = publishedAt,
            assetSizeBytes = apkSize,
            releasePageUrl = htmlUrl,
            isUpdateAvailable = available,
        )
    }

    suspend fun downloadApk(
        context: Context,
        http: BoooqdHttpClient,
        url: String,
        versionName: String,
        onProgress: (progress: Float, downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val safeVer = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        val partFile = File(updatesDir, "boooqd-$safeVer.apk.part")
        val destFile = File(updatesDir, "boooqd-$safeVer.apk")

        if (destFile.exists() && destFile.length() > 500_000L) {
            onProgress(1f, destFile.length(), destFile.length())
            return@withContext destFile
        }

        val req = Request.Builder().url(url).get().build()
        http.executeRaw(req, http.transferClient).use { res ->
            if (!res.isSuccessful) {
                throw AppApiException(res.code, message = "APK download failed (${res.code}).")
            }
            val body = res.body ?: throw AppApiException(500, message = "Empty APK download response.")
            val total = body.contentLength().coerceAtLeast(0L)
            var downloaded = 0L
            var lastTick = 0L
            body.byteStream().use { input ->
                FileOutputStream(partFile).use { out ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        downloaded += n
                        val now = System.currentTimeMillis()
                        if (now - lastTick >= 60L) {
                            lastTick = now
                            val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                            onProgress(frac, downloaded, total)
                        }
                    }
                    out.flush()
                }
            }
            onProgress(1f, downloaded, if (total > 0L) total else downloaded)
        }

        if (destFile.exists()) destFile.delete()
        if (!partFile.renameTo(destFile)) {
            partFile.copyTo(destFile, overwrite = true)
            partFile.delete()
        }
        destFile
    }

    private fun extractVersionCodeFromTagOrNotes(tag: String, notes: String?): Int {
        val codeInNotes = notes?.let {
            Regex("(?:versionCode|build)\\s*[:=]?\\s*(\\d+)", RegexOption.IGNORE_CASE)
                .find(it)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }
        if (codeInNotes != null && codeInNotes > 0) return codeInNotes

        val plusPart = tag.substringAfter('+', "").toIntOrNull()
        if (plusPart != null && plusPart > 0) return plusPart
        return 0
    }

    private fun isNewerRelease(remoteCode: Int, remoteName: String): Boolean {
        if (remoteCode > BuildConfig.VERSION_CODE) return true
        val cleanRemote = remoteName.substringBefore('+').trim()
        val cleanLocal = BuildConfig.VERSION_NAME.substringBefore('+').trim()
        if (cleanRemote.isBlank()) return false
        return compareSemver(cleanRemote, cleanLocal) > 0
    }

    private fun compareSemver(a: String, b: String): Int {
        val pa = a.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val pb = b.split('.').map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }
        val n = maxOf(pa.size, pb.size)
        for (i in 0 until n) {
            val va = pa.getOrElse(i) { 0 }
            val vb = pb.getOrElse(i) { 0 }
            if (va != vb) return va.compareTo(vb)
        }
        return 0
    }
}
