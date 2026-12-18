package com.example.openshelf.ui.reader

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.NotebookPaperStyle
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
 * Interactive single sheet for the Teacher Notepad (`scope = "notebook"`):
 * - Customizable paper templates (Ruled, Cornell, Grid, Dots, Blank) + Paper Tint
 * - Hardware-accelerated vector Canvas strokes (Pen, Fountain, Marker), partial-stroke Eraser,
 *   Geometric Shapes, Smart Hold-to-Shape snapping, Fading Laser trail, Stylus-only palm rejection
 * - Draggable inline-editable Note / Formula / Checklist cards
 */
@Composable
fun NotebookCanvasSheet(
    pageIndex: Int,
    totalPdfPages: Int,
    pageMarks: List<PageMark>,
    paperStyle: NotebookPaperStyle,
    surfaceColors: NotebookGeometry.PaperSurfaceColors,
    activeTool: PdfMarkupTool,
    activeColorArgb: Long,
    activeOpacity: Float,
    strokeLevel: Int,
    fontScale: Float,
    stylusOnly: Boolean,
    smartShapes: Boolean,
    editingMarkId: String?,
    lang: AppLang,
    onAddMark: (PageMark) -> Unit,
    onUpdateMark: (PageMark) -> Unit,
    onEraseStep: (prev: PageMarkPoint, curr: PageMarkPoint, radiusNorm: Float) -> Unit,
    onDeleteMark: (String) -> Unit,
    onStartEdit: (String) -> Unit,
    onStopEdit: () -> Unit,
    onSpeakText: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onVisiblePageCue: () -> Unit,
    onNoteDraftChanged: ((isDirty: Boolean, draftText: String) -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val activePoints = remember { mutableStateListOf<PageMarkPoint>() }
    var activeShapeRect by remember { mutableStateOf<PageMarkRect?>(null) }
    var eraserCursor by remember { mutableStateOf<PageMarkPoint?>(null) }
    var selectedLassoId by remember { mutableStateOf<String?>(null) }
    var snappedBanner by remember { mutableStateOf<String?>(null) }

    val laserTrail = remember { mutableStateListOf<TimedLaserPoint>() }
    var laserTickMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserTickMs = now
            laserTrail.removeAll { now - it.timestampMs > 1350L }
            delay(45L)
        }
    }

    LaunchedEffect(snappedBanner) {
        if (snappedBanner != null) {
            delay(1300L)
            snappedBanner = null
        }
    }

    val strokeWidthNorm = when (strokeLevel) {
        0 -> 0.0028f
        1 -> 0.0050f
        2 -> 0.0086f
        else -> 0.0135f
    }
    val eraserRadiusNorm = when (strokeLevel) {
        0 -> 0.016f
        1 -> 0.026f
        2 -> 0.042f
        else -> 0.062f
    }
    val activePenStyle = when (activeTool) {
        PdfMarkupTool.FOUNTAIN -> InkPenStyle.FOUNTAIN
        PdfMarkupTool.MARKER -> InkPenStyle.MARKER
        PdfMarkupTool.PENCIL -> InkPenStyle.PENCIL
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

    Surface(
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, surfaceColors.line.copy(alpha = 0.85f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("notebook_sheet_$pageIndex"),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
                .background(surfaceColors.background),
        ) {
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            val drawGestureEnabled = activeTool != PdfMarkupTool.SCROLL &&
                activeTool != PdfMarkupTool.TEXT_BOX &&
                activeTool != PdfMarkupTool.STICKY

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(
                        pageIndex,
                        activeTool,
                        activeColorArgb,
                        activeOpacity,
                        strokeWidthNorm,
                        stylusOnly,
                        smartShapes,
                        widthPx,
                        heightPx,
                    ) {
                        if (!drawGestureEnabled) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (stylusOnly && down.type != PointerType.Stylus) return@awaitEachGesture
                            onVisiblePageCue()
                            if (editingMarkId != null) onStopEdit()

                            val startPt = PageMarkPoint(
                                (down.position.x / widthPx).coerceIn(0f, 1f),
                                (down.position.y / heightPx).coerceIn(0f, 1f),
                            )

                            when (activeTool) {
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
                                            (ch.position.x / widthPx).coerceIn(0f, 1f),
                                            (ch.position.y / heightPx).coerceIn(0f, 1f),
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
                                            (ch.position.x / widthPx).coerceIn(0f, 1f),
                                            (ch.position.y / heightPx).coerceIn(0f, 1f),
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
                                    var currentMark = hit
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / widthPx).coerceIn(0f, 1f),
                                            (ch.position.y / heightPx).coerceIn(0f, 1f),
                                        )
                                        if (currentMark != null) {
                                            val dx = cur.x - prevPt.x
                                            val dy = cur.y - prevPt.y
                                            if (abs(dx) > 0.0005f || abs(dy) > 0.0005f) {
                                                val moved = NotebookGeometry.translateMark(currentMark, dx, dy)
                                                currentMark = moved
                                                onUpdateMark(moved)
                                            }
                                        }
                                        prevPt = cur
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
                                            (ch.position.x / widthPx).coerceIn(0f, 1f),
                                            (ch.position.y / heightPx).coerceIn(0f, 1f),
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
                                    val finalRect = activeShapeRect
                                    activeShapeRect = null
                                    if (finalRect != null && activeShapeKind != null &&
                                        hypot(finalRect.width, finalRect.height) > 0.015f
                                    ) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "notebook",
                                                kind = PageMarkKind.SHAPE,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                rect = finalRect,
                                                shapeKind = activeShapeKind,
                                            )
                                        )
                                    }
                                }
                                else -> {
                                    // Ink draw + Hold-to-Shape snapping
                                    down.consume()
                                    activePoints.clear()
                                    activePoints.add(startPt)
                                    var snappedShape: NotebookGeometry.DetectedSmartShape? = null
                                    var holdAnchor = startPt
                                    var holdJob = scope.launch {
                                        delay(620L)
                                        if (smartShapes && activeTool != PdfMarkupTool.MARKER) {
                                            val snapshot = activePoints.toList()
                                            val candidate = withContext(Dispatchers.Default) {
                                                NotebookGeometry.detectSmartShape(snapshot)
                                            }
                                            if (candidate != null) {
                                                snappedShape = candidate
                                                snappedBanner = if (isBn) "স্মার্ট শেপ তৈরি হয়েছে" else "Shape snapped"
                                            }
                                        }
                                    }

                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) break
                                        ch.consume()
                                        val cur = PageMarkPoint(
                                            (ch.position.x / widthPx).coerceIn(0f, 1f),
                                            (ch.position.y / heightPx).coerceIn(0f, 1f),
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
                                                        val candidate = withContext(Dispatchers.Default) {
                                                            NotebookGeometry.detectSmartShape(snapshot)
                                                        }
                                                        if (candidate != null) {
                                                            snappedShape = candidate
                                                            snappedBanner = if (isBn) "স্মার্ট শেপ তৈরি হয়েছে" else "Shape snapped"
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
                                                scope = "notebook",
                                                kind = PageMarkKind.SHAPE,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                rect = detected.rect,
                                                shapeKind = detected.shapeKind,
                                            )
                                        )
                                    } else if (captured.size >= 2) {
                                        val simplified = NotebookGeometry.simplifyPoints(captured)
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "notebook",
                                                kind = PageMarkKind.INK,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = strokeWidthNorm,
                                                penStyle = activePenStyle,
                                                points = simplified,
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    },
            ) {
                AnnotationCanvasRenderer.drawPaperBackground(this, paperStyle, surfaceColors)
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
                    eraserCursor = eraserCursor,
                    eraserRadiusNorm = eraserRadiusNorm,
                    laserTrail = laserTrail,
                    nowMs = laserTickMs,
                )
            }

            // Cornell labels
            if (paperStyle == NotebookPaperStyle.CORNELL) {
                Text(
                    text = if (isBn) "মূল সূত্র / প্রশ্ন" else "CUES",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = surfaceColors.secondaryText.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 10.dp, top = 48.dp),
                )
                Text(
                    text = if (isBn) "সারাংশ" else "SUMMARY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = surfaceColors.secondaryText.copy(alpha = 0.72f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 54.dp),
                )
            }

            // Page chip & Extra Sheet badge
            Surface(
                shape = RoundedCornerShape(99.dp),
                color = surfaceColors.background.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, surfaceColors.line),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp),
            ) {
                val badge = if (pageIndex >= totalPdfPages) {
                    if (isBn) "অতিরিক্ত পাতা ${pageIndex + 1}" else "Extra Sheet ${pageIndex + 1}"
                } else {
                    if (isBn) "পাতা ${pageIndex + 1}" else "Page ${pageIndex + 1}"
                }
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = surfaceColors.secondaryText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }

            // Smart-Shape snapped toast pill
            AnimatedVisibility(
                visible = snappedBanner != null,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 4.dp,
                ) {
                    Text(
                        text = snappedBanner.orEmpty(),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Draggable & Editable Note Cards on this sheet
            val noteMarks = remember(pageMarks) {
                pageMarks.filter { it.kind == PageMarkKind.TEXT || it.kind == PageMarkKind.STICKY }
            }
            noteMarks.forEach { noteMark ->
                    NotebookNoteCard(
                        mark = noteMark,
                        containerWidthPx = widthPx,
                        containerHeightPx = heightPx,
                        fontScale = fontScale,
                        isDarkSurface = surfaceColors.isDark,
                        isEditing = editingMarkId == noteMark.id,
                        lang = lang,
                        onStartEdit = { onStartEdit(noteMark.id) },
                        onStopEdit = onStopEdit,
                        onUpdateMark = onUpdateMark,
                        onDeleteMark = { onDeleteMark(noteMark.id) },
                        onSpeakText = onSpeakText,
                        onCopyText = onCopyText,
                        onDraftChanged = onNoteDraftChanged,
                    )
                }
        }
    }
}
