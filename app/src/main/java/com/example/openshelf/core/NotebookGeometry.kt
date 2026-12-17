package com.example.openshelf.core

import androidx.compose.ui.graphics.Color
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.NotebookPaperTint
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.ReaderTheme
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin geometric algorithms & presets for PDF Markup & Teacher Notepad:
 * - Ramer-Douglas-Peucker point simplification
 * - PencilKit-style Hold-to-Shape recognition (Line, Circle, Triangle, Rectangle)
 * - Apple/GoodNotes capsule-polyline partial-stroke splitting eraser
 * - Markdown Checklist parsing & toggling + Study Guide Markdown compilation
 * - Apple 30-swatch grid, Teacher ink presets, Note card tints, Math symbols & Study templates
 */
object NotebookGeometry {

    val TEACHER_INK_PRESETS: List<Pair<String, Long>> = listOf(
        "Ink Black" to 0xFF0F172A,
        "Cobalt Blue" to 0xFF1D4ED8,
        "Crimson Red" to 0xFFDC2626,
        "Emerald" to 0xFF047857,
        "Violet" to 0xFF7C3AED,
        "Chalk White" to 0xFFF8FAFC,
    )

    val APPLE_COLOR_GRID: List<Long> = listOf(
        0xFF000000, 0xFF3A3A3C, 0xFF636366, 0xFFAEAEB2, 0xFFE5E5EA, 0xFFFFFFFF,
        0xFF007AFF, 0xFF34C759, 0xFFFFCC00, 0xFFFF9500, 0xFFFF3B30, 0xFFAF52DE,
        0xFF5856D6, 0xFF32ADE6, 0xFF00C7BE, 0xFFFF2D55, 0xFFA2845E, 0xFF1E293B,
        0xFF93C5FD, 0xFF86EFAC, 0xFFFDE047, 0xFFFDBA74, 0xFFFCA5A5, 0xFFD8B4FE,
        0xFFC4B5FD, 0xFFBAE6FD, 0xFF99F6E4, 0xFFFBCFE8, 0xFFE7D3B8, 0xFFCBD5E1,
    )

    val HIGHLIGHTER_PRESETS: List<Long> = listOf(
        0xFFFDE047, // Canary
        0xFF86EFAC, // Mint
        0xFF7DD3FC, // Sky
        0xFFF9A8D4, // Rose
        0xFFFDBA74, // Peach
        0xFFD8B4FE, // Lavender
    )

    val MATH_SYMBOLS: List<String> = listOf(
        "±", "×", "÷", "≈", "≠", "≤", "≥", "∞", "√", "∑", "∏", "∫",
        "π", "θ", "α", "β", "Δ", "→", "⇒", "∴", "°", "²", "³",
    )

    data class StudyTemplate(
        val labelEn: String,
        val labelBn: String,
        val prefix: String,
        val defaultChecklist: Boolean = false,
        val tintArgb: Long = 0xFFFEF3C7,
    )

    val STUDY_TEMPLATES: List<StudyTemplate> = listOf(
        StudyTemplate("Key Formula", "সূত্র", "Formula:\n", false, 0xFFDBEAFE),
        StudyTemplate("Checklist", "চেকলিস্ট", "- [ ] Task 1\n- [ ] Task 2", true, 0xFFDCFCE7),
        StudyTemplate("Takeaway", "মূলকথা", "Key Point: ", false, 0xFFFEF3C7),
        StudyTemplate("Exam Tip", "পরীক্ষার টিপস", "Exam Tip: ", false, 0xFFFCE7F3),
        StudyTemplate("Question", "প্রশ্ন", "Q: \nA: ", false, 0xFFEDE9FE),
    )

    data class PaperSurfaceColors(
        val background: Color,
        val line: Color,
        val margin: Color,
        val primaryText: Color,
        val secondaryText: Color,
        val isDark: Boolean,
    )

