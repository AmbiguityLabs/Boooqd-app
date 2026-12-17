package com.example.openshelf.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.openshelf.data.AppApiException
import com.example.openshelf.data.BoooqdHttpClient
import com.example.openshelf.data.OpenShelfWorkerClient
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.ReaderTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.roundToInt

/**
 * Provides thread-safe PdfRenderer bitmap rendering + LRU caching for PdfReaderScreen & PdfPageSlot.
 */
class ActivePdfDocument(
    val sessionKey: String,
    private val pfd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    private val streamSource: PdfGateRangeStreamSource? = null,
) : Closeable {
    val pageCount: Int = renderer.pageCount.coerceAtLeast(1)
    private val renderMutex = Mutex()
    private val pageCache = object : LruCache<String, ImageBitmap>(18) {}
    private val aspectRatioCache = java.util.concurrent.ConcurrentHashMap<Int, Float>()

    suspend fun getPageAspectRatio(pageIndex: Int): Float? {
        aspectRatioCache[pageIndex]?.let { return it }
        if (pageIndex !in 0 until pageCount) return null
        return renderMutex.withLock {
            aspectRatioCache[pageIndex]?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val ratio = if (page.height > 0) page.width.toFloat() / page.height.toFloat() else (1f / 1.414f)
                        aspectRatioCache[pageIndex] = ratio
                        ratio
                    }
                }.getOrNull()
            }
        }
    }

    suspend fun renderPage(
        pageIndex: Int,
        targetWidthPx: Int,
        rotationDeg: Int = 0,
    ): ImageBitmap? {
        if (pageIndex !in 0 until pageCount) return null
        val clampedWidth = targetWidthPx.coerceIn(360, 1600)
        val cacheKey = "$pageIndex:$clampedWidth:$rotationDeg"
        synchronized(pageCache) { pageCache.get(cacheKey) }?.let { return it }

        return renderMutex.withLock {
            synchronized(pageCache) { pageCache.get(cacheKey) }?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val rawW = page.width.coerceAtLeast(1)
                        val rawH = page.height.coerceAtLeast(1)
                        aspectRatioCache[pageIndex] = rawW.toFloat() / rawH.toFloat()

                        val swapAxes = rotationDeg % 180 != 0
                        val aspect = if (swapAxes) rawH.toFloat() / rawW.toFloat() else rawW.toFloat() / rawH.toFloat()
                        val bmpW = clampedWidth
                        val bmpH = (bmpW / aspect).roundToInt().coerceIn(360, 2600)

                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(AndroidColor.WHITE)

                        val matrix = if (rotationDeg % 360 != 0) {
                            android.graphics.Matrix().apply {
                                val sx = if (swapAxes) bmpH.toFloat() / rawW.toFloat() else bmpW.toFloat() / rawW.toFloat()
                                val sy = if (swapAxes) bmpW.toFloat() / rawH.toFloat() else bmpH.toFloat() / rawH.toFloat()
                                postScale(sx, sy)
                                when ((rotationDeg % 360 + 360) % 360) {
                                    90 -> {
                                        postRotate(90f)
                                        postTranslate(bmpW.toFloat(), 0f)
                                    }
                                    180 -> {
                                        postRotate(180f)
                                        postTranslate(bmpW.toFloat(), bmpH.toFloat())
                                    }
                                    270 -> {
                                        postRotate(270f)
                                        postTranslate(0f, bmpH.toFloat())
                                    }
                                }
                            }
                        } else {
                            null
                        }

                        page.render(
                            bmp,
                            null,
                            matrix,
                            PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY,
                        )
                        val imageBitmap = bmp.asImageBitmap()
                        synchronized(pageCache) { pageCache.put(cacheKey, imageBitmap) }
                        imageBitmap
                    }
                }.getOrNull()
            }
        }
    }

    override fun close() {
        synchronized(pageCache) { pageCache.evictAll() }
        runCatching { renderer.close() }
        runCatching { pfd.close() }
        runCatching { streamSource?.close() }
    }
}

val LocalActivePdfDocument = compositionLocalOf<ActivePdfDocument?> { null }

