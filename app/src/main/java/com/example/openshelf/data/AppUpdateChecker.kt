package com.example.openshelf.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

@Immutable
data class AppUpdateInfo(
    val latestVersionName: String,
    val latestVersionCode: Int,
    val apkDownloadUrl: String,
    val releasePageUrl: String,
    val isUpdateAvailable: Boolean,
    val certMatches: Boolean,
    val expectedCertSha256: String,
    val releaseName: String = "",
    val releaseNotes: String = "",
    val publishedAt: String = "",
    val apkSha256: String = "",
    val apkSizeBytes: Long = 0L,
    val hasDirectApkAsset: Boolean = false,
)

object AppUpdateChecker {
    private val httpClient by lazy {
        OpenShelfApiClient.sharedHttpClient()
            .newBuilder()
            .cache(null)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false)
            .build()
    }

    private val downloadHttpClient by lazy {
        OpenShelfApiClient.sharedHttpClient()
            .newBuilder()
            .cache(null)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(false)
            .build()
    }

    private val versionCodeRegex = Regex("""(?:VERSION_CODE\s*[:=]\s*|"versionCode"\s*:\s*)(\d+)""")
    private val tagBuildNumRegex = Regex("""(?:build|vc|r)[_-]?(\d+)$""", RegexOption.IGNORE_CASE)
    private val certShaRegex = Regex("""CERT_SHA256:([A-Fa-f0-9:]+)""")
    private val apkShaRegex = Regex("""APK_SHA256:([A-Fa-f0-9]{64})""")
    private val htmlCommentRegex = Regex("""<!--.*?-->""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val safeFileCharsRegex = Regex("""[^A-Za-z0-9._-]""")
    private val HEX_LOWER = "0123456789abcdef".toCharArray()
    private val HEX_UPPER = "0123456789ABCDEF".toCharArray()

    private fun bytesToHexLower(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            out[i * 2] = HEX_LOWER[v ushr 4]
            out[i * 2 + 1] = HEX_LOWER[v and 0x0F]
        }
        return String(out)
    }

    private fun bytesToColonHexUpper(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val out = CharArray(bytes.size * 3 - 1)
        var pos = 0
        for (i in bytes.indices) {
            if (i > 0) out[pos++] = ':'
            val v = bytes[i].toInt() and 0xFF
            out[pos++] = HEX_UPPER[v ushr 4]
            out[pos++] = HEX_UPPER[v and 0x0F]
        }
        return String(out)
    }

    fun isConfigured(): Boolean =
        BuildConfig.UPDATE_REPO.isNotBlank() ||
            BuildConfig.UPDATE_FEED_URL.isNotBlank() ||
            OpenShelfConfig.WORKER_BASE_URL.isNotBlank()

    fun compareSemVer(remoteVersion: String, localVersion: String): Int {
        fun splitParts(raw: String): Pair<List<Int>, String> {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            val mainAndMeta = cleaned.substringBefore('+')
            val numericPart = mainAndMeta.substringBefore('-')
            val preRelease = if ('-' in mainAndMeta) mainAndMeta.substringAfter('-') else ""
            val segments = numericPart.split('.').map { seg ->
                seg.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
            }
            return segments to preRelease.lowercase()
        }

        val (remoteNums, remotePre) = splitParts(remoteVersion)
        val (localNums, localPre) = splitParts(localVersion)
        val maxLen = maxOf(remoteNums.size, localNums.size)
        for (i in 0 until maxLen) {
            val r = remoteNums.getOrElse(i) { 0 }
            val l = localNums.getOrElse(i) { 0 }
            if (r != l) return r.compareTo(l)
        }
        return when {
            remotePre.isEmpty() && localPre.isNotEmpty() -> 1
            remotePre.isNotEmpty() && localPre.isEmpty() -> -1
            else -> remotePre.compareTo(localPre)
        }
    }

    fun isReleaseNewer(
        installedVersionCode: Int,
        installedVersionName: String,
        remoteVersionCode: Int,
        remoteVersionName: String,
    ): Boolean {
        if (remoteVersionCode > 0 && installedVersionCode > 0 && remoteVersionCode != installedVersionCode) {
            return remoteVersionCode > installedVersionCode
        }
        return compareSemVer(remoteVersionName, installedVersionName) > 0
    }

    private fun extractFallbackVersionCode(rawVersion: String): Int {
        return rawVersion.substringAfterLast('.').toIntOrNull()
            ?: tagBuildNumRegex.find(rawVersion)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: 0
    }

    private fun resolveRelativeUrl(rawUrl: String, baseFeedUrl: String): String {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return ""
        if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
            return trimmed
        }
        if (baseFeedUrl.isBlank()) return trimmed
        return runCatching {
            val base = java.net.URI(baseFeedUrl)
            base.resolve(trimmed).toString()
        }.getOrDefault(trimmed)
    }

    internal fun isLikelyDirectApkUrl(url: String): Boolean {
        val lower = url.trim().lowercase()
        if (lower.isBlank()) return false
        return lower.endsWith(".apk") ||
            lower.contains(".apk?") ||
            lower.contains("/app/latest.apk") ||
            lower.contains("/app/apk") ||
            lower.contains("/download")
    }

    internal fun compareReleaseInfos(a: AppUpdateInfo, b: AppUpdateInfo): Int {
        if (a.latestVersionCode > 0 && b.latestVersionCode > 0 && a.latestVersionCode != b.latestVersionCode) {
            return a.latestVersionCode.compareTo(b.latestVersionCode)
        }
        val semCmp = compareSemVer(a.latestVersionName, b.latestVersionName)
        if (semCmp != 0) return semCmp
        if (a.latestVersionCode != b.latestVersionCode) {
            return a.latestVersionCode.compareTo(b.latestVersionCode)
        }
        val pubCmp = a.publishedAt.compareTo(b.publishedAt)
        if (pubCmp != 0) return pubCmp
        return a.hasDirectApkAsset.compareTo(b.hasDirectApkAsset)
    }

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
            bytesToColonHexUpper(digest)
        }.getOrNull()
    }

    internal fun apkArchiveSigningSha256(context: Context, apkFile: File): String? {
        return runCatching {
            val pm = context.packageManager
            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageManager.GET_SIGNING_CERTIFICATES
            } else {
                @Suppress("DEPRECATION")
                PackageManager.GET_SIGNATURES
            }
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.PackageInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(apkFile.absolutePath, flags)
            } ?: return null
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signingInfo = info.signingInfo ?: return null
                if (signingInfo.hasMultipleSigners()) {
                    signingInfo.apkContentsSigners
                } else {
                    signingInfo.signingCertificateHistory
                }
            } else {
                @Suppress("DEPRECATION")
                info.signatures
            }
            val firstCert = signatures?.firstOrNull() ?: return null
            val digest = MessageDigest.getInstance("SHA-256").digest(firstCert.toByteArray())
            bytesToColonHexUpper(digest)
        }.getOrNull()
    }

    internal data class ParsedReleaseCandidate(
        val info: AppUpdateInfo,
        val isPrerelease: Boolean,
        val versionJsonUrl: String,
    )

    internal fun parseCustomFeedPayload(
        payload: String,
        installedVersionCode: Int,
        installedVersionName: String,
        installedCertSha256: String?,
        sourceUrl: String = "",
    ): AppUpdateInfo? {
        val obj = JsonLite.parseObject(payload) ?: return null

        val rawVersionName = obj.str("versionName")
            .ifBlank { obj.str("tagName") }
            .ifBlank { obj.str("version") }
            .trim()
            .removePrefix("v")
            .removePrefix("V")
        if (rawVersionName.isBlank()) return null

        val remoteVc = obj.int("versionCode", 0).takeIf { it > 0 }
            ?: extractFallbackVersionCode(rawVersionName)
        val rawApkUrl = obj.str("apkDownloadUrl")
            .ifBlank { obj.str("apkUrl") }
            .trim()
        val apkUrl = resolveRelativeUrl(rawApkUrl, sourceUrl)
        val pageUrl = resolveRelativeUrl(obj.str("releasePageUrl").trim(), sourceUrl)
        val expectedCertSha = obj.str("certSha256").trim()
        val apkSha256 = obj.str("apkSha256").trim()
        val apkSizeBytes = obj.long("apkSizeBytes", 0L).coerceAtLeast(0L)
        val releaseName = obj.str("releaseName").ifBlank { "boooqd v$rawVersionName" }
        val releaseNotes = obj.str("releaseNotes").trim()
        val publishedAt = obj.str("publishedAt").trim()

        val certMatches = if (expectedCertSha.isNotBlank() && !installedCertSha256.isNullOrBlank()) {
            expectedCertSha.equals(installedCertSha256, ignoreCase = true)
        } else {
            true
        }
        val hasDirectApk = apkUrl.isNotBlank() && (
            isLikelyDirectApkUrl(apkUrl) || apkUrl != pageUrl
            )
        val isUpdate = isReleaseNewer(
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            remoteVersionCode = remoteVc,
            remoteVersionName = rawVersionName,
        )

        return AppUpdateInfo(
            latestVersionName = rawVersionName,
            latestVersionCode = remoteVc,
            apkDownloadUrl = apkUrl.ifBlank { pageUrl },
            releasePageUrl = pageUrl,
            isUpdateAvailable = isUpdate,
            certMatches = certMatches,
            expectedCertSha256 = expectedCertSha,
            releaseName = releaseName,
            releaseNotes = releaseNotes,
            publishedAt = publishedAt,
            apkSha256 = apkSha256,
            apkSizeBytes = apkSizeBytes,
            hasDirectApkAsset = hasDirectApk,
        )
    }

    private fun parseGitHubReleaseMap(
        obj: Map<String, Any?>,
        installedVersionCode: Int,
        installedVersionName: String,
        installedCertSha256: String?,
    ): ParsedReleaseCandidate? {
        if (obj.bool("draft", false)) return null
        val isPrerelease = obj.bool("prerelease", false)

        val tagName = obj.str("tag_name").ifBlank { return null }
        val cleanVersionName = tagName.trim().removePrefix("v").removePrefix("V")
        val releaseName = obj.str("name").ifBlank { "boooqd v$cleanVersionName" }
        val releasePageUrl = obj.str("html_url")
        val publishedAt = obj.str("published_at")
        val body = obj.str("body")

        val parsedVc = versionCodeRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            ?: extractFallbackVersionCode(cleanVersionName)
        val expectedSha = certShaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()
        val parsedApkSha = apkShaRegex.find(body)?.groupValues?.getOrNull(1).orEmpty()

        val cleanedNotes = htmlCommentRegex.replace(body, "")
            .lines()
            .map { it.trim() }
            .filter { line ->
                line.isNotBlank() &&
                    !line.startsWith("- **Signing SHA-1:**", ignoreCase = true) &&
                    !line.startsWith("- **APK SHA-256:**", ignoreCase = true) &&
                    !line.startsWith("- **Version:**", ignoreCase = true) &&
                    !line.startsWith("In-place update-safe Android release", ignoreCase = true)
            }
            .take(8)
            .joinToString("\n")

        val assets = obj.objList("assets")
        var apkUrl = ""
        var apkSizeBytes = 0L
        var versionJsonUrl = ""
        var fallbackApkUrl = ""
        var fallbackApkSize = 0L
        for (asset in assets) {
            val name = asset.str("name")
            val downloadUrl = asset.str("browser_download_url")
            val size = asset.long("size", 0L).coerceAtLeast(0L)
            if (name.equals("version.json", ignoreCase = true) && downloadUrl.isNotBlank()) {
                versionJsonUrl = downloadUrl
            }
            if (name.equals("app-release.apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                apkUrl = downloadUrl
                apkSizeBytes = size
            } else if (
                fallbackApkUrl.isBlank() &&
                name.endsWith(".apk", ignoreCase = true) &&
                downloadUrl.isNotBlank()
            ) {
                fallbackApkUrl = downloadUrl
                fallbackApkSize = size
            }
        }
        if (apkUrl.isBlank() && fallbackApkUrl.isNotBlank()) {
            apkUrl = fallbackApkUrl
            apkSizeBytes = fallbackApkSize
        }

        val certMatches = if (expectedSha.isNotBlank() && !installedCertSha256.isNullOrBlank()) {
            expectedSha.equals(installedCertSha256, ignoreCase = true)
        } else {
            true
        }

        val isUpdate = isReleaseNewer(
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            remoteVersionCode = parsedVc,
            remoteVersionName = cleanVersionName,
        )

        return ParsedReleaseCandidate(
            info = AppUpdateInfo(
                latestVersionName = cleanVersionName,
                latestVersionCode = parsedVc,
                apkDownloadUrl = apkUrl.ifBlank { releasePageUrl },
                releasePageUrl = releasePageUrl,
                isUpdateAvailable = isUpdate,
                certMatches = certMatches,
                expectedCertSha256 = expectedSha,
                releaseName = releaseName,
                releaseNotes = cleanedNotes,
                publishedAt = publishedAt,
                apkSha256 = parsedApkSha,
                apkSizeBytes = apkSizeBytes,
                hasDirectApkAsset = apkUrl.isNotBlank(),
            ),
            isPrerelease = isPrerelease,
            versionJsonUrl = versionJsonUrl,
        )
    }

    internal fun selectBestGitHubRelease(
        payload: String,
        installedVersionCode: Int,
        installedVersionName: String,
        installedCertSha256: String?,
    ): ParsedReleaseCandidate? {
        val candidates = when (val parsed = JsonLite.parse(payload)) {
            is List<*> -> parsed.mapNotNull { item ->
                @Suppress("UNCHECKED_CAST")
                (item as? Map<String, Any?>)?.let {
                    parseGitHubReleaseMap(it, installedVersionCode, installedVersionName, installedCertSha256)
                }
            }
            is Map<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                listOfNotNull(
                    parseGitHubReleaseMap(
                        parsed as Map<String, Any?>,
                        installedVersionCode,
                        installedVersionName,
                        installedCertSha256,
                    ),
                )
            }
            else -> emptyList()
        }

        if (candidates.isEmpty()) return null

        val stableWithApk = candidates.filter { !it.isPrerelease && it.info.hasDirectApkAsset }
        val anyWithApk = candidates.filter { it.info.hasDirectApkAsset }
        val stableAny = candidates.filter { !it.isPrerelease }
        val pool = when {
            stableWithApk.isNotEmpty() -> stableWithApk
            anyWithApk.isNotEmpty() -> anyWithApk
            stableAny.isNotEmpty() -> stableAny
            else -> candidates
        }

        return pool.maxWithOrNull { a, b -> compareReleaseInfos(a.info, b.info) }
    }

    private fun fetchNoCacheString(url: String, acceptHeader: String): Pair<Int, String?> {
        val request = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, max-age=0")
            .header("Pragma", "no-cache")
            .header("Accept", acceptHeader)
            .header("User-Agent", "boooqd-android/${BuildConfig.VERSION_NAME}")
            .build()
        return httpClient.newCall(request).execute().use { resp ->
            resp.code to (if (resp.isSuccessful) resp.body?.string() else null)
        }
    }

    private fun mergeCandidateWithVersionJson(
        candidate: ParsedReleaseCandidate,
        installedVersionCode: Int,
        installedVersionName: String,
        installedCertSha256: String?,
    ): AppUpdateInfo {
        var info = candidate.info
        if (candidate.versionJsonUrl.isBlank()) return info

        val (_, vjBody) = runCatching {
            fetchNoCacheString(candidate.versionJsonUrl, "application/json")
        }.getOrDefault(0 to null)
        if (vjBody.isNullOrBlank()) return info

        val vjInfo = parseCustomFeedPayload(
            payload = vjBody,
            installedVersionCode = installedVersionCode,
            installedVersionName = installedVersionName,
            installedCertSha256 = installedCertSha256,
            sourceUrl = candidate.versionJsonUrl,
        ) ?: return info

        val resolvedVc = maxOf(info.latestVersionCode, vjInfo.latestVersionCode)
        val resolvedVersionName = vjInfo.latestVersionName.ifBlank { info.latestVersionName }
        val resolvedCert = info.expectedCertSha256.ifBlank { vjInfo.expectedCertSha256 }
        val certMatches = if (resolvedCert.isNotBlank() && !installedCertSha256.isNullOrBlank()) {
            resolvedCert.equals(installedCertSha256, ignoreCase = true)
        } else {
            info.certMatches
        }
        val resolvedApkUrl = info.apkDownloadUrl.takeIf { info.hasDirectApkAsset && it.isNotBlank() }
            ?: vjInfo.apkDownloadUrl.ifBlank { info.apkDownloadUrl }
        val resolvedHasDirectApk = info.hasDirectApkAsset || vjInfo.hasDirectApkAsset

        return info.copy(
            latestVersionName = resolvedVersionName,
            latestVersionCode = resolvedVc,
            apkDownloadUrl = resolvedApkUrl,
            apkSha256 = info.apkSha256.ifBlank { vjInfo.apkSha256 },
            apkSizeBytes = if (info.apkSizeBytes > 0L) info.apkSizeBytes else vjInfo.apkSizeBytes,
            expectedCertSha256 = resolvedCert,
            certMatches = certMatches,
            releaseNotes = info.releaseNotes.ifBlank { vjInfo.releaseNotes },
            publishedAt = info.publishedAt.ifBlank { vjInfo.publishedAt },
            hasDirectApkAsset = resolvedHasDirectApk,
            isUpdateAvailable = isReleaseNewer(
                installedVersionCode = installedVersionCode,
                installedVersionName = installedVersionName,
                remoteVersionCode = resolvedVc,
                remoteVersionName = resolvedVersionName,
            ),
        )
    }

    suspend fun checkLatestRelease(context: Context): Result<AppUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val installedSha = installedSigningSha256(context)
            val installedVc = BuildConfig.VERSION_CODE
            val installedVn = BuildConfig.VERSION_NAME
            val discovered = coroutineScope {
                val configuredFeedUrl = BuildConfig.UPDATE_FEED_URL.trim()
                val configuredDef = if (configuredFeedUrl.isNotBlank()) {
                    async {
                        val (_, feedBody) = runCatching {
                            fetchNoCacheString(configuredFeedUrl, "application/json")
                        }.getOrDefault(0 to null)
                        if (!feedBody.isNullOrBlank()) {
                            parseCustomFeedPayload(
                                payload = feedBody,
                                installedVersionCode = installedVc,
                                installedVersionName = installedVn,
                                installedCertSha256 = installedSha,
                                sourceUrl = configuredFeedUrl,
                            )
                        } else null
                    }
                } else null

                val workerDef = if (OpenShelfConfig.WORKER_BASE_URL.isNotBlank()) {
                    async {
                        val workerFeedUrl = "${OpenShelfConfig.WORKER_BASE_URL.trimEnd('/')}/app/latest"
                        val (_, workerBody) = runCatching {
                            fetchNoCacheString(workerFeedUrl, "application/json")
                        }.getOrDefault(0 to null)
                        if (!workerBody.isNullOrBlank()) {
                            parseCustomFeedPayload(
                                payload = workerBody,
                                installedVersionCode = installedVc,
                                installedVersionName = installedVn,
                                installedCertSha256 = installedSha,
                                sourceUrl = workerFeedUrl,
                            )
                        } else null
                    }
                } else null

                val repo = BuildConfig.UPDATE_REPO.trim()
                val directVjDef = if (repo.isNotBlank()) {
                    async {
                        val directVersionJsonUrl = "https://github.com/$repo/releases/latest/download/version.json"
                        val (_, directVjBody) = runCatching {
                            fetchNoCacheString(directVersionJsonUrl, "application/json")
                        }.getOrDefault(0 to null)
                        if (!directVjBody.isNullOrBlank()) {
                            parseCustomFeedPayload(
                                payload = directVjBody,
                                installedVersionCode = installedVc,
                                installedVersionName = installedVn,
                                installedCertSha256 = installedSha,
                                sourceUrl = directVersionJsonUrl,
                            )
                        } else null
                    }
                } else null

                val githubApiDef = if (repo.isNotBlank()) {
                    async {
                        val listUrl = "https://api.github.com/repos/$repo/releases?per_page=15"
                        val (listCode, listBody) = runCatching {
                            fetchNoCacheString(listUrl, "application/vnd.github+json")
                        }.getOrDefault(0 to null)
                        if (listCode in 200..299 && !listBody.isNullOrBlank()) {
                            selectBestGitHubRelease(
                                payload = listBody,
                                installedVersionCode = installedVc,
                                installedVersionName = installedVn,
                                installedCertSha256 = installedSha,
                            )?.let { candidate ->
                                mergeCandidateWithVersionJson(
                                    candidate = candidate,
                                    installedVersionCode = installedVc,
                                    installedVersionName = installedVn,
                                    installedCertSha256 = installedSha,
                                )
                            }
                        } else {
                            val latestUrl = "https://api.github.com/repos/$repo/releases/latest"
                            val (latestCode, latestBody) = runCatching {
                                fetchNoCacheString(latestUrl, "application/vnd.github+json")
                            }.getOrDefault(0 to null)
                            if (latestCode in 200..299 && !latestBody.isNullOrBlank()) {
                                selectBestGitHubRelease(
                                    payload = latestBody,
                                    installedVersionCode = installedVc,
                                    installedVersionName = installedVn,
                                    installedCertSha256 = installedSha,
                                )?.let { candidate ->
                                    mergeCandidateWithVersionJson(
                                        candidate = candidate,
                                        installedVersionCode = installedVc,
                                        installedVersionName = installedVn,
                                        installedCertSha256 = installedSha,
                                    )
                                }
                            } else null
                        }
                    }
                } else null

                listOfNotNull(
                    configuredDef?.await(),
                    workerDef?.await(),
                    directVjDef?.await(),
                    githubApiDef?.await(),
                )
            }

            discovered.maxWithOrNull { a, b -> compareReleaseInfos(a, b) }
                ?: error("Couldn't check for updates right now. Please try again later.")
        }
    }

    fun updatesDir(context: Context): File =
        File(context.cacheDir, "updates").apply { mkdirs() }

    fun targetApkFile(context: Context, info: AppUpdateInfo): File {
        val safeVer = info.latestVersionName.replace(safeFileCharsRegex, "_").ifBlank { "latest" }
        return File(updatesDir(context), "boooqd-v${safeVer}-vc${info.latestVersionCode}.apk")
    }

    internal fun isValidSha256Hex(raw: String): Boolean {
        val clean = raw.trim()
        return clean.length == 64 && clean.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    internal fun validateApkDownloadPolicy(info: AppUpdateInfo) {
        val url = info.apkDownloadUrl.trim()
        check(url.startsWith("https://", ignoreCase = true)) {
            "Update download must use a secure HTTPS link."
        }
        check(info.hasDirectApkAsset || isLikelyDirectApkUrl(url)) {
            "Direct package link is missing for this release."
        }
        check(isValidSha256Hex(info.apkSha256)) {
            "Release checksum is missing; refusing unverified APK download."
        }
    }

    fun findExistingValidApk(context: Context, info: AppUpdateInfo): File? {
        if (!isValidSha256Hex(info.apkSha256)) return null
        val file = targetApkFile(context, info)
        if (!file.exists() || file.length() < 100_000L) return null
        if (!hasZipMagicHeader(file)) return null
        val actual = runCatching { sha256FileHex(file) }.getOrNull() ?: return null
        if (!actual.equals(info.apkSha256.trim(), ignoreCase = true)) {
            file.delete()
            return null
        }
        val expectedCert = installedSigningSha256(context)
        if (!expectedCert.isNullOrBlank()) {
            val archiveCert = apkArchiveSigningSha256(context, file)
            if (archiveCert.isNullOrBlank() || !archiveCert.equals(expectedCert, ignoreCase = true)) {
                file.delete()
                return null
            }
        }
        return file
    }

    private fun hasZipMagicHeader(file: File): Boolean = runCatching {
        file.inputStream().use { input ->
            val header = ByteArray(2)
            input.read(header) == 2 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte()
        }
    }.getOrDefault(false)

    private fun sha256FileHex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(128 * 1024)
        file.inputStream().use { input ->
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return bytesToHexLower(digest.digest())
    }

    suspend fun downloadUpdateApk(
        context: Context,
        info: AppUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        val targetFile = targetApkFile(context, info)
        findExistingValidApk(context, info)?.let { existing ->
            val len = existing.length()
            onProgress(len, len)
            return@withContext Result.success(existing)
        }

        val dir = updatesDir(context)
        dir.listFiles()?.forEach { old ->
            if (old.name != targetFile.name) old.delete()
        }

        val partFile = File(dir, "${targetFile.name}.part")
        if (partFile.exists()) partFile.delete()

        val result = runCatching {
            validateApkDownloadPolicy(info)
            val url = info.apkDownloadUrl.trim()
            val expectedSha = info.apkSha256.trim()

            val request = Request.Builder()
                .url(url)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
                .header("User-Agent", "boooqd-android/${BuildConfig.VERSION_NAME}")
                .build()

            downloadHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Download failed (HTTP ${resp.code}).")
                }
                val body = resp.body ?: error("Empty download response.")
                val contentType = resp.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    error("Direct APK download was blocked or requires sign-in.")
                }

                val expectedTotal = body.contentLength()
                    .takeIf { it > 0L }
                    ?: info.apkSizeBytes.coerceAtLeast(0L)

                val digest = MessageDigest.getInstance("SHA-256")
                val buffer = ByteArray(128 * 1024)
                var downloaded = 0L
                var lastUiTick = 0L
                var checkedMagic = false

                FileOutputStream(partFile).use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read <= 0) break
                            if (!checkedMagic) {
                                checkedMagic = true
                                check(read >= 2 && buffer[0] == 0x50.toByte() && buffer[1] == 0x4B.toByte()) {
                                    "Downloaded file is not a valid Android APK package."
                                }
                            }
                            out.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read

                            val now = System.currentTimeMillis()
                            if (now - lastUiTick >= 80L) {
                                lastUiTick = now
                                onProgress(downloaded, expectedTotal)
                            }
                        }
                    }
                }

                check(downloaded > 100_000L) { "Downloaded APK was incomplete." }
                val actualSha = bytesToHexLower(digest.digest())
                check(actualSha.equals(expectedSha, ignoreCase = true)) {
                    "Downloaded APK verification failed. Please retry."
                }
                val expectedCert = installedSigningSha256(context)
                if (!expectedCert.isNullOrBlank()) {
                    val archiveCert = apkArchiveSigningSha256(context, partFile)
                    check(!archiveCert.isNullOrBlank() && archiveCert.equals(expectedCert, ignoreCase = true)) {
                        "Downloaded APK signing certificate does not match this app."
                    }
                }

                onProgress(downloaded, maxOf(expectedTotal, downloaded))
                if (targetFile.exists()) targetFile.delete()
                check(partFile.renameTo(targetFile)) {
                    "Could not prepare APK file for installation."
                }
                targetFile
            }
        }

        if (result.isFailure) {
            partFile.delete()
            val err = result.exceptionOrNull()
            if (err is CancellationException) throw err
        }
        result
    }

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(true)
        } else {
            true
        }
    }

    fun launchInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        check(apkFile.exists() && apkFile.length() > 100_000L) {
            "Downloaded APK file is missing."
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            apkFile,
        )
        var cursor: Context? = context
        var hostActivity: android.app.Activity? = null
        while (cursor is android.content.ContextWrapper) {
            if (cursor is android.app.Activity) {
                hostActivity = cursor
                break
            }
            cursor = cursor.baseContext
        }
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (hostActivity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        (hostActivity ?: context).startActivity(installIntent)
    }
}

private fun Map<String, Any?>.str(key: String): String =
    (this[key] as? String).orEmpty()

private fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean =
    (this[key] as? Boolean) ?: default

private fun Map<String, Any?>.int(key: String, default: Int = 0): Int =
    (this[key] as? Number)?.toInt() ?: default

private fun Map<String, Any?>.long(key: String, default: Long = 0L): Long =
    (this[key] as? Number)?.toLong() ?: default

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.objList(key: String): List<Map<String, Any?>> =
    (this[key] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()

private object JsonLite {
    fun parse(raw: String): Any? = runCatching {
        val p = Parser(raw)
        val value = p.readValue()
        p.skipWs()
        value
    }.getOrNull()

    @Suppress("UNCHECKED_CAST")
    fun parseObject(raw: String): Map<String, Any?>? = parse(raw) as? Map<String, Any?>

    private class Parser(private val src: String) {
        private var pos = 0

        fun skipWs() {
            while (pos < src.length && src[pos].isWhitespace()) pos++
        }

        fun readValue(): Any? {
            skipWs()
            if (pos >= src.length) return null
            return when (src[pos]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()
                't' -> readLiteral("true", true)
                'f' -> readLiteral("false", false)
                'n' -> readLiteral("null", null)
                '-', in '0'..'9' -> readNumber()
                else -> error("Unexpected char")
            }
        }

        private fun readLiteral(expected: String, result: Any?): Any? {
            check(src.startsWith(expected, pos))
            pos += expected.length
            return result
        }

        private fun readObject(): Map<String, Any?> {
            pos++ // '{'
            val map = LinkedHashMap<String, Any?>()
            skipWs()
            if (pos < src.length && src[pos] == '}') {
                pos++
                return map
            }
            while (pos < src.length) {
                skipWs()
                val key = readString()
                skipWs()
                check(pos < src.length && src[pos] == ':')
                pos++
                map[key] = readValue()
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == '}') {
                    pos++
                    return map
                } else {
                    error("Expected ',' or '}'")
                }
            }
            return map
        }

        private fun readArray(): List<Any?> {
            pos++ // '['
            val list = ArrayList<Any?>()
            skipWs()
            if (pos < src.length && src[pos] == ']') {
                pos++
                return list
            }
            while (pos < src.length) {
                list.add(readValue())
                skipWs()
                if (pos < src.length && src[pos] == ',') {
                    pos++
                } else if (pos < src.length && src[pos] == ']') {
                    pos++
                    return list
                } else {
                    error("Expected ',' or ']'")
                }
            }
            return list
        }

        private fun readString(): String {
            check(pos < src.length && src[pos] == '"')
            pos++
            val sb = StringBuilder()
            while (pos < src.length) {
                val ch = src[pos++]
                when (ch) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        check(pos < src.length)
                        when (val esc = src[pos++]) {
                            '"', '\\', '/' -> sb.append(esc)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = src.substring(pos, pos + 4)
                                sb.append(hex.toInt(16).toChar())
                                pos += 4
                            }
                            else -> sb.append(esc)
                        }
                    }
                    else -> sb.append(ch)
                }
            }
            error("Unterminated string")
        }

        private fun readNumber(): Number {
            val start = pos
            while (pos < src.length && src[pos] in "0123456789.-+eE") pos++
            val token = src.substring(start, pos)
            return if ('.' in token || 'e' in token || 'E' in token) {
                token.toDouble()
            } else {
                token.toLong()
            }
        }
    }
}
