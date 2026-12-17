package com.example.openshelf.ui.reader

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
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.NotebookPaperStyle
import com.example.openshelf.model.NotebookPaperTint
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.ReaderTheme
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

data class PaperSurfaceColors(
    val background: Color,
    val line: Color,
    val margin: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val isDark: Boolean,
)

data class ReaderStudyTemplate(
    val labelEn: String,
    val labelBn: String,
    val prefix: String,
    val tintArgb: Long,
)

object ReaderPaletteTheme {
    val APPLE_COLOR_GRID: List<Long> = listOf(
        0xFF0F172A, 0xFF475569, 0xFF94A3B8, 0xFFF8FAFC, 0xFF991B1B, 0xFFDC2626,
        0xFFEA580C, 0xFFF59E0B, 0xFFEAB308, 0xFF84CC16, 0xFF16A34A, 0xFF0D9488,
        0xFF06B6D4, 0xFF0284C7, 0xFF2563EB, 0xFF4F46E5, 0xFF7C3AED, 0xFF9333EA,
        0xFFC026D3, 0xFFDB2777, 0xFFF43F5E, 0xFFFB7185, 0xFFFDBA74, 0xFFFDE047,
        0xFFBEF264, 0xFF86EFAC, 0xFF5EEAD4, 0xFF7DD3FC, 0xFFA5B4FC, 0xFFF0ABFC,
    )

    val MATH_SYMBOLS: List<String> = listOf(
        "∑", "∫", "√", "π", "θ", "α", "β", "Δ", "≠", "≈", "≤", "≥", "∞", "→", "⇒", "∈", "±", "°",
    )

    val STUDY_TEMPLATES: List<ReaderStudyTemplate> = listOf(
        ReaderStudyTemplate("Key Formula", "মূল সূত্র", "Formula: ", 0xFFFEF3C7),
        ReaderStudyTemplate("Definition", "সংজ্ঞা", "Definition: ", 0xFFDBEAFE),
        ReaderStudyTemplate("Takeaway", "মূল কথা", "Key Takeaway: ", 0xFFDCFCE7),
        ReaderStudyTemplate("Question", "প্রশ্ন", "Question: ", 0xFFFCE7F3),
        ReaderStudyTemplate("Checklist", "চেকলিস্ট", "- [ ] ", 0xFFEDE9FE),
    )

    fun resolvePaperColors(
        tint: NotebookPaperTint,
        readerTheme: ReaderTheme,
        highContrast: Boolean,
    ): PaperSurfaceColors {
        val resolvedTint = when (tint) {
            NotebookPaperTint.AUTO -> when (readerTheme) {
                ReaderTheme.PAPER -> NotebookPaperTint.CREAM
                ReaderTheme.SEPIA -> NotebookPaperTint.PARCHMENT
                ReaderTheme.SLATE -> NotebookPaperTint.SLATE
                ReaderTheme.DARK -> NotebookPaperTint.NIGHT
            }
            else -> tint
        }
        val lineAlpha = if (highContrast) 0.34f else 0.16f
        return when (resolvedTint) {
            NotebookPaperTint.WHITE, NotebookPaperTint.AUTO -> PaperSurfaceColors(
                background = Color(0xFFFFFFFF),
                line = Color(0xFF94A3B8).copy(alpha = lineAlpha),
                margin = Color(0xFFF43F5E),
                primaryText = Color(0xFF0F172A),
                secondaryText = Color(0xFF475569),
                isDark = false,
            )
            NotebookPaperTint.CREAM -> PaperSurfaceColors(
                background = Color(0xFFFFFDF7),
                line = Color(0xFF94A3B8).copy(alpha = lineAlpha),
                margin = Color(0xFFF43F5E),
                primaryText = Color(0xFF1E293B),
                secondaryText = Color(0xFF64748B),
                isDark = false,
            )
            NotebookPaperTint.PARCHMENT -> PaperSurfaceColors(
                background = Color(0xFFFBF3E2),
                line = Color(0xFF92400E).copy(alpha = lineAlpha),
                margin = Color(0xFFD97706),
                primaryText = Color(0xFF3E2723),
                secondaryText = Color(0xFF795548),
                isDark = false,
            )
            NotebookPaperTint.SLATE -> PaperSurfaceColors(
                background = Color(0xFF1E2430),
                line = Color(0xFFCBD5E1).copy(alpha = lineAlpha),
                margin = Color(0xFF60A5FA),
                primaryText = Color(0xFFF1F5F9),
                secondaryText = Color(0xFF94A3B8),
                isDark = true,
            )
            NotebookPaperTint.NIGHT -> PaperSurfaceColors(
                background = Color(0xFF0B0F17),
                line = Color(0xFF94A3B8).copy(alpha = lineAlpha),
                margin = Color(0xFF38BDF8),
                primaryText = Color(0xFFF8FAFC),
                secondaryText = Color(0xFF94A3B8),
                isDark = true,
            )
        }
    }

