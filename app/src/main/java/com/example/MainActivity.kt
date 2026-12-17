package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.openshelf.model.AppLang
import com.example.openshelf.ui.OpenShelfApp
import com.example.openshelf.ui.viewmodel.OpenShelfViewModel
import com.example.openshelf.ui.viewmodel.onAppResumed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    private val viewModel: OpenShelfViewModel by viewModels()
    private var pendingExportSourceFile: File? = null

    private val createExportDocLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { destUri: Uri? ->
        val src = pendingExportSourceFile
        pendingExportSourceFile = null
        if (destUri != null && src != null && src.exists()) {
            lifecycleScope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        contentResolver.openOutputStream(destUri)?.use { out ->
                            src.inputStream().use { input ->
                                input.copyTo(out)
                            }
                            out.flush()
                        } ?: error("Cannot open destination")
                    }.isSuccess
                }
                val isBn = viewModel.uiState.value.prefs.lang == AppLang.BN
                Toast.makeText(
                    this@MainActivity,
                    if (ok) {
                        if (isBn) "ডিভাইসে সেভ করা হয়েছে" else "Saved to device"
                    } else {
                        if (isBn) "ফাইল এক্সপোর্ট ব্যর্থ হয়েছে" else "Failed to export file"
                    },
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (savedInstanceState == null) {
            viewModel.handleIncomingIntent(intent)
        }
        observeActivityEvents()

        setContent {
            OpenShelfApp(viewModel = viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    private fun observeActivityEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.openAuthUrlEvent.collect { url ->
                        runCatching {
                            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                            startActivity(browserIntent)
                        }.onFailure {
                            val isBn = viewModel.uiState.value.prefs.lang == AppLang.BN
                            Toast.makeText(
                                this@MainActivity,
                                if (isBn) "ব্রাউজার খোলা যায়নি" else "Unable to open sign-in browser",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                }
                launch {
                    viewModel.shareFileEvent.collect { (file, mimeType) ->
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                this@MainActivity,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                file,
                            )
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = mimeType
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            startActivity(Intent.createChooser(sendIntent, file.name))
                        }
                    }
                }
                launch {
                    viewModel.exportBookFileEvent.collect { (book, file) ->
                        pendingExportSourceFile = file
                        val safeTitle = book.title
                            .replace(Regex("[^a-zA-Z0-9._ -]"), "_")
                            .trim()
                            .ifBlank { "book" }
                        val ext = book.format?.trim()?.lowercase()?.ifBlank { "pdf" } ?: "pdf"
                        createExportDocLauncher.launch("$safeTitle.$ext")
                    }
                }
            }
        }
    }
}
