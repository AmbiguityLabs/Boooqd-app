package com.example.openshelf.ui.reader

import android.content.Intent
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.R
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.EbookDocumentEngine
import com.example.openshelf.core.LoadedBookContent
import com.example.openshelf.core.PdfColorFilters
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.data.HumanMessages
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.viewmodel.ActiveReaderSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * Multi-format Ebook, Comic (CBZ), and Download-Only Viewer:
 * - Supports paginated `EPUB`, `MOBI`, `AZW3`, `FB2` with adjustable typography & Table of Contents
 * - Supports paginated `CBZ` comic archive image rendering with pinch-zoom
 * - Respects `ticket.allow_full_read`: auto-loads small/allowed ebooks directly or offers large-file
 *   (> 50 MB) choice between Range chunk streaming (`max_chunk_bytes`) and offline Download (`scope: "download"`)
 * - Renders an actionable Download + Export + External Open card for `DJVU`, `CBR`, `XPS`, `OXPS`, `FDF`, `XFDF`
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EbookReaderView(
    session: ActiveReaderSession,
    engineKind: ReaderEngineKind,
    readerTheme: ReaderTheme,
    invertMode: PdfInvertMode,
    tapZonesEnabled: Boolean,
    isCachedOffline: Boolean,
    isSavingOffline: Boolean,
    offlineSaveProgress: Float,
    downloadRecord: BookDownloadRecord?,
    lang: AppLang,
    useBnDigits: Boolean,
    onChangeReaderTheme: (ReaderTheme) -> Unit,
    onChangeInvertMode: (PdfInvertMode) -> Unit,
    onPrepareEbookFile: suspend (ActiveReaderSession, (Float) -> Unit) -> File,
    onRetryEbookSession: suspend (ActiveReaderSession) -> ActiveReaderSession,
    onPageChanged: (Book, Int, Int) -> Unit,
    onSaveOffline: (Book) -> Unit,
    onStartBookDownload: (Book) -> Unit,
    onPauseBookDownload: (String) -> Unit,
    onExportBook: (Book) -> Unit,
    onUploadLocalBook: ((File, String) -> Unit)? = null,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    var activeSession by remember(session.sessionKey) { mutableStateOf(session) }
    var retryNonce by remember(session.sessionKey) { mutableIntStateOf(0) }
    var approveLargeChunkStream by remember(session.sessionKey) { mutableStateOf(false) }

    var downloadProgress by remember(session.sessionKey) { mutableFloatStateOf(0f) }
    var isLoadingFile by remember(session.sessionKey) { mutableStateOf(false) }
    var loadError by remember(session.sessionKey) { mutableStateOf<String?>(null) }
    var loadedContent by remember(session.sessionKey) { mutableStateOf<LoadedBookContent?>(null) }

    var showChrome by remember { mutableStateOf(true) }
    var showTocSheet by remember { mutableStateOf(false) }
    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    var didRestoreInitialPage by remember(session.sessionKey) { mutableStateOf(false) }

    val formatBadge = BookFormatSupport.formatDisplayBadge(activeSession.resolvedFormat)
    val ticket = activeSession.streamTicket
    val requiresLargeFileConfirm = engineKind != ReaderEngineKind.DOWNLOAD_ONLY &&
        activeSession.isStreaming &&
        !isCachedOffline &&
        ticket != null &&
        !ticket.allowFullRead &&
        !approveLargeChunkStream &&
        loadedContent == null

    LaunchedEffect(session.sessionKey, retryNonce, approveLargeChunkStream) {
        if (engineKind == ReaderEngineKind.DOWNLOAD_ONLY) {
            loadedContent = LoadedBookContent.FallbackDownloadOnly(
                format = activeSession.resolvedFormat,
                reasonEn = "$formatBadge documents aren't rendered directly in-app. Download the file to open it with your preferred viewer.",
                reasonBn = "$formatBadge ফরম্যাট সরাসরি ইন-অ্যাপ রিডারে রেন্ডার হয় না। ডাউনলোড করে অন্য ভিউয়ারে খুলুন।",
            )
            isLoadingFile = false
            loadError = null
            return@LaunchedEffect
        }

        if (activeSession.isStreaming &&
            !isCachedOffline &&
            ticket != null &&
            !ticket.allowFullRead &&
            !approveLargeChunkStream
        ) {
            isLoadingFile = false
            loadError = null
            return@LaunchedEffect
        }

        isLoadingFile = true
        loadError = null
        downloadProgress = 0.04f

        try {
            val workingSession = if (retryNonce > 0) {
                onRetryEbookSession(activeSession).also { activeSession = it }
            } else {
                activeSession
            }
            val file = onPrepareEbookFile(workingSession) { p ->
                downloadProgress = p.coerceIn(0.04f, 1f)
            }
            val parsed = withContext(Dispatchers.IO) {
                EbookDocumentEngine.loadBookContent(
                    file = file,
                    formatRaw = workingSession.resolvedFormat,
                    fallbackTitle = workingSession.book.title,
                )
            }
            loadedContent = parsed
            isLoadingFile = false
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            isLoadingFile = false
            loadError = HumanMessages.fromThrowable(
                throwable = t,
                lang = lang,
                fallbackEn = "Couldn't load this $formatBadge book right now. Please retry or download it.",
                fallbackBn = "এই $formatBadge বইটি এই মুহূর্তে লোড করা যায়নি। আবার চেষ্টা করুন অথবা ডাউনলোড করুন।",
            )
        }
    }

    val isDarkUi = PdfColorFilters.isDarkChrome(readerTheme, invertMode)
    val canvasBg = PdfColorFilters.canvasBackgroundColor(readerTheme, invertMode)
    val pageSurfaceColor = when {
        isDarkUi -> Color(0xFF111827)
        else -> PdfColorFilters.pageSurfaceColor(readerTheme, invertMode)
    }
    val pageInkColor = when {
        isDarkUi -> Color(0xFFF1F5F9)
        readerTheme == ReaderTheme.SEPIA -> Color(0xFF2D2216)
        readerTheme == ReaderTheme.SLATE -> Color(0xFFE2E8F0)
        else -> Color(0xFF18181B)
    }
    val pageMutedInk = pageInkColor.copy(alpha = 0.65f)
    val barContainer = if (isDarkUi) {
        Color(0xFF0F172A).copy(alpha = 0.94f)
    } else {
        Color(0xFFF8FAFC).copy(alpha = 0.95f)
    }
    val barBorderColor = if (isDarkUi) Color(0x2BFFFFFF) else Color(0x1D09090B)
    val barTopHighlight = if (isDarkUi) Color(0x4DFFFFFF) else Color(0xF0FFFFFF)
    val barContent = if (isDarkUi) Color(0xFFF8FAFC) else Color(0xFF0F172A)

    val reflowableSource = (loadedContent as? LoadedBookContent.Reflowable)?.source
    val charsBudget = remember(fontSizeSp) { EbookDocumentEngine.budgetForFontSize(fontSizeSp) }
    val paginatedBook = remember(reflowableSource, charsBudget) {
        reflowableSource?.let { EbookDocumentEngine.paginate(it, charsBudget) }
    }
    val cbzContent = loadedContent as? LoadedBookContent.ComicCbz
    val totalPages = when {
        paginatedBook != null -> paginatedBook.pages.size
        cbzContent != null -> cbzContent.doc.entryNames.size
        else -> 0
    }

    val pagerState = rememberPagerState(
        initialPage = activeSession.initialPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)),
        pageCount = { totalPages.coerceAtLeast(1) },
    )
    var previousTotalPages by remember(session.sessionKey) { mutableIntStateOf(0) }

    LaunchedEffect(totalPages) {
        if (totalPages > 0 && !didRestoreInitialPage) {
            val target = activeSession.initialPage.coerceIn(0, totalPages - 1)
            if (target > 0) {
                runCatching { pagerState.scrollToPage(target) }
            }
            didRestoreInitialPage = true
            previousTotalPages = totalPages
        } else if (totalPages > 0 && previousTotalPages > 0 && previousTotalPages != totalPages) {
            // Preserve relative position when font size changes pagination
            val ratio = pagerState.currentPage.toFloat() / previousTotalPages.toFloat().coerceAtLeast(1f)
            val mappedPage = (ratio * totalPages).roundToInt().coerceIn(0, totalPages - 1)
            runCatching { pagerState.scrollToPage(mappedPage) }
            previousTotalPages = totalPages
        }
    }

    val currentPage by remember(totalPages) {
        derivedStateOf { pagerState.currentPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0)) }
    }

    LaunchedEffect(currentPage, totalPages, didRestoreInitialPage) {
        if (totalPages > 0 && (didRestoreInitialPage || activeSession.initialPage <= 0)) {
            delay(180L)
            onPageChanged(activeSession.book, currentPage, totalPages)
        }
    }

    val colorFilter: ColorFilter? = remember(readerTheme, invertMode) {
        PdfColorFilters.buildColorFilter(readerTheme, invertMode)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("ebook_reader_view"),
    ) {
        when {
            requiresLargeFileConfirm -> {
                val expectedBytes = ticket?.sizeBytes ?: activeSession.book.sizeBytes
                LargeEbookChoiceCard(
                    book = activeSession.book,
                    formatBadge = formatBadge,
                    sizeBytes = expectedBytes,
                    downloadRecord = downloadRecord,
                    isDarkUi = isDarkUi,
                    pageSurfaceColor = pageSurfaceColor,
                    pageInkColor = pageInkColor,
                    isBn = isBn,
                    useBnDigits = useBnDigits,
                    onLoadChunks = { approveLargeChunkStream = true },
                    onStartDownload = { onStartBookDownload(activeSession.book) },
                    onPauseDownload = { onPauseBookDownload(activeSession.book.id) },
                )
            }

            loadError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = loadError!!,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isDarkUi) Color.White else MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { retryNonce++ },
                            shape = CircleShape,
                            modifier = Modifier.testTag("ebook_reader_retry_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                        }
                        FilledTonalButton(
                            onClick = { onStartBookDownload(activeSession.book) },
                            shape = CircleShape,
                        ) {
                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "ডাউনলোড" else "Download")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(onClick = onClose, shape = CircleShape) {
                        Text(if (isBn) "ফিরে যান" else "Go Back")
                    }
                }
            }

            isLoadingFile || (loadedContent == null && engineKind != ReaderEngineKind.DOWNLOAD_ONLY) -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 36.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    M3ExpressiveLoadingIndicator(size = 54.dp, contained = true)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = if (isBn) "$formatBadge বই লোড হচ্ছে..." else "Loading $formatBadge book...",
                        style = MaterialTheme.typography.titleSmall,
                        color = pageInkColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(10.dp))
                    M3ExpressiveLinearProgress(
                        progress = { downloadProgress },
                        modifier = Modifier.widthIn(max = 260.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    val pct = (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                    Text(
                        text = Formatters.digits("$pct%", useBnDigits),
                        style = MaterialTheme.typography.labelMedium,
                        color = pageMutedInk,
                    )
                }
            }

            loadedContent is LoadedBookContent.FallbackDownloadOnly -> {
                val fallback = loadedContent as LoadedBookContent.FallbackDownloadOnly
                DownloadOnlyFormatCard(
                    book = activeSession.book,
                    formatBadge = BookFormatSupport.formatDisplayBadge(fallback.format),
                    reason = if (isBn) fallback.reasonBn else fallback.reasonEn,
                    localFile = activeSession.localPdfFile,
                    downloadRecord = downloadRecord,
                    pageSurfaceColor = pageSurfaceColor,
                    pageInkColor = pageInkColor,
                    isBn = isBn,
                    useBnDigits = useBnDigits,
                    onStartDownload = { onStartBookDownload(activeSession.book) },
                    onPauseDownload = { onPauseBookDownload(activeSession.book.id) },
                    onExportBook = { onExportBook(activeSession.book) },
                    onOpenExternal = { file ->
                        runCatching {
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                file,
                            )
                            val mime = BookFormatSupport.mimeTypeForFormat(fallback.format)
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, mime)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, activeSession.book.title))
                        }.onFailure {
                            Toast.makeText(
                                context,
                                if (isBn) "এই ফাইল খোলার জন্য কোনো অ্যাপ পাওয়া যায়নি।" else "No app found on device to open this format.",
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                )
            }

            paginatedBook != null -> {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    contentPadding = PaddingValues(top = 86.dp, bottom = 84.dp, start = 10.dp, end = 10.dp),
                    modifier = Modifier.fillMaxSize(),
                ) { pageIdx ->
                    val page = paginatedBook.pages[pageIdx]
                    Surface(
                        color = pageSurfaceColor,
                        shape = RoundedCornerShape(18.dp),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                            .pointerInput(tapZonesEnabled, totalPages) {
                                detectTapGestures { offset ->
                                    val nx = (offset.x / size.width.toFloat().coerceAtLeast(1f))
                                    when {
                                        tapZonesEnabled && nx < 0.20f -> {
                                            if (currentPage > 0) {
                                                scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                                            }
                                        }
                                        tapZonesEnabled && nx > 0.80f -> {
                                            if (currentPage + 1 < totalPages) {
                                                scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                                            }
                                        }
                                        else -> showChrome = !showChrome
                                    }
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 22.dp, vertical = 20.dp),
                        ) {
                            if (page.chapterTitle.isNotBlank()) {
                                Text(
                                    text = page.chapterTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = pageMutedInk,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(12.dp))
                            }
                            page.paragraphs.forEachIndexed { idx, paragraph ->
                                if (paragraph.isBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                } else {
                                    val lineHeightSp = (fontSizeSp * 1.56f).sp
                                    Text(
                                        text = paragraph,
                                        color = pageInkColor,
                                        fontSize = fontSizeSp.sp,
                                        lineHeight = lineHeightSp,
                                        fontFamily = FontFamily.Serif,
                                        modifier = Modifier.padding(
                                            bottom = if (idx < page.paragraphs.lastIndex) 12.dp else 0.dp,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            cbzContent != null -> {
                var zoomScale by remember(cbzContent.zipFile.absolutePath) { mutableFloatStateOf(1f) }
                var panX by remember { mutableFloatStateOf(0f) }
                var panY by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(currentPage) {
                    zoomScale = 1f
                    panX = 0f
                    panY = 0f
                }

                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = zoomScale <= 1.04f,
                    pageSpacing = 12.dp,
                    contentPadding = PaddingValues(top = 82.dp, bottom = 78.dp, start = 8.dp, end = 8.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 3.8f)
                                zoomScale = nextScale
                                if (nextScale > 1.02f) {
                                    val maxPx = (size.width * (nextScale - 1f)) * 0.5f
                                    val maxPy = (size.height * (nextScale - 1f)) * 0.5f
                                    panX = (panX + pan.x).coerceIn(-maxPx, maxPx)
                                    panY = (panY + pan.y).coerceIn(-maxPy, maxPy)
                                } else {
                                    panX = 0f
                                    panY = 0f
                                }
                            }
                        },
                ) { pageIdx ->
                    val entryName = cbzContent.doc.entryNames[pageIdx]
                    var bitmap by remember(cbzContent.zipFile.absolutePath, entryName) {
                        mutableStateOf<Bitmap?>(null)
                    }
                    LaunchedEffect(cbzContent.zipFile.absolutePath, entryName) {
                        bitmap = withContext(Dispatchers.IO) {
                            EbookDocumentEngine.decodeCbzPageBitmap(
                                zipFile = cbzContent.zipFile,
                                entryName = entryName,
                                targetWidthPx = 1280,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panX
                                translationY = panY
                            }
                            .pointerInput(tapZonesEnabled, totalPages, zoomScale) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (zoomScale > 1.1f) {
                                            zoomScale = 1f; panX = 0f; panY = 0f
                                        } else {
                                            zoomScale = 2.0f
                                        }
                                    },
                                    onTap = { offset ->
                                        val nx = offset.x / size.width.toFloat().coerceAtLeast(1f)
                                        when {
                                            zoomScale <= 1.05f && tapZonesEnabled && nx < 0.20f && currentPage > 0 ->
                                                scope.launch { pagerState.animateScrollToPage(currentPage - 1) }
                                            zoomScale <= 1.05f && tapZonesEnabled && nx > 0.80f && currentPage + 1 < totalPages ->
                                                scope.launch { pagerState.animateScrollToPage(currentPage + 1) }
                                            else -> showChrome = !showChrome
                                        }
                                    },
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = bitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Comic page ${pageIdx + 1}",
                                contentScale = ContentScale.Fit,
                                colorFilter = colorFilter,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                        } else {
                            M3ExpressiveLoadingIndicator(size = 40.dp, contained = false)
                        }
                    }
                }
            }
        }

        // Top Floating Glass Bar
        AnimatedVisibility(
            visible = showChrome || engineKind == ReaderEngineKind.DOWNLOAD_ONLY || loadError != null || requiresLargeFileConfirm,
            enter = slideInVertically(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { -it } +
                fadeIn(tween(180, easing = BoooqdMotion.EmphasizedDecelerateEasing)),
            exit = slideOutVertically(tween(180, easing = BoooqdMotion.EmphasizedAccelerateEasing)) { -it } +
                fadeOut(tween(140, easing = BoooqdMotion.EmphasizedAccelerateEasing)),
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Surface(
                color = barContainer,
                contentColor = barContent,
                shadowElevation = 2.dp,
                border = boooqdGlassStroke(
                    borderColor = barBorderColor,
                    topHighlightColor = barTopHighlight,
                    width = 0.75.dp,
                ),
                modifier = Modifier.fillMaxWidth(),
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
                        modifier = Modifier.testTag("ebook_reader_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    ) {
                        Text(
                            text = activeSession.book.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = formatBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                            if (totalPages > 0) {
                                val pageLabel = if (isBn) {
                                    "পৃষ্ঠা ${Formatters.digits("${currentPage + 1} / $totalPages", true)}"
                                } else {
                                    "Page ${currentPage + 1} / $totalPages"
                                }
                                Text(
                                    text = pageLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barContent.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else if (activeSession.book.author.isNotBlank()) {
                                Text(
                                    text = activeSession.book.author,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = barContent.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val localUploadFile = activeSession.localPdfFile
                    if (activeSession.book.id.startsWith("local_") && localUploadFile != null && onUploadLocalBook != null) {
                        IconButton(
                            onClick = { onUploadLocalBook(localUploadFile, activeSession.book.title) },
                            modifier = Modifier.testTag("ebook_reader_upload_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = if (isBn) "লাইব্রেরিতে আপলোড করুন" else "Upload to Library",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    if (paginatedBook != null || totalPages > 0) {
                        IconButton(
                            onClick = { showTocSheet = true },
                            modifier = Modifier.testTag("ebook_reader_toc_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                contentDescription = if (isBn) "সূচিপত্র ও পৃষ্ঠা" else "Chapters & pages",
                            )
                        }
                    }

                    if (activeSession.isStreaming && !isCachedOffline && !activeSession.book.id.startsWith("local_")) {
                        IconButton(
                            onClick = { onSaveOffline(activeSession.book) },
                            enabled = !isSavingOffline,
                            modifier = Modifier.testTag("ebook_reader_save_offline_button"),
                        ) {
                            Icon(
                                imageVector = if (isCachedOffline) Icons.Outlined.DownloadDone else Icons.Outlined.CloudDownload,
                                contentDescription = if (isBn) "অফলাইনে সেভ করুন" else "Save offline",
                                tint = if (isSavingOffline) MaterialTheme.colorScheme.primary else barContent,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Controls Pill (for active Reflowable / CBZ reader)
        if (totalPages > 0 && loadedContent !is LoadedBookContent.FallbackDownloadOnly) {
            AnimatedVisibility(
                visible = showChrome,
                enter = slideInVertically(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { it } +
                    fadeIn(tween(180, easing = BoooqdMotion.EmphasizedDecelerateEasing)),
                exit = slideOutVertically(tween(180, easing = BoooqdMotion.EmphasizedAccelerateEasing)) { it } +
                    fadeOut(tween(140, easing = BoooqdMotion.EmphasizedAccelerateEasing)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
            ) {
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
                        if (paginatedBook != null) {
                            IconButton(
                                onClick = { fontSizeSp = (fontSizeSp - 1.5f).coerceAtLeast(13f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ebook_font_decrease"),
                            ) {
                                Icon(Icons.Outlined.TextDecrease, contentDescription = if (isBn) "ফন্ট ছোট করুন" else "Smaller text", tint = barContent)
                            }
                            RollingNumberText(
                                text = Formatters.digits("${fontSizeSp.roundToInt()}", useBnDigits),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = barContent,
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            IconButton(
                                onClick = { fontSizeSp = (fontSizeSp + 1.5f).coerceAtMost(26f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("ebook_font_increase"),
                            ) {
                                Icon(Icons.Outlined.TextIncrease, contentDescription = if (isBn) "ফন্ট বড় করুন" else "Larger text", tint = barContent)
                            }
                        } else {
                            RollingNumberText(
                                text = Formatters.digits("${currentPage + 1} / $totalPages", useBnDigits),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = barContent,
                                modifier = Modifier.padding(horizontal = 12.dp),
                            )
                        }

                        // Theme cycle pill
                        IconButton(
                            onClick = {
                                val next = when (readerTheme) {
                                    ReaderTheme.PAPER -> ReaderTheme.SEPIA
                                    ReaderTheme.SEPIA -> ReaderTheme.SLATE
                                    ReaderTheme.SLATE -> ReaderTheme.DARK
                                    ReaderTheme.DARK -> ReaderTheme.PAPER
                                }
                                onChangeReaderTheme(next)
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("ebook_theme_cycle"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Contrast,
                                contentDescription = if (isBn) "থিম বদলান" else "Cycle reading theme",
                                tint = if (isDarkUi) MaterialTheme.colorScheme.primary else barContent,
                            )
                        }

                        // Smart Dark inversion toggle
                        Surface(
                            onClick = {
                                val next = if (invertMode == PdfInvertMode.OFF) PdfInvertMode.SMART else PdfInvertMode.OFF
                                onChangeInvertMode(next)
                            },
                            shape = CircleShape,
                            color = if (invertMode != PdfInvertMode.OFF) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Text(
                                text = if (isBn) "ডার্ক" else "Dark",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (invertMode != PdfInvertMode.OFF) MaterialTheme.colorScheme.onPrimaryContainer else barContent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    // Chapters & Page Scrubber Modal Sheet
    if (showTocSheet && totalPages > 0) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var sliderPage by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
        ModalBottomSheet(
            onDismissRequest = { showTocSheet = false },
            sheetState = sheetState,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp),
            ) {
                Text(
                    text = if (isBn) "পৃষ্ঠা ও অধ্যায়" else "Pages & Chapters",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isBn) {
                            "পৃষ্ঠা ${Formatters.digits("${sliderPage.roundToInt() + 1} / $totalPages", true)}"
                        } else {
                            "Page ${sliderPage.roundToInt() + 1} / $totalPages"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Button(
                        onClick = {
                            val target = sliderPage.roundToInt().coerceIn(0, totalPages - 1)
                            showTocSheet = false
                            scope.launch { pagerState.scrollToPage(target) }
                        },
                        shape = CircleShape,
                    ) {
                        Text(if (isBn) "যান" else "Jump")
                    }
                }
                Slider(
                    value = sliderPage,
                    onValueChange = { sliderPage = it },
                    valueRange = 0f..(totalPages - 1).coerceAtLeast(1).toFloat(),
                    modifier = Modifier.fillMaxWidth(),
                )
                val tocItems = paginatedBook?.toc.orEmpty()
                if (tocItems.isNotEmpty()) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(280.dp),
                    ) {
                        items(tocItems, key = { "${it.chapterIndex}_${it.pageIndex}" }) { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        showTocSheet = false
                                        scope.launch { pagerState.scrollToPage(entry.pageIndex.coerceIn(0, totalPages - 1)) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (currentPage >= entry.pageIndex) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = Formatters.digits((entry.pageIndex + 1).toString(), useBnDigits),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LargeEbookChoiceCard(
    book: Book,
    formatBadge: String,
    sizeBytes: Long,
    downloadRecord: BookDownloadRecord?,
    isDarkUi: Boolean,
    pageSurfaceColor: Color,
    pageInkColor: Color,
    isBn: Boolean,
    useBnDigits: Boolean,
    onLoadChunks: () -> Unit,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = pageSurfaceColor,
            shape = RoundedCornerShape(24.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                ) {
                    Text(
                        text = "$formatBadge · ${Formatters.fileSize(sizeBytes, useBnDigits)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (isBn) "বড় ই-বুক ফাইল" else "Large Ebook File",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = pageInkColor,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (isBn) {
                        "এই $formatBadge ফাইলটি ৫০ এমবির বড়। আপনি চাঙ্ক আকারে রিডারে লোড করতে পারেন অথবা অফলাইনে পড়ার জন্য ডাউনলোড করতে পারেন।"
                    } else {
                        "This $formatBadge file is over 50 MB. Load it in safe Range chunks inside the reader, or download it directly for offline reading."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = pageInkColor.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                if (downloadRecord?.status == DownloadStatus.DOWNLOADING) {
                    Spacer(Modifier.height(14.dp))
                    val prog = if (downloadRecord.totalBytes > 0L) {
                        (downloadRecord.downloadedBytes.toFloat() / downloadRecord.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    M3ExpressiveLinearProgress(progress = { prog })
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onLoadChunks,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("large_ebook_load_chunks_button"),
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "রিডারে লোড করুন (চাঙ্ক স্ট্রিম)" else "Load in Reader (Range Chunks)")
                }
                Spacer(Modifier.height(10.dp))
                if (downloadRecord?.status == DownloadStatus.DOWNLOADING) {
                    OutlinedButton(
                        onClick = onPauseDownload,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "ডাউনলোড পজ করুন" else "Pause Download")
                    }
                } else {
                    FilledTonalButton(
                        onClick = onStartDownload,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("large_ebook_download_button"),
                    ) {
                        Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "অফলাইনের জন্য ডাউনলোড করুন" else "Download for Offline")
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadOnlyFormatCard(
    book: Book,
    formatBadge: String,
    reason: String,
    localFile: File?,
    downloadRecord: BookDownloadRecord?,
    pageSurfaceColor: Color,
    pageInkColor: Color,
    isBn: Boolean,
    useBnDigits: Boolean,
    onStartDownload: () -> Unit,
    onPauseDownload: () -> Unit,
    onExportBook: () -> Unit,
    onOpenExternal: (File) -> Unit,
) {
    val completedFile = remember(localFile, downloadRecord) {
        localFile?.takeIf { it.exists() && it.length() > 16L }
            ?: downloadRecord?.takeIf { it.status == DownloadStatus.COMPLETED }
                ?.localFilePath?.let(::File)?.takeIf { it.exists() && it.length() > 16L }
    }
    val isDownloading = downloadRecord?.status == DownloadStatus.DOWNLOADING
    val isPaused = downloadRecord?.status == DownloadStatus.PAUSED

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = pageSurfaceColor,
            shape = RoundedCornerShape(26.dp),
            shadowElevation = 6.dp,
            modifier = Modifier.widthIn(max = 440.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                    modifier = Modifier.size(58.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shape = CircleShape,
                ) {
                    val sizeText = if (book.sizeBytes > 0L) " · ${Formatters.fileSize(book.sizeBytes, useBnDigits)}" else ""
                    Text(
                        text = "$formatBadge$sizeText",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = pageInkColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = pageInkColor.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )

                if (isDownloading || isPaused) {
                    Spacer(Modifier.height(16.dp))
                    val prog = if (downloadRecord != null && downloadRecord.totalBytes > 0L) {
                        (downloadRecord.downloadedBytes.toFloat() / downloadRecord.totalBytes.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    M3ExpressiveLinearProgress(progress = { prog }, wavy = isDownloading)
                    Spacer(Modifier.height(6.dp))
                    if (downloadRecord != null) {
                        Text(
                            text = "${Formatters.fileSize(downloadRecord.downloadedBytes, useBnDigits)} / ${Formatters.fileSize(downloadRecord.totalBytes, useBnDigits)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = pageInkColor.copy(alpha = 0.7f),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                if (completedFile != null) {
                    Button(
                        onClick = { onOpenExternal(completedFile) },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_only_open_external_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "অন্য অ্যাপে খুলুন" else "Open Externally")
                    }
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onExportBook,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_only_export_button"),
                    ) {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "ডিভাইসে সেভ করুন" else "Save to Device")
                    }
                } else if (isDownloading) {
                    OutlinedButton(
                        onClick = onPauseDownload,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "ডাউনলোড পজ করুন" else "Pause Download")
                    }
                } else {
                    Button(
                        onClick = onStartDownload,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("download_only_download_button"),
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            when {
                                isPaused && isBn -> "ডাউনলোড চালিয়ে যান"
                                isPaused -> "Resume Download"
                                isBn -> "ফাইল ডাউনলোড করুন"
                                else -> "Download $formatBadge"
                            },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onExportBook,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "ডাউনলোড ও সেভ করুন" else "Download & Save to Device")
                    }
                }
            }
        }
    }
}
