package com.example.openshelf.ui.reader

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flare
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.PanTool
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.BuildConfig
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.PdfMarkupTool
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

/**
 * Full-Featured Native Teacher Notepad Workspace inspired by BookvoidBd `TeacherNotebookSheet`:
 * - Docked resizable split sheet (or expanded Full-Page Studio) with `BackHandler`
 * - 3 Views: Continuous Paper Canvas Stream, Active Page Notes List, All Pages Cross-Search
 * - Undo/Redo stack, Pen/Fountain/Marker/Shapes/Partial Eraser/Lasso/Laser, Apple Color Picker,
 *   Study Note & Checklist Composer (with Templates, Math Symbols, & Voice Dictation), TTS Read Aloud,
 *   Paper & Studio Customizer, Extra Fresh Sheets, and 2x PNG / Markdown Export.
 */
@Composable
fun TeacherNotebookSheet(
    bookTitle: String,
    bookAuthor: String,
    currentPdfPage: Int,
    totalPdfPages: Int,
    extraPages: Int,
    notebookMarks: List<PageMark>,
    prefs: NotebookWorkspacePrefs,
    readerTheme: ReaderTheme,
    lang: AppLang,
    useBnDigits: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onAddMark: (PageMark) -> Unit,
    onUpdateMark: (PageMark) -> Unit,
    onEraseStep: (pageIndex: Int, prev: PageMarkPoint, curr: PageMarkPoint, radiusNorm: Float) -> Unit,
    onDeleteMark: (String) -> Unit,
    onClearSheet: (Int) -> Unit,
    onAddExtraPage: () -> Unit,
    onUpdatePrefs: (NotebookWorkspacePrefs) -> Unit,
    onJumpPdfToPage: (Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val glass = LocalBoooqdGlass.current

    var isFullPage by remember { mutableStateOf(false) }
    var followPdf by remember { mutableStateOf(true) }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Canvas, 1=Notes, 2=Search
    var activeSheetPage by remember { mutableIntStateOf(currentPdfPage.coerceAtLeast(0)) }

    var activeTool by remember { mutableStateOf(PdfMarkupTool.PEN) }
    var activeColorArgb by remember { mutableLongStateOf(0xFF1D4ED8) }
    var activeOpacity by remember { mutableFloatStateOf(1f) }
    var strokeLevel by remember { mutableIntStateOf(1) }
    var activeShapeMenuOpen by remember { mutableStateOf(false) }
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

    var showColorPicker by remember { mutableStateOf(false) }
    var showCustomizer by remember { mutableStateOf(false) }
    var showComposer by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val totalSheets = (totalPdfPages + extraPages).coerceAtLeast(1)
    val sheetListState = rememberLazyListState(initialFirstVisibleItemIndex = activeSheetPage.coerceIn(0, totalSheets - 1))

    // Lazy, lifecycle-safe TTS engine for Read Aloud on note cards
    var ttsInstance by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsDisposed by remember { mutableStateOf(false) }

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
    fun speak(text: String) {
        val clean = text.trim()
        if (clean.isEmpty() || ttsDisposed) return
        val existing = ttsInstance
        if (existing != null) {
            if (ttsReady) {
                runCatching { existing.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "note_${System.currentTimeMillis()}") }
            } else {
                Toast.makeText(context, if (isBn) "ভয়েস ইঞ্জিন প্রস্তুত হচ্ছে" else "Preparing speech engine…", Toast.LENGTH_SHORT).show()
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
                        created?.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "note_${System.currentTimeMillis()}")
                    }
                }
            }
            ttsInstance = created
        }.onFailure {
            Toast.makeText(context, if (isBn) "ভয়েস ইঞ্জিন পাওয়া যায়নি" else "Speech engine unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    // Voice Dictation via system Speech Recognizer Intent (no runtime RECORD_AUDIO needed)
    var voiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) voiceCallback?.invoke(spoken)
        }
        voiceCallback = null
    }
    fun launchVoice(cb: (String) -> Unit) {
        voiceCallback = cb
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isBn) "bn-BD" else Locale.getDefault().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (isBn) "নোট বলুন…" else "Speak your note…")
        }
        runCatching { voiceLauncher.launch(intent) }.onFailure {
            Toast.makeText(context, if (isBn) "ভয়েস ইনপুট পাওয়া যায়নি" else "Voice input unavailable on this device", Toast.LENGTH_SHORT).show()
        }
    }

    // Sync active sheet with PDF viewport when followPdf is enabled
    LaunchedEffect(currentPdfPage, followPdf, totalSheets) {
        if (followPdf && currentPdfPage in 0 until totalSheets) {
            activeSheetPage = currentPdfPage
            if (activeTab == 0) {
                sheetListState.animateScrollToItem(currentPdfPage)
            }
        }
    }

    BackHandler {
        when {
            showColorPicker -> showColorPicker = false
            showCustomizer -> showCustomizer = false
            showComposer -> showComposer = false
            editingMarkId != null -> attemptExitInlineEdit { clearInlineEditState() }
            isFullPage -> isFullPage = false
            else -> attemptExitInlineEdit(onClose)
        }
    }

    val surfaceColors = remember(prefs.paperTint, readerTheme, prefs.highContrast) {
        NotebookGeometry.resolvePaperColors(prefs.paperTint, readerTheme, prefs.highContrast)
    }

    val marksByPage = remember(notebookMarks) { notebookMarks.groupBy { it.pageIndex } }
    val activePageMarks = marksByPage[activeSheetPage].orEmpty()

    val heightModifier = if (isFullPage) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxWidth()
            .fillMaxHeight(prefs.sheetHeightFraction.coerceIn(0.35f, 0.9f))
    }

    Surface(
        shape = if (isFullPage) RoundedCornerShape(0.dp) else RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = glass.sheetBg,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = if (isFullPage) null else boooqdGlassStroke(),
        modifier = modifier
            .then(heightModifier)
            .testTag("teacher_notebook_sheet"),
    ) {
        Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
            // Drag resize handle (when docked)
            if (!isFullPage) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp)
                        .pointerInput(prefs) {
                            detectVerticalDragGestures { change, dragAmount ->
                                change.consume()
                                val deltaFraction = -dragAmount / with(density) { 640.dp.toPx() }
                                val next = (prefs.sheetHeightFraction + deltaFraction).coerceIn(0.36f, 0.90f)
                                onUpdatePrefs(prefs.copy(sheetHeightFraction = next))
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Outlined.DragHandle,
                        contentDescription = if (isBn) "নোটবুক ছোট-বড় করুন" else "Resize notebook height",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    )
                }
            }

            // Header bar: Follow pill, Sheet Stepper, Undo/Redo, Fullscreen, Customizer, Export, Close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        onClick = { followPdf = !followPdf },
                        shape = RoundedCornerShape(99.dp),
                        color = if (followPdf) MaterialTheme.colorScheme.primaryContainer else glass.pillBg,
                        border = boooqdGlassStroke(width = 0.75.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("notebook_follow_toggle"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Icon(
                                if (followPdf) Icons.Outlined.Link else Icons.Outlined.LinkOff,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = Formatters.digits("${activeSheetPage + 1}/$totalSheets", useBnDigits),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            followPdf = false
                            val prev = (activeSheetPage - 1).coerceAtLeast(0)
                            activeSheetPage = prev
                            scope.launch { sheetListState.animateScrollToItem(prev) }
                        },
                        enabled = activeSheetPage > 0,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "Previous sheet")
                    }
                    IconButton(
                        onClick = {
                            followPdf = false
                            val next = (activeSheetPage + 1).coerceAtMost(totalSheets - 1)
                            activeSheetPage = next
                            scope.launch { sheetListState.animateScrollToItem(next) }
                        },
                        enabled = activeSheetPage < totalSheets - 1,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Next sheet")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onUndo, enabled = canUndo, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = if (isBn) "আনডু" else "Undo")
                    }
                    IconButton(onClick = onRedo, enabled = canRedo, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.AutoMirrored.Outlined.Redo, contentDescription = if (isBn) "রিডু" else "Redo")
                    }
                    IconButton(
                        onClick = { showCustomizer = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("notebook_customizer_button"),
                    ) {
                        Icon(Icons.Outlined.Tune, contentDescription = if (isBn) "পেপার সেটিংস" else "Paper settings")
                    }
                    IconButton(
                        onClick = { showExportDialog = true },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("notebook_export_button"),
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = if (isBn) "এক্সপোর্ট" else "Export")
                    }
                    IconButton(
                        onClick = { isFullPage = !isFullPage },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("notebook_fullscreen_button"),
                    ) {
                        Icon(
                            if (isFullPage) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                            contentDescription = if (isBn) "ফুলস্ক্রিন" else "Toggle full page",
                        )
                    }
                    IconButton(
                        onClick = { attemptExitInlineEdit(onClose) },
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("notebook_close_button"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close notebook")
                    }
                }
            }

            // View Mode Tabs: Canvas / Notes / All Pages
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val noteCount = activePageMarks.count { !it.text.isNullOrBlank() }
                listOf(
                    if (isBn) "ক্যানভাস" else "Canvas",
                    if (isBn) "নোট (${Formatters.digits(noteCount.toString(), useBnDigits)})" else "Notes ($noteCount)",
                    if (isBn) "সব পাতা" else "All Pages",
                ).forEachIndexed { idx, title ->
                    BoooqdFilterChip(
                        selected = activeTab == idx,
                        onClick = {
                            if (activeTab != idx) {
                                attemptExitInlineEdit {
                                    clearInlineEditState()
                                    activeTab = idx
                                }
                            }
                        },
                        fillWidth = true,
                        label = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        modifier = Modifier.weight(1f).testTag("notebook_tab_$idx"),
                    )
                }
            }

            // Main Workspace Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = { BoooqdMotion.fadeThrough() },
                    label = "notebook_tab_content",
                    modifier = Modifier.fillMaxSize(),
                ) { tab ->
                when (tab) {
                    0 -> {
                        val isScrollTool = activeTool == PdfMarkupTool.SCROLL
                        LazyColumn(
                            state = sheetListState,
                            userScrollEnabled = isScrollTool,
                            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 92.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(totalSheets, key = { it }) { pageIdx ->
                                NotebookCanvasSheet(
                                    pageIndex = pageIdx,
                                    totalPdfPages = totalPdfPages,
                                    pageMarks = marksByPage[pageIdx].orEmpty(),
                                    paperStyle = prefs.paperStyle,
                                    surfaceColors = surfaceColors,
                                    activeTool = activeTool,
                                    activeColorArgb = activeColorArgb,
                                    activeOpacity = activeOpacity,
                                    strokeLevel = strokeLevel,
                                    fontScale = prefs.fontScale.scale,
                                    stylusOnly = prefs.stylusOnly,
                                    smartShapes = prefs.smartShapes,
                                    editingMarkId = editingMarkId,
                                    lang = lang,
                                    onAddMark = onAddMark,
                                    onUpdateMark = onUpdateMark,
                                    onEraseStep = { p0, p1, r -> onEraseStep(pageIdx, p0, p1, r) },
                                    onDeleteMark = onDeleteMark,
                                    onStartEdit = { nextId ->
                                        attemptExitInlineEdit {
                                            inlineEditDirty = false
                                            inlineEditDraft = ""
                                            editingMarkId = nextId
                                        }
                                    },
                                    onStopEdit = { attemptExitInlineEdit { clearInlineEditState() } },
                                    onSpeakText = ::speak,
                                    onCopyText = { txt ->
                                        clipboard.setText(AnnotatedString(txt))
                                        Toast.makeText(context, if (isBn) "কপি হয়েছে" else "Copied", Toast.LENGTH_SHORT).show()
                                    },
                                    onVisiblePageCue = { activeSheetPage = pageIdx },
                                    onNoteDraftChanged = { dirty, draft ->
                                        inlineEditDirty = dirty
                                        inlineEditDraft = draft
                                    },
                                )
                            }
                            item(key = "add_extra_sheet") {
                                OutlinedButton(
                                    onClick = {
                                        onAddExtraPage()
                                        activeSheetPage = totalSheets
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("add_extra_sheet_button"),
                                ) {
                                    Icon(
                                        Icons.Outlined.Add,
                                        null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "অতিরিক্ত সাদা পাতা যোগ করুন" else "Add Fresh Blank Sheet")
                                }
                            }
                        }

                        // Floating Tool Dock + Inline Shape Picker + Quick Ink Bar
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            AnimatedVisibility(
                                visible = activeShapeMenuOpen,
                                enter = BoooqdMotion.expandPanelEnter(),
                                exit = BoooqdMotion.collapsePanelExit(),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = glass.barBg,
                                    border = boooqdGlassStroke(),
                                    shadowElevation = 4.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        listOf(
                                            PdfMarkupTool.ARROW to (if (isBn) "তীর" else "Arrow"),
                                            PdfMarkupTool.LINE to (if (isBn) "রেখা" else "Line"),
                                            PdfMarkupTool.RECT to (if (isBn) "বর্গ" else "Box"),
                                            PdfMarkupTool.CIRCLE to (if (isBn) "বৃত্ত" else "Circle"),
                                            PdfMarkupTool.TRIANGLE to (if (isBn) "ত্রিভুজ" else "Tri"),
                                        ).forEach { (tool, lbl) ->
                                            BoooqdFilterChip(
                                                selected = activeTool == tool,
                                                onClick = {
                                                    activeTool = tool
                                                    activeShapeMenuOpen = false
                                                },
                                                label = { Text(lbl) },
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = glass.barBg,
                                shadowElevation = 6.dp,
                                border = boooqdGlassStroke(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DockToolChip(Icons.Outlined.PanTool, if (isBn) "স্ক্রল" else "Scroll", activeTool == PdfMarkupTool.SCROLL) {
                                        activeTool = PdfMarkupTool.SCROLL
                                    }
                                    DockToolChip(Icons.Outlined.Edit, if (isBn) "কলম" else "Pen", activeTool == PdfMarkupTool.PEN) {
                                        activeTool = PdfMarkupTool.PEN
                                    }
                                    DockToolChip(Icons.Outlined.HistoryEdu, if (isBn) "ফাউন্টেন" else "Fountain", activeTool == PdfMarkupTool.FOUNTAIN) {
                                        activeTool = PdfMarkupTool.FOUNTAIN
                                    }
                                    DockToolChip(Icons.Outlined.Highlight, if (isBn) "মার্কার" else "Marker", activeTool == PdfMarkupTool.MARKER) {
                                        activeTool = PdfMarkupTool.MARKER
                                    }
                                    DockToolChip(Icons.Outlined.AutoFixHigh, if (isBn) "ইরেজার" else "Eraser", activeTool == PdfMarkupTool.ERASER) {
                                        activeTool = PdfMarkupTool.ERASER
                                    }
                                    val isShapeActive = activeTool in listOf(
                                        PdfMarkupTool.ARROW, PdfMarkupTool.LINE, PdfMarkupTool.RECT, PdfMarkupTool.CIRCLE, PdfMarkupTool.TRIANGLE,
                                    )
                                    DockToolChip(Icons.Outlined.Architecture, if (isBn) "শেপ" else "Shapes", isShapeActive || activeShapeMenuOpen) {
                                        activeShapeMenuOpen = !activeShapeMenuOpen
                                    }
                                    DockToolChip(Icons.Outlined.Gesture, if (isBn) "মুভ" else "Lasso", activeTool == PdfMarkupTool.LASSO) {
                                        activeTool = PdfMarkupTool.LASSO
                                    }
                                    DockToolChip(Icons.Outlined.Flare, if (isBn) "লেজার" else "Laser", activeTool == PdfMarkupTool.LASER) {
                                        activeTool = PdfMarkupTool.LASER
                                    }
                                    DockToolChip(Icons.Outlined.NoteAdd, if (isBn) "নোট" else "Note", false) {
                                        showComposer = true
                                    }

                                    // Apple Color Well Pill
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(Color(activeColorArgb))
                                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                            .clickable { showColorPicker = true }
                                            .testTag("notebook_color_well"),
                                    )

                                    IconButton(
                                        onClick = { showClearDialog = true },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteSweep,
                                            contentDescription = if (isBn) "পাতা মুছুন" else "Clear sheet",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        val textMarks = activePageMarks.filter { !it.text.isNullOrBlank() }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isBn) "পাতা ${activeSheetPage + 1}-এর নোটসমূহ" else "Notes on Sheet ${activeSheetPage + 1}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Button(
                                    onClick = { showComposer = true },
                                    shape = CircleShape,
                                ) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "নতুন নোট" else "Add Note")
                                }
                            }

                            if (textMarks.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = if (isBn) "এই পাতায় কোনো টেক্সট নোট নেই।" else "No text notes on this sheet yet.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(textMarks, key = { it.id }) { mark ->
                                        BoooqdGlassSurface(
                                            shape = RoundedCornerShape(16.dp),
                                            tone = BoooqdGlassTone.CARD,
                                            borderColor = if (mark.keyCard) Color(0xFFF59E0B) else glass.border,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        if (mark.keyCard) {
                                                            Icon(Icons.Filled.Star, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                                                        }
                                                        Text(
                                                            text = if (mark.kind == PageMarkKind.STICKY) "Sticky" else "Note",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                    }
                                                    Row {
                                                        IconButton(onClick = { speak(mark.text.orEmpty()) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = "Speak", modifier = Modifier.size(18.dp))
                                                        }
                                                        IconButton(
                                                            onClick = {
                                                                clipboard.setText(AnnotatedString(mark.text.orEmpty()))
                                                                Toast.makeText(context, if (isBn) "কপি হয়েছে" else "Copied", Toast.LENGTH_SHORT).show()
                                                            },
                                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                                        ) {
                                                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(17.dp))
                                                        }
                                                        IconButton(onClick = { onDeleteMark(mark.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = mark.text.orEmpty(),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        val activePages = remember(marksByPage, searchQuery) {
                            val q = searchQuery.trim().lowercase()
                            marksByPage.entries
                                .sortedBy { it.key }
                                .mapNotNull { (pIdx, list) ->
                                    val texts = list.mapNotNull { it.text?.trim() }.filter { it.isNotEmpty() }
                                    val matches = q.isEmpty() ||
                                        texts.any { it.lowercase().contains(q) } ||
                                        "page ${pIdx + 1}".contains(q)
                                    if (!matches) null else Triple(pIdx, list.size, texts.firstOrNull().orEmpty())
                                }
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                                placeholder = {
                                    Text(if (isBn) "নোটবুকের সব পাতায় খুঁজুন…" else "Search across all notebook sheets…")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (activePages.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isBn) "কোনো চিহ্নিত পাতা পাওয়া যায়নি।" else "No annotated sheets found.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(activePages, key = { it.first }) { (pIdx, count, preview) ->
                                        BoooqdGlassSurface(
                                            onClick = {
                                                followPdf = false
                                                activeSheetPage = pIdx
                                                activeTab = 0
                                                if (pIdx < totalPdfPages) onJumpPdfToPage(pIdx)
                                                scope.launch { sheetListState.scrollToItem(pIdx) }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            tone = BoooqdGlassTone.SUBTLE,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = if (isBn) "পাতা ${pIdx + 1}" else "Sheet ${pIdx + 1}",
                                                        style = MaterialTheme.typography.titleSmall,
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                    Text(
                                                        text = preview.ifBlank {
                                                            if (isBn) "$count টি আঁকা/চিহ্ন" else "$count sketches & marks"
                                                        },
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold,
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
        }
    }

    // Sub-sheets & Dialogs
    if (showColorPicker) {
        PdfAppleColorPickerSheet(
            selectedColorArgb = activeColorArgb,
            opacity = activeOpacity,
            strokeWidthLevel = strokeLevel,
            customPaletteArgb = prefs.customPaletteArgb,
            showStrokeSizes = true,
            showOpacitySlider = true,
            lang = lang,
            onSelectColor = { activeColorArgb = it },
            onChangeOpacity = { activeOpacity = it },
            onChangeStrokeLevel = { strokeLevel = it },
            onToggleCustomSwatch = { color ->
                val list = prefs.customPaletteArgb.toMutableList()
                val idx = list.indexOfFirst { (it and 0xFFFFFFL) == (color and 0xFFFFFFL) }
                if (idx >= 0) list.removeAt(idx) else list.add(0, color)
                onUpdatePrefs(prefs.copy(customPaletteArgb = list.take(12)))
            },
            onDismiss = { showColorPicker = false },
        )
    }

    if (showCustomizer) {
        NotebookStudioCustomizerSheet(
            prefs = prefs,
            lang = lang,
            onUpdatePrefs = onUpdatePrefs,
            onDismiss = { showCustomizer = false },
        )
    }

    if (showComposer) {
        NotebookNoteComposerDialog(
            initialText = "",
            lang = lang,
            onLaunchVoiceDictation = ::launchVoice,
            onConfirm = { txt, isSticky, tintArgb, keyCard ->
                val noteMark = PageMark(
                    id = UUID.randomUUID().toString(),
                    pageIndex = activeSheetPage,
                    scope = "notebook",
                    kind = if (isSticky) PageMarkKind.STICKY else PageMarkKind.TEXT,
                    colorArgb = tintArgb,
                    rect = PageMarkRect(0.10f, 0.14f, 0.56f, 0.16f),
                    text = txt,
                    keyCard = keyCard,
                )
                onAddMark(noteMark)
                showComposer = false
            },
            onDismiss = { showComposer = false },
        )
    }

    if (showExportDialog) {
        NotebookExportDialog(
            pageIndex = activeSheetPage,
            lang = lang,
            onExportPagePng = {
                scope.launch {
                    runCatching {
                        val file = withContext(Dispatchers.IO) {
                            val bmp = AnnotationCanvasRenderer.renderExportBitmap(
                                baseBitmap = null,
                                marks = activePageMarks,
                                paperSurface = surfaceColors,
                                paperStyle = prefs.paperStyle,
                                targetWidthPx = 1600,
                            )
                            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                            val outFile = File(exportDir, "notebook_sheet_${activeSheetPage + 1}.png")
                            FileOutputStream(outFile).use { fos ->
                                bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 96, fos)
                            }
                            bmp.recycle()
                            outFile
                        }
                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, bookTitle))
                    }.onFailure {
                        Toast.makeText(context, it.message ?: "Export failed", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onShareMarkdownGuide = {
                val md = NotebookGeometry.buildNotebookMarkdown(bookTitle, bookAuthor, notebookMarks)
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/markdown"
                    putExtra(Intent.EXTRA_SUBJECT, "$bookTitle - Study Guide")
                    putExtra(Intent.EXTRA_TEXT, md)
                }
                context.startActivity(Intent.createChooser(sendIntent, bookTitle))
            },
            onCopyMarkdownGuide = {
                val md = NotebookGeometry.buildNotebookMarkdown(bookTitle, bookAuthor, notebookMarks)
                clipboard.setText(AnnotatedString(md))
                Toast.makeText(context, if (isBn) "স্টাডি গাইড কপি হয়েছে" else "Study guide copied", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showExportDialog = false },
        )
    }

    if (showClearDialog) {
        ConfirmClearSheetDialog(
            pageIndex = activeSheetPage,
            lang = lang,
            onConfirm = { onClearSheet(activeSheetPage) },
            onDismiss = { showClearDialog = false },
        )
    }

    pendingInlineExitAction?.let { proceed ->
        val editingMark = editingMarkId?.let { id -> notebookMarks.firstOrNull { it.id == id } }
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
private fun DockToolChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 9.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp),
            )
            if (selected) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}
