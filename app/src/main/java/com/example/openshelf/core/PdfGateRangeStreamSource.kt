package com.example.openshelf.core

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.ProxyFileDescriptorCallback
import android.os.storage.StorageManager
import android.system.ErrnoException
import android.system.OsConstants
import android.util.LruCache
import com.example.openshelf.data.AppApiException
import com.example.openshelf.data.BoooqdHttpClient
import com.example.openshelf.data.OpenShelfWorkerClient
import com.example.openshelf.model.PdfTicket
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.min

/**
 * PDFGate v4.9.1 / v5.1.1 Strict Closed-Range Stream Engine for Android PdfRenderer:
 * - Strips `?t=` from URL and attaches `X-Read-Ticket` header cleanly
 * - Single-flight ticket acquisition + silent expiry refresh (60s lead buffer)
 * - Strictly enforces `Range: bytes=start-end` <= min(maxChunkBytes, 1 MB)
 * - Bounded concurrency gate (max 3 simultaneous chunk requests)
 * - Two-tier chunk cache: L1 RAM LRU (8 MB) + L2 disk sparse chunk store (`cacheDir/pdf_stream_cache/<bookId>/`)
 * - API 26+: True zero-copy seekable `ProxyFileDescriptorCallback` (opens 300 MB PDFs instantaneously)
 * - API 24-25: Streams bounded chunks into local temp file cleanly
 */
