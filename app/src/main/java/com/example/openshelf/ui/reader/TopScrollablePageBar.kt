package com.example.openshelf.ui.reader

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import kotlin.math.roundToInt

/**
 * Top Scrollable Page Scrubber & Virtualized Page Chip Bar inspired by BookvoidBd `TopScrollablePageBar`:
 * - Draggable timeline track displaying bookmark & annotation indicator ticks
 * - Smoothly auto-centered `LazyRow` of clickable page chips supporting 1..10,000+ pages
 * - Current page percentage + instant Bookmark toggle + Contents/Grid modal trigger
 */
@Composable
fun TopScrollablePageBar(
    currentPage: Int, // 0-based
    totalPages: Int,
    bookmarkedPages: Set<Int>,
    annotatedPages: Set<Int>,
    lang: AppLang,
    useBnDigits: Boolean,
    isDarkUi: Boolean,
    onJumpToPage: (Int) -> Unit,
    onToggleBookmark: (Int) -> Unit,
    onOpenDirectory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (totalPages <= 0) return
    val isBn = lang == AppLang.BN
    val chipListState = rememberLazyListState()

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }

    val activeFraction = if (isScrubbing) {
        scrubFraction
    } else if (totalPages > 1) {
        currentPage.toFloat() / (totalPages - 1).toFloat()
    } else 0f

    val previewPage = if (isScrubbing) {
        (scrubFraction * (totalPages - 1).coerceAtLeast(0)).roundToInt().coerceIn(0, totalPages - 1)
    } else {
        currentPage.coerceIn(0, totalPages - 1)
    }

    LaunchedEffect(currentPage, totalPages) {
        if (!isScrubbing && totalPages > 0) {
            val idx = currentPage.coerceIn(0, totalPages - 1)
            chipListState.animateScrollToItem((idx - 2).coerceAtLeast(0))
        }
    }

    val glass = LocalBoooqdGlass.current
    val panelColor = when {
        isDarkUi -> Color(0xFF0F172A).copy(alpha = 0.93f)
        else -> Color(0xFFF8FAFC).copy(alpha = 0.94f)
    }
    val contentColor = if (isDarkUi) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val subColor = if (isDarkUi) Color(0xFF94A3B8) else Color(0xFF64748B)
    val panelBorder = if (isDarkUi) Color(0x2BFFFFFF) else Color(0x1D09090B)
    val panelTopHighlight = if (isDarkUi) Color(0x4DFFFFFF) else Color(0xF0FFFFFF)
    val primaryColor = MaterialTheme.colorScheme.primary

    Surface(
        color = panelColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        border = boooqdGlassStroke(borderColor = panelBorder, topHighlightColor = panelTopHighlight, width = 1.dp),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("top_scrollable_page_bar"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Track Scrubber Row + Bookmark + Page Grid button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    onClick = onOpenDirectory,
                    shape = RoundedCornerShape(99.dp),
                    color = primaryColor.copy(alpha = 0.14f),
                    border = boooqdGlassStroke(borderColor = primaryColor.copy(alpha = 0.25f), topHighlightColor = panelTopHighlight, width = 0.75.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_directory_chip"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            Icons.Outlined.GridView,
                            contentDescription = if (isBn) "সূচী ও পাতা" else "Contents & Pages",
                            tint = primaryColor,
                            modifier = Modifier.size(15.dp),
                        )
                        val pct = (((previewPage + 1).toFloat() / totalPages.toFloat()) * 100f).roundToInt()
                        RollingNumberText(
                            text = Formatters.digits("${previewPage + 1}/$totalPages ($pct%)", useBnDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = primaryColor,
                        )
                    }
                }

                // Scrubber Timeline with Bookmark & Annotation tick markers
                val annotationFractions = remember(annotatedPages, totalPages) {
                    if (totalPages <= 1 || annotatedPages.isEmpty()) {
                        FloatArray(0)
                    } else {
                        val denom = (totalPages - 1).toFloat()
                        val valid = ArrayList<Float>(annotatedPages.size.coerceAtMost(40))
                        for (p in annotatedPages) {
                            if (p in 0 until totalPages) {
                                valid.add(p / denom)
                                if (valid.size >= 40) break
                            }
                        }
                        valid.toFloatArray()
                    }
                }
                val bookmarkFractions = remember(bookmarkedPages, totalPages) {
                    if (totalPages <= 1 || bookmarkedPages.isEmpty()) {
                        FloatArray(0)
                    } else {
                        val denom = (totalPages - 1).toFloat()
                        val valid = ArrayList<Float>(bookmarkedPages.size.coerceAtMost(40))
                        for (p in bookmarkedPages) {
                            if (p in 0 until totalPages) {
                                valid.add(p / denom)
                                if (valid.size >= 40) break
                            }
                        }
                        valid.toFloatArray()
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .pointerInput(totalPages) {
                            detectTapGestures { pos ->
                                val frac = (pos.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val target = (frac * (totalPages - 1).coerceAtLeast(0)).roundToInt()
                                onJumpToPage(target.coerceIn(0, totalPages - 1))
                            }
                        }
                        .pointerInput(totalPages) {
                            detectHorizontalDragGestures(
                                onDragStart = { off ->
                                    isScrubbing = true
                                    scrubFraction = (off.x / size.width.toFloat()).coerceIn(0f, 1f)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                },
                                onDragEnd = {
                                    val target = (scrubFraction * (totalPages - 1).coerceAtLeast(0)).roundToInt()
                                    isScrubbing = false
                                    onJumpToPage(target.coerceIn(0, totalPages - 1))
                                },
                                onDragCancel = { isScrubbing = false },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cy = size.height / 2f
                        val trackH = 5.dp.toPx()
                        drawRoundRect(
                            color = subColor.copy(alpha = 0.22f),
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(size.width, trackH),
                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                        )
                        val fillW = size.width * activeFraction.coerceIn(0f, 1f)
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(0f, cy - trackH / 2f),
                            size = Size(fillW, trackH),
                            cornerRadius = CornerRadius(trackH / 2f, trackH / 2f),
                        )

                        if (annotationFractions.isNotEmpty()) {
                            val r = 2.6.dp.toPx()
                            val y = cy + 7.dp.toPx()
                            for (i in 0 until annotationFractions.size) {
                                drawCircle(
                                    color = Color(0xFFF59E0B),
                                    radius = r,
                                    center = Offset(annotationFractions[i] * size.width, y),
                                )
                            }
                        }
                        if (bookmarkFractions.isNotEmpty()) {
                            val r = 3.dp.toPx()
                            val y = cy - 7.dp.toPx()
                            for (i in 0 until bookmarkFractions.size) {
                                drawCircle(
                                    color = Color(0xFF10B981),
                                    radius = r,
                                    center = Offset(bookmarkFractions[i] * size.width, y),
                                )
                            }
                        }

                        drawCircle(
                            color = Color.White,
                            radius = 7.5.dp.toPx(),
                            center = Offset(fillW.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), cy),
                        )
                        drawCircle(
                            color = primaryColor,
                            radius = 5.5.dp.toPx(),
                            center = Offset(fillW.coerceIn(6.dp.toPx(), size.width - 6.dp.toPx()), cy),
                        )
                    }
                }

                val isBookmarked = bookmarkedPages.contains(currentPage)
                IconButton(
                    onClick = { onToggleBookmark(currentPage) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("reader_bookmark_page_button"),
                ) {
                    BoooqdIconSwap(
                        icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isBn) "পাতা বুকমার্ক" else "Bookmark page",
                        tint = if (isBookmarked) Color(0xFF10B981) else subColor,
                        size = 20.dp,
                    )
                }
            }

            // Virtualized Quick-Jump Page Number Chips
            LazyRow(
                state = chipListState,
                contentPadding = PaddingValues(horizontal = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                items(totalPages, key = { it }) { idx ->
                    val selected = idx == currentPage
                    val hasBookmark = bookmarkedPages.contains(idx)
                    val hasMark = annotatedPages.contains(idx)
                    Surface(
                        onClick = { onJumpToPage(idx) },
                        shape = RoundedCornerShape(9.dp),
                        color = when {
                            selected -> primaryColor
                            hasBookmark -> Color(0xFF10B981).copy(alpha = 0.16f)
                            hasMark -> Color(0xFFF59E0B).copy(alpha = 0.14f)
                            else -> subColor.copy(alpha = 0.1f)
                        },
                        modifier = Modifier.testTag("page_chip_$idx"),
                    ) {
                        Text(
                            text = Formatters.digits((idx + 1).toString(), useBnDigits),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected || hasBookmark) FontWeight.Bold else FontWeight.Medium,
                            color = when {
                                selected -> Color.White
                                hasBookmark -> Color(0xFF059669)
                                else -> contentColor
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}
