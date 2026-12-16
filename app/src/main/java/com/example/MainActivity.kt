package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.ui.OpenShelfApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

object PdfIntentBus {
    private val _pendingUri = MutableStateFlow<Uri?>(null)
    val pendingUri: StateFlow<Uri?> = _pendingUri.asStateFlow()

    fun emitFromIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        }
        if (uri != null) {
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme == "content" || scheme == "file") {
                _pendingUri.value = uri
            }
        }
    }

    fun clear() {
        _pendingUri.value = null
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PdfIntentBus.emitFromIntent(intent)
        configureFastCoverImageLoader()
        com.example.openshelf.data.BatteryAwareSyncScheduler.schedulePeriodicSync(applicationContext)
        enableEdgeToEdge()
        setContent {
            OpenShelfApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        PdfIntentBus.emitFromIntent(intent)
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
