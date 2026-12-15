package com.example.openshelf.ui.reader

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfOutlineEntry
import com.example.openshelf.model.PdfSearchHit
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke

/**
 * Production PDF Directory Sheet:
 * Tab 0: PDF Table of Contents / Outlines (`/Outlines`)
 * Tab 1: Bookmarks & Annotated Pages Directory
 * Tab 2: Page Jump Number Input & Visual Grid
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderDirectorySheet(
    totalPages: Int,
    currentPage: Int,
    outlines: List<PdfOutlineEntry>,
    bookmarkedPages: Set<Int>,
    marks: List<PageMark>,
    lang: AppLang,
    useBnDigits: Boolean,
    onJumpToPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by remember { mutableIntStateOf(if (outlines.isNotEmpty()) 0 else 2) }
    var pageInput by remember { mutableStateOf((currentPage + 1).toString()) }

    val annotatedPages = remember(marks) {
        marks.groupBy { it.pageIndex }.toSortedMap()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = glass.sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "বইয়ের সূচী ও পাতা নেভিগেশন" else "Contents & Navigation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    if (isBn) "সূচী (${outlines.size})" else "Contents (${outlines.size})",
                    if (isBn) "বুকমার্ক ও দাগ" else "Marks (${bookmarkedPages.size + annotatedPages.size})",
                    if (isBn) "পাতা গ্রিড" else "Page Grid",
                ).forEachIndexed { idx, label ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("directory_tab_$idx"),
                    )
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { BoooqdMotion.fadeThrough() },
                label = "directory_tab_content",
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { tab ->
                when (tab) {
                0 -> {
                    if (outlines.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isBn) "এই পিডিএফ-এ কোনো এমবেডেড সূচীপত্র নেই।" else "No embedded table of contents in this PDF.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(outlines) { entry ->
                                BoooqdGlassSurface(
                                    onClick = {
                                        onJumpToPage(entry.pageIndex)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tone = if (entry.pageIndex == currentPage) BoooqdGlassTone.PILL else BoooqdGlassTone.SUBTLE,
                                    borderColor = if (entry.pageIndex == currentPage) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else glass.border,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = (12 + entry.level.coerceAtMost(3) * 14).dp,
                                            end = 12.dp,
                                            top = 10.dp,
                                            bottom = 10.dp,
                                        ),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = entry.title,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                                        )
                                        Text(
                                            text = Formatters.digits("${entry.pageIndex + 1}", useBnDigits),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    val combinedPages = (bookmarkedPages + annotatedPages.keys).sorted()
                    if (combinedPages.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (isBn) "এখনো কোনো বুকমার্ক বা দাগ দেওয়া হয়নি।" else "No bookmarked or annotated pages yet.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(combinedPages, key = { it }) { pageIdx ->
                                val isBm = bookmarkedPages.contains(pageIdx)
                                val pageMarks = annotatedPages[pageIdx].orEmpty()
                                BoooqdGlassSurface(
                                    onClick = {
                                        onJumpToPage(pageIdx)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tone = BoooqdGlassTone.SUBTLE,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (isBm) {
                                                Icon(Icons.Filled.Bookmark, null, tint = Color(0xFF10B981), modifier = Modifier.size(18.dp))
                                            }
                                            if (pageMarks.isNotEmpty()) {
                                                Icon(Icons.Outlined.Edit, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(18.dp))
                                            }
                                            Text(
                                                text = if (isBn) "পাতা ${Formatters.digits("${pageIdx + 1}", useBnDigits)}" else "Page ${pageIdx + 1}",
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                        val firstNote = pageMarks.firstOrNull { !it.text.isNullOrBlank() }?.text
                                        Text(
                                            text = firstNote ?: if (pageMarks.isNotEmpty()) "${pageMarks.size} marks" else "Bookmark",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { pageInput = it.filter { ch -> ch.isDigit() } },
                            label = { Text(if (isBn) "পাতা নম্বর (১–$totalPages)" else "Page (1–$totalPages)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("jump_page_input"),
                        )
                        Button(
                            onClick = {
                                val target = (pageInput.toIntOrNull() ?: (currentPage + 1)) - 1
                                onJumpToPage(target.coerceIn(0, (totalPages - 1).coerceAtLeast(0)))
                                onDismiss()
                            },
                            modifier = Modifier.height(52.dp).testTag("jump_page_go_button"),
                        ) {
                            Text(if (isBn) "যান" else "Go")
                        }
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 64.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(bottom = 16.dp),
                    ) {
                        items(totalPages, key = { it }) { pageIdx ->
                            val selected = pageIdx == currentPage
                            val isBm = bookmarkedPages.contains(pageIdx)
                            Surface(
                                onClick = {
                                    onJumpToPage(pageIdx)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else glass.pillBg,
                                border = if (isBm && !selected) BorderStroke(1.5.dp, Color(0xFF10B981)) else if (!selected) boooqdGlassStroke(width = 0.75.dp) else null,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = Formatters.digits("${pageIdx + 1}", useBnDigits),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    )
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

/**
 * In-Document Text Search Dialog (Android 15+ native `PdfRenderer.Page.searchText` + API 24-34 stream search).
 */
