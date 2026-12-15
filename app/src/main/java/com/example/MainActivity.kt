package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.openshelf.auth.OAuthRedirectBus
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.ui.OpenShelfApp
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OAuthRedirectBus.emit(intent?.data)
        configureFastCoverImageLoader()
        enableEdgeToEdge()
        setContent {
            OpenShelfApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        OAuthRedirectBus.emit(intent.data)
    }

    /**
     * Tunes Coil for ultra-fast book cover decoding on all devices:
     * - 25% heap memory cache + 80MB dedicated disk cache
     * - RGB_565 decoding (50% less RAM and 2x faster GPU upload for opaque book covers)
     * - Pooled HTTP/2 OkHttp client for parallel cover streaming
     */
    private fun configureFastCoverImageLoader() {
        val loader = ImageLoader.Builder(applicationContext)
            .allowRgb565(true)
            .crossfade(120)
            .respectCacheHeaders(false)
            .memoryCache {
                MemoryCache.Builder(applicationContext)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "boooqd_cover_cache"))
                    .maxSizeBytes(80L * 1024L * 1024L)
                    .build()
            }
            .okHttpClient {
                OkHttpClient.Builder()
                    .connectTimeout(10, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
                    .addNetworkInterceptor { chain ->
                        chain.proceed(OpenShelfApiClient.applyWorkerHeadersIfNeeded(chain.request()))
                    }
                    .build()
            }
            .build()
        Coil.setImageLoader(loader)
    }
}
