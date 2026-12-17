package com.example.openshelf.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.NotebookPaperStyle
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PdfMarkupTool

@Composable
fun NotebookCanvasSheet(
    pageIndex: Int,
    totalPdfPages: Int,
    pageMarks: List<PageMark>,
    paperStyle: NotebookPaperStyle,
    surfaceColors: PaperSurfaceColors,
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
    val density = LocalDensity.current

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

            Canvas(modifier = Modifier.fillMaxSize()) {
                AnnotationCanvasRenderer.drawPaperBackground(this, paperStyle, surfaceColors)
                AnnotationCanvasRenderer.drawMarks(
                    drawScope = this,
                    marks = pageMarks,
                )
            }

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
