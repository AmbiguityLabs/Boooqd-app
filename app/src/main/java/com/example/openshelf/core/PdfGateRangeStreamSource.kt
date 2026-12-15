package com.example.openshelf.core

import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.system.ErrnoException
import android.system.OsConstants
import androidx.annotation.RequiresApi
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.data.OpenShelfApiException
import com.example.openshelf.model.PdfTicket
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Collections
import java.util.LinkedHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * On-demand HTTP `Range` chunk streamer built specifically for Cloudflare Worker `PDFGate v5.1.1`.
 *
 * Instead of downloading the entire 10–100 MB PDF upfront before opening the reader:
 * 1. Requests aligned 256 KB blocks (`<= ticket.maxChunkBytes`, fitting inside PDFGate's 1 MB L1 RAM cache).
 * 2. Caches fetched blocks in an in-memory LRU (16 MB) AND a per-book sparse disk block directory so each
 *    byte range is fetched over the network at most once.
 * 3. Exposes a virtual seekable [ParcelFileDescriptor] via [StorageManager.openProxyFileDescriptor] (API 26+)
 *    directly to Android's native `PdfRenderer` / PDFium, so Page 1 opens in <1 second by streaming only
 *    the header, xref trailer, and Page 1 objects.
 * 4. Automatically refreshes expired `read` tickets on HTTP 401/403/410 mid-session.
 */
class PdfGateRangeStreamSource(
    private val bookId: String,
    private val httpClient: OkHttpClient,
    private val blocksRootDir: File,
    initialTicket: PdfTicket? = null,
    private val directUrl: String? = null,
    private val accessTokenProvider: () -> String? = { null },
    private val ticketRefresher: (suspend () -> PdfTicket)? = null,
) : Closeable {

    companion object {
        const val DEFAULT_BLOCK_SIZE: Int = 256 * 1024 // 256 KB — fast first paint, 100% aligned with PDFGate L1 RAM
        const val MIN_BLOCK_SIZE: Int = 64 * 1024
        const val MAX_BLOCK_SIZE: Int = 1024 * 1024
        private const val MAX_MEMORY_BLOCKS: Int = 64 // 64 * 256 KB = 16 MB RAM LRU

        /**
         * Chooses a block size that never exceeds PDFGate's `max_chunk_bytes` limit.
         */
        fun chooseBlockSize(maxChunkBytes: Long?): Int {
            val serverCap = (maxChunkBytes ?: MAX_BLOCK_SIZE.toLong())
                .coerceIn(MIN_BLOCK_SIZE.toLong(), MAX_BLOCK_SIZE.toLong())
                .toInt()
            return minOf(DEFAULT_BLOCK_SIZE, serverCap)
        }

        /**
         * Computes the inclusive HTTP `Range` byte bounds `[start, end]` for [blockIndex].
         */
        fun computeBlockRange(
            blockIndex: Int,
            blockSize: Int,
            knownTotalSize: Long?,
        ): Pair<Long, Long> {
            val safeIndex = blockIndex.coerceAtLeast(0).toLong()
            val start = safeIndex * blockSize.toLong()
            val rawEnd = start + blockSize.toLong() - 1L
            val end = if (knownTotalSize != null && knownTotalSize > 0L) {
                minOf(rawEnd, knownTotalSize - 1L).coerceAtLeast(start)
            } else {
                rawEnd
            }
            return start to end
        }

        /**
         * Pure multi-block reader used by `ProxyFileDescriptorCallback.onRead` and unit-tested directly.
         */
        fun readRangeIntoBuffer(
            offset: Long,
            size: Int,
            dest: ByteArray,
            totalSize: Long,
            blockSize: Int,
            loadBlock: (blockIndex: Int) -> ByteArray,
        ): Int {
            if (size <= 0 || offset < 0L || offset >= totalSize || dest.isEmpty()) return 0
            val toRead = minOf(size.toLong(), dest.size.toLong(), totalSize - offset).toInt()
            if (toRead <= 0) return 0

            var copied = 0
            var cursor = offset
            while (copied < toRead) {
                val blockIdx = (cursor / blockSize.toLong()).toInt()
                val offsetInBlock = (cursor % blockSize.toLong()).toInt()
                val blockBytes = loadBlock(blockIdx)
                if (offsetInBlock >= blockBytes.size) break
                val available = blockBytes.size - offsetInBlock
                val chunk = minOf(toRead - copied, available)
                if (chunk <= 0) break
                System.arraycopy(blockBytes, offsetInBlock, dest, copied, chunk)
                copied += chunk
                cursor += chunk.toLong()
            }
            return copied
        }

        fun hasValidPdfHeader(bytes: ByteArray): Boolean {
            if (bytes.size < 5) return false
            val limit = minOf(bytes.size - 5, 1024)
            for (i in 0..limit) {
                if (bytes[i] == '%'.code.toByte() &&
                    bytes[i + 1] == 'P'.code.toByte() &&
                    bytes[i + 2] == 'D'.code.toByte() &&
                    bytes[i + 3] == 'F'.code.toByte() &&
                    bytes[i + 4] == '-'.code.toByte()
                ) {
                    return true
                }
            }
            return false
        }
    }

    @Volatile
    private var activeTicket: PdfTicket? = initialTicket

    @Volatile
    private var totalSizeBytes: Long = initialTicket?.sizeBytes?.takeIf { it > 0L } ?: -1L

    val blockSize: Int = chooseBlockSize(initialTicket?.maxChunkBytes)

    private val closed = AtomicBoolean(false)
    private val networkBytesCounter = AtomicLong(0L)

    @Volatile
    private var handlerThread: HandlerThread? = null

    private val blockLocks = ConcurrentHashMap<Int, Any>()

    // 16 MB bounded in-memory LRU of fetched blocks
    private val memoryCache: MutableMap<Int, ByteArray> = Collections.synchronizedMap(
        object : LinkedHashMap<Int, ByteArray>(32, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ByteArray>?): Boolean {
                return size > MAX_MEMORY_BLOCKS
            }
        }
    )

    private val bookBlockDir: File by lazy {
        val safeBookId = bookId.replace(Regex("""[^A-Za-z0-9_\-]"""), "_").take(48)
        val shaTag = activeTicket?.sha256?.take(10)?.replace(Regex("""[^A-Za-z0-9]"""), "").orEmpty()
        val dirName = if (shaTag.isNotEmpty()) "${safeBookId}_${shaTag}_${blockSize}" else "${safeBookId}_${blockSize}"
        File(blocksRootDir, dirName).apply { mkdirs() }
    }

    val totalSize: Long
        get() = totalSizeBytes

    val streamedNetworkBytes: Long
        get() = networkBytesCounter.get()

    /**
     * Fetches Block 0 to verify `%PDF-` header & resolve exact [totalSize], then warms the trailer
     * (last block) so PDFium's `xref` parse completes instantaneously.
     */
    fun initializeAndWarmTrailer() {
        val block0 = getOrFetchBlock(0)
        if (!hasValidPdfHeader(block0)) {
            throw IOException("Invalid PDF header received from PDFGate stream.")
        }
        if (totalSizeBytes <= 0L) {
            totalSizeBytes = block0.size.toLong()
        }
        // Warm the last block (trailer + xref table) so PdfRenderer(pfd) opens with zero stall
        if (totalSizeBytes > blockSize.toLong()) {
            val lastBlockIndex = ((totalSizeBytes - 1L) / blockSize.toLong()).toInt()
            if (lastBlockIndex > 0) {
                runCatching { getOrFetchBlock(lastBlockIndex) }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun openProxyParcelFileDescriptor(context: Context): ParcelFileDescriptor {
        check(!closed.get()) { "PdfGateRangeStreamSource is already closed" }
        if (totalSizeBytes <= 0L) {
            initializeAndWarmTrailer()
        }
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
        val thread = HandlerThread("boooqd-pdf-stream-${bookId.take(8)}").apply { start() }
        handlerThread = thread
        val handler = Handler(thread.looper)

        val callback = object : ProxyFileDescriptorCallback() {
            override fun onGetSize(): Long {
                val sz = totalSizeBytes
                if (sz <= 0L) {
                    throw ErrnoException("onGetSize", OsConstants.EIO)
                }
                return sz
            }

            override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                if (closed.get()) {
                    throw ErrnoException("onRead", OsConstants.EBADF)
                }
                val sz = totalSizeBytes
                if (sz <= 0L) {
                    throw ErrnoException("onRead", OsConstants.EIO)
                }
                return try {
                    readRangeIntoBuffer(
                        offset = offset,
                        size = size,
                        dest = data,
                        totalSize = sz,
                        blockSize = blockSize,
                        loadBlock = ::getOrFetchBlock,
                    )
                } catch (e: Throwable) {
                    throw ErrnoException("onRead", OsConstants.EIO, e)
                }
            }

            override fun onRelease() {
                close()
            }
        }

        return try {
            storageManager.openProxyFileDescriptor(
                ParcelFileDescriptor.MODE_READ_ONLY,
                callback,
                handler,
            )
        } catch (t: Throwable) {
            close()
            throw t
        }
    }

    internal fun getOrFetchBlock(blockIndex: Int): ByteArray {
        memoryCache[blockIndex]?.let { return it }

        val lock = blockLocks.computeIfAbsent(blockIndex) { Any() }
        synchronized(lock) {
            memoryCache[blockIndex]?.let { return it }

            val diskFile = File(bookBlockDir, "b_$blockIndex.bin")
            if (diskFile.exists() && diskFile.length() > 0L) {
                val cachedBytes = runCatching { diskFile.readBytes() }.getOrNull()
                if (cachedBytes != null && cachedBytes.isNotEmpty()) {
                    memoryCache[blockIndex] = cachedBytes
                    return cachedBytes
                }
            }

            val fetched = fetchBlockWithRetry(blockIndex)
            memoryCache[blockIndex] = fetched
            writeBlockAtomically(diskFile, fetched)
            return fetched
        }
    }

    private fun writeBlockAtomically(target: File, bytes: ByteArray) {
        runCatching {
            val tmp = File(target.parentFile, "${target.name}.tmp")
            FileOutputStream(tmp).use { it.write(bytes) }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun fetchBlockWithRetry(blockIndex: Int): ByteArray {
        var didRefreshTicket = false
        while (true) {
            try {
                return fetchBlockOnce(blockIndex)
            } catch (e: OpenShelfApiException) {
                if (e.statusCode in listOf(401, 403, 410) && !didRefreshTicket && ticketRefresher != null) {
                    didRefreshTicket = true
                    val refreshed = runBlocking { ticketRefresher.invoke() }
                    activeTicket = refreshed
                    if (totalSizeBytes <= 0L && (refreshed.sizeBytes ?: 0L) > 0L) {
                        totalSizeBytes = refreshed.sizeBytes!!
                    }
                    continue
                }
                throw e
            }
        }
    }

    private fun fetchBlockOnce(blockIndex: Int): ByteArray {
        val knownTotal = totalSizeBytes.takeIf { it > 0L }
        val (start, end) = computeBlockRange(blockIndex, blockSize, knownTotal)

        val ticket = activeTicket
        if (ticket != null) {
            val resolvedRawUrl = OpenShelfApiClient.resolveWorkerUrl(ticket.url)
            val cleanReq = OpenShelfApiClient.extractCleanTicketRequest(resolvedRawUrl, ticket.token)
            val primaryHeaders = if (!cleanReq.ticketToken.isNullOrBlank()) {
                mapOf("X-Read-Ticket" to cleanReq.ticketToken)
            } else {
                emptyMap()
            }
            try {
                return executeRangeRequest(cleanReq.cleanUrl, primaryHeaders, start, end, blockIndex)
            } catch (e: OpenShelfApiException) {
                if (e.statusCode != 401 && e.statusCode != 403) throw e
                val cleanAuth = accessTokenProvider()?.trim()?.takeIf { it.isNotBlank() }
                val canAttachBearer = cleanAuth != null && OpenShelfApiClient.isWorkerDomainUrl(resolvedRawUrl)
                val hasDiff = (cleanReq.cleanUrl != resolvedRawUrl) || canAttachBearer
                if (!hasDiff) throw e

                val fallbackHeaders = LinkedHashMap<String, String>(primaryHeaders)
                if (canAttachBearer && cleanAuth != null) {
                    fallbackHeaders["Authorization"] = "Bearer $cleanAuth"
                }
                return executeRangeRequest(resolvedRawUrl, fallbackHeaders, start, end, blockIndex)
            }
        }

        val url = directUrl?.takeIf { it.isNotBlank() }
            ?: throw IOException("No PDF stream URL or ticket available")
        return executeRangeRequest(url, emptyMap(), start, end, blockIndex)
    }

    private fun executeRangeRequest(
        url: String,
        headers: Map<String, String>,
        start: Long,
        end: Long,
        blockIndex: Int,
    ): ByteArray {
        val reqBuilder = Request.Builder()
            .url(url)
            .header("Range", "bytes=$start-$end")
            .header("Accept", "application/pdf, application/octet-stream, */*")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) {
                val errBody = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                throw OpenShelfApiException(
                    resp.code,
                    errBody.ifBlank { "PDF stream chunk HTTP ${resp.code}" },
                )
            }
            val bodyBytes = resp.body?.bytes()
                ?: throw IOException("Empty PDF stream response for block $blockIndex")
            networkBytesCounter.addAndGet(bodyBytes.size.toLong())

            if (resp.code == 206) {
                val rangeTotal = OpenShelfApiClient.parseContentRangeTotal(resp.header("Content-Range"))
                if (rangeTotal != null && rangeTotal > 0L) {
                    totalSizeBytes = rangeTotal
                }
                return bodyBytes
            }

            // 200 OK fallback (e.g., direct public host that ignores Range headers)
            if (resp.code == 200) {
                totalSizeBytes = bodyBytes.size.toLong()
                // Split into blocks in cache so subsequent reads never re-download!
                var idx = 0
                var pos = 0
                while (pos < bodyBytes.size) {
                    val sliceEnd = minOf(pos + blockSize, bodyBytes.size)
                    val slice = bodyBytes.copyOfRange(pos, sliceEnd)
                    memoryCache[idx] = slice
                    writeBlockAtomically(File(bookBlockDir, "b_$idx.bin"), slice)
                    pos = sliceEnd
                    idx++
                }
                return memoryCache[blockIndex]
                    ?: throw IOException("Block $blockIndex out of bounds for 200 OK response")
            }

            throw IOException("Unexpected HTTP status ${resp.code} while streaming PDF block $blockIndex")
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        memoryCache.clear()
        val t = handlerThread
        handlerThread = null
        runCatching { t?.quitSafely() }
    }
}
