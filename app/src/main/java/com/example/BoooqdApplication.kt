package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.OpenShelfApiClient
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Process-level Application entry point providing a single tuned Coil [ImageLoader]
 * (RGB_565 decoding, bounded memory/disk caches, pooled OkHttp with worker headers, and
 * aggressive offline cover caching) plus process-wide memory-pressure trimming hooks.
 */
class BoooqdApplication : Application(), ImageLoaderFactory, Configuration.Provider {

    @Volatile
    private var activeImageLoader: ImageLoader? = null

    override fun onCreate() {
        super.onCreate()
        CrashLogStore.install(this)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        PdfPageCacheEngine.trimAllMemory(level)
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
        activeImageLoader?.memoryCache?.clear()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().build()

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.22)
                    .strongReferencesEnabled(true)
                    .weakReferencesEnabled(true)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "boooqd_cover_cache"))
                    .maxSizeBytes(80L * 1024L * 1024L)
                    .build()
            }
            .okHttpClient {
                OpenShelfApiClient.sharedHttpClient(cacheDir)
                    .newBuilder()
                    .cache(null)
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()
            }
            .memoryCachePolicy(CachePolicy.ENABLED)
            .diskCachePolicy(CachePolicy.ENABLED)
            .respectCacheHeaders(false)
            .allowRgb565(true)
            .crossfade(120)
            .build()
            .also { activeImageLoader = it }
    }
}
