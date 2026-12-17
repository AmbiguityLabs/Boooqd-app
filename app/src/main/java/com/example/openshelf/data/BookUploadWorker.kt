package com.example.openshelf.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.MainActivity
import com.example.R
import com.example.openshelf.model.AppLang
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import java.io.File
import kotlin.math.roundToInt

/**
 * Background-resilient WorkManager Foreground Worker for large PDF uploads (up to 500 MB).
 * Keeps uploading smoothly when the user minimizes the app or switches back to Telegram,
 * refreshes expired Supabase JWTs automatically, and cleans up staged cache files upon completion.
 */
class BookUploadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    companion object {
        const val UNIQUE_WORK_NAME = "boooqd_book_upload"
        private const val CHANNEL_ID = "boooqd_book_uploads"
        private const val NOTIF_ID_PROGRESS = 4201
        private const val NOTIF_ID_RESULT = 4202

        const val KEY_PDF_PATH = "pdf_path"
        const val KEY_COVER_PATH = "cover_path"
        const val KEY_TITLE = "title"
        const val KEY_AUTHOR = "author"
        const val KEY_CATEGORY = "category"
        const val KEY_CATEGORY_ID = "category_id"
        const val KEY_LANGUAGE = "language"
        const val KEY_DESCRIPTION = "description"
        const val KEY_HASHTAGS = "hashtags"
        const val KEY_PUBLISHED_YEAR = "published_year"
        const val KEY_EDITION_LABEL = "edition_label"
        const val KEY_IS_PRIVATE = "is_private"
        const val KEY_SHA256 = "sha256"
        const val KEY_HEAD_HEX = "head_hex"
        const val KEY_OWNED_STAGING = "owned_staging"
        const val KEY_IS_BN = "is_bn"
        const val KEY_PAGE_COUNT = "page_count"
        const val KEY_BYTES_TOTAL = "bytes_total"
        const val KEY_AUTHOR_AVATAR_URL = "author_avatar_url"
        const val KEY_PUBLISHED_DATE = "published_date"
        const val KEY_EDITION_NUMBER = "edition_number"
        const val KEY_PARENT_BOOK_ID = "parent_book_id"
        const val KEY_WORK_GROUP_ID = "work_group_id"

        const val KEY_PROGRESS = "progress"
        const val KEY_BOOK_ID = "book_id"
        const val KEY_EXISTING_BOOK_ID = "existing_book_id"
        const val KEY_ERROR = "error"
        const val KEY_SESSION_EXPIRED = "session_expired"
        const val KEY_AUTO_APPROVED = "auto_approved"

