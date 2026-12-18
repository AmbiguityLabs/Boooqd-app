package com.example.openshelf.ui.reader

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.NotebookPaperStyle
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class TimedLaserPoint(
    val x: Float,
    val y: Float,
    val timestampMs: Long,
)

/**
 * Shared Compose Canvas & Android Bitmap renderer for vector strokes, geometric shapes,
 * highlight rectangles, signatures, laser pointer trails, and paper backgrounds.
 */
object AnnotationCanvasRenderer {

    private val SELECTION_BOX_STROKE = Stroke(width = 2.5f)
    private val ERASER_RING_STROKE = Stroke(width = 2f)
    private val CORNER_6 = CornerRadius(6f, 6f)
    private val CORNER_10 = CornerRadius(10f, 10f)
    private val CORNER_4 = CornerRadius(4f, 4f)
    private val ERASER_RED = Color(0xFFEF4444)
    private val SELECTION_BLUE = Color(0xFF0284C7)

    private data class CachedStrokePath(
        val wBits: Int,
        val hBits: Int,
        val count: Int,
        val firstXBits: Int,
        val firstYBits: Int,
        val lastXBits: Int,
        val lastYBits: Int,
        val path: Path,
    )

    private val strokePathCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<String, CachedStrokePath>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedStrokePath>?): Boolean = size > 128
        },
    )
    private val strokeStyleCache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<Long, Stroke>(64, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, Stroke>?): Boolean = size > 64
        },
    )
    private val activeScratchPath = Path()
    private val triangleScratchPath = Path()

    private fun cachedStroke(width: Float, cap: StrokeCap, join: StrokeJoin): Stroke {
        val quarterWidth = (width * 4f).roundToInt().coerceAtLeast(1)
        val capOrd = when (cap) {
            StrokeCap.Butt -> 0
            StrokeCap.Round -> 1
            else -> 2
        }
        val joinOrd = when (join) {
            StrokeJoin.Miter -> 0
            StrokeJoin.Round -> 1
            else -> 2
        }
        val key = (quarterWidth.toLong() shl 4) or (capOrd.toLong() shl 2) or joinOrd.toLong()
        return strokeStyleCache.getOrPut(key) {
            Stroke(width = quarterWidth / 4f, cap = cap, join = join)
        }
    }

    private fun populateBezierPath(path: Path, points: List<PageMarkPoint>, w: Float, h: Float) {
        path.reset()
        path.moveTo(points[0].x * w, points[0].y * h)
        for (i in 1 until points.size - 1) {
            val p0x = points[i].x * w
            val p0y = points[i].y * h
            val p1x = points[i + 1].x * w
            val p1y = points[i + 1].y * h
            path.quadraticTo(p0x, p0y, (p0x + p1x) * 0.5f, (p0y + p1y) * 0.5f)
        }
        val last = points[points.size - 1]
        path.lineTo(last.x * w, last.y * h)
    }

    private fun obtainStrokePath(markId: String?, points: List<PageMarkPoint>, w: Float, h: Float): Path {
        if (markId == null) {
            populateBezierPath(activeScratchPath, points, w, h)
            return activeScratchPath
        }
        val wBits = w.roundToInt()
        val hBits = h.roundToInt()
        val n = points.size
        val first = points[0]
        val last = points[n - 1]
        val fxBits = java.lang.Float.floatToRawIntBits(first.x)
        val fyBits = java.lang.Float.floatToRawIntBits(first.y)
        val lxBits = java.lang.Float.floatToRawIntBits(last.x)
        val lyBits = java.lang.Float.floatToRawIntBits(last.y)

        synchronized(strokePathCache) {
            val cached = strokePathCache[markId]
            if (cached != null &&
                cached.wBits == wBits &&
                cached.hBits == hBits &&
                cached.count == n &&
                cached.firstXBits == fxBits &&
                cached.firstYBits == fyBits &&
                cached.lastXBits == lxBits &&
                cached.lastYBits == lyBits
            ) {
                return cached.path
            }
        }
        val built = Path()
        populateBezierPath(built, points, w, h)
        synchronized(strokePathCache) {
            strokePathCache[markId] = CachedStrokePath(
                wBits = wBits,
                hBits = hBits,
                count = n,
                firstXBits = fxBits,
                firstYBits = fyBits,
                lastXBits = lxBits,
                lastYBits = lyBits,
                path = built,
            )
        }
        return built
    }

    fun drawPaperBackground(
        drawScope: DrawScope,
        style: NotebookPaperStyle,
        surface: NotebookGeometry.PaperSurfaceColors,
    ) = with(drawScope) {
        drawRect(color = surface.background)
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@with

        when (style) {
            NotebookPaperStyle.RULED -> {
                val step = (h / 20f).coerceIn(24f, 52f)
                val startY = step * 1.6f
                var y = startY
                while (y < h - step * 0.4f) {
                    drawLine(
                        color = surface.line,
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1.2f,
                    )
                    y += step
                }
                val marginX = w * 0.11f
                drawLine(
                    color = surface.margin.copy(alpha = 0.55f),
                    start = Offset(marginX, 0f),
                    end = Offset(marginX, h),
                    strokeWidth = 1.6f,
                )
            }
            NotebookPaperStyle.CORNELL -> {
                val headerY = h * 0.10f
                val summaryY = h * 0.82f
                val cueX = w * 0.28f
                val step = (h / 22f).coerceIn(22f, 46f)

                var y = headerY + step
                while (y < summaryY - 8f) {
                    drawLine(
                        color = surface.line.copy(alpha = 0.72f),
                        start = Offset(cueX + 4f, y),
                        end = Offset(w - 10f, y),
                        strokeWidth = 1.1f,
                    )
                    y += step
                }
                drawLine(
                    color = surface.margin.copy(alpha = 0.65f),
                    start = Offset(0f, headerY),
                    end = Offset(w, headerY),
                    strokeWidth = 2f,
                )
                drawLine(
                    color = surface.margin.copy(alpha = 0.65f),
                    start = Offset(cueX, headerY),
                    end = Offset(cueX, summaryY),
                    strokeWidth = 2f,
                )
                drawLine(
                    color = surface.margin.copy(alpha = 0.65f),
                    start = Offset(0f, summaryY),
                    end = Offset(w, summaryY),
                    strokeWidth = 2f,
                )
            }
            NotebookPaperStyle.GRID -> {
                val step = (w / 24f).coerceIn(20f, 44f)
                var x = step
                while (x < w) {
                    drawLine(surface.line.copy(alpha = 0.72f), Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(surface.line.copy(alpha = 0.72f), Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                    y += step
                }
            }
            NotebookPaperStyle.DOTS -> {
                val step = (w / 22f).coerceIn(22f, 44f)
                var y = step
                while (y < h - 8f) {
                    var x = step
                    while (x < w - 8f) {
                        drawCircle(
                            color = surface.line.copy(alpha = 0.9f),
                            radius = 1.9f,
                            center = Offset(x, y),
                        )
                        x += step
                    }
                    y += step
                }
            }
            NotebookPaperStyle.BLANK -> Unit
        }
    }

    fun drawMarks(
        drawScope: DrawScope,
        marks: List<PageMark>,
        selectedMarkId: String? = null,
        activePoints: List<PageMarkPoint> = emptyList(),
        activeColorArgb: Long = 0xFF0F172A,
        activeOpacity: Float = 1f,
        activeStrokeWidthNorm: Float = 0.004f,
        activePenStyle: InkPenStyle = InkPenStyle.PEN,
        activeShapeKind: MarkShapeKind? = null,
        activeShapeRect: PageMarkRect? = null,
        activeHighlightRect: PageMarkRect? = null,
        eraserCursor: PageMarkPoint? = null,
        eraserRadiusNorm: Float = 0.025f,
        laserTrail: List<TimedLaserPoint> = emptyList(),
        nowMs: Long = System.currentTimeMillis(),
    ) = with(drawScope) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@with

        for (mark in marks) {
            when (mark.kind) {
                PageMarkKind.HIGHLIGHT_RECT -> {
                    val r = mark.rect ?: continue
                    val left = min(r.x, r.x + r.width) * w
                    val top = min(r.y, r.y + r.height) * h
                    val rw = abs(r.width) * w
                    val rh = abs(r.height) * h
                    drawRoundRect(
                        color = Color(mark.colorArgb).copy(alpha = mark.opacity.coerceIn(0.15f, 0.55f)),
                        topLeft = Offset(left, top),
                        size = Size(rw, rh),
                        cornerRadius = CORNER_6,
                    )
                }
                PageMarkKind.INK, PageMarkKind.SIGNATURE -> {
                    drawInkStroke(
                        points = mark.points,
                        color = Color(mark.colorArgb),
                        opacity = mark.opacity,
                        strokePx = (mark.strokeWidth * w).coerceIn(1.5f, 64f),
                        penStyle = mark.penStyle,
                        markId = mark.id,
                    )
                }
                PageMarkKind.SHAPE -> {
                    val sk = mark.shapeKind ?: continue
                    val r = mark.rect ?: continue
                    drawShapeMark(
                        shapeKind = sk,
                        rect = r,
                        color = Color(mark.colorArgb).copy(alpha = mark.opacity.coerceIn(0.1f, 1f)),
                        strokePx = (mark.strokeWidth * w).coerceIn(2f, 48f),
                        filled = mark.filled,
                    )
                }
                PageMarkKind.TEXT, PageMarkKind.STICKY -> {
                    // Handled by interactive NotebookNoteCard / PdfTextBadge overlay
                }
            }

            if (mark.id == selectedMarkId) {
                NotebookGeometry.boundingBoxOfMark(mark)?.let { box ->
                    val pad = 8f
                    drawRoundRect(
                        color = SELECTION_BLUE,
                        topLeft = Offset(box.x * w - pad, box.y * h - pad),
                        size = Size(box.width * w + pad * 2f, box.height * h + pad * 2f),
                        cornerRadius = CORNER_10,
                        style = SELECTION_BOX_STROKE,
                    )
                }
            }
        }

        // Active live drawing stroke
        if (activePoints.isNotEmpty()) {
            drawInkStroke(
                points = activePoints,
                color = Color(activeColorArgb),
                opacity = activeOpacity,
                strokePx = (activeStrokeWidthNorm * w).coerceIn(1.5f, 64f),
                penStyle = activePenStyle,
                markId = null,
            )
        }

        // Active live shape drag preview
        if (activeShapeKind != null && activeShapeRect != null) {
            drawShapeMark(
                shapeKind = activeShapeKind,
                rect = activeShapeRect,
                color = Color(activeColorArgb).copy(alpha = activeOpacity.coerceIn(0.2f, 1f)),
                strokePx = (activeStrokeWidthNorm * w).coerceIn(2f, 42f),
                filled = false,
            )
        }

        // Active box highlight drag preview
        if (activeHighlightRect != null) {
            val left = min(activeHighlightRect.x, activeHighlightRect.x + activeHighlightRect.width) * w
            val top = min(activeHighlightRect.y, activeHighlightRect.y + activeHighlightRect.height) * h
            drawRoundRect(
                color = Color(activeColorArgb).copy(alpha = 0.34f),
                topLeft = Offset(left, top),
                size = Size(abs(activeHighlightRect.width) * w, abs(activeHighlightRect.height) * h),
                cornerRadius = CORNER_6,
                style = Fill,
            )
        }

        // Eraser visual capsule ring
        if (eraserCursor != null) {
            val center = Offset(eraserCursor.x * w, eraserCursor.y * h)
            val radPx = (eraserRadiusNorm * w).coerceIn(10f, 96f)
            drawCircle(
                color = ERASER_RED.copy(alpha = 0.14f),
                radius = radPx,
                center = center,
            )
            drawCircle(
                color = ERASER_RED.copy(alpha = 0.85f),
                radius = radPx,
                center = center,
                style = ERASER_RING_STROKE,
            )
        }

        // Fading Laser Pointer trail
        if (laserTrail.size >= 2) {
            for (i in 1 until laserTrail.size) {
                val p0 = laserTrail[i - 1]
                val p1 = laserTrail[i]
                val ageMs = (nowMs - p1.timestampMs).coerceAtLeast(0L)
                val life = (1f - ageMs / 1350f).coerceIn(0f, 1f)
                if (life <= 0f) continue
                drawLine(
                    color = Color(0xFFEF4444).copy(alpha = life * 0.4f),
                    start = Offset(p0.x * w, p0.y * h),
                    end = Offset(p1.x * w, p1.y * h),
                    strokeWidth = 14f * life + 3f,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color(0xFFFFFFFF).copy(alpha = life * 0.92f),
                    start = Offset(p0.x * w, p0.y * h),
                    end = Offset(p1.x * w, p1.y * h),
                    strokeWidth = 5f * life + 1.5f,
                    cap = StrokeCap.Round,
                )
            }
            val head = laserTrail.last()
            val headLife = (1f - (nowMs - head.timestampMs) / 1350f).coerceIn(0f, 1f)
            if (headLife > 0f) {
                drawCircle(
                    color = Color(0xFFEF4444).copy(alpha = 0.35f * headLife),
                    radius = 18f,
                    center = Offset(head.x * w, head.y * h),
                )
                drawCircle(
                    color = Color(0xFFDC2626).copy(alpha = headLife),
                    radius = 7f,
                    center = Offset(head.x * w, head.y * h),
                )
            }
        }
    }

    private fun DrawScope.drawInkStroke(
        points: List<PageMarkPoint>,
        color: Color,
        opacity: Float,
        strokePx: Float,
        penStyle: InkPenStyle,
        markId: String? = null,
    ) {
        if (points.isEmpty()) return
        val w = size.width
        val h = size.height

        if (points.size == 1) {
            drawCircle(
                color = color.copy(alpha = opacity),
                radius = strokePx / 2f,
                center = Offset(points[0].x * w, points[0].y * h),
            )
            return
        }

        val path = obtainStrokePath(markId = markId, points = points, w = w, h = h)

        when (penStyle) {
            InkPenStyle.MARKER -> {
                drawPath(
                    path = path,
                    color = color.copy(alpha = (opacity * 0.42f).coerceIn(0.15f, 0.55f)),
                    style = cachedStroke(strokePx * 2.6f, StrokeCap.Square, StrokeJoin.Round),
                    blendMode = BlendMode.SrcOver,
                )
            }
            InkPenStyle.FOUNTAIN -> {
                drawPath(
                    path = path,
                    color = color.copy(alpha = (opacity * 0.25f).coerceIn(0.1f, 0.4f)),
                    style = cachedStroke(strokePx * 1.45f, StrokeCap.Round, StrokeJoin.Round),
                )
                drawPath(
                    path = path,
                    color = color.copy(alpha = opacity),
                    style = cachedStroke(strokePx * 0.92f, StrokeCap.Butt, StrokeJoin.Round),
                )
            }
            InkPenStyle.PENCIL -> {
                drawPath(
                    path = path,
                    color = color.copy(alpha = (opacity * 0.72f).coerceIn(0.2f, 0.85f)),
                    style = cachedStroke(strokePx * 0.88f, StrokeCap.Round, StrokeJoin.Round),
                )
            }
            InkPenStyle.CRAYON -> {
                drawPath(
                    path = path,
                    color = color.copy(alpha = (opacity * 0.78f).coerceIn(0.25f, 0.9f)),
                    style = cachedStroke(strokePx * 1.6f, StrokeCap.Round, StrokeJoin.Round),
                )
            }
            InkPenStyle.PEN -> {
                drawPath(
                    path = path,
                    color = color.copy(alpha = opacity),
                    style = cachedStroke(strokePx, StrokeCap.Round, StrokeJoin.Round),
                )
            }
        }
    }

    private fun DrawScope.drawShapeMark(
        shapeKind: MarkShapeKind,
        rect: PageMarkRect,
        color: Color,
        strokePx: Float,
        filled: Boolean,
    ) {
        val w = size.width
        val h = size.height
        val x1 = rect.x * w
        val y1 = rect.y * h
        val x2 = (rect.x + rect.width) * w
        val y2 = (rect.y + rect.height) * h
        val left = min(x1, x2)
        val top = min(y1, y2)
        val rw = abs(x2 - x1)
        val rh = abs(y2 - y1)

        when (shapeKind) {
            MarkShapeKind.LINE -> {
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokePx, cap = StrokeCap.Round)
            }
            MarkShapeKind.ARROW -> {
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokePx, cap = StrokeCap.Round)
                val angle = atan2(y2 - y1, x2 - x1)
                val head = min(hypot(x2 - x1, y2 - y1) * 0.35f, strokePx * 5.2f).coerceAtLeast(14f)
                val a1 = angle - (PI / 6.0).toFloat()
                val a2 = angle + (PI / 6.0).toFloat()
                drawLine(
                    color,
                    Offset(x2, y2),
                    Offset(x2 - head * cos(a1), y2 - head * sin(a1)),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color,
                    Offset(x2, y2),
                    Offset(x2 - head * cos(a2), y2 - head * sin(a2)),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            }
            MarkShapeKind.RECT -> {
                drawRoundRect(
                    color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                    topLeft = Offset(left, top),
                    size = Size(rw, rh),
                    cornerRadius = CORNER_4,
                    style = if (filled) Fill else cachedStroke(strokePx, StrokeCap.Butt, StrokeJoin.Round),
                )
            }
            MarkShapeKind.CIRCLE -> {
                drawOval(
                    color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                    topLeft = Offset(left, top),
                    size = Size(rw, rh),
                    style = if (filled) Fill else cachedStroke(strokePx, StrokeCap.Butt, StrokeJoin.Miter),
                )
            }
            MarkShapeKind.TRIANGLE -> {
                triangleScratchPath.reset()
                triangleScratchPath.moveTo((left + left + rw) * 0.5f, top)
                triangleScratchPath.lineTo(left + rw, top + rh)
                triangleScratchPath.lineTo(left, top + rh)
                triangleScratchPath.close()
                drawPath(
                    path = triangleScratchPath,
                    color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                    style = if (filled) Fill else cachedStroke(strokePx, StrokeCap.Butt, StrokeJoin.Round),
                )
            }
        }
    }

    /**
     * Renders a PDF page bitmap OR custom Teacher Notebook sheet + all vector marks & note cards into
     * a crisp 2x HiDPI PNG bitmap ready for FileProvider sharing.
     */
    fun renderExportBitmap(
        baseBitmap: Bitmap?,
        marks: List<PageMark>,
        paperSurface: NotebookGeometry.PaperSurfaceColors? = null,
        paperStyle: NotebookPaperStyle? = null,
        targetWidthPx: Int = 1600,
    ): Bitmap {
        val safeBase = baseBitmap?.takeIf { !it.isRecycled }
        val outW = targetWidthPx.coerceIn(960, 2200)
        val outH = if (safeBase != null) {
            ((safeBase.height.toFloat() / safeBase.width.coerceAtLeast(1).toFloat()) * outW).roundToInt()
        } else {
            (outW * 1.32f).roundToInt()
        }.coerceIn(720, 3200)

        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(out)

        if (safeBase != null) {
            canvas.drawBitmap(
                safeBase,
                null,
                android.graphics.Rect(0, 0, outW, outH),
                null,
            )
        } else if (paperSurface != null) {
            canvas.drawColor(paperSurface.background.toIntArgb())
            val linePaint = AndroidPaint().apply {
                color = paperSurface.line.toIntArgb()
                strokeWidth = 2f
            }
            val marginPaint = AndroidPaint().apply {
                color = paperSurface.margin.copy(alpha = 0.6f).toIntArgb()
                strokeWidth = 3f
            }
            when (paperStyle) {
                NotebookPaperStyle.RULED -> {
                    val step = outH / 20f
                    var y = step * 1.6f
                    while (y < outH - step * 0.4f) {
                        canvas.drawLine(0f, y, outW.toFloat(), y, linePaint)
                        y += step
                    }
                    canvas.drawLine(outW * 0.11f, 0f, outW * 0.11f, outH.toFloat(), marginPaint)
                }
                NotebookPaperStyle.GRID -> {
                    val step = outW / 24f
                    var x = step
                    while (x < outW) {
                        canvas.drawLine(x, 0f, x, outH.toFloat(), linePaint)
                        x += step
                    }
                    var y = step
                    while (y < outH) {
                        canvas.drawLine(0f, y, outW.toFloat(), y, linePaint)
                        y += step
                    }
                }
                NotebookPaperStyle.CORNELL -> {
                    val headerY = outH * 0.10f
                    val summaryY = outH * 0.82f
                    val cueX = outW * 0.28f
                    val step = outH / 22f
                    var y = headerY + step
                    while (y < summaryY) {
                        canvas.drawLine(cueX + 6f, y, outW - 12f, y, linePaint)
                        y += step
                    }
                    canvas.drawLine(0f, headerY, outW.toFloat(), headerY, marginPaint)
                    canvas.drawLine(cueX, headerY, cueX, summaryY, marginPaint)
                    canvas.drawLine(0f, summaryY, outW.toFloat(), summaryY, marginPaint)
                }
                else -> Unit
            }
        } else {
            canvas.drawColor(android.graphics.Color.WHITE)
        }

        val strokePaint = AndroidPaint().apply {
            isAntiAlias = true
            style = AndroidPaint.Style.STROKE
            strokeCap = AndroidPaint.Cap.ROUND
            strokeJoin = AndroidPaint.Join.ROUND
        }
        val fillPaint = AndroidPaint().apply {
            isAntiAlias = true
            style = AndroidPaint.Style.FILL
        }

        for (mark in marks) {
            val baseColor = Color(mark.colorArgb)
            when (mark.kind) {
                PageMarkKind.HIGHLIGHT_RECT -> {
                    val r = mark.rect ?: continue
                    fillPaint.color = baseColor.copy(alpha = 0.35f).toIntArgb()
                    canvas.drawRect(
                        min(r.x, r.x + r.width) * outW,
                        min(r.y, r.y + r.height) * outH,
                        maxOf(r.x, r.x + r.width) * outW,
                        maxOf(r.y, r.y + r.height) * outH,
                        fillPaint,
                    )
                }
                PageMarkKind.INK, PageMarkKind.SIGNATURE -> {
                    if (mark.points.size < 2) continue
                    val path = AndroidPath()
                    path.moveTo(mark.points[0].x * outW, mark.points[0].y * outH)
                    for (i in 1 until mark.points.size - 1) {
                        val x0 = mark.points[i].x * outW
                        val y0 = mark.points[i].y * outH
                        val x1 = mark.points[i + 1].x * outW
                        val y1 = mark.points[i + 1].y * outH
                        path.quadTo(x0, y0, (x0 + x1) * 0.5f, (y0 + y1) * 0.5f)
                    }
                    path.lineTo(mark.points.last().x * outW, mark.points.last().y * outH)
                    val mult = if (mark.penStyle == InkPenStyle.MARKER) 2.5f else 1f
                    val alpha = if (mark.penStyle == InkPenStyle.MARKER) 0.42f else mark.opacity
                    strokePaint.color = baseColor.copy(alpha = alpha).toIntArgb()
                    strokePaint.strokeWidth = (mark.strokeWidth * outW * mult).coerceIn(2f, 80f)
                    canvas.drawPath(path, strokePaint)
                }
                PageMarkKind.SHAPE -> {
                    val r = mark.rect ?: continue
                    val sk = mark.shapeKind ?: continue
                    strokePaint.color = baseColor.copy(alpha = mark.opacity).toIntArgb()
                    strokePaint.strokeWidth = (mark.strokeWidth * outW).coerceIn(3f, 52f)
                    val pts = NotebookGeometry.shapeToPolyline(sk, r)
                    if (pts.size >= 2) {
                        val p = AndroidPath()
                        p.moveTo(pts[0].x * outW, pts[0].y * outH)
                        for (i in 1 until pts.size) p.lineTo(pts[i].x * outW, pts[i].y * outH)
                        canvas.drawPath(p, strokePaint)
                    }
                }
                PageMarkKind.TEXT, PageMarkKind.STICKY -> {
                    val r = mark.rect ?: continue
                    val txt = mark.text?.takeIf { it.isNotBlank() } ?: continue
                    val left = r.x * outW
                    val top = r.y * outH
                    val cardPaint = AndroidPaint().apply {
                        isAntiAlias = true
                        color = if (mark.kind == PageMarkKind.STICKY) {
                            baseColor.copy(alpha = 0.9f).toIntArgb()
                        } else {
                            android.graphics.Color.argb(240, 255, 255, 255)
                        }
                    }
                    val txtPaint = AndroidPaint().apply {
                        isAntiAlias = true
                        color = android.graphics.Color.rgb(15, 23, 42)
                        textSize = 28f
                    }
                    val lines = txt.lines().take(8)
                    val boxW = (outW * 0.48f)
                    val boxH = lines.size * 38f + 34f
                    canvas.drawRoundRect(left, top, left + boxW, top + boxH, 16f, 16f, cardPaint)
                    lines.forEachIndexed { idx, line ->
                        canvas.drawText(line.take(48), left + 18f, top + 40f + idx * 36f, txtPaint)
                    }
                }
            }
        }
        return out
    }

    private fun Color.toIntArgb(): Int {
        return android.graphics.Color.argb(
            (alpha * 255f).roundToInt().coerceIn(0, 255),
            (red * 255f).roundToInt().coerceIn(0, 255),
            (green * 255f).roundToInt().coerceIn(0, 255),
            (blue * 255f).roundToInt().coerceIn(0, 255),
        )
    }
}
