package com.example.openshelf.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.openshelf.core.ActivePdfDocument
import com.example.openshelf.core.LocalActivePdfDocument
import com.example.openshelf.core.PdfInvertColorFilters
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfMarkupTool
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.MorphingGlassDropdown
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.reader.ConfirmClearSheetDialog
import com.example.openshelf.ui.reader.NotebookNoteComposerDialog
import com.example.openshelf.ui.reader.PdfAppleColorPickerSheet
import com.example.openshelf.ui.reader.PdfPageSlot
import com.example.openshelf.ui.reader.PdfSignaturePadDialog
import com.example.openshelf.ui.reader.ReaderDirectorySheet
import com.example.openshelf.ui.reader.ReaderSearchDialog
import com.example.openshelf.ui.reader.ReaderViewSettingsSheet
import com.example.openshelf.ui.reader.TeacherNotebookSheet
import com.example.openshelf.ui.reader.TopScrollablePageBar
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.ActiveReaderSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

@Composable
fun PdfReaderScreen(
    session: ActiveReaderSession,
    readerTheme: ReaderTheme,
    viewMode: PdfViewMode,
    fitMode: PdfFitMode,
    invertMode: PdfInvertMode,
    warmth: Float,
    doubleTapZoom: Float,
    tapZonesEnabled: Boolean,
    keepScreenOn: Boolean,
    isCachedOffline: Boolean,
    isSavingOffline: Boolean,
    offlineSaveProgress: Float,
    notebookPrefs: NotebookWorkspacePrefs,
    annotations: BookReaderAnnotations?,
    canUndo: Boolean,
    canRedo: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onChangeReaderTheme: (ReaderTheme) -> Unit,
    onChangeViewMode: (PdfViewMode) -> Unit,
    onChangeFitMode: (PdfFitMode) -> Unit,
    onChangeInvertMode: (PdfInvertMode) -> Unit,
    onChangeWarmth: (Float) -> Unit,
    onChangeDoubleTapZoom: (Float) -> Unit,
    onToggleTapZones: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onSaveOffline: (Book) -> Unit,
    onUpdateNotebookPrefs: (NotebookWorkspacePrefs) -> Unit,
    onPageChanged: (Book, Int, Int) -> Unit,
    onToggleBookmarkPage: (Int) -> Unit,
    onAddMark: (PageMark) -> Unit,
    onUpdateMark: (PageMark) -> Unit,
    onEraseStep: (pageIndex: Int, scope: String, prev: PageMarkPoint, curr: PageMarkPoint, radiusNorm: Float) -> Unit,
    onDeleteMark: (String) -> Unit,
    onClearScopeMarks: (pageIndex: Int, scope: String) -> Unit,
    onUndoMark: () -> Unit,
    onRedoMark: () -> Unit,
    onAddExtraNotebookPage: () -> Unit,
    onClose: () -> Unit,
    pdfDocument: ActivePdfDocument? = null,
    isPdfLoading: Boolean = false,
    pdfLoadError: String? = null,
    onRetryLoadPdf: () -> Unit = {},
    onLaunchVoiceDictation: ((String) -> Unit) -> Unit = {},
    onShareAnnotatedPage: (pageIndex: Int, renderedBitmap: Bitmap?) -> Unit = { _, _ -> },
    onSpeakText: (String) -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val view = LocalView.current
    val isBn = lang == AppLang.BN
    val pageCount = (pdfDocument?.pageCount ?: session.book.pages ?: 1).coerceAtLeast(1)

    var brightnessOverride by remember { mutableStateOf<Float?>(null) }
    var showChrome by remember { mutableStateOf(true) }
    var isNotebookOpen by remember { mutableStateOf(false) }
    var isMarkupOpen by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(PdfMarkupTool.SCROLL) }
    var activeColorArgb by remember { mutableLongStateOf(0xFFDC2626) }
    var activeOpacity by remember { mutableFloatStateOf(1f) }
    var strokeLevel by remember { mutableIntStateOf(1) }
    var rotationDeg by remember { mutableIntStateOf(0) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var lockHorizontalPan by remember { mutableStateOf(false) }
    var autoScrollActive by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(1.0f) }

    var editingMarkId by remember { mutableStateOf<String?>(null) }
    var showDirectory by remember { mutableStateOf(false) }
    var showViewSettings by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showClearReaderConfirm by remember { mutableStateOf(false) }
    var showShapeStrip by remember { mutableStateOf(false) }
    var pendingTextComposerPage by remember { mutableStateOf<Int?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    // Keep screen awake & optional screen brightness override while reader is active
    DisposableEffect(keepScreenOn, brightnessOverride, view, context) {
        val prevKeepScreen = view.keepScreenOn
        view.keepScreenOn = keepScreenOn
        val window = (context as? Activity)?.window
        val prevBrightness = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        if (window != null && brightnessOverride != null) {
            val lp = window.attributes
            lp.screenBrightness = brightnessOverride!!.coerceIn(0.05f, 1.0f)
            window.attributes = lp
        }
        onDispose {
            view.keepScreenOn = prevKeepScreen
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = prevBrightness
                window.attributes = lp
            }
        }
    }

    val continuousListState = rememberLazyListState(initialFirstVisibleItemIndex = session.initialPage.coerceIn(0, pageCount - 1))
    val singlePagerState = rememberPagerState(
        initialPage = session.initialPage.coerceIn(0, pageCount - 1),
        pageCount = { pageCount },
    )
    val spreadPageCount = ((pageCount + 1) / 2).coerceAtLeast(1)
    val spreadPagerState = rememberPagerState(
        initialPage = (session.initialPage / 2).coerceIn(0, spreadPageCount - 1),
        pageCount = { spreadPageCount },
    )

    val currentPage by remember(viewMode, pageCount) {
        derivedStateOf {
            when (viewMode) {
                PdfViewMode.CONTINUOUS -> continuousListState.firstVisibleItemIndex.coerceIn(0, pageCount - 1)
                PdfViewMode.SINGLE -> singlePagerState.currentPage.coerceIn(0, pageCount - 1)
                PdfViewMode.SPREAD -> (spreadPagerState.currentPage * 2).coerceIn(0, pageCount - 1)
            }
        }
    }

    LaunchedEffect(currentPage, pageCount, pdfDocument?.sessionKey) {
        onPageChanged(session.book, currentPage, pageCount)
    }

    LaunchedEffect(autoScrollActive, autoScrollSpeed, viewMode) {
        if (!autoScrollActive || viewMode != PdfViewMode.CONTINUOUS) return@LaunchedEffect
        while (isActive && autoScrollActive) {
            continuousListState.scrollBy(1.8f * autoScrollSpeed)
            delay(16L)
        }
    }

    fun jumpToPage(target: Int) {
        val clamped = target.coerceIn(0, pageCount - 1)
        scope.launch {
            when (viewMode) {
                PdfViewMode.CONTINUOUS -> continuousListState.animateScrollToItem(clamped)
                PdfViewMode.SINGLE -> singlePagerState.animateScrollToPage(clamped)
                PdfViewMode.SPREAD -> spreadPagerState.animateScrollToPage((clamped / 2).coerceIn(0, spreadPageCount - 1))
            }
        }
    }

    BackHandler {
        when {
            showColorPicker -> showColorPicker = false
            showDirectory -> showDirectory = false
            showViewSettings -> showViewSettings = false
            showSearchDialog -> showSearchDialog = false
            showSignaturePad -> showSignaturePad = false
            pendingTextComposerPage != null -> pendingTextComposerPage = null
            isNotebookOpen -> isNotebookOpen = false
            isMarkupOpen -> {
                isMarkupOpen = false
                activeTool = PdfMarkupTool.SCROLL
            }
            else -> onClose()
        }
    }

    val allMarks = annotations?.marks.orEmpty()
    val readerMarks = remember(allMarks) { allMarks.filter { it.scope == "reader" } }
    val notebookMarks = remember(allMarks) { allMarks.filter { it.scope == "notebook" } }
    val readerMarksByPage = remember(readerMarks) { readerMarks.groupBy { it.pageIndex } }
    val annotatedPages = remember(allMarks) { allMarks.map { it.pageIndex }.toSet() }
    val bookmarkedPages = annotations?.bookmarkedPages.orEmpty()

    val isDarkUi = readerTheme == ReaderTheme.SLATE || readerTheme == ReaderTheme.DARK || invertMode != PdfInvertMode.OFF
    val canvasBg = when {
        invertMode != PdfInvertMode.OFF || readerTheme == ReaderTheme.DARK -> Color(0xFF070A12)
        readerTheme == ReaderTheme.SLATE -> Color(0xFF1E293B)
        readerTheme == ReaderTheme.SEPIA -> Color(0xFFEDE0C8)
        else -> Color(0xFFE2E8F0)
    }
    val pageSurfaceColor = when {
        invertMode != PdfInvertMode.OFF || readerTheme == ReaderTheme.DARK -> Color(0xFF0F172A)
        readerTheme == ReaderTheme.SLATE -> Color(0xFF334155)
        readerTheme == ReaderTheme.SEPIA -> Color(0xFFF6E8CF)
        else -> Color(0xFFFFFFFF)
    }
    val pageColorFilter = remember(invertMode, readerTheme) {
        PdfInvertColorFilters.resolve(invertMode, readerTheme)
    }

    val barContainer = if (isDarkUi) Color(0xFF0F172A).copy(alpha = 0.93f) else Color(0xFFF8FAFC).copy(alpha = 0.94f)
    val barBorderColor = if (isDarkUi) Color(0x2BFFFFFF) else Color(0x1D09090B)
    val barTopHighlight = if (isDarkUi) Color(0x4DFFFFFF) else Color(0xF0FFFFFF)
    val barContent = if (isDarkUi) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    CompositionLocalProvider(LocalActivePdfDocument provides pdfDocument) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .testTag("pdf_reader_screen"),
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
            ) {
                val isWideScreen = maxWidth >= 600.dp
                val pageWidthMax = if (fitMode == PdfFitMode.FIT_PAGE) 520.dp else 740.dp
                val zoomLayerModifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = zoomScale
                        scaleY = zoomScale
                    }

                val slotAt: @Composable (Int) -> Unit = { idx ->
                    PdfPageSlot(
                        pageIndex = idx,
                        rotationDeg = rotationDeg,
                        colorFilter = pageColorFilter,
                        pageSurfaceColor = pageSurfaceColor,
                        pageMarks = readerMarksByPage[idx].orEmpty(),
                        activeTool = activeTool,
                        activeColorArgb = activeColorArgb,
                        activeOpacity = activeOpacity,
                        strokeLevel = strokeLevel,
                        smartShapes = notebookPrefs.smartShapes,
                        editingMarkId = editingMarkId,
                        lang = lang,
                        onTapPageSurface = { nx, _ ->
                            when {
                                activeTool == PdfMarkupTool.TEXT_BOX || activeTool == PdfMarkupTool.STICKY -> {
                                    pendingTextComposerPage = idx
                                }
                                tapZonesEnabled && viewMode != PdfViewMode.CONTINUOUS && nx < 0.22f -> {
                                    jumpToPage((currentPage - 1).coerceAtLeast(0))
                                }
                                tapZonesEnabled && viewMode != PdfViewMode.CONTINUOUS && nx > 0.78f -> {
                                    jumpToPage((currentPage + 1).coerceAtMost(pageCount - 1))
                                }
                                else -> showChrome = !showChrome
                            }
                        },
                        onDoubleTapZoom = {
                            zoomScale = if (zoomScale > 1.15f) 1f else doubleTapZoom.coerceIn(1.25f, 4f)
                        },
                        onAddMark = onAddMark,
                        onUpdateMark = onUpdateMark,
                        onEraseStep = { p0, p1, r -> onEraseStep(idx, "reader", p0, p1, r) },
                        onDeleteMark = onDeleteMark,
                        onStartEditMark = { editingMarkId = it },
                        onStopEditMark = { editingMarkId = null },
                        onSpeakText = onSpeakText,
                        modifier = Modifier.widthIn(max = pageWidthMax),
                    )
                }

                when (viewMode) {
                    PdfViewMode.CONTINUOUS -> {
                        LazyColumn(
                            state = continuousListState,
                            horizontalAlignment = Alignment.CenterHorizontally,
                            contentPadding = PaddingValues(top = 128.dp, bottom = 140.dp, start = 10.dp, end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = zoomLayerModifier,
                        ) {
                            items(pageCount, key = { it }) { pageIdx ->
                                slotAt(pageIdx)
                            }
                        }
                    }
                    PdfViewMode.SINGLE -> {
                        HorizontalPager(
                            state = singlePagerState,
                            contentPadding = PaddingValues(top = 120.dp, bottom = 110.dp, start = 12.dp, end = 12.dp),
                            modifier = zoomLayerModifier,
                        ) { pageIdx ->
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                slotAt(pageIdx)
                            }
                        }
                    }
                    PdfViewMode.SPREAD -> {
                        HorizontalPager(
                            state = spreadPagerState,
                            contentPadding = PaddingValues(top = 120.dp, bottom = 110.dp, start = 12.dp, end = 12.dp),
                            modifier = zoomLayerModifier,
                        ) { spreadIdx ->
                            val leftIdx = spreadIdx * 2
                            val rightIdx = leftIdx + 1
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                    slotAt(leftIdx)
                                }
                                if (isWideScreen && rightIdx < pageCount) {
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        slotAt(rightIdx)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isPdfLoading && pdfDocument == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = barContainer,
                    border = boooqdGlassStroke(borderColor = barBorderColor, topHighlightColor = barTopHighlight),
                    shadowElevation = 6.dp,
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.5.dp)
                        Text(
                            text = if (isBn) "বই লোড হচ্ছে..." else "Opening PDF stream...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = barContent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else if (!pdfLoadError.isNullOrBlank() && pdfDocument == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = barContainer,
                    border = boooqdGlassStroke(borderColor = barBorderColor, topHighlightColor = barTopHighlight),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp),
                    ) {
                        Text(
                            text = pdfLoadError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = barContent,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = onRetryLoadPdf, shape = CircleShape) {
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showChrome || isMarkupOpen,
                enter = slideInVertically(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { -it } +
                    fadeIn(tween(180, easing = BoooqdMotion.EmphasizedDecelerateEasing)),
                exit = slideOutVertically(tween(180, easing = BoooqdMotion.EmphasizedAccelerateEasing)) { -it } +
                    fadeOut(tween(140, easing = BoooqdMotion.EmphasizedAccelerateEasing)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        color = barContainer,
                        contentColor = barContent,
                        shadowElevation = 2.dp,
                        border = boooqdGlassStroke(
                            borderColor = barBorderColor,
                            topHighlightColor = barTopHighlight,
                            width = 0.75.dp,
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("reader_back_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                            }
                            Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                Text(
                                    text = session.book.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val statusLabel = if (isCachedOffline || !session.isStreaming) {
                                    if (isBn) "অফলাইন" else "Offline"
                                } else {
                                    if (isBn) "স্ট্রিমিং" else "Streaming"
                                }
                                Text(
                                    text = buildString {
                                        if (session.book.author.isNotBlank()) {
                                            append(session.book.author)
                                            append(" · ")
                                        }
                                        append(statusLabel)
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barContent.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.testTag("reader_search_button")) {
                                Icon(Icons.Outlined.Search, contentDescription = if (isBn) "খুঁজুন" else "Search PDF")
                            }
                            IconButton(onClick = { showViewSettings = true }, modifier = Modifier.testTag("reader_settings_button")) {
                                Icon(Icons.Outlined.Tune, contentDescription = if (isBn) "ভিউ সেটিংস" else "View settings")
                            }
                            IconButton(
                                onClick = {
                                    isMarkupOpen = !isMarkupOpen
                                    activeTool = if (isMarkupOpen) PdfMarkupTool.PEN else PdfMarkupTool.SCROLL
                                },
                                modifier = Modifier.testTag("reader_markup_toggle"),
                            ) {
                                BoooqdIconSwap(
                                    icon = Icons.Outlined.Draw,
                                    contentDescription = if (isBn) "মার্কআপ" else "Annotate",
                                    tint = if (isMarkupOpen) MaterialTheme.colorScheme.primary else barContent,
                                    size = 21.dp,
                                )
                            }
                            IconButton(
                                onClick = { isNotebookOpen = !isNotebookOpen },
                                modifier = Modifier.testTag("reader_notebook_toggle"),
                            ) {
                                BoooqdIconSwap(
                                    icon = Icons.Outlined.EditNote,
                                    contentDescription = if (isBn) "টিচার নোটবুক" else "Teacher Notebook",
                                    tint = if (isNotebookOpen) MaterialTheme.colorScheme.primary else barContent,
                                    size = 21.dp,
                                )
                            }
                            IconButton(
                                onClick = {
                                    val targetPage = currentPage
                                    val pageMarks = readerMarksByPage[targetPage].orEmpty()
                                    scope.launch {
                                        val base = pdfDocument?.renderPage(targetPage, 1200, rotationDeg)?.asAndroidBitmap()
                                        val exported = renderAnnotatedPageBitmap(base, pageMarks)
                                        onShareAnnotatedPage(targetPage, exported)
                                    }
                                },
                                modifier = Modifier.testTag("reader_export_button"),
                            ) {
                                Icon(Icons.Outlined.Share, contentDescription = if (isBn) "শেয়ার" else "Share annotated page")
                            }
                        }
                    }

                    TopScrollablePageBar(
                        currentPage = currentPage,
                        totalPages = pageCount,
                        bookmarkedPages = bookmarkedPages,
                        annotatedPages = annotatedPages,
                        lang = lang,
                        useBnDigits = useBnDigits,
                        isDarkUi = isDarkUi,
                        onJumpToPage = ::jumpToPage,
                        onToggleBookmark = onToggleBookmarkPage,
                        onOpenDirectory = { showDirectory = true },
                    )
                }
            }

            if (!isNotebookOpen) {
                AnimatedVisibility(
                    visible = showChrome || isMarkupOpen,
                    enter = slideInVertically(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { it } +
                        fadeIn(tween(180, easing = BoooqdMotion.EmphasizedDecelerateEasing)),
                    exit = slideOutVertically(tween(180, easing = BoooqdMotion.EmphasizedAccelerateEasing)) { it } +
                        fadeOut(tween(140, easing = BoooqdMotion.EmphasizedAccelerateEasing)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
                ) {
                    if (isMarkupOpen) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MorphingGlassDropdown(
                                visible = showShapeStrip,
                                origin = TransformOrigin(0.5f, 1f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    listOf(
                                        PdfMarkupTool.ARROW to "Arrow",
                                        PdfMarkupTool.LINE to "Line",
                                        PdfMarkupTool.RECT to "Box",
                                        PdfMarkupTool.CIRCLE to "Circle",
                                        PdfMarkupTool.TRIANGLE to "Tri",
                                    ).forEach { (tool, lbl) ->
                                        BoooqdFilterChip(
                                            selected = activeTool == tool,
                                            onClick = { activeTool = tool; showShapeStrip = false },
                                            label = { Text(lbl) },
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = barContainer,
                                contentColor = barContent,
                                shadowElevation = 6.dp,
                                border = boooqdGlassStroke(
                                    borderColor = barBorderColor,
                                    topHighlightColor = barTopHighlight,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    IconButton(onClick = onUndoMark, enabled = canUndo, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                                    }
                                    IconButton(onClick = onRedoMark, enabled = canRedo, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = "Redo")
                                    }
                                    MarkupPill(Icons.Outlined.PanTool, "Scroll", activeTool == PdfMarkupTool.SCROLL, barContent) {
                                        activeTool = PdfMarkupTool.SCROLL
                                    }
                                    MarkupPill(Icons.Outlined.Edit, "Pen", activeTool == PdfMarkupTool.PEN, barContent) {
                                        activeTool = PdfMarkupTool.PEN
                                    }
                                    MarkupPill(Icons.Outlined.HistoryEdu, "Fountain", activeTool == PdfMarkupTool.FOUNTAIN, barContent) {
                                        activeTool = PdfMarkupTool.FOUNTAIN
                                    }
                                    MarkupPill(Icons.Outlined.Highlight, "Marker", activeTool == PdfMarkupTool.MARKER, barContent) {
                                        activeTool = PdfMarkupTool.MARKER
                                    }
                                    MarkupPill(Icons.Outlined.Brush, "Box", activeTool == PdfMarkupTool.HIGHLIGHT_BOX, barContent) {
                                        activeTool = PdfMarkupTool.HIGHLIGHT_BOX
                                    }
                                    MarkupPill(Icons.Outlined.AutoFixHigh, "Eraser", activeTool == PdfMarkupTool.ERASER, barContent) {
                                        activeTool = PdfMarkupTool.ERASER
                                    }
                                    MarkupPill(Icons.Outlined.Architecture, "Shapes", showShapeStrip, barContent) {
                                        showShapeStrip = !showShapeStrip
                                    }
                                    MarkupPill(Icons.Outlined.Gesture, "Lasso", activeTool == PdfMarkupTool.LASSO, barContent) {
                                        activeTool = PdfMarkupTool.LASSO
                                    }
                                    MarkupPill(Icons.Outlined.NoteAdd, "Note", activeTool == PdfMarkupTool.TEXT_BOX, barContent) {
                                        pendingTextComposerPage = currentPage
                                    }
                                    MarkupPill(Icons.Outlined.Draw, "Sign", activeTool == PdfMarkupTool.SIGNATURE, barContent) {
                                        showSignaturePad = true
                                    }
                                    MarkupPill(Icons.Outlined.Flare, "Laser", activeTool == PdfMarkupTool.LASER, barContent) {
                                        activeTool = PdfMarkupTool.LASER
                                    }
                                    MarkupPill(Icons.Outlined.Visibility, "Focus", activeTool == PdfMarkupTool.SPOTLIGHT, barContent) {
                                        activeTool = PdfMarkupTool.SPOTLIGHT
                                    }
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(activeColorArgb))
                                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            .clickable { showColorPicker = true }
                                            .testTag("reader_color_well"),
                                    )
                                    IconButton(onClick = { showClearReaderConfirm = true }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Outlined.DeleteSweep, contentDescription = "Clear", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = barContainer,
                            contentColor = barContent,
                            shadowElevation = 4.dp,
                            border = boooqdGlassStroke(
                                borderColor = barBorderColor,
                                topHighlightColor = barTopHighlight,
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                IconButton(
                                    onClick = { zoomScale = (zoomScale - 0.35f).coerceAtLeast(1f) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_zoom_out_button"),
                                ) {
                                    Icon(Icons.Outlined.ZoomOut, contentDescription = if (isBn) "জুম আউট" else "Zoom out", tint = barContent)
                                }
                                RollingNumberText(
                                    text = "${(zoomScale * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = barContent,
                                    modifier = Modifier
                                        .clickable { zoomScale = 1f }
                                        .padding(horizontal = 4.dp),
                                )
                                IconButton(
                                    onClick = { zoomScale = (zoomScale + 0.35f).coerceAtMost(4.5f) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_zoom_in_button"),
                                ) {
                                    Icon(Icons.Outlined.ZoomIn, contentDescription = if (isBn) "জুম ইন" else "Zoom in", tint = barContent)
                                }
                                if (zoomScale > 1.05f) {
                                    IconButton(
                                        onClick = { lockHorizontalPan = !lockHorizontalPan },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("reader_pan_lock_button"),
                                    ) {
                                        Icon(
                                            imageVector = if (lockHorizontalPan) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                            contentDescription = if (isBn) "প্যান লক" else "Lock horizontal pan",
                                            tint = if (lockHorizontalPan) MaterialTheme.colorScheme.primary else barContent,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val next = if (invertMode == PdfInvertMode.OFF) PdfInvertMode.SMART else PdfInvertMode.OFF
                                        onChangeInvertMode(next)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_quick_invert_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Contrast,
                                        contentDescription = if (isBn) "স্মার্ট ডার্ক ইনভার্ট" else "Toggle smart dark inversion",
                                        tint = if (invertMode != PdfInvertMode.OFF) MaterialTheme.colorScheme.primary else barContent,
                                    )
                                }
                                IconButton(
                                    onClick = { autoScrollActive = !autoScrollActive },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("reader_quick_autoscroll_button"),
                                ) {
                                    Icon(
                                        imageVector = if (autoScrollActive) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                        contentDescription = if (isBn) "অটো-স্ক্রল" else "Toggle auto-scroll",
                                        tint = if (autoScrollActive) MaterialTheme.colorScheme.primary else barContent,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isNotebookOpen,
                enter = slideInVertically(tween(280, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { it } +
                    fadeIn(tween(200, easing = BoooqdMotion.EmphasizedDecelerateEasing)),
                exit = slideOutVertically(tween(200, easing = BoooqdMotion.EmphasizedAccelerateEasing)) { it } +
                    fadeOut(tween(140, easing = BoooqdMotion.EmphasizedAccelerateEasing)),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                TeacherNotebookSheet(
                    bookTitle = session.book.title,
                    bookAuthor = session.book.author,
                    currentPdfPage = currentPage,
                    totalPdfPages = pageCount,
                    extraPages = annotations?.extraPages ?: 0,
                    notebookMarks = notebookMarks,
                    prefs = notebookPrefs,
                    readerTheme = readerTheme,
                    lang = lang,
                    useBnDigits = useBnDigits,
                    canUndo = canUndo,
                    canRedo = canRedo,
                    onUndo = onUndoMark,
                    onRedo = onRedoMark,
                    onAddMark = onAddMark,
                    onUpdateMark = onUpdateMark,
                    onEraseStep = { pIdx, p0, p1, r -> onEraseStep(pIdx, "notebook", p0, p1, r) },
                    onDeleteMark = onDeleteMark,
                    onClearSheet = { pIdx -> onClearScopeMarks(pIdx, "notebook") },
                    onAddExtraPage = onAddExtraNotebookPage,
                    onUpdatePrefs = onUpdateNotebookPrefs,
                    onJumpPdfToPage = ::jumpToPage,
                    onClose = { isNotebookOpen = false },
                )
            }

            if (warmth > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFF9800).copy(alpha = warmth.coerceIn(0f, 0.45f))),
                )
            }
        }
    }

    if (showDirectory) {
        ReaderDirectorySheet(
            totalPages = pageCount,
            currentPage = currentPage,
            outlines = emptyList(),
            bookmarkedPages = bookmarkedPages,
            marks = allMarks,
            lang = lang,
            useBnDigits = useBnDigits,
            onJumpToPage = ::jumpToPage,
            onDismiss = { showDirectory = false },
        )
    }

    if (showViewSettings) {
        ReaderViewSettingsSheet(
            readerTheme = readerTheme,
            viewMode = viewMode,
            fitMode = fitMode,
            invertMode = invertMode,
            keepScreenOn = keepScreenOn,
            rotationDeg = rotationDeg,
            brightnessOverride = brightnessOverride,
            warmth = warmth,
            autoScrollActive = autoScrollActive,
            autoScrollSpeed = autoScrollSpeed,
            doubleTapZoom = doubleTapZoom,
            lockHorizontalPan = lockHorizontalPan,
            tapZonesEnabled = tapZonesEnabled,
            canSaveOffline = session.isStreaming && !isCachedOffline,
            isSavingOffline = isSavingOffline,
            offlineSaveProgress = offlineSaveProgress,
            lang = lang,
            onChangeTheme = onChangeReaderTheme,
            onChangeViewMode = onChangeViewMode,
            onChangeFitMode = onChangeFitMode,
            onChangeInvertMode = onChangeInvertMode,
            onChangeBrightness = { brightnessOverride = it },
            onChangeWarmth = onChangeWarmth,
            onToggleAutoScroll = { autoScrollActive = it },
            onChangeAutoScrollSpeed = { autoScrollSpeed = it },
            onChangeDoubleTapZoom = onChangeDoubleTapZoom,
            onToggleLockHorizontalPan = { lockHorizontalPan = it },
            onToggleTapZones = onToggleTapZones,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onRotateCw = { rotationDeg = (rotationDeg + 90) % 360 },
            onSaveOffline = { onSaveOffline(session.book) },
            onDismiss = { showViewSettings = false },
        )
    }

    if (showSearchDialog) {
        val annotationHits = remember(searchQuery, allMarks) {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) emptyList()
            else allMarks
                .filter { !it.text.isNullOrBlank() && it.text!!.lowercase().contains(q) }
                .groupBy { it.pageIndex }
                .map { (pIdx, list) ->
                    com.example.openshelf.model.PdfSearchHit(
                        pageIndex = pIdx,
                        matchCount = list.size,
                        snippet = list.first().text.orEmpty().take(90),
                    )
                }
        }
        ReaderSearchDialog(
            query = searchQuery,
            isSearching = false,
            hits = annotationHits,
            lang = lang,
            useBnDigits = useBnDigits,
            onQueryChange = { searchQuery = it },
            onRunSearch = {},
            onSelectHitPage = ::jumpToPage,
            onDismiss = { showSearchDialog = false },
        )
    }

    if (showColorPicker) {
        PdfAppleColorPickerSheet(
            selectedColorArgb = activeColorArgb,
            opacity = activeOpacity,
            strokeWidthLevel = strokeLevel,
            customPaletteArgb = notebookPrefs.customPaletteArgb,
            showStrokeSizes = true,
            showOpacitySlider = true,
            lang = lang,
            onSelectColor = { activeColorArgb = it },
            onChangeOpacity = { activeOpacity = it },
            onChangeStrokeLevel = { strokeLevel = it },
            onToggleCustomSwatch = { color ->
                val list = notebookPrefs.customPaletteArgb.toMutableList()
                val idx = list.indexOfFirst { (it and 0xFFFFFFL) == (color and 0xFFFFFFL) }
                if (idx >= 0) list.removeAt(idx) else list.add(0, color)
                onUpdateNotebookPrefs(notebookPrefs.copy(customPaletteArgb = list.take(12)))
            },
            onDismiss = { showColorPicker = false },
        )
    }

    if (showSignaturePad) {
        PdfSignaturePadDialog(
            inkColor = Color(activeColorArgb),
            lang = lang,
            onConfirm = { points ->
                if (points.size >= 2) {
                    val mapped = points.map { pt ->
                        PageMarkPoint(
                            x = (0.28f + pt.x * 0.44f).coerceIn(0f, 1f),
                            y = (0.64f + pt.y * 0.16f).coerceIn(0f, 1f),
                        )
                    }
                    onAddMark(
                        PageMark(
                            id = UUID.randomUUID().toString(),
                            pageIndex = currentPage,
                            scope = "reader",
                            kind = PageMarkKind.SIGNATURE,
                            colorArgb = activeColorArgb,
                            opacity = 1f,
                            strokeWidth = 0.0045f,
                            penStyle = InkPenStyle.FOUNTAIN,
                            points = mapped,
                        ),
                    )
                }
                showSignaturePad = false
            },
            onDismiss = { showSignaturePad = false },
        )
    }

    pendingTextComposerPage?.let { targetPage ->
        NotebookNoteComposerDialog(
            initialText = "",
            lang = lang,
            onLaunchVoiceDictation = onLaunchVoiceDictation,
            onConfirm = { text, isSticky, tintArgb, keyCard ->
                onAddMark(
                    PageMark(
                        id = UUID.randomUUID().toString(),
                        pageIndex = targetPage,
                        scope = "reader",
                        kind = if (isSticky) PageMarkKind.STICKY else PageMarkKind.TEXT,
                        colorArgb = tintArgb,
                        rect = com.example.openshelf.model.PageMarkRect(0.14f, 0.22f, 0.52f, 0.18f),
                        text = text,
                        keyCard = keyCard,
                        isChecklist = text.contains("- [ ]") || text.contains("- [x]"),
                    ),
                )
                pendingTextComposerPage = null
            },
            onDismiss = { pendingTextComposerPage = null },
        )
    }

    if (showClearReaderConfirm) {
        ConfirmClearSheetDialog(
            pageIndex = currentPage,
            lang = lang,
            onConfirm = { onClearScopeMarks(currentPage, "reader") },
            onDismiss = { showClearReaderConfirm = false },
        )
    }
}

private fun renderAnnotatedPageBitmap(
    baseBitmap: Bitmap?,
    marks: List<PageMark>,
): Bitmap {
    val w = baseBitmap?.width?.coerceAtLeast(800) ?: 1000
    val h = baseBitmap?.height?.coerceAtLeast(1100) ?: 1414
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    if (baseBitmap != null) {
        canvas.drawBitmap(baseBitmap, null, RectF(0f, 0f, w.toFloat(), h.toFloat()), null)
    } else {
        canvas.drawColor(android.graphics.Color.WHITE)
    }
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val path = Path()
    for (m in marks) {
        when (m.kind) {
            PageMarkKind.HIGHLIGHT_RECT -> {
                val r = m.rect ?: continue
                paint.style = Paint.Style.FILL
                paint.color = Color(m.colorArgb).copy(alpha = m.opacity.coerceIn(0.15f, 0.5f)).toArgb()
                canvas.drawRoundRect(
                    RectF(min(r.x, r.x + r.width) * w, min(r.y, r.y + r.height) * h, (min(r.x, r.x + r.width) + abs(r.width)) * w, (min(r.y, r.y + r.height) + abs(r.height)) * h),
                    12f,
                    12f,
                    paint,
                )
            }
            PageMarkKind.INK, PageMarkKind.SIGNATURE -> {
                if (m.points.size < 2) continue
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeJoin = Paint.Join.ROUND
                paint.strokeWidth = (m.strokeWidth * w).coerceIn(2f, 48f)
                paint.color = Color(m.colorArgb).copy(alpha = m.opacity).toArgb()
                path.reset()
                path.moveTo(m.points[0].x * w, m.points[0].y * h)
                for (i in 1 until m.points.size) {
                    path.lineTo(m.points[i].x * w, m.points[i].y * h)
                }
                canvas.drawPath(path, paint)
            }
            PageMarkKind.SHAPE -> {
                val r = m.rect ?: continue
                val sk = m.shapeKind ?: continue
                paint.style = if (m.filled) Paint.Style.FILL else Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = (m.strokeWidth * w).coerceIn(2f, 36f)
                paint.color = Color(m.colorArgb).copy(alpha = m.opacity).toArgb()
                val x1 = r.x * w
                val y1 = r.y * h
                val x2 = (r.x + r.width) * w
                val y2 = (r.y + r.height) * h
                when (sk) {
                    MarkShapeKind.LINE -> canvas.drawLine(x1, y1, x2, y2, paint)
                    MarkShapeKind.ARROW -> {
                        canvas.drawLine(x1, y1, x2, y2, paint)
                        val angle = atan2(y2 - y1, x2 - x1)
                        val head = min(hypot(x2 - x1, y2 - y1) * 0.35f, paint.strokeWidth * 5f).coerceAtLeast(14f)
                        val a1 = angle - (PI / 6.0).toFloat()
                        val a2 = angle + (PI / 6.0).toFloat()
                        canvas.drawLine(x2, y2, x2 - head * cos(a1), y2 - head * sin(a1), paint)
                        canvas.drawLine(x2, y2, x2 - head * cos(a2), y2 - head * sin(a2), paint)
                    }
                    MarkShapeKind.RECT -> canvas.drawRect(min(x1, x2), min(y1, y2), kotlin.math.max(x1, x2), kotlin.math.max(y1, y2), paint)
                    MarkShapeKind.CIRCLE -> canvas.drawOval(min(x1, x2), min(y1, y2), kotlin.math.max(x1, x2), kotlin.math.max(y1, y2), paint)
                    MarkShapeKind.TRIANGLE -> {
                        val left = min(x1, x2)
                        val top = min(y1, y2)
                        val right = kotlin.math.max(x1, x2)
                        val bottom = kotlin.math.max(y1, y2)
                        path.reset()
                        path.moveTo((left + right) * 0.5f, top)
                        path.lineTo(right, bottom)
                        path.lineTo(left, bottom)
                        path.close()
                        canvas.drawPath(path, paint)
                    }
                }
            }
            PageMarkKind.TEXT, PageMarkKind.STICKY -> {
                val r = m.rect ?: continue
                val txt = m.text?.trim().orEmpty()
                if (txt.isNotEmpty()) {
                    paint.style = Paint.Style.FILL
                    paint.color = Color(m.colorArgb).copy(alpha = 0.88f).toArgb()
                    val left = r.x * w
                    val top = r.y * h
                    canvas.drawRoundRect(RectF(left, top, left + r.width * w, top + r.height * h), 14f, 14f, paint)
                    paint.color = android.graphics.Color.BLACK
                    paint.textSize = (m.fontSizeSp * 1.8f).coerceIn(22f, 42f)
                    canvas.drawText(txt.take(64), left + 18f, top + 44f, paint)
                }
            }
        }
    }
    return out
}

@Composable
private fun MarkupPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    contentTint: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier
            .boooqdPressScale(interaction)
            .minimumInteractiveComponentSize()
            .height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            BoooqdIconSwap(
                icon = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else contentTint,
                size = 18.dp,
            )
            if (selected) {
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
            }
        }
    }
}
