package com.example.openshelf.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.util.Size
import android.view.Surface
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.GridOff
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.openshelf.core.DocumentScannerEngine
import com.example.openshelf.core.LiveQuadSmoother
import com.example.openshelf.core.ScanCaptureMode
import com.example.openshelf.core.ScanQuad
import com.example.openshelf.core.ScannedPageItem
import com.example.openshelf.model.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/**
 * Masterclass continuous CameraX viewfinder built with researched CamScanner patterns:
 * - Real-time YUV_420_888 `ImageAnalysis` edge tracking + adaptive temporal EMA [LiveQuadSmoother]
 * - Optional Auto-Capture stability arc (hands-free multi-page scanning!)
 * - Tap-to-focus & metering reticle + pinch-to-zoom & quick 1x/2x toggle + continuous Torch
 * - **Single** mode: 1 snap -> Review/Enhance.
 * - **Batch** mode: **camera NEVER leaves** — continuously saves every snap into the bottom-left
 *   PDF slot thumbnail stack with animated bounce & coral `#FF5252` count badge!
 */
@Composable
fun ScannerCameraView(
    captureMode: ScanCaptureMode,
    pages: List<ScannedPageItem>,
    isBn: Boolean,
    useBnDigits: Boolean,
    isProcessingCount: Int,
    onModeChange: (ScanCaptureMode) -> Unit,
    onPhotoCaptured: (File) -> Unit,
    onOpenGallery: () -> Unit,
    onOpenReview: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequestedOnce by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        permissionRequestedOnce = true
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !permissionRequestedOnce) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var flashMode by remember { mutableIntStateOf(ImageCapture.FLASH_MODE_OFF) }
    var torchEnabled by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var autoCaptureEnabled by remember { mutableStateOf(false) }
    var isTakingPhoto by remember { mutableStateOf(false) }
    var shutterFlashToken by remember { mutableIntStateOf(0) }
    var showShutterFlash by remember { mutableStateOf(false) }
    var slotBounceToken by remember { mutableIntStateOf(0) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    // CameraX runtime controls
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(4f) }
    var focusTapOffset by remember { mutableStateOf<Offset?>(null) }
    var focusTapToken by remember { mutableIntStateOf(0) }

    // Real-time smoothed document quadrilateral + auto-capture stability tracking
    val quadSmoother = remember { LiveQuadSmoother() }
    var liveQuad by remember { mutableStateOf<ScanQuad?>(null) }
    var stabilityProgress by remember { mutableFloatStateOf(0f) }
    var lastAutoCaptureMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(shutterFlashToken) {
        if (shutterFlashToken > 0) {
            showShutterFlash = true
            delay(100L)
            showShutterFlash = false
        }
    }

    LaunchedEffect(focusTapToken) {
        if (focusTapToken > 0) {
            delay(950L)
            focusTapOffset = null
        }
    }

    val captureExecutor = remember { Executors.newSingleThreadExecutor() }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val imageCapture = remember {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(flashMode)
            .setTargetRotation(Surface.ROTATION_0)
            .build()
    }

    LaunchedEffect(flashMode) {
        imageCapture.flashMode = flashMode
    }

    LaunchedEffect(torchEnabled, boundCamera) {
        runCatching {
            boundCamera?.cameraControl?.enableTorch(torchEnabled)
        }
    }

    LaunchedEffect(captureMode) {
        // Optimize latency for Batch continuous shooting, quality for Single page capture
        imageCapture.targetRotation = previewView.display?.rotation ?: Surface.ROTATION_0
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { captureExecutor.shutdown() }
            runCatching { analysisExecutor.shutdown() }
        }
    }

    fun snapPhoto() {
        if (!hasCameraPermission || isTakingPhoto || cameraError != null) return
        isTakingPhoto = true
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        shutterFlashToken++
        val targetFile = DocumentScannerEngine.createCameraCaptureFile(context)
        val outputOptions = ImageCapture.OutputFileOptions.Builder(targetFile).build()
        previewView.display?.rotation?.let { rot -> imageCapture.targetRotation = rot }

        imageCapture.takePicture(
            outputOptions,
            captureExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    ContextCompat.getMainExecutor(context).execute {
                        isTakingPhoto = false
                        slotBounceToken++
                        quadSmoother.reset()
                        onPhotoCaptured(targetFile)
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    runCatching { targetFile.delete() }
                    ContextCompat.getMainExecutor(context).execute {
                        isTakingPhoto = false
                        cameraError = exception.message ?: if (isBn) "ছবি তোলা যায়নি" else "Capture failed"
                    }
                }
            },
        )
    }

    // Bind CameraX Preview + ImageCapture + real-time YUV ImageAnalysis together
    DisposableEffect(hasCameraPermission, lifecycleOwner) {
        if (!hasCameraPermission) {
            onDispose { }
        } else {
            val mainExec = ContextCompat.getMainExecutor(context)
            val providerFuture = ProcessCameraProvider.getInstance(context)
            var boundProvider: ProcessCameraProvider? = null
            val listener = Runnable {
                runCatching {
                    val provider = providerFuture.get()
                    boundProvider = provider
                    val preview = Preview.Builder().build().also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }

                    val analysisSelector = ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(640, 480),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                            ),
                        )
                        .build()
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setResolutionSelector(analysisSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val yPlane = imageProxy.planes.firstOrNull()
                            val detected = if (yPlane != null) {
                                DocumentScannerEngine.detectDocumentQuadFromYPlane(
                                    yBuffer = yPlane.buffer,
                                    width = imageProxy.width,
                                    height = imageProxy.height,
                                    rowStride = yPlane.rowStride,
                                    pixelStride = yPlane.pixelStride,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                )
                            } else {
                                null
                            }
                            val result = quadSmoother.update(detected)
                            mainExec.execute {
                                liveQuad = result.quad
                                stabilityProgress = result.stabilityProgress
                                if (autoCaptureEnabled && result.isReadyForAutoCapture && !isTakingPhoto) {
                                    val now = System.currentTimeMillis()
                                    if (now - lastAutoCaptureMs > 1800L) {
                                        lastAutoCaptureMs = now
                                        snapPhoto()
                                    }
                                }
                            }
                        } finally {
                            imageProxy.close()
                        }
                    }

                    previewView.display?.rotation?.let { rot ->
                        imageCapture.targetRotation = rot
                    }
                    provider.unbindAll()
                    val camera = provider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageCapture,
                        imageAnalysis,
                    )
                    boundCamera = camera
                    camera.cameraInfo.zoomState.value?.let { z ->
                        currentZoom = z.zoomRatio
                        maxZoom = z.maxZoomRatio.coerceAtLeast(1f)
                    }
                    cameraError = null
                }.onFailure { t ->
                    cameraError = t.message ?: if (isBn) "ক্যামেরা চালু করা যায়নি" else "Camera failed to start"
                }
            }
            providerFuture.addListener(listener, mainExec)
            onDispose {
                boundCamera = null
                runCatching { boundProvider?.unbindAll() }
            }
        }
    }

    // Latest thumbnail bitmap for bottom-left PDF slot
    val latestPage = pages.lastOrNull()
    val latestThumbPath = latestPage?.processedPath?.takeIf { File(it).exists() } ?: latestPage?.sourcePath
    var latestThumbBitmap by remember(latestThumbPath) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(latestThumbPath) {
        latestThumbBitmap = if (latestThumbPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                val bytes = DocumentScannerEngine.createThumbnailBytes(latestThumbPath, 180) ?: return@withContext null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }
        }
    }

    // Animated PDF slot bounce on each capture
    var slotBounceActive by remember { mutableStateOf(false) }
    LaunchedEffect(slotBounceToken) {
        if (slotBounceToken > 0) {
            slotBounceActive = true
            delay(170L)
            slotBounceActive = false
        }
    }
    val slotScale by animateFloatAsState(
        targetValue = if (slotBounceActive) 1.18f else 1f,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = 480f),
        label = "pdf_slot_bounce",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ScannerPalette.ViewfinderBlack)
            .testTag("scanner_camera_view"),
    ) {
        // 1. Live Camera Feed OR Permission/Error Fallback
        if (hasCameraPermission && cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(boundCamera) {
                        detectTapGestures { offset ->
                            focusTapOffset = offset
                            focusTapToken++
                            val cam = boundCamera ?: return@detectTapGestures
                            runCatching {
                                val point = previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                                val action = FocusMeteringAction.Builder(point)
                                    .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                    .build()
                                cam.cameraControl.startFocusAndMetering(action)
                            }
                        }
                    }
                    .pointerInput(boundCamera, maxZoom) {
                        detectTransformGestures { _, _, zoomChange, _ ->
                            val cam = boundCamera ?: return@detectTransformGestures
                            if (zoomChange == 1f) return@detectTransformGestures
                            val next = (currentZoom * zoomChange).coerceIn(1f, maxZoom)
                            currentZoom = next
                            runCatching { cam.cameraControl.setZoomRatio(next) }
                        }
                    },
            )

            // Alignment Grid, Corner Guides & Real-Time Smoothed Teal Document Lock Quad
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (showGrid) {
                    val strokeW = 0.75.dp.toPx()
                    for (t in listOf(1f / 3f, 2f / 3f)) {
                        drawLine(
                            color = ScannerPalette.GridWhite,
                            start = Offset(w * t, h * 0.14f),
                            end = Offset(w * t, h * 0.76f),
                            strokeWidth = strokeW,
                        )
                        val gy = h * 0.14f + (h * 0.62f) * t
                        drawLine(
                            color = ScannerPalette.GridWhite,
                            start = Offset(w * 0.08f, gy),
                            end = Offset(w * 0.92f, gy),
                            strokeWidth = strokeW,
                        )
                    }
                }

                // Live detected document polygon (glowing mint-teal lock box!)
                val q = liveQuad
                if (q != null && !q.isFullPage(0.02f)) {
                    val tl = Offset(q.topLeft.x * w, q.topLeft.y * h)
                    val tr = Offset(q.topRight.x * w, q.topRight.y * h)
                    val br = Offset(q.bottomRight.x * w, q.bottomRight.y * h)
                    val bl = Offset(q.bottomLeft.x * w, q.bottomLeft.y * h)
                    val poly = Path().apply {
                        moveTo(tl.x, tl.y); lineTo(tr.x, tr.y); lineTo(br.x, br.y); lineTo(bl.x, bl.y); close()
                    }
                    drawPath(poly, color = ScannerPalette.TealMint.copy(alpha = 0.18f))
                    drawPath(
                        poly,
                        color = ScannerPalette.TealMint,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    listOf(tl, tr, br, bl).forEach { pt ->
                        drawCircle(color = ScannerPalette.ActiveWhite, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = ScannerPalette.TealDeep, radius = 5.dp.toPx(), center = pt, style = Stroke(width = 1.5.dp.toPx()))
                    }
                } else {
                    // Subtle resting viewfinder brackets when no document quad is locked
                    val bracketColor = if (captureMode == ScanCaptureMode.BATCH) {
                        ScannerPalette.TealMint.copy(alpha = 0.72f)
                    } else {
                        ScannerPalette.GuideWhite
                    }
                    val padX = w * 0.08f
                    val topY = h * 0.15f
                    val botY = h * 0.75f
                    val len = 26.dp.toPx()
                    val sw = 2.5.dp.toPx()
                    drawLine(bracketColor, Offset(padX, topY), Offset(padX + len, topY), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, topY), Offset(padX, topY + len), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, topY), Offset(w - padX - len, topY), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, topY), Offset(w - padX, topY + len), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, botY), Offset(padX + len, botY), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(padX, botY), Offset(padX, botY - len), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, botY), Offset(w - padX - len, botY), sw, StrokeCap.Round)
                    drawLine(bracketColor, Offset(w - padX, botY), Offset(w - padX, botY - len), sw, StrokeCap.Round)
                }
            }

            // Animated Tap-to-Focus Reticle
            focusTapOffset?.let { pt ->
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                (pt.x - 28.dp.toPx()).roundToInt(),
                                (pt.y - 28.dp.toPx()).roundToInt(),
                            )
                        }
                        .size(56.dp)
                        .border(2.dp, ScannerPalette.TealMint, RoundedCornerShape(10.dp)),
                )
            }

            // Quick Zoom Toggle Chip (1x / 2x) above bottom control deck
            if (maxZoom >= 1.8f) {
                Surface(
                    onClick = {
                        val next = if (currentZoom < 1.5f) 2f.coerceAtMost(maxZoom) else 1f
                        currentZoom = next
                        runCatching { boundCamera?.cameraControl?.setZoomRatio(next) }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = ScannerPalette.ChromeDark.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ScannerPalette.ChromeBorder),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 178.dp)
                        .height(48.dp)
                        .testTag("scanner_zoom_toggle_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    ) {
                        val label = String.format(Locale.US, "%.1fx", currentZoom).replace(".0x", "x")
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ScannerPalette.ActiveWhite,
                        )
                    }
                }
            }
        } else {
            // Permission Needed or Camera Unavailable Fallback
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ScannerPalette.ChromeDark)
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(ScannerPalette.TealTint),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            tint = ScannerPalette.TealMint,
                            modifier = Modifier.size(34.dp),
                        )
                    }
                    Text(
                        text = if (cameraError != null) {
                            if (isBn) "ক্যামেরা চালু করা যায়নি" else "Camera Unavailable"
                        } else if (isBn) {
                            "লাইভ স্ক্যান করতে ক্যামেরা পারমিশন দিন"
                        } else {
                            "Allow Camera to Scan Pages"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ScannerPalette.ActiveWhite,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = cameraError ?: if (isBn) {
                            "ব্যাচ মোডে ক্যামেরা বন্ধ না করেই একসাথে অনেকগুলো পাতা তুলতে ক্যামেরা অনুমতি প্রয়োজন। অথবা গ্যালারি থেকে ছবি বাছুন।"
                        } else {
                            "Batch mode keeps the camera open so you can snap dozens of pages continuously. You can also import photos from your gallery."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = ScannerPalette.InactiveGray,
                        textAlign = TextAlign.Center,
                    )
                    if (!hasCameraPermission) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ScannerPalette.TealDeep,
                                contentColor = ScannerPalette.ActiveWhite,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scanner_grant_camera_button"),
                        ) {
                            Text(if (isBn) "ক্যামেরা চালু করুন" else "Grant Camera Access")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenGallery,
                        border = BorderStroke(1.dp, ScannerPalette.TealMint),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = ScannerPalette.TealMint),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scanner_fallback_gallery_button"),
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "গ্যালারি থেকে বাছুন" else "Import from Gallery")
                    }
                }
            }
        }

        // Crisp brief shutter flash overlay
        AnimatedVisibility(
            visible = showShutterFlash,
            enter = fadeIn(tween(35)),
            exit = fadeOut(tween(110)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White.copy(alpha = 0.55f)),
            )
        }

        // 2. Top Translucent Chrome Bar
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(ScannerPalette.ChromeDark.copy(alpha = 0.80f))
                .statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("scanner_camera_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = if (isBn) "বন্ধ করুন" else "Close camera",
                    tint = ScannerPalette.ActiveWhite,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { autoCaptureEnabled = !autoCaptureEnabled },
                    modifier = Modifier.testTag("scanner_auto_capture_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AutoAwesome,
                        contentDescription = if (isBn) "অটো ক্যাপচার" else "Toggle auto-capture",
                        tint = if (autoCaptureEnabled) ScannerPalette.TealMint else ScannerPalette.ActiveWhite,
                    )
                }

                IconButton(
                    onClick = {
                        torchEnabled = !torchEnabled
                        if (torchEnabled) flashMode = ImageCapture.FLASH_MODE_OFF
                    },
                    modifier = Modifier.testTag("scanner_torch_button"),
                ) {
                    Icon(
                        imageVector = if (torchEnabled) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                        contentDescription = if (isBn) "টর্চ লাইট" else "Toggle torch light",
                        tint = if (torchEnabled) ScannerPalette.TealMint else ScannerPalette.ActiveWhite,
                    )
                }

                IconButton(
                    onClick = {
                        torchEnabled = false
                        flashMode = when (flashMode) {
                            ImageCapture.FLASH_MODE_OFF -> ImageCapture.FLASH_MODE_AUTO
                            ImageCapture.FLASH_MODE_AUTO -> ImageCapture.FLASH_MODE_ON
                            else -> ImageCapture.FLASH_MODE_OFF
                        }
                    },
                    modifier = Modifier.testTag("scanner_flash_button"),
                ) {
                    val (icon, tint) = when (flashMode) {
                        ImageCapture.FLASH_MODE_ON -> Icons.Outlined.FlashOn to ScannerPalette.TealMint
                        ImageCapture.FLASH_MODE_AUTO -> Icons.Outlined.FlashAuto to ScannerPalette.TealAqua
                        else -> Icons.Outlined.FlashOff to ScannerPalette.ActiveWhite
                    }
                    Icon(
                        imageVector = icon,
                        contentDescription = if (isBn) "ফ্ল্যাশ পরিবর্তন" else "Cycle flash mode",
                        tint = tint,
                    )
                }

                IconButton(
                    onClick = { showGrid = !showGrid },
                    modifier = Modifier.testTag("scanner_grid_button"),
                ) {
                    Icon(
                        imageVector = if (showGrid) Icons.Outlined.GridOn else Icons.Outlined.GridOff,
                        contentDescription = if (isBn) "গ্রিড লাইন" else "Toggle alignment grid",
                        tint = if (showGrid) ScannerPalette.TealMint else ScannerPalette.ActiveWhite,
                    )
                }
            }
        }

        // Batch / Auto-Capture Status Pill
        val showStatusPill = (captureMode == ScanCaptureMode.BATCH && pages.isNotEmpty()) || autoCaptureEnabled
        AnimatedVisibility(
            visible = showStatusPill,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp),
        ) {
            Surface(
                color = ScannerPalette.ChromeDark.copy(alpha = 0.84f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, ScannerPalette.TealMint.copy(alpha = 0.65f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (isProcessingCount > 0) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 2.dp,
                            color = ScannerPalette.TealMint,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(ScannerPalette.TealMint),
                        )
                    }
                    val countStr = Formatters.number(pages.size, useBnDigits)
                    Text(
                        text = when {
                            autoCaptureEnabled && pages.isEmpty() ->
                                if (isBn) "অটো ক্যাপচার চালু — পাতা স্থির ধরুন" else "Auto-capture ON — hold page steady"
                            captureMode == ScanCaptureMode.BATCH && autoCaptureEnabled ->
                                if (isBn) "অটো ব্যাচ • $countStr পাতা জমা" else "Auto Batch • $countStr in PDF"
                            else ->
                                if (isBn) "ব্যাচ চালু • $countStr পাতা জমা" else "Batch active • $countStr saved to PDF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ScannerPalette.ActiveWhite,
                    )
                }
            }
        }

        // 3. Bottom Control Deck (Mode Switcher + PDF Slot + Shutter + Review)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(ScannerPalette.ChromeDark.copy(alpha = 0.94f))
                .navigationBarsPadding()
                .padding(top = 12.dp, bottom = 18.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Single / Batch Mode Selector Pill Row
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("scanner_mode_switcher"),
            ) {
                ScanCaptureMode.entries.forEach { mode ->
                    val selected = captureMode == mode
                    Surface(
                        onClick = { onModeChange(mode) },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) ScannerPalette.TealDeep else Color.Transparent,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("scanner_mode_${mode.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        ) {
                            Text(
                                text = if (isBn) mode.labelBn else mode.labelEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) ScannerPalette.ActiveWhite else ScannerPalette.InactiveGray,
                            )
                        }
                    }
                }
            }

            // Capture Row: PDF Slot (Left) — Shutter w/ Auto Arc (Center) — Done/Gallery (Right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                // PDF Slot Thumbnail Stack + Coral Badge Counter (bounces on every shot!)
                Box(
                    modifier = Modifier
                        .size(width = 76.dp, height = 64.dp)
                        .scale(slotScale)
                        .clickable(enabled = pages.isNotEmpty(), onClick = onOpenReview)
                        .testTag("scanner_pdf_slot_button"),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ScannerPalette.ChromeElevated)
                            .border(
                                width = if (pages.isNotEmpty()) 1.5.dp else 1.dp,
                                color = if (pages.isNotEmpty()) ScannerPalette.TealMint else ScannerPalette.ChromeBorder,
                                shape = RoundedCornerShape(8.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = latestThumbBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp,
                                contentDescription = if (isBn) "জমা PDF পাতা" else "Latest captured page",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.PictureAsPdf,
                                contentDescription = if (isBn) "খালি PDF স্লট" else "Empty PDF slot",
                                tint = ScannerPalette.InactiveGray,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    if (pages.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = 34.dp, y = (-4).dp)
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(ScannerPalette.BadgeRed)
                                .border(1.5.dp, ScannerPalette.ChromeDark, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = pages.size,
                                transitionSpec = { (fadeIn() + scaleIn()) togetherWith (fadeOut() + scaleOut()) },
                                label = "pdf_slot_count",
                            ) { count ->
                                Text(
                                    text = Formatters.number(count, useBnDigits),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = ScannerPalette.ActiveWhite,
                                )
                            }
                        }
                    }
                }

                // Authentic CamScanner Shutter Trigger + Live Auto-Capture Progress Arc
                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed || isTakingPhoto) 0.90f else 1f,
                    animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                    label = "shutter_scale",
                )
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(scale)
                        .clickable(
                            enabled = hasCameraPermission && cameraError == null && !isTakingPhoto,
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { snapPhoto() },
                        )
                        .testTag("scanner_shutter_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val sw = 4.dp.toPx()
                        drawCircle(
                            color = ScannerPalette.ActiveWhite,
                            radius = (size.minDimension - sw) * 0.5f,
                            style = Stroke(width = sw),
                        )
                        if (autoCaptureEnabled && stabilityProgress > 0.02f) {
                            drawArc(
                                color = ScannerPalette.TealMint,
                                startAngle = -90f,
                                sweepAngle = stabilityProgress.coerceIn(0f, 1f) * 360f,
                                useCenter = false,
                                style = Stroke(width = sw + 1.5.dp.toPx(), cap = StrokeCap.Round),
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(
                                if (captureMode == ScanCaptureMode.BATCH) {
                                    ScannerPalette.TealMint
                                } else {
                                    ScannerPalette.ActiveWhite
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isTakingPhoto) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = if (captureMode == ScanCaptureMode.BATCH) {
                                    ScannerPalette.ActiveWhite
                                } else {
                                    ScannerPalette.TealDeep
                                },
                            )
                        } else if (captureMode == ScanCaptureMode.BATCH && pages.isNotEmpty()) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = ScannerPalette.ActiveWhite,
                            )
                        }
                    }
                }

                // Right Action: Next/Review (when pages queued) or Gallery shortcut
                Box(
                    modifier = Modifier.width(76.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (pages.isNotEmpty()) {
                        Surface(
                            onClick = onOpenReview,
                            shape = RoundedCornerShape(16.dp),
                            color = ScannerPalette.TealDeep,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("scanner_camera_done_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (isBn) "পরের" else "Next",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = ScannerPalette.ActiveWhite,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = ScannerPalette.ActiveWhite,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onOpenGallery,
                            modifier = Modifier.testTag("scanner_bottom_gallery_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = if (isBn) "গ্যালারি" else "Import from gallery",
                                tint = ScannerPalette.ActiveWhite,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
