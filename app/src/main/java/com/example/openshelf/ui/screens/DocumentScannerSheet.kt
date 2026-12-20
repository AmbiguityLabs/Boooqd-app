package com.example.openshelf.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CropFree
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.openshelf.core.DocumentScannerEngine
import com.example.openshelf.core.ScanCaptureMode
import com.example.openshelf.core.ScanFilterMode
import com.example.openshelf.core.ScanPoint
import com.example.openshelf.core.ScanQuad
import com.example.openshelf.core.ScanQualityPreset
import com.example.openshelf.core.ScannedPageItem
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.hypot
import kotlin.math.min

private enum class ScannerStage { CAMERA, REVIEW }

/**
 * Authentic CamScanner-inspired dual-mode scanner dialog:
 * - [ScanCaptureMode.SINGLE]: captures 1 photo and jumps straight to Review/Crop.
 * - [ScanCaptureMode.BATCH]: stays permanently inside the live CameraX viewfinder while queuing
 *   every shot directly into the PDF slot thumbnail stack & `#FF5252` counter badge.
 * - Global filter bar applies the selected filter & shadow removal to EVERY photo at once!
 */
@Composable
fun DocumentScannerSheet(
    lang: AppLang,
    useBnDigits: Boolean,
    onDismiss: () -> Unit,
    onPdfCreated: (pdfFile: File, displayName: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    var stage by remember { mutableStateOf(ScannerStage.CAMERA) }
    var captureMode by remember { mutableStateOf(ScanCaptureMode.SINGLE) }
    var pages by remember { mutableStateOf<List<ScannedPageItem>>(emptyList()) }
    var activeIndex by remember { mutableIntStateOf(0) }
    var isCropMode by remember { mutableStateOf(false) }

    // Global batch-wide settings: always applied to EVERY page simultaneously!
    var globalFilterMode by remember { mutableStateOf(ScanFilterMode.MAGIC_COLOR) }
    var globalShadowRemoval by remember { mutableStateOf(true) }
    var qualityPreset by remember { mutableStateOf(ScanQualityPreset.BALANCED) }

    var inFlightCaptureCount by remember { mutableIntStateOf(0) }
    var isBatchProcessing by remember { mutableStateOf(false) }
    var batchProgressDone by remember { mutableIntStateOf(0) }
    var batchProgressTotal by remember { mutableIntStateOf(0) }
    var batchStatusText by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val processingMutex = remember { Mutex() }

    val activePage = pages.getOrNull(activeIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0)))

    // Helper to apply filter, shadow removal, or quality preset to EVERY photo in the PDF slot at once
    fun applyGlobalSettingsToAll(
        newFilter: ScanFilterMode = globalFilterMode,
        newShadow: Boolean = globalShadowRemoval,
        newQuality: ScanQualityPreset = qualityPreset,
    ) {
        globalFilterMode = newFilter
        globalShadowRemoval = newShadow
        qualityPreset = newQuality
        if (pages.isEmpty()) return

        val snapshotIds = pages.map { it.id }
        isBatchProcessing = true
        batchProgressDone = 0
        batchProgressTotal = snapshotIds.size
        batchStatusText = if (isBn) {
            "সব পাতায় ${newFilter.labelBn} প্রয়োগ হচ্ছে..."
        } else {
            "Applying ${newFilter.labelEn} to all pages..."
        }
        errorMessage = null

        scope.launch {
            processingMutex.withLock {
                try {
                    snapshotIds.forEachIndexed { idx, pageId ->
                        val current = pages.firstOrNull { it.id == pageId } ?: return@forEachIndexed
                        val draft = current.copy(
                            filterMode = newFilter,
                            shadowRemoval = newShadow,
                        )
                        val processed = DocumentScannerEngine.processPage(context, draft, newQuality)
                        pages = pages.map { if (it.id == pageId) processed else it }
                        batchProgressDone = idx + 1
                    }
                } catch (t: Throwable) {
                    errorMessage = t.message ?: if (isBn) "ফিল্টার প্রয়োগ করা যায়নি" else "Failed to apply filter to all pages"
                } finally {
                    isBatchProcessing = false
                    batchStatusText = null
                }
            }
        }
    }

    fun reprocessSingleGeometry(pageId: String, transform: (ScannedPageItem) -> ScannedPageItem) {
        val current = pages.firstOrNull { it.id == pageId } ?: return
        val updatedDraft = transform(current).copy(
            filterMode = globalFilterMode,
            shadowRemoval = globalShadowRemoval,
        )
        pages = pages.map { if (it.id == pageId) updatedDraft else it }
        isBatchProcessing = true
        batchProgressDone = 0
        batchProgressTotal = 1
        batchStatusText = if (isBn) "পাতা ঠিক করা হচ্ছে..." else "Updating page..."
        errorMessage = null
        scope.launch {
            processingMutex.withLock {
                try {
                    val processed = DocumentScannerEngine.processPage(context, updatedDraft, qualityPreset)
                    pages = pages.map { if (it.id == pageId) processed else it }
                    batchProgressDone = 1
                } catch (t: Throwable) {
                    errorMessage = t.message ?: if (isBn) "পেজ প্রসেস ব্যর্থ হয়েছে" else "Could not update page"
                } finally {
                    isBatchProcessing = false
                    batchStatusText = null
                }
            }
        }
    }

    /**
     * Handles a raw camera capture file:
     * - Appends to PDF slot IMMEDIATELY so the counter badge increments instantaneously
     * - In BATCH mode: keeps camera open permanently!
     * - In SINGLE mode: transitions straight into Review for cropping & attaching.
     */
    fun handleCapturedPhotoFile(rawFile: File) {
        val newItemId = java.util.UUID.randomUUID().toString()
        val placeholder = ScannedPageItem(
            id = newItemId,
            sourcePath = rawFile.absolutePath,
            quad = ScanQuad.fullPage(),
            filterMode = globalFilterMode,
            shadowRemoval = globalShadowRemoval,
        )
        val insertIndex = pages.size
        pages = pages + placeholder
        if (captureMode == ScanCaptureMode.SINGLE) {
            activeIndex = insertIndex
            isCropMode = false
            stage = ScannerStage.REVIEW
        }

        inFlightCaptureCount++
        scope.launch {
            try {
                val normalized = DocumentScannerEngine.normalizeCapturedFile(rawFile)
                val detectedQuad = DocumentScannerEngine.detectDocumentQuad(normalized.absolutePath)
                processingMutex.withLock {
                    val current = pages.firstOrNull { it.id == newItemId } ?: run {
                        runCatching { normalized.delete() }
                        return@withLock
                    }
                    val draft = current.copy(
                        sourcePath = normalized.absolutePath,
                        quad = detectedQuad,
                        filterMode = globalFilterMode,
                        shadowRemoval = globalShadowRemoval,
                    )
                    val processed = DocumentScannerEngine.processPage(context, draft, qualityPreset)
                    pages = pages.map { if (it.id == newItemId) processed else it }
                }
            } catch (t: Throwable) {
                errorMessage = t.message ?: if (isBn) "ছবি প্রসেস করা যায়নি" else "Failed to process captured photo"
            } finally {
                inFlightCaptureCount = (inFlightCaptureCount - 1).coerceAtLeast(0)
            }
        }
    }

    val galleryPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 30),
    ) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        isBatchProcessing = true
        batchProgressDone = 0
        batchProgressTotal = uris.size
        batchStatusText = if (isBn) "ছবিগুলো যুক্ত হচ্ছে..." else "Importing photos into PDF slot..."
        errorMessage = null
        scope.launch {
            processingMutex.withLock {
                try {
                    val startIdx = pages.size
                    val added = mutableListOf<ScannedPageItem>()
                    uris.forEachIndexed { idx, uri ->
                        val normalized = DocumentScannerEngine.importImageUriToSourceFile(context, uri)
                        val detectedQuad = DocumentScannerEngine.detectDocumentQuad(normalized.absolutePath)
                        val draft = ScannedPageItem(
                            sourcePath = normalized.absolutePath,
                            quad = detectedQuad,
                            filterMode = globalFilterMode,
                            shadowRemoval = globalShadowRemoval,
                        )
                        added.add(DocumentScannerEngine.processPage(context, draft, qualityPreset))
                        batchProgressDone = idx + 1
                    }
                    pages = pages + added
                    activeIndex = startIdx
                    isCropMode = false
                    if (added.isNotEmpty() && stage == ScannerStage.CAMERA && captureMode == ScanCaptureMode.SINGLE) {
                        stage = ScannerStage.REVIEW
                    }
                } catch (t: Throwable) {
                    errorMessage = t.message ?: if (isBn) "গ্যালারি ছবি লোড করা যায়নি" else "Could not import photos"
                } finally {
                    isBatchProcessing = false
                    batchStatusText = null
                }
            }
        }
    }

    fun openGalleryPicker() {
        galleryPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    fun dismissAndCleanup() {
        if (isBatchProcessing && stage == ScannerStage.REVIEW) return
        scope.launch(Dispatchers.IO) {
            DocumentScannerEngine.cleanupScannerCache(context, preserveFile = null)
        }
        onDismiss()
    }

    fun compileAndAttachPdf() {
        if (pages.isEmpty() || isBatchProcessing || inFlightCaptureCount > 0) return
        isBatchProcessing = true
        batchProgressDone = 0
        batchProgressTotal = pages.size
        batchStatusText = if (isBn) "কম্প্যাক্ট PDF তৈরি হচ্ছে..." else "Building compact PDF..."
        errorMessage = null
        scope.launch {
            processingMutex.withLock {
                try {
                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    val displayName = "boooqd_scan_$stamp.pdf"
                    val outPdf = File(DocumentScannerEngine.scannerCacheDir(context), displayName)
                    DocumentScannerEngine.compilePagesToPdf(
                        pages = pages,
                        outputFile = outPdf,
                        documentTitle = "boooqd Scan $stamp",
                    )
                    withContext(Dispatchers.IO) {
                        DocumentScannerEngine.cleanupScannerCache(context, preserveFile = outPdf)
                    }
                    onPdfCreated(outPdf, displayName)
                } catch (t: Throwable) {
                    errorMessage = t.message ?: if (isBn) "PDF তৈরি করা যায়নি" else "Failed to build PDF"
                } finally {
                    isBatchProcessing = false
                    batchStatusText = null
                }
            }
        }
    }

    val estimatedPdfBytes = remember(pages) {
        pages.sumOf {
            if (it.processedBytes > 0L) it.processedBytes else File(it.sourcePath).length()
        } + (pages.size * 512L) + 1024L
    }

    Dialog(
        onDismissRequest = { dismissAndCleanup() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        // Intercept back press so Review returns to Camera smoothly
        BackHandler {
            if (stage == ScannerStage.REVIEW) {
                isCropMode = false
                stage = ScannerStage.CAMERA
            } else {
                dismissAndCleanup()
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("document_scanner_dialog"),
            color = ScannerPalette.ChromeDark,
        ) {
            if (stage == ScannerStage.CAMERA) {
                ScannerCameraView(
                    captureMode = captureMode,
                    pages = pages,
                    isBn = isBn,
                    useBnDigits = useBnDigits,
                    isProcessingCount = inFlightCaptureCount + if (isBatchProcessing) 1 else 0,
                    onModeChange = { next -> captureMode = next },
                    onPhotoCaptured = { file -> handleCapturedPhotoFile(file) },
                    onOpenGallery = { openGalleryPicker() },
                    onOpenReview = {
                        if (pages.isNotEmpty()) {
                            activeIndex = (pages.size - 1).coerceAtLeast(0)
                            isCropMode = false
                            stage = ScannerStage.REVIEW
                        }
                    },
                    onClose = { dismissAndCleanup() },
                )
            } else {
                // Dark CamScanner-inspired Batch Review & Global Filter Studio
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ScannerPalette.ChromeDark)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .testTag("scanner_review_stage"),
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = {
                                isCropMode = false
                                stage = ScannerStage.CAMERA
                            },
                            enabled = !isBatchProcessing,
                            modifier = Modifier.testTag("scanner_back_to_camera_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isBn) "ক্যামেরায় ফিরুন" else "Back to camera",
                                tint = ScannerPalette.ActiveWhite,
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "স্ক্যান রিভিউ ও ফিল্টার" else "Review & Enhance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ScannerPalette.ActiveWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val countStr = Formatters.number(pages.size, useBnDigits)
                            val sizeStr = Formatters.fileSize(estimatedPdfBytes, useBnDigits)
                            Text(
                                text = if (isBn) {
                                    "$countStr পাতা • ~$sizeStr"
                                } else {
                                    "$countStr pages • ~$sizeStr"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerPalette.TealMint,
                            )
                        }

                        if (activePage != null) {
                            TextButton(
                                onClick = {
                                    if (isCropMode) {
                                        isCropMode = false
                                        reprocessSingleGeometry(activePage.id) { it }
                                    } else {
                                        isCropMode = true
                                    }
                                },
                                enabled = !isBatchProcessing,
                                modifier = Modifier.testTag("scanner_toggle_crop_button"),
                            ) {
                                Icon(
                                    imageVector = if (isCropMode) Icons.Rounded.Check else Icons.Outlined.Crop,
                                    contentDescription = null,
                                    tint = ScannerPalette.TealMint,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isCropMode) {
                                        if (isBn) "প্রয়োগ" else "Apply"
                                    } else {
                                        if (isBn) "ক্রপ" else "Crop"
                                    },
                                    color = ScannerPalette.TealMint,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        IconButton(
                            onClick = { dismissAndCleanup() },
                            enabled = !isBatchProcessing,
                            modifier = Modifier.testTag("scanner_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                                tint = ScannerPalette.InactiveGray,
                            )
                        }
                    }

                    // Batch Progress Bar
                    AnimatedVisibility(visible = isBatchProcessing || inFlightCaptureCount > 0) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ScannerPalette.ChromeElevated)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val total = batchProgressTotal.coerceAtLeast(1)
                            val frac = (batchProgressDone.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                            Text(
                                text = batchStatusText ?: if (isBn) {
                                    "পাতাগুলো প্রসেস হচ্ছে..."
                                } else {
                                    "Processing captured pages..."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = ScannerPalette.TealMint,
                            )
                            if (batchProgressTotal > 0) {
                                LinearProgressIndicator(
                                    progress = { frac },
                                    color = ScannerPalette.TealMint,
                                    trackColor = ScannerPalette.ChromeBorder,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearProgressIndicator(
                                    color = ScannerPalette.TealMint,
                                    trackColor = ScannerPalette.ChromeBorder,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = ScannerPalette.ChromeBorder)

                    // Error Strip
                    AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                        Surface(
                            color = ScannerPalette.BadgeRed.copy(alpha = 0.2f),
                            border = BorderStroke(1.dp, ScannerPalette.BadgeRed),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ScannerPalette.ActiveWhite,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = { errorMessage = null }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = if (isBn) "বন্ধ" else "Dismiss",
                                        tint = ScannerPalette.ActiveWhite,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Active Page Preview OR 4-Corner Crop Canvas
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(ScannerPalette.ViewfinderBlack)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (activePage != null) {
                            if (isCropMode) {
                                InteractiveQuadCropper(
                                    sourcePath = activePage.sourcePath,
                                    quad = activePage.quad,
                                    isBn = isBn,
                                    onQuadChange = { nextQuad ->
                                        pages = pages.map {
                                            if (it.id == activePage.id) it.copy(quad = nextQuad) else it
                                        }
                                    },
                                    onAutoDetect = {
                                        scope.launch {
                                            val auto = DocumentScannerEngine.detectDocumentQuad(activePage.sourcePath)
                                            pages = pages.map {
                                                if (it.id == activePage.id) it.copy(quad = auto) else it
                                            }
                                        }
                                    },
                                    onResetFull = {
                                        pages = pages.map {
                                            if (it.id == activePage.id) it.copy(quad = ScanQuad.fullPage()) else it
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                EnhancedPagePreview(
                                    page = activePage,
                                    pageIndex = activeIndex,
                                    totalCount = pages.size,
                                    useBnDigits = useBnDigits,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    // Bottom Control Deck
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ScannerPalette.ChromeElevated)
                            .padding(top = 10.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Global Filter Header + De-shadow toggle + Rotate + Delete
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ScannerPalette.TealTint,
                                border = BorderStroke(1.dp, ScannerPalette.TealMint.copy(alpha = 0.5f)),
                            ) {
                                val countStr = Formatters.number(pages.size, useBnDigits)
                                Text(
                                    text = if (isBn) {
                                        "সব $countStr পাতায় ফিল্টার প্রয়োগ"
                                    } else {
                                        "Applies to all $countStr pages"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ScannerPalette.TealMint,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                FilterChip(
                                    selected = globalShadowRemoval,
                                    onClick = {
                                        if (!isBatchProcessing) {
                                            applyGlobalSettingsToAll(newShadow = !globalShadowRemoval)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (isBn) "ছায়া" else "De-shadow",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.WbSunny,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ScannerPalette.TealDeep,
                                        selectedLabelColor = ScannerPalette.ActiveWhite,
                                        selectedLeadingIconColor = ScannerPalette.ActiveWhite,
                                        labelColor = ScannerPalette.InactiveGray,
                                        iconColor = ScannerPalette.InactiveGray,
                                    ),
                                    modifier = Modifier.testTag("scanner_shadow_toggle"),
                                )

                                if (activePage != null) {
                                    IconButton(
                                        onClick = {
                                            if (!isBatchProcessing) {
                                                reprocessSingleGeometry(activePage.id) {
                                                    it.copy(rotationDegrees = (it.rotationDegrees + 90) % 360)
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("scanner_rotate_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.RotateRight,
                                            contentDescription = if (isBn) "৯০° ঘোরান" else "Rotate 90 degrees",
                                            tint = ScannerPalette.ActiveWhite,
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            if (!isBatchProcessing && pages.isNotEmpty()) {
                                                val removed = activePage
                                                val nextList = pages.filterNot { it.id == removed.id }
                                                pages = nextList
                                                activeIndex = activeIndex.coerceIn(0, (nextList.size - 1).coerceAtLeast(0))
                                                scope.launch(Dispatchers.IO) {
                                                    runCatching { File(removed.sourcePath).delete() }
                                                    removed.processedPath?.let { p -> runCatching { File(p).delete() } }
                                                }
                                                if (nextList.isEmpty()) {
                                                    stage = ScannerStage.CAMERA
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("scanner_delete_page_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = if (isBn) "পৃষ্ঠা মুছুন" else "Delete page",
                                            tint = ScannerPalette.BadgeRed,
                                        )
                                    }
                                }
                            }
                        }

                        // GLOBAL Filter Chip Strip (applies to EVERY page simultaneously!)
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("scanner_filter_strip"),
                        ) {
                            itemsIndexed(ScanFilterMode.entries) { _, mode ->
                                val selected = globalFilterMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (!isBatchProcessing) {
                                            isCropMode = false
                                            applyGlobalSettingsToAll(newFilter = mode)
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = if (isBn) mode.labelBn else mode.labelEn,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    },
                                    leadingIcon = if (mode == ScanFilterMode.MAGIC_COLOR) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoFixHigh,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ScannerPalette.TealDeep,
                                        selectedLabelColor = ScannerPalette.ActiveWhite,
                                        selectedLeadingIconColor = ScannerPalette.ActiveWhite,
                                        labelColor = ScannerPalette.InactiveGray,
                                        iconColor = ScannerPalette.InactiveGray,
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selected,
                                        borderColor = ScannerPalette.ChromeBorder,
                                        selectedBorderColor = ScannerPalette.TealMint,
                                    ),
                                    modifier = Modifier.testTag("scanner_filter_${mode.name.lowercase()}"),
                                )
                            }
                        }

                        // Multi-Page Thumbnail Strip + Add More (Camera Batch) + Add from Gallery
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(pages, key = { _, item -> item.id }) { idx, item ->
                                PageThumbnailTile(
                                    item = item,
                                    pageNumber = idx + 1,
                                    selected = idx == activeIndex,
                                    useBnDigits = useBnDigits,
                                    onClick = {
                                        activeIndex = idx
                                        isCropMode = false
                                    },
                                )
                            }
                            item(key = "add_camera") {
                                AddPageActionTile(
                                    icon = Icons.Outlined.CameraAlt,
                                    label = if (isBn) "আরও তুলুন" else "Shoot",
                                    enabled = !isBatchProcessing,
                                    onClick = {
                                        captureMode = ScanCaptureMode.BATCH
                                        isCropMode = false
                                        stage = ScannerStage.CAMERA
                                    },
                                    testTag = "scanner_add_camera_tile",
                                )
                            }
                            item(key = "add_gallery") {
                                AddPageActionTile(
                                    icon = Icons.Outlined.PhotoLibrary,
                                    label = if (isBn) "গ্যালারি" else "Gallery",
                                    enabled = !isBatchProcessing,
                                    onClick = { openGalleryPicker() },
                                    testTag = "scanner_add_gallery_tile",
                                )
                            }
                        }

                        // Reorder + PDF Quality Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = {
                                        if (activeIndex > 0) {
                                            val mutable = pages.toMutableList()
                                            val tmp = mutable[activeIndex - 1]
                                            mutable[activeIndex - 1] = mutable[activeIndex]
                                            mutable[activeIndex] = tmp
                                            pages = mutable
                                            activeIndex -= 1
                                        }
                                    },
                                    enabled = !isBatchProcessing && activeIndex > 0,
                                    modifier = Modifier.testTag("scanner_move_left_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                        contentDescription = if (isBn) "বামে নিন" else "Move page left",
                                        tint = if (activeIndex > 0) ScannerPalette.ActiveWhite else ScannerPalette.ChromeBorder,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (activeIndex < pages.lastIndex) {
                                            val mutable = pages.toMutableList()
                                            val tmp = mutable[activeIndex + 1]
                                            mutable[activeIndex + 1] = mutable[activeIndex]
                                            mutable[activeIndex] = tmp
                                            pages = mutable
                                            activeIndex += 1
                                        }
                                    },
                                    enabled = !isBatchProcessing && activeIndex < pages.lastIndex,
                                    modifier = Modifier.testTag("scanner_move_right_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                        contentDescription = if (isBn) "ডানে নিন" else "Move page right",
                                        tint = if (activeIndex < pages.lastIndex) ScannerPalette.ActiveWhite else ScannerPalette.ChromeBorder,
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ScanQualityPreset.entries.forEach { preset ->
                                    val isSel = qualityPreset == preset
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSel) ScannerPalette.TealTint else Color.Transparent,
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (isSel) ScannerPalette.TealMint else ScannerPalette.ChromeBorder,
                                        ),
                                        onClick = {
                                            if (!isBatchProcessing && !isSel) {
                                                applyGlobalSettingsToAll(newQuality = preset)
                                            }
                                        },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("scanner_quality_${preset.name.lowercase()}"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                        ) {
                                            Text(
                                                text = if (isBn) preset.labelBn else preset.labelEn,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSel) ScannerPalette.TealMint else ScannerPalette.InactiveGray,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Primary Teal Save & Attach PDF CTA
                        Button(
                            onClick = { compileAndAttachPdf() },
                            enabled = !isBatchProcessing && inFlightCaptureCount == 0 && pages.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScannerPalette.TealDeep,
                                contentColor = ScannerPalette.ActiveWhite,
                                disabledContainerColor = ScannerPalette.ChromeBorder,
                                disabledContentColor = ScannerPalette.InactiveGray,
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(52.dp)
                                .testTag("scanner_save_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBn) {
                                    "PDF তৈরি ও সংযুক্ত করুন (${Formatters.number(pages.size, useBnDigits)})"
                                } else {
                                    "Create & Attach PDF (${pages.size})"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EnhancedPagePreview(
    page: ScannedPageItem,
    pageIndex: Int,
    totalCount: Int,
    useBnDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val path = page.processedPath?.takeIf { File(it).exists() } ?: page.sourcePath
    var imageBitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(path) {
        imageBitmap = withContext(Dispatchers.IO) {
            DocumentScannerEngine.decodeSampledBitmap(path, 1400)?.asImageBitmap()
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ScannerPalette.ChromeDark),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = imageBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Scanned page ${pageIndex + 1}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(6.dp),
            )
        } else {
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp,
                color = ScannerPalette.TealMint,
            )
        }

        Surface(
            color = ScannerPalette.ChromeDark.copy(alpha = 0.82f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ScannerPalette.ChromeBorder),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp),
        ) {
            val pNum = Formatters.number(pageIndex + 1, useBnDigits)
            val totNum = Formatters.number(totalCount, useBnDigits)
            val sz = if (page.processedBytes > 0L) " • ${Formatters.fileSize(page.processedBytes, useBnDigits)}" else ""
            Text(
                text = "$pNum / $totNum$sz",
                style = MaterialTheme.typography.labelSmall,
                color = ScannerPalette.ActiveWhite,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun InteractiveQuadCropper(
    sourcePath: String,
    quad: ScanQuad,
    isBn: Boolean,
    onQuadChange: (ScanQuad) -> Unit,
    onAutoDetect: () -> Unit,
    onResetFull: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember(sourcePath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(sourcePath) {
        bitmap = withContext(Dispatchers.IO) {
            DocumentScannerEngine.decodeSampledBitmap(sourcePath, 1400)?.asImageBitmap()
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(ScannerPalette.ViewfinderBlack),
            contentAlignment = Alignment.Center,
        ) {
            val bmp = bitmap
            if (bmp == null) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = ScannerPalette.TealMint)
            } else {
                val imgAspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                val boxAspect = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
                val imageModifier = if (imgAspect > boxAspect) {
                    Modifier
                        .fillMaxWidth()
                        .aspectRatio(imgAspect)
                } else {
                    Modifier
                        .fillMaxHeight()
                        .aspectRatio(imgAspect)
                }

                Box(modifier = imageModifier) {
                    Image(
                        bitmap = bmp,
                        contentDescription = if (isBn) "ক্রপ করার ছবি" else "Image to crop",
                        contentScale = ContentScale.FillBounds,
                        modifier = Modifier.fillMaxSize(),
                    )

                    var activeCorner by remember { mutableIntStateOf(-1) }
                    val latestQuad = remember { mutableStateOf(quad) }
                    latestQuad.value = quad

                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(sourcePath) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val q = latestQuad.value
                                        val pts = listOf(
                                            Offset(q.topLeft.x * w, q.topLeft.y * h),
                                            Offset(q.topRight.x * w, q.topRight.y * h),
                                            Offset(q.bottomRight.x * w, q.bottomRight.y * h),
                                            Offset(q.bottomLeft.x * w, q.bottomLeft.y * h),
                                        )
                                        val nearestIdx = pts.indices.minByOrNull { idx ->
                                            hypot(pts[idx].x - start.x, pts[idx].y - start.y)
                                        } ?: -1
                                        val dist = if (nearestIdx >= 0) {
                                            hypot(pts[nearestIdx].x - start.x, pts[nearestIdx].y - start.y)
                                        } else {
                                            Float.MAX_VALUE
                                        }
                                        val maxHit = min(w, h) * 0.22f
                                        activeCorner = if (dist <= maxHit) nearestIdx else -1
                                    },
                                    onDragEnd = { activeCorner = -1 },
                                    onDragCancel = { activeCorner = -1 },
                                    onDrag = { change, _ ->
                                        if (activeCorner < 0) return@detectDragGestures
                                        change.consume()
                                        val w = size.width.toFloat().coerceAtLeast(1f)
                                        val h = size.height.toFloat().coerceAtLeast(1f)
                                        val np = ScanPoint(
                                            (change.position.x / w).coerceIn(0f, 1f),
                                            (change.position.y / h).coerceIn(0f, 1f),
                                        )
                                        val q = latestQuad.value
                                        val next = when (activeCorner) {
                                            0 -> q.copy(topLeft = np)
                                            1 -> q.copy(topRight = np)
                                            2 -> q.copy(bottomRight = np)
                                            else -> q.copy(bottomLeft = np)
                                        }
                                        onQuadChange(next)
                                    },
                                )
                            },
                    ) {
                        val w = size.width
                        val h = size.height
                        val tl = Offset(quad.topLeft.x * w, quad.topLeft.y * h)
                        val tr = Offset(quad.topRight.x * w, quad.topRight.y * h)
                        val br = Offset(quad.bottomRight.x * w, quad.bottomRight.y * h)
                        val bl = Offset(quad.bottomLeft.x * w, quad.bottomLeft.y * h)

                        val dimPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h); lineTo(0f, h); close()
                            moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                        }
                        drawPath(dimPath, color = Color.Black.copy(alpha = 0.52f))

                        for (t in listOf(0.33f, 0.67f)) {
                            val topP = Offset(tl.x + (tr.x - tl.x) * t, tl.y + (tr.y - tl.y) * t)
                            val botP = Offset(bl.x + (br.x - bl.x) * t, bl.y + (br.y - bl.y) * t)
                            drawLine(ScannerPalette.GridWhite, topP, botP, strokeWidth = 1.dp.toPx())
                            val leftP = Offset(tl.x + (bl.x - tl.x) * t, tl.y + (bl.y - tl.y) * t)
                            val rightP = Offset(tr.x + (br.x - tr.x) * t, tr.y + (br.y - tr.y) * t)
                            drawLine(ScannerPalette.GridWhite, leftP, rightP, strokeWidth = 1.dp.toPx())
                        }

                        val outline = Path().apply {
                            moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                        }
                        drawPath(
                            outline,
                            color = ScannerPalette.TealMint,
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                        )

                        val handleRadius = 11.dp.toPx()
                        val ringRadius = 17.dp.toPx()
                        listOf(tl, tr, br, bl).forEachIndexed { idx, pt ->
                            val isActive = idx == activeCorner
                            drawCircle(
                                color = ScannerPalette.TealMint.copy(alpha = if (isActive) 0.42f else 0.24f),
                                radius = if (isActive) ringRadius * 1.2f else ringRadius,
                                center = pt,
                            )
                            drawCircle(color = ScannerPalette.ActiveWhite, radius = handleRadius, center = pt)
                            drawCircle(
                                color = ScannerPalette.TealDeep,
                                radius = handleRadius,
                                center = pt,
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = onAutoDetect,
                modifier = Modifier.testTag("scanner_auto_detect_button"),
            ) {
                Icon(Icons.Outlined.AutoFixHigh, contentDescription = null, tint = ScannerPalette.TealMint, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "অটো ডিটেক্ট" else "Auto detect", color = ScannerPalette.TealMint)
            }
            Spacer(Modifier.width(12.dp))
            TextButton(
                onClick = onResetFull,
                modifier = Modifier.testTag("scanner_full_page_button"),
            ) {
                Icon(Icons.Rounded.CropFree, contentDescription = null, tint = ScannerPalette.ActiveWhite, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isBn) "পুরো পাতা" else "Full page", color = ScannerPalette.ActiveWhite)
            }
        }
    }
}

@Composable
private fun PageThumbnailTile(
    item: ScannedPageItem,
    pageNumber: Int,
    selected: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    val thumbPath = item.processedPath?.takeIf { File(it).exists() } ?: item.sourcePath
    var thumbBitmap by remember(thumbPath) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(thumbPath) {
        thumbBitmap = withContext(Dispatchers.IO) {
            val bytes = DocumentScannerEngine.createThumbnailBytes(thumbPath, 160) ?: return@withContext null
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
        }
    }

    Box(
        modifier = Modifier
            .size(width = 56.dp, height = 74.dp)
            .clip(RoundedCornerShape(10.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ScannerPalette.TealMint else ScannerPalette.ChromeBorder,
                shape = RoundedCornerShape(10.dp),
            )
            .background(ScannerPalette.ChromeDark)
            .clickable(onClick = onClick)
            .testTag("scanner_thumb_$pageNumber"),
    ) {
        val bmp = thumbBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "Page $pageNumber",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Surface(
            color = if (selected) ScannerPalette.TealDeep else Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(topStart = 6.dp),
            modifier = Modifier.align(Alignment.BottomEnd),
        ) {
            Text(
                text = Formatters.number(pageNumber, useBnDigits),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = ScannerPalette.ActiveWhite,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
private fun AddPageActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = ScannerPalette.TealTint,
        border = BorderStroke(1.dp, ScannerPalette.TealMint.copy(alpha = 0.5f)),
        modifier = Modifier
            .size(width = 60.dp, height = 74.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ScannerPalette.TealMint,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                color = ScannerPalette.ActiveWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
