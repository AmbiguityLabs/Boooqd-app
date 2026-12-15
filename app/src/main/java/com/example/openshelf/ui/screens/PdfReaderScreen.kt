package com.example.openshelf.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.PageNote
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.viewmodel.ActiveReaderSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private data class InkStroke(
    val points: List<Offset>, // Normalized 0f..1f coordinates relative to page width & height
    val color: Color,
    val widthRatio: Float,    // Stroke width relative to page width
    val isHighlighter: Boolean,
)

private val INK_COLORS = listOf(
    Color(0xFF18181B), // Obsidian Ink
    Color(0xFFDC2626), // Crimson
    Color(0xFF2563EB), // Cobalt
    Color(0xFF0F766E), // Evergreen
    Color(0xFFF59E0B), // Amber Highlighter
    Color(0xFF7C3AED), // Plum
)

/**
 * Native Android PDF Reader Screen powered by `PdfPageCacheEngine` (`RGB_565` LRU + predictive prefetch).
 * Features Paper / Sepia / Night OLED reading themes, zoom controls, scrollable page scrubber,
 * Reader Notebook notes, freehand Pen & Highlighter ink annotations, Signature Pad stamp,
 * and Export Annotated Page PNG via FileProvider.
 */
@Composable
fun PdfReaderScreen(
    session: ActiveReaderSession,
    readerTheme: ReaderTheme,
    notesForBook: List<PageNote>,
    lang: AppLang,
    useBnDigits: Boolean,
    onChangeReaderTheme: (ReaderTheme) -> Unit,
    onPageChanged: (Book, Int, Int) -> Unit,
    onAddNote: (Int, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    var pageCount by remember(session.localPdfFile) { mutableIntStateOf(0) }
    var openError by remember(session.localPdfFile) { mutableStateOf<String?>(null) }
    var rendererHolder by remember(session.localPdfFile) { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }
    var cacheEngine by remember(session.localPdfFile) { mutableStateOf<PdfPageCacheEngine?>(null) }
    var showChrome by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var showNotebookDialog by remember { mutableStateOf(false) }
    var showJumpPageDialog by remember { mutableStateOf(false) }

    // Ink & Signature annotation state (per page index)
    var isAnnotating by remember { mutableStateOf(false) }
    var isHighlighter by remember { mutableStateOf(false) }
    var selectedInkColor by remember { mutableStateOf(INK_COLORS[1]) }
    var strokeThicknessLevel by remember { mutableIntStateOf(1) } // 0 = thin, 1 = med, 2 = bold
    var showSignatureDialog by remember { mutableStateOf(false) }
    val pageStrokes = remember(session.book.id) { mutableStateMapOf<Int, List<InkStroke>>() }

    DisposableEffect(session.localPdfFile) {
        try {
            val probe = BoooqdNativeCore.probePdfFile(session.localPdfFile)
            if (!probe.isValidHeader) {
                openError = if (isBn) "ফাইলটি সঠিক PDF ফরম্যাটে নেই বা ক্ষতিগ্রস্ত।" else "Invalid or corrupted PDF file header."
            } else if (probe.isEncrypted) {
                openError = if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF ফাইল সাপোর্টেড নয়।" else "Password-protected PDF files are not supported."
            } else {
                val pfd = ParcelFileDescriptor.open(session.localPdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(pfd)
                rendererHolder = pfd to renderer
                cacheEngine = PdfPageCacheEngine(
                    docKey = session.book.id,
                    renderer = renderer,
                    targetWidthPx = 960,
                )
                pageCount = renderer.pageCount
                openError = null
            }
        } catch (e: Exception) {
            openError = e.message ?: "Failed to open PDF document"
        }
        onDispose {
            cacheEngine?.clear()
            cacheEngine = null
            rendererHolder?.let { (pfd, r) ->
                runCatching { r.close() }
                runCatching { pfd.close() }
            }
            rendererHolder = null
        }
    }

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = session.initialPage.coerceAtLeast(0))
    val currentPage by remember {
        derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) }
    }

    LaunchedEffect(currentPage, pageCount, cacheEngine) {
        if (pageCount > 0) {
            onPageChanged(session.book, currentPage, pageCount)
            cacheEngine?.prefetchAround(this, currentPage, pageCount)
        }
    }

    val canvasBg = when (readerTheme) {
        ReaderTheme.PAPER -> Color(0xFFEAECEF)
        ReaderTheme.SEPIA -> Color(0xFFEDE0C8)
        ReaderTheme.DARK -> Color(0xFF000000)
    }

    val pageColorFilter: ColorFilter? = when (readerTheme) {
        ReaderTheme.PAPER -> null
        ReaderTheme.SEPIA -> ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    0.96f, 0f, 0f, 0f, 0f,
                    0f, 0.90f, 0f, 0f, 0f,
                    0f, 0f, 0.78f, 0f, 0f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
        ReaderTheme.DARK -> ColorFilter.colorMatrix(
            androidx.compose.ui.graphics.ColorMatrix(
                floatArrayOf(
                    -0.92f, 0f, 0f, 0f, 235f,
                    0f, -0.92f, 0f, 0f, 235f,
                    0f, 0f, -0.92f, 0f, 235f,
                    0f, 0f, 0f, 1f, 0f,
                )
            )
        )
    }

    val activeWidthRatio = when (strokeThicknessLevel) {
        0 -> if (isHighlighter) 0.022f else 0.0045f
        2 -> if (isHighlighter) 0.048f else 0.012f
        else -> if (isHighlighter) 0.034f else 0.0075f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .pointerInput(isAnnotating) {
                if (!isAnnotating) {
                    detectTapGestures(
                        onTap = { showChrome = !showChrome },
                        onDoubleTap = { zoomScale = if (zoomScale > 1.05f) 1f else 1.75f },
                    )
                }
            },
    ) {
        when {
            openError != null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(openError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = onClose) {
                        Text(if (isBn) "ফিরে যান" else "Go Back")
                    }
                }
            }
            pageCount == 0 -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
            else -> {
                val engine = cacheEngine
                LazyColumn(
                    state = listState,
                    userScrollEnabled = !isAnnotating,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                        },
                    contentPadding = PaddingValues(
                        top = if (isAnnotating) 136.dp else 72.dp,
                        bottom = 104.dp,
                        start = 8.dp,
                        end = 8.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(pageCount, key = { idx -> "pdf_page_$idx" }) { pageIdx ->
                        if (engine != null) {
                            PdfPageBitmapSlot(
                                engine = engine,
                                pageIndex = pageIdx,
                                colorFilter = pageColorFilter,
                                useBnDigits = useBnDigits,
                                strokes = pageStrokes[pageIdx].orEmpty(),
                                isAnnotating = isAnnotating,
                                inkColor = selectedInkColor,
                                inkWidthRatio = activeWidthRatio,
                                isHighlighter = isHighlighter,
                                onAddStroke = { stroke ->
                                    val prev = pageStrokes[pageIdx].orEmpty()
                                    pageStrokes[pageIdx] = prev + stroke
                                },
                            )
                        }
                    }
                }
            }
        }

        // Top Reader Bar + Optional Annotate Toolbar
        if (showChrome || isAnnotating) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onClose, modifier = Modifier.testTag("reader_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = pageCount > 1) { showJumpPageDialog = true },
                        ) {
                            Text(
                                text = session.book.title,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (pageCount > 0) {
                                Text(
                                    text = if (isBn) {
                                        "পৃষ্ঠা ${Formatters.digits("${currentPage + 1}", useBnDigits)} / ${Formatters.digits("$pageCount", useBnDigits)}"
                                    } else {
                                        "Page ${currentPage + 1} of $pageCount"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = { isAnnotating = !isAnnotating },
                            modifier = Modifier.testTag("reader_annotate_toggle"),
                        ) {
                            Icon(
                                Icons.Rounded.Draw,
                                contentDescription = if (isBn) "অ্যানোটেট" else "Annotate",
                                tint = if (isAnnotating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) },
                            modifier = Modifier.testTag("reader_zoom_out"),
                        ) {
                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                        }
                        IconButton(
                            onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(2.5f) },
                            modifier = Modifier.testTag("reader_zoom_in"),
                        ) {
                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                        }
                        IconButton(
                            onClick = {
                                val next = when (readerTheme) {
                                    ReaderTheme.PAPER -> ReaderTheme.SEPIA
                                    ReaderTheme.SEPIA -> ReaderTheme.DARK
                                    ReaderTheme.DARK -> ReaderTheme.PAPER
                                }
                                onChangeReaderTheme(next)
                            },
                            modifier = Modifier.testTag("reader_theme_toggle"),
                        ) {
                            Icon(Icons.Rounded.Contrast, contentDescription = "Toggle reading theme")
                        }
                        IconButton(
                            onClick = { showNotebookDialog = true },
                            modifier = Modifier.testTag("reader_notebook_button"),
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = "Reader notebook")
                        }
                    }
                }

                // Floating Apple-style Ink / Highlighter / Signature / Export Toolbar
                if (isAnnotating) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                        shadowElevation = 6.dp,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("reader_annotate_toolbar"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        onClick = { isHighlighter = false },
                                        shape = CircleShape,
                                        color = if (!isHighlighter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = null,
                                                tint = if (!isHighlighter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (isBn) "পেন" else "Pen",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (!isHighlighter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { isHighlighter = true },
                                        shape = CircleShape,
                                        color = if (isHighlighter) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Brush,
                                                contentDescription = null,
                                                tint = if (isHighlighter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                if (isBn) "হাইলাইট" else "Highlight",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isHighlighter) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { strokeThicknessLevel = (strokeThicknessLevel + 1) % 3 },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                    ) {
                                        Text(
                                            text = when (strokeThicknessLevel) {
                                                0 -> "S"
                                                2 -> "L"
                                                else -> "M"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showSignatureDialog = true },
                                        modifier = Modifier.testTag("reader_signature_button"),
                                    ) {
                                        Text(if (isBn) "স্বাক্ষর" else "Sign", style = MaterialTheme.typography.labelMedium)
                                    }
                                    IconButton(
                                        onClick = {
                                            val cur = pageStrokes[currentPage].orEmpty()
                                            if (cur.isNotEmpty()) {
                                                pageStrokes[currentPage] = cur.dropLast(1)
                                            }
                                        },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { pageStrokes.remove(currentPage) },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear page", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = {
                                            val eng = cacheEngine ?: return@IconButton
                                            scope.launch {
                                                exportAnnotatedPage(
                                                    context = context,
                                                    engine = eng,
                                                    pageIndex = currentPage,
                                                    strokes = pageStrokes[currentPage].orEmpty(),
                                                    isBn = isBn,
                                                )
                                            }
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("reader_export_page_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.IosShare,
                                            contentDescription = if (isBn) "পৃষ্ঠা এক্সপোর্ট" else "Export annotated page",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            // 6 Ink Colors Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                INK_COLORS.forEach { col ->
                                    val selected = selectedInkColor == col
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(col)
                                            .border(
                                                width = if (selected) 2.5.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.7f),
                                                shape = CircleShape,
                                            )
                                            .clickable { selectedInkColor = col },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom Scrollable Page Bar
        if (showChrome && pageCount > 1) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = Formatters.digits("${currentPage + 1}", useBnDigits),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    Slider(
                        value = currentPage.toFloat(),
                        onValueChange = { target ->
                            val idx = target.toInt().coerceIn(0, pageCount - 1)
                            scope.launch { listState.scrollToItem(idx) }
                        },
                        valueRange = 0f..(pageCount - 1).toFloat(),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp),
                    )
                    Text(
                        text = Formatters.digits("$pageCount", useBnDigits),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }

    // Signature Pad Modal
    if (showSignatureDialog) {
        SignaturePadDialog(
            lang = lang,
            inkColor = selectedInkColor,
            onStampSignature = { sigStrokes ->
                // Stamp signature into bottom-right quadrant of current page (x: 0.52..0.92, y: 0.78..0.92)
                val mapped = sigStrokes.map { rawPts ->
                    val placed = rawPts.map { p ->
                        Offset(
                            x = 0.52f + p.x * 0.40f,
                            y = 0.78f + p.y * 0.14f,
                        )
                    }
                    InkStroke(
                        points = placed,
                        color = selectedInkColor,
                        widthRatio = 0.0055f,
                        isHighlighter = false,
                    )
                }
                val prev = pageStrokes[currentPage].orEmpty()
                pageStrokes[currentPage] = prev + mapped
                showSignatureDialog = false
            },
            onDismiss = { showSignatureDialog = false },
        )
    }

    // Reader Notebook Sheet Dialog
    if (showNotebookDialog) {
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNotebookDialog = false },
            title = {
                Text(
                    if (isBn) "রিডার নোটবুক (পৃষ্ঠা ${Formatters.digits("${currentPage + 1}", useBnDigits)})"
                    else "Reader Notebook (Page ${currentPage + 1})",
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        placeholder = {
                            Text(if (isBn) "এই পৃষ্ঠার জন্য নোট লিখুন..." else "Add a note for this page...")
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (notesForBook.isNotEmpty()) {
                        LazyColumn(
                            modifier = Modifier.height(180.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(notesForBook, key = { it.id }) { n ->
                                Surface(
                                    onClick = {
                                        val idx = n.pageIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                                        scope.launch { listState.scrollToItem(idx) }
                                        showNotebookDialog = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (isBn) "পৃষ্ঠা ${Formatters.digits("${n.pageIndex + 1}", useBnDigits)}" else "Page ${n.pageIndex + 1}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Text(n.note, style = MaterialTheme.typography.bodySmall)
                                        }
                                        IconButton(onClick = { onDeleteNote(n.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete note", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (noteText.isNotBlank()) {
                            onAddNote(currentPage, noteText)
                            noteText = ""
                        }
                    },
                    enabled = noteText.isNotBlank(),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save Note")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotebookDialog = false }) {
                    Text(if (isBn) "বন্ধ করুন" else "Close")
                }
            },
        )
    }

    if (showJumpPageDialog && pageCount > 1) {
        var pageInput by remember { mutableStateOf("${currentPage + 1}") }
        AlertDialog(
            onDismissRequest = { showJumpPageDialog = false },
            title = { Text(if (isBn) "নির্দিষ্ট পৃষ্ঠায় যান" else "Jump to Page") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { input -> pageInput = input.filter { it.isDigit() } },
                    label = {
                        Text(
                            if (isBn) "পৃষ্ঠা নম্বর (১–${Formatters.digits("$pageCount", useBnDigits)})"
                            else "Page number (1–$pageCount)",
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: (currentPage + 1))
                            .coerceIn(1, pageCount) - 1
                        scope.launch { listState.scrollToItem(target) }
                        showJumpPageDialog = false
                    },
                ) {
                    Text(if (isBn) "যান" else "Go")
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpPageDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun PdfPageBitmapSlot(
    engine: PdfPageCacheEngine,
    pageIndex: Int,
    colorFilter: ColorFilter?,
    useBnDigits: Boolean,
    strokes: List<InkStroke>,
    isAnnotating: Boolean,
    inkColor: Color,
    inkWidthRatio: Float,
    isHighlighter: Boolean,
    onAddStroke: (InkStroke) -> Unit,
) {
    val cached = remember(engine, pageIndex) { engine.getCached(pageIndex) }
    val rendered by produceState<Bitmap?>(initialValue = cached, key1 = engine, key2 = pageIndex) {
        if (value == null) {
            value = engine.renderOrGetPage(pageIndex)
        }
    }

    val activePoints = remember { mutableStateListOf<Offset>() }

    Surface(
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 2.dp,
        color = Color.White,
        modifier = Modifier.fillMaxWidth(),
    ) {
        val bmp = rendered
        if (bmp != null) {
            val aspect = (bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.4f, 2f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect),
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1}",
                    contentScale = ContentScale.FillBounds,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize(),
                )

                // Vector Ink Overlay Canvas
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (isAnnotating) {
                                Modifier.pointerInput(inkColor, inkWidthRatio, isHighlighter) {
                                    detectDragGestures(
                                        onDragStart = { pos ->
                                            activePoints.clear()
                                            if (size.width > 0 && size.height > 0) {
                                                activePoints.add(
                                                    Offset(
                                                        (pos.x / size.width).coerceIn(0f, 1f),
                                                        (pos.y / size.height).coerceIn(0f, 1f),
                                                    )
                                                )
                                            }
                                        },
                                        onDrag = { change, _ ->
                                            change.consume()
                                            val pos = change.position
                                            if (size.width > 0 && size.height > 0) {
                                                activePoints.add(
                                                    Offset(
                                                        (pos.x / size.width).coerceIn(0f, 1f),
                                                        (pos.y / size.height).coerceIn(0f, 1f),
                                                    )
                                                )
                                            }
                                        },
                                        onDragEnd = {
                                            if (activePoints.size >= 2) {
                                                onAddStroke(
                                                    InkStroke(
                                                        points = activePoints.toList(),
                                                        color = inkColor,
                                                        widthRatio = inkWidthRatio,
                                                        isHighlighter = isHighlighter,
                                                    )
                                                )
                                            }
                                            activePoints.clear()
                                        },
                                        onDragCancel = { activePoints.clear() },
                                    )
                                }
                            } else Modifier
                        ),
                ) {
                    fun drawNormStroke(pts: List<Offset>, col: Color, wRatio: Float, highlight: Boolean) {
                        if (pts.size < 2) return
                        val path = Path().apply {
                            moveTo(pts[0].x * size.width, pts[0].y * size.height)
                            for (i in 1 until pts.size) {
                                lineTo(pts[i].x * size.width, pts[i].y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = if (highlight) col.copy(alpha = 0.34f) else col,
                            style = Stroke(
                                width = (wRatio * size.width).coerceAtLeast(2f),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    strokes.forEach { s ->
                        drawNormStroke(s.points, s.color, s.widthRatio, s.isHighlighter)
                    }
                    if (activePoints.size >= 2) {
                        drawNormStroke(activePoints, inkColor, inkWidthRatio, isHighlighter)
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.71f),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = Formatters.digits("${pageIndex + 1}", useBnDigits),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.Gray,
                    )
                }
            }
        }
    }
}

@Composable
private fun SignaturePadDialog(
    lang: AppLang,
    inkColor: Color,
    onStampSignature: (List<List<Offset>>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val completedStrokes = remember { mutableStateListOf<List<Offset>>() }
    val currentStroke = remember { mutableStateListOf<Offset>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isBn) "ডিজিটাল স্বাক্ষর" else "Signature Pad") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "নিচে স্বাক্ষর আঁকুন এবং বর্তমান পৃষ্ঠায় স্ট্যাম্প করুন।" else "Draw your signature below to stamp onto the current page.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { pos ->
                                        currentStroke.clear()
                                        currentStroke.add(
                                            Offset(
                                                (pos.x / size.width).coerceIn(0f, 1f),
                                                (pos.y / size.height).coerceIn(0f, 1f),
                                            )
                                        )
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        val pos = change.position
                                        currentStroke.add(
                                            Offset(
                                                (pos.x / size.width).coerceIn(0f, 1f),
                                                (pos.y / size.height).coerceIn(0f, 1f),
                                            )
                                        )
                                    },
                                    onDragEnd = {
                                        if (currentStroke.size >= 2) {
                                            completedStrokes.add(currentStroke.toList())
                                        }
                                        currentStroke.clear()
                                    },
                                    onDragCancel = { currentStroke.clear() },
                                )
                            },
                    ) {
                        fun drawPts(pts: List<Offset>) {
                            if (pts.size < 2) return
                            val path = Path().apply {
                                moveTo(pts[0].x * size.width, pts[0].y * size.height)
                                for (i in 1 until pts.size) {
                                    lineTo(pts[i].x * size.width, pts[i].y * size.height)
                                }
                            }
                            drawPath(
                                path = path,
                                color = inkColor,
                                style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }
                        completedStrokes.forEach { drawPts(it) }
                        if (currentStroke.size >= 2) drawPts(currentStroke)
                    }
                }
                OutlinedButton(
                    onClick = { completedStrokes.clear() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isBn) "মুছে আবার আঁকুন" else "Clear Pad")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onStampSignature(completedStrokes.toList()) },
                enabled = completedStrokes.isNotEmpty(),
            ) {
                Text(if (isBn) "পৃষ্ঠায় বসান" else "Stamp on Page")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        },
    )
}

private suspend fun exportAnnotatedPage(
    context: android.content.Context,
    engine: PdfPageCacheEngine,
    pageIndex: Int,
    strokes: List<InkStroke>,
    isBn: Boolean,
) {
    val exported = withContext(Dispatchers.IO) {
        runCatching {
            val baseBmp = engine.renderOrGetPage(pageIndex) ?: error("Page not ready")
            val outBmp = Bitmap.createBitmap(baseBmp.width, baseBmp.height, Bitmap.Config.ARGB_8888)
            val canvas = AndroidCanvas(outBmp)
            canvas.drawBitmap(baseBmp, 0f, 0f, null)

            val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            for (stroke in strokes) {
                if (stroke.points.size < 2) continue
                val col = if (stroke.isHighlighter) stroke.color.copy(alpha = 0.34f) else stroke.color
                paint.color = col.toArgb()
                paint.strokeWidth = (stroke.widthRatio * baseBmp.width).coerceAtLeast(3f)
                val path = AndroidPath().apply {
                    moveTo(stroke.points[0].x * baseBmp.width, stroke.points[0].y * baseBmp.height)
                    for (i in 1 until stroke.points.size) {
                        lineTo(stroke.points[i].x * baseBmp.width, stroke.points[i].y * baseBmp.height)
                    }
                }
                canvas.drawPath(path, paint)
            }

            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val outFile = File(dir, "boooqd_page_${pageIndex + 1}.png")
            FileOutputStream(outFile).use { fos ->
                outBmp.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            outBmp.recycle()
            outFile
        }.getOrNull()
    }

    if (exported == null) {
        Toast.makeText(
            context,
            if (isBn) "পৃষ্ঠা এক্সপোর্ট করা যায়নি" else "Could not export annotated page",
            Toast.LENGTH_SHORT,
        ).show()
        return
    }

    val uri = FileProvider.getUriForFile(
        context,
        "${BuildConfig.APPLICATION_ID}.fileprovider",
        exported,
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(shareIntent, if (isBn) "অ্যানোটেটেড পৃষ্ঠা শেয়ার করুন" else "Share Annotated Page"))
}