class PdfGateRangeStreamSource(
    context: Context,
    private val bookId: String,
    initialTicket: PdfTicket,
    private val workerClient: OpenShelfWorkerClient,
    private val http: BoooqdHttpClient,
    private val accessTokenProvider: suspend () -> String?,
) : Closeable {

    data class CleanReadRequest(
        val url: String,
        val ticketHeaderToken: String?,
    )

    private val appContext = context.applicationContext
    private val cacheRoot = File(appContext.cacheDir, "$STREAM_CACHE_DIR_NAME/${safeId(bookId)}")
    private val ticketMutex = Mutex()
    private val closed = AtomicBoolean(false)
    private val rangeGate = Semaphore(3)

    @Volatile
    private var currentTicket: PdfTicket = initialTicket

    @Volatile
    private var knownTotalLength: Long = initialTicket.sizeBytes?.takeIf { it > 0L } ?: -1L

    private val maxHttpRangeBytes: Long = minOf(
        initialTicket.maxChunkBytes.takeIf { it > 0L } ?: DEFAULT_MAX_CHUNK_BYTES,
        DEFAULT_MAX_CHUNK_BYTES,
    ).coerceAtLeast(CHUNK_BLOCK_SIZE.toLong())

    private val ramBlocks = object : LruCache<Int, ByteArray>(16) {}
    private val inFlightChunks = ConcurrentHashMap<Int, CompletableDeferred<ByteArray>>()
    private val handlerThread: HandlerThread? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            HandlerThread("boooqd-pdf-proxy-${safeId(bookId)}").apply { start() }
        } else {
            null
        }

    suspend fun openParcelFileDescriptor(): ParcelFileDescriptor {
        prepareDiskMeta()
        val totalSize = resolveTotalLength()
        if (totalSize <= 0L) {
            throw AppApiException(statusCode = 404, message = "PDF ফাইলের সঠিক আকার নির্ণয় করা যায়নি।")
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val sm = appContext.getSystemService(StorageManager::class.java)
            val thread = handlerThread
            if (sm != null && thread != null) {
                val callback = object : ProxyFileDescriptorCallback() {
                    override fun onGetSize(): Long = totalSize

                    override fun onRead(offset: Long, size: Int, data: ByteArray): Int {
                        if (closed.get()) throw ErrnoException("onRead", OsConstants.EBADF)
                        if (offset >= totalSize || size <= 0) return 0
                        val toRead = minOf(size.toLong(), totalSize - offset).toInt()
                        return try {
                            val bytes = runBlocking(Dispatchers.IO) {
                                readRangeInternal(offset, offset + toRead)
                            }
                            val copyLen = minOf(toRead, bytes.size)
                            System.arraycopy(bytes, 0, data, 0, copyLen)
                            copyLen
                        } catch (_: Throwable) {
                            throw ErrnoException("onRead", OsConstants.EIO)
                        }
                    }

                    override fun onRelease() {
                        close()
                    }
                }
                return sm.openProxyFileDescriptor(
                    ParcelFileDescriptor.MODE_READ_ONLY,
                    callback,
                    Handler(thread.looper),
                )
            }
        }

        // API 24-25 fallback: materialize locally using strict capped range requests
        val localFile = File(cacheRoot.apply { mkdirs() }, "assembled.pdf")
        if (!localFile.exists() || localFile.length() != totalSize) {
            val part = File(cacheRoot, "assembled.part")
            withContext(Dispatchers.IO) {
                FileOutputStream(part).use { out ->
                    var offset = 0L
                    while (offset < totalSize && !closed.get()) {
                        val end = minOf(totalSize, offset + maxHttpRangeBytes)
                        val chunk = readRangeInternal(offset, end)
                        out.write(chunk)
                        offset += chunk.size
                    }
                    out.flush()
                }
                if (localFile.exists()) localFile.delete()
                part.renameTo(localFile)
            }
        }
        return ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private suspend fun prepareDiskMeta() = withContext(Dispatchers.IO) {
        cacheRoot.mkdirs()
        val metaFile = File(cacheRoot, "meta.json")
        if (metaFile.exists()) {
            val existingSha = runCatching { JSONObject(metaFile.readText()).optString("sha256", "") }.getOrNull()
            val nextSha = currentTicket.sha256.orEmpty()
            if (existingSha != null && nextSha.isNotEmpty() && existingSha.isNotEmpty() && existingSha != nextSha) {
                cacheRoot.listFiles()?.forEach { runCatching { it.delete() } }
            }
        }
        val obj = JSONObject()
            .put("bookId", bookId)
            .put("sha256", currentTicket.sha256.orEmpty())
            .put("totalLength", knownTotalLength)
            .put("updatedAt", System.currentTimeMillis())
        runCatching { metaFile.writeText(obj.toString()) }
    }

    suspend fun resolveTotalLength(): Long {
        val cached = knownTotalLength
        if (cached > 0L) return cached

        val ticket = ensureValidTicket()
        val reqMeta = getCleanReadRequest(ticket)
        val probeReq = Request.Builder()
            .url(reqMeta.url)
            .header("Range", "bytes=0-0")
            .apply {
                if (!reqMeta.ticketHeaderToken.isNullOrBlank()) {
                    header("X-Read-Ticket", reqMeta.ticketHeaderToken)
                }
            }
            .get()
            .build()

        val totalFromNet = withContext(Dispatchers.IO) {
            http.executeRaw(probeReq, http.transferClient).use { res ->
                if (res.code == 401 || res.code == 403 || res.code == 410) {
                    refreshTicketSilently()
                }
                val contentRange = res.header("Content-Range")
                val parsedRangeTotal = contentRange
                    ?.substringAfterLast('/', "")
                    ?.trim()
                    ?.toLongOrNull()
                val contentLength = res.header("Content-Length")?.trim()?.toLongOrNull()
                parsedRangeTotal ?: if (res.code == 200) contentLength else null
            }
        }
        if (totalFromNet != null && totalFromNet > 0L) {
            knownTotalLength = totalFromNet
            return totalFromNet
        }
        return -1L
    }

    private suspend fun readRangeInternal(beginInclusive: Long, endExclusive: Long): ByteArray {
        val total = resolveTotalLength()
        val safeBegin = beginInclusive.coerceAtLeast(0L)
        val safeEnd = endExclusive.coerceAtMost(total)
        if (safeEnd <= safeBegin) return ByteArray(0)

        val firstChunk = (safeBegin / CHUNK_BLOCK_SIZE).toInt()
        val lastChunk = ((safeEnd - 1L) / CHUNK_BLOCK_SIZE).toInt()
        val chunkMap = LinkedHashMap<Int, ByteArray>()
        val missing = ArrayList<Int>()

        for (idx in firstChunk..lastChunk) {
            val ramHit = synchronized(ramBlocks) { ramBlocks.get(idx) }
            if (ramHit != null) {
                chunkMap[idx] = ramHit
                continue
            }
            val diskHit = readDiskChunk(idx)
            if (diskHit != null) {
                synchronized(ramBlocks) { ramBlocks.put(idx, diskHit) }
                chunkMap[idx] = diskHit
                continue
            }
            missing.add(idx)
        }

        if (missing.isNotEmpty()) {
            val maxBlocksPerReq = maxOf(1, (maxHttpRangeBytes / CHUNK_BLOCK_SIZE).toInt())
            var cursor = 0
            while (cursor < missing.size) {
                val startIdx = missing[cursor]
                var endIdx = startIdx
                while (
                    cursor + 1 < missing.size &&
                    missing[cursor + 1] == endIdx + 1 &&
                    endIdx - startIdx + 1 < maxBlocksPerReq
                ) {
                    cursor++
                    endIdx = missing[cursor]
                }
                cursor++

                if (startIdx == endIdx) {
                    chunkMap[startIdx] = loadAlignedChunk(startIdx, total)
                } else {
                    val byteStart = startIdx.toLong() * CHUNK_BLOCK_SIZE
                    val byteEndInclusive = minOf(total - 1L, (endIdx.toLong() + 1L) * CHUNK_BLOCK_SIZE - 1L)
                    val combined = fetchStrictRange(byteStart, byteEndInclusive)
                    for (idx in startIdx..endIdx) {
                        val relStart = ((idx - startIdx).toLong() * CHUNK_BLOCK_SIZE).toInt()
                        val expectedLen = minOf(
                            CHUNK_BLOCK_SIZE.toLong(),
                            total - idx.toLong() * CHUNK_BLOCK_SIZE,
                        ).toInt()
                        if (relStart >= combined.size || expectedLen <= 0) {
                            chunkMap[idx] = loadAlignedChunk(idx, total)
                            continue
                        }
                        val relEnd = minOf(combined.size, relStart + expectedLen)
                        if (relEnd - relStart < expectedLen) {
                            chunkMap[idx] = loadAlignedChunk(idx, total)
                            continue
                        }
                        val slice = combined.copyOfRange(relStart, relEnd)
                        persistBlock(idx, slice)
                        chunkMap[idx] = slice
                    }
                }
            }
        }

        val out = ByteArray((safeEnd - safeBegin).toInt())
        var writeOffset = 0
        for (idx in firstChunk..lastChunk) {
            val block = chunkMap[idx] ?: continue
            val blockStart = idx.toLong() * CHUNK_BLOCK_SIZE
            val sliceStart = maxOf(0L, safeBegin - blockStart).toInt()
            val sliceEnd = minOf(block.size.toLong(), safeEnd - blockStart).toInt()
            if (sliceEnd > sliceStart) {
                val len = sliceEnd - sliceStart
                System.arraycopy(block, sliceStart, out, writeOffset, len)
                writeOffset += len
            }
        }
        return if (writeOffset == out.size) out else out.copyOf(writeOffset)
    }

    private suspend fun loadAlignedChunk(chunkIndex: Int, totalLength: Long): ByteArray {
        synchronized(ramBlocks) { ramBlocks.get(chunkIndex) }?.let { return it }

        val existing = inFlightChunks[chunkIndex]
        if (existing != null) return existing.await()

        val deferred = CompletableDeferred<ByteArray>()
        val prev = inFlightChunks.putIfAbsent(chunkIndex, deferred)
        if (prev != null) return prev.await()

        return try {
            val disk = readDiskChunk(chunkIndex)
            if (disk != null) {
                synchronized(ramBlocks) { ramBlocks.put(chunkIndex, disk) }
                deferred.complete(disk)
                return disk
            }
            val start = chunkIndex.toLong() * CHUNK_BLOCK_SIZE
            val endInclusive = minOf(totalLength - 1L, start + CHUNK_BLOCK_SIZE - 1L)
            val bytes = fetchStrictRange(start, endInclusive)
            persistBlock(chunkIndex, bytes)
            deferred.complete(bytes)
            bytes
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inFlightChunks.remove(chunkIndex, deferred)
        }
    }

    private suspend fun fetchStrictRange(start: Long, endInclusive: Long): ByteArray {
        val clampedEnd = min(endInclusive, start + maxHttpRangeBytes - 1L)
        return rangeGate.withPermit {
            var lastErr: Throwable? = null
            var refreshedTicket = false
            for (attempt in 0..2) {
                if (closed.get()) throw AppApiException(499, message = "Reader closed")
                val ticket = ensureValidTicket()
                val reqMeta = getCleanReadRequest(ticket)
                val req = Request.Builder()
                    .url(reqMeta.url)
                    .header("Range", "bytes=$start-$clampedEnd")
                    .apply {
                        if (!reqMeta.ticketHeaderToken.isNullOrBlank()) {
                            header("X-Read-Ticket", reqMeta.ticketHeaderToken)
                        }
                    }
                    .get()
                    .build()

                try {
                    val result = withContext(Dispatchers.IO) {
                        http.executeRaw(req, http.transferClient).use { res ->
                            when (res.code) {
                                206, 200 -> {
                                    val bodyBytes = res.body?.bytes() ?: ByteArray(0)
                                    val expected = (clampedEnd - start + 1L).toInt()
                                    if (res.code == 200 && bodyBytes.size > expected && start + expected <= bodyBytes.size) {
                                        bodyBytes.copyOfRange(start.toInt(), start.toInt() + expected)
                                    } else {
                                        bodyBytes
                                    }
                                }
                                401, 403, 410 -> {
                                    throw RangeAuthException(res.code)
                                }
                                404 -> {
                                    clearStreamCacheForBook(appContext, bookId)
                                    throw AppApiException(404, message = "বইয়ের ফাইল স্টোরেজে পাওয়া যায়নি।")
                                }
                                429, 502, 503, 504 -> {
                                    val retryAfter = res.header("Retry-After")?.trim()?.toLongOrNull() ?: 1L
                                    throw RetryableRangeException(res.code, retryAfter * 1000L)
                                }
                                else -> throw AppApiException(res.code, message = "পৃষ্ঠার ডেটা লোড ব্যর্থ হয়েছে (${res.code})।")
                            }
                        }
                    }
                    return result
                } catch (authEx: RangeAuthException) {
                    if (!refreshedTicket) {
                        refreshedTicket = true
                        refreshTicketSilently()
                        continue
                    }
                    if (authEx.code == 403) {
                        clearStreamCacheForBook(appContext, bookId)
                    }
                    throw AppApiException(authEx.code, message = "টিকেট নবায়নের পরও অ্যাক্সেস অনুমোদিত হয়নি।")
                } catch (retryEx: RetryableRangeException) {
                    lastErr = AppApiException(retryEx.code, message = "সার্ভার ব্যস্ত, একটু পর আবার চেষ্টা করুন।")
                    if (attempt < 2) {
                        delay(retryEx.backoffMs.coerceIn(300L, 4_000L) * (attempt + 1))
                        continue
                    }
                } catch (t: Throwable) {
                    lastErr = t
                    if (attempt < 2) {
                        delay(450L * (attempt + 1))
                        continue
                    }
                }
            }
            throw lastErr ?: AppApiException(502, message = "পৃষ্ঠার ডেটা আনতে সমস্যা হয়েছে।")
        }
    }

    private suspend fun ensureValidTicket(): PdfTicket = ticketMutex.withLock {
        val nowSec = System.currentTimeMillis() / 1000L
        val exp = currentTicket.exp
        if (exp > 0L && exp - nowSec <= 60L) {
            return@withLock refreshTicketLocked()
        }
        currentTicket
    }

    private suspend fun refreshTicketSilently(): PdfTicket = ticketMutex.withLock {
        refreshTicketLocked()
    }

    private suspend fun refreshTicketLocked(): PdfTicket {
        val accessToken = accessTokenProvider()
        if (accessToken.isNullOrBlank()) {
            throw AppApiException(401, message = "সেশন মেয়াদোত্তীর্ণ হয়েছে। আবার লগইন করুন।")
        }
        val fresh = workerClient.requestPdfTicket(
            bookId = bookId,
            scope = "read",
            accessToken = accessToken,
        )
        currentTicket = fresh
        if ((fresh.sizeBytes ?: 0L) > 0L) {
            knownTotalLength = fresh.sizeBytes ?: knownTotalLength
        }
        return fresh
    }

    private fun readDiskChunk(chunkIndex: Int): ByteArray? {
        val f = File(cacheRoot, "$chunkIndex.bin")
        if (!f.exists() || !f.isFile) return null
        return runCatching { f.readBytes() }.getOrNull()
    }

    private fun persistBlock(chunkIndex: Int, bytes: ByteArray) {
        synchronized(ramBlocks) { ramBlocks.put(chunkIndex, bytes) }
        val f = File(cacheRoot, "$chunkIndex.bin")
        val tmp = File(cacheRoot, "$chunkIndex.bin.tmp")
        runCatching {
            cacheRoot.mkdirs()
            tmp.writeBytes(bytes)
            if (f.exists()) f.delete()
            tmp.renameTo(f)
        }.onFailure {
            runCatching { tmp.delete() }
        }
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        inFlightChunks.clear()
        synchronized(ramBlocks) { ramBlocks.evictAll() }
        handlerThread?.quitSafely()
    }

    private class RangeAuthException(val code: Int) : Exception()
    private class RetryableRangeException(val code: Int, val backoffMs: Long) : Exception()

    companion object {
        private const val CHUNK_BLOCK_SIZE = 512 * 1024
        private const val DEFAULT_MAX_CHUNK_BYTES = 1024L * 1024L
        private const val STREAM_CACHE_DIR_NAME = "pdf_stream_cache"

        fun getCleanReadRequest(ticket: PdfTicket): CleanReadRequest {
            val rawUrl = ticket.url
            val parsed = runCatching { Uri.parse(rawUrl) }.getOrNull()
            val queryToken = parsed?.getQueryParameter("t")?.takeIf { it.isNotBlank() }
            val cleanUrl = if (parsed != null && queryToken != null) {
                val builder = parsed.buildUpon().clearQuery()
                for (name in parsed.queryParameterNames) {
                    if (name == "t") continue
                    parsed.getQueryParameters(name).forEach { v ->
                        builder.appendQueryParameter(name, v)
                    }
                }
                builder.build().toString()
            } else {
                rawUrl
            }
            val headerToken = ticket.token?.takeIf { it.isNotBlank() } ?: queryToken
            return CleanReadRequest(url = cleanUrl, ticketHeaderToken = headerToken)
        }

        private fun safeId(bookId: String): String =
            bookId.replace(Regex("[^a-zA-Z0-9_-]"), "_")

        fun getStreamCacheMetrics(context: Context): Pair<Int, Long> {
            val root = File(context.applicationContext.cacheDir, STREAM_CACHE_DIR_NAME)
            val dirs = root.listFiles()?.filter { it.isDirectory } ?: return 0 to 0L
            var totalBytes = 0L
            for (d in dirs) {
                d.listFiles()?.forEach { f ->
                    if (f.isFile) totalBytes += f.length()
                }
            }
            return dirs.size to totalBytes
        }

        fun clearStreamCacheForBook(context: Context, bookId: String) {
            val dir = File(context.applicationContext.cacheDir, "$STREAM_CACHE_DIR_NAME/${safeId(bookId)}")
            dir.deleteRecursively()
        }

        fun clearAllStreamCache(context: Context) {
            val root = File(context.applicationContext.cacheDir, STREAM_CACHE_DIR_NAME)
            root.deleteRecursively()
        }
    }
}
