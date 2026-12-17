package com.example.openshelf.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.PdfMarkupTool
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min

/**
 * Individual crisp PDF page surface powered by `PdfPageCacheEngine`:
 * - Sizes precisely via cached natural PDF aspect ratio (preventing layout jumps)
 * - Dynamically upgrades rasterization DPI when `zoomScale` increases
 * - Applies reader Paper / Sepia / Slate / Night + Invert Dark color matrix
 * - Hosts interactive vector markup (`Pen`, `Fountain`, `Pencil`, `Marker`, `Crayon`,
 *   `Highlight Box`, `Shapes` + Hold-to-Shape snapping, `Partial Eraser`, `Lasso`, `Laser`, `Spotlight`),
 *   plus draggable `Text` / `Sticky` cards.
 */
@Composable
fun PdfPageSlot(
    pageIndex: Int,
    cacheEngine: PdfPageCacheEngine,
    requestedRenderWidth: Int,
    rotationDeg: Int,
    colorFilter: ColorFilter?,
    pageSurfaceColor: Color = Color.White,
    pageMarks: List<PageMark>,
    activeTool: PdfMarkupTool,
    activeColorArgb: Long,
    activeOpacity: Float,
    strokeLevel: Int,
    smartShapes: Boolean,
    editingMarkId: String?,
    lang: AppLang,
    onTapPageSurface: (normalizedX: Float, normalizedY: Float) -> Unit,
    onDoubleTapZoom: () -> Unit,
    onAddMark: (PageMark) -> Unit,
    onUpdateMark: (PageMark) -> Unit,
    onEraseStep: (prev: PageMarkPoint, curr: PageMarkPoint, radiusNorm: Float) -> Unit,
    onDeleteMark: (String) -> Unit,
    onStartEditMark: (String) -> Unit,
    onStopEditMark: () -> Unit,
    onSpeakText: (String) -> Unit,
    onNoteDraftChanged: ((isDirty: Boolean, draftText: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    val aspectRatio by produceState(
        initialValue = cacheEngine.getCachedAspectRatio(pageIndex) ?: 1.414f,
        pageIndex,
        cacheEngine,
    ) {
        value = cacheEngine.getPageAspectRatio(pageIndex)
    }

    var retryNonce by remember(pageIndex, cacheEngine) { mutableIntStateOf(0) }
    var bitmap by remember(pageIndex, cacheEngine) {
        mutableStateOf(cacheEngine.getCached(pageIndex, requestedRenderWidth))
    }
    var isRenderLoading by remember(pageIndex, cacheEngine) {
        mutableStateOf(bitmap == null)
    }
    var renderFailed by remember(pageIndex, cacheEngine) {
        mutableStateOf(false)
    }

    LaunchedEffect(pageIndex, requestedRenderWidth, cacheEngine, retryNonce) {
        val cached = cacheEngine.getCached(pageIndex, requestedRenderWidth)
        if (cached != null && !cached.isRecycled) {
            bitmap = cached
            isRenderLoading = false
            renderFailed = false
            return@LaunchedEffect
        }
        if (bitmap == null || bitmap?.isRecycled == true) {
            isRenderLoading = true
        }
        renderFailed = false
        val loaded = cacheEngine.renderOrGetPage(pageIndex, requestedRenderWidth)
        if (loaded != null && !loaded.isRecycled) {
            bitmap = loaded
            isRenderLoading = false
            renderFailed = false
        } else if (bitmap == null || bitmap?.isRecycled == true) {
            isRenderLoading = false
            renderFailed = true
        }
    }

    val activePoints = remember(pageIndex) { mutableStateListOf<PageMarkPoint>() }
    var activeShapeRect by remember(pageIndex) { mutableStateOf<PageMarkRect?>(null) }
    var activeHighlightRect by remember(pageIndex) { mutableStateOf<PageMarkRect?>(null) }
    var eraserCursor by remember(pageIndex) { mutableStateOf<PageMarkPoint?>(null) }
    var selectedLassoId by remember(pageIndex) { mutableStateOf<String?>(null) }
    var spotlightCenterY by remember(pageIndex) { mutableFloatStateOf(0.45f) }

    val laserTrail = remember(pageIndex) { mutableStateListOf<TimedLaserPoint>() }
    var laserTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTickMs = now
            laserTrail.removeAll { now - it.timestampMs > 1350L }
            delay(45L)
        }
    }

    val strokeWidthNorm = when (strokeLevel) {
        0 -> 0.0022f
        1 -> 0.0040f
        2 -> 0.0072f
        else -> 0.0115f
    }
    val eraserRadiusNorm = when (strokeLevel) {
        0 -> 0.015f
        1 -> 0.025f
        2 -> 0.040f
        else -> 0.058f
    }
    val activePenStyle = when (activeTool) {
        PdfMarkupTool.FOUNTAIN -> InkPenStyle.FOUNTAIN
        PdfMarkupTool.MARKER -> InkPenStyle.MARKER
        PdfMarkupTool.PENCIL -> InkPenStyle.PENCIL
        PdfMarkupTool.CRAYON -> InkPenStyle.CRAYON
        else -> InkPenStyle.PEN
    }
    val activeShapeKind = when (activeTool) {
        PdfMarkupTool.LINE -> MarkShapeKind.LINE
        PdfMarkupTool.ARROW -> MarkShapeKind.ARROW
        PdfMarkupTool.RECT -> MarkShapeKind.RECT
        PdfMarkupTool.CIRCLE -> MarkShapeKind.CIRCLE
        PdfMarkupTool.TRIANGLE -> MarkShapeKind.TRIANGLE
        else -> null
    }

    // Swapped ratio for 90 / 270 deg rotations keeps the page framed neatly
    val safeRatio = if (aspectRatio.isFinite()) aspectRatio.coerceIn(0.4f, 2.4f) else 1.414f
    val effectiveAspectRatio = if (rotationDeg % 180 == 0) {
        (1f / safeRatio)
    } else {
        safeRatio
    }

    val isDarkPageSurface = pageSurfaceColor.luminance() < 0.35f
    val pageBorderColor = if (isDarkPageSurface) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val placeholderTextColor = if (isDarkPageSurface) Color(0xFFCBD5E1) else Color(0xFF475569)

    Surface(
        shape = RoundedCornerShape(6.dp),
        shadowElevation = if (isDarkPageSurface) 1.dp else 3.dp,
        color = pageSurfaceColor,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(effectiveAspectRatio)
            .clip(RoundedCornerShape(6.dp))
            .border(0.5.dp, pageBorderColor, RoundedCornerShape(6.dp))
            .testTag("pdf_page_slot_$pageIndex"),
    ) {
        var containerSize by remember { mutableStateOf(IntSize.Zero) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { containerSize = it },
        ) {
            val widthPx = containerSize.width.toFloat().coerceAtLeast(1f)
            val heightPx = containerSize.height.toFloat().coerceAtLeast(1f)

            val bmp = bitmap
            if (bmp != null && !bmp.isRecycled) {
                val imageBitmap = remember(bmp) { bmp.asImageBitmap() }
                Image(
                    bitmap = imageBitmap,
                    contentDescription = if (isBn) "পাতা ${pageIndex + 1}" else "PDF Page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    colorFilter = colorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDeg.toFloat() },
                )
            } else if (renderFailed && !isRenderLoading) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageSurfaceColor)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = if (isBn) "পাতা ${pageIndex + 1} দেখানো যায়নি" else "Couldn't load page ${pageIndex + 1}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = placeholderTextColor,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { retryNonce++ }) {
                        Text(if (isBn) "আবার চেষ্টা করুন" else "Tap to retry")
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageSurfaceColor),
                    contentAlignment = Alignment.Center,
                ) {
                    com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                        size = 38.dp,
                        contained = true,
                    )
                }
            }

            // Interactive Vector Markup & Reading Spotlight Canvas
            val drawingActive = activeTool != PdfMarkupTool.SCROLL &&
                activeTool != PdfMarkupTool.TEXT_BOX &&
                activeTool != PdfMarkupTool.STICKY &&
                activeTool != PdfMarkupTool.SIGNATURE

            val canvasModifier = if (drawingActive) {
                Modifier
                    .fillMaxSize()
                    .pointerInput(
                        pageIndex,
                        activeTool,
                        activeColorArgb,
                        activeOpacity,
                        strokeWidthNorm,
                        smartShapes,
                    ) {
                        val ptrWidthPx = size.width.toFloat().coerceAtLeast(1f)
                        val ptrHeightPx = size.height.toFloat().coerceAtLeast(1f)
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (editingMarkId != null) onStopEditMark()

                            val startPt = PageMarkPoint(
                                (down.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                (down.position.y / ptrHeightPx).coerceIn(0f, 1f),
                            )

                            when (activeTool) {
                                PdfMarkupTool.SPOTLIGHT -> {
                                    down.consume()
                                    spotlightCenterY = startPt.y
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        spotlightCenterY = (ch.position.y / ptrHeightPx).coerceIn(0.05f, 0.95f)
                                    }
                                }
                                PdfMarkupTool.ERASER -> {
                                    down.consume()
                                    var prevPt = startPt
                                    eraserCursor = startPt
                                    onEraseStep(prevPt, startPt, eraserRadiusNorm)
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        eraserCursor = cur
                                        onEraseStep(prevPt, cur, eraserRadiusNorm)
                                        prevPt = cur
                                    }
                                    eraserCursor = null
                                }
                                PdfMarkupTool.LASER -> {
                                    down.consume()
                                    laserTrail.add(TimedLaserPoint(startPt.x, startPt.y, System.currentTimeMillis()))
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        laserTrail.add(TimedLaserPoint(cur.x, cur.y, System.currentTimeMillis()))
                                    }
                                }
                                PdfMarkupTool.LASSO -> {
                                    down.consume()
                                    val hit = pageMarks.lastOrNull { m ->
                                        val box = NotebookGeometry.boundingBoxOfMark(m) ?: return@lastOrNull false
                                        startPt.x in (box.x - 0.03f)..(box.x + box.width + 0.03f) &&
                                            startPt.y in (box.y - 0.03f)..(box.y + box.height + 0.03f)
                                    }
                                    selectedLassoId = hit?.id
                                    var prevPt = startPt
                                    var curMark = hit
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        if (curMark != null) {
                                            val moved = NotebookGeometry.translateMark(curMark, cur.x - prevPt.x, cur.y - prevPt.y)
                                            curMark = moved
                                            onUpdateMark(moved)
                                        }
                                        prevPt = cur
                                    }
                                }
                                PdfMarkupTool.HIGHLIGHT_BOX -> {
                                    down.consume()
                                    activeHighlightRect = PageMarkRect(startPt.x, startPt.y, 0f, 0f)
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        activeHighlightRect = PageMarkRect(
                                            x = min(startPt.x, cur.x),
                                            y = min(startPt.y, cur.y),
                                            width = abs(cur.x - startPt.x),
                                            height = abs(cur.y - startPt.y),
                                        )
                                    }
                                    val finalR = activeHighlightRect
                                    activeHighlightRect = null
                                    if (finalR != null && finalR.width > 0.012f && finalR.height > 0.008f) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.HIGHLIGHT_RECT,
                                                colorArgb = activeColorArgb,
                                                opacity = 0.36f,
                                                rect = finalR,
                                            )
                                        )
                                    }
                                }
                                PdfMarkupTool.LINE, PdfMarkupTool.ARROW, PdfMarkupTool.RECT, PdfMarkupTool.CIRCLE, PdfMarkupTool.TRIANGLE -> {
                                    down.consume()
                                    activeShapeRect = PageMarkRect(startPt.x, startPt.y, 0f, 0f)
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        activeShapeRect = if (activeTool == PdfMarkupTool.LINE || activeTool == PdfMarkupTool.ARROW) {
                                            PageMarkRect(startPt.x, startPt.y, cur.x - startPt.x, cur.y - startPt.y)
                                        } else {
                                            PageMarkRect(
                                                x = min(startPt.x, cur.x),
                                                y = min(startPt.y, cur.y),
                                                width = abs(cur.x - startPt.x),
                                                height = abs(cur.y - startPt.y),
                                            )
                                        }
                                    }
                                    val finalR = activeShapeRect
                                    activeShapeRect = null
                                    if (finalR != null && activeShapeKind != null && hypot(finalR.width, finalR.height) > 0.015f) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.SHAPE,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                rect = finalR,
                                                shapeKind = activeShapeKind,
                                            )
                                        )
                                    }
                                }
                                else -> {
                                    down.consume()
                                    activePoints.clear()
                                    activePoints.add(startPt)
                                    var snappedShape: NotebookGeometry.DetectedSmartShape? = null
                                    var holdAnchor = startPt
                                    var holdJob = scope.launch {
                                        delay(620L)
                                        if (smartShapes && activeTool != PdfMarkupTool.MARKER) {
                                            val snapshot = activePoints.toList()
                                            snappedShape = withContext(Dispatchers.Default) {
                                                NotebookGeometry.detectSmartShape(snapshot)
                                            }
                                        }
                                    }
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / ptrWidthPx).coerceIn(0f, 1f),
                                            (ch.position.y / ptrHeightPx).coerceIn(0f, 1f),
                                        )
                                        if (snappedShape == null) {
                                            val prev = activePoints.lastOrNull()
                                            if (prev == null || hypot(cur.x - prev.x, cur.y - prev.y) >= 0.002f) {
                                                activePoints.add(cur)
                                            }
                                            if (hypot(cur.x - holdAnchor.x, cur.y - holdAnchor.y) > 0.015f) {
                                                holdAnchor = cur
                                                holdJob.cancel()
                                                holdJob = scope.launch {
                                                    delay(620L)
                                                    if (smartShapes && activeTool != PdfMarkupTool.MARKER) {
                                                        val snapshot = activePoints.toList()
                                                        snappedShape = withContext(Dispatchers.Default) {
                                                            NotebookGeometry.detectSmartShape(snapshot)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    holdJob.cancel()
                                    val detected = snappedShape
                                    val captured = activePoints.toList()
                                    activePoints.clear()
                                    if (detected != null) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.SHAPE,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                rect = detected.rect,
                                                shapeKind = detected.shapeKind,
                                            )
                                        )
                                    } else if (captured.size >= 2) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.INK,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                penStyle = activePenStyle,
                                                points = NotebookGeometry.simplifyPoints(captured),
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
            } else {
                Modifier
                    .fillMaxSize()
                    .pointerInput(pageIndex, activeTool) {
                        val ptrWidthPx = size.width.toFloat().coerceAtLeast(1f)
                        val ptrHeightPx = size.height.toFloat().coerceAtLeast(1f)
                        detectTapGestures(
                            onDoubleTap = { onDoubleTapZoom() },
                            onTap = { pos ->
                                onTapPageSurface(
                                    (pos.x / ptrWidthPx).coerceIn(0f, 1f),
                                    (pos.y / ptrHeightPx).coerceIn(0f, 1f),
                                )
                            },
                        )
                    }
            }

            Canvas(modifier = canvasModifier) {
                AnnotationCanvasRenderer.drawMarks(
                    drawScope = this,
                    marks = pageMarks,
                    selectedMarkId = selectedLassoId,
                    activePoints = activePoints,
                    activeColorArgb = activeColorArgb,
                    activeOpacity = activeOpacity,
                    activeStrokeWidthNorm = strokeWidthNorm,
                    activePenStyle = activePenStyle,
                    activeShapeKind = activeShapeKind,
                    activeShapeRect = activeShapeRect,
                    activeHighlightRect = activeHighlightRect,
                    eraserCursor = eraserCursor,
                    eraserRadiusNorm = eraserRadiusNorm,
                    laserTrail = laserTrail,
                    nowMs = laserTickMs,
                )

                // Reading Spotlight Focus Band
                if (activeTool == PdfMarkupTool.SPOTLIGHT) {
                    val bandTop = ((spotlightCenterY - 0.11f).coerceIn(0f, 0.8f)) * size.height
                    val bandH = 0.22f * size.height
                    drawRect(Color.Black.copy(alpha = 0.56f), Offset.Zero, Size(size.width, bandTop))
                    drawRect(
                        Color.Black.copy(alpha = 0.56f),
                        Offset(0f, bandTop + bandH),
                        Size(size.width, (size.height - (bandTop + bandH)).coerceAtLeast(0f)),
                    )
                }
            }

            // Text & Sticky Notes anchored on the PDF page
            val noteMarks = remember(pageMarks) {
                pageMarks.filter { it.kind == PageMarkKind.TEXT || it.kind == PageMarkKind.STICKY }
            }
            noteMarks.forEach { noteMark ->
                    NotebookNoteCard(
                        mark = noteMark,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        fontScale = 1f,
                        isDarkSurface = false,
                        isEditing = editingMarkId == noteMark.id,
                        lang = lang,
                        onStartEdit = { onStartEditMark(noteMark.id) },
                        onStopEdit = onStopEditMark,
                        onUpdateMark = onUpdateMark,
                        onDeleteMark = { onDeleteMark(noteMark.id) },
                        onSpeakText = onSpeakText,
                        onCopyText = { txt -> clipboard.setText(AnnotatedString(txt)) },
                        onDraftChanged = onNoteDraftChanged,
                    )
                }

            // Subtle corner badge showing page number & mark count
            if (pageMarks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                ) {
                    Text(
                        text = "${pageMarks.size}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}
