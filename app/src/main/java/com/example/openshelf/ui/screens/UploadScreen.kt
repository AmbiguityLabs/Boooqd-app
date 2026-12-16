package com.example.openshelf.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.engine.rust.NativeRustPdfBridge
import com.example.engine.rust.RustCompressionConfig
import com.example.engine.rust.RustCompressionMode
import com.example.engine.rust.RustCompressionProgress
import com.example.engine.rust.RustCompressionResult
import com.example.engine.rust.RustPdfTriageReport
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.PdfProbeReport
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Category
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.UserQuota
import com.example.openshelf.model.UserSession
import com.example.openshelf.ui.components.AnimatedCheckToggle
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.BookUploadManuscriptCard
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdChipBorder
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private data class StagedPdfInfo(
    val file: File,
    val displayName: String,
    val probe: PdfProbeReport,
    val rustTriage: RustPdfTriageReport?,
    val autoCoverFile: File?,
    val autoCoverBitmap: Bitmap?,
)

@Composable
fun UploadScreen(
    session: UserSession?,
    categories: List<Category>,
    quota: UserQuota?,
    lang: AppLang,
    useBnDigits: Boolean,
    isUploading: Boolean,
    uploadProgress: Float,
    uploadError: String? = null,
    onClearUploadError: () -> Unit = {},
    onOpenAuth: () -> Unit,
    onUploadBook: (
        pdfFile: File,
        coverFile: File?,
        title: String,
        author: String,
        category: String,
        categoryId: Int?,
        language: String,
        description: String,
        publishedYear: Int?,
        editionLabel: String?,
        isPrivate: Boolean,
        onSuccess: () -> Unit,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val isBn = lang == AppLang.BN

    var stagedPdf by remember { mutableStateOf<StagedPdfInfo?>(null) }
    var isAnalyzingPdf by remember { mutableStateOf(false) }
    var pdfError by remember { mutableStateOf<String?>(null) }
    var customCoverFile by remember { mutableStateOf<File?>(null) }
    var customCoverUri by remember { mutableStateOf<Uri?>(null) }

    // Rust PDF Pipeline Optimization state
    var optimizationMode by remember { mutableStateOf(RustCompressionMode.ZERO_LOSS_STRICT) }
    var isOptimizingPdf by remember { mutableStateOf(false) }
    var optimizeProgress by remember { mutableStateOf<RustCompressionProgress?>(null) }
    var optimizedResult by remember { mutableStateOf<RustCompressionResult?>(null) }
    var optimizedFile by remember { mutableStateOf<File?>(null) }

    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var language by remember { mutableStateOf("bn") }
    var description by remember { mutableStateOf("") }
    var publishedYearText by remember { mutableStateOf("") }
    var editionLabel by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var rightsConfirmed by remember { mutableStateOf(false) }
    var attemptedSubmit by remember { mutableStateOf(false) }
    var pdfShake by remember { mutableIntStateOf(0) }
    var metaShake by remember { mutableIntStateOf(0) }
    var rightsShake by remember { mutableIntStateOf(0) }
    var submitErrorShake by remember { mutableIntStateOf(0) }
    var uploadSuccessCheck by remember { mutableStateOf(false) }
    var pipelineLearnMore by remember { mutableStateOf(false) }

    LaunchedEffect(uploadSuccessCheck) {
        if (uploadSuccessCheck) {
            delay(2400L)
            uploadSuccessCheck = false
        }
    }

    // Zero-permission SAF PDF picker (accepts all MIME types so vendor file pickers/Drive/Telegram never grey out PDFs; magic %PDF- header enforced right after)
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isAnalyzingPdf = true
        pdfError = null
        onClearUploadError()
        optimizedResult = null
        optimizedFile = null
        optimizeProgress = null
        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
                        stagingDir.listFiles()?.forEach { old ->
                            if (old.name.startsWith("staged_") || old.name.startsWith("opt_") || old.name.startsWith("auto_cover_")) {
                                runCatching { old.delete() }
                            }
                        }
                        val rawName = queryDisplayName(context, uri)
                        val displayName = rawName?.takeIf { it.isNotBlank() } ?: "book_${System.currentTimeMillis()}.pdf"
                        val target = File(stagingDir, "staged_${System.currentTimeMillis()}.pdf")
                        val maxBytes = 500L * 1024L * 1024L
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            FileOutputStream(target).use { out ->
                                val buf = ByteArray(131072)
                                var copied = 0L
                                while (true) {
                                    val n = input.read(buf)
                                    if (n < 0) break
                                    if (n == 0) continue
                                    copied += n
                                    if (copied > maxBytes) {
                                        out.close()
                                        target.delete()
                                        error(
                                            if (isBn) {
                                                "ফাইলের সাইজ সর্বোচ্চ ৫০০ এমবি সীমা অতিক্রম করেছে"
                                            } else {
                                                "File exceeds the 500 MB upload limit"
                                            },
                                        )
                                    }
                                    out.write(buf, 0, n)
                                }
                            }
                        } ?: error(
                            if (isBn) {
                                "নির্বাচিত ফাইলটি পড়া যাচ্ছে না। ফাইল ম্যানেজার বা ডাউনলোড ফোল্ডার থেকে চেষ্টা করুন।"
                            } else {
                                "Cannot read selected file. Try picking it from Downloads or local storage."
                            },
                        )

                        if (target.length() < 16L) {
                            target.delete()
                            error(if (isBn) "ফাইলটি খালি বা অসম্পূর্ণ" else "Selected file is empty or unreadable")
                        }

                        val probe = BoooqdNativeCore.probeAndHashPdfFile(target)
                        if (!probe.isValidHeader) {
                            target.delete()
                            error(
                                if (isBn) {
                                    "এটি বৈধ PDF ফাইল নয় (%PDF- হেডার পাওয়া যায়নি)"
                                } else {
                                    "Selected file is not a valid PDF document (%PDF- header missing)"
                                },
                            )
                        }
                        if (probe.isEncrypted) {
                            target.delete()
                            error(if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF আপলোড করা যাবে না" else "Password-protected PDFs cannot be uploaded")
                        }

                        // Structural Rust PDF Triage (`pdfforge_core`)
                        val triage = runCatching {
                            NativeRustPdfBridge.analyzePdf(target, displayName).getOrNull()
                        }.getOrNull()

                        // Extract first page cover image automatically
                        var coverFile: File? = null
                        var coverBitmap: Bitmap? = null
                        runCatching {
                            ParcelFileDescriptor.open(target, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                                PdfRenderer(pfd).use { renderer ->
                                    if (renderer.pageCount > 0) {
                                        renderer.openPage(0).use { page ->
                                            val w = 480
                                            val h = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * w)
                                                .toInt().coerceIn(320, 800)
                                            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                            Canvas(bmp).drawColor(AndroidColor.WHITE)
                                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                            val outCover = File(stagingDir, "auto_cover_${System.currentTimeMillis()}.jpg")
                                            FileOutputStream(outCover).use { fos ->
                                                bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                                            }
                                            coverFile = outCover
                                            coverBitmap = bmp
                                        }
                                    }
                                }
                            }
                        }

                        StagedPdfInfo(
                            file = target,
                            displayName = displayName,
                            probe = probe,
                            rustTriage = triage,
                            autoCoverFile = coverFile,
                            autoCoverBitmap = coverBitmap,
                        )
                    }
                }
                result.onSuccess { info ->
                    stagedPdf = info
                    val t = info.rustTriage
                    if (t != null && (t.colorScanPages > 0 || t.hybridPages > 0) && t.vectorPages == 0) {
                        optimizationMode = RustCompressionMode.MRC_VISUALLY_LOSSLESS
                    }
                    if (title.isBlank()) {
                        title = info.displayName.removeSuffix(".pdf").removeSuffix(".PDF").replace('_', ' ')
                    }
                }.onFailure { err ->
                    pdfError = err.message ?: if (isBn) "PDF যাচাই করা যায়নি" else "Could not inspect PDF"
                }
            } finally {
                isAnalyzingPdf = false
            }
        }
    }

    // Zero-permission Android Photo Picker for custom cover
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        customCoverUri = uri
        scope.launch(Dispatchers.IO) {
            runCatching {
                val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
                val out = File(stagingDir, "custom_cover_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(out).use { fos -> input.copyTo(fos) }
                }
                customCoverFile = out
            }
        }
    }

    if (session == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(24.dp),
                tone = BoooqdGlassTone.CARD,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Text(
                        text = if (isBn) "বই আপলোড করুন" else "Contribute a Book",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBn) {
                            "কমিউনিটি লাইব্রেরিতে বই শেয়ার করতে বা আপনার প্রাইভেট শেলফে পিডিএফ রাখতে Google দিয়ে সাইন ইন করুন।"
                        } else {
                            "Sign in with your Google account to share open books with the community or keep PDFs in your private shelf."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenAuth,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("upload_signin_button"),
                    ) {
                        Text(if (isBn) "Google দিয়ে সাইন ইন করুন" else "Sign in with Google")
                    }
                }
            }
        }
        return
    }

    val chosenCategory = selectedCategory ?: categories.firstOrNull()
    val effectiveCategoryName = chosenCategory?.name ?: "General"
    val effectiveCategoryId = chosenCategory?.id
    val effectivePdfFile = optimizedFile?.takeIf { it.exists() && it.length() > 100L } ?: stagedPdf?.file?.takeIf { it.exists() && it.length() > 16L }
    val missingUploadReason = when {
        effectivePdfFile == null -> if (isBn) "প্রথমে একটি PDF ফাইল নির্বাচন করুন।" else "Select a PDF document first."
        title.trim().length < 2 -> if (isBn) "বইয়ের নাম লিখুন (কমপক্ষে ২ অক্ষর)।" else "Enter the book title (minimum 2 characters)."
        author.trim().length < 2 -> if (isBn) "লেখকের নাম লিখুন (কমপক্ষে ২ অক্ষর)।" else "Enter the author name (minimum 2 characters)."
        !rightsConfirmed -> if (isBn) "উপরে শেয়ার করার অনুমতি বক্সটি টিক দিন।" else "Confirm the sharing permission checkbox above."
        else -> null
    }
    val canSubmit = !isUploading && !isOptimizingPdf && missingUploadReason == null

    val uploadListState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (uploadListState.firstVisibleItemIndex > 0) 1f
            else (uploadListState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction, isBn) {
        scrollCollapse?.reportScroll(
            OpenShelfTab.UPLOAD,
            if (isBn) "বই আপলোড" else "Upload",
            collapseFraction,
        )
    }

    LazyColumn(
        state = uploadListState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance(108.dp)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "upload_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isBn) "বই আপলোড" else "Upload Book",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isBn) {
                        "স্মার্ট PDF অপটিমাইজেশন ও স্বয়ংক্রিয় কভারসহ আপনার বই শেয়ার করুন।"
                    } else {
                        "Share your PDF with smart file optimization and automatic cover extraction."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (quota != null && !quota.unlimited && quota.uploads.limit > 0) {
                    Text(
                        text = if (isBn) {
                            "আজকের আপলোড কোটা: ${Formatters.digits("${quota.uploads.used}/${quota.uploads.limit}", useBnDigits)}"
                        } else {
                            "Today's upload quota: ${quota.uploads.used}/${quota.uploads.limit}"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        // Animated Material You Progress Card while uploading (`BookUploadManuscript.tsx`)
        item(key = "upload_progress") {
            AnimatedVisibility(
                visible = isUploading,
                enter = BoooqdMotion.expandPanelEnter(),
                exit = BoooqdMotion.collapsePanelExit(),
            ) {
                val info = stagedPdf
                BookUploadManuscriptCard(
                    title = title,
                    author = author,
                    progress = uploadProgress,
                    bytesTotal = effectivePdfFile?.length() ?: info?.probe?.fileSizeBytes ?: 0L,
                    pageCount = info?.rustTriage?.pageCount ?: info?.probe?.estimatedPages ?: 0,
                    lang = lang,
                    useBnDigits = useBnDigits,
                )
            }
        }

        // PDF Drop / Picker Card
        item(key = "upload_pdf_picker") {
            val showPdfMissing = attemptedSubmit && effectivePdfFile == null
            BoooqdGlassSurface(
                onClick = { pdfPicker.launch(arrayOf("*/*")) },
                enabled = !isUploading && !isAnalyzingPdf && !isOptimizingPdf,
                shape = RoundedCornerShape(20.dp),
                tone = if (stagedPdf != null) BoooqdGlassTone.SUBTLE else BoooqdGlassTone.CARD,
                borderColor = when {
                    showPdfMissing || !pdfError.isNullOrBlank() -> MaterialTheme.colorScheme.error
                    stagedPdf != null -> MaterialTheme.colorScheme.primary
                    else -> glass.border
                },
                borderWidth = if (showPdfMissing || !pdfError.isNullOrBlank()) 1.dp else 0.75.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdErrorShake(pdfShake)
                    .testTag("upload_pick_pdf_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (showPdfMissing) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                        } else {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        },
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (isAnalyzingPdf) {
                                com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                                    size = 28.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                Icon(
                                    imageVector = if (stagedPdf != null) Icons.Filled.CheckCircle else Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = if (showPdfMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stagedPdf?.displayName
                                ?: if (isBn) "PDF ফাইল নির্বাচন করুন *" else "Select PDF Document *",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                isAnalyzingPdf -> if (isBn) "PDF যাচাই করা হচ্ছে..." else "Inspecting PDF document..."
                                stagedPdf != null -> {
                                    val info = stagedPdf!!
                                    val sizeStr = Formatters.fileSize(effectivePdfFile?.length() ?: info.probe.fileSizeBytes, useBnDigits)
                                    val ver = "PDF ${info.probe.versionMajor}.${info.probe.versionMinor}"
                                    val pages = info.rustTriage?.pageCount ?: info.probe.estimatedPages
                                    val pagesStr = if (pages > 0) " • ${Formatters.digits(pages.toString(), useBnDigits)}p" else ""
                                    val readyTag = if (isBn) "যাচাই সম্পন্ন" else "Verified"
                                    "$sizeStr • $ver$pagesStr • $readyTag"
                                }
                                showPdfMissing -> if (isBn) "আপলোডের জন্য একটি PDF ফাইল বেছে নিন" else "Tap here to pick a PDF file"
                                else -> if (isBn) "সর্বোচ্চ ৫০০ এমবি • পাসওয়ার্ড ছাড়া PDF" else "Up to 500 MB • Unencrypted PDF"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (showPdfMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (stagedPdf != null && !isUploading && !isAnalyzingPdf && !isOptimizingPdf) {
                        IconButton(
                            onClick = {
                                stagedPdf = null
                                optimizedResult = null
                                optimizedFile = null
                                optimizeProgress = null
                                pdfError = null
                            },
                            modifier = Modifier.testTag("upload_clear_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "PDF সরান" else "Clear selected PDF",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            if (!pdfError.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pdfError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        // Rust Core (`pdfforge_core`) Triage & Lossless Optimization Panel
        if (stagedPdf?.rustTriage != null) {
            val triage = stagedPdf!!.rustTriage!!
            item(key = "rust_triage_panel") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_rust_triage_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Outlined.Memory, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "স্মার্ট PDF অপটিমাইজেশন" else "Smart PDF Optimization",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isBn) "মান অক্ষুণ্ণ রেখে ফাইলের আকার ছোট করুন" else "Reduce file size without losing reading clarity",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            TriageBadgePill(
                                label = "${Formatters.number(triage.objectCount, useBnDigits)} ${if (isBn) "অবজেক্ট" else "objs"}",
                            )
                            if (triage.vectorPages > 0) {
                                TriageBadgePill("${Formatters.number(triage.vectorPages, useBnDigits)} Vector")
                            }
                            if (triage.bwScanPages > 0) {
                                TriageBadgePill("${Formatters.number(triage.bwScanPages, useBnDigits)} B&W Scan")
                            }
                            if (triage.colorScanPages > 0) {
                                TriageBadgePill("${Formatters.number(triage.colorScanPages, useBnDigits)} Color")
                            }
                            if (triage.duplicateStreamsFound > 0) {
                                TriageBadgePill("${Formatters.number(triage.duplicateStreamsFound, useBnDigits)} Dup Streams")
                            }
                            if (triage.metadataBloatBytes > 0L) {
                                TriageBadgePill("Bloat ${Formatters.fileSize(triage.metadataBloatBytes, useBnDigits)}")
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS,
                                onClick = { optimizationMode = RustCompressionMode.MRC_VISUALLY_LOSSLESS },
                                enabled = !isOptimizingPdf && !isUploading,
                                border = boooqdChipBorder(
                                    selected = optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS,
                                    enabled = !isOptimizingPdf && !isUploading,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(if (isBn) "ভিজ্যুয়াল লসলেস (MRC)" else "Visually Lossless (MRC)") },
                            )
                            FilterChip(
                                selected = optimizationMode == RustCompressionMode.ZERO_LOSS_STRICT,
                                onClick = { optimizationMode = RustCompressionMode.ZERO_LOSS_STRICT },
                                enabled = !isOptimizingPdf && !isUploading,
                                border = boooqdChipBorder(
                                    selected = optimizationMode == RustCompressionMode.ZERO_LOSS_STRICT,
                                    enabled = !isOptimizingPdf && !isUploading,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(if (isBn) "১০০% লসলেস" else "Zero-Loss Strict") },
                            )
                            FilterChip(
                                selected = optimizationMode == RustCompressionMode.HYBRID_SMART,
                                onClick = { optimizationMode = RustCompressionMode.HYBRID_SMART },
                                enabled = !isOptimizingPdf && !isUploading,
                                border = boooqdChipBorder(
                                    selected = optimizationMode == RustCompressionMode.HYBRID_SMART,
                                    enabled = !isOptimizingPdf && !isUploading,
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(if (isBn) "হাইব্রিড স্মার্ট" else "Hybrid Smart") },
                            )
                        }

                        if (isOptimizingPdf) {
                            val prog = optimizeProgress
                            com.example.openshelf.ui.components.M3ExpressiveLinearProgress(
                                progress = { (prog?.progressFraction ?: 0.1f).coerceIn(0.05f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            ShimmerSweepText(
                                text = prog?.currentDetail ?: if (isBn) "PDF অপটিমাইজ হচ্ছে..." else "Optimizing your PDF...",
                                style = MaterialTheme.typography.labelSmall,
                                baseColor = MaterialTheme.colorScheme.primary,
                                highlightColor = MaterialTheme.colorScheme.tertiary,
                            )
                        } else if (optimizedResult != null) {
                            val res = optimizedResult!!
                            val saved = (res.originalBytes - res.compressedBytes).coerceAtLeast(0L)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AnimatedSuccessCheck(
                                        visible = true,
                                        size = 24.dp,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                    )
                                    val modeLabelBn = if (res.mode == RustCompressionMode.MRC_VISUALLY_LOSSLESS) "ভিজ্যুয়াল লসলেস (MRC)" else "যাচাইকৃত লসলেস"
                                    val modeLabelEn = if (res.mode == RustCompressionMode.MRC_VISUALLY_LOSSLESS) "Visually Lossless MRC" else "Verified Lossless"
                                    Text(
                                        text = if (saved > 0L) {
                                            if (isBn) {
                                                "$modeLabelBn (${Formatters.digits("${res.elapsedMs}ms", useBnDigits)}) • সাশ্রয় ${Formatters.fileSize(saved, useBnDigits)}"
                                            } else {
                                                "$modeLabelEn (${res.elapsedMs}ms) • Saved ${Formatters.fileSize(saved, useBnDigits)}"
                                            }
                                        } else {
                                            if (isBn) "যাচাই সম্পন্ন — ফাইলটি আগে থেকেই অপটিমাল" else "$modeLabelEn — File is already optimal"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val info = stagedPdf ?: return@OutlinedButton
                                    isOptimizingPdf = true
                                    scope.launch {
                                        val outFile = File(info.file.parentFile, "opt_${info.file.name}")
                                        val runRes = withContext(Dispatchers.IO) {
                                            NativeRustPdfBridge.compressPdf(
                                                inputFile = info.file,
                                                displayName = info.displayName,
                                                outputFile = outFile,
                                                config = RustCompressionConfig(mode = optimizationMode),
                                                onProgress = { p -> optimizeProgress = p },
                                            )
                                        }
                                        isOptimizingPdf = false
                                        runRes.onSuccess { res ->
                                            optimizedResult = res
                                            if (!res.alreadyOptimal && outFile.exists() && outFile.length() > 100L) {
                                                optimizedFile = outFile
                                            }
                                        }.onFailure { err ->
                                            pdfError = err.message
                                        }
                                    }
                                },
                                enabled = !isUploading,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("upload_optimize_pdf_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.AutoFixHigh,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS && isBn -> "স্ক্যানড PDF অপটিমাইজ করুন (MRC)"
                                        optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS -> "Optimize Scanned PDF (MRC)"
                                        isBn -> "লসলেস PDF অপটিমাইজ করুন"
                                        else -> "Run Lossless PDF Optimization"
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Cover preview & Zero-permission Photo Picker override
        if (stagedPdf != null) {
            item {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(64.dp)
                                .aspectRatio(2f / 3f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                customCoverUri != null -> {
                                    SubcomposeAsyncImage(
                                        model = customCoverUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                stagedPdf?.autoCoverBitmap != null -> {
                                    Image(
                                        bitmap = stagedPdf!!.autoCoverBitmap!!.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                                else -> {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (customCoverUri != null) {
                                    if (isBn) "কাস্টম কভার নির্বাচিত" else "Custom cover selected"
                                } else {
                                    if (isBn) "প্রথম পৃষ্ঠা থেকে অটো কভার" else "Auto cover from page 1"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            OutlinedButton(
                                onClick = {
                                    coverPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !isUploading,
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("upload_pick_cover_button"),
                            ) {
                                Icon(
                                    Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "কভার পরিবর্তন করুন" else "Choose Custom Cover")
                            }
                        }
                    }
                }
            }
        }

        // Metadata fields
        item(key = "upload_metadata") {
            Column(
                modifier = Modifier.boooqdErrorShake(metaShake),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; onClearUploadError() },
                    label = { Text(if (isBn) "বইয়ের নাম *" else "Book Title *") },
                    isError = attemptedSubmit && title.trim().length < 2,
                    singleLine = true,
                    enabled = !isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input"),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it; onClearUploadError() },
                    label = { Text(if (isBn) "লেখকের নাম *" else "Author Name *") },
                    isError = attemptedSubmit && author.trim().length < 2,
                    singleLine = true,
                    enabled = !isUploading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_author_input"),
                )

                Text(
                    text = if (isBn) "ক্যাটাগরি *" else "Category *",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        val isSel = chosenCategory?.id == cat.id
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedCategory = cat; onClearUploadError() },
                            enabled = !isUploading,
                            border = boooqdChipBorder(selected = isSel, enabled = !isUploading),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(cat.name) },
                        )
                    }
                }

                Text(
                    text = if (isBn) "ভাষা" else "Language",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                val langs = listOf("bn", "en", "ar", "hi", "ur")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(langs) { code ->
                        val isSel = language == code
                        FilterChip(
                            selected = isSel,
                            onClick = { language = code; onClearUploadError() },
                            enabled = !isUploading,
                            border = boooqdChipBorder(selected = isSel, enabled = !isUploading),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(Formatters.langLabel(code, lang)) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = publishedYearText,
                        onValueChange = { publishedYearText = it.filter(Char::isDigit).take(4) },
                        label = { Text(if (isBn) "প্রকাশকাল" else "Year") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        enabled = !isUploading,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = editionLabel,
                        onValueChange = { editionLabel = it },
                        label = { Text(if (isBn) "সংস্করণ (ঐচ্ছিক)" else "Edition") },
                        singleLine = true,
                        enabled = !isUploading,
                        modifier = Modifier.weight(1.4f),
                    )
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isBn) "সংক্ষিপ্ত বিবরণ" else "Description") },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isUploading,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Privacy + Rights Confirmation (#5 stretch switch + #20 animated check)
        item(key = "upload_rights") {
            val showRightsMissing = attemptedSubmit && !rightsConfirmed
            BoooqdGlassSurface(
                shape = RoundedCornerShape(18.dp),
                tone = BoooqdGlassTone.CARD,
                borderColor = if (showRightsMissing) MaterialTheme.colorScheme.error else glass.border,
                borderWidth = if (showRightsMissing) 1.dp else 0.75.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdErrorShake(rightsShake),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = if (isBn) "প্রাইভেট আপলোড" else "Keep Private",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = if (isBn) "শুধুমাত্র আপনার নিজের লাইব্রেরিতে দেখা যাবে" else "Visible only to you in your personal shelf",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        AnimatedStretchSwitch(
                            checked = isPrivate,
                            onCheckedChange = { if (!isUploading) isPrivate = it },
                        )
                    }

                    AnimatedCheckToggle(
                        checked = rightsConfirmed,
                        onCheckedChange = {
                            if (!isUploading) {
                                rightsConfirmed = it
                                onClearUploadError()
                            }
                        },
                        label = if (isBn) {
                            "আমি নিশ্চিত করছি যে এই বইটি পাবলিক ডোমেইন, ওপেন-লাইসেন্সড অথবা শেয়ার করার অনুমতি আমার রয়েছে।"
                        } else {
                            "I confirm this work is public domain, openly licensed, or I hold permission to share it."
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_rights_checkbox"),
                    )
                }
            }
        }

        // Learn more about Dual Rust PDF Pipeline (#19)
        item(key = "upload_learn_more") {
            LearnMoreAccordionCard(
                title = if (isBn) "আরও জানুন • PDF অপটিমাইজেশন ও প্রকাশনা নির্দেশিকা" else "Learn more • PDF optimization & publishing guidelines",
                expanded = pipelineLearnMore,
                onToggle = { pipelineLearnMore = !pipelineLearnMore },
            ) {
                Text(
                    text = if (isBn) {
                        "আপলোডের আগে আপনার ডিভাইসেই ফাইলটি নিরাপদে যাচাই ও হালকা করা হয়, এবং প্রথম পাতা থেকে স্বয়ংক্রিয়ভাবে কভার তৈরি হয়।"
                    } else {
                        "Each PDF is checked on your device for integrity, optionally compressed while preserving clarity, and given an automatic cover from its first page."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Submit CTA with clear inline error feedback, auto-scroll, shake & celebration
        item(key = "upload_submit") {
            val submitInteraction = remember { MutableInteractionSource() }
            val activeBannerError = when {
                !uploadError.isNullOrBlank() -> uploadError
                attemptedSubmit && missingUploadReason != null -> missingUploadReason
                else -> null
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = !activeBannerError.isNullOrBlank()) {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        borderWidth = 0.9.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = activeBannerError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        if (!canSubmit) {
                            attemptedSubmit = true
                            submitErrorShake++
                            val pdfVisible = effectivePdfFile != null
                            val triageExtra = if (stagedPdf?.rustTriage != null) 1 else 0
                            val coverExtra = if (stagedPdf != null) 1 else 0
                            val metaIndex = 3 + triageExtra + coverExtra
                            val rightsIndex = metaIndex + 1
                            scope.launch {
                                when {
                                    !pdfVisible -> {
                                        pdfShake++
                                        uploadListState.animateScrollToItem(2)
                                    }
                                    title.trim().length < 2 || author.trim().length < 2 -> {
                                        metaShake++
                                        uploadListState.animateScrollToItem(metaIndex)
                                    }
                                    !rightsConfirmed -> {
                                        rightsShake++
                                        uploadListState.animateScrollToItem(rightsIndex)
                                    }
                                }
                            }
                            return@Button
                        }
                        attemptedSubmit = false
                        onClearUploadError()
                        val info = stagedPdf ?: return@Button
                        val submitFile = effectivePdfFile ?: info.file
                        val coverToUse = customCoverFile ?: info.autoCoverFile
                        val year = publishedYearText.toIntOrNull()?.takeIf { it in 1000..2100 }
                        onUploadBook(
                            submitFile,
                            coverToUse,
                            title.trim(),
                            author.trim(),
                            effectiveCategoryName,
                            effectiveCategoryId,
                            language,
                            description.trim(),
                            year,
                            editionLabel.trim().ifBlank { null },
                            isPrivate,
                        ) {
                            celebration?.fireConfetti()
                            uploadSuccessCheck = true
                            attemptedSubmit = false
                            stagedPdf = null
                            optimizedResult = null
                            optimizedFile = null
                            optimizeProgress = null
                            customCoverFile = null
                            customCoverUri = null
                            title = ""
                            author = ""
                            description = ""
                            publishedYearText = ""
                            editionLabel = ""
                            rightsConfirmed = false
                        }
                    },
                    enabled = !isUploading && !isOptimizingPdf,
                    interactionSource = submitInteraction,
                    shape = CircleShape,
                    modifier = Modifier
                        .boooqdErrorShake(submitErrorShake)
                        .boooqdPressScale(submitInteraction)
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("upload_submit_button"),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUploading) {
                            if (isBn) "আপলোড হচ্ছে..." else "Uploading..."
                        } else {
                            if (isBn) "লাইব্রেরিতে জমা দিন" else "Submit to Library"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                AnimatedSuccessCheck(
                    visible = uploadSuccessCheck,
                    size = 44.dp,
                    accentColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun TriageBadgePill(label: String) {
    Surface(
        shape = CircleShape,
        color = LocalBoooqdGlass.current.pillBg,
        border = BorderStroke(0.75.dp, LocalBoooqdGlass.current.border),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }.getOrNull()
}
