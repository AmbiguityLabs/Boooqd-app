package com.example.openshelf.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PdfMarkupTool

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
    val effectiveAspectRatio = if (rotationDeg % 180 == 0) (1f / 1.414f) else 1.414f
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
            .clickable { onTapPageSurface(0.5f, 0.5f) }
            .testTag("pdf_page_slot_$pageIndex"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pageSurfaceColor)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = if (isBn) "পাতা ${pageIndex + 1}" else "Page ${pageIndex + 1}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = placeholderTextColor,
                )
            }

            Canvas(modifier = Modifier.fillMaxSize()) {
                AnnotationCanvasRenderer.drawMarks(
                    drawScope = this,
                    marks = pageMarks,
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