@Immutable
data class OfflineStorageSnapshot(
    val cachedPdfIds: Set<String> = emptySet(),
    val cachedPdfSizes: Map<String, Long> = emptyMap(),
    val downloadRecords: Map<String, BookDownloadRecord> = emptyMap(),
    val totalBytes: Long = 0L,
)

object PdfInvertColorFilters {
    private val CLASSIC_MATRIX = floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    )

    // Soft slate inversion: bright white turns into deep #0F172A, black text turns into #E8EEF5
    private val SMART_DARK_MATRIX = floatArrayOf(
        -0.88f, 0f, 0f, 0f, 238f,
        0f, -0.85f, 0f, 0f, 240f,
        0f, 0f, -0.80f, 0f, 245f,
        0f, 0f, 0f, 1f, 0f,
    )

    private val SEPIA_TINT_MATRIX = floatArrayOf(
        0.97f, 0f, 0f, 0f, 6f,
        0f, 0.91f, 0f, 0f, 2f,
        0f, 0f, 0.78f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    fun resolve(invertMode: PdfInvertMode, readerTheme: ReaderTheme): ColorFilter? = when (invertMode) {
        PdfInvertMode.CLASSIC -> ColorFilter.colorMatrix(ColorMatrix(CLASSIC_MATRIX))
        PdfInvertMode.SMART -> ColorFilter.colorMatrix(ColorMatrix(SMART_DARK_MATRIX))
        PdfInvertMode.OFF -> if (readerTheme == ReaderTheme.SEPIA) {
            ColorFilter.colorMatrix(ColorMatrix(SEPIA_TINT_MATRIX))
        } else {
            null
        }
    }
}

object PdfColorFilters {
    fun isDarkChrome(readerTheme: ReaderTheme, invertMode: PdfInvertMode): Boolean =
        readerTheme == ReaderTheme.SLATE ||
            readerTheme == ReaderTheme.DARK ||
            invertMode != PdfInvertMode.OFF

    fun canvasBackgroundColor(readerTheme: ReaderTheme, invertMode: PdfInvertMode): Color = when {
        invertMode != PdfInvertMode.OFF || readerTheme == ReaderTheme.DARK -> Color(0xFF070A12)
        readerTheme == ReaderTheme.SLATE -> Color(0xFF1E293B)
        readerTheme == ReaderTheme.SEPIA -> Color(0xFFEDE0C8)
        else -> Color(0xFFE2E8F0)
    }

    fun pageSurfaceColor(readerTheme: ReaderTheme, invertMode: PdfInvertMode): Color = when {
        invertMode != PdfInvertMode.OFF || readerTheme == ReaderTheme.DARK -> Color(0xFF0F172A)
        readerTheme == ReaderTheme.SLATE -> Color(0xFF334155)
        readerTheme == ReaderTheme.SEPIA -> Color(0xFFF6E8CF)
        else -> Color(0xFFFFFFFF)
    }

    fun buildColorFilter(readerTheme: ReaderTheme, invertMode: PdfInvertMode): ColorFilter? =
        PdfInvertColorFilters.resolve(invertMode, readerTheme)
}

object PdfPageCacheEngine {
    private const val OFFLINE_BOOKS_DIR = "openshelf_downloads"

    fun offlineDir(context: Context): File =
        File(context.applicationContext.filesDir, OFFLINE_BOOKS_DIR).apply { mkdirs() }

    fun offlinePdfFile(context: Context, bookId: String): File =
        File(offlineDir(context), "${safeId(bookId)}.pdf")

    private fun offlineMetaFile(context: Context, bookId: String): File =
        File(offlineDir(context), "${safeId(bookId)}.meta.json")

    suspend fun openLocalFile(
        sessionKey: String,
        file: File,
    ): ActivePdfDocument = withContext(Dispatchers.IO) {
        val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        val renderer = PdfRenderer(pfd)
        ActivePdfDocument(sessionKey = sessionKey, pfd = pfd, renderer = renderer)
    }

    suspend fun openStreamingSource(
        sessionKey: String,
        streamSource: PdfGateRangeStreamSource,
    ): ActivePdfDocument = withContext(Dispatchers.IO) {
        val pfd = streamSource.openParcelFileDescriptor()
        val renderer = PdfRenderer(pfd)
        ActivePdfDocument(
            sessionKey = sessionKey,
            pfd = pfd,
            renderer = renderer,
            streamSource = streamSource,
        )
    }

