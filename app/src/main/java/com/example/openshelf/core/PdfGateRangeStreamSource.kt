package com.example.openshelf.core

import android.content.ComponentCallbacks2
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
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.Collections
import java.util.LinkedHashMap
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/**
 * On-demand HTTP `Range` chunk streamer built specifically for Cloudflare Worker `PDFGate v6.0.0`.
 *
 * Instead of downloading the entire 10–100 MB PDF upfront before opening the reader:
 * 1. Requests aligned 512 KB blocks (`<= ticket.maxChunkBytes`, fitting inside PDFGate's 1 MB `READ_CHUNK_MB`)
 *    and prefetches the next 2 blocks asynchronously so page turns stay instant.
 * 2. Caches fetched blocks in an in-memory LRU (16 MB) AND a per-book sparse disk block directory so each
 *    byte range is fetched over the network at most once.
 * 3. Exposes a virtual seekable [ParcelFileDescriptor] via [StorageManager.openProxyFileDescriptor] (API 26+)
 *    directly to Android's native `PdfRenderer` / PDFium, so Page 1 opens rapidly by fetching header and
 *    trailer in parallel.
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
        const val DEFAULT_BLOCK_SIZE: Int = 512 * 1024 // 512 KB — fast initial open while aligned under PDFGate v5.3.0 2 MB edge cache
        const val MIN_BLOCK_SIZE: Int = 64 * 1024
        const val MAX_BLOCK_SIZE: Int = 2 * 1024 * 1024
        private val SAFE_BOOK_ID_REGEX = Regex("""[^A-Za-z0-9_\-]""")
        private val SAFE_SHA_TAG_REGEX = Regex("""[^A-Za-z0-9]""")
        private val registryLock = Any()
        private val activeSources: MutableSet<PdfGateRangeStreamSource> =
            Collections.newSetFromMap(WeakHashMap())

        private val SHARED_PREFETCH_EXECUTOR: ExecutorService by lazy(LazyThreadSafetyMode.PUBLICATION) {
            val threads = HardwareProfile.snapshot().streamPrefetchThreads
            Executors.newFixedThreadPool(threads) { runnable ->
                Thread(runnable, "boooqd-pdf-prefetch").apply { isDaemon = true }
            }
        }

        fun trimAllMemory(level: Int) {
            val snapshot = synchronized(registryLock) { activeSources.toList() }
            for (src in snapshot) {
                src.trimMemory(level)
            }
        }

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

        fun isTransientRetryStatus(code: Int): Boolean =
            code == 408 || code == 429 || code in 500..599

        fun parseUnsatisfiableTotal(contentRange: String?): Long? {
            if (contentRange.isNullOrBlank()) return null
            return OpenShelfApiClient.parseContentRangeTotal(contentRange)?.takeIf { it > 0L }
        }
    }

    @Volatile
    private var activeTicket: PdfTicket? = initialTicket

    @Volatile
    private var totalSizeBytes: Long = initialTicket?.sizeBytes?.takeIf { it > 0L } ?: -1L

    val blockSize: Int = chooseBlockSize(initialTicket?.maxChunkBytes)
    private val closeSignal = Object()

    private fun waitRetryOrClosed(delayMs: Long) {
        if (closed.get() || delayMs <= 0L) return
        synchronized(closeSignal) {
            if (!closed.get()) {
                runCatching { closeSignal.wait(delayMs) }
            }
        }
    }

    private val closed = AtomicBoolean(false)
    private val networkBytesCounter = AtomicLong(0L)

    @Volatile
    private var handlerThread: HandlerThread? = null

    private val streamHttpClient: OkHttpClient = httpClient.newBuilder()
        .cache(null)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private val blockStripes = Array(64) { Any() }
    private val prefetchInFlight = ConcurrentHashMap.newKeySet<Int>()
    private val ticketRefreshLock = Any()

    private val hardwareCaps: HardwareCapabilities = HardwareProfile.snapshot()
    private val maxMemoryBytes: Long = hardwareCaps.streamBlockMemoryBytes

    // Hardware-scaled byte-budgeted in-memory LRU of fetched blocks
    private val memoryCacheLock = Any()
    private var memoryCacheBytes: Long = 0L
    private val memoryCache = LinkedHashMap<Int, ByteArray>(32, 0.75f, true)

    init {
        synchronized(registryLock) {
            activeSources.add(this)
        }
    }

    private fun getCachedBlock(blockIndex: Int): ByteArray? = synchronized(memoryCacheLock) {
        memoryCache[blockIndex]
    }

    private fun hasCachedBlock(blockIndex: Int): Boolean = synchronized(memoryCacheLock) {
        memoryCache.containsKey(blockIndex)
    }

    private fun putCachedBlock(blockIndex: Int, bytes: ByteArray) {
        synchronized(memoryCacheLock) {
            val prev = memoryCache.put(blockIndex, bytes)
            if (prev != null) {
                memoryCacheBytes -= prev.size.toLong()
            }
            memoryCacheBytes += bytes.size.toLong()
            evictToBudgetLocked(maxMemoryBytes)
        }
    }

    private fun evictToBudgetLocked(budgetBytes: Long) {
        if (memoryCacheBytes <= budgetBytes || memoryCache.size <= 1) return
        val it = memoryCache.entries.iterator()
        while (it.hasNext() && memoryCacheBytes > budgetBytes && memoryCache.size > 1) {
            val evicted = it.next()
            memoryCacheBytes -= evicted.value.size.toLong()
            it.remove()
        }
    }

    fun trimMemory(level: Int) {
        if (closed.get()) return
        synchronized(memoryCacheLock) {
            when {
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> {
                    memoryCache.clear()
                    memoryCacheBytes = 0L
                }
                level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                    level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                    evictToBudgetLocked(maxMemoryBytes / 4L)
                }
                else -> {
                    evictToBudgetLocked(maxMemoryBytes / 2L)
                }
            }
        }
    }

    private fun clearCachedBlocks() {
        synchronized(memoryCacheLock) {
            memoryCache.clear()
            memoryCacheBytes = 0L
        }
    }

    private val bookBlockDir: File by lazy {
        val safeBookId = bookId.replace(SAFE_BOOK_ID_REGEX, "_").take(48)
        val shaTag = activeTicket?.sha256?.take(10)?.replace(SAFE_SHA_TAG_REGEX, "").orEmpty()
        val dirName = if (shaTag.isNotEmpty()) "${safeBookId}_${shaTag}_${blockSize}" else "${safeBookId}_${blockSize}"
        File(blocksRootDir, dirName).apply {
            mkdirs()
            runCatching { setLastModified(System.currentTimeMillis()) }
        }
    }

    val totalSize: Long
        get() = totalSizeBytes

    val streamedNetworkBytes: Long
        get() = networkBytesCounter.get()

    /**
     * Fetches Block 0 to verify `%PDF-` header & resolve exact [totalSize], while concurrently warming
     * the trailer (last block) when total size is already known so PDFium's `xref` parse completes fast.
     */
    fun initializeAndWarmTrailer() {
        val knownSize = totalSizeBytes
        val precomputedLastIdx = if (knownSize > blockSize.toLong()) {
            ((knownSize - 1L) / blockSize.toLong()).toInt()
        } else {
            0
        }

        val lastBlockFuture = if (precomputedLastIdx > 0 && !closed.get()) {
            runCatching {
                SHARED_PREFETCH_EXECUTOR.submit<Unit> {
                    if (!closed.get()) {
                        runCatching { getOrFetchBlock(precomputedLastIdx, triggerPrefetch = false) }
                    }
                }
            }.getOrNull()
        } else {
            null
        }

        var block0 = getOrFetchBlock(0, triggerPrefetch = true)
        if (!hasValidPdfHeader(block0)) {
            // Evict potentially corrupt cached block 0 from an aborted write/cache and re-fetch cleanly
            synchronized(blockStripes[0]) {
                synchronized(memoryCacheLock) {
                    memoryCache.remove(0)?.let { memoryCacheBytes -= it.size.toLong() }
                }
                runCatching { File(bookBlockDir, "b_0.bin").delete() }
            }
            block0 = getOrFetchBlock(0, triggerPrefetch = true)
            if (!hasValidPdfHeader(block0)) {
                throw IOException("This file seems damaged or isn't a valid PDF.")
            }
        }
        if (totalSizeBytes <= 0L) {
            totalSizeBytes = block0.size.toLong()
        }

        val finalLastIdx = if (totalSizeBytes > blockSize.toLong()) {
            ((totalSizeBytes - 1L) / blockSize.toLong()).toInt()
        } else {
            0
        }

        if (finalLastIdx > 0) {
            if (lastBlockFuture != null && finalLastIdx == precomputedLastIdx) {
                runCatching { lastBlockFuture.get(4, TimeUnit.SECONDS) }
            } else {
                runCatching { getOrFetchBlock(finalLastIdx, triggerPrefetch = false) }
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
                        loadBlock = { idx -> getOrFetchBlock(idx, triggerPrefetch = true) },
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

    internal fun getOrFetchBlock(blockIndex: Int, triggerPrefetch: Boolean = true): ByteArray {
        getCachedBlock(blockIndex)?.let { cached ->
            if (triggerPrefetch) prefetchNextBlocks(blockIndex)
            return cached
        }

        val lock = blockStripes[blockIndex and 63]
        val resolved = synchronized(lock) {
            getCachedBlock(blockIndex)?.let { return@synchronized it }

            val diskFile = File(bookBlockDir, "b_$blockIndex.bin")
            val diskLen = if (diskFile.exists()) diskFile.length() else 0L
            val maxValidBlockBytes = (blockSize.toLong() * 2L).coerceAtLeast(4L * 1024L * 1024L)
            if (diskLen in 1L..maxValidBlockBytes) {
                val cachedBytes = runCatching { diskFile.readBytes() }.getOrNull()
                if (cachedBytes != null && cachedBytes.isNotEmpty()) {
                    putCachedBlock(blockIndex, cachedBytes)
                    return@synchronized cachedBytes
                }
            } else if (diskLen > maxValidBlockBytes) {
                runCatching { diskFile.delete() }
            }

            val fetched = fetchBlockWithRetry(blockIndex)
            putCachedBlock(blockIndex, fetched)
            writeBlockAtomically(diskFile, fetched)
            fetched
        }
        if (triggerPrefetch) {
            prefetchNextBlocks(blockIndex)
        }
        return resolved
    }

    private fun prefetchNextBlocks(currentBlockIndex: Int) {
        if (closed.get()) return
        val sz = totalSizeBytes
        val maxIdx = if (sz > 0L) ((sz - 1L) / blockSize.toLong()).toInt() else Int.MAX_VALUE
        val aheadCount = hardwareCaps.streamPrefetchAheadBlocks.coerceIn(1, 3)
        for (delta in 1..aheadCount) {
            val nextIdx = currentBlockIndex + delta
            if (nextIdx > maxIdx) break
            if (hasCachedBlock(nextIdx)) continue
            val diskFile = File(bookBlockDir, "b_$nextIdx.bin")
            if (diskFile.exists() && diskFile.length() > 0L) continue
            if (!prefetchInFlight.add(nextIdx)) continue
            val submitted = runCatching {
                SHARED_PREFETCH_EXECUTOR.execute {
                    try {
                        if (!closed.get() && !hasCachedBlock(nextIdx)) {
                            getOrFetchBlock(nextIdx, triggerPrefetch = false)
                        }
                    } catch (_: Throwable) {
                        // Speculative background prefetch failures are ignored safely
                    } finally {
                        prefetchInFlight.remove(nextIdx)
                    }
                }
            }.isSuccess
            if (!submitted) {
                prefetchInFlight.remove(nextIdx)
            }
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
        var transientRetries = 0
        var lastError: Throwable? = null
        while (!closed.get()) {
            val ticketBeforeCall = activeTicket
            try {
                return fetchBlockOnce(blockIndex)
            } catch (e: OpenShelfApiException) {
                lastError = e
                val isAuthOrExpired = e.statusCode == 401 || e.statusCode == 403 || e.statusCode == 410
                val isRetryableHttp = isTransientRetryStatus(e.statusCode)
                if (isRetryableHttp && transientRetries < 2) {
                    val delayMs = if (transientRetries == 0) 220L else 550L
                    transientRetries++
                    waitRetryOrClosed(delayMs)
                    continue
                }
                val refresher = ticketRefresher
                if ((isAuthOrExpired || isRetryableHttp || e.statusCode == 404) &&
                    !didRefreshTicket && refresher != null && !closed.get()
                ) {
                    didRefreshTicket = true
                    val refreshedOk = runCatching {
                        synchronized(ticketRefreshLock) {
                            if (activeTicket === ticketBeforeCall && !closed.get()) {
                                val refreshed = runBlocking {
                                    withTimeoutOrNull(12_000L) { refresher.invoke() }
                                } ?: throw IOException("Timed out refreshing book access.")
                                activeTicket = refreshed
                                val refreshedSize = refreshed.sizeBytes
                                if (totalSizeBytes <= 0L && refreshedSize != null && refreshedSize > 0L) {
                                    totalSizeBytes = refreshedSize
                                }
                            }
                        }
                    }.isSuccess
                    if (refreshedOk) {
                        transientRetries = 0
                        continue
                    }
                }
                break
            } catch (io: IOException) {
                lastError = io
                if (transientRetries < 2 && !closed.get()) {
                    val delayMs = if (transientRetries == 0) 220L else 550L
                    transientRetries++
                    waitRetryOrClosed(delayMs)
                    continue
                }
                break
            }
        }

        // Last-resort public directUrl fallback if the gated worker URL experienced 5xx/404 hiccups
        val publicFallback = directUrl?.trim()?.takeIf {
            it.startsWith("https://", ignoreCase = true) && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(it)
        }
        if (publicFallback != null && activeTicket != null && !closed.get()) {
            val (start, end) = computeBlockRange(blockIndex, blockSize, totalSizeBytes.takeIf { it > 0L })
            return executeRangeRequestWith416Recovery(publicFallback, emptyMap(), start, end, blockIndex)
        }

        throw (lastError ?: IOException("Couldn't load pages right now. Please try again."))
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
                return executeRangeRequestWith416Recovery(cleanReq.cleanUrl, primaryHeaders, start, end, blockIndex)
            } catch (e: OpenShelfApiException) {
                val shouldTryRawFallback = e.statusCode in setOf(400, 401, 403, 404, 410) || e.statusCode in 500..599
                if (!shouldTryRawFallback) throw e
                val cleanAuth = accessTokenProvider()?.trim()?.takeIf { it.isNotBlank() }
                val canAttachBearer = cleanAuth != null && OpenShelfApiClient.isWorkerDomainUrl(resolvedRawUrl)
                val hasDiff = (cleanReq.cleanUrl != resolvedRawUrl) || canAttachBearer
                if (!hasDiff) throw e

                val fallbackHeaders = LinkedHashMap<String, String>(primaryHeaders)
                if (canAttachBearer && cleanAuth != null) {
                    fallbackHeaders["Authorization"] = "Bearer $cleanAuth"
                }
                return executeRangeRequestWith416Recovery(resolvedRawUrl, fallbackHeaders, start, end, blockIndex)
            }
        }

        val url = directUrl?.takeIf { it.isNotBlank() }
            ?: throw IOException("No PDF stream URL or ticket available")
        return executeRangeRequestWith416Recovery(url, emptyMap(), start, end, blockIndex)
    }

    private fun executeRangeRequestWith416Recovery(
        url: String,
        headers: Map<String, String>,
        start: Long,
        end: Long,
        blockIndex: Int,
    ): ByteArray {
        val reqBuilder = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Range", "bytes=$start-$end")
            .header("Accept", "application/pdf, application/octet-stream, */*")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        streamHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            if (resp.code == 416) {
                val serverTotal = parseUnsatisfiableTotal(resp.header("Content-Range"))
                if (serverTotal != null && serverTotal > 0L) {
                    totalSizeBytes = serverTotal
                    val (adjStart, adjEnd) = computeBlockRange(blockIndex, blockSize, serverTotal)
                    if (adjStart < serverTotal && (adjStart != start || adjEnd != end)) {
                        return executeSingleRangeCall(url, headers, adjStart, adjEnd, blockIndex)
                    }
                }
                val errBody = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
                throw OpenShelfApiException(416, errBody.ifBlank { "Couldn't load pages right now." })
            }
            return handleRangeResponse(resp, blockIndex)
        }
    }

    private fun executeSingleRangeCall(
        url: String,
        headers: Map<String, String>,
        start: Long,
        end: Long,
        blockIndex: Int,
    ): ByteArray {
        val reqBuilder = Request.Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Range", "bytes=$start-$end")
            .header("Accept", "application/pdf, application/octet-stream, */*")
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        streamHttpClient.newCall(reqBuilder.build()).execute().use { resp ->
            return handleRangeResponse(resp, blockIndex)
        }
    }

    private fun handleRangeResponse(resp: okhttp3.Response, blockIndex: Int): ByteArray {
        if (!resp.isSuccessful) {
            val errBody = runCatching { resp.body?.string().orEmpty() }.getOrDefault("")
            throw OpenShelfApiException(
                resp.code,
                errBody.ifBlank { "Couldn't load pages right now." },
            )
        }
        val maxBodyBytes = if (resp.code == 206) {
            MAX_BLOCK_SIZE * 2
        } else {
            64 * 1024 * 1024
        }
        val bodyBytes = resp.body?.byteStream()?.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(64 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                total += read
                if (total > maxBodyBytes) {
                    throw IOException("Book stream chunk exceeded safe size limit.")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: throw IOException("Couldn't load the next section of this book.")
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
            var idx = 0
            var pos = 0
            var requestedSlice: ByteArray? = null
            while (pos < bodyBytes.size) {
                val sliceEnd = minOf(pos + blockSize, bodyBytes.size)
                val slice = bodyBytes.copyOfRange(pos, sliceEnd)
                putCachedBlock(idx, slice)
                writeBlockAtomically(File(bookBlockDir, "b_$idx.bin"), slice)
                if (idx == blockIndex) requestedSlice = slice
                pos = sliceEnd
                idx++
            }
            return requestedSlice ?: getCachedBlock(blockIndex)
                ?: throw IOException("Couldn't read that page from the book.")
        }

        throw IOException("Couldn't load pages right now. Please try again.")
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        synchronized(closeSignal) {
            closeSignal.notifyAll()
        }
        synchronized(registryLock) {
            activeSources.remove(this)
        }
        runCatching { bookBlockDir.setLastModified(System.currentTimeMillis()) }
        prefetchInFlight.clear()
        clearCachedBlocks()
        val t = handlerThread
        handlerThread = null
        runCatching { t?.quitSafely() }
    }
}