@Composable
fun ReaderSearchDialog(
    query: String,
    isSearching: Boolean,
    hits: List<PdfSearchHit>,
    lang: AppLang,
    useBnDigits: Boolean,
    onQueryChange: (String) -> Unit,
    onRunSearch: () -> Unit,
    onSelectHitPage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
        title = { Text(if (isBn) "বইয়ের ভেতর খুঁজুন" else "Search Inside PDF") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().height(340.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = onQueryChange,
                        placeholder = { Text(if (isBn) "শব্দ বা বাক্যাংশ…" else "Word or phrase…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f).testTag("reader_search_input"),
                    )
                    Button(
                        onClick = onRunSearch,
                        enabled = query.isNotBlank() && !isSearching,
                        modifier = Modifier.height(52.dp).testTag("reader_search_submit"),
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                }

                when {
                    isSearching -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(strokeCap = StrokeCap.Round)
                        }
                    }
                    hits.isEmpty() -> {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = if (query.isBlank()) {
                                    if (isBn) "যেকোনো শব্দ লিখে সার্চ করুন" else "Enter text and tap search"
                                } else {
                                    if (isBn) "কোনো ফলাফল পাওয়া যায়নি (স্ক্যানকৃত ছবি-ভিত্তিক পিডিএফ হতে পারে)।" else "No text matches found."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    else -> {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(hits) { hit ->
                                BoooqdGlassSurface(
                                    onClick = {
                                        onSelectHitPage(hit.pageIndex)
                                        onDismiss()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    tone = BoooqdGlassTone.SUBTLE,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = if (isBn) "পাতা ${Formatters.digits("${hit.pageIndex + 1}", useBnDigits)}" else "Page ${hit.pageIndex + 1}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(
                                                text = "${hit.matchCount}×",
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                        if (hit.snippet.isNotBlank()) {
                                            Text(
                                                text = hit.snippet,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বন্ধ" else "Close")
            }
        },
    )
}

/**
 * Reader Display & Viewing Mode Settings Sheet:
 * 4 Themes (Paper/Sepia/Slate/Night), Invert Dark, View Mode (Continuous/Single/Spread),
 * Fit Mode (Fit-Width/Fit-Page), Page Rotation, Keep-Screen-On.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderViewSettingsSheet(
    readerTheme: ReaderTheme,
    viewMode: PdfViewMode,
    fitMode: PdfFitMode,
    invertDark: Boolean,
    keepScreenOn: Boolean,
    rotationDeg: Int,
    lang: AppLang,
    onChangeTheme: (ReaderTheme) -> Unit,
    onChangeViewMode: (PdfViewMode) -> Unit,
    onChangeFitMode: (PdfFitMode) -> Unit,
    onToggleInvertDark: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onRotateCw: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (isBn) "রিডার ডিসপ্লে ও ভিউ সেটিংস" else "Reader View & Display",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )

            // 4 Paper Themes
            Text(
                text = if (isBn) "রিডিং থিম" else "Page Theme",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val themeSpecs = listOf(
                    Triple(ReaderTheme.PAPER, if (isBn) "পেপার" else "Paper", Color(0xFFFFFFFF)),
                    Triple(ReaderTheme.SEPIA, if (isBn) "সেপিয়া" else "Sepia", Color(0xFFF6E8CF)),
                    Triple(ReaderTheme.SLATE, if (isBn) "স্লেট" else "Slate", Color(0xFF334155)),
                    Triple(ReaderTheme.DARK, if (isBn) "নাইট" else "Night", Color(0xFF090D16)),
                )
                themeSpecs.forEach { (th, label, swatch) ->
                    val selected = readerTheme == th
                    Surface(
                        onClick = { onChangeTheme(th) },
                        shape = RoundedCornerShape(14.dp),
                        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else boooqdGlassStroke(),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else glass.cardSubtleBg,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reader_theme_${th.name.lowercase()}"),
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(vertical = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // View Mode
            Text(
                text = if (isBn) "পেজ লেআউট" else "Layout Mode",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    PdfViewMode.CONTINUOUS to (if (isBn) "ধারাবাহিক" else "Scroll"),
                    PdfViewMode.SINGLE to (if (isBn) "এক পাতা" else "Single"),
                    PdfViewMode.SPREAD to (if (isBn) "২-পাতা" else "2-Page"),
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { onChangeViewMode(mode) },
                        label = { Text(label) },
                        modifier = Modifier.weight(1f).testTag("view_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            // Fit Mode + Rotate
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = fitMode == PdfFitMode.FIT_WIDTH,
                    onClick = { onChangeFitMode(PdfFitMode.FIT_WIDTH) },
                    label = { Text(if (isBn) "ফিট প্রস্থ" else "Fit Width") },
                    modifier = Modifier.weight(1f),
                )
                FilterChip(
                    selected = fitMode == PdfFitMode.FIT_PAGE,
                    onClick = { onChangeFitMode(PdfFitMode.FIT_PAGE) },
                    label = { Text(if (isBn) "ফিট পাতা" else "Fit Page") },
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = onRotateCw,
                    modifier = Modifier.height(40.dp).testTag("rotate_page_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.RotateRight, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${rotationDeg}°")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isBn) "পিডিএফ রঙ ইনভার্ট (ডার্ক)" else "Invert PDF Colors (Dark)")
                com.example.openshelf.ui.components.AnimatedStretchSwitch(
                    checked = invertDark,
                    onCheckedChange = onToggleInvertDark,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isBn) "পড়ার সময় স্ক্রিন চালু রাখুন" else "Keep Screen On While Reading")
                com.example.openshelf.ui.components.AnimatedStretchSwitch(
                    checked = keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                )
            }
        }
    }
}

/**
 * Signature Pad Dialog for stamping handwritten signatures onto the current PDF page.
 */
@Composable
fun PdfSignaturePadDialog(
    inkColor: Color,
    lang: AppLang,
    onConfirm: (List<PageMarkPoint>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val strokes = remember { mutableStateListOf<List<PageMarkPoint>>() }
    var currentPts by remember { mutableStateOf<List<PageMarkPoint>>(emptyList()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
        title = { Text(if (isBn) "স্বাক্ষর আঁকুন" else "Sign PDF Page") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "নিচের বক্সে স্বাক্ষর আঁকুন:" else "Draw your signature below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFAFAFA))
                        .border(1.5.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    val nx = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    currentPts = listOf(PageMarkPoint(nx, ny))
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val nx = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    val ny = (change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                                    currentPts = currentPts + PageMarkPoint(nx, ny)
                                },
                                onDragEnd = {
                                    if (currentPts.size >= 2) strokes.add(currentPts)
                                    currentPts = emptyList()
                                },
                            )
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        (strokes + listOf(currentPts)).forEach { pts ->
                            if (pts.size >= 2) {
                                val p = Path().apply {
                                    moveTo(pts[0].x * size.width, pts[0].y * size.height)
                                    for (i in 1 until pts.size) lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                }
                                drawPath(
                                    path = p,
                                    color = inkColor,
                                    style = Stroke(width = 6f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val flat = strokes.firstOrNull().orEmpty()
                    if (flat.size >= 2) onConfirm(flat)
                    onDismiss()
                },
                enabled = strokes.isNotEmpty(),
            ) {
                Text(if (isBn) "পাতার ওপর বসান" else "Stamp Signature")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = { strokes.clear() }) { Text(if (isBn) "মুছুন" else "Clear") }
                TextButton(onClick = onDismiss) { Text(if (isBn) "বাতিল" else "Cancel") }
            }
        },
    )
}
