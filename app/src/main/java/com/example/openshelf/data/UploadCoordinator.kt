package com.example.openshelf.data

import android.content.Context
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.EbookDocumentEngine
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveEmbeddedMeta
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.UploadCompleteResponse
import com.example.openshelf.model.UploadPlan
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class UploadBookRequest(
    val sourceFile: File,
    val customCoverFile: File? = null,
    val title: String,
    val author: String,
    val category: String,
    val categoryId: Int? = null,
    val language: String = "bn",
    val description: String = "",
    val hashtags: List<String> = emptyList(),
    val publishedYear: Int? = null,
    val editionLabel: String? = null,
    val isPrivate: Boolean = false,
    val precomputedSha256: String? = null,
    val ownedByStaging: Boolean = false,
    val pageCount: Int = 0,
    val authorAvatarUrl: String? = null,
    val publishedDate: String? = null,
    val editionNumber: Int? = null,
    val parentBookId: String? = null,
    val workGroupId: String? = null,
)

data class UploadExecutionResult(
    val bookId: String,
    val alreadyExisted: Boolean = false,
    val existingBook: Book? = null,
    val completeResponse: UploadCompleteResponse? = null,
    val uploadedCoverUrl: String? = null,
)

/**
 * Coordinates end-to-end validated multi-format book uploads matching BookvoidBd `/upload/<stage>`:
 * 1. Validates format, max upload limit, and readable structure (including password-open check).
 * 2. Streams SHA-256 & 4 KB magic header (`headBase64`) without buffering whole files in RAM.
 * 3. Extracts first-page JPEG cover for PDF/EPUB/CBZ when no custom cover was supplied.
 * 4. Resolves/creates dynamic niche category + hashtags in Supabase.
 * 5. Negotiates `/upload/init`, streams single or multi-part chunks with proxy fallback + retries,
 *    commits `/upload/complete`, uploads cover (`/cover/upload`), and saves archive metadata.
 */
