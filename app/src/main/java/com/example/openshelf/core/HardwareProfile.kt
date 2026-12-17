package com.example.openshelf.core

import android.app.ActivityManager
import android.content.Context
import java.util.concurrent.atomic.AtomicReference

enum class HardwareTier {
    CONSTRAINED,
    BALANCED,
    PERFORMANCE,
}

data class HardwareCapabilities(
    val tier: HardwareTier,
    val cpuCores: Int,
    val totalRamMb: Long,
    val maxHeapBytes: Long,
    val isLowRamDevice: Boolean,
    val pdfCacheBudgetBytes: Int,
    val pdfDefaultRenderWidthPx: Int,
    val pdfMaxRenderWidthPx: Int,
    val pdfPrefetchAheadPages: Int,
    val coilMemoryPercent: Double,
    val coilDiskCacheBytes: Long,
    val coilAllowRgb565: Boolean,
    val httpDiskCacheBytes: Long,
    val workManagerThreadCount: Int,
    val pdfWorkerThreads: Int,
    val streamBlockMemoryBytes: Long,
    val streamPrefetchThreads: Int,
    val streamPrefetchAheadBlocks: Int,
    val streamDiskCacheMaxBytes: Long,
    val tempPdfCacheMaxBytes: Long,
)

/**
 * Hardware-adaptive runtime profiler that inspects device RAM, heap ceiling, and CPU core
 * count once per process so boooqd scales performance smoothly on flagship, mid-range, and
 * entry-level Android devices without OOMs, frame drops, or wasted hardware headroom.
 */
object HardwareProfile {

    private val cached = AtomicReference<HardwareCapabilities?>(null)

    fun init(context: Context): HardwareCapabilities {
        val computed = inspect(context.applicationContext ?: context)
        cached.set(computed)
        return computed
    }

    fun snapshot(context: Context? = null): HardwareCapabilities {
        cached.get()?.let { return it }
        if (context != null) {
            return init(context)
        }
        val fallback = inspectWithoutContext()
        cached.compareAndSet(null, fallback)
        return cached.get() ?: fallback
    }

