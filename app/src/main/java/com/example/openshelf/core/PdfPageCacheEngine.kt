package com.example.openshelf.core

import android.content.ComponentCallbacks2
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.LruCache
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.lang.reflect.Method
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext
import kotlin.math.roundToInt

/**
 * Production-grade PDF Page Bitmap Cache, High-DPI Tile Renderer & Predictive Prefetch Engine.
 *
 * - Renders base pages into memory-bounded `ARGB_8888` bitmaps (`1/8` heap, 12MB–64MB LRU).
 * - Pre-uploads rendered bitmaps to the GPU (`prepareToDraw()`) on `Dispatchers.IO` so page swaps
 *   stay smooth on the UI thread, and responds to OS `onTrimMemory` callbacks globally.
 * - Caches natural aspect ratios (`height / width`) per page index to avoid layout jumps.
 * - Coordinates `PdfRenderer` / `ParcelFileDescriptor` closure inside `renderMutex` so background IO
 *   renders can never race with native `PdfRenderer.close()`.
 */
class PdfPageCacheEngine(
    private val docKey: String,
    private val renderer: PdfRenderer,
    private val defaultWidthPx: Int = HardwareProfile.snapshot().pdfDefaultRenderWidthPx,
) {
    companion object {
        // Android's PdfRenderer.Page.render throws IllegalArgumentException unless Bitmap.Config == ARGB_8888.
        val RENDER_BITMAP_CONFIG: Bitmap.Config = Bitmap.Config.ARGB_8888

        private val registryLock = Any()
        private val activeEngines: MutableSet<PdfPageCacheEngine> =
            Collections.newSetFromMap(WeakHashMap())

        private val searchTextMethod: Method? by lazy(LazyThreadSafetyMode.PUBLICATION) {
            if (Build.VERSION.SDK_INT >= 35) {
                runCatching {
                    PdfRenderer.Page::class.java.getMethod("searchText", String::class.java)
                }.getOrNull()
            } else {
                null
            }
        }

        @OptIn(ExperimentalCoroutinesApi::class)
        private val cleanupScope = CoroutineScope(Dispatchers.IO.limitedParallelism(1) + SupervisorJob())

        fun closeResourcesAsync(
            pfd: ParcelFileDescriptor? = null,
            renderer: PdfRenderer? = null,
            extraCloser: Closeable? = null,
        ) {
            if (pfd == null && renderer == null && extraCloser == null) return
            cleanupScope.launch(NonCancellable) {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
                runCatching { extraCloser?.close() }
            }
        }

        fun trimAllMemory(level: Int) {
            val snapshot = synchronized(registryLock) { activeEngines.toList() }
            for (engine in snapshot) {
                engine.trimMemory(level)
            }
        }
    }

    private val renderMutex = Mutex()
    private val aspectRatios = ConcurrentHashMap<Int, Float>()
    private val pageNaturalSizes = ConcurrentHashMap<Int, Pair<Int, Int>>()

    @Volatile
    private var isClosed = false

    val pageCount: Int = runCatching { renderer.pageCount }.getOrDefault(0)

    private val hardwareCaps: HardwareCapabilities = HardwareProfile.snapshot()

    private val cacheBytesBudget: Int = hardwareCaps.pdfCacheBudgetBytes

    private val pageCache = object : LruCache<String, Bitmap>(cacheBytesBudget) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private var prefetchJob: Job? = null

    init {
        synchronized(registryLock) {
            activeEngines.add(this)
        }
    }

    private fun bucketWidth(requestedWidthPx: Int): Int {
        val raw = when {
            requestedWidthPx <= 640 -> 640
            requestedWidthPx <= 1080 -> 1080
            requestedWidthPx <= 1600 -> 1520
            requestedWidthPx <= 2048 -> 1920
            else -> 2400
        }
        return raw.coerceAtMost(hardwareCaps.pdfMaxRenderWidthPx)
    }

    private fun cacheKey(pageIndex: Int, widthPx: Int): String = "$docKey:$pageIndex:$widthPx"

    fun getCached(pageIndex: Int, requestedWidthPx: Int = defaultWidthPx): Bitmap? {
        if (isClosed) return null
        val bucket = bucketWidth(requestedWidthPx)
        val candidate = pageCache.get(cacheKey(pageIndex, bucket))
            ?: pageCache.get(cacheKey(pageIndex, bucketWidth(defaultWidthPx)))
        return candidate?.takeIf { !it.isRecycled }
    }

    fun getCachedAspectRatio(pageIndex: Int): Float? = aspectRatios[pageIndex]

    suspend fun getPageAspectRatio(pageIndex: Int): Float {
        aspectRatios[pageIndex]?.let { return it }
        if (isClosed || pageIndex !in 0 until pageCount) return 1.414f
        return withContext(Dispatchers.IO) {
            aspectRatios[pageIndex]?.let { return@withContext it }
            if (isClosed) return@withContext 1.414f
            renderMutex.withLock {
                aspectRatios[pageIndex]?.let { return@withLock it }
                if (isClosed) return@withLock 1.414f
                try {
                    renderer.openPage(pageIndex).use { page ->
                        val w = page.width.coerceAtLeast(1)
                        val h = page.height.coerceAtLeast(1)
                        pageNaturalSizes[pageIndex] = w to h
                        val ratio = (h.toFloat() / w.toFloat()).takeIf { it.isFinite() } ?: 1.414f
                        aspectRatios[pageIndex] = ratio
                        ratio
                    }
                } catch (_: OutOfMemoryError) {
                    pageCache.trimToSize(0)
                    1.414f
                } catch (_: Throwable) {
                    1.414f
                }
            }
        }
    }

    suspend fun renderOrGetPage(pageIndex: Int, requestedWidthPx: Int = defaultWidthPx): Bitmap? {
        if (isClosed || pageIndex !in 0 until pageCount) return null
        val width = bucketWidth(requestedWidthPx)
        val key = cacheKey(pageIndex, width)
        pageCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        return withContext(Dispatchers.IO) {
            if (isClosed) return@withContext null
            pageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withContext it }
            renderMutex.withLock {
                if (isClosed) return@withLock null
                pageCache.get(key)?.takeIf { !it.isRecycled }?.let { return@withLock it }
                try {
                    renderBitmapLocked(pageIndex, width, key)
                } catch (_: OutOfMemoryError) {
                    pageCache.trimToSize(0)
                    runCatching {
                        renderBitmapLocked(pageIndex, 640, cacheKey(pageIndex, 640))
                    }.getOrNull()
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }

    private fun renderBitmapLocked(pageIndex: Int, widthPx: Int, key: String): Bitmap? {
        if (isClosed) return null
        return renderer.openPage(pageIndex).use { page ->
            val pw = page.width.coerceAtLeast(1)
            val ph = page.height.coerceAtLeast(1)
            pageNaturalSizes[pageIndex] = pw to ph
            val ratio = (ph.toFloat() / pw.toFloat()).takeIf { it.isFinite() } ?: 1.414f
            aspectRatios[pageIndex] = ratio

            val clampedWidth = widthPx.coerceIn(360, hardwareCaps.pdfMaxRenderWidthPx)
            val maxHeightCap = (hardwareCaps.pdfMaxRenderWidthPx * 1.85f).roundToInt().coerceIn(1920, 3600)
            val scale = clampedWidth.toFloat() / pw.toFloat()
            val targetHeight = (ph * scale).roundToInt().coerceIn(180, maxHeightCap)
            val bmp = Bitmap.createBitmap(clampedWidth, targetHeight, RENDER_BITMAP_CONFIG)
            bmp.eraseColor(Color.WHITE)
            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            runCatching { bmp.prepareToDraw() }
            if (!isClosed) {
                pageCache.put(key, bmp)
            }
            bmp
        }
    }

    /**
     * Native API 35+ text search using `PdfRenderer.Page.searchText` via cached method lookup,
     * falling back automatically below API 35 to `PdfDocumentInspector`.
     */
    suspend fun searchPageTextNativeApi35(pageIndex: Int, query: String): Int {
        if (Build.VERSION.SDK_INT < 35) return -1
        val method = searchTextMethod ?: return -1
        if (isClosed || pageIndex !in 0 until pageCount) return 0
        return withContext(Dispatchers.IO) {
            if (isClosed) return@withContext -1
            renderMutex.withLock {
                if (isClosed) return@withLock -1
                runCatching {
                    renderer.openPage(pageIndex).use { page ->
                        val matches = method.invoke(page, query) as? List<*>
                        matches?.size ?: 0
                    }
                }.getOrDefault(-1)
            }
        }
    }

    fun prefetchAround(scope: CoroutineScope, currentPage: Int, totalPages: Int, widthPx: Int = defaultWidthPx) {
        if (isClosed || totalPages <= 1) return
        prefetchJob?.cancel()
        val aheadCount = hardwareCaps.pdfPrefetchAheadPages.coerceIn(1, 3)
        val targets = buildList(aheadCount + 1) {
            for (offset in 1..aheadCount) {
                val p = currentPage + offset
                if (p in 0 until totalPages && getCached(p, widthPx) == null) add(p)
            }
            val pPrev = currentPage - 1
            if (pPrev in 0 until totalPages && getCached(pPrev, widthPx) == null) add(pPrev)
        }
        if (targets.isEmpty()) return

        prefetchJob = scope.launch(Dispatchers.IO) {
            for (pageIdx in targets) {
                if (!coroutineContext.isActive || isClosed) break
                renderOrGetPage(pageIdx, widthPx)
            }
        }
    }

    fun trimMemory(level: Int) {
        if (isClosed) return
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> {
                pageCache.trimToSize(0)
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN ||
                level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                pageCache.trimToSize(cacheBytesBudget / 4)
            }
            else -> {
                pageCache.trimToSize(cacheBytesBudget / 2)
            }
        }
    }

    fun clear() {
        prefetchJob?.cancel()
        prefetchJob = null
        pageCache.evictAll()
    }

    /**
     * Marks engine closed, cancels prefetching, clears cached bitmaps, and safely closes [renderer]
     * (and optional [pfd] / [extraCloser]) inside [renderMutex] on `Dispatchers.IO` so active page
     * renders finish cleanly before native resources are freed.
     */
    fun closeAsync(pfd: ParcelFileDescriptor? = null, extraCloser: Closeable? = null) {
        isClosed = true
        synchronized(registryLock) {
            activeEngines.remove(this)
        }
        clear()
        cleanupScope.launch(NonCancellable) {
            renderMutex.withLock {
                runCatching { renderer.close() }
                if (pfd != null) {
                    runCatching { pfd.close() }
                }
                if (extraCloser != null) {
                    runCatching { extraCloser.close() }
                }
            }
        }
    }
}