    suspend fun scanOfflineStorage(context: Context): OfflineStorageSnapshot = withContext(Dispatchers.IO) {
        val dir = offlineDir(context)
        val files = dir.listFiles() ?: return@withContext OfflineStorageSnapshot()
        val ids = LinkedHashSet<String>()
        val sizes = LinkedHashMap<String, Long>()
        val records = LinkedHashMap<String, BookDownloadRecord>()
        var total = 0L

        for (file in files) {
            if (!file.isFile) continue
            if (file.name.endsWith(".pdf")) {
                val id = file.name.removeSuffix(".pdf")
                val len = file.length()
                if (len <= 0L) continue
                ids.add(id)
                sizes[id] = len
                total += len
                val metaBook = readBookMeta(File(dir, "$id.meta.json"), fallbackId = id, sizeBytes = len, localPath = file.absolutePath)
                records[id] = BookDownloadRecord(
                    book = metaBook,
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = len,
                    totalBytes = len,
                    localFilePath = file.absolutePath,
                    updatedAtMillis = file.lastModified(),
                )
            } else if (file.name.endsWith(".part")) {
                val id = file.name.removeSuffix(".part")
                if (!ids.contains(id)) {
                    val metaBook = readBookMeta(File(dir, "$id.meta.json"), fallbackId = id, sizeBytes = file.length(), localPath = null)
                    records[id] = BookDownloadRecord(
                        book = metaBook,
                        status = DownloadStatus.PAUSED,
                        downloadedBytes = file.length(),
                        totalBytes = metaBook.sizeBytes,
                        partFilePath = file.absolutePath,
                        updatedAtMillis = file.lastModified(),
                    )
                }
            }
        }

        OfflineStorageSnapshot(
            cachedPdfIds = ids,
            cachedPdfSizes = sizes,
            downloadRecords = records,
            totalBytes = total,
        )
    }

