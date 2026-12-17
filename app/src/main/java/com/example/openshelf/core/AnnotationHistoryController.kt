package com.example.openshelf.core

import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin state & undo/redo engine for PDF markup and Teacher Notebook annotations.
 * Keeps bounded undo/redo history and geometric segment-vs-stroke eraser splitting.
 */
class AnnotationHistoryController(
    private val maxHistorySteps: Int = 40,
) {
    private val undoStack = ArrayDeque<BookReaderAnnotations>()
    private val redoStack = ArrayDeque<BookReaderAnnotations>()

    private var lastEraseBatchMs: Long = 0L

    var current: BookReaderAnnotations = BookReaderAnnotations(bookId = "")
        private set

    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val canRedo: Boolean
        get() = redoStack.isNotEmpty()

    fun load(annotations: BookReaderAnnotations) {
        current = annotations
        undoStack.clear()
        redoStack.clear()
        lastEraseBatchMs = 0L
    }

    fun toggleBookmarkPage(pageIndex: Int): BookReaderAnnotations {
        val nextSet = current.bookmarkedPages.toMutableSet()
        if (!nextSet.add(pageIndex)) {
            nextSet.remove(pageIndex)
        }
        return pushChange(
            current.copy(
                bookmarkedPages = nextSet,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun addMark(mark: PageMark): BookReaderAnnotations {
        val normalized = if (mark.id.isBlank()) {
            mark.copy(id = java.util.UUID.randomUUID().toString())
        } else {
            mark
        }
        val nextMarks = current.marks + normalized
        return pushChange(
            current.copy(
                marks = nextMarks,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun updateMark(updated: PageMark): BookReaderAnnotations {
        val idx = current.marks.indexOfFirst { it.id == updated.id }
        if (idx < 0) return addMark(updated)
        val existing = current.marks[idx]
        if (existing == updated) return current
        val mutable = current.marks.toMutableList()
        mutable[idx] = updated
        return pushChange(
            current.copy(
                marks = mutable,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun deleteMark(markId: String): BookReaderAnnotations {
        if (current.marks.none { it.id == markId }) return current
        return pushChange(
            current.copy(
                marks = current.marks.filterNot { it.id == markId },
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun clearScopeMarks(pageIndex: Int, scope: String): BookReaderAnnotations {
        val hasTarget = current.marks.any { it.pageIndex == pageIndex && it.scope == scope }
        if (!hasTarget) return current
        return pushChange(
            current.copy(
                marks = current.marks.filterNot { it.pageIndex == pageIndex && it.scope == scope },
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun addExtraNotebookPage(): BookReaderAnnotations {
        return pushChange(
            current.copy(
                extraPages = (current.extraPages + 1).coerceAtMost(500),
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    fun eraseStep(
        pageIndex: Int,
        scope: String,
        prev: PageMarkPoint,
        curr: PageMarkPoint,
        radiusNorm: Float,
    ): Pair<BookReaderAnnotations, Boolean> {
        val r = radiusNorm.coerceIn(0.008f, 0.14f)
        var changed = false
        val out = ArrayList<PageMark>(current.marks.size)

        for (mark in current.marks) {
            if (mark.pageIndex != pageIndex || mark.scope != scope) {
                out.add(mark)
                continue
            }

            when (mark.kind) {
                PageMarkKind.INK, PageMarkKind.SIGNATURE -> {
                    val splits = splitStrokeByEraser(mark, prev, curr, r)
                    if (splits == null) {
                        out.add(mark)
                    } else {
                        changed = true
                        out.addAll(splits)
                    }
                }

                PageMarkKind.HIGHLIGHT_RECT,
                PageMarkKind.SHAPE,
                PageMarkKind.TEXT,
                PageMarkKind.STICKY,
                -> {
                    val hit = mark.rect?.let { rectIntersectsSegment(it, prev, curr, r) } == true
                    if (hit) {
                        changed = true
                    } else {
                        out.add(mark)
                    }
                }
            }
        }

        if (!changed) return current to false

        val now = System.currentTimeMillis()
        val isNewUndoStep = now - lastEraseBatchMs > 450L || undoStack.isEmpty()
        lastEraseBatchMs = now
        if (isNewUndoStep) {
            recordUndoSnapshot(current)
        }
        redoStack.clear()
        current = current.copy(
            marks = out,
            updatedAtMillis = now,
        )
        return current to true
    }

    fun undo(): BookReaderAnnotations? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current)
        current = undoStack.removeLast()
        return current
    }

    fun redo(): BookReaderAnnotations? {
        if (redoStack.isEmpty()) return null
        recordUndoSnapshot(current)
        current = redoStack.removeLast()
        return current
    }

    private fun pushChange(next: BookReaderAnnotations): BookReaderAnnotations {
        if (next == current) return current
        recordUndoSnapshot(current)
        redoStack.clear()
        current = next
        return current
    }

    private fun recordUndoSnapshot(snapshot: BookReaderAnnotations) {
        if (undoStack.size >= maxHistorySteps) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
    }

    private fun splitStrokeByEraser(
        mark: PageMark,
        p0: PageMarkPoint,
        p1: PageMarkPoint,
        radius: Float,
    ): List<PageMark>? {
        val pts = mark.points
        if (pts.isEmpty()) return emptyList()
        if (pts.size == 1) {
            return if (pointToSegmentDistance(pts[0], p0, p1) <= radius) emptyList() else null
        }

        var anyErased = false
        val segments = ArrayList<MutableList<PageMarkPoint>>()
        var active = ArrayList<PageMarkPoint>()

        for (i in pts.indices) {
            val pt = pts[i]
            val erasePt = pointToSegmentDistance(pt, p0, p1) <= radius
            val prevSegHit = if (!erasePt && i > 0) {
                segmentsIntersect(pts[i - 1], pt, p0, p1, radius)
            } else {
                false
            }

            if (erasePt || prevSegHit) {
                anyErased = true
                if (active.size >= 2) {
                    segments.add(active)
                }
                active = ArrayList()
                if (!erasePt) {
                    active.add(pt)
                }
            } else {
                active.add(pt)
            }
        }
        if (active.size >= 2) {
            segments.add(active)
        }

        if (!anyErased) return null
        if (segments.isEmpty()) return emptyList()
        if (segments.size == 1) {
            return listOf(mark.copy(points = segments[0]))
        }
        return segments.mapIndexed { idx, list ->
            mark.copy(
                id = if (idx == 0) mark.id else "${mark.id}_seg_$idx",
                points = list,
            )
        }
    }

    private fun rectIntersectsSegment(
        rect: PageMarkRect,
        p0: PageMarkPoint,
        p1: PageMarkPoint,
        pad: Float,
    ): Boolean {
        val left = min(rect.x, rect.x + rect.width) - pad
        val right = max(rect.x, rect.x + rect.width) + pad
        val top = min(rect.y, rect.y + rect.height) - pad
        val bottom = max(rect.y, rect.y + rect.height) + pad

        val steps = 4
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val x = p0.x + (p1.x - p0.x) * t
            val y = p0.y + (p1.y - p0.y) * t
            if (x in left..right && y in top..bottom) return true
        }
        return false
    }

    private fun segmentsIntersect(
        a0: PageMarkPoint,
        a1: PageMarkPoint,
        b0: PageMarkPoint,
        b1: PageMarkPoint,
        pad: Float,
    ): Boolean {
        val steps = 3
        for (i in 0..steps) {
            val t = i.toFloat() / steps.toFloat()
            val px = a0.x + (a1.x - a0.x) * t
            val py = a0.y + (a1.y - a0.y) * t
            if (pointToSegmentDistance(PageMarkPoint(px, py), b0, b1) <= pad) return true
        }
        return false
    }

    private fun pointToSegmentDistance(
        p: PageMarkPoint,
        a: PageMarkPoint,
        b: PageMarkPoint,
    ): Float {
        val dx = b.x - a.x
        val dy = b.y - a.y
        val lenSq = dx * dx + dy * dy
        if (lenSq <= 1e-9f) {
            return hypot(p.x - a.x, p.y - a.y)
        }
        val t = (((p.x - a.x) * dx + (p.y - a.y) * dy) / lenSq).coerceIn(0f, 1f)
        val projX = a.x + t * dx
        val projY = a.y + t * dy
        return hypot(abs(p.x - projX), abs(p.y - projY))
    }
}
