package com.example.openshelf.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.AuthModalDialog
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookReadOpeningStageOverlay
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.CollectionSpineShelfGraphic
import com.example.openshelf.ui.components.MoodCheckInModal
import com.example.openshelf.ui.components.NotificationsDialog
import com.example.openshelf.ui.screens.AdminScreen
import com.example.openshelf.ui.screens.BookDetailScreen
import com.example.openshelf.ui.screens.BrowseScreen
import com.example.openshelf.ui.screens.ExploreHubScreen
import com.example.openshelf.ui.screens.HomeScreen
import com.example.openshelf.ui.screens.LegalScreen
import com.example.openshelf.ui.screens.LibraryScreen
import com.example.openshelf.ui.screens.PdfReaderScreen
import com.example.openshelf.ui.screens.ProfileScreen
import com.example.openshelf.ui.screens.PublicProfileScreen
import com.example.openshelf.ui.screens.UploadScreen
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.OpenShelfTheme
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import com.example.openshelf.ui.viewmodel.OpenShelfViewModel
import kotlin.math.roundToInt

private data class CapsuleTabSpec(
    val tab: OpenShelfTab,
    val labelEn: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

// Exact dynamic 4 main capsule tabs matching `BottomNav.tsx`:
// Guest: [Home, Browse, Library, Profile]
// Signed In: [Home, Upload, Library, Profile]
private fun capsuleMainTabsFor(isSignedIn: Boolean): List<CapsuleTabSpec> = listOf(
    CapsuleTabSpec(
        tab = OpenShelfTab.HOME,
        labelEn = "Home",
        labelBn = "হোম",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        tag = "nav_tab_home",
    ),
    if (isSignedIn) {
        CapsuleTabSpec(
            tab = OpenShelfTab.UPLOAD,
            labelEn = "Upload",
            labelBn = "আপলোড",
            selectedIcon = Icons.Filled.CloudUpload,
            unselectedIcon = Icons.Outlined.CloudUpload,
            tag = "nav_tab_upload",
        )
    } else {
        CapsuleTabSpec(
            tab = OpenShelfTab.BROWSE,
            labelEn = "Browse",
            labelBn = "খুঁজুন",
            selectedIcon = Icons.Filled.Explore,
            unselectedIcon = Icons.Outlined.Explore,
            tag = "nav_tab_browse",
        )
    },
    CapsuleTabSpec(
        tab = OpenShelfTab.LIBRARY,
        labelEn = "Library",
        labelBn = "লাইব্রেরি",
        selectedIcon = Icons.Filled.LibraryBooks,
        unselectedIcon = Icons.Outlined.LibraryBooks,
        tag = "nav_tab_library",
    ),
    CapsuleTabSpec(
        tab = OpenShelfTab.PROFILE,
        labelEn = "Profile",
        labelBn = "প্রোফাইল",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person,
        tag = "nav_tab_profile",
    ),
)

private sealed class HubAction {
    data class Section(val index: Int) : HubAction()
    data class Tab(val tab: OpenShelfTab) : HubAction()
}

private data class HubMenuSpec(
    val action: HubAction,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector,
    val tag: String,
)

// Exact dynamic Hub popover destinations matching `BottomNav.tsx`
private fun hubPopoverItemsFor(isSignedIn: Boolean, isAdminOrMod: Boolean): List<HubMenuSpec> = buildList {
    add(HubMenuSpec(HubAction.Section(1), "Booklists", "বুকলিস্ট", Icons.Outlined.CollectionsBookmark, "hub_menu_collections"))
    add(HubMenuSpec(HubAction.Section(0), "Requests", "চাহিদা", Icons.Outlined.Whatshot, "hub_menu_demand"))
    add(HubMenuSpec(HubAction.Section(2), "Authors", "লেখক", Icons.Outlined.Group, "hub_menu_authors"))
    if (isSignedIn) {
        add(HubMenuSpec(HubAction.Tab(OpenShelfTab.BROWSE), "Browse", "খুঁজুন", Icons.Outlined.Explore, "hub_menu_browse"))
    }
    if (isSignedIn && isAdminOrMod) {
        add(HubMenuSpec(HubAction.Tab(OpenShelfTab.ADMIN), "Admin", "অ্যাডমিন", Icons.Outlined.AdminPanelSettings, "hub_menu_admin"))
    }
}

@Composable
fun OpenShelfApp(
    viewModel: OpenShelfViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var hubMenuOpen by remember { mutableStateOf(false) }

    val localPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.openLocalPdfFromUri(uri)
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri ->
        viewModel.exportPendingBookToUri(uri)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = state.showSpotlightSearch) {
        viewModel.setSpotlightOpen(false)
    }
    BackHandler(enabled = !state.showSpotlightSearch && hubMenuOpen) {
        hubMenuOpen = false
    }
    BackHandler(
        enabled = !hubMenuOpen &&
            state.activeTab != OpenShelfTab.HOME &&
            state.selectedBook == null &&
            state.selectedCollection == null &&
            state.activeReader == null &&
            state.publicProfile == null &&
            !state.isLoadingPublicProfile &&
            state.activeLegalDoc == null &&
            !state.showSpotlightSearch &&
            !state.showAuthDialog &&
            !state.showMoodModal &&
            !state.showNotificationsDialog,
    ) {
        viewModel.selectTab(OpenShelfTab.HOME)
    }

    val resumeReadingAction: (ReadingProgress) -> Unit = { prog ->
        val pool = state.allCachedBooks + state.bookmarks + state.history + state.browseResults
        val book = pool.firstOrNull { it.id == prog.bookId } ?: Book(
            id = prog.bookId,
            title = prog.bookTitle,
            author = prog.bookAuthor,
            category = "",
            coverUrl = prog.coverUrl,
            localFilePath = prog.localFilePath,
        )
        viewModel.openBookInReader(book)
    }

    OpenShelfTheme(
        themeSetting = state.prefs.themeSetting,
        palette = state.prefs.palette,
        colorTone = state.prefs.colorTone,
        lang = state.prefs.lang,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 600.dp
                val isSignedIn = state.prefs.session != null
                val isAdminOrMod = state.userProfile?.isAdminOrMod == true
                val mainTabs = remember(isSignedIn) { capsuleMainTabsFor(isSignedIn) }
                val hubItems = remember(isSignedIn, isAdminOrMod) { hubPopoverItemsFor(isSignedIn, isAdminOrMod) }

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxHeight()
                                .statusBarsPadding()
                                .navigationBarsPadding(),
                        ) {
                            Spacer(Modifier.height(10.dp))
                            BoooqdBrandLogo(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clickable { viewModel.selectTab(OpenShelfTab.HOME) },
                            )
                            Spacer(Modifier.height(14.dp))
                            mainTabs.forEach { item ->
                                val selected = state.activeTab == item.tab
                                val label = if (state.prefs.lang == AppLang.BN) item.labelBn else item.labelEn
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.testTag(item.tag),
                                )
                            }
                            if (isSignedIn) {
                                NavigationRailItem(
                                    selected = state.activeTab == OpenShelfTab.BROWSE,
                                    onClick = { viewModel.selectTab(OpenShelfTab.BROWSE) },
                                    icon = {
                                        Icon(
                                            if (state.activeTab == OpenShelfTab.BROWSE) Icons.Filled.Explore else Icons.Outlined.Explore,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(if (state.prefs.lang == AppLang.BN) "খুঁজুন" else "Browse", maxLines = 1) },
                                )
                            }
                            NavigationRailItem(
                                selected = state.activeTab == OpenShelfTab.HUB,
                                onClick = { viewModel.selectHubSection(1) },
                                icon = {
                                    Icon(
                                        imageVector = if (state.activeTab == OpenShelfTab.HUB) Icons.Filled.GridView else Icons.Outlined.GridView,
                                        contentDescription = if (state.prefs.lang == AppLang.BN) "আরও" else "More",
                                    )
                                },
                                label = {
                                    Text(if (state.prefs.lang == AppLang.BN) "আরও" else "More", maxLines = 1)
                                },
                                modifier = Modifier.testTag("nav_tab_hub"),
                            )
                            if (isSignedIn && isAdminOrMod) {
                                NavigationRailItem(
                                    selected = state.activeTab == OpenShelfTab.ADMIN,
                                    onClick = { viewModel.selectTab(OpenShelfTab.ADMIN) },
                                    icon = {
                                        Icon(
                                            if (state.activeTab == OpenShelfTab.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                            contentDescription = null,
                                        )
                                    },
                                    label = { Text(if (state.prefs.lang == AppLang.BN) "অ্যাডমিন" else "Admin", maxLines = 1) },
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            BoooqdLiquidHeader(
                                lang = state.prefs.lang,
                                isWide = true,
                                isSearchOpen = state.showSpotlightSearch,
                                searchQuery = state.spotlightQuery,
                                searchResults = state.spotlightResults,
                                isSearching = state.isSpotlightSearching,
                                onBrandClick = { viewModel.selectTab(OpenShelfTab.HOME) },
                                onRefresh = { viewModel.refreshHome() },
                                onSetSearchOpen = { viewModel.setSpotlightOpen(it) },
                                onSearchQueryChange = { viewModel.onSpotlightQueryChanged(it) },
                                onSearchSubmit = { q -> viewModel.openBrowseWithQuery(q) },
                                onSelectSearchBook = { book -> viewModel.openBookDetail(book) },
                                onQuickReadBook = { book ->
                                    viewModel.setSpotlightOpen(false)
                                    viewModel.openBookInReader(book)
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .navigationBarsPadding(),
                            ) {
                                ActiveTabContent(
                                    state = state,
                                    viewModel = viewModel,
                                    onResumeReading = resumeReadingAction,
                                    onOpenLocalPdf = { localPdfLauncher.launch(arrayOf("application/pdf")) },
                                )
                            }
                        }
                    }
                } else {
                    // Compact Handheld: Sticky Header + Full-bleed Canvas + Floating Liquid-Glass Capsule & Hub Orb
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            BoooqdLiquidHeader(
                                lang = state.prefs.lang,
                                isWide = false,
                                isSearchOpen = state.showSpotlightSearch,
                                searchQuery = state.spotlightQuery,
                                searchResults = state.spotlightResults,
                                isSearching = state.isSpotlightSearching,
                                onBrandClick = {
                                    hubMenuOpen = false
                                    viewModel.selectTab(OpenShelfTab.HOME)
                                },
                                onRefresh = { viewModel.refreshHome() },
                                onSetSearchOpen = { open ->
                                    hubMenuOpen = false
                                    viewModel.setSpotlightOpen(open)
                                },
                                onSearchQueryChange = { viewModel.onSpotlightQueryChanged(it) },
                                onSearchSubmit = { q -> viewModel.openBrowseWithQuery(q) },
                                onSelectSearchBook = { book -> viewModel.openBookDetail(book) },
                                onQuickReadBook = { book ->
                                    viewModel.setSpotlightOpen(false)
                                    viewModel.openBookInReader(book)
                                },
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                ActiveTabContent(
                                    state = state,
                                    viewModel = viewModel,
                                    onResumeReading = resumeReadingAction,
                                    onOpenLocalPdf = { localPdfLauncher.launch(arrayOf("application/pdf")) },
                                )
                            }
                        }

                        // Dismiss search dropdown on outside tap
                        if (state.showSpotlightSearch) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zIndex(15f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { viewModel.setSpotlightOpen(false) },
                                    ),
                            )
                        }

                        // Floating Inline Search Preview Dropdown (`Header.tsx`)
                        if (state.showSpotlightSearch && state.spotlightQuery.trim().isNotEmpty()) {
                            HeaderLiveSearchDropdown(
                                query = state.spotlightQuery,
                                results = state.spotlightResults,
                                isSearching = state.isSpotlightSearching,
                                lang = state.prefs.lang,
                                onSelectBook = { book -> viewModel.openBookDetail(book) },
                                onQuickRead = { book ->
                                    viewModel.setSpotlightOpen(false)
                                    viewModel.openBookInReader(book)
                                },
                                onViewAll = { viewModel.openBrowseWithQuery(state.spotlightQuery.trim()) },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 64.dp, start = 12.dp, end = 12.dp)
                                    .zIndex(30f),
                            )
                        }

                        // Tap-outside scrim when floating Hub popover is open
                        if (hubMenuOpen) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = { hubMenuOpen = false },
                                    ),
                            )
                        }

                        // Exact BookvoidBd Floating Liquid-Glass Capsule BottomNav (with Scrubbing + Hold Popup) + Detached Hub Orb
                        BoooqdLiquidBottomNav(
                            mainTabs = mainTabs,
                            hubItems = hubItems,
                            activeTab = state.activeTab,
                            activeHubSection = state.activeHubSection,
                            avatarUrl = state.userProfile?.avatarUrl,
                            lang = state.prefs.lang,
                            hubMenuOpen = hubMenuOpen,
                            onSelectMainTab = { tab ->
                                hubMenuOpen = false
                                viewModel.selectTab(tab)
                            },
                            onToggleHubMenu = { hubMenuOpen = !hubMenuOpen },
                            onHubAction = { action ->
                                hubMenuOpen = false
                                when (action) {
                                    is HubAction.Section -> viewModel.selectHubSection(action.index)
                                    is HubAction.Tab -> viewModel.selectTab(action.tab)
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
            }

            // Full-screen Collection Detail overlay (YouTube-Playlist style showcase)
            state.selectedCollection?.let { collection ->
                CollectionDetailOverlay(
                    collection = collection,
                    books = state.selectedCollectionBooks,
                    isLoading = state.isLoadingCollectionBooks,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onBack = { viewModel.closeCollection() },
                    onSelectBook = { book -> viewModel.openBookDetail(book) },
                    onQuickRead = { book -> viewModel.openBookInReader(book) },
                    onExploreAuthor = { author -> viewModel.navigateToAuthor(author) },
                    onRemoveBookFromLocal = { bookId ->
                        viewModel.removeBookFromLocalCollection(collection.id, bookId)
                    },
                    onDeleteLocalCollection = {
                        viewModel.deleteLocalCollection(collection.id)
                    },
                )
            }

            // Full-screen Book Detail overlay
            state.selectedBook?.let { selectedBook ->
                val isCached = state.cachedPdfIds.contains(selectedBook.id) ||
                    !selectedBook.localFilePath.isNullOrBlank()
                BookDetailScreen(
                    book = selectedBook,
                    isBookmarked = state.bookmarkedIds.contains(selectedBook.id),
                    isLiked = state.likedBookIds.contains(selectedBook.id),
                    isCachedOffline = isCached,
                    relatedBooks = state.relatedBooks,
                    reviews = state.bookReviews,
                    localCollections = state.localCollections,
                    bookmarkedIds = state.bookmarkedIds,
                    isPreparingPdf = state.isPreparingPdf,
                    pdfDownloadProgress = state.pdfDownloadProgress,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onBack = { viewModel.closeBookDetail() },
                    onReadOnline = { book -> viewModel.openBookInReader(book) },
                    onDownloadPdf = { book ->
                        viewModel.downloadBookForOfflineOrExport(book) { readyBook ->
                            val safeName = readyBook.title
                                .replace(Regex("""[^\p{L}\p{N}._\- ]"""), "")
                                .trim()
                                .ifBlank { "boooqd_book" }
                                .take(60)
                            exportPdfLauncher.launch("$safeName.pdf")
                        }
                    },
                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                    onToggleLike = { book -> viewModel.toggleLike(book) },
                    onSelectAuthor = { author -> viewModel.navigateToAuthor(author) },
                    onSelectCategory = { cat -> viewModel.navigateToCategory(cat) },
                    onSelectRelatedBook = { rel -> viewModel.openBookDetail(rel) },
                    onAddToCollection = { colId, b -> viewModel.addBookToLocalCollection(colId, b) },
                    onSubmitReview = { rating, body -> viewModel.postReview(selectedBook.id, rating, body) },
                    onOpenPublicProfile = { uploaderId -> viewModel.openPublicProfile(uploaderId) },
                    onReportBook = { bookId, reason, details -> viewModel.submitBookReport(bookId, reason, details) },
                )
            }

            // Live Book Read Opening Stage (`BookReadOpeningStage.tsx`)
            val prepBook = state.preparingBook
            if (state.isPreparingPdf && !state.isPreparingForDownload && prepBook != null) {
                BookReadOpeningStageOverlay(
                    book = prepBook,
                    progress = state.pdfDownloadProgress,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                )
            }

            // Full-screen Public Contributor Profile overlay
            if (state.publicProfile != null || state.isLoadingPublicProfile) {
                PublicProfileScreen(
                    profile = state.publicProfile,
                    books = state.publicProfileBooks,
                    isLoading = state.isLoadingPublicProfile,
                    bookmarkedIds = state.bookmarkedIds,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onSelectBook = { book ->
                        viewModel.closePublicProfile()
                        viewModel.openBookDetail(book)
                    },
                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                    onBack = { viewModel.closePublicProfile() },
                )
            }

            // Full-screen Legal Policies overlay (Privacy, DMCA, Terms)
            state.activeLegalDoc?.let { docKind ->
                LegalScreen(
                    docKind = docKind,
                    lang = state.prefs.lang,
                    onSelectDoc = { viewModel.openLegalDoc(it) },
                    onBack = { viewModel.closeLegalDoc() },
                )
            }

            // Full-screen Native PDF Reader overlay
            state.activeReader?.let { readerSession ->
                PdfReaderScreen(
                    session = readerSession,
                    readerTheme = state.prefs.readerTheme,
                    viewMode = state.prefs.readerViewMode,
                    fitMode = state.prefs.readerFitMode,
                    invertDark = state.prefs.readerInvertDark,
                    keepScreenOn = state.prefs.readerKeepScreenOn,
                    notebookPrefs = state.prefs.notebookPrefs,
                    annotations = state.activeBookAnnotations,
                    canUndo = state.canUndoMark,
                    canRedo = state.canRedoMark,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onChangeReaderTheme = { theme -> viewModel.setReaderTheme(theme) },
                    onChangeViewMode = { mode -> viewModel.setReaderViewMode(mode) },
                    onChangeFitMode = { fit -> viewModel.setReaderFitMode(fit) },
                    onToggleInvertDark = { inv -> viewModel.setReaderInvertDark(inv) },
                    onToggleKeepScreenOn = { keep -> viewModel.setReaderKeepScreenOn(keep) },
                    onUpdateNotebookPrefs = { prefs -> viewModel.setNotebookPrefs(prefs) },
                    onPageChanged = { book, pageIdx, total -> viewModel.saveReadingPage(book, pageIdx, total) },
                    onToggleBookmarkPage = { pageIdx -> viewModel.toggleBookPageBookmark(pageIdx) },
                    onAddMark = { mark -> viewModel.addPageMark(mark) },
                    onUpdateMark = { mark -> viewModel.updatePageMark(mark) },
                    onEraseStep = { pageIdx, scopeName, prev, curr, radius ->
                        viewModel.erasePageMarks(pageIdx, scopeName, prev, curr, radius)
                    },
                    onDeleteMark = { id -> viewModel.deletePageMark(id) },
                    onClearScopeMarks = { pageIdx, scopeName -> viewModel.clearScopeMarks(pageIdx, scopeName) },
                    onUndoMark = { viewModel.undoPageMark() },
                    onRedoMark = { viewModel.redoPageMark() },
                    onAddExtraNotebookPage = { viewModel.addNotebookExtraPage() },
                    onClose = { viewModel.closeReader() },
                )
            }

            // Mood Check-In modal
            if (state.showMoodModal) {
                val glass = LocalBoooqdGlass.current
                MoodCheckInModal(
                    currentPalette = state.prefs.palette,
                    isDark = glass.isDark,
                    lang = state.prefs.lang,
                    onSelectMood = { preset -> viewModel.applyMoodPreset(preset) },
                    onDismiss = { viewModel.setMoodModalOpen(false) },
                )
            }

            // Notifications modal
            if (state.showNotificationsDialog) {
                NotificationsDialog(
                    notifications = state.notifications,
                    lang = state.prefs.lang,
                    onMarkAllRead = { viewModel.markAllNotificationsRead() },
                    onDismiss = { viewModel.setNotificationsOpen(false) },
                )
            }

            // Supabase Email/Password + Native Google Sign-In + Browser PKCE OAuth
            if (state.showAuthDialog) {
                AuthModalDialog(
                    lang = state.prefs.lang,
                    isLoading = state.authLoading,
                    errorMessage = state.authError,
                    diagnostic = state.authDiagnostic,
                    onContinueWithEmail = { email, password, isSignUp, name ->
                        viewModel.signInWithEmail(email, password, isSignUp, name)
                    },
                    onContinueWithGoogle = { viewModel.signInWithGoogle(context) },
                    onContinueWithBrowserOAuth = { viewModel.signInWithBrowserOAuth(context) },
                    onDismiss = { viewModel.setAuthDialogOpen(false) },
                )
            }

            // Global snackbar overlay above floating liquid-glass bar
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = if (state.selectedBook == null && state.activeReader == null) 88.dp else 16.dp),
            )
        }
    }
}