    fun argbToHsv(argb: Long): FloatArray {
        val c = Color(argb)
        val r = c.red
        val g = c.green
        val b = c.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        val h = when {
            delta < 1e-5f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = if (max < 1e-5f) 0f else delta / max
        return floatArrayOf(h, s, max)
    }

    fun hsvToArgb(h: Float, s: Float, v: Float): Long {
        val c = Color.hsv(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f))
        val r = (c.red * 255f).roundToInt().toLong() and 0xFFL
        val g = (c.green * 255f).roundToInt().toLong() and 0xFFL
        val b = (c.blue * 255f).roundToInt().toLong() and 0xFFL
        return (0xFFL shl 24) or (r shl 16) or (g shl 8) or b
    }

    fun argbToHex(argb: Long): String {
        val rgb = (argb and 0xFFFFFFL).toInt()
        return String.format("#%06X", rgb)
    }
}

object AnnotationCanvasRenderer {
    private val CORNER_6 = CornerRadius(6f, 6f)
    private val CORNER_4 = CornerRadius(4f, 4f)
    private val ERASER_RED = Color(0xFFEF4444)
    private val ERASER_RING_STROKE = Stroke(width = 2f)
    private val triangleScratchPath = Path()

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

    fun drawPaperBackground(
        drawScope: DrawScope,
        style: NotebookPaperStyle,
        surface: PaperSurfaceColors,
    ) = with(drawScope) {
        drawRect(color = surface.background)
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@with

        when (style) {
            NotebookPaperStyle.RULED -> {
                val step = (h / 20f).coerceIn(24f, 52f)
                var y = step * 1.6f
                while (y < h - step * 0.4f) {
                    drawLine(surface.line, Offset(0f, y), Offset(w, y), strokeWidth = 1.2f)
                    y += step
                }
                val marginX = w * 0.11f
                drawLine(surface.margin.copy(alpha = 0.55f), Offset(marginX, 0f), Offset(marginX, h), strokeWidth = 1.6f)
            }
            NotebookPaperStyle.CORNELL -> {
                val headerY = h * 0.10f
                val summaryY = h * 0.82f
                val cueX = w * 0.28f
                val step = (h / 22f).coerceIn(22f, 46f)
                var y = headerY + step
                while (y < summaryY - 8f) {
                    drawLine(surface.line.copy(alpha = 0.72f), Offset(cueX + 4f, y), Offset(w - 10f, y), strokeWidth = 1.1f)
                    y += step
                }
                drawLine(surface.margin.copy(alpha = 0.65f), Offset(0f, headerY), Offset(w, headerY), strokeWidth = 2f)
                drawLine(surface.margin.copy(alpha = 0.65f), Offset(cueX, headerY), Offset(cueX, summaryY), strokeWidth = 2f)
                drawLine(surface.margin.copy(alpha = 0.65f), Offset(0f, summaryY), Offset(w, summaryY), strokeWidth = 2f)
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
                        drawCircle(color = surface.line.copy(alpha = 0.9f), radius = 1.9f, center = Offset(x, y))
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
                    drawRoundRect(
                        color = Color(mark.colorArgb).copy(alpha = mark.opacity.coerceIn(0.15f, 0.55f)),
                        topLeft = Offset(min(r.x, r.x + r.width) * w, min(r.y, r.y + r.height) * h),
                        size = Size(abs(r.width) * w, abs(r.height) * h),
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
                PageMarkKind.TEXT, PageMarkKind.STICKY -> Unit
            }
        }

        if (activePoints.isNotEmpty()) {
            drawInkStroke(
                points = activePoints,
                color = Color(activeColorArgb),
                opacity = activeOpacity,
                strokePx = (activeStrokeWidthNorm * w).coerceIn(1.5f, 64f),
                penStyle = activePenStyle,
            )
        }
        if (activeShapeKind != null && activeShapeRect != null) {
            drawShapeMark(
                shapeKind = activeShapeKind,
                rect = activeShapeRect,
                color = Color(activeColorArgb).copy(alpha = activeOpacity.coerceIn(0.2f, 1f)),
                strokePx = (activeStrokeWidthNorm * w).coerceIn(2f, 42f),
                filled = false,
            )
        }
        if (activeHighlightRect != null) {
            drawRoundRect(
                color = Color(activeColorArgb).copy(alpha = 0.34f),
                topLeft = Offset(
                    min(activeHighlightRect.x, activeHighlightRect.x + activeHighlightRect.width) * w,
                    min(activeHighlightRect.y, activeHighlightRect.y + activeHighlightRect.height) * h,
                ),
                size = Size(abs(activeHighlightRect.width) * w, abs(activeHighlightRect.height) * h),
                cornerRadius = CORNER_6,
                style = Fill,
            )
        }
        if (eraserCursor != null) {
            val center = Offset(eraserCursor.x * w, eraserCursor.y * h)
            val radPx = (eraserRadiusNorm * w).coerceIn(10f, 96f)
            drawCircle(color = ERASER_RED.copy(alpha = 0.14f), radius = radPx, center = center)
            drawCircle(color = ERASER_RED.copy(alpha = 0.85f), radius = radPx, center = center, style = ERASER_RING_STROKE)
        }
        if (laserTrail.size >= 2) {
            for (i in 1 until laserTrail.size) {
                val p0 = laserTrail[i - 1]
                val p1 = laserTrail[i]
                val life = (1f - (nowMs - p1.timestampMs).coerceAtLeast(0L) / 1350f).coerceIn(0f, 1f)
                if (life <= 0f) continue
                drawLine(Color(0xFFEF4444).copy(alpha = life * 0.4f), Offset(p0.x * w, p0.y * h), Offset(p1.x * w, p1.y * h), strokeWidth = 14f * life + 3f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = life * 0.92f), Offset(p0.x * w, p0.y * h), Offset(p1.x * w, p1.y * h), strokeWidth = 5f * life + 1.5f, cap = StrokeCap.Round)
            }
        }
    }

