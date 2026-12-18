package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.util.Log
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.openshelf.core.HardwareProfile
import com.example.openshelf.core.PdfGateRangeStreamSource
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.OpenShelfApiClient
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

/**
 * Process-level Application entry point providing a hardware-adaptive Coil [ImageLoader]
 * and resilient WorkManager configuration plus process-wide memory-pressure trimming hooks.
 */
class BoooqdApplication : Application(), ImageLoaderFactory, Configuration.Provider {

    @Volatile
    private var activeImageLoader: ImageLoader? = null

    private val workExecutor by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val threads = HardwareProfile.snapshot(this).workManagerThreadCount
        val seq = AtomicInteger(1)
        Executors.newFixedThreadPool(threads) { runnable ->
            Thread(runnable, "boooqd-wm-${seq.getAndIncrement()}").apply {
                isDaemon = true
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        CrashLogStore.install(this)
        HardwareProfile.init(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        PdfPageCacheEngine.trimAllMemory(level)
        PdfGateRangeStreamSource.trimAllMemory(level)
        val memCache = activeImageLoader?.memoryCache ?: return
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
            level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE
        ) {
            memCache.clear()
        } else {
            memCache.trimMemory(level)
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        PdfPageCacheEngine.trimAllMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        PdfGateRangeStreamSource.trimAllMemory(ComponentCallbacks2.TRIM_MEMORY_COMPLETE)
        activeImageLoader?.memoryCache?.clear()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setExecutor(workExecutor)
            .setTaskExecutor(workExecutor)
            .setMinimumLoggingLevel(if (BuildConfig.DEBUG) Log.INFO else Log.WARN)
            .setInitializationExceptionHandler { throwable ->
                Log.w("BoooqdWork", "WorkManager initialization fault recovered", throwable)
                CrashLogStore.recordCrashSync(
                    context = applicationContext,
                    threadName = Thread.currentThread().name,
                    throwable = throwable,
                )
            }
            .setSchedulingExceptionHandler { throwable ->
                Log.w("BoooqdWork", "WorkManager scheduling fault recovered", throwable)
            }
            .build()

    override fun newImageLoader(): ImageLoader {
        val hw = HardwareProfile.snapshot(this)
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(hw.coilMemoryPercent)
                    .strongReferencesEnabled(true)
                    .weakReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "boooqd_cover_cache"))
                    .maxSizeBytes(hw.coilDiskCacheBytes)
                    .build()
            }
            .okHttpClient {
                OpenShelfApiClient.sharedHttpClient(cacheDir, hw.httpDiskCacheBytes)
                    .newBuilder()
                    .cache(null)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .allowRgb565(hw.coilAllowRgb565)
            .crossfade(120)
            .build()
            .also { activeImageLoader = it }
    }
}