    suspend fun downloadBookOffline(
        context: Context,
        book: Book,
        accessToken: String,
        workerClient: OpenShelfWorkerClient,
        http: BoooqdHttpClient,
        preAcquiredTicket: PdfTicket? = null,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val destFile = offlinePdfFile(context, book.id)
        if (destFile.exists() && destFile.length() > 0L) {
            writeBookMeta(offlineMetaFile(context, book.id), book.copy(localFilePath = destFile.absolutePath))
            onProgress(destFile.length(), destFile.length())
            return@withContext destFile
        }

        val ticket = preAcquiredTicket ?: workerClient.requestPdfTicket(
            bookId = book.id,
            scope = "download",
            accessToken = accessToken,
        )
        writeBookMeta(offlineMetaFile(context, book.id), book)

        val partFile = File(offlineDir(context), "${safeId(book.id)}.part")
        var downloaded = if (partFile.exists()) partFile.length() else 0L
        val expectedTotal = ticket.sizeBytes?.takeIf { it > 0L } ?: book.sizeBytes.takeIf { it > 0L } ?: -1L
        val chunkCap = ticket.maxChunkBytes.coerceIn(256L * 1024L, 1024L * 1024L)
        val reqInfo = PdfGateRangeStreamSource.getCleanReadRequest(ticket)

        onProgress(downloaded, maxOf(downloaded, expectedTotal))

        FileOutputStream(partFile, downloaded > 0L).use { fos ->
            var knownTotal = expectedTotal
            while (knownTotal <= 0L || downloaded < knownTotal) {
                val rangeEnd = if (knownTotal > 0L) {
                    minOf(knownTotal - 1L, downloaded + chunkCap - 1L)
                } else {
                    downloaded + chunkCap - 1L
                }
                val req = Request.Builder()
                    .url(reqInfo.url)
                    .header("Range", "bytes=$downloaded-$rangeEnd")
                    .apply {
                        if (!reqInfo.ticketHeaderToken.isNullOrBlank()) {
                            header("X-Read-Ticket", reqInfo.ticketHeaderToken)
                        }
                    }
                    .get()
                    .build()

                val bytes = http.executeRaw(req, http.transferClient).use { res ->
                    if (res.code !in listOf(200, 206)) {
                        throw AppApiException(res.code, message = "অফলাইন ডাউনলোড ব্যর্থ হয়েছে (${res.code})।")
                    }
                    if (knownTotal <= 0L) {
                        val crTotal = res.header("Content-Range")
                            ?.substringAfterLast('/', "")
                            ?.trim()
                            ?.toLongOrNull()
                        val cl = res.header("Content-Length")?.trim()?.toLongOrNull()
                        knownTotal = crTotal ?: if (res.code == 200 && cl != null) cl else -1L
                    }
                    val buf = res.body?.bytes() ?: ByteArray(0)
                    if (res.code == 200 && downloaded > 0L && downloaded < buf.size) {
                        buf.copyOfRange(downloaded.toInt(), buf.size)
                    } else {
                        buf
                    }
                }

                if (bytes.isEmpty()) break
                fos.write(bytes)
                downloaded += bytes.size
                onProgress(downloaded, if (knownTotal > 0L) knownTotal else downloaded)
                if (knownTotal <= 0L && bytes.size < chunkCap) break
            }
            fos.flush()
        }

        if (!partFile.exists() || partFile.length() <= 0L) {
            throw AppApiException(500, message = "ডাউনলোড করা ফাইল খালি।")
        }

        // Verify SHA-256 checksum when provided by ticket
        val expectedSha = ticket.sha256?.trim()?.lowercase()?.takeIf { it.length == 64 }
        if (expectedSha != null) {
            val digest = MessageDigest.getInstance("SHA-256")
            partFile.inputStream().use { input ->
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buffer)
                    if (read <= 0) break
                    digest.update(buffer, 0, read)
                }
            }
            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (actualSha != expectedSha) {
                partFile.delete()
                throw AppApiException(422, message = "ডাউনলোড ফাইল যাচাইকরণ ব্যর্থ হয়েছে (SHA-256)।")
            }
        }

        if (destFile.exists()) destFile.delete()
        partFile.renameTo(destFile)
        writeBookMeta(offlineMetaFile(context, book.id), book.copy(sizeBytes = destFile.length(), localFilePath = destFile.absolutePath))
        destFile
    }

    suspend fun deleteOfflineBook(context: Context, bookId: String) = withContext(Dispatchers.IO) {
        offlinePdfFile(context, bookId).delete()
        File(offlineDir(context), "${safeId(bookId)}.part").delete()
        offlineMetaFile(context, bookId).delete()
    }

    suspend fun clearAllOfflineBooks(context: Context) = withContext(Dispatchers.IO) {
        offlineDir(context).listFiles()?.forEach { runCatching { it.delete() } }
    }

    private fun writeBookMeta(file: File, book: Book) {
        val obj = JSONObject()
            .put("id", book.id)
            .put("title", book.title)
            .put("author", book.author)
            .put("category", book.category)
            .put("pages", book.pages ?: 0)
            .put("sizeBytes", book.sizeBytes)
            .put("coverUrl", book.coverUrl)
            .put("language", book.language)
        runCatching { file.writeText(obj.toString()) }
    }

    private fun readBookMeta(
        file: File,
        fallbackId: String,
        sizeBytes: Long,
        localPath: String?,
    ): Book {
        if (!file.exists()) {
            return Book(
                id = fallbackId,
                title = "Offline PDF",
                author = "",
                category = "",
                sizeBytes = sizeBytes,
                localFilePath = localPath,
            )
        }
        return runCatching {
            val o = JSONObject(file.readText())
            Book(
                id = o.optString("id", fallbackId).ifBlank { fallbackId },
                title = o.optString("title", "Offline PDF").ifBlank { "Offline PDF" },
                author = o.optString("author", ""),
                category = o.optString("category", ""),
                pages = o.optInt("pages", 0).takeIf { it > 0 },
                sizeBytes = o.optLong("sizeBytes", sizeBytes).takeIf { it > 0L } ?: sizeBytes,
                coverUrl = o.optString("coverUrl", "").takeIf { it.isNotBlank() && it != "null" },
                language = o.optString("language", "bn"),
                localFilePath = localPath,
            )
        }.getOrElse {
            Book(
                id = fallbackId,
                title = "Offline PDF",
                author = "",
                category = "",
                sizeBytes = sizeBytes,
                localFilePath = localPath,
            )
        }
    }

    private fun safeId(bookId: String): String =
        bookId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
}
