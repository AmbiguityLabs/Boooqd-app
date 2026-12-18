package com.example.openshelf.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BooklistCandidateSource
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BooklistMultiAssignDialog
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.GooeyPlusActionCluster
import com.example.openshelf.ui.components.GooeySubAction
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

private data class LibraryIconTabSpec(
    val feedId: LibraryFeedId,
    val id: String,
    val cdEn: String,
    val cdBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val count: Int,
)

@Composable
fun LibraryScreen(
    state: OpenShelfUiState,
    onSelectBook: (Book) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onSaveBooklist: (existingId: String?, name: String, desc: String, accentTone: String, orderedBooks: List<Book>) -> Unit,
    onBooklistSearchQueryChange: (String) -> Unit,
    onOpenUpload: () -> Unit,
    onClearHistory: () -> Unit,
    onToggleCollectionBooks: (collectionId: String, books: List<Book>) -> Unit = { _, _ -> },
    onAddBooksToCollections: (collectionIds: Set<String>, books: List<Book>) -> Unit = { colIds, books ->
        colIds.forEach { id -> onToggleCollectionBooks(id, books) }
    },
    onRemoveBooksFromCollection: (collectionId: String, bookIds: Set<String>) -> Unit = { _, _ -> },
    onCreateCollectionWithBooks: (name: String, books: List<Book>) -> Unit = { _, _ -> },
    onReorderCollectionBooks: (collectionId: String, orderedBookIds: List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (collectionId: String, newName: String) -> Unit = { _, _ -> },
    onDeleteCollection: (collectionId: String) -> Unit = {},
    onPauseDownload: (String) -> Unit = {},
    onResumeDownload: (Book) -> Unit = {},
    onDeleteDownload: (String) -> Unit = {},
    onExportDownload: (Book) -> Unit = {},
    onReadOffline: (Book) -> Unit = onSelectBook,
    requestedFeedId: LibraryFeedId? = null,
    onConsumeRequestedFeed: () -> Unit = {},
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current

    val baseVisibleFeeds = state.prefs.feedPrefs.visibleLibraryFeeds
    val visibleFeeds = remember(baseVisibleFeeds, requestedFeedId, state.isOffline) {
        if ((requestedFeedId == LibraryFeedId.DOWNLOADS || state.isOffline) && LibraryFeedId.DOWNLOADS !in baseVisibleFeeds) {
            baseVisibleFeeds + LibraryFeedId.DOWNLOADS
        } else {
            baseVisibleFeeds
        }
    }
    var selectedFeedId by remember { mutableStateOf(state.prefs.feedPrefs.defaultLibraryFeed) }
    LaunchedEffect(visibleFeeds) {
        if (selectedFeedId !in visibleFeeds) {
            selectedFeedId = visibleFeeds.firstOrNull() ?: LibraryFeedId.BOOKLISTS
        }
    }
    LaunchedEffect(requestedFeedId) {
        if (requestedFeedId != null) {
            selectedFeedId = requestedFeedId
            onConsumeRequestedFeed()
        }
    }

    var builderCollection by remember { mutableStateOf<BookCollection?>(null) }
    var showBuilderDialog by remember { mutableStateOf(false) }
    var quickAssignBook by remember { mutableStateOf<Book?>(null) }
    var workspaceTargetCollectionId by remember { mutableStateOf<String?>(null) }
    var workspaceInitialTab by remember { mutableIntStateOf(0) }
    var showMultiAssignDialog by remember { mutableStateOf(false) }
    var gooeyExpanded by remember { mutableStateOf(false) }
    var colScope by remember { mutableStateOf("all") } // all, mine, public
    var colKind by remember { mutableStateOf("all") }
    val booksInAnyListIds = remember(state.localCollections) {
        BooklistAssignmentLogic.booksInAnyListIds(state.localCollections)
    }

    val listStates = remember { LibraryFeedId.entries.associateWith { androidx.compose.foundation.lazy.LazyListState() } }
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val libraryTitle = if (isBn) "লাইব্রেরি" else "Library"

    LaunchedEffect(selectedFeedId, isBn) {
        val activeList = listStates[selectedFeedId] ?: return@LaunchedEffect
        snapshotFlow { activeList.firstVisibleItemIndex to activeList.firstVisibleItemScrollOffset }
            .collectLatest { (idx, off) ->
                val fraction = if (idx > 0) 1f else (off / 160f).coerceIn(0f, 1f)
                scrollCollapse?.reportScroll(OpenShelfTab.LIBRARY, libraryTitle, fraction)
            }
    }

    val allCols = remember(state.localCollections, state.publicCollections) {
        (state.localCollections + state.publicCollections).distinctBy { it.id }
    }

    val mergedDownloads = remember(
        state.downloadRecords,
        state.cachedPdfIds,
        state.cachedPdfSizes,
        state.allCachedBooks,
        state.myUploads,
        state.trendingBooks,
        state.newestBooks,
        state.homeFeedBooks,
        state.bookmarks,
        state.history,
        state.browseResults,
        state.readingProgress,
    ) {
        val lookupPool = LinkedHashMap<String, Book>().apply {
            (state.allCachedBooks + state.myUploads + state.trendingBooks + state.newestBooks +
                state.homeFeedBooks + state.bookmarks + state.history + state.browseResults).forEach { b ->
                put(b.id, b)
            }
            state.readingProgress.forEach { prog ->
                if (!containsKey(prog.bookId)) {
                    put(
                        prog.bookId,
                        Book(
                            id = prog.bookId,
                            title = prog.bookTitle,
                            author = prog.bookAuthor,
                            category = "",
                            coverUrl = prog.coverUrl,
                            pages = prog.totalPages,
                        ),
                    )
                }
            }
        }
        val byId = LinkedHashMap<String, BookDownloadRecord>()
        state.downloadRecords.forEach { (bookId, rec) ->
            val resolvedBook = lookupPool[bookId]
            val diskBytes = state.cachedPdfSizes[bookId] ?: 0L
            val enrichedBook = if (resolvedBook != null && (rec.book.title.startsWith("Book #") || rec.book.author.isBlank())) {
                resolvedBook
            } else {
                rec.book
            }
            val resolvedDownloaded = maxOf(rec.downloadedBytes, if (rec.status == DownloadStatus.COMPLETED) diskBytes else 0L)
            byId[bookId] = rec.copy(
                book = enrichedBook,
                downloadedBytes = resolvedDownloaded,
                totalBytes = maxOf(rec.totalBytes, resolvedDownloaded, enrichedBook.sizeBytes),
            )
        }
        state.cachedPdfIds.forEach { bookId ->
            val diskBytes = state.cachedPdfSizes[bookId] ?: 0L
            val existing = byId[bookId]
            if (existing == null) {
                val book = lookupPool[bookId] ?: Book(
                    id = bookId,
                    title = "Book #$bookId",
                    author = "",
                    category = "",
                    sizeBytes = diskBytes,
                )
                val size = maxOf(diskBytes, book.sizeBytes)
                byId[bookId] = BookDownloadRecord(
                    book = book,
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = size,
                    totalBytes = size,
                )
            } else if (existing.status != DownloadStatus.COMPLETED && diskBytes > 0L) {
                byId[bookId] = existing.copy(
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = diskBytes,
                    totalBytes = maxOf(existing.totalBytes, diskBytes),
                )
            }
        }
        byId.values.sortedWith(
            compareBy<BookDownloadRecord> {
                when (it.status) {
                    DownloadStatus.DOWNLOADING -> 0
                    DownloadStatus.QUEUED -> 1
                    DownloadStatus.PAUSED -> 2
                    DownloadStatus.FAILED -> 3
                    DownloadStatus.COMPLETED -> 4
                }
            }.thenByDescending { it.updatedAtMillis }
        )
    }

    val iconTabs = remember(
        visibleFeeds,
        allCols.size,
        state.readingProgress.size,
        state.bookmarks.size,
        state.history.size,
        state.myUploads.size,
        mergedDownloads.size,
    ) {
        visibleFeeds.map { feedId ->
            when (feedId) {
                LibraryFeedId.BOOKLISTS -> LibraryIconTabSpec(feedId, "booklists", "Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, allCols.size)
                LibraryFeedId.READING -> LibraryIconTabSpec(feedId, "reading", "Continue Reading", "চলমান পড়া", Icons.Filled.AutoStories, Icons.Outlined.AutoStories, state.readingProgress.size)
                LibraryFeedId.BOOKMARKS -> LibraryIconTabSpec(feedId, "bookmarks", "Bookmarks", "বুকমার্ক", Icons.Filled.Bookmarks, Icons.Outlined.Bookmarks, state.bookmarks.size)
                LibraryFeedId.HISTORY -> LibraryIconTabSpec(feedId, "history", "History", "ইতিহাস", Icons.Filled.History, Icons.Outlined.History, state.history.size)
                LibraryFeedId.UPLOADS -> LibraryIconTabSpec(feedId, "uploads", "Uploads", "আমার আপলোড", Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload, state.myUploads.size)
                LibraryFeedId.DOWNLOADS -> LibraryIconTabSpec(feedId, "downloads", "Downloads", "ডাউনলোড", Icons.Filled.DownloadDone, Icons.Outlined.DownloadForOffline, mergedDownloads.size)
            }
        }
    }

    val activeSpec = iconTabs.firstOrNull { it.feedId == selectedFeedId } ?: iconTabs.first()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Clean Library Hero Header + Live Summary + Primary Action
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "আমার লাইব্রেরি" else "Your Library",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        val summaryParts = buildList {
                            add(
                                if (isBn) "${Formatters.number(allCols.size, bnDigits)} বুকলিস্ট"
                                else "${allCols.size} lists",
                            )
                            if (state.readingProgress.isNotEmpty()) {
                                add(
                                    if (isBn) "${Formatters.number(state.readingProgress.size, bnDigits)} চলমান"
                                    else "${state.readingProgress.size} reading",
                                )
                            }
                            if (state.bookmarks.isNotEmpty()) {
                                add(
                                    if (isBn) "${Formatters.number(state.bookmarks.size, bnDigits)} সংরক্ষিত"
                                    else "${state.bookmarks.size} saved",
                                )
                            }
                        }.joinToString(" · ")
                        Text(
                            text = summaryParts,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = {
                            builderCollection = null
                            onBooklistSearchQueryChange("")
                            showBuilderDialog = true
                        },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("library_new_collection"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "নতুন লিস্ট" else "New List",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }

                // Clear, Readable Labeled Section Pills (no cryptic icon-only tabs)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    iconTabs.forEachIndexed { idx, spec ->
                        val active = selectedFeedId == spec.feedId
                        val interaction = remember { MutableInteractionSource() }
                        val containerColor by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            animationSpec = BoooqdMotion.moveTween(180),
                            label = "lib_pill_bg_$idx",
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (active) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = BoooqdMotion.moveTween(180),
                            label = "lib_pill_fg_$idx",
                        )
                        val labelText = when (spec.feedId) {
                            LibraryFeedId.BOOKLISTS -> if (isBn) "বুকলিস্ট" else "Lists"
                            LibraryFeedId.READING -> if (isBn) "চলমান" else "Reading"
                            LibraryFeedId.BOOKMARKS -> if (isBn) "বুকমার্ক" else "Saved"
                            LibraryFeedId.HISTORY -> if (isBn) "ইতিহাস" else "History"
                            LibraryFeedId.UPLOADS -> if (isBn) "আপলোড" else "Uploads"
                            LibraryFeedId.DOWNLOADS -> if (isBn) "অফলাইন" else "Offline"
                        }
                        Surface(
                            onClick = { selectedFeedId = spec.feedId },
                            interactionSource = interaction,
                            shape = CircleShape,
                            color = containerColor,
                            border = if (active) null else BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .boooqdPressScale(interaction)
                                .semantics { contentDescription = if (isBn) spec.cdBn else spec.cdEn }
                                .testTag("library_tab_${spec.id}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = if (active) spec.selectedIcon else spec.unselectedIcon,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = labelText,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = contentColor,
                                    maxLines = 1,
                                )
                                if (spec.count > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (active) {
                                            MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.22f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHighest
                                        },
                                    ) {
                                        Text(
                                            text = Formatters.number(spec.count, bnDigits),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedFeedId,
                transitionSpec = { BoooqdMotion.fadeThrough() },
                label = "library_tab_content",
                modifier = Modifier.weight(1f),
            ) { currentFeedId ->
                when (currentFeedId) {
                    LibraryFeedId.BOOKLISTS -> {
                        val currentUserId = state.prefs.session?.userId
                        val filteredCols = remember(allCols, colScope, colKind, currentUserId) {
                            allCols.filter { col ->
                                val isMine = col.isLocal ||
                                    col.id.startsWith("local_") ||
                                    (!currentUserId.isNullOrBlank() && col.ownerId == currentUserId)
                                val scopeOk = when (colScope) {
                                    "mine" -> isMine
                                    "public" -> !col.isLocal && !col.id.startsWith("local_") && col.isPublic
                                    else -> true
                                }
                                val kindNorm = col.kind.lowercase(Locale.US)
                                val kindOk = when (colKind) {
                                    "all" -> true
                                    "reading_list" -> kindNorm == "reading_list" || kindNorm == "personal"
                                    else -> kindNorm == colKind
                                }
                                scopeOk && kindOk
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Clean Quick Actions + Filter Row (no duplicate global search bar)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        quickAssignBook = null
                                        workspaceTargetCollectionId = null
                                        workspaceInitialTab = 0
                                        onBooklistSearchQueryChange("")
                                        showMultiAssignDialog = true
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("booklist_main_db_search_bar"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "লিস্টে বই যোগ করুন" else "Add Books to Lists",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (state.localCollections.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            quickAssignBook = null
                                            workspaceTargetCollectionId = state.localCollections.firstOrNull()?.id
                                            workspaceInitialTab = 1
                                            onBooklistSearchQueryChange("")
                                            showMultiAssignDialog = true
                                        },
                                        shape = CircleShape,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("library_batch_remove_booklist"),
                                    ) {
                                        Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (isBn) "পরিচালনা" else "Manage",
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(horizontal = 16.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(
                                    "all" to (if (isBn) "সব" else "All"),
                                    "mine" to (if (isBn) "আমার বুকলিস্ট" else "My Lists"),
                                    "public" to (if (isBn) "কমিউনিটি" else "Curated"),
                                ).forEach { (key, label) ->
                                    BoooqdFilterChip(
                                        selected = colScope == key,
                                        onClick = { colScope = key },
                                        label = { Text(label) },
                                    )
                                }
                                listOf(
                                    "somogro" to (if (isBn) "সমগ্র" else "Somogro"),
                                    "series" to (if (isBn) "সিরিজ" else "Series"),
                                ).forEach { (key, label) ->
                                    BoooqdFilterChip(
                                        selected = colKind == key,
                                        onClick = { colKind = if (colKind == key) "all" else key },
                                        label = { Text(label) },
                                    )
                                }
                            }

                            if (filteredCols.isEmpty()) {
                                EmptyShelfWithAction(
                                    icon = Icons.Outlined.CollectionsBookmark,
                                    message = if (isBn) {
                                        "আপনার পড়ার ইতিহাস বা লাইব্রেরি থেকে নিজস্ব বুকলিস্ট তৈরি করুন।"
                                    } else {
                                        "Create a personal booklist from the book database or your reading history."
                                    },
                                    actionLabel = if (isBn) "নতুন বুকলিস্ট তৈরি করুন" else "Build a Booklist",
                                    onAction = {
                                        builderCollection = null
                                        onBooklistSearchQueryChange("")
                                        showBuilderDialog = true
                                    },
                                )
                            } else {
                                LazyColumn(
                                    state = listStates.getValue(LibraryFeedId.BOOKLISTS),
                                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    itemsIndexed(filteredCols, key = { idx, it -> "libcol_${idx}_${it.id}" }) { _, col ->
                                        val canEditCol = col.isLocal ||
                                            col.id.startsWith("local_") ||
                                            (!currentUserId.isNullOrBlank() && col.ownerId == currentUserId)
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            CollectionCardItem(
                                                collection = col,
                                                lang = lang,
                                                useBnDigits = bnDigits,
                                                onClick = { onSelectCollection(col) },
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                            if (canEditCol) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 2.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            quickAssignBook = null
                                                            workspaceTargetCollectionId = col.id
                                                            workspaceInitialTab = 0
                                                            onBooklistSearchQueryChange("")
                                                            showMultiAssignDialog = true
                                                        },
                                                        shape = CircleShape,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("booklist_card_add_${col.id}"),
                                                    ) {
                                                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(
                                                            text = if (isBn) "ডেটাবেস থেকে যোগ" else "Add from DB",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    FilledTonalButton(
                                                        onClick = {
                                                            quickAssignBook = null
                                                            workspaceTargetCollectionId = col.id
                                                            workspaceInitialTab = 1
                                                            onBooklistSearchQueryChange("")
                                                            showMultiAssignDialog = true
                                                        },
                                                        shape = CircleShape,
                                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .testTag("booklist_card_remove_${col.id}"),
                                                    ) {
                                                        Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(15.dp))
                                                        Spacer(Modifier.width(5.dp))
                                                        Text(
                                                            text = if (isBn) "সরান / ম্যানেজ" else "Multi-Remove",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            builderCollection = col
                                                            onBooklistSearchQueryChange("")
                                                            showBuilderDialog = true
                                                        },
                                                        modifier = Modifier.testTag("edit_booklist_${col.id}"),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Edit,
                                                            contentDescription = if (isBn) "বুকলিস্ট সম্পাদনা" else "Edit booklist details",
                                                            tint = MaterialTheme.colorScheme.primary,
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
                    LibraryFeedId.READING -> {
                        if (state.readingProgress.isEmpty()) {
                            EmptyShelfPlaceholder(
                                icon = Icons.Outlined.AutoStories,
                                message = if (isBn) "এখনো কোনো বই পড়া শুরু করেননি।" else "Start reading a book to track your progress here.",
                            )
                        } else {
                            LazyColumn(
                                state = listStates.getValue(LibraryFeedId.READING),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                itemsIndexed(state.readingProgress, key = { idx, it -> "rp_${idx}_${it.bookId}" }) { idx, prog ->
                                    BoooqdGlassSurface(
                                        onClick = { onResumeReading(prog) },
                                        shape = RoundedCornerShape(18.dp),
                                        tone = BoooqdGlassTone.CARD,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            BookCoverVisual(
                                                book = Book(
                                                    id = prog.bookId,
                                                    title = prog.bookTitle,
                                                    author = prog.bookAuthor,
                                                    category = "",
                                                    coverUrl = prog.coverUrl,
                                                ),
                                                modifier = Modifier.width(52.dp),
                                                cornerRadius = 7.dp,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prog.bookTitle,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = prog.bookAuthor,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                com.example.openshelf.ui.components.M3ExpressiveLinearProgress(
                                                    progress = { prog.fraction },
                                                    wavy = false,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                val pct = (prog.fraction * 100f).toInt()
                                                Text(
                                                    text = if (isBn) {
                                                        "পৃষ্ঠা ${Formatters.digits("${prog.lastPage + 1}", bnDigits)} / ${Formatters.digits("${prog.totalPages}", bnDigits)} (${Formatters.digits("$pct%", bnDigits)})"
                                                    } else {
                                                        "Page ${prog.lastPage + 1} of ${prog.totalPages} ($pct%)"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    LibraryFeedId.BOOKMARKS -> {
                        if (state.bookmarks.isEmpty()) {
                            EmptyShelfPlaceholder(
                                icon = Icons.Outlined.Bookmarks,
                                message = if (isBn) "কোনো বই এখনো বুকমার্ক করা হয়নি।" else "No bookmarked books yet.",
                            )
                        } else {
                            LazyColumn(
                                state = listStates.getValue(LibraryFeedId.BOOKMARKS),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                itemsIndexed(state.bookmarks, key = { idx, it -> "bm_${idx}_${it.id}" }) { idx, book ->
                                    ShelfBookRow(
                                        book = book,
                                        lang = lang,
                                        useBnDigits = bnDigits,
                                        isNewToBooklists = !booksInAnyListIds.contains(book.id),
                                        onAddToBooklist = {
                                            quickAssignBook = book
                                            showMultiAssignDialog = true
                                        },
                                        onClick = { onSelectBook(book) },
                                    )
                                }
                            }
                        }
                    }
                    LibraryFeedId.HISTORY -> {
                        if (state.history.isEmpty()) {
                            EmptyShelfPlaceholder(
                                icon = Icons.Outlined.History,
                                message = if (isBn) "সাম্প্রতিক কোনো পড়ার ইতিহাস নেই।" else "No reading history yet.",
                            )
                        } else {
                            LazyColumn(
                                state = listStates.getValue(LibraryFeedId.HISTORY),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item(key = "clear_hist") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                    ) {
                                        TextButton(onClick = onClearHistory) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isBn) "ইতিহাস মুছুন" else "Clear history")
                                        }
                                    }
                                }
                                itemsIndexed(state.history, key = { idx, it -> "hist_${idx}_${it.id}" }) { idx, book ->
                                    ShelfBookRow(
                                        book = book,
                                        lang = lang,
                                        useBnDigits = bnDigits,
                                        isNewToBooklists = !booksInAnyListIds.contains(book.id),
                                        onAddToBooklist = {
                                            quickAssignBook = book
                                            showMultiAssignDialog = true
                                        },
                                        onClick = { onSelectBook(book) },
                                    )
                                }
                            }
                        }
                    }
                    LibraryFeedId.UPLOADS -> {
                        if (state.myUploads.isEmpty()) {
                            EmptyShelfWithAction(
                                icon = Icons.Outlined.CloudUpload,
                                message = if (isBn) "আপনি এখনো কোনো বই আপলোড করেননি।" else "You haven't uploaded any books yet.",
                                actionLabel = if (isBn) "বই আপলোড করুন" else "Upload a Book",
                                onAction = onOpenUpload,
                            )
                        } else {
                            LazyColumn(
                                state = listStates.getValue(LibraryFeedId.UPLOADS),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                itemsIndexed(state.myUploads, key = { idx, it -> "myup_${idx}_${it.id}" }) { idx, book ->
                                    UploadLibraryRow(
                                        book = book,
                                        isBn = isBn,
                                        isNewToBooklists = !booksInAnyListIds.contains(book.id),
                                        onAddToBooklist = {
                                            quickAssignBook = book
                                            showMultiAssignDialog = true
                                        },
                                        onClick = { onSelectBook(book) },
                                    )
                                }
                            }
                        }
                    }
                    LibraryFeedId.DOWNLOADS -> {
                        if (mergedDownloads.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                DownloadStorageSummaryCard(
                                    count = 0,
                                    readyCount = 0,
                                    totalBytes = state.cachedPdfBytes,
                                    isOffline = state.isOffline,
                                    isBn = isBn,
                                    useBnDigits = bnDigits,
                                )
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    EmptyShelfPlaceholder(
                                        icon = if (state.isOffline) Icons.Rounded.WifiOff else Icons.Outlined.DownloadForOffline,
                                        message = if (isBn) {
                                            "কোনো ডাউনলোড বা অফলাইন বই এখনো সংরক্ষিত নেই।"
                                        } else {
                                            "No downloaded or offline books saved on this device yet."
                                        },
                                    )
                                }
                            }
                        } else {
                            val readyOfflineCount = mergedDownloads.count { it.status == DownloadStatus.COMPLETED }
                            LazyColumn(
                                state = listStates.getValue(LibraryFeedId.DOWNLOADS),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance(108.dp)),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                item(key = "downloads_storage_summary") {
                                    DownloadStorageSummaryCard(
                                        count = mergedDownloads.size,
                                        readyCount = readyOfflineCount,
                                        totalBytes = state.cachedPdfBytes,
                                        isOffline = state.isOffline,
                                        isBn = isBn,
                                        useBnDigits = bnDigits,
                                    )
                                }
                                itemsIndexed(mergedDownloads, key = { idx, it -> "dl_${idx}_${it.book.id}" }) { idx, rec ->
                                    DownloadLibraryRow(
                                        record = rec,
                                        isBn = isBn,
                                        useBnDigits = bnDigits,
                                        onOpenBook = { onSelectBook(rec.book) },
                                        onReadOffline = { onReadOffline(rec.book) },
                                        onPause = { onPauseDownload(rec.book.id) },
                                        onResume = { onResumeDownload(rec.book) },
                                        onExport = { onExportDownload(rec.book) },
                                        onDelete = { onDeleteDownload(rec.book.id) },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // #5 Gooey Plus Reveal Quick Actions Cluster (NO Local PDF option!)
        GooeyPlusActionCluster(
            actions = listOf(
                GooeySubAction(
                    label = if (isBn) "নতুন বুকলিস্ট" else "New Booklist",
                    icon = Icons.Rounded.PlaylistAdd,
                    onClick = {
                        builderCollection = null
                        onBooklistSearchQueryChange("")
                        showBuilderDialog = true
                    },
                    tag = "gooey_new_collection",
                ),
                GooeySubAction(
                    label = if (isBn) "বই আপলোড" else "Upload Book",
                    icon = Icons.Rounded.CloudUpload,
                    onClick = onOpenUpload,
                    tag = "gooey_upload_book",
                ),
            ),
            expanded = gooeyExpanded,
            onToggle = { gooeyExpanded = !gooeyExpanded },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 92.dp),
        )
    }

    if (showBuilderDialog) {
        BooklistStudioDialog(
            state = state,
            editingCollection = builderCollection,
            onSearchQueryChange = onBooklistSearchQueryChange,
            onSave = { existingId, name, desc, tone, books ->
                onSaveBooklist(existingId, name, desc, tone, books)
                celebration?.fireConfetti()
                showBuilderDialog = false
                builderCollection = null
            },
            onDismiss = {
                onBooklistSearchQueryChange("")
                showBuilderDialog = false
                builderCollection = null
            },
        )
    }

    if (showMultiAssignDialog) {
        val candidates = remember(
            state.history,
            state.bookmarks,
            state.myUploads,
            state.allCachedBooks,
            state.browseResults,
            state.trendingBooks,
            state.newestBooks,
            state.homeFeedBooks,
        ) {
            (
                state.history +
                    state.bookmarks +
                    state.myUploads +
                    state.allCachedBooks +
                    state.browseResults +
                    state.trendingBooks +
                    state.newestBooks +
                    state.homeFeedBooks
                ).distinctBy { it.id }
        }
        BooklistMultiAssignDialog(
            initialBook = quickAssignBook,
            localCollections = state.localCollections,
            candidateBooks = candidates,
            historyBooks = state.history,
            bookmarkBooks = state.bookmarks,
            myUploads = state.myUploads,
            userCreatedAuthorGroups = state.userCreatedAuthorGroups,
            lang = lang,
            useBnDigits = bnDigits,
            preselectedCollectionId = workspaceTargetCollectionId,
            startInEditMode = quickAssignBook == null,
            initialWorkspaceTab = workspaceInitialTab,
            booklistSearchQuery = state.booklistSearchQuery,
            booklistSearchResults = state.booklistSearchResults,
            isBooklistSearching = state.isBooklistSearching,
            onBooklistSearchQueryChange = onBooklistSearchQueryChange,
            onLoadBooksByIds = onLoadBooksByIds,
            onToggleBooksInCollection = onToggleCollectionBooks,
            onAddBooksToCollections = onAddBooksToCollections,
            onRemoveBooksFromCollection = onRemoveBooksFromCollection,
            onCreateCollectionWithBooks = onCreateCollectionWithBooks,
            onReorderCollectionBooks = onReorderCollectionBooks,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollection,
            onDismiss = {
                onBooklistSearchQueryChange("")
                showMultiAssignDialog = false
                quickAssignBook = null
                workspaceTargetCollectionId = null
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BooklistStudioDialog(
    state: OpenShelfUiState,
    editingCollection: BookCollection?,
    onSearchQueryChange: (String) -> Unit,
    onSave: (existingId: String?, name: String, desc: String, accentTone: String, orderedBooks: List<Book>) -> Unit,
    onDismiss: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val bookPool = remember(
        state.history,
        state.bookmarks,
        state.allCachedBooks,
        state.browseResults,
        state.myUploads,
    ) {
        (state.history + state.bookmarks + state.myUploads + state.allCachedBooks + state.browseResults)
            .associateBy { it.id }
    }

    var title by remember(editingCollection) { mutableStateOf(editingCollection?.name.orEmpty()) }
    var description by remember(editingCollection) { mutableStateOf(editingCollection?.description.orEmpty()) }
    var accentTone by remember(editingCollection) { mutableStateOf(editingCollection?.accentTone ?: "evergreen") }
    var shakeTrigger by remember { mutableIntStateOf(0) }

    val selectedBooks = remember(editingCollection) {
        mutableStateListOf<Book>().apply {
            editingCollection?.bookIds?.mapNotNull { bookPool[it] }?.let { addAll(it) }
        }
    }

    val topHistory = remember(state.history) { state.history.take(5) }
    val selectedIds = selectedBooks.map { it.id }.toSet()

    fun toggleBookSelection(book: Book) {
        val idx = selectedBooks.indexOfFirst { it.id == book.id }
        if (idx >= 0) selectedBooks.removeAt(idx) else selectedBooks.add(book)
    }

    val initialTitle = remember(editingCollection) { editingCollection?.name.orEmpty().trim() }
    val initialDescription = remember(editingCollection) { editingCollection?.description.orEmpty().trim() }
    val initialAccentTone = remember(editingCollection) { editingCollection?.accentTone ?: "evergreen" }
    val initialBookIds = remember(editingCollection, bookPool) {
        editingCollection?.bookIds?.mapNotNull { bookPool[it]?.id }.orEmpty()
    }
    var showUnsavedWarning by remember { mutableStateOf(false) }

    val hasUnsavedChanges = title.trim() != initialTitle ||
        description.trim() != initialDescription ||
        accentTone != initialAccentTone ||
        selectedBooks.map { it.id } != initialBookIds

    fun attemptClose() {
        if (hasUnsavedChanges) {
            showUnsavedWarning = true
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = ::attemptClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                // Polished Studio Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = ::attemptClose) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isBn) "ফিরে যান" else "Close",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingCollection != null) {
                                if (isBn) "বুকলিস্ট সম্পাদনা" else "Edit Booklist"
                            } else {
                                if (isBn) "নতুন বুকলিস্ট" else "New Booklist"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isBn) "নাম, রঙ ও পছন্দের বই বাছাই করুন" else "Name it, pick a color & add books",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = {
                            if (title.trim().isEmpty()) {
                                shakeTrigger++
                            } else {
                                onSave(
                                    editingCollection?.id,
                                    title,
                                    description,
                                    accentTone,
                                    selectedBooks.toList(),
                                )
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("booklist_studio_save"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(if (isBn) "সেভ" else "Save", fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Metadata Inputs inside a crisp, clearly framed M3 card
                    item(key = "studio_meta") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdErrorShake(shakeTrigger),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it },
                                    label = { Text(if (isBn) "বুকলিস্টের নাম" else "Booklist Title") },
                                    singleLine = true,
                                    isError = shakeTrigger > 0 && title.trim().isEmpty(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("booklist_title_input"),
                                )
                                OutlinedTextField(
                                    value = description,
                                    onValueChange = { description = it },
                                    label = { Text(if (isBn) "বিবরণ (ঐচ্ছিক)" else "Notes / Description (optional)") },
                                    minLines = 2,
                                    maxLines = 3,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = if (isBn) "লিস্টের রঙ" else "List Color",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            listOf(
                                                "evergreen" to Color(0xFF0F5E54),
                                                "cobalt" to Color(0xFF0369A1),
                                                "indigo" to Color(0xFF364FC7),
                                                "plum" to Color(0xFF6D28D9),
                                                "crimson" to Color(0xFF9F1239),
                                                "amber" to Color(0xFFB45309),
                                            ).forEach { (toneKey, toneColor) ->
                                                val isCur = accentTone == toneKey
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(44.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isCur) toneColor.copy(alpha = 0.18f) else Color.Transparent)
                                                        .clickable { accentTone = toneKey },
                                                ) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(toneColor),
                                                    ) {
                                                        if (isCur) {
                                                            Icon(
                                                                Icons.Rounded.Check,
                                                                contentDescription = toneKey,
                                                                tint = Color.White,
                                                                modifier = Modifier.size(16.dp),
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

                    // Selected Books Reorderable Queue
                    if (selectedBooks.isNotEmpty()) {
                        item(key = "studio_selected_header") {
                            Text(
                                text = if (isBn) {
                                    "নির্বাচিত বই (${Formatters.number(selectedBooks.size, state.useBnDigits)})"
                                } else {
                                    "Books in this list (${selectedBooks.size})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        itemsIndexed(selectedBooks, key = { index, b -> "sel_${index}_${b.id}" }) { index, book ->
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${index + 1}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.width(20.dp),
                                    )
                                    BookCoverVisual(book = book, modifier = Modifier.width(38.dp), cornerRadius = 5.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    if (index > 0) {
                                        IconButton(
                                            onClick = {
                                                val item = selectedBooks.removeAt(index)
                                                selectedBooks.add(index - 1, item)
                                            },
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    if (index < selectedBooks.lastIndex) {
                                        IconButton(
                                            onClick = {
                                                val item = selectedBooks.removeAt(index)
                                                selectedBooks.add(index + 1, item)
                                            },
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(
                                        onClick = { selectedBooks.removeAt(index) },
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Remove", modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Crisp single-line book picker filter inside Personal Booklist Studio
                    item(key = "studio_search_bar") {
                        OutlinedTextField(
                            value = state.booklistSearchQuery,
                            onValueChange = onSearchQueryChange,
                            placeholder = {
                                Text(
                                    text = if (isBn) "বই খুঁজুন বা ফিল্টার করুন..." else "Filter or search books...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (state.booklistSearchQuery.isNotEmpty()) {
                                    IconButton(onClick = { onSearchQueryChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = if (isBn) "পরিষ্কার" else "Clear")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booklist_studio_search"),
                        )
                    }

                    if (state.booklistSearchQuery.trim().isEmpty()) {
                        // Logged-in User's Created Authors & Their Books for one-tap Add to booklist
                        if (state.userCreatedAuthorGroups.isNotEmpty()) {
                            item(key = "studio_created_authors_header") {
                                Text(
                                    text = if (isBn) {
                                        "আপনার তৈরি লেখক ও তাদের বই"
                                    } else {
                                        "Your Created Authors & Their Books"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            itemsIndexed(
                                state.userCreatedAuthorGroups,
                                key = { idx, g -> "studio_auth_${idx}_${g.name}" },
                            ) { _, group ->
                                BoooqdGlassSurface(
                                    shape = RoundedCornerShape(16.dp),
                                    tone = BoooqdGlassTone.CARD,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                val avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(group.avatarUrl)
                                                if (!avatarUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = avatarUrl,
                                                        contentDescription = group.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Text(
                                                        text = group.name.take(1).uppercase(),
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = group.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        group.books.forEach { authorBook ->
                                            val isAdded = selectedIds.contains(authorBook.id)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                BookCoverVisual(
                                                    book = authorBook,
                                                    modifier = Modifier.width(34.dp),
                                                    cornerRadius = 5.dp,
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = authorBook.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = authorBook.category.ifBlank { authorBook.author },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                FilledTonalButton(
                                                    onClick = { toggleBookSelection(authorBook) },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("studio_author_add_${authorBook.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isAdded) {
                                                            if (isBn) "যোগ হয়েছে" else "Added"
                                                        } else {
                                                            if (isBn) "বুকলিস্টে যোগ" else "Add to booklist"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Priority Reading History (Top 5) shown immediately when search is empty!
                        item(key = "studio_history_header") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isBn) {
                                        "সাম্প্রতিক পড়ার ইতিহাস (শীর্ষ ৫)"
                                    } else {
                                        "From Your Reading History (Top 5)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        if (topHistory.isEmpty()) {
                            item(key = "studio_history_empty") {
                                Text(
                                    text = if (isBn) {
                                        "আপনার পড়ার ইতিহাস এখনো খালি। নিচের সার্চ বার ব্যবহার করে ক্যাটালগ থেকে বই যোগ করুন।"
                                    } else {
                                        "Your reading history is empty. Type above to search your activity & full catalog."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            itemsIndexed(topHistory, key = { idx, b -> "hist_pick_${idx}_${b.id}" }) { _, book ->
                                BooklistPickerRow(
                                    book = book,
                                    sources = setOf(BooklistCandidateSource.HISTORY),
                                    isAdded = selectedIds.contains(book.id),
                                    isBn = isBn,
                                    onToggle = { toggleBookSelection(book) },
                                )
                            }
                        }

                        // Quick picks from Bookmarks / Catalog if available
                        val extraActivity = state.bookmarks.filterNot { b -> topHistory.any { it.id == b.id } }.take(4)
                        if (extraActivity.isNotEmpty()) {
                            item(key = "studio_bm_picks_header") {
                                Text(
                                    text = if (isBn) "বুকমার্ক থেকে বাছাই" else "From Your Bookmarks",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            itemsIndexed(extraActivity, key = { idx, b -> "bm_pick_${idx}_${b.id}" }) { _, book ->
                                BooklistPickerRow(
                                    book = book,
                                    sources = setOf(BooklistCandidateSource.ACTIVITY),
                                    isAdded = selectedIds.contains(book.id),
                                    isBn = isBn,
                                    onToggle = { toggleBookSelection(book) },
                                )
                            }
                        }
                    } else {
                        // Active 3-source search results
                        if (state.isBooklistSearching) {
                            item(key = "studio_searching") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                                        size = 32.dp,
                                        contained = true,
                                    )
                                }
                            }
                        }
                        if (state.booklistSearchResults.isEmpty() && !state.isBooklistSearching) {
                            item(key = "studio_no_hits") {
                                Text(
                                    text = if (isBn) "কোনো বই পাওয়া যায়নি" else "No matching books found across history, activity, or catalog.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            itemsIndexed(state.booklistSearchResults, key = { idx, c -> "cand_${idx}_${c.book.id}" }) { _, candidate ->
                                BooklistPickerRow(
                                    book = candidate.book,
                                    sources = candidate.sources,
                                    isAdded = selectedIds.contains(candidate.book.id),
                                    isBn = isBn,
                                    onToggle = { toggleBookSelection(candidate.book) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showUnsavedWarning) {
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.BOOKLIST_STUDIO,
            lang = if (isBn) AppLang.BN else AppLang.EN,
            onKeepEditing = { showUnsavedWarning = false },
            onDiscard = {
                showUnsavedWarning = false
                onDismiss()
            },
            onSaveAndLeave = if (title.trim().isNotEmpty()) {
                {
                    showUnsavedWarning = false
                    onSave(
                        editingCollection?.id,
                        title,
                        description,
                        accentTone,
                        selectedBooks.toList(),
                    )
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun BooklistPickerRow(
    book: Book,
    sources: Set<BooklistCandidateSource>,
    isAdded: Boolean,
    isBn: Boolean,
    onToggle: () -> Unit,
) {
    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BookCoverVisual(book = book, modifier = Modifier.width(42.dp), cornerRadius = 6.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    sources.take(2).forEach { src ->
                        val (icon, label) = when (src) {
                            BooklistCandidateSource.HISTORY -> Icons.Rounded.History to (if (isBn) "ইতিহাস" else "History")
                            BooklistCandidateSource.ACTIVITY -> Icons.Rounded.Favorite to (if (isBn) "অ্যাক্টিভিটি" else "Activity")
                            BooklistCandidateSource.CATALOG -> Icons.Rounded.Public to (if (isBn) "ক্যাটালগ" else "Catalog")
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
            Surface(
                shape = CircleShape,
                color = if (isAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = if (isAdded) (if (isBn) "যোগ হয়েছে" else "Added") else (if (isBn) "যোগ করুন" else "Add"),
                        tint = if (isAdded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelfBookRow(
    book: Book,
    lang: AppLang,
    useBnDigits: Boolean,
    isNewToBooklists: Boolean = false,
    onAddToBooklist: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val rowInteraction = remember { MutableInteractionSource() }
    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .boooqdPressScale(rowInteraction)
            .fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverVisual(book = book, modifier = Modifier.width(52.dp), cornerRadius = 8.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                val meta = buildString {
                    if (book.category.isNotBlank()) append(book.category)
                    val sz = Formatters.fileSize(book.sizeBytes, useBnDigits)
                    if (sz.isNotEmpty()) {
                        if (isNotEmpty()) append(" · ")
                        append(sz)
                    }
                    if (isEmpty()) append(Formatters.langLabel(book.language, lang))
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    if (isNewToBooklists) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = if (isBn) "নতুন" else "New",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }
            if (onAddToBooklist != null) {
                IconButton(
                    onClick = onAddToBooklist,
                    modifier = Modifier.testTag("shelf_add_booklist_${book.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to booklist",
                        tint = if (isNewToBooklists) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun UploadLibraryRow(
    book: Book,
    isBn: Boolean,
    isNewToBooklists: Boolean = false,
    onAddToBooklist: (() -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusText = when (book.status.lowercase(Locale.US)) {
        "approved" -> if (isBn) "অনুমোদিত" else "Approved"
        "rejected" -> if (isBn) "বাতিল" else "Rejected"
        else -> if (isBn) "অপেক্ষমান" else "Pending"
    }
    val rowInteraction = remember { MutableInteractionSource() }
    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .boooqdPressScale(rowInteraction)
            .fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BookCoverVisual(book = book, modifier = Modifier.width(52.dp), cornerRadius = 8.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    if (isNewToBooklists) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                        ) {
                            Text(
                                text = if (isBn) "নতুন" else "New",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = if (book.isPrivate) Icons.Filled.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (book.isPrivate) (if (isBn) "প্রাইভেট" else "Private") else (if (isBn) "পাবলিক" else "Public"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (onAddToBooklist != null) {
                IconButton(
                    onClick = onAddToBooklist,
                    modifier = Modifier.testTag("upload_add_booklist_${book.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistAdd,
                        contentDescription = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to booklist",
                        tint = if (isNewToBooklists) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyShelfPlaceholder(
    icon: ImageVector,
    message: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyShelfWithAction(
    icon: ImageVector,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(48.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = onAction,
                shape = CircleShape,
                modifier = Modifier.height(48.dp),
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun DownloadStorageSummaryCard(
    count: Int,
    readyCount: Int,
    totalBytes: Long,
    isOffline: Boolean,
    isBn: Boolean,
    useBnDigits: Boolean,
) {
    BoooqdGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.PILL,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("library_downloads_summary"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (isOffline) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isOffline) Icons.Rounded.WifiOff else Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = if (isOffline) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isBn) "অ্যাপ অফলাইন স্টোরেজ" else "App Offline Storage",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isBn) {
                        "${Formatters.number(readyCount, useBnDigits)}টি প্রস্তুত (${Formatters.number(count, useBnDigits)}টি মোট) · ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    } else {
                        "$readyCount ready ($count total) · ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = CircleShape,
                color = if (isOffline) {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                modifier = Modifier.testTag("library_downloads_network_badge"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Icon(
                        imageVector = if (isOffline) Icons.Rounded.WifiOff else Icons.Rounded.CloudDone,
                        contentDescription = null,
                        tint = if (isOffline) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (isOffline) {
                            if (isBn) "অফলাইন" else "Offline"
                        } else {
                            if (isBn) "অনলাইন" else "Online"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isOffline) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadLibraryRow(
    record: BookDownloadRecord,
    isBn: Boolean,
    useBnDigits: Boolean,
    onOpenBook: () -> Unit,
    onReadOffline: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val book = record.book
    val status = record.status
    val statusText = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> if (isBn) "ডাউনলোড হচ্ছে" else "Downloading"
        DownloadStatus.PAUSED -> if (isBn) "পজ" else "Paused"
        DownloadStatus.COMPLETED -> if (isBn) "অফলাইনে প্রস্তুত" else "Saved Offline"
        DownloadStatus.FAILED -> if (isBn) "ব্যর্থ" else "Failed"
    }
    val statusBg = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> MaterialTheme.colorScheme.primaryContainer
        DownloadStatus.PAUSED -> MaterialTheme.colorScheme.tertiaryContainer
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
    }
    val statusFg = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> MaterialTheme.colorScheme.primary
        DownloadStatus.PAUSED -> MaterialTheme.colorScheme.onTertiaryContainer
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.onSecondaryContainer
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.onErrorContainer
    }

    BoooqdGlassSurface(
        onClick = onOpenBook,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .fillMaxWidth()
            .testTag("download_row_${book.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BookCoverVisual(book = book, modifier = Modifier.width(50.dp), cornerRadius = 8.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (book.author.isNotBlank()) {
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(shape = CircleShape, color = statusBg) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                        val sizeSummary = buildString {
                            if (record.downloadedBytes > 0L) {
                                append(Formatters.fileSize(record.downloadedBytes, useBnDigits))
                                if (record.totalBytes > record.downloadedBytes && status != DownloadStatus.COMPLETED) {
                                    append(" / ")
                                    append(Formatters.fileSize(record.totalBytes, useBnDigits))
                                }
                            } else if (record.totalBytes > 0L) {
                                append(Formatters.fileSize(record.totalBytes, useBnDigits))
                            }
                        }
                        if (sizeSummary.isNotBlank()) {
                            Text(
                                text = sizeSummary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                M3ExpressiveLinearProgress(
                    progress = { record.progressFraction },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        Button(
                            onClick = onPause,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_pause_${book.id}"),
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "পজ করুন" else "Pause")
                        }
                    }
                    DownloadStatus.PAUSED, DownloadStatus.FAILED -> {
                        Button(
                            onClick = onResume,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_resume_${book.id}"),
                        ) {
                            Icon(
                                imageVector = if (status == DownloadStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (status == DownloadStatus.FAILED) {
                                    if (isBn) "পুনরায় চেষ্টা" else "Retry"
                                } else {
                                    if (isBn) "চালু করুন" else "Resume"
                                }
                            )
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        Button(
                            onClick = onReadOffline,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("download_read_${book.id}"),
                        ) {
                            Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "পড়ুন (অফলাইন)" else "Read Offline")
                        }
                        IconButton(
                            onClick = onExport,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("download_export_${book.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.IosShare,
                                contentDescription = if (isBn) "ফোনে এক্সপোর্ট করুন" else "Export PDF",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("download_delete_${book.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = if (isBn) "ডাউনলোড মুছুন" else "Delete download",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

