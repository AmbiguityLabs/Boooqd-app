package com.example.openshelf.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Whatshot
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
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.AuthModalDialog
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.MoodCheckInModal
import com.example.openshelf.ui.components.NotificationsDialog
import com.example.openshelf.ui.components.SpotlightSearchDialog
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
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.OpenShelfTheme
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import com.example.openshelf.ui.viewmodel.OpenShelfViewModel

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
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        tag = "nav_tab_home",
    ),
    if (isSignedIn) {
        CapsuleTabSpec(
            tab = OpenShelfTab.UPLOAD,
            labelEn = "Upload",
            labelBn = "আপলোড",
            selectedIcon = Icons.Rounded.CloudUpload,
            unselectedIcon = Icons.Outlined.CloudUpload,
            tag = "nav_tab_upload",
        )
    } else {
        CapsuleTabSpec(
            tab = OpenShelfTab.BROWSE,
            labelEn = "Browse",
            labelBn = "খুঁজুন",
            selectedIcon = Icons.Rounded.Explore,
            unselectedIcon = Icons.Outlined.Explore,
            tag = "nav_tab_browse",
        )
    },
    CapsuleTabSpec(
        tab = OpenShelfTab.LIBRARY,
        labelEn = "Library",
        labelBn = "লাইব্রেরি",
        selectedIcon = Icons.Rounded.LibraryBooks,
        unselectedIcon = Icons.Outlined.LibraryBooks,
        tag = "nav_tab_library",
    ),
    CapsuleTabSpec(
        tab = OpenShelfTab.PROFILE,
        labelEn = "Profile",
        labelBn = "প্রোফাইল",
        selectedIcon = Icons.Rounded.Person,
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
    add(HubMenuSpec(HubAction.Section(1), "Booklists", "বুকলিস্ট", Icons.Rounded.CollectionsBookmark, "hub_menu_collections"))
    add(HubMenuSpec(HubAction.Section(0), "Requests", "চাহিদা", Icons.Rounded.Whatshot, "hub_menu_demand"))
    add(HubMenuSpec(HubAction.Section(2), "Authors", "লেখক", Icons.Rounded.Group, "hub_menu_authors"))
    if (isSignedIn) {
        add(HubMenuSpec(HubAction.Tab(OpenShelfTab.BROWSE), "Browse", "খুঁজুন", Icons.Rounded.Explore, "hub_menu_browse"))
    }
    if (isSignedIn && isAdminOrMod) {
        add(HubMenuSpec(HubAction.Tab(OpenShelfTab.ADMIN), "Admin", "অ্যাডমিন", Icons.Rounded.AdminPanelSettings, "hub_menu_admin"))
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

    // Dismiss hub menu on back first, then navigate back to Home tab
    BackHandler(enabled = hubMenuOpen) {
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
                val unreadNotifications = state.notifications.count { !it.isRead }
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
                                    icon = { Icon(Icons.Rounded.Explore, contentDescription = null) },
                                    label = { Text(if (state.prefs.lang == AppLang.BN) "খুঁজুন" else "Browse", maxLines = 1) },
                                )
                            }
                            NavigationRailItem(
                                selected = state.activeTab == OpenShelfTab.HUB,
                                onClick = { viewModel.selectHubSection(1) },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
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
                                    icon = { Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null) },
                                    label = { Text(if (state.prefs.lang == AppLang.BN) "অ্যাডমিন" else "Admin", maxLines = 1) },
                                )
                            }
                        }
                        VerticalDivider(color = MaterialTheme.colorScheme.outline)
                        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            BoooqdLiquidHeader(
                                lang = state.prefs.lang,
                                showNotifications = isSignedIn,
                                unreadNotifications = unreadNotifications,
                                onBrandClick = { viewModel.selectTab(OpenShelfTab.HOME) },
                                onOpenNotifications = { viewModel.setNotificationsOpen(true) },
                                onOpenSearch = { viewModel.setSpotlightOpen(true) },
                                onRefresh = { viewModel.refreshHome() },
                                onToggleLang = {
                                    val next = if (state.prefs.lang == AppLang.BN) AppLang.EN else AppLang.BN
                                    viewModel.setLang(next)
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
                                showNotifications = isSignedIn,
                                unreadNotifications = unreadNotifications,
                                onBrandClick = {
                                    hubMenuOpen = false
                                    viewModel.selectTab(OpenShelfTab.HOME)
                                },
                                onOpenNotifications = {
                                    hubMenuOpen = false
                                    viewModel.setNotificationsOpen(true)
                                },
                                onOpenSearch = {
                                    hubMenuOpen = false
                                    viewModel.setSpotlightOpen(true)
                                },
                                onRefresh = { viewModel.refreshHome() },
                                onToggleLang = {
                                    val next = if (state.prefs.lang == AppLang.BN) AppLang.EN else AppLang.BN
                                    viewModel.setLang(next)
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

                        // Exact BookvoidBd Floating Liquid-Glass Capsule BottomNav + Detached Hub Orb
                        BoooqdLiquidBottomNav(
                            mainTabs = mainTabs,
                            hubItems = hubItems,
                            activeTab = state.activeTab,
                            activeHubSection = state.activeHubSection,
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

            // Full-screen Collection Detail overlay
            state.selectedCollection?.let { collection ->
                CollectionDetailOverlay(
                    collection = collection,
                    books = state.selectedCollectionBooks,
                    isLoading = state.isLoadingCollectionBooks,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onBack = { viewModel.closeCollection() },
                    onSelectBook = { book -> viewModel.openBookDetail(book) },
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
                val notesForBook = remember(state.pageNotes, readerSession.book.id) {
                    state.pageNotes.filter { it.bookId == readerSession.book.id }
                }
                PdfReaderScreen(
                    session = readerSession,
                    readerTheme = state.prefs.readerTheme,
                    notesForBook = notesForBook,
                    lang = state.prefs.lang,
                    useBnDigits = state.useBnDigits,
                    onChangeReaderTheme = { theme -> viewModel.setReaderTheme(theme) },
                    onPageChanged = { book, pageIdx, total -> viewModel.saveReadingPage(book, pageIdx, total) },
                    onAddNote = { pageIdx, text -> viewModel.addPageNote(readerSession.book.id, pageIdx, text) },
                    onDeleteNote = { noteId -> viewModel.deletePageNote(noteId) },
                    onClose = { viewModel.closeReader() },
                )
            }

            // Spotlight instant search modal
            if (state.showSpotlightSearch) {
                SpotlightSearchDialog(
                    query = state.spotlightQuery,
                    results = state.spotlightResults,
                    isSearching = state.isSpotlightSearching,
                    lang = state.prefs.lang,
                    onQueryChange = { viewModel.onSpotlightQueryChanged(it) },
                    onSelectBook = { book -> viewModel.openBookDetail(book) },
                    onDismiss = { viewModel.setSpotlightOpen(false) },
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

            // Native-Only Google Sign-In modal (Credential Manager -> Supabase ID Token)
            if (state.showAuthDialog) {
                AuthModalDialog(
                    lang = state.prefs.lang,
                    isLoading = state.authLoading,
                    errorMessage = state.authError,
                    onContinueWithGoogle = { viewModel.signInWithGoogle(context) },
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
 * Circular Liquid-Glass Brand Orb containing the exact `BoooqdBrandLogo` vector +
 * single-line display brand title + circular Liquid-Glass action orbs (Language, Refresh, Search).
 */
@Composable
private fun BoooqdLiquidHeader(
    lang: AppLang,
    showNotifications: Boolean,
    unreadNotifications: Int,
    onBrandClick: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onRefresh: () -> Unit,
    onToggleLang: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    Surface(
        color = MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                // Left Zone: Circular Liquid-Glass B Emblem Orb + Single-Line Display Brand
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

                // Right Zone: Circular Liquid-Glass Action Orbs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleLang,
                        shape = CircleShape,
                        color = glass.orbBg,
                        border = BorderStroke(1.dp, glass.border),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .height(40.dp)
                            .testTag("header_lang_toggle"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = if (lang == AppLang.BN) "EN" else "বাংলা",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (showNotifications) {
                        Surface(
                            onClick = onOpenNotifications,
                            shape = CircleShape,
                            color = glass.orbBg,
                            border = BorderStroke(1.dp, glass.border),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("header_notifications_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = if (lang == AppLang.BN) "নোটিফিকেশন" else "Notifications",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                if (unreadNotifications > 0) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(8.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.error),
                                    )
                                }
                            }
                        }
                    }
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
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.action_refresh),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = onOpenSearch,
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
                                imageVector = Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.action_search),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

/**
 * Exact native port of `src/components/layout/BottomNav.tsx`:
 * Floating 4-Tab Liquid-Glass Capsule with spring-animated gliding lens +
 * detached right circular Liquid-Glass Hub Orb with popover menu (`Booklists`, `Requests`, `Authors`).
 */
@Composable
private fun BoooqdLiquidBottomNav(
    mainTabs: List<CapsuleTabSpec>,
    hubItems: List<HubMenuSpec>,
    activeTab: OpenShelfTab,
    activeHubSection: Int,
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

    Column(
        horizontalAlignment = Alignment.End,
        modifier = modifier,
    ) {
        // Popover Liquid-Glass Hub Menu anchored above the right circular orb
        AnimatedVisibility(
            visible = hubMenuOpen,
            enter = fadeIn() + scaleIn(transformOrigin = TransformOrigin(1f, 1f), initialScale = 0.9f),
            exit = fadeOut() + scaleOut(transformOrigin = TransformOrigin(1f, 1f), targetScale = 0.92f),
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

        // Bottom Row: [ 4-Tab Liquid-Glass Capsule ]  +  [ Circular Hub Orb ]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 4-Tab Liquid-Glass Capsule
            Surface(
                shape = CircleShape,
                color = glass.barBg,
                border = BorderStroke(1.dp, glass.border),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .widthIn(min = 276.dp, max = 332.dp)
                    .height(58.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                ) {
                    val slotWidth = maxWidth / 4f
                    if (activeMainIdx >= 0) {
                        val lensOffset by animateDpAsState(
                            targetValue = slotWidth * activeMainIdx,
                            animationSpec = spring(
                                dampingRatio = 0.72f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "capsule_lens_offset",
                        )
                        // Gliding Liquid-Glass Active Lens
                        Surface(
                            shape = CircleShape,
                            color = glass.lensBg,
                            border = BorderStroke(1.dp, glass.lensBorder),
                            modifier = Modifier
                                .offset(x = lensOffset)
                                .width(slotWidth)
                                .fillMaxHeight(),
                        ) {}
                    }

                    Row(modifier = Modifier.fillMaxSize()) {
                        mainTabs.forEach { item ->
                            val selected = activeTab == item.tab
                            val label = if (lang == AppLang.BN) item.labelBn else item.labelEn
                            val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label,
                                    tint = tint,
                                    modifier = Modifier.size(19.dp),
                                )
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

            // Detached Right Circular Liquid-Glass Hub Orb
            Surface(
                onClick = onToggleHubMenu,
                shape = CircleShape,
                color = if (isHubActive) MaterialTheme.colorScheme.primaryContainer else glass.orbBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isHubActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else glass.border,
                ),
                modifier = Modifier
                    .size(58.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape, clip = false)
                    .testTag("nav_tab_hub"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = activeHubSpec?.icon ?: Icons.Rounded.GridView,
                        contentDescription = if (lang == AppLang.BN) "আরও" else "More",
                        tint = if (isHubActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp),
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
    when (state.activeTab) {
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
            onDismissAnnouncement = { viewModel.dismissAnnouncement() },
            onRetry = { viewModel.refreshHome() },
        )

        OpenShelfTab.BROWSE -> BrowseScreen(
            state = state,
            onQueryChange = { q -> viewModel.updateBrowseFilters(query = q) },
            onCategorySelect = { cat -> viewModel.updateBrowseFilters(category = cat) },
            onLanguageSelect = { langCode -> viewModel.updateBrowseFilters(language = langCode) },
            onClearAuthor = { viewModel.updateBrowseFilters(author = null) },
            onSortSelect = { sort -> viewModel.updateBrowseFilters(sort = sort) },
            onSelectBook = { viewModel.openBookDetail(it) },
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

@Composable
private fun CollectionDetailOverlay(
    collection: BookCollection,
    books: List<Book>,
    isLoading: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onBack: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onExploreAuthor: (String) -> Unit,
    onRemoveBookFromLocal: (String) -> Unit,
    onDeleteLocalCollection: () -> Unit,
) {
    BackHandler(onBack = onBack)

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
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = collection.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${Formatters.number(collection.bookCount, useBnDigits)}" +
                            if (lang == AppLang.BN) "টি বই" else " books",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (collection.isLocal) {
                    IconButton(
                        onClick = onDeleteLocalCollection,
                        modifier = Modifier.testTag("collection_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (lang == AppLang.BN) "বুকলিস্ট মুছুন" else "Delete booklist",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            if (isLoading && books.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (!collection.description.isNullOrBlank()) {
                        item(key = "col_desc") {
                            Text(
                                text = collection.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (books.isEmpty()) {
                        item(key = "col_empty") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                            ) {
                                Text(
                                    text = if (collection.isLocal) {
                                        if (lang == AppLang.BN) "এই বুকলিস্টে এখনো কোনো বই যোগ করা হয়নি" else "No books added to this booklist yet"
                                    } else {
                                        if (lang == AppLang.BN) "এই কালেকশনের বইগুলো ক্যাটালগে খুঁজুন" else "Explore books from this collection in the catalog"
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
                                            if (lang == AppLang.BN) {
                                                "${collection.authorFocus}-এর বই দেখুন"
                                            } else {
                                                "Browse ${collection.authorFocus}"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(books, key = { it.id }) { book ->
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
                                    BookCoverVisual(
                                        book = book,
                                        modifier = Modifier.width(56.dp),
                                        cornerRadius = 8.dp,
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
                                            Spacer(Modifier.height(4.dp))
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
                                                imageVector = Icons.Rounded.RemoveCircleOutline,
                                                contentDescription = if (lang == AppLang.BN) "সরিয়ে ফেলুন" else "Remove book",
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