    private fun DrawScope.drawInkStroke(
        points: List<PageMarkPoint>,
        color: Color,
        opacity: Float,
        strokePx: Float,
        penStyle: InkPenStyle,
    ) {
        if (points.isEmpty()) return
        val w = size.width
        val h = size.height
        if (points.size == 1) {
            drawCircle(color = color.copy(alpha = opacity), radius = strokePx / 2f, center = Offset(points[0].x * w, points[0].y * h))
            return
        }
        val path = Path()
        populateBezierPath(path, points, w, h)
        when (penStyle) {
            InkPenStyle.MARKER -> drawPath(path, color.copy(alpha = (opacity * 0.42f).coerceIn(0.15f, 0.55f)), style = Stroke(strokePx * 2.6f, cap = StrokeCap.Square, join = StrokeJoin.Round), blendMode = BlendMode.SrcOver)
            InkPenStyle.FOUNTAIN -> {
                drawPath(path, color.copy(alpha = (opacity * 0.25f).coerceIn(0.1f, 0.4f)), style = Stroke(strokePx * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(path, color.copy(alpha = opacity), style = Stroke(strokePx * 0.92f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
            }
            InkPenStyle.PENCIL -> drawPath(path, color.copy(alpha = (opacity * 0.72f).coerceIn(0.2f, 0.85f)), style = Stroke(strokePx * 0.88f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            InkPenStyle.CRAYON -> drawPath(path, color.copy(alpha = (opacity * 0.78f).coerceIn(0.25f, 0.9f)), style = Stroke(strokePx * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            InkPenStyle.PEN -> drawPath(path, color.copy(alpha = opacity), style = Stroke(strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round))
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
            MarkShapeKind.LINE -> drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokePx, cap = StrokeCap.Round)
            MarkShapeKind.ARROW -> {
                drawLine(color, Offset(x1, y1), Offset(x2, y2), strokeWidth = strokePx, cap = StrokeCap.Round)
                val angle = atan2(y2 - y1, x2 - x1)
                val head = min(hypot(x2 - x1, y2 - y1) * 0.35f, strokePx * 5.2f).coerceAtLeast(14f)
                val a1 = angle - (PI / 6.0).toFloat()
                val a2 = angle + (PI / 6.0).toFloat()
                drawLine(color, Offset(x2, y2), Offset(x2 - head * cos(a1), y2 - head * sin(a1)), strokeWidth = strokePx, cap = StrokeCap.Round)
                drawLine(color, Offset(x2, y2), Offset(x2 - head * cos(a2), y2 - head * sin(a2)), strokeWidth = strokePx, cap = StrokeCap.Round)
            }
            MarkShapeKind.RECT -> drawRoundRect(
                color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                cornerRadius = CORNER_4,
                style = if (filled) Fill else Stroke(strokePx, cap = StrokeCap.Butt, join = StrokeJoin.Round),
            )
            MarkShapeKind.CIRCLE -> drawOval(
                color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                topLeft = Offset(left, top),
                size = Size(rw, rh),
                style = if (filled) Fill else Stroke(strokePx, cap = StrokeCap.Butt, join = StrokeJoin.Miter),
            )
            MarkShapeKind.TRIANGLE -> {
                triangleScratchPath.reset()
                triangleScratchPath.moveTo((left + left + rw) * 0.5f, top)
                triangleScratchPath.lineTo(left + rw, top + rh)
                triangleScratchPath.lineTo(left, top + rh)
                triangleScratchPath.close()
                drawPath(
                    path = triangleScratchPath,
                    color = if (filled) color.copy(alpha = color.alpha * 0.25f) else color,
                    style = if (filled) Fill else Stroke(strokePx, cap = StrokeCap.Butt, join = StrokeJoin.Round),
                )
            }
        }
    }
}