        fun buildInputData(
            pdfFile: File,
            coverFile: File?,
            title: String,
            author: String,
            category: String,
            categoryId: Int?,
            language: String,
            description: String,
            hashtags: List<String>,
            publishedYear: Int?,
            editionLabel: String?,
            isPrivate: Boolean,
            precomputedSha256: String?,
            precomputedHeadHex: String?,
            ownedByStaging: Boolean,
            isBn: Boolean,
            pageCount: Int,
            authorAvatarUrl: String? = null,
            publishedDate: String? = null,
            editionNumber: Int? = null,
            parentBookId: String? = null,
            workGroupId: String? = null,
        ): Data = workDataOf(
            KEY_PDF_PATH to pdfFile.absolutePath,
            KEY_COVER_PATH to (coverFile?.absolutePath ?: ""),
            KEY_TITLE to title,
            KEY_AUTHOR to author,
            KEY_CATEGORY to category,
            KEY_CATEGORY_ID to (categoryId ?: -1),
            KEY_LANGUAGE to language,
            KEY_DESCRIPTION to description,
            KEY_HASHTAGS to hashtags.toTypedArray(),
            KEY_PUBLISHED_YEAR to (publishedYear ?: -1),
            KEY_EDITION_LABEL to (editionLabel ?: ""),
            KEY_IS_PRIVATE to isPrivate,
            KEY_SHA256 to (precomputedSha256 ?: ""),
            KEY_HEAD_HEX to (precomputedHeadHex ?: ""),
            KEY_OWNED_STAGING to ownedByStaging,
            KEY_IS_BN to isBn,
            KEY_PAGE_COUNT to pageCount,
            KEY_BYTES_TOTAL to pdfFile.length(),
            KEY_AUTHOR_AVATAR_URL to (authorAvatarUrl ?: ""),
            KEY_PUBLISHED_DATE to (publishedDate ?: ""),
            KEY_EDITION_NUMBER to (editionNumber ?: -1),
            KEY_PARENT_BOOK_ID to (parentBookId ?: ""),
            KEY_WORK_GROUP_ID to (workGroupId ?: ""),
        )
    }

    private val notifManager by lazy {
        applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override suspend fun doWork(): Result {
        val pdfPath = inputData.getString(KEY_PDF_PATH).orEmpty()
        val pdfFile = File(pdfPath)
        val coverPath = inputData.getString(KEY_COVER_PATH).orEmpty()
        val coverFile = coverPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank { pdfFile.nameWithoutExtension }
        val author = inputData.getString(KEY_AUTHOR).orEmpty()
        val category = inputData.getString(KEY_CATEGORY).orEmpty()
        val categoryId = inputData.getInt(KEY_CATEGORY_ID, -1).takeIf { it > 0 }
        val language = inputData.getString(KEY_LANGUAGE).orEmpty().ifBlank { "bn" }
        val description = inputData.getString(KEY_DESCRIPTION).orEmpty()
        val hashtags = inputData.getStringArray(KEY_HASHTAGS)?.toList().orEmpty()
        val publishedYear = inputData.getInt(KEY_PUBLISHED_YEAR, -1).takeIf { it in 1000..2100 }
        val editionLabel = inputData.getString(KEY_EDITION_LABEL)?.takeIf { it.isNotBlank() }
        val isPrivate = inputData.getBoolean(KEY_IS_PRIVATE, false)
        val sha256 = inputData.getString(KEY_SHA256)?.takeIf { it.length == 64 }
        val headHex = inputData.getString(KEY_HEAD_HEX)?.takeIf { it.isNotBlank() }
        val ownedByStaging = inputData.getBoolean(KEY_OWNED_STAGING, false)
        val isBn = inputData.getBoolean(KEY_IS_BN, false)
        val pageCount = inputData.getInt(KEY_PAGE_COUNT, 0)
        val authorAvatarUrl = inputData.getString(KEY_AUTHOR_AVATAR_URL)?.takeIf { it.isNotBlank() }
        val publishedDate = inputData.getString(KEY_PUBLISHED_DATE)?.takeIf { it.isNotBlank() }
        val editionNumber = inputData.getInt(KEY_EDITION_NUMBER, -1).takeIf { it > 0 }
        val parentBookId = inputData.getString(KEY_PARENT_BOOK_ID)?.takeIf { it.isNotBlank() }
        val workGroupId = inputData.getString(KEY_WORK_GROUP_ID)?.takeIf { it.isNotBlank() }
        val totalBytes = pdfFile.length()

        if (!pdfFile.exists() || pdfFile.length() < 16L) {
            val err = if (isBn) "আপলোডের বই ফাইলটি পাওয়া যায়নি।" else "Staged book file could not be found."
            return Result.failure(workDataOf(KEY_ERROR to err, KEY_TITLE to title))
        }

        ensureNotificationChannel()
        runCatching { setForeground(createForegroundInfo(title, 5, isBn)) }
        setProgress(
            workDataOf(
                KEY_PROGRESS to 0.05f,
                KEY_TITLE to title,
                KEY_AUTHOR to author,
                KEY_BYTES_TOTAL to totalBytes,
                KEY_PAGE_COUNT to pageCount,
            ),
        )

        val store = LocalShelfStore(applicationContext)
        val api = OpenShelfApiClient(applicationContext.cacheDir)

        suspend fun resolveFreshAccessToken(forceRefresh: Boolean = false): String {
            val current = store.prefsFlow.first().session
                ?: throw IllegalStateException("SESSION_EXPIRED")
            val needsRefresh = forceRefresh || OpenShelfApiClient.isJwtExpiringSoon(current.accessToken)
            if (!needsRefresh) return current.accessToken
            if (current.refreshToken.isBlank()) {
                store.saveSession(null)
                throw IllegalStateException("SESSION_EXPIRED")
            }
            return when (val refreshed = api.refreshAuthSessionDetailed(current.refreshToken)) {
                is AuthRefreshResult.Success -> {
                    val merged = refreshed.session.copy(
                        userId = refreshed.session.userId.ifBlank { current.userId },
                        email = refreshed.session.email.ifBlank { current.email },
                        displayName = refreshed.session.displayName.ifBlank { current.displayName },
                        refreshToken = refreshed.session.refreshToken.ifBlank { current.refreshToken },
                    )
                    store.saveSession(merged)
                    merged.accessToken
                }
                is AuthRefreshResult.InvalidToken -> {
                    store.saveSession(null)
                    throw IllegalStateException("SESSION_EXPIRED")
                }
                is AuthRefreshResult.TransientError -> {
                    if (forceRefresh) throw OpenShelfApiException(503, refreshed.message)
                    current.accessToken
                }
            }
        }

        var lastProgressEmitMs = 0L
        var lastNotifPercent = -1

        return try {
            val initialToken = resolveFreshAccessToken(forceRefresh = false)
            val bookId = try {
                api.uploadBookToLibrary(
                    pdfFile = pdfFile,
                    coverFile = coverFile,
                    title = title,
                    author = author,
                    category = category,
                    categoryId = categoryId,
                    language = language,
                    description = description,
                    publishedYear = publishedYear,
                    editionLabel = editionLabel,
                    isPrivate = isPrivate,
                    accessToken = initialToken,
                    hashtags = hashtags,
                    precomputedSha256 = sha256,
                    precomputedHeadHex = headHex,
                    authorAvatarUrl = authorAvatarUrl,
                    publishedDate = publishedDate,
                    editionNumber = editionNumber,
                    parentBookId = parentBookId,
                    workGroupId = workGroupId,
                    getFreshAccessToken = { resolveFreshAccessToken(forceRefresh = false) },
                ) { prog ->
                    val clamped = prog.coerceIn(0.05f, 1f)
                    val pct = (clamped * 100f).roundToInt().coerceIn(0, 100)
                    val now = System.currentTimeMillis()
                    if (now - lastProgressEmitMs >= 160L || pct == 100 || pct - lastNotifPercent >= 3) {
                        lastProgressEmitMs = now
                        setProgressAsync(
                            workDataOf(
                                KEY_PROGRESS to clamped,
                                KEY_TITLE to title,
                                KEY_AUTHOR to author,
                                KEY_BYTES_TOTAL to totalBytes,
                                KEY_PAGE_COUNT to pageCount,
                            ),
                        )
                        if (pct != lastNotifPercent) {
                            lastNotifPercent = pct
                            runCatching {
                                notifManager.notify(NOTIF_ID_PROGRESS, buildProgressNotification(title, pct, isBn))
                            }
                        }
                    }
                }
            } catch (e: OpenShelfApiException) {
                if (e.statusCode != 401) throw e
                val refreshedToken = resolveFreshAccessToken(forceRefresh = true)
                api.uploadBookToLibrary(
                    pdfFile = pdfFile,
                    coverFile = coverFile,
                    title = title,
                    author = author,
                    category = category,
                    categoryId = categoryId,
                    language = language,
                    description = description,
                    publishedYear = publishedYear,
                    editionLabel = editionLabel,
                    isPrivate = isPrivate,
                    accessToken = refreshedToken,
                    hashtags = hashtags,
                    precomputedSha256 = sha256,
                    precomputedHeadHex = headHex,
                    authorAvatarUrl = authorAvatarUrl,
                    publishedDate = publishedDate,
                    editionNumber = editionNumber,
                    parentBookId = parentBookId,
                    workGroupId = workGroupId,
                    getFreshAccessToken = { resolveFreshAccessToken(forceRefresh = false) },
                ) { prog ->
                    val clamped = prog.coerceIn(0.05f, 1f)
                    setProgressAsync(
                        workDataOf(
                            KEY_PROGRESS to clamped,
                            KEY_TITLE to title,
                            KEY_AUTHOR to author,
                            KEY_BYTES_TOTAL to totalBytes,
                            KEY_PAGE_COUNT to pageCount,
                        ),
                    )
                }
            }

            val latestSession = store.prefsFlow.first().session
            val latestToken = runCatching { resolveFreshAccessToken(forceRefresh = false) }.getOrNull()
                ?: latestSession?.accessToken.orEmpty()
            val shouldAutoApprove = OpenShelfConfig.isAdminEmail(latestSession?.email) ||
                runCatching {
                    val uid = latestSession?.userId.orEmpty()
                    if (uid.isNotBlank() && latestToken.isNotBlank()) {
                        api.fetchUserProfile(uid, latestToken)?.isAdminOrMod == true
                    } else {
                        false
                    }
                }.getOrDefault(false)

            val autoApproved = if (shouldAutoApprove && bookId.isNotBlank() && latestToken.isNotBlank()) {
                if (OpenShelfConfig.isAdminEmail(latestSession?.email) && !latestSession?.userId.isNullOrBlank()) {
                    runCatching {
                        api.promoteAdminRoleIfNeeded(
                            userId = latestSession!!.userId,
                            email = latestSession.email,
                            accessToken = latestToken,
                        )
                    }
                }
                api.approveBookAsAdminBestEffort(bookId, latestToken)
            } else {
                false
            }

            if (ownedByStaging) {
                cleanupStagedArtifacts(pdfFile, coverFile)
            }
            postCompletionNotification(
                title = title,
                success = true,
                message = when {
                    autoApproved && isBn -> "বইটি আপলোড ও স্বয়ংক্রিয়ভাবে অনুমোদিত হয়েছে!"
                    autoApproved -> "Book uploaded & automatically approved!"
                    isBn -> "বইটি সফলভাবে লাইব্রেরিতে জমা হয়েছে!"
                    else -> "Book uploaded successfully!"
                },
                isBn = isBn,
            )
            Result.success(
                workDataOf(
                    KEY_BOOK_ID to bookId,
                    KEY_TITLE to title,
                    KEY_CATEGORY to category,
                    KEY_PROGRESS to 1f,
                    KEY_AUTO_APPROVED to autoApproved,
                ),
            )
        } catch (ce: CancellationException) {
            if (ownedByStaging) {
                cleanupStagedArtifacts(pdfFile, coverFile)
            }
            runCatching { notifManager.cancel(NOTIF_ID_PROGRESS) }
            throw ce
        } catch (e: Exception) {
            val isSessionExpired = e.message == "SESSION_EXPIRED"
            val lang = if (isBn) AppLang.BN else AppLang.EN
            val dupException = e as? DuplicateBookUploadException
            val looksDuplicate = dupException != null ||
                (e as? OpenShelfApiException)?.statusCode == 409 ||
                e.message.orEmpty().contains("already exist", ignoreCase = true) ||
                e.message.orEmpty().contains("duplicate", ignoreCase = true)
            val resolvedExistingBookId = dupException?.existingBookId?.takeIf { it.isNotBlank() }
                ?: if (looksDuplicate) {
                    val tok = runCatching { resolveFreshAccessToken(forceRefresh = false) }.getOrNull()
                    runCatching {
                        api.findExistingBookBySha256OrMetadata(
                            sha256 = sha256,
                            title = title,
                            author = author,
                            accessToken = tok,
                            allowTitleFallback = true,
                        )?.id
                    }.getOrNull()
                } else null
            val msg = if (isSessionExpired) {
                if (isBn) "আপনার সেশনের মেয়াদ শেষ হয়েছে। আবার সাইন ইন করে চেষ্টা করুন।"
                else "Your session expired. Please sign in again to retry."
            } else {
                HumanMessages.fromThrowable(
                    throwable = e,
                    lang = lang,
                    fallbackEn = "Couldn't upload your book right now. Please try again.",
                    fallbackBn = "বইটি আপলোড করা যায়নি। আবার চেষ্টা করুন।",
                )
            }
            postCompletionNotification(
                title = title,
                success = false,
                message = msg,
                isBn = isBn,
            )
            Result.failure(
                workDataOf(
                    KEY_ERROR to msg,
                    KEY_TITLE to title,
                    KEY_SESSION_EXPIRED to isSessionExpired,
                    KEY_EXISTING_BOOK_ID to (resolvedExistingBookId ?: ""),
                ),
            )
        }
    }

    private fun cleanupStagedArtifacts(pdfFile: File, coverFile: File?) {
        val stagingRoot = File(applicationContext.cacheDir, "upload_staging").absolutePath
        if (pdfFile.absolutePath.startsWith(stagingRoot)) {
            runCatching { pdfFile.delete() }
        }
        if (coverFile != null && coverFile.absolutePath.startsWith(stagingRoot)) {
            runCatching { coverFile.delete() }
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                applicationContext.getString(R.string.upload_notif_channel_name),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = applicationContext.getString(R.string.upload_notif_channel_desc)
                setShowBadge(false)
            }
            notifManager.createNotificationChannel(channel)
        }
    }

    private fun createForegroundInfo(title: String, percent: Int, isBn: Boolean): ForegroundInfo {
        val notif = buildProgressNotification(title, percent, isBn)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                NOTIF_ID_PROGRESS,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(NOTIF_ID_PROGRESS, notif)
        }
    }

    private fun buildProgressNotification(title: String, percent: Int, isBn: Boolean) =
        NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_bell)
            .setColor(0xFF0F5E54.toInt())
            .setContentTitle(if (isBn) "আপলোড হচ্ছে • $title" else "Uploading • $title")
            .setContentText(if (isBn) "$percent% সম্পন্ন হয়েছে" else "$percent% complete")
            .setProgress(100, percent.coerceIn(0, 100), percent <= 5)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setContentIntent(openAppPendingIntent())
            .addAction(
                0,
                if (isBn) "বাতিল" else "Cancel",
                WorkManager.getInstance(applicationContext).createCancelPendingIntent(id),
            )
            .build()

    private fun postCompletionNotification(
        title: String,
        success: Boolean,
        message: String,
        isBn: Boolean,
    ) {
        runCatching {
            notifManager.cancel(NOTIF_ID_PROGRESS)
            val notif = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_bell)
                .setColor(0xFF0F5E54.toInt())
                .setContentTitle(
                    if (success) {
                        if (isBn) "আপলোড সম্পন্ন • $title" else "Uploaded • $title"
                    } else {
                        if (isBn) "আপলোড ব্যর্থ • $title" else "Upload failed • $title"
                    },
                )
                .setContentText(message)
                .setAutoCancel(true)
                .setContentIntent(openAppPendingIntent())
                .build()
            notifManager.notify(NOTIF_ID_RESULT, notif)
        }
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            applicationContext,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
