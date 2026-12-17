package com.example.openshelf.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import android.widget.Toast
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
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.outlined.CloudUpload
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.openshelf.core.PdfColorFilters
import com.example.openshelf.core.PdfDocumentInspector
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.data.HumanMessages
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfMarkupTool
import com.example.openshelf.model.PdfOutlineEntry
import com.example.openshelf.model.PdfSearchHit
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.graphics.TransformOrigin
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.MorphingGlassDropdown
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.reader.AnnotationCanvasRenderer
import com.example.openshelf.ui.reader.ConfirmClearSheetDialog
import com.example.openshelf.ui.reader.EbookReaderView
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
import com.example.openshelf.ui.viewmodel.OpenedPdfDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Production-grade Native Android PDF Reader & Teacher Notebook Workspace:
 * - High-DPI `PdfRenderer` + LRU `PdfPageCacheEngine` with continuous scroll, single page, & 2-up spread
 * - Pinch-zoom (1.0x–4.5x) + 2D pan + double-tap smart zoom + page rotation + Keep Screen On
 * - 4 themes (Paper / Sepia / Slate / Night) + Invert Dark mode
 * - Scrollable Top Page Bar & Scrubber, PDF Contents/Outline + Marks Directory, In-book Search
 * - Full Vector Markup Engine + Dockable/Fullscreen Teacher Notepad Sheet + 2x HiDPI PNG Export
 */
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
    onOpenPdfDescriptor: suspend (ActiveReaderSession) -> OpenedPdfDescriptor,
    onRetryOpenPdfDescriptor: (suspend (ActiveReaderSession) -> OpenedPdfDescriptor)? = null,
    onClose: () -> Unit,
    onUploadLocalPdf: ((File, String) -> Unit)? = null,
    downloadRecord: BookDownloadRecord? = null,
    onPrepareEbookFile: (suspend (ActiveReaderSession, (Float) -> Unit) -> File)? = null,
    onRetryEbookSession: (suspend (ActiveReaderSession) -> ActiveReaderSession)? = null,
    onStartBookDownload: ((Book) -> Unit)? = null,
    onPauseBookDownload: ((String) -> Unit)? = null,
    onExportBook: ((Book) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    var brightnessOverride by remember { mutableStateOf<Float?>(null) }

    // Keep screen on management
    DisposableEffect(keepScreenOn, context) {
        val window = (context as? Activity)?.window
        if (keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Per-session reader brightness override (restores system brightness on exit)
    DisposableEffect(brightnessOverride, context) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val lp = window.attributes
            lp.screenBrightness = brightnessOverride ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = lp
        }
        onDispose {
            if (window != null) {
                val lp = window.attributes
                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                window.attributes = lp
            }
        }
    }

    val engineKind = session.engineKind
    if (engineKind != ReaderEngineKind.PDF && onPrepareEbookFile != null) {
        BackHandler(onBack = onClose)
        Box(modifier = Modifier.fillMaxSize()) {
            EbookReaderView(
                session = session,
                engineKind = engineKind,
                readerTheme = readerTheme,
                invertMode = invertMode,
                tapZonesEnabled = tapZonesEnabled,
                isCachedOffline = isCachedOffline,
                isSavingOffline = isSavingOffline,
                offlineSaveProgress = offlineSaveProgress,
                downloadRecord = downloadRecord,
                lang = lang,
                useBnDigits = useBnDigits,
                onChangeReaderTheme = onChangeReaderTheme,
                onChangeInvertMode = onChangeInvertMode,
                onPrepareEbookFile = onPrepareEbookFile,
                onRetryEbookSession = onRetryEbookSession ?: { it },
                onPageChanged = onPageChanged,
                onSaveOffline = onSaveOffline,
                onStartBookDownload = onStartBookDownload ?: onSaveOffline,
                onPauseBookDownload = onPauseBookDownload ?: {},
                onExportBook = onExportBook ?: onSaveOffline,
                onUploadLocalBook = onUploadLocalPdf,
                onClose = onClose,
            )
            if (warmth > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFFFF9800).copy(alpha = warmth.coerceIn(0f, 0.45f))),
                )
            }
        }
        return
    }

    val sessionKey = session.sessionKey
    var pageCount by remember(sessionKey) { mutableIntStateOf(0) }
    var openError by remember(sessionKey) { mutableStateOf<String?>(null) }
    var rendererHolder by remember(sessionKey) { mutableStateOf<Pair<ParcelFileDescriptor, PdfRenderer>?>(null) }
    var streamCloser by remember(sessionKey) { mutableStateOf<Closeable?>(null) }
    var cacheEngine by remember(sessionKey) { mutableStateOf<PdfPageCacheEngine?>(null) }
    var outlines by remember(sessionKey) { mutableStateOf<List<PdfOutlineEntry>>(emptyList()) }
    var didRestoreInitialPage by remember(sessionKey) { mutableStateOf(false) }
    var retryNonce by remember(sessionKey) { mutableIntStateOf(0) }

    LaunchedEffect(sessionKey, retryNonce) {
        pageCount = 0
        openError = null
        outlines = emptyList()
        didRestoreInitialPage = false

        var openedHolder: Pair<ParcelFileDescriptor, PdfRenderer>? = null
        var openedCloser: Closeable? = null
        try {
            val result = withContext(Dispatchers.IO) {
                val opener = if (retryNonce > 0 && onRetryOpenPdfDescriptor != null) {
                    onRetryOpenPdfDescriptor
                } else {
                    onOpenPdfDescriptor
                }
                val handle = opener(session)
                openedCloser = handle.streamCloser
                val pfd = handle.pfd
                try {
                    val renderer = PdfRenderer(pfd)
                    openedHolder = pfd to renderer
                    val count = renderer.pageCount
                    if (count <= 0) {
                        runCatching { renderer.close() }
                        runCatching { pfd.close() }
                        runCatching { openedCloser?.close() }
                        openedHolder = null
                        openedCloser = null
                        return@withContext Result.failure<Triple<ParcelFileDescriptor, PdfRenderer, PdfPageCacheEngine>>(
                            IllegalStateException(
                                if (isBn) "PDF ফাইলে কোনো পাতা পাওয়া যায়নি।" else "PDF document contains no pages."
                            )
                        )
                    }
                    val engine = PdfPageCacheEngine(
                        docKey = session.book.id,
                        renderer = renderer,
                        defaultWidthPx = com.example.openshelf.core.HardwareProfile.snapshot().pdfDefaultRenderWidthPx,
                    )
                    Result.success(Triple(pfd, renderer, engine))
                } catch (t: Throwable) {
                    runCatching { openedHolder?.second?.close() }
                    runCatching { pfd.close() }
                    runCatching { openedCloser?.close() }
                    openedHolder = null
                    openedCloser = null
                    Result.failure(t)
                }
            }

            result.onSuccess { (pfd, renderer, engine) ->
                rendererHolder = pfd to renderer
                streamCloser = openedCloser
                cacheEngine = engine
                pageCount = engine.pageCount
                openError = null
            }.onFailure { err ->
                openError = HumanMessages.pdfOpenError(err, lang)
            }
        } catch (t: Throwable) {
            val holderToClose = openedHolder
            val closerToClose = openedCloser
            if (holderToClose != null || closerToClose != null) {
                CoroutineScope(Dispatchers.IO + NonCancellable).launch {
                    holderToClose?.let { (pfd, r) ->
                        runCatching { r.close() }
                        runCatching { pfd.close() }
                    }
                    runCatching { closerToClose?.close() }
                }
            }
            if (t is kotlinx.coroutines.CancellationException) throw t
            openError = HumanMessages.pdfOpenError(t, lang)
        }
    }

    DisposableEffect(sessionKey) {
        onDispose {
            val eng = cacheEngine
            val holder = rendererHolder
            val closer = streamCloser
            cacheEngine = null
            rendererHolder = null
            streamCloser = null
            if (eng != null) {
                eng.closeAsync(holder?.first, closer)
            } else if (holder != null || closer != null) {
                CoroutineScope(Dispatchers.IO + NonCancellable).launch {
                    holder?.let { (pfd, r) ->
                        runCatching { r.close() }
                        runCatching { pfd.close() }
                    }
                    runCatching { closer?.close() }
                }
            }
        }
    }

    LaunchedEffect(sessionKey, pageCount) {
        val localFile = session.localPdfFile
        if (pageCount > 0 && localFile != null) {
            outlines = runCatching {
                PdfDocumentInspector.extractOutlines(localFile, pageCount)
            }.getOrDefault(emptyList())
        }
    }

    // Lazy, lifecycle-safe TTS for PDF inline notes (only initialized when tapped)
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsDisposed by remember { mutableStateOf(false) }

    fun speakSafely(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || ttsDisposed) return
        val existing = ttsInstance
        if (existing != null) {
            if (ttsReady) {
                runCatching { existing.speak(clean, TextToSpeech.QUEUE_FLUSH, null, null) }
            }
            return
        }
        runCatching {
            var created: TextToSpeech? = null
            created = TextToSpeech(context) { status ->
                if (ttsDisposed) {
                    runCatching { created?.stop() }
                    runCatching { created?.shutdown() }
                    return@TextToSpeech
                }
                val ok = status == TextToSpeech.SUCCESS
                ttsReady = ok
                if (ok) {
                    runCatching {
                        created?.language = if (isBn) Locale("bn", "BD") else Locale.US
                        created?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, null)
                    }
                }
            }
            ttsInstance = created
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            ttsDisposed = true
            val inst = ttsInstance
            ttsInstance = null
            ttsReady = false
            if (inst != null) {
                runCatching { inst.stop() }
                runCatching { inst.shutdown() }
            }
        }
    }

    var showChrome by remember { mutableStateOf(true) }
    var isNotebookOpen by remember { mutableStateOf(false) }
    var isMarkupOpen by remember { mutableStateOf(false) }
    var activeTool by remember { mutableStateOf(PdfMarkupTool.SCROLL) }
    var activeColorArgb by remember { mutableLongStateOf(0xFFDC2626) }
    var activeOpacity by remember { mutableFloatStateOf(1f) }
    var strokeLevel by remember { mutableIntStateOf(1) }
    var rotationDeg by remember { mutableIntStateOf(0) }

    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panX by remember { mutableFloatStateOf(0f) }
    var panY by remember { mutableFloatStateOf(0f) }
    var lockHorizontalPan by remember { mutableStateOf(false) }

    var autoScrollActive by remember { mutableStateOf(false) }
    var autoScrollSpeed by remember { mutableFloatStateOf(1.0f) }

    var showDirectory by remember { mutableStateOf(false) }
    var showViewSettings by remember { mutableStateOf(false) }
    var showSearchDialog by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showSignaturePad by remember { mutableStateOf(false) }
    var showClearReaderConfirm by remember { mutableStateOf(false) }
    var showShapeStrip by remember { mutableStateOf(false) }
    var pendingTextComposerPage by remember { mutableStateOf<Int?>(null) }
    var editingMarkId by remember { mutableStateOf<String?>(null) }
    var inlineEditDirty by remember { mutableStateOf(false) }
    var inlineEditDraft by remember { mutableStateOf("") }
    var pendingInlineExitAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun clearInlineEditState() {
        editingMarkId = null
        inlineEditDirty = false
        inlineEditDraft = ""
    }

    fun attemptExitInlineEdit(afterAction: () -> Unit) {
        if (editingMarkId != null && inlineEditDirty) {
            pendingInlineExitAction = afterAction
        } else {
            afterAction()
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchHits by remember { mutableStateOf<List<PdfSearchHit>>(emptyList()) }

    val continuousListState = rememberLazyListState(initialFirstVisibleItemIndex = session.initialPage.coerceAtLeast(0))
    val singlePagerState = rememberPagerState(
        initialPage = session.initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
        pageCount = { pageCount.coerceAtLeast(1) },
    )
    val spreadPageCount = ((pageCount + 1) / 2).coerceAtLeast(1)
    val spreadPagerState = rememberPagerState(
        initialPage = (session.initialPage / 2).coerceIn(0, spreadPageCount - 1),
        pageCount = { spreadPageCount },
    )

    LaunchedEffect(cacheEngine, pageCount) {
        if (!didRestoreInitialPage && cacheEngine != null && pageCount > 0) {
            val target = session.initialPage.coerceIn(0, pageCount - 1)
            if (target > 0) {
                runCatching {
                    continuousListState.scrollToItem(target)
                    singlePagerState.scrollToPage(target)
                    spreadPagerState.scrollToPage((target / 2).coerceIn(0, ((pageCount + 1) / 2 - 1).coerceAtLeast(0)))
                }
            }
            didRestoreInitialPage = true
        }
    }

    val currentPage by remember(viewMode, pageCount) {
        derivedStateOf {
            when (viewMode) {
                PdfViewMode.CONTINUOUS -> continuousListState.firstVisibleItemIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                PdfViewMode.SINGLE -> singlePagerState.currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
                PdfViewMode.SPREAD -> (spreadPagerState.currentPage * 2).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
            }
        }
    }

    fun jumpToPage(target: Int) {
        if (pageCount <= 0) return
        val clamped = target.coerceIn(0, pageCount - 1)
        scope.launch {
            when (viewMode) {
                PdfViewMode.CONTINUOUS -> continuousListState.animateScrollToItem(clamped)
                PdfViewMode.SINGLE -> singlePagerState.animateScrollToPage(clamped)
                PdfViewMode.SPREAD -> spreadPagerState.animateScrollToPage((clamped / 2).coerceIn(0, spreadPageCount - 1))
            }
        }
    }

    LaunchedEffect(currentPage, pageCount, cacheEngine, didRestoreInitialPage) {
        if (pageCount > 0 && (didRestoreInitialPage || session.initialPage <= 0)) {
            cacheEngine?.prefetchAround(this, currentPage, pageCount)
            delay(180L)
            onPageChanged(session.book, currentPage, pageCount)
        }
    }

    // Smooth 60fps Hands-Free Auto-Scroll in Continuous mode (pauses automatically on drag or markup)
    LaunchedEffect(autoScrollActive, autoScrollSpeed, viewMode, isMarkupOpen, isNotebookOpen, pageCount) {
        if (!autoScrollActive || viewMode != PdfViewMode.CONTINUOUS || isMarkupOpen || isNotebookOpen || pageCount <= 0) {
            return@LaunchedEffect
        }
        var lastFrameNs = 0L
        while (autoScrollActive) {
            if (continuousListState.isScrollInProgress) {
                autoScrollActive = false
                break
            }
            val deltaPx = withFrameNanos { frameNs ->
                val dt = if (lastFrameNs == 0L) 0.016f else ((frameNs - lastFrameNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastFrameNs = frameNs
                // ~78 px/sec at 1.0x speed, scales smoothly from 0.5x..3.0x
                dt * 78f * autoScrollSpeed
            }
            val consumed = continuousListState.scrollBy(deltaPx)
            if (consumed < 0.05f && !continuousListState.canScrollForward) {
                autoScrollActive = false
                break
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
            editingMarkId != null -> attemptExitInlineEdit { clearInlineEditState() }
            isNotebookOpen -> isNotebookOpen = false
            isMarkupOpen -> {
                attemptExitInlineEdit {
                    clearInlineEditState()
                    isMarkupOpen = false
                    activeTool = PdfMarkupTool.SCROLL
                }
            }
            else -> attemptExitInlineEdit(onClose)
        }
    }

    val allMarks = annotations?.marks.orEmpty()
    val readerMarks = remember(allMarks) { allMarks.filter { it.scope == "reader" } }
    val notebookMarks = remember(allMarks) { allMarks.filter { it.scope == "notebook" } }
    val readerMarksByPage = remember(readerMarks) { readerMarks.groupBy { it.pageIndex } }
    val annotatedPages = remember(allMarks) { allMarks.map { it.pageIndex }.toSet() }
    val bookmarkedPages = annotations?.bookmarkedPages.orEmpty()

    val isDarkUi = PdfColorFilters.isDarkChrome(readerTheme, invertMode)
    val canvasBg = PdfColorFilters.canvasBackgroundColor(readerTheme, invertMode)
    val pageSurfaceColor = PdfColorFilters.pageSurfaceColor(readerTheme, invertMode)
    val pageColorFilter: ColorFilter? = remember(readerTheme, invertMode) {
        PdfColorFilters.buildColorFilter(readerTheme, invertMode)
    }

    // Always pair barContainer with an explicit high-contrast barContent ink so Paper mode
    // stays razor-sharp even when the overall app theme is Dark!
    val barContainer = if (isDarkUi) {
        Color(0xFF0F172A).copy(alpha = 0.93f)
    } else {
        Color(0xFFF8FAFC).copy(alpha = 0.94f)
    }
    val barBorderColor = if (isDarkUi) Color(0x2BFFFFFF) else Color(0x1D09090B)
    val barTopHighlight = if (isDarkUi) Color(0x4DFFFFFF) else Color(0xF0FFFFFF)
    val barContent = if (isDarkUi) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("pdf_reader_screen"),
    ) {
        when {
            openError != null -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = openError!!,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDarkUi) Color.White else MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { retryNonce++ },
                            shape = CircleShape,
                            modifier = Modifier.testTag("pdf_reader_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                        }
                        OutlinedButton(
                            onClick = onClose,
                            shape = CircleShape,
                            modifier = Modifier.testTag("pdf_reader_back_button"),
                        ) { Text(if (isBn) "ফিরে যান" else "Go Back") }
                    }
                }
            }
            cacheEngine == null || pageCount <= 0 -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                        size = 54.dp,
                        contained = true,
                    )
                }
            }
            else -> {
                val engine = cacheEngine!!
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .pointerInput(activeTool, lockHorizontalPan) {
                            if (activeTool == PdfMarkupTool.SCROLL) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    if (autoScrollActive) autoScrollActive = false
                                    val nextScale = (zoomScale * zoom).coerceIn(1f, 4.5f)
                                    zoomScale = nextScale
                                    if (nextScale > 1.02f) {
                                        val maxPx = (size.width * (nextScale - 1f)) * 0.52f
                                        val maxPy = (size.height * (nextScale - 1f)) * 0.52f
                                        panX = if (lockHorizontalPan) 0f else (panX + pan.x).coerceIn(-maxPx, maxPx)
                                        panY = (panY + pan.y).coerceIn(-maxPy, maxPy)
                                    } else {
                                        panX = 0f
                                        panY = 0f
                                    }
                                }
                            }
                        },
                ) {
                    val isWideScreen = maxWidth >= 600.dp
                    val pageWidthMax = if (fitMode == PdfFitMode.FIT_PAGE) 520.dp else 740.dp
                    val viewportScrollEnabled by remember {
                        derivedStateOf { activeTool == PdfMarkupTool.SCROLL && zoomScale <= 1.04f }
                    }
                    val requestedRenderWidth by remember {
                        derivedStateOf {
                            when {
                                zoomScale >= 2.3f -> 1920
                                zoomScale >= 1.45f -> 1440
                                else -> 1024
                            }
                        }
                    }

                    val zoomLayerModifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = if (lockHorizontalPan) 0f else panX
                            translationY = panY
                        }

                    val slotCallbacks: (Int) -> @Composable () -> Unit = { idx ->
                        @Composable {
                            PdfPageSlot(
                                pageIndex = idx,
                                cacheEngine = engine,
                                requestedRenderWidth = requestedRenderWidth,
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
                                    if (autoScrollActive) {
                                        autoScrollActive = false
                                    } else if (activeTool == PdfMarkupTool.TEXT_BOX || activeTool == PdfMarkupTool.STICKY) {
                                        pendingTextComposerPage = idx
                                    } else if (activeTool == PdfMarkupTool.SIGNATURE) {
                                        showSignaturePad = true
                                    } else if (tapZonesEnabled && viewMode != PdfViewMode.CONTINUOUS && zoomScale <= 1.05f && nx < 0.22f) {
                                        val step = if (viewMode == PdfViewMode.SPREAD) 2 else 1
                                        jumpToPage((currentPage - step).coerceAtLeast(0))
                                    } else if (tapZonesEnabled && viewMode != PdfViewMode.CONTINUOUS && zoomScale <= 1.05f && nx > 0.78f) {
                                        val step = if (viewMode == PdfViewMode.SPREAD) 2 else 1
                                        jumpToPage((currentPage + step).coerceAtMost((pageCount - 1).coerceAtLeast(0)))
                                    } else {
                                        showChrome = !showChrome
                                    }
                                },
                                onDoubleTapZoom = {
                                    if (zoomScale > 1.1f) {
                                        zoomScale = 1f; panX = 0f; panY = 0f
                                    } else {
                                        zoomScale = doubleTapZoom.coerceIn(1.25f, 3.5f)
                                    }
                                },
                                onAddMark = onAddMark,
                                onUpdateMark = { onUpdateMark(it) },
                                onEraseStep = { p0, p1, r -> onEraseStep(idx, "reader", p0, p1, r) },
                                onDeleteMark = onDeleteMark,
                                onStartEditMark = { nextId ->
                                    attemptExitInlineEdit {
                                        inlineEditDirty = false
                                        inlineEditDraft = ""
                                        editingMarkId = nextId
                                    }
                                },
                                onStopEditMark = { attemptExitInlineEdit { clearInlineEditState() } },
                                onSpeakText = { txt -> speakSafely(txt) },
                                onNoteDraftChanged = { dirty, draft ->
                                    inlineEditDirty = dirty
                                    inlineEditDraft = draft
                                },
                                modifier = Modifier.widthIn(max = pageWidthMax),
                            )
                        }
                    }

                    when (viewMode) {
                        PdfViewMode.CONTINUOUS -> {
                            LazyColumn(
                                state = continuousListState,
                                userScrollEnabled = viewportScrollEnabled,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                contentPadding = PaddingValues(top = 128.dp, bottom = 140.dp, start = 10.dp, end = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = zoomLayerModifier,
                            ) {
                                items(pageCount, key = { it }) { pageIdx ->
                                    slotCallbacks(pageIdx)()
                                }
                            }
                        }
                        PdfViewMode.SINGLE -> {
                            HorizontalPager(
                                state = singlePagerState,
                                userScrollEnabled = viewportScrollEnabled,
                                contentPadding = PaddingValues(top = 120.dp, bottom = 110.dp, start = 12.dp, end = 12.dp),
                                modifier = zoomLayerModifier,
                            ) { pageIdx ->
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    slotCallbacks(pageIdx)()
                                }
                            }
                        }
                        PdfViewMode.SPREAD -> {
                            HorizontalPager(
                                state = spreadPagerState,
                                userScrollEnabled = viewportScrollEnabled,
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
                                        slotCallbacks(leftIdx)()
                                    }
                                    if (isWideScreen && rightIdx < pageCount) {
                                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                            slotCallbacks(rightIdx)()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Top Bar + TopScrollablePageBar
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
                            onClick = { attemptExitInlineEdit(onClose) },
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
                            ReaderTopSubtitle(
                                sessionKey = sessionKey,
                                author = session.book.author,
                                isStreaming = session.isStreaming,
                                isCachedOffline = isCachedOffline,
                                isBn = isBn,
                                useBnDigits = useBnDigits,
                                color = barContent.copy(alpha = 0.72f),
                            )
                        }
                        val localUploadFile = session.localPdfFile
                        if (session.book.id.startsWith("local_") && localUploadFile != null && onUploadLocalPdf != null) {
                            IconButton(
                                onClick = { onUploadLocalPdf(localUploadFile, session.book.title) },
                                modifier = Modifier.testTag("reader_upload_local_pdf_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = if (isBn) "লাইব্রেরিতে আপলোড করুন" else "Upload to Library",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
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
                                val engine = cacheEngine ?: return@IconButton
                                scope.launch {
                                    runCatching {
                                        val file = withContext(Dispatchers.IO) {
                                            val pageBmp = engine.renderOrGetPage(currentPage, 1440)
                                            val outBmp = AnnotationCanvasRenderer.renderExportBitmap(
                                                baseBitmap = pageBmp,
                                                marks = readerMarksByPage[currentPage].orEmpty(),
                                                targetWidthPx = 1600,
                                            )
                                            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                                            val outFile = File(exportDir, "${session.book.id}_p${currentPage + 1}.png")
                                            FileOutputStream(outFile).use { fos ->
                                                outBmp.compress(Bitmap.CompressFormat.PNG, 96, fos)
                                            }
                                            outBmp.recycle()
                                            outFile
                                        }
                                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "image/png"
                                            putExtra(Intent.EXTRA_STREAM, uri)
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        context.startActivity(Intent.createChooser(intent, session.book.title))
                                    }.onFailure {
                                        Toast.makeText(context, HumanMessages.fromThrowable(it, lang), Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            modifier = Modifier.testTag("reader_export_button"),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = if (isBn) "শেয়ার" else "Share annotated page")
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

        // Bottom HUD (Zoom controls or Markup Tool Dock) when Notebook isn't open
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
                                IconButton(
                                    onClick = onUndoMark,
                                    enabled = canUndo,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                                }
                                IconButton(
                                    onClick = onRedoMark,
                                    enabled = canRedo,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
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
                                IconButton(
                                    onClick = { showClearReaderConfirm = true },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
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
                                onClick = {
                                    zoomScale = (zoomScale - 0.35f).coerceAtLeast(1f)
                                    if (zoomScale <= 1.02f) { panX = 0f; panY = 0f }
                                },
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
                                    .clickable { zoomScale = 1f; panX = 0f; panY = 0f }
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
                                    onClick = {
                                        lockHorizontalPan = !lockHorizontalPan
                                        if (lockHorizontalPan) panX = 0f
                                    },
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
                            // 1-Tap Quick Smart Dark Inversion Toggle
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
                            // 1-Tap Auto-Scroll Play / Pause
                            IconButton(
                                onClick = {
                                    if (!autoScrollActive && viewMode != PdfViewMode.CONTINUOUS) {
                                        onChangeViewMode(PdfViewMode.CONTINUOUS)
                                    }
                                    autoScrollActive = !autoScrollActive
                                },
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

        // Dockable & Resizable Teacher Notebook Sheet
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
                totalPdfPages = pageCount.coerceAtLeast(1),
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
                onUpdateMark = { onUpdateMark(it) },
                onEraseStep = { pIdx, p0, p1, r -> onEraseStep(pIdx, "notebook", p0, p1, r) },
                onDeleteMark = onDeleteMark,
                onClearSheet = { pIdx -> onClearScopeMarks(pIdx, "notebook") },
                onAddExtraPage = onAddExtraNotebookPage,
                onUpdatePrefs = onUpdateNotebookPrefs,
                onJumpPdfToPage = ::jumpToPage,
                onClose = { isNotebookOpen = false },
            )
        }

        // Warm Eye-Comfort Tint Overlay (purely visual, never blocks gestures)
        if (warmth > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFFF9800).copy(alpha = warmth.coerceIn(0f, 0.45f))),
            )
        }
    }

    // Dialogs & Sheets
    if (showDirectory) {
        ReaderDirectorySheet(
            totalPages = pageCount,
            currentPage = currentPage,
            outlines = outlines,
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
            onToggleAutoScroll = { enabled ->
                if (enabled && viewMode != PdfViewMode.CONTINUOUS) {
                    onChangeViewMode(PdfViewMode.CONTINUOUS)
                }
                autoScrollActive = enabled
            },
            onChangeAutoScrollSpeed = { autoScrollSpeed = it },
            onChangeDoubleTapZoom = onChangeDoubleTapZoom,
            onToggleLockHorizontalPan = { locked ->
                lockHorizontalPan = locked
                if (locked) panX = 0f
            },
            onToggleTapZones = onToggleTapZones,
            onToggleKeepScreenOn = onToggleKeepScreenOn,
            onRotateCw = { rotationDeg = (rotationDeg + 90) % 360 },
            onSaveOffline = { onSaveOffline(session.book) },
            onDismiss = { showViewSettings = false },
        )
    }

    if (showSearchDialog) {
        ReaderSearchDialog(
            query = searchQuery,
            isSearching = isSearching,
            hits = searchHits,
            lang = lang,
            useBnDigits = useBnDigits,
            onQueryChange = { searchQuery = it },
            onRunSearch = {
                scope.launch {
                    isSearching = true
                    searchHits = PdfDocumentInspector.searchDocument(
                        pdfFile = session.localPdfFile,
                        cacheEngine = cacheEngine,
                        query = searchQuery,
                        pageCount = pageCount,
                    )
                    isSearching = false
                }
            },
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
            onConfirm = { rawPts ->
                val mapped = rawPts.map { pt -> PageMarkPoint(0.54f + pt.x * 0.34f, 0.72f + pt.y * 0.14f) }
                onAddMark(
                    PageMark(
                        id = UUID.randomUUID().toString(),
                        pageIndex = currentPage,
                        scope = "reader",
                        kind = PageMarkKind.SIGNATURE,
                        colorArgb = activeColorArgb,
                        strokeWidth = 0.0045f,
                        points = mapped,
                    )
                )
            },
            onDismiss = { showSignaturePad = false },
        )
    }

    pendingTextComposerPage?.let { targetPage ->
        NotebookNoteComposerDialog(
            initialText = "",
            lang = lang,
            onLaunchVoiceDictation = { /* Voice input primarily inside notebook sheet */ },
            onConfirm = { txt, isSticky, tintArgb, keyCard ->
                onAddMark(
                    PageMark(
                        id = UUID.randomUUID().toString(),
                        pageIndex = targetPage,
                        scope = "reader",
                        kind = if (isSticky) PageMarkKind.STICKY else PageMarkKind.TEXT,
                        colorArgb = tintArgb,
                        rect = PageMarkRect(0.12f, 0.16f, 0.56f, 0.16f),
                        text = txt,
                        keyCard = keyCard,
                    )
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

    pendingInlineExitAction?.let { proceed ->
        val editingMark = editingMarkId?.let { id -> readerMarks.firstOrNull { it.id == id } }
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.INLINE_NOTE_EDIT,
            lang = lang,
            onKeepEditing = { pendingInlineExitAction = null },
            onDiscard = {
                pendingInlineExitAction = null
                clearInlineEditState()
                proceed()
            },
            onSaveAndLeave = if (editingMark != null) {
                {
                    onUpdateMark(editingMark.copy(text = inlineEditDraft.trim()))
                    pendingInlineExitAction = null
                    clearInlineEditState()
                    proceed()
                }
            } else {
                null
            },
        )
    }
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

@Composable
private fun ReaderTopSubtitle(
    sessionKey: String,
    author: String,
    isStreaming: Boolean,
    isCachedOffline: Boolean,
    isBn: Boolean,
    useBnDigits: Boolean,
    color: Color,
) {
    var readingMinutes by remember(sessionKey) { mutableIntStateOf(0) }
    LaunchedEffect(sessionKey) {
        while (true) {
            delay(60_000L)
            readingMinutes++
        }
    }

    val subtitle = remember(author, isStreaming, isCachedOffline, readingMinutes, isBn, useBnDigits) {
        val timeLabel = when {
            readingMinutes >= 60 -> if (isBn) "${readingMinutes / 60}ঘ ${readingMinutes % 60}মি" else "${readingMinutes / 60}h ${readingMinutes % 60}m"
            readingMinutes >= 1 -> if (isBn) "${readingMinutes}মি" else "${readingMinutes}m"
            else -> null
        }
        buildString {
            if (author.isNotBlank()) {
                append(author)
                append(" · ")
            }
            append(
                if (isStreaming && !isCachedOffline) {
                    if (isBn) "অনলাইন" else "Streaming"
                } else {
                    if (isBn) "অফলাইন" else "Offline"
                }
            )
            if (timeLabel != null) {
                append(" · ")
                append(Formatters.digits(timeLabel, useBnDigits))
            }
        }
    }

    Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