    fun resolvePaperColors(
        tint: NotebookPaperTint,
        readerTheme: ReaderTheme,
        highContrast: Boolean,
    ): PaperSurfaceColors {
        val effectiveTint = when (tint) {
            NotebookPaperTint.AUTO -> when (readerTheme) {
                ReaderTheme.PAPER -> NotebookPaperTint.CREAM
                ReaderTheme.SEPIA -> NotebookPaperTint.PARCHMENT
                ReaderTheme.SLATE -> NotebookPaperTint.SLATE
                ReaderTheme.DARK -> NotebookPaperTint.NIGHT
            }
            else -> tint
        }
        return when (effectiveTint) {
            NotebookPaperTint.WHITE -> PaperSurfaceColors(
                background = Color(0xFFFFFFFF),
                line = Color(if (highContrast) 0xFF94A3B8 else 0xFFCBD5E1),
                margin = Color(0xFFFB7185),
                primaryText = Color(0xFF0F172A),
                secondaryText = Color(0xFF475569),
                isDark = false,
            )
            NotebookPaperTint.CREAM -> PaperSurfaceColors(
                background = Color(0xFFFFFDF7),
                line = Color(if (highContrast) 0xFF94A3B8 else 0xFFE2E8F0),
                margin = Color(0xFFF43F5E),
                primaryText = Color(0xFF1E293B),
                secondaryText = Color(0xFF64748B),
                isDark = false,
            )
            NotebookPaperTint.PARCHMENT -> PaperSurfaceColors(
                background = Color(0xFFFBF3E2),
                line = Color(if (highContrast) 0xFF78716C else 0xFFD6C7A9),
                margin = Color(0xFFDC2626),
                primaryText = Color(0xFF292524),
                secondaryText = Color(0xFF78716C),
                isDark = false,
            )
            NotebookPaperTint.SLATE -> PaperSurfaceColors(
                background = Color(0xFF1E2430),
                line = Color(if (highContrast) 0xFF475569 else 0xFF334155),
                margin = Color(0xFFF43F5E),
                primaryText = Color(0xFFF1F5F9),
                secondaryText = Color(0xFF94A3B8),
                isDark = true,
            )
            NotebookPaperTint.NIGHT -> PaperSurfaceColors(
                background = Color(0xFF0B0F17),
                line = Color(if (highContrast) 0xFF334155 else 0xFF1E293B),
                margin = Color(0xFFFB7185),
                primaryText = Color(0xFFF8FAFC),
                secondaryText = Color(0xFF94A3B8),
                isDark = true,
            )
            NotebookPaperTint.AUTO -> PaperSurfaceColors(
                background = Color(0xFFFFFDF7),
                line = Color(0xFFE2E8F0),
                margin = Color(0xFFF43F5E),
                primaryText = Color(0xFF1E293B),
                secondaryText = Color(0xFF64748B),
                isDark = false,
            )
        }
    }

    // --- Point Simplification (Ramer-Douglas-Peucker) ---

    fun simplifyPoints(points: List<PageMarkPoint>, tolerance: Float = 0.0018f): List<PageMarkPoint> {
        if (points.size <= 2) return points
        val tolSq = tolerance * tolerance
        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.size - 1] = true

        fun rdp(start: Int, end: Int) {
            if (end - start <= 1) return
            val a = points[start]
            val b = points[end]
            var maxDistSq = -1f
            var index = -1
            for (i in (start + 1) until end) {
                val dSq = pointToSegmentDistSq(points[i], a, b)
                if (dSq > maxDistSq) {
                    maxDistSq = dSq
                    index = i
                }
            }
            if (maxDistSq > tolSq && index != -1) {
                keep[index] = true
                rdp(start, index)
                rdp(index, end)
            }
        }

