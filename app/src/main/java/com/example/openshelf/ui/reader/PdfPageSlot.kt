package com.example.openshelf.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.LocalActivePdfDocument
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.PdfMarkupTool
import kotlinx.coroutines.delay
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min

@Composable
fun PdfPageSlot(
    pageIndex: Int,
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
    val density = LocalDensity.current
    val activePdfDoc = LocalActivePdfDocument.current

    var pageAspectRatio by remember(activePdfDoc?.sessionKey, pageIndex) { mutableFloatStateOf(1f / 1.414f) }
    var renderedBitmap by remember(activePdfDoc?.sessionKey, pageIndex, rotationDeg) {
        mutableStateOf<ImageBitmap?>(null)
    }

    val effectiveAspectRatio = if (rotationDeg % 180 == 0) pageAspectRatio else (1f / pageAspectRatio.coerceAtLeast(0.25f))
    val isDarkPageSurface = pageSurfaceColor.luminance() < 0.35f
    val pageBorderColor = if (isDarkPageSurface) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
    val placeholderTextColor = if (isDarkPageSurface) Color(0xFFCBD5E1) else Color(0xFF475569)

    // Interactive drawing transient state
    val activeStrokePoints = remember { mutableStateListOf<PageMarkPoint>() }
    var activeShapeRect by remember { mutableStateOf<PageMarkRect?>(null) }
    var activeHighlightRect by remember { mutableStateOf<PageMarkRect?>(null) }
    var eraserCursor by remember { mutableStateOf<PageMarkPoint?>(null) }
    val laserTrail = remember { mutableStateListOf<TimedLaserPoint>() }
    var laserClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(laserTrail.size) {
        while (laserTrail.isNotEmpty()) {
            val now = System.currentTimeMillis()
            laserClockMs = now
            laserTrail.removeAll { now - it.timestampMs > 1350L }
            if (laserTrail.isEmpty()) break
            delay(32L)
        }
    }

    val baseStrokeNorm = when (strokeLevel.coerceIn(0, 3)) {
        0 -> 0.0024f
        1 -> 0.0044f
        2 -> 0.0076f
        else -> 0.012f
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        shadowElevation = if (isDarkPageSurface) 1.dp else 3.dp,
        color = pageSurfaceColor,
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(effectiveAspectRatio.coerceIn(0.45f, 2.2f))
            .clip(RoundedCornerShape(6.dp))
            .border(0.5.dp, pageBorderColor, RoundedCornerShape(6.dp))
            .testTag("pdf_page_slot_$pageIndex"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val renderWidthPx = widthPx.toInt().coerceIn(480, 1440)

            LaunchedEffect(activePdfDoc?.sessionKey, pageIndex, renderWidthPx, rotationDeg) {
                if (activePdfDoc == null) return@LaunchedEffect
                activePdfDoc.getPageAspectRatio(pageIndex)?.let { ratio ->
                    if (ratio in 0.35f..2.6f) pageAspectRatio = ratio
                }
                renderedBitmap = activePdfDoc.renderPage(
                    pageIndex = pageIndex,
                    targetWidthPx = renderWidthPx,
                    rotationDeg = rotationDeg,
                )
            }

            if (renderedBitmap != null) {
                Image(
                    bitmap = renderedBitmap!!,
                    contentDescription = if (isBn) "পাতা ${pageIndex + 1}" else "Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(pageSurfaceColor)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    if (activePdfDoc != null) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    Text(
                        text = if (isBn) "পাতা ${pageIndex + 1}" else "Page ${pageIndex + 1}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = placeholderTextColor,
                    )
                }
            }

            val gestureModifier = if (activeTool == PdfMarkupTool.SCROLL || activeTool == PdfMarkupTool.SIGNATURE) {
                Modifier
                    .fillMaxSize()
                    .pointerInput(pageIndex, activeTool) {
                        detectTapGestures(
                            onDoubleTap = { onDoubleTapZoom() },
                            onTap = { pos ->
                                val nx = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val ny = (pos.y / size.height.toFloat()).coerceIn(0f, 1f)
                                onTapPageSurface(nx, ny)
                            },
                        )
                    }
            } else {
                Modifier
                    .fillMaxSize()
                    .pointerInput(
                        pageIndex,
                        activeTool,
                        activeColorArgb,
                        activeOpacity,
                        strokeLevel,
                        smartShapes,
                    ) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            val startNorm = PageMarkPoint(
                                x = (down.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                y = (down.position.y / size.height.toFloat()).coerceIn(0f, 1f),
                            )

                            if (activeTool == PdfMarkupTool.TEXT_BOX || activeTool == PdfMarkupTool.STICKY) {
                                onTapPageSurface(startNorm.x, startNorm.y)
                                return@awaitEachGesture
                            }

                            var prevNorm = startNorm
                            when (activeTool) {
                                PdfMarkupTool.PEN,
                                PdfMarkupTool.FOUNTAIN,
                                PdfMarkupTool.PENCIL,
                                PdfMarkupTool.MARKER,
                                PdfMarkupTool.CRAYON,
                                PdfMarkupTool.LASSO -> {
                                    activeStrokePoints.clear()
                                    activeStrokePoints.add(startNorm)
                                }
                                PdfMarkupTool.HIGHLIGHT_BOX -> {
                                    activeHighlightRect = PageMarkRect(startNorm.x, startNorm.y, 0f, 0f)
                                }
                                PdfMarkupTool.LINE,
                                PdfMarkupTool.ARROW,
                                PdfMarkupTool.RECT,
                                PdfMarkupTool.CIRCLE,
                                PdfMarkupTool.TRIANGLE -> {
                                    activeShapeRect = PageMarkRect(startNorm.x, startNorm.y, 0f, 0f)
                                }
                                PdfMarkupTool.ERASER -> {
                                    eraserCursor = startNorm
                                    onEraseStep(startNorm, startNorm, 0.03f)
                                }
                                PdfMarkupTool.LASER -> {
                                    laserTrail.add(TimedLaserPoint(startNorm.x, startNorm.y, System.currentTimeMillis()))
                                }
                                else -> Unit
                            }

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) break
                                change.consume()
                                val currNorm = PageMarkPoint(
                                    x = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f),
                                    y = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f),
                                )
                                when (activeTool) {
                                    PdfMarkupTool.PEN,
                                    PdfMarkupTool.FOUNTAIN,
                                    PdfMarkupTool.PENCIL,
                                    PdfMarkupTool.MARKER,
                                    PdfMarkupTool.CRAYON,
                                    PdfMarkupTool.LASSO -> {
                                        if (abs(currNorm.x - prevNorm.x) > 0.002f || abs(currNorm.y - prevNorm.y) > 0.002f) {
                                            activeStrokePoints.add(currNorm)
                                            prevNorm = currNorm
                                        }
                                    }
                                    PdfMarkupTool.HIGHLIGHT_BOX -> {
                                        activeHighlightRect = PageMarkRect(
                                            x = startNorm.x,
                                            y = startNorm.y,
                                            width = currNorm.x - startNorm.x,
                                            height = currNorm.y - startNorm.y,
                                        )
                                    }
                                    PdfMarkupTool.LINE,
                                    PdfMarkupTool.ARROW,
                                    PdfMarkupTool.RECT,
                                    PdfMarkupTool.CIRCLE,
                                    PdfMarkupTool.TRIANGLE -> {
                                        activeShapeRect = PageMarkRect(
                                            x = startNorm.x,
                                            y = startNorm.y,
                                            width = currNorm.x - startNorm.x,
                                            height = currNorm.y - startNorm.y,
                                        )
                                    }
                                    PdfMarkupTool.ERASER -> {
                                        eraserCursor = currNorm
                                        onEraseStep(prevNorm, currNorm, 0.03f)
                                        prevNorm = currNorm
                                    }
                                    PdfMarkupTool.LASER -> {
                                        laserTrail.add(TimedLaserPoint(currNorm.x, currNorm.y, System.currentTimeMillis()))
                                    }
                                    else -> Unit
                                }
                            }

                            // Commit finished mark
                            when (activeTool) {
                                PdfMarkupTool.PEN,
                                PdfMarkupTool.FOUNTAIN,
                                PdfMarkupTool.PENCIL,
                                PdfMarkupTool.MARKER,
                                PdfMarkupTool.CRAYON -> {
                                    val pts = activeStrokePoints.toList()
                                    activeStrokePoints.clear()
                                    if (pts.isNotEmpty()) {
                                        val style = when (activeTool) {
                                            PdfMarkupTool.FOUNTAIN -> InkPenStyle.FOUNTAIN
                                            PdfMarkupTool.PENCIL -> InkPenStyle.PENCIL
                                            PdfMarkupTool.MARKER -> InkPenStyle.MARKER
                                            PdfMarkupTool.CRAYON -> InkPenStyle.CRAYON
                                            else -> InkPenStyle.PEN
                                        }
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.INK,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = baseStrokeNorm,
                                                penStyle = style,
                                                points = pts,
                                            ),
                                        )
                                    }
                                }
                                PdfMarkupTool.LASSO -> {
                                    activeStrokePoints.clear()
                                }
                                PdfMarkupTool.HIGHLIGHT_BOX -> {
                                    val r = activeHighlightRect
                                    activeHighlightRect = null
                                    if (r != null && abs(r.width) > 0.015f && abs(r.height) > 0.01f) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.HIGHLIGHT_RECT,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity.coerceAtMost(0.45f),
                                                rect = PageMarkRect(
                                                    x = min(r.x, r.x + r.width),
                                                    y = min(r.y, r.y + r.height),
                                                    width = abs(r.width),
                                                    height = abs(r.height),
                                                ),
                                            ),
                                        )
                                    }
                                }
                                PdfMarkupTool.LINE,
                                PdfMarkupTool.ARROW,
                                PdfMarkupTool.RECT,
                                PdfMarkupTool.CIRCLE,
                                PdfMarkupTool.TRIANGLE -> {
                                    val r = activeShapeRect
                                    activeShapeRect = null
                                    val sk = when (activeTool) {
                                        PdfMarkupTool.ARROW -> MarkShapeKind.ARROW
                                        PdfMarkupTool.RECT -> MarkShapeKind.RECT
                                        PdfMarkupTool.CIRCLE -> MarkShapeKind.CIRCLE
                                        PdfMarkupTool.TRIANGLE -> MarkShapeKind.TRIANGLE
                                        else -> MarkShapeKind.LINE
                                    }
                                    if (r != null && (abs(r.width) > 0.015f || abs(r.height) > 0.015f)) {
                                        onAddMark(
                                            PageMark(
                                                id = UUID.randomUUID().toString(),
                                                pageIndex = pageIndex,
                                                scope = "reader",
                                                kind = PageMarkKind.SHAPE,
                                                colorArgb = activeColorArgb,
                                                opacity = activeOpacity,
                                                strokeWidth = baseStrokeNorm,
                                                rect = r,
                                                shapeKind = sk,
                                            ),
                                        )
                                    }
                                }
                                PdfMarkupTool.ERASER -> {
                                    eraserCursor = null
                                }
                                else -> Unit
                            }
                        }
                    }
            }

            val currentPenStyle = when (activeTool) {
                PdfMarkupTool.FOUNTAIN -> InkPenStyle.FOUNTAIN
                PdfMarkupTool.PENCIL -> InkPenStyle.PENCIL
                PdfMarkupTool.MARKER -> InkPenStyle.MARKER
                PdfMarkupTool.CRAYON -> InkPenStyle.CRAYON
                else -> InkPenStyle.PEN
            }
            val currentShapeKind = when (activeTool) {
                PdfMarkupTool.LINE -> MarkShapeKind.LINE
                PdfMarkupTool.ARROW -> MarkShapeKind.ARROW
                PdfMarkupTool.RECT -> MarkShapeKind.RECT
                PdfMarkupTool.CIRCLE -> MarkShapeKind.CIRCLE
                PdfMarkupTool.TRIANGLE -> MarkShapeKind.TRIANGLE
                else -> null
            }

            Canvas(modifier = gestureModifier) {
                AnnotationCanvasRenderer.drawMarks(
                    drawScope = this,
                    marks = pageMarks,
                    activePoints = activeStrokePoints.toList(),
                    activeColorArgb = activeColorArgb,
                    activeOpacity = activeOpacity,
                    activeStrokeWidthNorm = baseStrokeNorm,
                    activePenStyle = currentPenStyle,
                    activeShapeKind = currentShapeKind,
                    activeShapeRect = activeShapeRect,
                    activeHighlightRect = activeHighlightRect,
                    eraserCursor = eraserCursor,
                    eraserRadiusNorm = 0.03f,
                    laserTrail = laserTrail.toList(),
                    nowMs = laserClockMs,
                )
            }

            val noteMarks = remember(pageMarks) {
                pageMarks.filter { it.kind == PageMarkKind.TEXT || it.kind == PageMarkKind.STICKY }
            }
            noteMarks.forEach { noteMark ->
                NotebookNoteCard(
                    mark = noteMark,
                    containerWidthPx = widthPx,
                    containerHeightPx = heightPx,
                    fontScale = 1f,
                    isDarkSurface = isDarkPageSurface,
                    isEditing = editingMarkId == noteMark.id,
                    lang = lang,
                    onStartEdit = { onStartEditMark(noteMark.id) },
                    onStopEdit = onStopEditMark,
                    onUpdateMark = onUpdateMark,
                    onDeleteMark = { onDeleteMark(noteMark.id) },
                    onSpeakText = onSpeakText,
                    onCopyText = {},
                    onDraftChanged = onNoteDraftChanged,
                )
            }

            if (pageMarks.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.Black.copy(alpha = 0.55f),
                    border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.16f)),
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
