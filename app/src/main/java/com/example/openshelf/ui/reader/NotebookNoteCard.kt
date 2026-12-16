package com.example.openshelf.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DragIndicator
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkRect
import kotlin.math.roundToInt

/**
 * Interactive Draggable & Inline-Editable Note / Formula / Checklist Card rendered over
 * the Notebook Canvas or PDF Sheet. Supports:
 * - Drag repositioning with normalized (`0f..1f`) coordinates
 * - Clickable Markdown `- [ ]` / `- [x]` checkboxes
 * - Inline multi-line editing + Math Symbols insertion bar + Bold/Italic/KeyCard toggles
 * - Read Aloud (TTS) & Copy & Delete controls
 */
@Composable
fun NotebookNoteCard(
    mark: PageMark,
    containerWidthPx: Float,
    containerHeightPx: Float,
    fontScale: Float,
    isDarkSurface: Boolean,
    isEditing: Boolean,
    lang: AppLang,
    onStartEdit: () -> Unit,
    onStopEdit: () -> Unit,
    onUpdateMark: (PageMark) -> Unit,
    onDeleteMark: () -> Unit,
    onSpeakText: (String) -> Unit,
    onCopyText: (String) -> Unit,
    onDraftChanged: ((isDirty: Boolean, draftText: String) -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val rect = mark.rect ?: PageMarkRect(0.08f, 0.1f, 0.56f, 0.14f)
    val leftPx = (rect.x.coerceIn(0.01f, 0.85f) * containerWidthPx).roundToInt()
    val topPx = (rect.y.coerceIn(0.01f, 0.90f) * containerHeightPx).roundToInt()

    var draftText by remember(mark.id, isEditing) { mutableStateOf(mark.text.orEmpty()) }
    androidx.compose.runtime.LaunchedEffect(isEditing, draftText, mark.text) {
        if (isEditing) {
            onDraftChanged?.invoke(draftText.trim() != mark.text.orEmpty().trim(), draftText)
        }
    }
    val isSticky = mark.kind == PageMarkKind.STICKY

    val cardBg = if (isSticky) {
        val base = Color(mark.colorArgb)
        if (isDarkSurface) base.copy(alpha = 0.28f) else base.copy(alpha = 0.92f)
    } else {
        if (isDarkSurface) Color(0xFF1E293B).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.95f)
    }

    val textColor = if (isDarkSurface && !isSticky) {
        Color(0xFFF8FAFC)
    } else if (isSticky && isDarkSurface) {
        Color(0xFFF8FAFC)
    } else {
        Color(0xFF0F172A)
    }

    val parsedLines = remember(mark.text) { NotebookGeometry.parseNoteLines(mark.text.orEmpty()) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = cardBg,
        shadowElevation = if (isEditing || mark.keyCard) 6.dp else 2.dp,
        border = BorderStroke(
            width = if (isEditing || mark.keyCard) 1.5.dp else 1.dp,
            color = when {
                isEditing -> MaterialTheme.colorScheme.primary
                mark.keyCard -> Color(0xFFF59E0B)
                else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            },
        ),
        modifier = Modifier
            .offset { IntOffset(leftPx, topPx) }
            .widthIn(min = 160.dp, max = 280.dp)
            .testTag("note_card_${mark.id}"),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Card header: Drag handle + Key badge + quick action icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .pointerInput(mark.id, containerWidthPx, containerHeightPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                if (containerWidthPx > 1f && containerHeightPx > 1f) {
                                    val dx = dragAmount.x / containerWidthPx
                                    val dy = dragAmount.y / containerHeightPx
                                    val nextX = (rect.x + dx).coerceIn(0.01f, 0.85f)
                                    val nextY = (rect.y + dy).coerceIn(0.01f, 0.90f)
                                    onUpdateMark(mark.copy(rect = rect.copy(x = nextX, y = nextY)))
                                }
                            }
                        }
                        .padding(end = 6.dp),
                ) {
                    Icon(
                        Icons.Outlined.DragIndicator,
                        contentDescription = if (isBn) "নোট সরান" else "Drag note",
                        tint = textColor.copy(alpha = 0.55f),
                        modifier = Modifier.size(18.dp),
                    )
                    if (mark.keyCard) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Key Note",
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { onSpeakText(mark.text.orEmpty()) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.VolumeUp,
                            contentDescription = if (isBn) "শুনুন" else "Read aloud",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = { onCopyText(mark.text.orEmpty()) },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.ContentCopy,
                            contentDescription = if (isBn) "কপি" else "Copy",
                            tint = textColor.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp),
                        )
                    }
                    IconButton(
                        onClick = {
                            if (isEditing) {
                                val trimmed = draftText.trim()
                                onUpdateMark(mark.copy(text = trimmed))
                                onDraftChanged?.invoke(false, trimmed)
                                onStopEdit()
                            } else {
                                onStartEdit()
                            }
                        },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            if (isEditing) Icons.Filled.Check else Icons.Outlined.Edit,
                            contentDescription = if (isEditing) "Save" else "Edit",
                            tint = if (isEditing) MaterialTheme.colorScheme.primary else textColor.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    IconButton(
                        onClick = onDeleteMark,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = if (isBn) "মুছুন" else "Delete",
                            tint = Color(0xFFEF4444),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontSize = (mark.fontSizeSp * fontScale).sp,
                        fontWeight = if (mark.bold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (mark.italic) FontStyle.Italic else FontStyle.Normal,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 6,
                )

                // Formatting + Math Symbols strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = { onUpdateMark(mark.copy(bold = !mark.bold)) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (mark.bold) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    ) {
                        Icon(
                            Icons.Outlined.FormatBold,
                            contentDescription = "Bold",
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp),
                        )
                    }
                    Surface(
                        onClick = { onUpdateMark(mark.copy(italic = !mark.italic)) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (mark.italic) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    ) {
                        Icon(
                            Icons.Outlined.FormatItalic,
                            contentDescription = "Italic",
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp),
                        )
                    }
                    Surface(
                        onClick = { onUpdateMark(mark.copy(keyCard = !mark.keyCard)) },
                        shape = RoundedCornerShape(6.dp),
                        color = if (mark.keyCard) Color(0xFFFEF3C7) else Color.Transparent,
                    ) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = "Key Note",
                            tint = Color(0xFFD97706),
                            modifier = Modifier
                                .padding(4.dp)
                                .size(18.dp),
                        )
                    }
                    NotebookGeometry.MATH_SYMBOLS.take(12).forEach { sym ->
                        Surface(
                            onClick = { draftText += sym },
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = sym,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onStartEdit() },
                ) {
                    if (parsedLines.isEmpty()) {
                        Text(
                            text = if (isBn) "লিখতে ট্যাপ করুন..." else "Tap to type...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = (mark.fontSizeSp * fontScale).sp,
                            ),
                            color = textColor.copy(alpha = 0.5f),
                        )
                    } else {
                        parsedLines.forEach { line ->
                            when (line) {
                                is NotebookGeometry.ParsedNoteLine.Checklist -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val toggled = NotebookGeometry.toggleChecklistLine(
                                                    mark.text.orEmpty(),
                                                    line.index,
                                                )
                                                onUpdateMark(mark.copy(text = toggled))
                                            }
                                            .padding(vertical = 2.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (line.checked) Icons.Filled.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                                            contentDescription = null,
                                            tint = if (line.checked) MaterialTheme.colorScheme.primary else textColor.copy(alpha = 0.65f),
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = line.label,
                                            color = if (line.checked) textColor.copy(alpha = 0.55f) else textColor,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (mark.fontSizeSp * fontScale).sp,
                                                fontWeight = if (mark.bold) FontWeight.Bold else FontWeight.Normal,
                                                fontStyle = if (mark.italic) FontStyle.Italic else FontStyle.Normal,
                                            ),
                                        )
                                    }
                                }
                                is NotebookGeometry.ParsedNoteLine.Text -> {
                                    if (line.text.isNotEmpty()) {
                                        Text(
                                            text = line.text,
                                            color = textColor,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontSize = (mark.fontSizeSp * fontScale).sp,
                                                fontWeight = if (mark.bold) FontWeight.Bold else FontWeight.Normal,
                                                fontStyle = if (mark.italic) FontStyle.Italic else FontStyle.Normal,
                                            ),
                                        )
                                    } else {
                                        Spacer(Modifier.size(4.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