        rdp(0, points.size - 1)
        return buildList {
            for (i in points.indices) {
                if (keep[i]) add(points[i])
            }
        }
    }

    // --- Smart Hold-to-Shape Detection ---

    data class DetectedSmartShape(
        val shapeKind: MarkShapeKind,
        val rect: PageMarkRect,
    )

    fun detectSmartShape(points: List<PageMarkPoint>): DetectedSmartShape? {
        if (points.size < 6) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var pathLen = 0f
        for (i in points.indices) {
            val p = points[i]
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
            if (i > 0) {
                pathLen += hypot(p.x - points[i - 1].x, p.y - points[i - 1].y)
            }
        }
        val boxW = maxX - minX
        val boxH = maxY - minY
        val diag = hypot(boxW, boxH)
        if (diag < 0.03f || pathLen < 0.03f) return null

        val first = points.first()
        val last = points.last()
        val endGap = hypot(last.x - first.x, last.y - first.y)

        // 1. Straight line check (open path with high straightness)
        val straightRatio = endGap / pathLen.coerceAtLeast(1e-5f)
        if (straightRatio > 0.87f && endGap > diag * 0.72f) {
            return DetectedSmartShape(
                shapeKind = MarkShapeKind.LINE,
                rect = PageMarkRect(first.x, first.y, last.x - first.x, last.y - first.y),
            )
        }

        // Closed shape threshold
        if (endGap > max(diag * 0.42f, 0.06f)) return null

        val box = PageMarkRect(minX, minY, max(0.01f, boxW), max(0.01f, boxH))
        val cx = minX + boxW / 2f
        val cy = minY + boxH / 2f
        val rx = max(boxW / 2f, 0.008f)
        val ry = max(boxH / 2f, 0.008f)

        // 2. Circle / Ellipse check: normalized radius CV without intermediate list allocations
        var radiusSum = 0.0
        for (i in 0 until points.size) {
            val p = points[i]
            radiusSum += hypot((p.x - cx) / rx, (p.y - cy) / ry).toDouble()
        }
        val meanR = (radiusSum / points.size).toFloat().coerceAtLeast(1e-4f)
        var varianceSum = 0.0
        for (i in 0 until points.size) {
            val p = points[i]
            val d = hypot((p.x - cx) / rx, (p.y - cy) / ry) - meanR
            varianceSum += (d * d).toDouble()
        }
        val cv = sqrt((varianceSum / points.size).toFloat()) / meanR
        if (cv < 0.19f) {
            return DetectedSmartShape(MarkShapeKind.CIRCLE, box)
        }

        // 3. Polygon vs Triangle / Rectangle via corner turning
        val simplified = simplifyPoints(points, tolerance = diag * 0.06f)
        val corners = countPolygonCorners(simplified)
        return if (corners in 3..4) {
            if (corners == 3) {
                DetectedSmartShape(MarkShapeKind.TRIANGLE, box)
            } else {
                DetectedSmartShape(MarkShapeKind.RECT, box)
            }
        } else {
            val perimeterBox = 2f * (boxW + boxH)
            if (abs(pathLen - perimeterBox) / perimeterBox.coerceAtLeast(1e-4f) < 0.28f) {
                DetectedSmartShape(MarkShapeKind.RECT, box)
            } else {
                DetectedSmartShape(MarkShapeKind.CIRCLE, box)
            }
        }
    }

    private fun countPolygonCorners(pts: List<PageMarkPoint>): Int {
        if (pts.size < 3) return pts.size
        var corners = 0
        val n = pts.size - 1
        for (i in 1 until n) {
            val v1x = pts[i].x - pts[i - 1].x
            val v1y = pts[i].y - pts[i - 1].y
            val v2x = pts[i + 1].x - pts[i].x
            val v2y = pts[i + 1].y - pts[i].y
            val mag1 = hypot(v1x, v1y)
            val mag2 = hypot(v2x, v2y)
            if (mag1 < 1e-4f || mag2 < 1e-4f) continue
            val dot = ((v1x * v2x + v1y * v2y) / (mag1 * mag2)).coerceIn(-1f, 1f)
            val angleDeg = Math.toDegrees(kotlin.math.acos(dot.toDouble()))
            if (angleDeg > 34.0) corners++
        }
        return corners
    }

    // --- Apple/GoodNotes Partial-Stroke Splitting Eraser (Capsule vs Polyline) ---

    data class EraseStepResult(
        val marks: List<PageMark>,
        val changed: Boolean,
    )

    fun computeEraseStep(
        marks: List<PageMark>,
        pageIndex: Int,
        scope: String,
        ePrev: PageMarkPoint,
        eCurr: PageMarkPoint,
        radius: Float,
        eraseNonInkObjects: Boolean = true,
    ): EraseStepResult {
        var changed = false
        val next = ArrayList<PageMark>(marks.size + 4)

        for (mark in marks) {
            if (mark.pageIndex != pageIndex || mark.scope != scope) {
                next.add(mark)
                continue
            }

            // 1. Freehand INK stroke splitting
            if (mark.kind == PageMarkKind.INK) {
                val r = radius + max(0f, mark.strokeWidth) * 0.4f
                val sub = subdivideStrokePoints(mark.points, ePrev, eCurr, r)
                val segments = splitPolylineByCapsule(sub, ePrev, eCurr, r)
                if (segments.size == 1 && pointsApproximatelyEqual(segments[0], mark.points)) {
                    next.add(mark)
                } else {
                    changed = true
                    if (segments.size == 1) {
                        next.add(mark.copy(points = segments[0]))
                    } else {
                        for ((idx, segPts) in segments.withIndex()) {
                            next.add(
                                mark.copy(
                                    id = if (idx == 0) mark.id else UUID.randomUUID().toString(),
                                    points = segPts,
                                )
                            )
                        }
                    }
                }
                continue
            }

            // 2. Unfilled Shape partial erasing -> converts surviving fragments to INK strokes
            if (mark.kind == PageMarkKind.SHAPE && !mark.filled && mark.rect != null && mark.shapeKind != null) {
                val poly = shapeToPolyline(mark.shapeKind, mark.rect)
                val r = radius + max(0f, mark.strokeWidth) * 0.4f
                val sub = subdivideStrokePoints(poly, ePrev, eCurr, r)
                val segments = splitPolylineByCapsule(sub, ePrev, eCurr, r)
                val touchesShape = segments.size != 1 || segments.getOrNull(0)?.size != sub.size
                if (!touchesShape) {
                    next.add(mark)
                } else {
                    changed = true
                    for ((idx, segPts) in segments.withIndex()) {
                        next.add(
                            PageMark(
                                id = if (idx == 0) mark.id else UUID.randomUUID().toString(),
                                pageIndex = mark.pageIndex,
                                scope = mark.scope,
                                kind = PageMarkKind.INK,
                                colorArgb = mark.colorArgb,
                                opacity = mark.opacity,
                                strokeWidth = mark.strokeWidth,
                                penStyle = InkPenStyle.PEN,
                                points = segPts,
                                createdAtMillis = mark.createdAtMillis,
                            )
                        )
                    }
                }
                continue
            }

            // 3. Whole-object hit test for Highlight / Signature / Filled Shape (never delete sticky/text cards)
            if (eraseNonInkObjects &&
                (mark.kind == PageMarkKind.HIGHLIGHT_RECT ||
                    mark.kind == PageMarkKind.SIGNATURE ||
                    (mark.kind == PageMarkKind.SHAPE && mark.filled))
            ) {
                val box = mark.rect
                if (box != null && segmentIntersectsExpandedRect(ePrev, eCurr, box, radius)) {
                    changed = true
                    continue
                }
            }

            next.add(mark)
        }

        return EraseStepResult(marks = if (changed) next else marks, changed = changed)
    }

    fun shapeToPolyline(kind: MarkShapeKind, rect: PageMarkRect): List<PageMarkPoint> {
        val x1 = rect.x
        val y1 = rect.y
        val x2 = rect.x + rect.width
        val y2 = rect.y + rect.height
        return when (kind) {
            MarkShapeKind.LINE -> listOf(PageMarkPoint(x1, y1), PageMarkPoint(x2, y2))
            MarkShapeKind.ARROW -> {
                val dx = x2 - x1
                val dy = y2 - y1
                val len = hypot(dx, dy).coerceAtLeast(1e-4f)
                val angle = atan2(dy, dx)
                val head = min(len * 0.35f, 0.04f)
                val a1 = angle - (PI / 6.0).toFloat()
                val a2 = angle + (PI / 6.0).toFloat()
                listOf(
                    PageMarkPoint(x1, y1),
                    PageMarkPoint(x2, y2),
                    PageMarkPoint(x2 - head * cos(a1), y2 - head * sin(a1)),
                    PageMarkPoint(x2, y2),
                    PageMarkPoint(x2 - head * cos(a2), y2 - head * sin(a2)),
                )
            }
            MarkShapeKind.RECT -> listOf(
                PageMarkPoint(x1, y1),
                PageMarkPoint(x2, y1),
                PageMarkPoint(x2, y2),
                PageMarkPoint(x1, y2),
                PageMarkPoint(x1, y1),
            )
            MarkShapeKind.TRIANGLE -> listOf(
                PageMarkPoint((x1 + x2) / 2f, y1),
                PageMarkPoint(x2, y2),
                PageMarkPoint(x1, y2),
                PageMarkPoint((x1 + x2) / 2f, y1),
            )
            MarkShapeKind.CIRCLE -> {
                val cx = (x1 + x2) / 2f
                val cy = (y1 + y2) / 2f
                val rx = rect.width / 2f
                val ry = rect.height / 2f
                val segs = 36
                (0..segs).map { s ->
                    val th = (s.toFloat() / segs) * (2f * PI.toFloat())
                    PageMarkPoint(cx + rx * cos(th), cy + ry * sin(th))
                }
            }
        }
    }

    private fun segmentIntersectsExpandedRect(
        p0: PageMarkPoint,
        p1: PageMarkPoint,
        rect: PageMarkRect,
        pad: Float,
    ): Boolean {
        val minX = min(rect.x, rect.x + rect.width) - pad
        val maxX = max(rect.x, rect.x + rect.width) + pad
        val minY = min(rect.y, rect.y + rect.height) - pad
        val maxY = max(rect.y, rect.y + rect.height) + pad
        for (k in 0..4) {
            val t = k / 4f
            val x = p0.x + (p1.x - p0.x) * t
            val y = p0.y + (p1.y - p0.y) * t
            if (x in minX..maxX && y in minY..maxY) return true
        }
        return false
    }

    private fun subdivideStrokePoints(
        points: List<PageMarkPoint>,
        e0: PageMarkPoint,
        e1: PageMarkPoint,
        radius: Float,
    ): List<PageMarkPoint> {
        if (points.size <= 1) return points
        val out = ArrayList<PageMarkPoint>(points.size * 2)
        val stepSize = max(0.004f, radius * 0.35f)
        val checkMargin = radius * 1.4f
        val minEx = min(e0.x, e1.x) - checkMargin
        val maxEx = max(e0.x, e1.x) + checkMargin
        val minEy = min(e0.y, e1.y) - checkMargin
        val maxEy = max(e0.y, e1.y) + checkMargin

        out.add(points[0])
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val near = max(a.x, b.x) >= minEx && min(a.x, b.x) <= maxEx &&
                max(a.y, b.y) >= minEy && min(a.y, b.y) <= maxEy
            if (near) {
                val len = hypot(b.x - a.x, b.y - a.y)
                if (len > stepSize) {
                    val steps = min(32, (len / stepSize).toInt().coerceAtLeast(1))
                    for (s in 1 until steps) {
                        val t = s.toFloat() / steps.toFloat()
                        out.add(PageMarkPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
                    }
                }
            }
            out.add(b)
        }
        return out
    }

    private fun splitPolylineByCapsule(
        points: List<PageMarkPoint>,
        e0: PageMarkPoint,
        e1: PageMarkPoint,
        radius: Float,
    ): List<List<PageMarkPoint>> {
        if (points.isEmpty()) return emptyList()
        val rSq = radius * radius
        if (points.size == 1) {
            return if (pointToSegmentDistSq(points[0], e0, e1) <= rSq) emptyList() else listOf(points)
        }

        val inside = BooleanArray(points.size) { i ->
            pointToSegmentDistSq(points[i], e0, e1) <= rSq
        }

        fun cutBoundary(pOut: PageMarkPoint, pIn: PageMarkPoint): PageMarkPoint {
            var lo = 0f
            var hi = 1f
            for (k in 0 until 7) {
                val mid = (lo + hi) * 0.5f
                val m = PageMarkPoint(pOut.x + (pIn.x - pOut.x) * mid, pOut.y + (pIn.y - pOut.y) * mid)
                if (pointToSegmentDistSq(m, e0, e1) <= rSq) hi = mid else lo = mid
            }
            return PageMarkPoint(pOut.x + (pIn.x - pOut.x) * lo, pOut.y + (pIn.y - pOut.y) * lo)
        }

        val segments = ArrayList<List<PageMarkPoint>>()
        var current = ArrayList<PageMarkPoint>()

        for (i in points.indices) {
            val pt = points[i]
            val isIn = inside[i]
            if (!isIn) {
                if (i > 0 && inside[i - 1]) {
                    current.add(cutBoundary(pt, points[i - 1]))
                }
                current.add(pt)
            } else {
                if (i > 0 && !inside[i - 1]) {
                    current.add(cutBoundary(points[i - 1], pt))
                }
                if (current.size >= 2) segments.add(current)
                current = ArrayList()
            }
        }
        if (current.size >= 2) segments.add(current)
        return segments
    }

    private fun pointToSegmentDistSq(p: PageMarkPoint, a: PageMarkPoint, b: PageMarkPoint): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq < 1e-10f) {
            val ddx = p.x - a.x
            val ddy = p.y - a.y
            return ddx * ddx + ddy * ddy
        }
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val px = a.x + t * dx
        val py = a.y + t * dy
        val ddx = p.x - px
        val ddy = p.y - py
        return ddx * ddx + ddy * ddy
    }

    private fun pointsApproximatelyEqual(a: List<PageMarkPoint>, b: List<PageMarkPoint>): Boolean {
        if (a.size != b.size) return false
        for (i in a.indices) {
            if (abs(a[i].x - b[i].x) > 1e-5f || abs(a[i].y - b[i].y) > 1e-5f) return false
        }
        return true
    }

    // --- Selection Bounding Box & Translation (Lasso) ---

    fun boundingBoxOfMark(mark: PageMark): PageMarkRect? {
        mark.rect?.let { r ->
            val minX = min(r.x, r.x + r.width)
            val minY = min(r.y, r.y + r.height)
            return PageMarkRect(minX, minY, abs(r.width), abs(r.height))
        }
        if (mark.points.isEmpty()) return null
        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        for (p in mark.points) {
            if (p.x < minX) minX = p.x
            if (p.x > maxX) maxX = p.x
            if (p.y < minY) minY = p.y
            if (p.y > maxY) maxY = p.y
        }
        return PageMarkRect(minX, minY, (maxX - minX).coerceAtLeast(0.01f), (maxY - minY).coerceAtLeast(0.01f))
    }

    fun translateMark(mark: PageMark, dx: Float, dy: Float): PageMark {
        return mark.copy(
            points = mark.points.map { PageMarkPoint((it.x + dx).coerceIn(0f, 1f), (it.y + dy).coerceIn(0f, 1f)) },
            rect = mark.rect?.let {
                it.copy(
                    x = (it.x + dx).coerceIn(-0.1f, 0.98f),
                    y = (it.y + dy).coerceIn(-0.1f, 0.98f),
                )
            },
        )
    }

    // --- Markdown Checklists & Study Guide Export ---

    sealed class ParsedNoteLine {
        data class Checklist(val index: Int, val label: String, val checked: Boolean) : ParsedNoteLine()
        data class Text(val index: Int, val text: String) : ParsedNoteLine()
    }

    private val checklistRegex = Regex("""^\s*(?:-\s*)?\[([xX\s])]\s*(.*)$""")

    fun parseNoteLines(rawText: String): List<ParsedNoteLine> {
        if (rawText.isBlank()) return emptyList()
        return rawText.lines().mapIndexed { idx, line ->
            val match = checklistRegex.matchEntire(line)
            if (match != null) {
                val checked = match.groupValues[1].equals("x", ignoreCase = true)
                val label = match.groupValues[2]
                ParsedNoteLine.Checklist(idx, label, checked)
            } else {
                ParsedNoteLine.Text(idx, line)
            }
        }
    }

    fun toggleChecklistLine(rawText: String, lineIndex: Int): String {
        val lines = rawText.lines().toMutableList()
        if (lineIndex !in lines.indices) return rawText
        val line = lines[lineIndex]
        val match = checklistRegex.matchEntire(line) ?: return rawText
        val wasChecked = match.groupValues[1].equals("x", ignoreCase = true)
        val label = match.groupValues[2]
        lines[lineIndex] = if (wasChecked) "- [ ] $label" else "- [x] $label"
        return lines.joinToString("\n")
    }

    fun buildNotebookMarkdown(
        bookTitle: String,
        bookAuthor: String,
        marks: List<PageMark>,
    ): String = buildString {
        appendLine("# $bookTitle")
        if (bookAuthor.isNotBlank()) appendLine("_${bookAuthor}_")
        appendLine()
        val grouped = marks
            .filter { !it.text.isNullOrBlank() || it.kind == PageMarkKind.INK || it.kind == PageMarkKind.SHAPE }
            .groupBy { it.pageIndex }
            .toSortedMap()
        if (grouped.isEmpty()) {
            appendLine("No notes or sketches yet.")
        } else {
            for ((pageIdx, pageMarks) in grouped) {
                appendLine("## Page ${pageIdx + 1}")
                val textNotes = pageMarks.filter { !it.text.isNullOrBlank() }
                for (n in textNotes) {
                    val badge = if (n.keyCard) "**[KEY]** " else ""
                    appendLine("- $badge${n.text?.trim()}")
                }
                val inkCount = pageMarks.count { it.kind == PageMarkKind.INK }
                val shapeCount = pageMarks.count { it.kind == PageMarkKind.SHAPE }
                if (inkCount > 0 || shapeCount > 0) {
                    appendLine("- _Sketches: $inkCount strokes, $shapeCount shapes_")
                }
                appendLine()
            }
        }
    }

    // --- Color Space Helpers (HSV <-> ARGB) ---

    fun argbToHsv(argb: Long): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb.toInt(), hsv)
        return hsv
    }

    fun hsvToArgb(h: Float, s: Float, v: Float, alpha: Float = 1f): Long {
        val intColor = android.graphics.Color.HSVToColor(
            (alpha.coerceIn(0f, 1f) * 255f).roundToInt(),
            floatArrayOf(h.coerceIn(0f, 360f), s.coerceIn(0f, 1f), v.coerceIn(0f, 1f)),
        )
        return intColor.toLong() and 0xFFFFFFFFL
    }

    private val HEX_UPPER = "0123456789ABCDEF".toCharArray()

    fun argbToHex(argb: Long): String {
        val rgb = argb.toInt() and 0xFFFFFF
        return String(
            charArrayOf(
                '#',
                HEX_UPPER[(rgb ushr 20) and 0xF],
                HEX_UPPER[(rgb ushr 16) and 0xF],
                HEX_UPPER[(rgb ushr 12) and 0xF],
                HEX_UPPER[(rgb ushr 8) and 0xF],
                HEX_UPPER[(rgb ushr 4) and 0xF],
                HEX_UPPER[rgb and 0xF],
            )
        )
    }
}