/**
 * Exact native port of `src/components/layout/Header.tsx`:
 * Circular Liquid-Glass Brand Orb containing `BoooqdBrandLogo` + single-line display brand title,
 * and on the right: Refresh Orb + Search Orb expanding inline into an animated pill input bar.
 */
@Composable
private fun BoooqdLiquidHeader(
    lang: AppLang,
    isWide: Boolean,
    isSearchOpen: Boolean,
    searchQuery: String,
    searchResults: List<Book>,
    isSearching: Boolean,
    onBrandClick: () -> Unit,
    onRefresh: () -> Unit,
    onSetSearchOpen: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onSelectSearchBook: (Book) -> Unit,
    onQuickReadBook: (Book) -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val focusRequester = remember { FocusRequester() }
    val isBn = lang == AppLang.BN

    LaunchedEffect(isSearchOpen) {
        if (isSearchOpen) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Box {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    // Left Zone: Persistent Circular B Emblem + Brand Title (hidden when mobile search expands)
                    if (!isSearchOpen || isWide) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable(onClick = onBrandClick),
                        ) {
                            Surface(
                                onClick = onBrandClick,
                                shape = CircleShape,
                                color = glass.orbBg,
                                border = BorderStroke(1.dp, glass.border),
                                shadowElevation = 3.dp,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    BoooqdBrandLogo(
                                        modifier = Modifier.size(23.dp),
                                        contentDescriptionText = stringResource(R.string.cd_brand_logo),
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Right Zone: Inline Expanding Liquid-Glass Search Capsule OR Refresh + Search Orbs
                    if (isSearchOpen) {
                        Surface(
                            shape = CircleShape,
                            color = glass.barBg,
                            border = BorderStroke(1.dp, glass.border),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .then(if (isWide) Modifier.width(410.dp) else Modifier.fillMaxWidth())
                                .height(44.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 8.dp, end = 8.dp)
                                        .size(18.dp),
                                )
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = if (isBn) "বই বা লেখক খুঁজুন..." else "Search books, authors...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = onSearchQueryChange,
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                                            color = MaterialTheme.colorScheme.onSurface,
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(
                                            onSearch = { onSearchSubmit(searchQuery.trim()) },
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .testTag("spotlight_search_input"),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchQueryChange("") },
                                        modifier = Modifier.size(30.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = "Clear",
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onSearchSubmit(searchQuery.trim()) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = if (isBn) "খুঁজুন" else "Search",
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(4.dp))
                                Surface(
                                    onClick = { onSetSearchOpen(false) },
                                    shape = CircleShape,
                                    color = glass.orbBg,
                                    border = BorderStroke(0.5.dp, glass.border),
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("spotlight_close_button"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = stringResource(R.string.cd_close),
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = onRefresh,
                                shape = CircleShape,
                                color = glass.orbBg,
                                border = BorderStroke(1.dp, glass.border),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("header_refresh_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Refresh,
                                        contentDescription = stringResource(R.string.action_refresh),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = { onSetSearchOpen(true) },
                                shape = CircleShape,
                                color = glass.orbBg,
                                border = BorderStroke(1.dp, glass.border),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("header_search_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = stringResource(R.string.action_search),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Wide-layout live dropdown anchor
                if (isWide && isSearchOpen && searchQuery.trim().isNotEmpty()) {
                    HeaderLiveSearchDropdown(
                        query = searchQuery,
                        results = searchResults,
                        isSearching = isSearching,
                        lang = lang,
                        onSelectBook = onSelectSearchBook,
                        onQuickRead = onQuickReadBook,
                        onViewAll = { onSearchSubmit(searchQuery.trim()) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 60.dp, end = 16.dp)
                            .width(420.dp)
                            .zIndex(50f),
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
private fun HeaderLiveSearchDropdown(
    query: String,
    results: List<Book>,
    isSearching: Boolean,
    lang: AppLang,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = glass.barBg,
        border = BorderStroke(1.dp, glass.border),
        shadowElevation = 14.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                when {
                    isSearching && results.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                                strokeCap = StrokeCap.Round,
                            )
                        }
                    }
                    results.isEmpty() -> {
                        Text(
                            text = if (isBn) "\"$query\"-এর জন্য কোনো বই পাওয়া যায়নি" else "No matching books found for \"$query\"",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                    else -> {
                        results.take(6).forEach { book ->
                            Surface(
                                onClick = { onSelectBook(book) },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BookCoverVisual(
                                        book = book,
                                        modifier = Modifier.width(34.dp),
                                        cornerRadius = 4.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(book.author, book.category)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        onClick = { onQuickRead(book) },
                                        shape = CircleShape,
                                        color = glass.orbBg,
                                        border = BorderStroke(0.75.dp, glass.border),
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.AutoStories,
                                                contentDescription = "Quick Read",
                                                tint = MaterialTheme.colorScheme.primary,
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

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (isSearching) {
                        if (isBn) "খোঁজা হচ্ছে..." else "Searching..."
                    } else {
                        "${results.size} ${if (isBn) "টি বই" else "books"}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(
                    onClick = onViewAll,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = if (isBn) "সব ফলাফল দেখুন" else "View All",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}

/**
 * Exact native port of `src/components/layout/BottomNav.tsx`:
 * - Floating 4-Tab Liquid-Glass Capsule supporting tap AND horizontal finger-slide scrubbing
 *   with an elevated Hold/Scrub Pop-Up Pill (`liquid-glass-popup`) hovering above the scrubbed slot
 * - Signed-in Google avatar in the Profile slot
 * - Detached right circular Liquid-Glass Hub Orb showing BOTH Icon AND short label!
 */
@Composable
private fun BoooqdLiquidBottomNav(
    mainTabs: List<CapsuleTabSpec>,
    hubItems: List<HubMenuSpec>,
    activeTab: OpenShelfTab,
    activeHubSection: Int,
    avatarUrl: String?,
    lang: AppLang,
    hubMenuOpen: Boolean,
    onSelectMainTab: (OpenShelfTab) -> Unit,
    onToggleHubMenu: () -> Unit,
    onHubAction: (HubAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val activeMainIdx = mainTabs.indexOfFirst { it.tab == activeTab }
    val isHubDestination = activeMainIdx < 0
    val isHubActive = isHubDestination || hubMenuOpen
    val activeHubSpec = hubItems.firstOrNull { spec ->
        when (val a = spec.action) {
            is HubAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
            is HubAction.Tab -> activeTab == a.tab
        }
    }

    var isScrubbing by remember { mutableStateOf(false) }
    var scrubSlot by remember { mutableIntStateOf(0) }
    var scrubFloat by remember { mutableFloatStateOf(0f) }

    val visualSlot = if (isScrubbing) scrubSlot else activeMainIdx

    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier,
    ) {
        // Popover Liquid-Glass Hub Menu anchored above the right circular orb
        AnimatedVisibility(
            visible = hubMenuOpen,
            enter = fadeIn(
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 180,
                    easing = BoooqdMotion.EmphasizedDecelerateEasing,
                ),
            ) + scaleIn(
                transformOrigin = TransformOrigin(1f, 1f),
                initialScale = 0.9f,
                animationSpec = BoooqdMotion.spatialSpring(),
            ),
            exit = fadeOut(
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 130,
                    easing = BoooqdMotion.EmphasizedAccelerateEasing,
                ),
            ) + scaleOut(
                transformOrigin = TransformOrigin(1f, 1f),
                targetScale = 0.92f,
                animationSpec = BoooqdMotion.effectsSpring(),
            ),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = glass.barBg,
                border = BorderStroke(1.dp, glass.border),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .padding(bottom = 10.dp)
                    .widthIn(min = 186.dp),
            ) {
                Column(
                    modifier = Modifier.padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    hubItems.forEach { item ->
                        val selected = when (val a = item.action) {
                            is HubAction.Section -> activeTab == OpenShelfTab.HUB && activeHubSection == a.index
                            is HubAction.Tab -> activeTab == a.tab
                        }
                        val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0f),
                                )
                                .clickable { onHubAction(item.action) }
                                .padding(horizontal = 12.dp, vertical = 11.dp)
                                .testTag(item.tag),
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        // Bottom Row: [ 4-Tab Liquid-Glass Capsule ]  +  [ Circular Hub Orb with Icon + Label ]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = 276.dp, max = 332.dp),
            ) {
                val capsuleWidthDp = 312.dp
                val density = LocalDensity.current

                // Floating Hold / Slide Popup Pill above the scrubbed tab (`liquid-glass-popup`)
                if (isScrubbing) {
                    val scrubbedSpec = mainTabs[scrubSlot.coerceIn(0, 3)]
                    val scrubLabel = if (lang == AppLang.BN) scrubbedSpec.labelBn else scrubbedSpec.labelEn
                    val slotW = (capsuleWidthDp - 8.dp) / 4f
                    Surface(
                        shape = CircleShape,
                        color = glass.barBg,
                        border = BorderStroke(1.dp, glass.lensBorder),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .offset(x = slotW * scrubFloat.coerceIn(0f, 3f), y = (-50).dp)
                            .widthIn(min = 84.dp)
                            .zIndex(20f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = scrubbedSpec.selectedIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = scrubLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // 4-Tab Liquid-Glass Capsule
                Surface(
                    shape = CircleShape,
                    color = glass.barBg,
                    border = BorderStroke(1.dp, glass.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                        .pointerInput(mainTabs) {
                            val totalW = size.width.toFloat().coerceAtLeast(1f)
                            val padPx = with(density) { 4.dp.toPx() }
                            val slotPx = ((totalW - padPx * 2f) / 4f).coerceAtLeast(1f)
                            detectHorizontalDragGestures(
                                onDragStart = { offset ->
                                    val rel = ((offset.x - padPx) / slotPx).coerceIn(0f, 3.99f)
                                    isScrubbing = true
                                    scrubFloat = (rel - 0.5f).coerceIn(0f, 3f)
                                    scrubSlot = rel.toInt().coerceIn(0, 3)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val rel = ((change.position.x - padPx) / slotPx).coerceIn(0f, 3.99f)
                                    scrubFloat = (rel - 0.5f).coerceIn(0f, 3f)
                                    scrubSlot = rel.toInt().coerceIn(0, 3)
                                },
                                onDragEnd = {
                                    val targetTab = mainTabs[scrubSlot.coerceIn(0, 3)].tab
                                    isScrubbing = false
                                    onSelectMainTab(targetTab)
                                },
                                onDragCancel = {
                                    isScrubbing = false
                                },
                            )
                        },
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                    ) {
                        val slotWidth = maxWidth / 4f
                        if (visualSlot >= 0) {
                            val targetOffset = if (isScrubbing) slotWidth * scrubFloat else slotWidth * visualSlot
                            val lensOffset by animateDpAsState(
                                targetValue = targetOffset,
                                animationSpec = BoooqdMotion.spatialSpring(),
                                label = "capsule_lens_offset",
                            )
                            val lensScale by animateFloatAsState(
                                targetValue = if (isScrubbing) 1.09f else 1f,
                                animationSpec = BoooqdMotion.effectsSpring(),
                                label = "capsule_lens_scale",
                            )
                            // Gliding Liquid-Glass Active Lens
                            Surface(
                                shape = CircleShape,
                                color = glass.lensBg,
                                border = BorderStroke(1.dp, glass.lensBorder),
                                modifier = Modifier
                                    .offset(x = lensOffset)
                                    .width(slotWidth)
                                    .fillMaxHeight()
                                    .graphicsLayer {
                                        scaleX = lensScale
                                        scaleY = lensScale
                                    },
                            ) {}
                        }

                        Row(modifier = Modifier.fillMaxSize()) {
                            mainTabs.forEachIndexed { idx, item ->
                                val selected = if (isScrubbing) scrubSlot == idx else activeTab == item.tab
                                val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                                val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                val isProfileWithAvatar = item.tab == OpenShelfTab.PROFILE && !avatarUrl.isNullOrBlank()

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .clickable { onSelectMainTab(item.tab) }
                                        .testTag(item.tag),
                                ) {
                                    if (isProfileWithAvatar) {
                                        Surface(
                                            shape = CircleShape,
                                            border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                            modifier = Modifier.size(20.dp),
                                        ) {
                                            SubcomposeAsyncImage(
                                                model = avatarUrl,
                                                contentDescription = label,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = label,
                                            tint = tint,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Detached Right Circular Liquid-Glass Hub Orb (`BottomNav.tsx`: Icon + short label)
            val hubLabel = when {
                activeHubSpec != null -> if (lang == AppLang.BN) activeHubSpec.labelBn else activeHubSpec.labelEn
                lang == AppLang.BN -> "আরও"
                else -> "More"
            }
            val hubTint = if (isHubActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

            Surface(
                onClick = onToggleHubMenu,
                shape = CircleShape,
                color = if (isHubActive) glass.lensBg else glass.orbBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isHubActive) glass.lensBorder else glass.border,
                ),
                modifier = Modifier
                    .size(58.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                    .testTag("nav_tab_hub"),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Icon(
                        imageVector = activeHubSpec?.icon ?: if (isHubActive) Icons.Filled.GridView else Icons.Outlined.GridView,
                        contentDescription = hubLabel,
                        tint = hubTint,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = hubLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = if (isHubActive) FontWeight.SemiBold else FontWeight.Medium,
                        color = hubTint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveTabContent(
    state: OpenShelfUiState,
    viewModel: OpenShelfViewModel,
    onResumeReading: (ReadingProgress) -> Unit,
    onOpenLocalPdf: () -> Unit,
) {
    AnimatedContent(
        targetState = state.activeTab,
        transitionSpec = { BoooqdMotion.fadeThrough() },
        label = "active_tab_content",
    ) { targetTab ->
        when (targetTab) {
            OpenShelfTab.HOME -> HomeScreen(
                state = state,
                onSelectBook = { viewModel.openBookDetail(it) },
                onToggleBookmark = { viewModel.toggleBookmark(it) },
                onResumeReading = onResumeReading,
                onSelectCategory = { viewModel.navigateToCategory(it) },
                onSelectAuthor = { viewModel.navigateToAuthor(it) },
                onSelectCollection = { viewModel.openCollection(it) },
                onExploreAllBooks = { viewModel.selectTab(OpenShelfTab.BROWSE) },
                onOpenDemandHub = { viewModel.selectHubSection(0) },
                onOpenCollectionsHub = { viewModel.selectHubSection(1) },
                onOpenAuthorsHub = { viewModel.selectHubSection(2) },
                onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
                onDismissAnnouncement = { viewModel.dismissAnnouncement() },
                onRetry = { viewModel.refreshHome() },
                onLoadMoreHomeFeed = { viewModel.loadMoreHomeFeed() },
                onRetryHomeFeed = { viewModel.retryHomeFeed() },
            )

            OpenShelfTab.BROWSE -> BrowseScreen(
                state = state,
                onQueryChange = { q -> viewModel.updateBrowseFilters(query = q) },
                onCategorySelect = { cat -> viewModel.updateBrowseFilters(category = cat) },
                onLanguageSelect = { langCode -> viewModel.updateBrowseFilters(language = langCode) },
                onClearAuthor = { viewModel.updateBrowseFilters(author = null) },
                onSortSelect = { sort -> viewModel.updateBrowseFilters(sort = sort) },
                onSelectBook = { viewModel.openBookDetail(it) },
                onQuickRead = { viewModel.openBookInReader(it) },
                onSelectAuthor = { viewModel.navigateToAuthor(it) },
                onToggleBookmark = { viewModel.toggleBookmark(it) },
                onLoadMore = { viewModel.reloadBrowse(loadMore = true) },
            )

            OpenShelfTab.UPLOAD -> UploadScreen(
                session = state.prefs.session,
                categories = state.categories,
                quota = state.userQuota,
                lang = state.prefs.lang,
                useBnDigits = state.useBnDigits,
                isUploading = state.isUploadingBook,
                uploadProgress = state.uploadProgress,
                onOpenAuth = { viewModel.setAuthDialogOpen(true) },
                onUploadBook = { pdf, cover, title, author, cat, catId, langCode, desc, year, edition, priv, onDone ->
                    viewModel.uploadBook(pdf, cover, title, author, cat, catId, langCode, desc, year, edition, priv, onDone)
                },
            )

            OpenShelfTab.LIBRARY -> LibraryScreen(
                state = state,
                onSelectBook = { viewModel.openBookDetail(it) },
                onResumeReading = onResumeReading,
                onSelectCollection = { viewModel.openCollection(it) },
                onCreateCollection = { name, desc -> viewModel.createLocalCollection(name, desc) },
                onOpenLocalPdf = onOpenLocalPdf,
                onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
                onClearHistory = { viewModel.clearHistory() },
            )

            OpenShelfTab.HUB -> ExploreHubScreen(
                state = state,
                onSelectSection = { idx -> viewModel.selectHubSection(idx) },
                onToggleVote = { viewModel.toggleRequestVote(it) },
                onCreateRequest = { title, author, catId, note ->
                    viewModel.createBookRequest(title, author, catId, note)
                },
                onOpenFulfilledBook = { bookId -> viewModel.openFulfilledBook(bookId) },
                onSelectCollection = { viewModel.openCollection(it) },
                onSelectAuthor = { viewModel.navigateToAuthor(it) },
                onSelectBook = { viewModel.openBookDetail(it) },
            )

            OpenShelfTab.PROFILE -> ProfileScreen(
                state = state,
                onOpenAuth = { viewModel.setAuthDialogOpen(true) },
                onSignOut = { viewModel.signOut() },
                onUpdateProfile = { name, username, bio -> viewModel.updateProfile(name, username, bio) },
                onOpenPublicProfile = { idOrUser -> viewModel.openPublicProfile(idOrUser) },
                onOpenNotifications = { viewModel.setNotificationsOpen(true) },
                onOpenMoodModal = { viewModel.setMoodModalOpen(true) },
                onOpenAdmin = { viewModel.selectTab(OpenShelfTab.ADMIN) },
                onOpenLegal = { doc -> viewModel.openLegalDoc(doc) },
                onToggleBookVisibility = { bookId, isPriv -> viewModel.toggleBookVisibility(bookId, isPriv) },
                onDeleteOwnBook = { bookId -> viewModel.deleteOwnBook(bookId) },
                onSelectBook = { viewModel.openBookDetail(it) },
                onOpenLibrary = { viewModel.selectTab(OpenShelfTab.LIBRARY) },
                onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
                onSelectCollection = { viewModel.openCollection(it) },
                onSelectLang = { viewModel.setLang(it) },
                onSelectTheme = { viewModel.setTheme(it) },
                onSelectPalette = { viewModel.setPalette(it) },
                onSelectColorTone = { viewModel.setColorTone(it) },
                onToggleBengaliDigits = { viewModel.setBengaliDigits(it) },
                onClearPdfCache = { viewModel.clearPdfCache() },
            )

            OpenShelfTab.ADMIN -> AdminScreen(
                userProfile = state.userProfile,
                pendingBooks = state.adminPendingBooks,
                reports = state.adminReports,
                isLoading = state.isLoadingAdmin,
                lang = state.prefs.lang,
                useBnDigits = state.useBnDigits,
                onRefresh = { viewModel.loadAdminQueue() },
                onApproveBook = { viewModel.adminApproveBook(it) },
                onRejectBook = { id, reason -> viewModel.adminRejectBook(id, reason) },
                onDeleteBook = { viewModel.adminDeleteBook(it) },
                onResolveReport = { id, status -> viewModel.adminResolveReport(id, status) },
                onOpenBookById = { viewModel.openFulfilledBook(it) },
            )
        }
    }
}

@Composable
private fun CollectionDetailOverlay(
    collection: BookCollection,
    books: List<Book>,
    isLoading: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onBack: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onExploreAuthor: (String) -> Unit,
    onRemoveBookFromLocal: (String) -> Unit,
    onDeleteLocalCollection: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val isBn = lang == AppLang.BN

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("collection_detail_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (collection.isLocal) {
                    IconButton(
                        onClick = onDeleteLocalCollection,
                        modifier = Modifier.testTag("collection_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = if (isBn) "বুকলিস্ট মুছুন" else "Delete booklist",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Playlist-style Showcase Card Header (`CollectionsScreen.tsx`)
                item(key = "col_showcase") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp),
                            ) {
                                CollectionSpineShelfGraphic(collection)
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = collection.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${Formatters.number(collection.bookCount, useBnDigits)}" +
                                        (if (isBn) "টি বই" else " books") +
                                        if (!collection.authorFocus.isNullOrBlank()) " · ${collection.authorFocus}" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (!collection.description.isNullOrBlank()) {
                                    Text(
                                        text = collection.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (books.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    Button(
                                        onClick = { onQuickRead(books.first()) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (isBn) "প্রথম বই থেকে পড়া শুরু করুন" else "Start Reading Playlist")
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    isLoading && books.isEmpty() -> {
                        item(key = "col_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeCap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                    books.isEmpty() -> {
                        item(key = "col_empty") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                            ) {
                                Text(
                                    text = if (collection.isLocal) {
                                        if (isBn) "এই বুকলিস্টে এখনো কোনো বই যোগ করা হয়নি" else "No books added to this booklist yet"
                                    } else {
                                        if (isBn) "এই কালেকশনের বইগুলো ক্যাটালগে খুঁজুন" else "Explore books from this collection in the catalog"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!collection.authorFocus.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { onExploreAuthor(collection.authorFocus) },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(
                                            if (isBn) "${collection.authorFocus}-এর বই দেখুন" else "Browse ${collection.authorFocus}",
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        itemsIndexed(books, key = { _, book -> book.id }) { index, book ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectBook(book) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = Formatters.digits((index + 1).toString().padStart(2, '0'), useBnDigits),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(26.dp),
                                    )
                                    BookCoverVisual(
                                        book = book,
                                        modifier = Modifier.width(50.dp),
                                        cornerRadius = 7.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = book.author,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sizeLabel = Formatters.fileSize(book.sizeBytes, useBnDigits)
                                        if (sizeLabel.isNotEmpty() || book.category.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = listOf(book.category, sizeLabel)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (collection.isLocal) {
                                        IconButton(onClick = { onRemoveBookFromLocal(book.id) }) {
                                            Icon(
                                                imageVector = Icons.Outlined.RemoveCircleOutline,
                                                contentDescription = if (isBn) "সরিয়ে ফেলুন" else "Remove book",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
