package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.IntentCompat
import androidx.lifecycle.lifecycleScope
import com.example.openshelf.ui.OpenShelfApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

object WebLinkIntentBus {
    private val _pendingUri = MutableStateFlow<Uri?>(null)
    val pendingUri: StateFlow<Uri?> = _pendingUri.asStateFlow()

    internal fun isAllowedWebLink(uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()
        return scheme == "https" && (host == "boooqd.com" || host == "www.boooqd.com")
    }

    fun emitFromIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        if (isAllowedWebLink(uri)) {
            _pendingUri.value = uri
        }
    }

    fun clear() {
        _pendingUri.value = null
    }
}

object PdfIntentBus {
    private val _pendingRequest = MutableStateFlow<PdfLaunchRequest?>(null)
    val pendingRequest: StateFlow<PdfLaunchRequest?> = _pendingRequest.asStateFlow()

    fun isSafeIncomingUri(context: android.content.Context, uri: Uri): Boolean {
        val scheme = uri.scheme?.lowercase().orEmpty()
        if (scheme == "content") return true
        if (scheme != "file") return false
        val rawPath = uri.path ?: return false
        return runCatching {
            val targetPath = java.io.File(rawPath).canonicalPath
            val privateRoots = listOfNotNull(
                context.applicationInfo?.dataDir,
                context.filesDir?.parent,
                context.filesDir?.canonicalPath,
                context.cacheDir?.canonicalPath,
            ).map { java.io.File(it).canonicalPath }
            privateRoots.none { root ->
                targetPath == root || targetPath.startsWith(root + java.io.File.separator)
            }
        }.getOrDefault(false)
    }

    fun emitFromIntent(intent: Intent?, context: android.content.Context? = null) {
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
            val allowed = if (context != null) {
                isSafeIncomingUri(context, uri)
            } else {
                uri.scheme?.lowercase().orEmpty() == "content"
            }
            if (allowed) {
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
        val launchedFromHistory = (intent?.flags ?: 0) and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !launchedFromHistory) {
            WebLinkIntentBus.emitFromIntent(intent)
            PdfIntentBus.emitFromIntent(intent, this)
        }
        enableEdgeToEdge()
        setContent {
            OpenShelfApp()
        }
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            com.example.openshelf.data.BatteryAwareSyncScheduler.schedulePeriodicSync(appCtx)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        WebLinkIntentBus.emitFromIntent(intent)
        PdfIntentBus.emitFromIntent(intent, this)
    }
}