    private fun inspect(context: Context): HardwareCapabilities {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val maxHeap = Runtime.getRuntime().maxMemory().coerceAtLeast(64L * 1024L * 1024L)

        var isLowRam = false
        var totalRamMb = 0L
        var largeMemClassMb = (maxHeap / (1024L * 1024L)).toInt()

        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                isLowRam = am.isLowRamDevice
                largeMemClassMb = am.largeMemoryClass.coerceAtLeast(am.memoryClass)
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                if (memInfo.totalMem > 0L) {
                    totalRamMb = memInfo.totalMem / (1024L * 1024L)
                }
            }
        }

        val effectiveHeapBytes = maxOf(maxHeap, largeMemClassMb.toLong() * 1024L * 1024L)
        return buildCapabilities(
            cores = cores,
            totalRamMb = totalRamMb,
            maxHeapBytes = effectiveHeapBytes,
            isLowRam = isLowRam,
        )
    }

    private fun inspectWithoutContext(): HardwareCapabilities {
        val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val maxHeap = Runtime.getRuntime().maxMemory().coerceAtLeast(64L * 1024L * 1024L)
        return buildCapabilities(
            cores = cores,
            totalRamMb = 0L,
            maxHeapBytes = maxHeap,
            isLowRam = false,
        )
    }

    private fun buildCapabilities(
        cores: Int,
        totalRamMb: Long,
        maxHeapBytes: Long,
        isLowRam: Boolean,
    ): HardwareCapabilities {
        val tier = when {
            isLowRam ||
                (totalRamMb in 1L..2600L) ||
                maxHeapBytes <= 192L * 1024L * 1024L -> HardwareTier.CONSTRAINED
            (totalRamMb >= 5800L || maxHeapBytes >= 448L * 1024L * 1024L) &&
                cores >= 6 -> HardwareTier.PERFORMANCE
            else -> HardwareTier.BALANCED
        }

        return when (tier) {
            HardwareTier.CONSTRAINED -> HardwareCapabilities(
                tier = tier,
                cpuCores = cores,
                totalRamMb = totalRamMb,
                maxHeapBytes = maxHeapBytes,
                isLowRamDevice = isLowRam,
                pdfCacheBudgetBytes = (maxHeapBytes / 8L).toInt()
                    .coerceIn(12 * 1024 * 1024, 28 * 1024 * 1024),
                pdfDefaultRenderWidthPx = 880,
                pdfMaxRenderWidthPx = 1440,
                pdfPrefetchAheadPages = 1,
                coilMemoryPercent = 0.16,
                coilDiskCacheBytes = 64L * 1024L * 1024L,
                coilAllowRgb565 = true,
                httpDiskCacheBytes = 20L * 1024L * 1024L,
                workManagerThreadCount = 2,
                pdfWorkerThreads = cores.coerceIn(1, 2),
                streamBlockMemoryBytes = 8L * 1024L * 1024L,
                streamPrefetchThreads = 2,
                streamPrefetchAheadBlocks = 1,
                streamDiskCacheMaxBytes = 160L * 1024L * 1024L,
                tempPdfCacheMaxBytes = 120L * 1024L * 1024L,
            )
            HardwareTier.BALANCED -> HardwareCapabilities(
                tier = tier,
                cpuCores = cores,
                totalRamMb = totalRamMb,
                maxHeapBytes = maxHeapBytes,
                isLowRamDevice = isLowRam,
                pdfCacheBudgetBytes = (maxHeapBytes / 7L).toInt()
                    .coerceIn(24 * 1024 * 1024, 64 * 1024 * 1024),
                pdfDefaultRenderWidthPx = 1080,
                pdfMaxRenderWidthPx = 1920,
                pdfPrefetchAheadPages = 2,
                coilMemoryPercent = 0.24,
                coilDiskCacheBytes = 128L * 1024L * 1024L,
                coilAllowRgb565 = false,
                httpDiskCacheBytes = 36L * 1024L * 1024L,
                workManagerThreadCount = (cores / 2).coerceIn(2, 4),
                pdfWorkerThreads = (cores - 1).coerceIn(2, 4),
                streamBlockMemoryBytes = 16L * 1024L * 1024L,
                streamPrefetchThreads = 3,
                streamPrefetchAheadBlocks = 2,
                streamDiskCacheMaxBytes = 320L * 1024L * 1024L,
                tempPdfCacheMaxBytes = 250L * 1024L * 1024L,
            )
            HardwareTier.PERFORMANCE -> HardwareCapabilities(
                tier = tier,
                cpuCores = cores,
                totalRamMb = totalRamMb,
                maxHeapBytes = maxHeapBytes,
                isLowRamDevice = isLowRam,
                pdfCacheBudgetBytes = (maxHeapBytes / 6L).toInt()
                    .coerceIn(40 * 1024 * 1024, 112 * 1024 * 1024),
                pdfDefaultRenderWidthPx = 1440,
                pdfMaxRenderWidthPx = 2400,
                pdfPrefetchAheadPages = 3,
                coilMemoryPercent = 0.30,
                coilDiskCacheBytes = 200L * 1024L * 1024L,
                coilAllowRgb565 = false,
                httpDiskCacheBytes = 48L * 1024L * 1024L,
                workManagerThreadCount = (cores / 2).coerceIn(3, 4),
                pdfWorkerThreads = (cores - 1).coerceIn(3, 6),
                streamBlockMemoryBytes = 32L * 1024L * 1024L,
                streamPrefetchThreads = 4,
                streamPrefetchAheadBlocks = 3,
                streamDiskCacheMaxBytes = 600L * 1024L * 1024L,
                tempPdfCacheMaxBytes = 450L * 1024L * 1024L,
            )
        }
    }
}