class UploadCoordinator(
    context: Context,
    private val authRepo: SupabaseAuthRepository,
    private val catalogRepo: SupabaseCatalogRepository,
    private val communityRepo: SupabaseCommunityRepository,
    private val workerClient: OpenShelfWorkerClient,
    private val cache: BoooqdCache,
) {
    private val appContext = context.applicationContext

    suspend fun executeUpload(
        request: UploadBookRequest,
        onProgress: (Float) -> Unit,
    ): UploadExecutionResult = withContext(Dispatchers.IO) {
        val file = request.sourceFile
        var autoCoverTemp: File? = null
        try {
            currentCoroutineContext().ensureActive()
            onProgress(0.02f)

            if (!file.exists() || !file.isFile || file.length() <= 16L) {
                throw AppApiException(400, message = "নির্বাচিত ফাইলটি পাওয়া যায়নি বা খালি।")
            }

            val accessToken = authRepo.getValidAccessToken()
                ?: throw AppApiException(401, message = "বই আপলোড করতে অনুগ্রহ করে সাইন ইন করুন।")

            val appConfig = runCatching { workerClient.getAppConfig() }.getOrNull()
            val maxUploadMb = (appConfig?.maxUploadMb ?: 500).coerceAtLeast(10)
            val maxBytes = maxUploadMb.toLong() * 1024L * 1024L
            val fileSize = file.length()
            if (fileSize > maxBytes) {
                throw AppApiException(
                    413,
                    message = "ফাইলের আকার সর্বোচ্চ সীমা ($maxUploadMb MB) অতিক্রম করেছে।",
                )
            }

            val format = BookFormatSupport.resolveBookFormat(fileName = file.name, file = file)
            if (!BookFormatSupport.isAllowedUploadExtension(format)) {
                throw AppApiException(400, message = "এই ফাইল ফরম্যাটটি আপলোডের জন্য সমর্থিত নয়।")
            }

            if (format == "pdf") {
                val probe = BoooqdNativeCore.probePdfFile(file)
                if (!probe.isValidHeader) {
                    throw AppApiException(400, message = "ফাইলটি বৈধ PDF নয়।")
                }
                if (probe.isPasswordProtected) {
                    throw AppApiException(
                        400,
                        message = "পাসওয়ার্ড-সুরক্ষিত PDF আপলোড করা যাবে না। অনুগ্রহ করে আনলক করে চেষ্টা করুন।",
                    )
                }
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.04f)

            val sha256 = request.precomputedSha256
                ?.trim()
                ?.lowercase(Locale.US)
                ?.takeIf { it.length == 64 }
                ?: BoooqdNativeCore.sha256Hex(file)
            val (_, headBase64) = BoooqdNativeCore.readHeadHexAndBase64(file, maxBytes = 4096)

            val coverToUpload: File? = request.customCoverFile?.takeIf { it.exists() && it.length() > 0L }
                ?: run {
                    val tmpCover = File(appContext.cacheDir, "upload_staging/auto_cover_${System.currentTimeMillis()}.jpg")
                    tmpCover.parentFile?.mkdirs()
                    autoCoverTemp = tmpCover
                    when (format) {
                        "pdf" -> BoooqdNativeCore.extractFirstPageCoverJpeg(file, tmpCover)
                        "epub", "cbz" -> {
                            val (_, bmp) = EbookDocumentEngine.extractStagingMetadataAndCover(
                                file = file,
                                formatRaw = format,
                                coverTargetFile = tmpCover,
                            )
                            bmp?.recycle()
                            tmpCover.takeIf { it.exists() && it.length() > 0L }
                        }
                        else -> null
                    }
                }

            currentCoroutineContext().ensureActive()
            onProgress(0.06f)

            val (resolvedCategoryName, resolvedCategoryId) = if (request.categoryId != null) {
                request.category.trim() to request.categoryId
            } else {
                catalogRepo.ensureCategoryExists(request.category)
            }

            val resolvedTagIds = runCatching {
                catalogRepo.resolveOrCreateTagIds(request.hashtags)
            }.getOrDefault(emptyList())

            val cleanSlug = BookHydration.toTagSlug(request.title).ifBlank { null }
            val meta = BookArchiveEmbeddedMeta(
                slug = cleanSlug,
                publishedYear = request.publishedYear,
                publishedDate = request.publishedDate?.trim()?.ifBlank { null },
                editionNumber = request.editionNumber,
                editionLabel = request.editionLabel?.trim()?.ifBlank { null },
                parentBookId = request.parentBookId?.trim()?.ifBlank { null },
                workGroupId = request.workGroupId?.trim()?.ifBlank { null },
                authorAvatarUrl = request.authorAvatarUrl?.trim()?.ifBlank { null },
                tags = request.hashtags,
            )
            val encodedDesc = BookArchiveMetaCodec.encodeBookArchiveDescription(
                baseDescription = request.description,
                meta = meta,
            )

            val uploadFileName = buildSafeUploadFileName(request.title, file.name, format)

            val initRes = workerClient.initUpload(
                name = uploadFileName,
                sizeBytes = fileSize,
                sha256 = sha256,
                headBase64 = headBase64,
                rightsConfirmed = true,
                categoryId = resolvedCategoryId,
                tagIds = resolvedTagIds,
                isPrivate = request.isPrivate,
                title = request.title.trim(),
                author = request.author.trim().ifBlank { "Unknown" },
                categoryName = resolvedCategoryName.ifBlank { request.category.trim() },
                description = encodedDesc,
                accessToken = accessToken,
            )

            currentCoroutineContext().ensureActive()
            onProgress(0.08f)

            val etags = ArrayList<String>()
            val preferProxy = AtomicBoolean(false)

            when (val plan = initRes.plan) {
                is UploadPlan.Exists -> {
                    val existing = runCatching {
                        catalogRepo.findDuplicateBook(sha256, request.title, request.author)
                    }.getOrNull()
                    onProgress(1f)
                    return@withContext UploadExecutionResult(
                        bookId = existing?.id.orEmpty(),
                        alreadyExisted = true,
                        existingBook = existing,
                    )
                }

                is UploadPlan.Single -> {
                    val data = file.readBytes()
                    val proxyUrl = workerClient.buildUploadProxyUrl(
                        targetUrl = plan.url,
                        psig = plan.psig,
                        pexp = plan.pexp,
                        canProxy = plan.canProxy,
                    )
                    val etag = workerClient.uploadPartWithRetry(
                        partIndex = 0,
                        data = data,
                        offset = 0,
                        length = data.size,
                        directUrl = plan.url,
                        proxyUrl = proxyUrl,
                        preferProxy = preferProxy,
                        forwardHeaders = plan.headers,
                        onPartProgress = { sentBytes ->
                            val frac = (sentBytes.toFloat() / fileSize.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                            onProgress(0.08f + frac * 0.78f)
                        },
                    )
                    if (etag.isNotBlank()) etags += etag
                }

                is UploadPlan.Multi -> {
                    val chunkSize = plan.chunkBytes.coerceAtLeast(1024L * 1024L)
                    val totalParts = plan.urls.size
                    if (totalParts == 0) {
                        throw AppApiException(500, message = "আপলোডের পার্ট লিংক পাওয়া যায়নি।")
                    }
                    var completedBytes = 0L
                    RandomAccessFile(file, "r").use { raf ->
                        for (partIdx in 0 until totalParts) {
                            currentCoroutineContext().ensureActive()
                            val partOffset = partIdx.toLong() * chunkSize
                            if (partOffset >= fileSize) break
                            val remaining = fileSize - partOffset
                            val partLen = minOf(chunkSize, remaining).toInt()
                            val buffer = ByteArray(partLen)
                            raf.seek(partOffset)
                            raf.readFully(buffer)

                            val directUrl = plan.urls[partIdx]
                            val psig = plan.psigs.getOrNull(partIdx)
                            val proxyUrl = workerClient.buildUploadProxyUrl(
                                targetUrl = directUrl,
                                psig = psig,
                                pexp = plan.pexp,
                                canProxy = plan.canProxy,
                            )

                            val baseCompleted = completedBytes
                            val etag = workerClient.uploadPartWithRetry(
                                partIndex = partIdx,
                                data = buffer,
                                offset = 0,
                                length = partLen,
                                directUrl = directUrl,
                                proxyUrl = proxyUrl,
                                preferProxy = preferProxy,
                                onPartProgress = { partSent ->
                                    val totalSent = (baseCompleted + partSent).coerceAtMost(fileSize)
                                    val frac = (totalSent.toFloat() / fileSize.toFloat()).coerceIn(0f, 1f)
                                    onProgress(0.08f + frac * 0.78f)
                                },
                            )
                            completedBytes += partLen.toLong()
                            etags += etag
                        }
                    }
                }
            }

            currentCoroutineContext().ensureActive()
            onProgress(0.88f)

            val freshToken = authRepo.getValidAccessToken() ?: accessToken
            val completeRes = workerClient.completeUpload(
                token = initRes.token,
                etags = etags,
                accessToken = freshToken,
            )

            var uploadedCoverUrl: String? = null
            if (completeRes.bookId.isNotBlank() && coverToUpload != null && coverToUpload.exists() && coverToUpload.length() > 0L) {
                currentCoroutineContext().ensureActive()
                onProgress(0.92f)
                val coverMime = if (coverToUpload.extension.equals("webp", ignoreCase = true)) {
                    "image/webp"
                } else {
                    "image/jpeg"
                }
                uploadedCoverUrl = runCatching {
                    val coverBytes = coverToUpload.readBytes()
                    workerClient.uploadBookCover(
                        accessToken = freshToken,
                        bookId = completeRes.bookId,
                        coverBytes = coverBytes,
                        mimeType = coverMime,
                    )
                }.getOrNull()
            }

            if (completeRes.bookId.isNotBlank()) {
                currentCoroutineContext().ensureActive()
                onProgress(0.96f)
                runCatching {
                    communityRepo.saveBookArchiveMeta(
                        bookId = completeRes.bookId,
                        meta = meta,
                        baseDescription = request.description,
                        authorName = request.author.trim().takeIf { it.isNotBlank() },
                        coverUrl = uploadedCoverUrl,
                        language = request.language.takeIf { it.isNotBlank() },
                    )
                }
            }

            cache.invalidateCatalogCaches()
            cache.invalidate("quota:")
            cache.emitBooksChanged()
            onProgress(1f)

            UploadExecutionResult(
                bookId = completeRes.bookId,
                alreadyExisted = false,
                completeResponse = completeRes,
                uploadedCoverUrl = uploadedCoverUrl,
            )
        } catch (ce: CancellationException) {
            throw ce
        } finally {
            runCatching { autoCoverTemp?.delete() }
            if (request.ownedByStaging) {
                runCatching { file.delete() }
            }
            runCatching {
                if (request.customCoverFile != null &&
                    request.customCoverFile.absolutePath.contains("upload_staging")
                ) {
                    request.customCoverFile.delete()
                }
            }
        }
    }

    private fun buildSafeUploadFileName(title: String, rawFileName: String, format: String): String {
        val baseTitle = title.trim()
            .ifBlank { rawFileName.substringBeforeLast('.') }
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .replace(Regex("\\s+"), "_")
            .take(80)
            .trim('_')
            .ifBlank { "book_${System.currentTimeMillis()}" }
        val ext = BookFormatSupport.normalizeFormatToken(format).ifBlank { "pdf" }
        return "$baseTitle.$ext"
    }
}
