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

enum class PdfLaunchAction {
    VIEW,
    UPLOAD,
}

data class PdfLaunchRequest(
    val uri: Uri,
    val action: PdfLaunchAction,
    val displayName: String? = null,
    val requestId: Long = System.nanoTime(),
)

object PdfIntentBus {
    private val _pendingRequest = MutableStateFlow<PdfLaunchRequest?>(null)
    val pendingRequest: StateFlow<PdfLaunchRequest?> = _pendingRequest.asStateFlow()

    fun emitFromIntent(intent: Intent?) {
        if (intent == null) return
        val uri: Uri? = when (intent.action) {
            MainActivity.ACTION_OPEN_SHARED_PDF -> intent.data
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            else -> null
        }
        if (uri != null) {
            val scheme = uri.scheme?.lowercase().orEmpty()
            if (scheme == "content" || scheme == "file") {
                val actionExtra = intent.getStringExtra(MainActivity.EXTRA_PDF_ACTION)
                val resolvedAction = when {
                    actionExtra == PdfLaunchAction.UPLOAD.name -> PdfLaunchAction.UPLOAD
                    actionExtra == PdfLaunchAction.VIEW.name -> PdfLaunchAction.VIEW
                    intent.action == Intent.ACTION_SEND -> PdfLaunchAction.UPLOAD
                    else -> PdfLaunchAction.VIEW
                }
                val displayName = intent.getStringExtra(MainActivity.EXTRA_PDF_DISPLAY_NAME)
                _pendingRequest.value = PdfLaunchRequest(
                    uri = uri,
                    action = resolvedAction,
                    displayName = displayName,
                )
            }
        }
    }

    fun clear() {
        _pendingRequest.value = null
    }
}

class MainActivity : ComponentActivity() {

    companion object {
        const val ACTION_OPEN_SHARED_PDF = "com.boooqd.app.ACTION_OPEN_SHARED_PDF"
        const val EXTRA_PDF_ACTION = "extra_pdf_action"
        const val EXTRA_PDF_DISPLAY_NAME = "extra_pdf_display_name"
    }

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
