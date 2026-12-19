@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example.openshelf.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.openshelf.core.HardwareProfile
import com.example.openshelf.core.HardwareTier
import com.example.openshelf.data.CrashLogEntry
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.AnimatedBottomNavUploadIcon
import com.example.openshelf.ui.components.AppUpdateAvailableDialog
import com.example.openshelf.ui.components.AuthModalDialog
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.BookReadOpeningStageOverlay
import com.example.openshelf.ui.components.BooklistMultiAssignDialog
import com.example.openshelf.ui.components.BoooqdBackdropState
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.BoooqdCelebrationController
import com.example.openshelf.ui.components.BoooqdGlassToastHost
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.BoooqdScrollCollapseState
import com.example.openshelf.ui.components.BoooqdSlideOverDrawer
import com.example.openshelf.ui.components.BoooqdUpgradedBottomBar
import com.example.openshelf.ui.components.CapsuleTabItemSpec
import com.example.openshelf.ui.components.CollectionSpineShelfGraphic
import com.example.openshelf.ui.components.CollapsingLiquidHeader
import com.example.openshelf.ui.components.CrashLogViewerDialog
import com.example.openshelf.ui.components.EdgeSwipeBackWrapper
import com.example.openshelf.ui.components.HubDestinationAction
import com.example.openshelf.ui.components.HubMenuItemSpec
import com.example.openshelf.ui.components.LocalBoooqdBackdrop
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.MoodCheckInModal
import com.example.openshelf.ui.components.BoooqdModernIcons
import com.example.openshelf.ui.components.NotificationsDialog
import com.example.openshelf.ui.components.PaginationControlsBar
import com.example.openshelf.ui.components.SlickAnimatedNavIcon
import com.example.openshelf.ui.components.TabLongPressShortcut
import com.example.openshelf.ui.components.LocalUnsavedGuardController
import com.example.openshelf.ui.components.TopSearchResultsOverlay
import com.example.openshelf.ui.components.UnreadCrashPromptDialog
import com.example.openshelf.ui.components.UnsavedGuardController
import com.example.openshelf.ui.screens.AdminScreen
import com.example.openshelf.ui.screens.AuthorMiniAppScreen
import com.example.openshelf.ui.screens.BookDetailScreen
import com.example.openshelf.ui.screens.BrowseScreen
import com.example.openshelf.ui.screens.ExploreHubScreen
import com.example.openshelf.ui.screens.HomeScreen
import com.example.openshelf.ui.screens.LegalScreen
import com.example.openshelf.ui.screens.LibraryScreen
import com.example.openshelf.ui.screens.PdfReaderScreen
import com.example.openshelf.ui.screens.ProfileScreen
import com.example.openshelf.ui.screens.PublicProfileScreen
import com.example.openshelf.ui.screens.RequestsScreen
import com.example.openshelf.ui.screens.SettingsScreen
import com.example.openshelf.ui.screens.UploadScreen
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.openshelf.ui.theme.OpenShelfTheme
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdTextFieldColors
import com.example.openshelf.ui.theme.rememberBoooqdMotionPolicy
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import com.example.openshelf.ui.viewmodel.OpenShelfViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val SAFE_EXPORT_FILENAME_REGEX = Regex("""[^\p{L}\p{N}._\- ]""")

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun capsuleMainTabsFor(): List<CapsuleTabItemSpec> = listOf(
    CapsuleTabItemSpec(
        tab = OpenShelfTab.HOME,
        labelEn = "Home",
        labelBn = "হোম",
        selectedIcon = BoooqdModernIcons.HomeFilled,
        unselectedIcon = BoooqdModernIcons.HomeOutline,
        tag = "nav_tab_home",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.BROWSE,
        labelEn = "Explore",
        labelBn = "এক্সপ্লোর",
        selectedIcon = BoooqdModernIcons.ExploreFilled,
        unselectedIcon = BoooqdModernIcons.ExploreOutline,
        tag = "nav_tab_browse",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.UPLOAD,
        labelEn = "Upload",
        labelBn = "আপলোড",
        selectedIcon = BoooqdModernIcons.UploadFilled,
        unselectedIcon = BoooqdModernIcons.UploadOutline,
        tag = "nav_tab_upload",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.LIBRARY,
        labelEn = "Library",
        labelBn = "লাইব্রেরি",
        selectedIcon = BoooqdModernIcons.LibraryFilled,
        unselectedIcon = BoooqdModernIcons.LibraryOutline,
        tag = "nav_tab_library",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.PROFILE,
        labelEn = "You",
        labelBn = "প্রোফাইল",
        selectedIcon = BoooqdModernIcons.UserFilled,
        unselectedIcon = BoooqdModernIcons.UserOutline,
        tag = "nav_tab_profile",
    ),
)

private fun hubPopoverItemsFor(isSignedIn: Boolean, isAdminOrMod: Boolean): List<HubMenuItemSpec> = buildList {
    add(HubMenuItemSpec(HubDestinationAction.Section(1), "Booklists", "বুকলিস্ট", Icons.Rounded.CollectionsBookmark, "hub_menu_collections"))
    add(HubMenuItemSpec(HubDestinationAction.Section(2), "Authors", "লেখক", Icons.Rounded.Group, "hub_menu_authors"))
    add(HubMenuItemSpec(HubDestinationAction.Section(3), "Community", "কমিউনিটি", Icons.Rounded.Explore, "hub_menu_explore"))
    if (isSignedIn && isAdminOrMod) {
        add(HubMenuItemSpec(HubDestinationAction.Tab(OpenShelfTab.ADMIN), "Admin", "অ্যাডমিন", Icons.Rounded.AdminPanelSettings, "hub_menu_admin"))
    }
}

private fun titleForTab(tab: OpenShelfTab, lang: AppLang): String {
    val bn = lang == AppLang.BN
    return when (tab) {
        OpenShelfTab.HOME -> if (bn) "হোম" else "Home"
        OpenShelfTab.BROWSE -> if (bn) "ক্যাটালগ খুঁজুন" else "Browse"
        OpenShelfTab.UPLOAD -> if (bn) "বই আপলোড" else "Upload"
        OpenShelfTab.LIBRARY -> if (bn) "লাইব্রেরি" else "Library"
        OpenShelfTab.HUB -> if (bn) "কমিউনিটি হাব" else "Explore"
        OpenShelfTab.PROFILE -> if (bn) "প্রোফাইল" else "Profile"
        OpenShelfTab.SETTINGS -> if (bn) "সেটিংস" else "Settings"
        OpenShelfTab.ADMIN -> if (bn) "অ্যাডমিন" else "Admin"
    }
}

@Composable
fun OpenShelfApp(
    viewModel: OpenShelfViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current

    var hubMenuOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var activeToastMessage by remember { mutableStateOf<String?>(null) }
    var showCrashLogsDialog by remember { mutableStateOf(false) }
    var unreadCrashPromptEntry by remember { mutableStateOf<CrashLogEntry?>(null) }
    var crashLogCount by remember { mutableIntStateOf(0) }
    var openAppearanceToken by remember { mutableIntStateOf(0) }

    val scrollCollapseState = remember { BoooqdScrollCollapseState() }
    val celebrationController = remember { BoooqdCelebrationController() }
    val unsavedGuardController = remember { UnsavedGuardController() }
    val motionPolicy = rememberBoooqdMotionPolicy()
    val appScope = rememberCoroutineScope()
    val beyondViewportPages = remember(context) {
        if (HardwareProfile.snapshot(context).tier == HardwareTier.CONSTRAINED) 0 else 1
    }

    LaunchedEffect(Unit) {
        val savedLogs = withContext(Dispatchers.IO) { CrashLogStore.loadLogs(context) }
        crashLogCount = savedLogs.size
        unreadCrashPromptEntry = savedLogs.firstOrNull { it.isUnread }
    }

    LaunchedEffect(
        state.activeTab,
        state.activeHubSection,
        state.selectedBook?.id,
        state.selectedCollection?.id,
        state.activeReader?.book?.id,
        state.activeAuthorMiniApp,
        state.publicProfile?.id,
    ) {
        val activeScreenLabel = when {
            state.activeReader != null -> "Reader: ${state.activeReader?.book?.id ?: "unknown"}"
            state.selectedBook != null -> "BookDetail: ${state.selectedBook?.id ?: "unknown"}"
            state.selectedCollection != null -> "Collection: ${state.selectedCollection?.id ?: "unknown"}"
            state.activeAuthorMiniApp != null -> "AuthorMiniApp: ${state.activeAuthorMiniApp}"
            state.publicProfile != null -> "PublicProfile: ${state.publicProfile?.id}"
            state.activeTab == OpenShelfTab.HUB -> "Tab: HUB (section=${state.activeHubSection})"
            else -> "Tab: ${state.activeTab.name}"
        }
        CrashLogStore.updateLastScreen(activeScreenLabel)
    }

    val systemLanguage = remember(configuration) {
        configuration.locales.get(0)?.language ?: Locale.getDefault().language
    }
    LaunchedEffect(systemLanguage) {
        viewModel.syncSystemLanguage(systemLanguage)
    }

    LaunchedEffect(state.activeTab, state.prefs.lang) {
        scrollCollapseState.onTabChanged(state.activeTab, titleForTab(state.activeTab, state.prefs.lang))
    }

    LaunchedEffect(scrollCollapseState.isActivelyScrolling) {
        while (scrollCollapseState.isActivelyScrolling) {
            kotlinx.coroutines.delay(65L)
            val elapsed = (System.nanoTime() / 1_000_000L) - scrollCollapseState.lastScrollDeltaAtMs
            if (elapsed >= 130L) {
                scrollCollapseState.onVerticalScrollStopped()
                break
            }
        }
    }

    val stageScrollConnection = remember(scrollCollapseState) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (kotlin.math.abs(consumed.y) > 0.5f) {
                    scrollCollapseState.onVerticalScrollDelta(consumed.y)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                scrollCollapseState.onVerticalScrollStopped()
                return Velocity.Zero
            }
        }
    }

    val exportPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*"),
    ) { uri ->
        viewModel.exportPendingBookToUri(uri)
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            activeToastMessage = msg
            delay(2700L)
            if (activeToastMessage == msg) {
                activeToastMessage = null
                viewModel.clearSnackbar()
            }
        }
    }

    var hasUnsavedUploadDraft by remember { mutableStateOf(false) }
    var discardUploadDraftToken by remember { mutableIntStateOf(0) }
    var pendingUploadExitAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    var bookDetailHasUnsavedReview by remember { mutableStateOf(false) }
    var bookDetailBackAttemptToken by remember { mutableIntStateOf(0) }

    fun guardedLeaveUpload(targetTab: OpenShelfTab? = null, action: () -> Unit) {
        val leavingUpload = state.activeTab == OpenShelfTab.UPLOAD &&
            hasUnsavedUploadDraft &&
            targetTab != OpenShelfTab.UPLOAD
        if (leavingUpload) {
            pendingUploadExitAction = action
        } else {
            action()
        }
    }

    BackHandler(enabled = drawerOpen) {
        drawerOpen = false
    }
    BackHandler(enabled = !drawerOpen && state.showSpotlightSearch) {
        viewModel.setSpotlightOpen(false)
    }
    BackHandler(enabled = !drawerOpen && !state.showSpotlightSearch && hubMenuOpen) {
        hubMenuOpen = false
    }
    BackHandler(
        enabled = !drawerOpen &&
            !hubMenuOpen &&
            state.activeTab != OpenShelfTab.HOME &&
            state.activeAuthorMiniApp == null &&
            state.selectedBook == null &&
            state.selectedCollection == null &&
            state.activeReader == null &&
            state.publicProfile == null &&
            !state.isLoadingPublicProfile &&
            state.activeLegalDoc == null &&
            !state.showSpotlightSearch &&
            !state.showAuthDialog &&
            !state.showMoodModal &&
            !state.showNotificationsDialog &&
            !state.showUpdateDialog,
    ) {
        guardedLeaveUpload(OpenShelfTab.HOME) { viewModel.selectTab(OpenShelfTab.HOME) }
    }

    val latestState by rememberUpdatedState(state)
    val resumeReadingAction: (ReadingProgress) -> Unit = remember(viewModel) {
        { prog ->
            val cur = latestState
            val book = cur.allCachedBooks.firstOrNull { it.id == prog.bookId }
                ?: cur.bookmarks.firstOrNull { it.id == prog.bookId }
                ?: cur.history.firstOrNull { it.id == prog.bookId }
                ?: cur.browseResults.firstOrNull { it.id == prog.bookId }
                ?: Book(
                    id = prog.bookId,
                    title = prog.bookTitle,
                    author = prog.bookAuthor,
                    category = "",
                    coverUrl = prog.coverUrl,
                    localFilePath = prog.localFilePath,
                )
            viewModel.openBookInReader(book)
        }
    }

    OpenShelfTheme(
        themeSetting = state.prefs.themeSetting,
        palette = state.prefs.palette,
        colorTone = state.prefs.colorTone,
        lang = state.prefs.lang,
        glassStyle = state.prefs.bottomNavGlassStyle,
        glassFrostLevel = state.prefs.glassFrostLevel,
    ) {
        val glass = LocalBoooqdGlass.current
        SideEffect {
            val window = context.findActivity()?.window
            if (window != null && !view.isInEditMode) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !glass.isDark
                controller.isAppearanceLightNavigationBars = !glass.isDark
            }
        }

        CompositionLocalProvider(
            LocalBoooqdScrollCollapse provides scrollCollapseState,
            LocalBoooqdCelebration provides celebrationController,
            LocalBoooqdMotionPolicy provides motionPolicy,
            LocalUnsavedGuardController provides unsavedGuardController,
        ) {
            BoooqdAtmosphericBackdrop {
                val isSignedIn = state.prefs.session != null
                val isAdminOrMod = state.userProfile?.isAdminOrMod == true
                val mainTabs = remember { capsuleMainTabsFor() }
                val navPrefs = state.prefs.bottomNavPrefs
                val visibleMainTabs = remember(mainTabs, navPrefs.hiddenTabs) {
                    val filtered = mainTabs.filter { it.tab.name !in navPrefs.hiddenTabs }
                    if (filtered.size >= 2) filtered else mainTabs.take(2)
                }
                val hubItems = remember(isSignedIn, isAdminOrMod, mainTabs, visibleMainTabs) {
                    val base = hubPopoverItemsFor(isSignedIn, isAdminOrMod)
                    val visibleSet = visibleMainTabs.map { it.tab }.toSet()
                    val hiddenMainEntries = mainTabs
                        .filter { it.tab !in visibleSet }
                        .map { spec ->
                            HubMenuItemSpec(
                                action = HubDestinationAction.Tab(spec.tab),
                                labelEn = spec.labelEn,
                                labelBn = spec.labelBn,
                                icon = spec.selectedIcon,
                                tag = "${spec.tag}_hub",
                            )
                        }
                    hiddenMainEntries + base
                }
                val unreadNotifs = remember(state.notifications) { state.notifications.count { !it.isRead } }
                val isBn = state.prefs.lang == AppLang.BN

                // GPU-friendly stage recess & dim scrim (deferred into graphicsLayer/drawBehind to avoid
                // full-tree recompositions and expensive full-screen RenderEffect blurs)
                val backdropScaleState = animateFloatAsState(
                    targetValue = if (drawerOpen) 0.975f else 1f,
                    animationSpec = BoooqdMotion.silkyEnterTween(260),
                    label = "backdrop_recess_scale",
                )
                val dimAlphaState = animateFloatAsState(
                    targetValue = if (drawerOpen) {
                        if (glass.isDark) 0.28f else 0.16f
                    } else {
                        0f
                    },
                    animationSpec = BoooqdMotion.silkyEnterTween(240),
                    label = "backdrop_dim_alpha",
                )
                val showDimScrim by remember { derivedStateOf { dimAlphaState.value > 0.005f } }

                val isDarkGlass by rememberUpdatedState(glass.isDark)
                val quickContinueReading: () -> Unit = remember(resumeReadingAction) {
                    {
                        val latest = latestState.readingProgress.firstOrNull()
                        if (latest != null) resumeReadingAction(latest)
                    }
                }
                val toggleDarkLight: () -> Unit = remember(viewModel) {
                    {
                        viewModel.setTheme(if (isDarkGlass) AppThemeSetting.LIGHT else AppThemeSetting.DARK)
                    }
                }

                // Synchronized HorizontalPager for main bottom-capsule tabs (#6 Swipe to switch tabs)
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { mainTabs.size })
                val isOnMainCapsuleTab = mainTabs.any { it.tab == state.activeTab }
                var lastSyncedPagerIdx by remember { mutableIntStateOf(0) }
                var wasOnMainCapsuleTab by remember { mutableStateOf(isOnMainCapsuleTab) }
                var isProgrammaticScroll by remember { mutableStateOf(false) }

                LaunchedEffect(state.activeTab, isOnMainCapsuleTab, mainTabs) {
                    val idx = mainTabs.indexOfFirst { it.tab == state.activeTab }
                    if (idx >= 0) {
                        lastSyncedPagerIdx = idx
                        if (pagerState.currentPage != idx) {
                            isProgrammaticScroll = true
                            try {
                                if (wasOnMainCapsuleTab) {
                                    pagerState.animateScrollToPage(idx, animationSpec = BoooqdMotion.moveTween(210))
                                } else {
                                    pagerState.scrollToPage(idx)
                                }
                            } finally {
                                isProgrammaticScroll = false
                            }
                        }
                    }
                    wasOnMainCapsuleTab = isOnMainCapsuleTab
                }

                LaunchedEffect(pagerState, mainTabs) {
                    snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
                        .distinctUntilChanged()
                        .collect { (settled, scrolling) ->
                            if (!scrolling && !isProgrammaticScroll && settled != lastSyncedPagerIdx) {
                                lastSyncedPagerIdx = settled
                                val target = mainTabs[settled.coerceIn(0, mainTabs.lastIndex)].tab
                                if (target != latestState.activeTab) {
                                    viewModel.selectTab(target)
                                }
                            }
                        }
                }

                val pagerSlotFractionProvider: () -> Float? = remember(pagerState, isOnMainCapsuleTab, mainTabs, visibleMainTabs) {
                    {
                        if (!isOnMainCapsuleTab) {
                            null
                        } else if (visibleMainTabs.size == mainTabs.size) {
                            pagerState.currentPage + pagerState.currentPageOffsetFraction
                        } else {
                            val rawIdx = pagerState.currentPage.coerceIn(0, mainTabs.lastIndex)
                            val rawTab = mainTabs[rawIdx].tab
                            val curVis = visibleMainTabs.indexOfFirst { it.tab == rawTab }
                            if (curVis < 0) {
                                null
                            } else {
                                val off = pagerState.currentPageOffsetFraction
                                val neighborRawIdx = if (off >= 0f) {
                                    (rawIdx + 1).coerceAtMost(mainTabs.lastIndex)
                                } else {
                                    (rawIdx - 1).coerceAtLeast(0)
                                }
                                val neighborVis = visibleMainTabs.indexOfFirst { it.tab == mainTabs[neighborRawIdx].tab }
                                if (neighborVis >= 0) {
                                    curVis + (neighborVis - curVis) * kotlin.math.abs(off)
                                } else {
                                    curVis.toFloat()
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    // Main stage container (reads animated scale strictly in graphicsLayer phase)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = backdropScaleState.value
                                scaleX = s
                                scaleY = s
                            },
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                val isWide = maxWidth >= 600.dp

                        if (isWide) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                // Tab Idea #8: Bar becomes a menu (adaptive NavigationRail on wide displays)
                                NavigationRail(
                                    containerColor = glass.barBg,
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .statusBarsPadding()
                                        .navigationBarsPadding(),
                                ) {
                                    Spacer(Modifier.height(8.dp))
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { guardedLeaveUpload(OpenShelfTab.HOME) { viewModel.selectTab(OpenShelfTab.HOME) } },
                                    ) {
                                        BoooqdBrandLogo(modifier = Modifier.size(30.dp))
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    NavigationRailItem(
                                        selected = drawerOpen,
                                        onClick = { drawerOpen = true },
                                        icon = {
                                            Icon(Icons.Rounded.Menu, contentDescription = if (isBn) "মেনু" else "Menu", modifier = Modifier.size(22.dp))
                                        },
                                        label = null,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    mainTabs.forEach { item ->
                                        val selected = state.activeTab == item.tab
                                        val label = if (isBn) item.labelBn else item.labelEn
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { guardedLeaveUpload(item.tab) { viewModel.selectTab(item.tab) } },
                                            icon = {
                                                if (item.tab == OpenShelfTab.UPLOAD) {
                                                    AnimatedBottomNavUploadIcon(
                                                        isUploading = state.isUploadingBook,
                                                        uploadProgressFlow = viewModel.uploadProgressFlow,
                                                        selected = selected,
                                                        selectedIcon = item.selectedIcon,
                                                        unselectedIcon = item.unselectedIcon,
                                                        contentDescription = label,
                                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        size = 22.dp,
                                                        lang = state.prefs.lang,
                                                    )
                                                } else {
                                                    SlickAnimatedNavIcon(
                                                        selected = selected,
                                                        selectedIcon = item.selectedIcon,
                                                        unselectedIcon = item.unselectedIcon,
                                                        contentDescription = label,
                                                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        size = 22.dp,
                                                        showActivePill = false,
                                                    )
                                                }
                                            },
                                            label = null,
                                            modifier = Modifier.testTag(item.tag),
                                        )
                                    }
                                    val hubSel = state.activeTab == OpenShelfTab.HUB
                                    NavigationRailItem(
                                        selected = hubSel,
                                        onClick = { guardedLeaveUpload(OpenShelfTab.HUB) { viewModel.selectHubSection(3) } },
                                        icon = {
                                            SlickAnimatedNavIcon(
                                                selected = hubSel,
                                                selectedIcon = Icons.Filled.Apps,
                                                unselectedIcon = Icons.Outlined.Apps,
                                                contentDescription = if (isBn) "আরও" else "More",
                                                tint = if (hubSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                size = 22.dp,
                                                showActivePill = false,
                                            )
                                        },
                                        label = null,
                                        modifier = Modifier.testTag("nav_tab_hub"),
                                    )
                                    if (isSignedIn && isAdminOrMod) {
                                        val adminSel = state.activeTab == OpenShelfTab.ADMIN
                                        NavigationRailItem(
                                            selected = adminSel,
                                            onClick = { guardedLeaveUpload(OpenShelfTab.ADMIN) { viewModel.selectTab(OpenShelfTab.ADMIN) } },
                                            icon = {
                                                SlickAnimatedNavIcon(
                                                    selected = adminSel,
                                                    selectedIcon = Icons.Filled.AdminPanelSettings,
                                                    unselectedIcon = Icons.Outlined.AdminPanelSettings,
                                                    contentDescription = if (isBn) "অ্যাডমিন" else "Admin",
                                                    tint = if (adminSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    size = 22.dp,
                                                    showActivePill = false,
                                                )
                                            },
                                            label = null,
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Spacer(Modifier.height(8.dp))
                                }
                                VerticalDivider(color = glass.borderSubtle)
                                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    CollapsingLiquidHeader(
                                        lang = state.prefs.lang,
                                        isWide = true,
                                        collapseFractionProvider = { scrollCollapseState.collapseFraction },
                                        sectionTitleProvider = { scrollCollapseState.collapsedTitle },
                                        isSearchOpen = state.showSpotlightSearch,
                                        searchQuery = state.spotlightQuery,
                                        onOpenDrawer = {
                                            drawerOpen = true
                                        },
                                        onBrandClick = { guardedLeaveUpload(OpenShelfTab.HOME) { viewModel.selectTab(OpenShelfTab.HOME) } },
                                        onSetSearchOpen = { viewModel.setSpotlightOpen(it) },
                                        onSearchQueryChange = { viewModel.onSpotlightQueryChanged(it) },
                                        onSearchSubmit = { q ->
                                            viewModel.setSpotlightOpen(true)
                                            viewModel.submitDatabaseSearch(q)
                                        },
                                        onOpenRequests = { viewModel.openRequestsScreen() },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .navigationBarsPadding(),
                                    ) {
                                        TabHostContainer(
                                            state = state,
                                            viewModel = viewModel,
                                            isOnMainCapsuleTab = isOnMainCapsuleTab,
                                            mainTabs = mainTabs,
                                            pagerState = pagerState,
                                            beyondViewportPages = beyondViewportPages,
                                            hasUnsavedUploadDraft = hasUnsavedUploadDraft,
                                            discardUploadDraftToken = discardUploadDraftToken,
                                            crashLogCount = crashLogCount,
                                            openAppearanceToken = openAppearanceToken,
                                            onOpenCrashLogs = { showCrashLogsDialog = true },
                                            onUnsavedUploadDraftChanged = { hasUnsavedUploadDraft = it },
                                            onResumeReading = resumeReadingAction,
                                            onExportBook = { book ->
                                                viewModel.downloadBookForOfflineOrExport(book) { readyBook ->
                                                    val safeName = readyBook.title
                                                        .replace(SAFE_EXPORT_FILENAME_REGEX, "")
                                                        .trim()
                                                        .ifBlank { "boooqd_book" }
                                                        .take(60)
                                                    exportPdfLauncher.launch("$safeName.pdf")
                                                }
                                            },
                                        )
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
                                        TopSearchResultsOverlay(
                                            visible = state.showSpotlightSearch,
                                            isWide = true,
                                            query = state.spotlightQuery,
                                            results = state.spotlightResults,
                                            isSearching = state.isSpotlightSearching,
                                            lang = state.prefs.lang,
                                            onSelectBook = { viewModel.openBookDetail(it) },
                                            onQuickRead = { book ->
                                                viewModel.setSpotlightOpen(false)
                                                viewModel.openBookInReader(book)
                                            },
                                            onViewAll = { viewModel.openBrowseWithQuery(state.spotlightQuery.trim()) },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                                                .zIndex(30f),
                                        )
                                    }
                                }
                            }
                        } else {
                            // Compact Handheld: Collapsing Top Header + Pager Main Tabs + Lightweight Floating Capsule Bar
                            val navBackdropGlass = LocalBoooqdGlass.current
                            val backdropLayer = rememberGraphicsLayer()
                            val backdropState = remember(backdropLayer) { BoooqdBackdropState(backdropLayer) }
                            CompositionLocalProvider(LocalBoooqdBackdrop provides backdropState) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .onGloballyPositioned { backdropState.rootOffset.value = it.positionInRoot() }
                                            .drawWithContent {
                                                if (!backdropState.isFailed &&
                                                    !backdropLayer.isReleased &&
                                                    size.width >= 1f &&
                                                    size.height >= 1f
                                                ) {
                                                    val ok = runCatching {
                                                        backdropLayer.record {
                                                            this@drawWithContent.drawContent()
                                                        }
                                                        drawLayer(backdropLayer)
                                                    }.isSuccess
                                                    if (!ok) {
                                                        backdropState.isFailed = true
                                                        this@drawWithContent.drawContent()
                                                    }
                                                } else {
                                                    this@drawWithContent.drawContent()
                                                }
                                            },
                                    ) {
                                    // Prevent any child screen inside the recorded backdrop layer from
                                    // recursively sampling backdropLayer (which causes a native RenderNode crash).
                                    CompositionLocalProvider(LocalBoooqdBackdrop provides null) {
                                    CollapsingLiquidHeader(
                                        lang = state.prefs.lang,
                                        isWide = false,
                                        collapseFractionProvider = { scrollCollapseState.collapseFraction },
                                        sectionTitleProvider = { scrollCollapseState.collapsedTitle },
                                        isSearchOpen = state.showSpotlightSearch,
                                        searchQuery = state.spotlightQuery,
                                        onOpenDrawer = {
                                            hubMenuOpen = false
                                            drawerOpen = true
                                        },
                                        onBrandClick = {
                                            hubMenuOpen = false
                                            guardedLeaveUpload(OpenShelfTab.HOME) { viewModel.selectTab(OpenShelfTab.HOME) }
                                        },
                                        onSetSearchOpen = { open ->
                                            hubMenuOpen = false
                                            viewModel.setSpotlightOpen(open)
                                        },
                                        onSearchQueryChange = { viewModel.onSpotlightQueryChanged(it) },
                                        onSearchSubmit = { q ->
                                            viewModel.setSpotlightOpen(true)
                                            viewModel.submitDatabaseSearch(q)
                                        },
                                        onOpenRequests = {
                                            hubMenuOpen = false
                                            viewModel.openRequestsScreen()
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .nestedScroll(stageScrollConnection)
                                            .pointerInput(scrollCollapseState) {
                                                val touchSlop = viewConfiguration.touchSlop
                                                var lastTapUpAtMs = 0L
                                                var lastTapPos = Offset.Zero
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(
                                                        requireUnconsumed = false,
                                                        pass = PointerEventPass.Initial,
                                                    )
                                                    val downTime = System.currentTimeMillis()
                                                    val downPos = down.position
                                                    val downId = down.id
                                                    var movedTooFar = false
                                                    var upPos = downPos
                                                    while (true) {
                                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                                        if (ev.changes.size > 1) movedTooFar = true
                                                        val c = ev.changes.firstOrNull { it.id == downId }
                                                        if (c == null || !c.pressed) {
                                                            if (c != null) upPos = c.position
                                                            break
                                                        }
                                                        if ((c.position - downPos).getDistance() > touchSlop) {
                                                            movedTooFar = true
                                                        }
                                                    }
                                                    val upTime = System.currentTimeMillis()
                                                    if (!movedTooFar && (upTime - downTime) <= 260L) {
                                                        if (lastTapUpAtMs > 0L &&
                                                            (upTime - lastTapUpAtMs) <= 340L &&
                                                            (upPos - lastTapPos).getDistance() <= touchSlop * 3f
                                                        ) {
                                                            scrollCollapseState.revealBottomNav(fromHold = false)
                                                            lastTapUpAtMs = 0L
                                                        } else {
                                                            lastTapUpAtMs = upTime
                                                            lastTapPos = upPos
                                                        }
                                                    } else {
                                                        lastTapUpAtMs = 0L
                                                    }
                                                }
                                            },
                                    ) {
                                        val launchPdfExport: (Book) -> Unit = remember(exportPdfLauncher) {
                                            { readyBook ->
                                                val safeName = readyBook.title
                                                    .replace(SAFE_EXPORT_FILENAME_REGEX, "")
                                                    .trim()
                                                    .ifBlank { "boooqd_book" }
                                                    .take(60)
                                                exportPdfLauncher.launch("$safeName.pdf")
                                            }
                                        }
                                        TabHostContainer(
                                            state = state,
                                            viewModel = viewModel,
                                            isOnMainCapsuleTab = isOnMainCapsuleTab,
                                            mainTabs = mainTabs,
                                            pagerState = pagerState,
                                            beyondViewportPages = beyondViewportPages,
                                            hasUnsavedUploadDraft = hasUnsavedUploadDraft,
                                            discardUploadDraftToken = discardUploadDraftToken,
                                            crashLogCount = crashLogCount,
                                            openAppearanceToken = openAppearanceToken,
                                            onOpenCrashLogs = { showCrashLogsDialog = true },
                                            onUnsavedUploadDraftChanged = { hasUnsavedUploadDraft = it },
                                            onResumeReading = resumeReadingAction,
                                            onExportBook = { book ->
                                                viewModel.downloadBookForOfflineOrExport(book, launchPdfExport)
                                            },
                                        )
                                        // Dismiss active top search when tapping below the header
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
                                        TopSearchResultsOverlay(
                                            visible = state.showSpotlightSearch,
                                            isWide = false,
                                            query = state.spotlightQuery,
                                            results = state.spotlightResults,
                                            isSearching = state.isSpotlightSearching,
                                            lang = state.prefs.lang,
                                            onSelectBook = { viewModel.openBookDetail(it) },
                                            onQuickRead = { book ->
                                                viewModel.setSpotlightOpen(false)
                                                viewModel.openBookInReader(book)
                                            },
                                            onViewAll = { viewModel.openBrowseWithQuery(state.spotlightQuery.trim()) },
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                                                .zIndex(30f),
                                        )
                                    }
                                    }
                                }

                                // Gentle full-screen dim scrim when the More popover is open
                                AnimatedVisibility(
                                    visible = hubMenuOpen,
                                    enter = fadeIn(tween(150)),
                                    exit = fadeOut(tween(120)),
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .zIndex(22f),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Color.Black.copy(
                                                    alpha = if (navBackdropGlass.isDark) 0.42f else 0.22f,
                                                ),
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                onClick = { hubMenuOpen = false },
                                            ),
                                    )
                                }

                                // Stable memoized callbacks to minimize bottom bar recompositions
                                val isScrollingHiddenProvider: () -> Boolean = remember(scrollCollapseState) {
                                    {
                                        scrollCollapseState.isActivelyScrolling &&
                                            !scrollCollapseState.isBottomNavHoldRevealed &&
                                            !scrollCollapseState.isBottomNavForceRevealed
                                    }
                                }
                                val onHoldRevealBar: () -> Unit = remember(scrollCollapseState) {
                                    { scrollCollapseState.revealBottomNav(fromHold = true) }
                                }
                                val onSelectMainTabCallback: (OpenShelfTab) -> Unit = remember(viewModel) {
                                    { tab ->
                                        hubMenuOpen = false
                                        guardedLeaveUpload(tab) { viewModel.selectTab(tab) }
                                    }
                                }
                                val onToggleHubMenuCallback: () -> Unit = remember(viewModel) {
                                    {
                                        if (latestState.showSpotlightSearch) viewModel.setSpotlightOpen(false)
                                        hubMenuOpen = !hubMenuOpen
                                    }
                                }
                                val onHubActionCallback: (HubDestinationAction) -> Unit = remember(viewModel) {
                                    { action ->
                                        hubMenuOpen = false
                                        when (action) {
                                            is HubDestinationAction.Section -> guardedLeaveUpload(OpenShelfTab.HUB) {
                                                viewModel.selectHubSection(action.index)
                                            }
                                            is HubDestinationAction.Tab -> guardedLeaveUpload(action.tab) {
                                                viewModel.selectTab(action.tab)
                                            }
                                        }
                                    }
                                }
                                val shortcutsProvider: (OpenShelfTab) -> List<TabLongPressShortcut> = remember(viewModel, isBn) {
                                    { tab ->
                                        when (tab) {
                                            OpenShelfTab.HOME -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                    icon = Icons.Rounded.CollectionsBookmark,
                                                    onClick = { viewModel.selectHubSection(1) },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "থিম" else "Theme",
                                                    icon = Icons.Rounded.Mood,
                                                    onClick = {
                                                        guardedLeaveUpload(OpenShelfTab.SETTINGS) {
                                                            openAppearanceToken++
                                                            viewModel.selectTab(OpenShelfTab.SETTINGS)
                                                        }
                                                    },
                                                ),
                                            )
                                            OpenShelfTab.BROWSE -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বইয়ের চাহিদা" else "Requests",
                                                    icon = Icons.Rounded.LocalFireDepartment,
                                                    onClick = { viewModel.openRequestsScreen() },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "লেখক" else "Authors",
                                                    icon = Icons.Rounded.Group,
                                                    onClick = { viewModel.selectHubSection(2) },
                                                ),
                                            )
                                            OpenShelfTab.UPLOAD -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                    icon = Icons.Rounded.Explore,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { viewModel.openCatalogBrowse() } },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বইয়ের অনুরোধ" else "Requests",
                                                    icon = Icons.Rounded.LocalFireDepartment,
                                                    onClick = { guardedLeaveUpload(latestState.activeTab) { viewModel.openRequestsScreen() } },
                                                ),
                                            )
                                            OpenShelfTab.LIBRARY -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                    icon = Icons.Rounded.CollectionsBookmark,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.HUB) { viewModel.selectHubSection(1) } },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                    icon = Icons.Rounded.Explore,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { viewModel.openCatalogBrowse() } },
                                                ),
                                            )
                                            OpenShelfTab.PROFILE -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "নোটিফিকেশন" else "Notifications",
                                                    icon = Icons.Rounded.Notifications,
                                                    onClick = { viewModel.setNotificationsOpen(true) },
                                                ),
                                            )
                                            else -> emptyList()
                                        }
                                    }
                                }

                                // Sleek edgeless iPhone-style floating bottom bar with real backdrop blur
                                BoooqdUpgradedBottomBar(
                                    mainTabs = visibleMainTabs,
                                    hubItems = hubItems,
                                    activeTab = state.activeTab,
                                    activeHubSection = state.activeHubSection,
                                    pagerSlotFractionProvider = pagerSlotFractionProvider,
                                    collapseFraction = 0f,
                                    isScrollingHiddenProvider = isScrollingHiddenProvider,
                                    onHoldReveal = onHoldRevealBar,
                                    isUploadingBook = state.isUploadingBook,
                                    uploadProgressFlow = viewModel.uploadProgressFlow,
                                    avatarUrl = state.userProfile?.avatarUrl,
                                    lang = state.prefs.lang,
                                    hubMenuOpen = hubMenuOpen,
                                    glassStyle = state.prefs.bottomNavGlassStyle,
                                    navPrefs = navPrefs,
                                    shortcutsForTab = shortcutsProvider,
                                    onSelectMainTab = onSelectMainTabCallback,
                                    onToggleHubMenu = onToggleHubMenuCallback,
                                    onHubAction = onHubActionCallback,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .zIndex(25f)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                                }
                            }
                        }
                    }

                    // Full-screen Author Mini-App overlay wrapped in EdgeSwipeBackWrapper
                    AnimatedVisibility(
                        visible = state.activeAuthorMiniApp != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.activeAuthorMiniApp?.let { authorName ->
                            val key = viewModel.showcaseKeyForAuthor(authorName)
                            val showcasePrefs = state.showcasePrefsMap[key] ?: com.example.openshelf.model.AuthorShowcasePrefs()
                            val normAuthorKey = com.example.openshelf.model.BookArchiveMetaCodec.normalizeAuthorKey(authorName)
                            val authorMetaEntry = (state.remoteAuthors + state.createdAuthors).firstOrNull {
                                com.example.openshelf.model.BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normAuthorKey
                            }
                            EdgeSwipeBackWrapper(onBack = { viewModel.closeAuthorMiniApp() }) {
                                AuthorMiniAppScreen(
                                    authorName = authorName,
                                    books = state.activeAuthorMiniAppBooks,
                                    collections = state.activeAuthorMiniAppCollections,
                                    activeTab = state.activeAuthorMiniAppTab,
                                    isLoading = state.isLoadingAuthorMiniApp,
                                    showcaseKey = key,
                                    showcasePrefs = showcasePrefs,
                                    bookmarkedIds = state.bookmarkedIds,
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onSelectTab = { viewModel.selectAuthorMiniAppTab(it) },
                                    onSaveShowcasePrefs = { updated -> viewModel.saveShowcasePrefs(key, updated) },
                                    onSelectBook = { book -> viewModel.openBookDetail(book) },
                                    onQuickRead = { book -> viewModel.openBookInReader(book) },
                                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                                    onSelectCollection = { col -> viewModel.openCollection(col) },
                                    onBack = { viewModel.closeAuthorMiniApp() },
                                    authorBio = authorMetaEntry?.bio,
                                    authorAvatarOverride = authorMetaEntry?.avatarUrl,
                                    isFollowing = normAuthorKey in state.followedAuthors,
                                    isNotifying = normAuthorKey in state.notifiedAuthors,
                                    canEditAuthorMeta = state.prefs.session != null,
                                    onToggleFollow = { viewModel.toggleAuthorFollow(authorName) },
                                    onToggleNotify = { viewModel.toggleAuthorNotify(authorName) },
                                    onSaveAuthorMeta = { av, bio -> viewModel.saveAuthorBioAndPhoto(authorName, av, bio) },
                                )
                            }
                        }
                    }

                    // Full-screen Collection Detail overlay wrapped in EdgeSwipeBackWrapper (#10 Swipe back anywhere)
                    AnimatedVisibility(
                        visible = state.selectedCollection != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.selectedCollection?.let { collection ->
                            EdgeSwipeBackWrapper(onBack = { viewModel.closeCollection() }) {
                                val candidatePool = remember(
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
                                val currentUserId = state.prefs.session?.userId
                                val isAdminOrMod = state.userProfile?.isAdminOrMod == true
                                val canManageCol = viewModel.isCollectionEditableByUser(collection)
                                val managedPool = remember(
                                    state.localCollections,
                                    state.publicCollections,
                                    state.savedPublicCollections,
                                    collection,
                                    currentUserId,
                                    isAdminOrMod,
                                ) {
                                    val cloudEditable = (state.publicCollections + state.savedPublicCollections)
                                        .filter { viewModel.isCollectionEditableByUser(it) }
                                    val combined = (listOfNotNull(collection.takeIf { canManageCol }) +
                                        state.localCollections + cloudEditable).distinctBy { it.id }
                                    combined
                                }
                                CollectionDetailOverlay(
                                    collection = collection,
                                    books = state.selectedCollectionBooks,
                                    isLoading = state.isLoadingCollectionBooks,
                                    canManageCollection = canManageCol,
                                    currentUserId = currentUserId,
                                    isAdminOrMod = isAdminOrMod,
                                    localCollections = managedPool,
                                    candidateBooks = candidatePool,
                                    historyBooks = state.history,
                                    bookmarkBooks = state.bookmarks,
                                    myUploads = state.myUploads,
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    booklistSearchQuery = state.booklistSearchQuery,
                                    booklistSearchResults = state.booklistSearchResults,
                                    isBooklistSearching = state.isBooklistSearching,
                                    onBooklistSearchQueryChange = { viewModel.onBooklistSearchQueryChanged(it) },
                                    isSavedPublicCollection = state.savedPublicCollections.any { it.id == collection.id },
                                    onToggleSavePublicCollection = { viewModel.toggleSavePublicCollection(collection) },
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onLoadBooksByIds = { ids -> viewModel.loadBooksByIdsCached(ids) },
                                    onBack = { viewModel.closeCollection() },
                                    onSelectBook = { book -> viewModel.openBookDetail(book) },
                                    onQuickRead = { book -> viewModel.openBookInReader(book) },
                                    onExploreAuthor = { author -> viewModel.openAuthorMiniApp(author) },
                                    onRemoveBookFromLocal = { bookId ->
                                        viewModel.removeBookFromManagedCollection(collection.id, bookId)
                                    },
                                    onRemoveBooksFromLocal = { bookIds ->
                                        viewModel.removeBooksFromManagedCollection(collection.id, bookIds)
                                    },
                                    onToggleCollectionBooks = { colId, bks ->
                                        viewModel.toggleBooksInManagedCollection(colId, bks)
                                    },
                                    onAddBooksToCollections = { colIds, bks ->
                                        viewModel.addBooksToManagedCollections(colIds, bks)
                                    },
                                    onRemoveBooksFromCollection = { colId, bookIds ->
                                        viewModel.removeBooksFromManagedCollection(colId, bookIds)
                                    },
                                    onCreateCollectionWithBooks = { name, bks ->
                                        viewModel.createBooklistAndAddBooks(name, bks)
                                    },
                                    onReorderCollectionBooks = { colId, orderedIds ->
                                        viewModel.reorderBooksInManagedCollection(colId, orderedIds)
                                    },
                                    onRenameCollection = { colId, newName ->
                                        viewModel.updateManagedCollectionMetadata(colId, newName)
                                    },
                                    onUpdateCollectionMetadata = { newName, newDesc, newTone ->
                                        viewModel.updateManagedCollectionMetadata(collection.id, newName, newDesc, newTone)
                                    },
                                    onDeleteCollectionById = { colId ->
                                        viewModel.deleteManagedCollection(colId)
                                    },
                                    onDeleteLocalCollection = {
                                        viewModel.deleteManagedCollection(collection.id)
                                    },
                                    onCustomizeCopy = {
                                        viewModel.duplicatePublicCollectionToPersonal(collection, state.selectedCollectionBooks)
                                    },
                                    onQuickEditBook = { b, title, author, cat, desc, langCode ->
                                        viewModel.quickEditUploadedBook(b, title, author, cat, desc, langCode)
                                    },
                                )
                            }
                        }
                    }

                    // Dedicated full-screen Requests overlay (entry in top-right header)
                    AnimatedVisibility(
                        visible = state.showRequestsScreen,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        EdgeSwipeBackWrapper(onBack = { viewModel.closeRequestsScreen() }) {
                            RequestsScreen(
                                state = state,
                                onBack = { viewModel.closeRequestsScreen() },
                                onToggleVote = { viewModel.toggleRequestVote(it) },
                                onFetchLinkMetadata = { url -> viewModel.fetchRequestLinkMetadata(url) },
                                onCreateRequest = { title, author, catId, note, link, niche, cover, refs ->
                                    viewModel.createBookRequest(
                                        title = title,
                                        author = author,
                                        categoryId = catId,
                                        note = note,
                                        resourceLink = link,
                                        customNiche = niche,
                                        coverUrl = cover,
                                        referenceImageUrls = refs,
                                    )
                                },
                                onUpdateRequest = { reqId, title, author, catId, note, link, niche, cover, refs ->
                                    viewModel.updateBookRequest(
                                        requestId = reqId,
                                        title = title,
                                        author = author,
                                        categoryId = catId,
                                        note = note,
                                        resourceLink = link,
                                        customNiche = niche,
                                        coverUrl = cover,
                                        referenceImageUrls = refs,
                                    )
                                },
                                onOpenFulfilledBook = { bookId ->
                                    viewModel.closeRequestsScreen()
                                    viewModel.openFulfilledBook(bookId)
                                },
                                onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
                                onFulfillRequest = { req -> viewModel.startFulfillRequestUpload(req) },
                                onDeleteRequest = { req -> viewModel.deleteBookRequest(req) },
                                onOpenBook = { book ->
                                    viewModel.closeRequestsScreen()
                                    viewModel.openBookDetail(book)
                                },
                            )
                        }
                    }

                    // Full-screen Book Detail overlay wrapped in EdgeSwipeBackWrapper
                    AnimatedVisibility(
                        visible = state.selectedBook != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.selectedBook?.let { selectedBook ->
                            val isCached = state.cachedPdfIds.contains(selectedBook.id) ||
                                !selectedBook.localFilePath.isNullOrBlank()
                            EdgeSwipeBackWrapper(
                                onBack = {
                                    if (bookDetailHasUnsavedReview) {
                                        bookDetailBackAttemptToken++
                                    } else {
                                        viewModel.closeBookDetail()
                                    }
                                },
                            ) {
                                val pdfPrepareProgress by viewModel.pdfPrepareProgressFlow.collectAsStateWithLifecycle()
                                val currentUserId = state.prefs.session?.userId
                                val canManage = (currentUserId != null && selectedBook.uploaderId == currentUserId) ||
                                    state.userProfile?.isAdminOrMod == true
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
                                    pdfDownloadProgress = pdfPrepareProgress,
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onBack = { viewModel.closeBookDetail() },
                                    onReadOnline = { book -> viewModel.openBookInReader(book) },
                                    onDownloadPdf = { book ->
                                        viewModel.downloadBookForOfflineOrExport(book) { readyBook ->
                                            val fmt = com.example.openshelf.core.BookFormatSupport.resolveBookFormat(book = readyBook)
                                            val safeName = readyBook.title
                                                .replace(SAFE_EXPORT_FILENAME_REGEX, "")
                                                .trim()
                                                .ifBlank { "boooqd_book" }
                                                .take(60)
                                            exportPdfLauncher.launch("$safeName.$fmt")
                                        }
                                    },
                                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                                    onToggleLike = { book -> viewModel.toggleLike(book) },
                                    onSelectAuthor = { author -> viewModel.openAuthorMiniApp(author) },
                                    onSelectCategory = { cat -> viewModel.navigateToCategory(cat) },
                                    onSelectRelatedBook = { rel -> viewModel.openBookDetail(rel) },
                                    onAddToCollection = { colId, b -> viewModel.addBookToManagedCollection(colId, b) },
                                    onSubmitReview = { rating, body -> viewModel.postReview(selectedBook.id, rating, body) },
                                    onOpenPublicProfile = { uploaderId -> viewModel.openPublicProfile(uploaderId) },
                                    onReportBook = { bookId, reason, details -> viewModel.submitBookReport(bookId, reason, details) },
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    onToggleCollection = { colId, b -> viewModel.toggleBooksInManagedCollection(colId, listOf(b)) },
                                    onCreateCollectionWithBook = { name, b -> viewModel.createBooklistAndAddBook(name, b) },
                                    candidateBooksForBooklist = remember(
                                        state.history,
                                        state.bookmarks,
                                        state.myUploads,
                                        state.allCachedBooks,
                                    ) {
                                        (state.history + state.bookmarks + state.myUploads + state.allCachedBooks)
                                            .distinctBy { it.id }
                                    },
                                    myUploadsForBooklist = state.myUploads,
                                    onLoadBooksByIdsForBooklist = { ids -> viewModel.loadBooksByIdsCached(ids) },
                                    onToggleCollectionBooks = { colId, books ->
                                        viewModel.toggleBooksInManagedCollection(colId, books)
                                    },
                                    onCreateCollectionWithBooks = { name, books ->
                                        viewModel.createBooklistAndAddBooks(name, books)
                                    },
                                    onReorderCollectionBooks = { colId, orderedIds ->
                                        viewModel.reorderBooksInManagedCollection(colId, orderedIds)
                                    },
                                    onRenameCollection = { colId, newName ->
                                        viewModel.updateManagedCollectionMetadata(colId, newName)
                                    },
                                    onDeleteCollection = { colId ->
                                        viewModel.deleteManagedCollection(colId)
                                    },
                                    booklistSearchQuery = state.booklistSearchQuery,
                                    booklistSearchResults = state.booklistSearchResults,
                                    isBooklistSearching = state.isBooklistSearching,
                                    onBooklistSearchQueryChange = { viewModel.onBooklistSearchQueryChanged(it) },
                                    onAddBooksToCollections = { colIds, books ->
                                        viewModel.addBooksToManagedCollections(colIds, books)
                                    },
                                    onRemoveBooksFromCollection = { colId, bookIds ->
                                        viewModel.removeBooksFromManagedCollection(colId, bookIds)
                                    },
                                    downloadRecord = state.downloadRecords[selectedBook.id],
                                    onPauseDownload = { book -> viewModel.pauseBookDownload(book.id) },
                                    onResumeDownload = { book -> viewModel.startOrResumeBookDownload(book) },
                                    onDeleteDownload = { book -> viewModel.deleteBookDownload(book.id) },
                                    onSelectHashtag = { tag ->
                                        viewModel.closeBookDetail()
                                        viewModel.openBrowseWithQuery(tag)
                                    },
                                    backAttemptToken = bookDetailBackAttemptToken,
                                    onHasUnsavedReviewChanged = { bookDetailHasUnsavedReview = it },
                                    isOffline = state.isOffline,
                                    editions = state.selectedBookEditions,
                                    publicCollections = state.selectedBookPublicCollections,
                                    canManageBook = canManage,
                                    onSelectEdition = { ed -> viewModel.openBookDetail(ed) },
                                    onUploadNewEdition = { b -> viewModel.startNewEditionUpload(b) },
                                    onSelectPublicCollection = { col -> viewModel.openCollection(col) },
                                    onTogglePrivacy = { b, priv ->
                                        if (state.userProfile?.isAdminOrMod == true && b.uploaderId != state.prefs.session?.userId) {
                                            viewModel.adminToggleBookVisibility(b.id, priv)
                                        } else {
                                            viewModel.toggleBookVisibility(b.id, priv)
                                        }
                                    },
                                    onDeleteOwnBook = { b ->
                                        if (state.userProfile?.isAdminOrMod == true && b.uploaderId != state.prefs.session?.userId) {
                                            viewModel.adminDeleteBook(b.id)
                                        } else {
                                            viewModel.deleteOwnBook(b.id)
                                        }
                                        viewModel.closeBookDetail()
                                    },
                                    isUpdatingCover = state.isUpdatingBookCover,
                                    onUpdateBookCover = { b, uri -> viewModel.updateBookCover(b, uri) },
                                    onDeleteBookCover = { b -> viewModel.deleteBookCover(b) },
                                )
                            }
                        }
                    }

                    // Live Book Read Opening Stage
                    val prepBook = state.preparingBook
                    if (state.isPreparingPdf && !state.isPreparingForDownload && prepBook != null) {
                        val openingProgress by viewModel.pdfPrepareProgressFlow.collectAsStateWithLifecycle()
                        BookReadOpeningStageOverlay(
                            book = prepBook,
                            progress = openingProgress,
                            lang = state.prefs.lang,
                            useBnDigits = state.useBnDigits,
                        )
                    }

                    // Full-screen Public Contributor Profile overlay
                    if (state.publicProfile != null || state.isLoadingPublicProfile) {
                        EdgeSwipeBackWrapper(onBack = { viewModel.closePublicProfile() }) {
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
                                publicCollections = state.publicProfileCollections,
                                followerCount = state.publicProfileFollowerCount,
                                isFollowing = state.publicProfileIFollow,
                                currentUserId = state.prefs.session?.userId,
                                onToggleFollow = { viewModel.toggleCreatorFollow() },
                                onSelectCollection = { col ->
                                    viewModel.closePublicProfile()
                                    viewModel.openCollection(col)
                                },
                            )
                        }
                    }

                    // Full-screen Legal Policies overlay
                    state.activeLegalDoc?.let { docKind ->
                        EdgeSwipeBackWrapper(onBack = { viewModel.closeLegalDoc() }) {
                            LegalScreen(
                                docKind = docKind,
                                lang = state.prefs.lang,
                                onSelectDoc = { viewModel.openLegalDoc(it) },
                                onBack = { viewModel.closeLegalDoc() },
                            )
                        }
                    }

                    // Full-screen Native PDF Reader overlay with safe edge-swipe back
                    state.activeReader?.let { readerSession ->
                        val isReaderBookCached = state.cachedPdfIds.contains(readerSession.book.id) ||
                            !readerSession.book.localFilePath.isNullOrBlank()
                        val readerOfflineProgress by viewModel.readerOfflineSaveProgressFlow.collectAsStateWithLifecycle()
                        EdgeSwipeBackWrapper(onBack = { viewModel.closeReader() }) {
                            PdfReaderScreen(
                                session = readerSession,
                                readerTheme = state.prefs.readerTheme,
                                viewMode = state.prefs.readerViewMode,
                                fitMode = state.prefs.readerFitMode,
                                invertMode = state.prefs.readerInvertMode,
                                warmth = state.prefs.readerWarmth,
                                doubleTapZoom = state.prefs.readerDoubleTapZoom,
                                tapZonesEnabled = state.prefs.readerTapZones,
                                keepScreenOn = state.prefs.readerKeepScreenOn,
                                isCachedOffline = isReaderBookCached,
                                isSavingOffline = state.isSavingReaderOffline,
                                offlineSaveProgress = readerOfflineProgress,
                                notebookPrefs = state.prefs.notebookPrefs,
                                annotations = state.activeBookAnnotations,
                                canUndo = state.canUndoMark,
                                canRedo = state.canRedoMark,
                                lang = state.prefs.lang,
                                useBnDigits = state.useBnDigits,
                                onChangeReaderTheme = { theme -> viewModel.setReaderTheme(theme) },
                                onChangeViewMode = { mode -> viewModel.setReaderViewMode(mode) },
                                onChangeFitMode = { fit -> viewModel.setReaderFitMode(fit) },
                                onChangeInvertMode = { inv -> viewModel.setReaderInvertMode(inv) },
                                onChangeWarmth = { w -> viewModel.setReaderWarmth(w) },
                                onChangeDoubleTapZoom = { z -> viewModel.setReaderDoubleTapZoom(z) },
                                onToggleTapZones = { en -> viewModel.setReaderTapZones(en) },
                                onToggleKeepScreenOn = { keep -> viewModel.setReaderKeepScreenOn(keep) },
                                onSaveOffline = { book -> viewModel.saveCurrentBookOfflineInReader(book) },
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
                                onOpenPdfDescriptor = { s -> viewModel.openPdfDescriptorForSession(s) },
                                onRetryOpenPdfDescriptor = { s -> viewModel.retryPdfDescriptorForSession(s) },
                                onClose = { viewModel.closeReader() },
                                onUploadLocalPdf = { file, title -> viewModel.sendLocalPdfToUpload(file, title) },
                                downloadRecord = state.downloadRecords[readerSession.book.id],
                                onPrepareEbookFile = { s, onProg -> viewModel.prepareEbookFileForSession(s, onProg) },
                                onRetryEbookSession = { s -> viewModel.refreshEbookReaderSession(s) },
                                onStartBookDownload = { book -> viewModel.startOrResumeBookDownload(book) },
                                onPauseBookDownload = { bookId -> viewModel.pauseBookDownload(bookId) },
                                onExportBook = { readyBook ->
                                    viewModel.downloadBookForOfflineOrExport(readyBook) { b ->
                                        val fmt = com.example.openshelf.core.BookFormatSupport.resolveBookFormat(book = b)
                                        val safeName = b.title
                                            .replace(SAFE_EXPORT_FILENAME_REGEX, "")
                                            .trim()
                                            .ifBlank { "boooqd_book" }
                                            .take(60)
                                        exportPdfLauncher.launch("$safeName.$fmt")
                                    }
                                },
                            )
                        }
                    }
                        }
                    }

                    if (showDimScrim) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .drawBehind {
                                    val a = dimAlphaState.value
                                    if (a > 0.002f) drawRect(Color.Black.copy(alpha = a))
                                }
                                .zIndex(55f),
                        )
                    }

                    // Root Overlays placed OUTSIDE SharedTransitionLayout so NO book cover can ever bleed above them
                    BoooqdSlideOverDrawer(
                        visible = drawerOpen,
                        lang = state.prefs.lang,
                        activeTab = state.activeTab,
                        activeHubSection = state.activeHubSection,
                        userProfile = state.userProfile,
                        unreadNotificationCount = unreadNotifs,
                        crashLogCount = crashLogCount,
                        isAdminOrMod = isSignedIn && isAdminOrMod,
                        feedPrefs = state.prefs.feedPrefs,
                        hasContinueReading = state.readingProgress.isNotEmpty(),
                        onDismiss = { drawerOpen = false },
                        onSelectTab = { tab -> guardedLeaveUpload(tab) { viewModel.selectTab(tab) } },
                        onSelectHubSection = { idx -> guardedLeaveUpload(OpenShelfTab.HUB) { viewModel.selectHubSection(idx) } },
                        onOpenThumbSearch = { viewModel.setSpotlightOpen(true) },
                        onOpenMood = { viewModel.setMoodModalOpen(true) },
                        onOpenNotifications = { viewModel.setNotificationsOpen(true) },
                        onOpenCrashLogs = { showCrashLogsDialog = true },
                        onOpenAuth = { viewModel.setAuthDialogOpen(true) },
                        onQuickContinueReading = quickContinueReading,
                        onToggleDarkLight = toggleDarkLight,
                        onOpenThemes = {
                            guardedLeaveUpload(OpenShelfTab.SETTINGS) {
                                openAppearanceToken++
                                viewModel.selectTab(OpenShelfTab.SETTINGS)
                            }
                        },
                        onCustomizeMenu = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { viewModel.selectTab(OpenShelfTab.SETTINGS) } },
                    )

                    // Modals
                    if (state.showMoodModal) {
                        MoodCheckInModal(
                            currentPalette = state.prefs.palette,
                            isDark = glass.isDark,
                            lang = state.prefs.lang,
                            onSelectMood = { preset ->
                                viewModel.applyMoodPreset(preset)
                            },
                            onDismiss = { viewModel.setMoodModalOpen(false) },
                        )
                    }

                    if (state.showNotificationsDialog) {
                        NotificationsDialog(
                            notifications = state.notifications,
                            lang = state.prefs.lang,
                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                            onDismiss = { viewModel.setNotificationsOpen(false) },
                        )
                    }

                    if (state.showAuthDialog) {
                        AuthModalDialog(
                            lang = state.prefs.lang,
                            isLoading = state.authLoading,
                            errorMessage = state.authError,
                            onContinueWithEmail = { email, password ->
                                viewModel.signInWithEmail(email, password)
                            },
                            onContinueWithGoogle = { viewModel.signInWithGoogle(context) },
                            onDismiss = { viewModel.setAuthDialogOpen(false) },
                        )
                    }

                    if (state.showUpdateDialog) {
                        state.appUpdateInfo?.let { updateInfo ->
                            AppUpdateAvailableDialog(
                                updateInfo = updateInfo,
                                lang = state.prefs.lang,
                                useBnDigits = state.useBnDigits,
                                isDownloading = state.isDownloadingUpdate,
                                downloadProgress = state.updateDownloadProgress,
                                downloadedBytes = state.updateDownloadedBytes,
                                totalBytes = state.updateTotalBytes,
                                downloadedApkPath = state.downloadedUpdateApkPath,
                                downloadError = state.updateDownloadError,
                                needsInstallPermission = state.needsInstallPermission,
                                hasInstallPermission = state.hasInstallPermission,
                                installState = state.updateInstallState,
                                onStartDownload = { viewModel.startInAppUpdateDownload() },
                                onCancelDownload = { viewModel.cancelInAppUpdateDownload() },
                                onInstallNow = { viewModel.installDownloadedUpdate(context) },
                                onFallbackSystemInstall = { viewModel.fallbackToSystemApkInstaller(context) },
                                onConsumePendingInstallIntent = { viewModel.consumePendingInstallConfirmIntent() },
                                onOpenPermissionSettings = { viewModel.openInstallPermissionSettings(context) },
                                onRefreshPermission = { viewModel.refreshInstallPermissionState(context) },
                                onDismissLater = { viewModel.dismissUpdateDialog(suppressForVersion = true) },
                                onDismissClose = { viewModel.dismissUpdateDialog(suppressForVersion = false) },
                            )
                        }
                    }

                    pendingUploadExitAction?.let { proceed ->
                        com.example.openshelf.ui.components.UnsavedChangesDialog(
                            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.UPLOAD_DRAFT,
                            lang = state.prefs.lang,
                            onKeepEditing = { pendingUploadExitAction = null },
                            onDiscard = {
                                pendingUploadExitAction = null
                                discardUploadDraftToken++
                                hasUnsavedUploadDraft = false
                                proceed()
                            },
                        )
                    }

                    unreadCrashPromptEntry?.let { unreadEntry ->
                        if (!showCrashLogsDialog) {
                            UnreadCrashPromptDialog(
                                entry = unreadEntry,
                                lang = state.prefs.lang,
                                onViewLogs = {
                                    unreadCrashPromptEntry = null
                                    CrashLogStore.markAllRead(context)
                                    showCrashLogsDialog = true
                                },
                                onDismiss = {
                                    unreadCrashPromptEntry = null
                                    CrashLogStore.markAllRead(context)
                                },
                            )
                        }
                    }

                    if (showCrashLogsDialog) {
                        CrashLogViewerDialog(
                            lang = state.prefs.lang,
                            useBnDigits = state.useBnDigits,
                            onLogsChanged = {
                                appScope.launch {
                                    crashLogCount = withContext(Dispatchers.IO) { CrashLogStore.loadLogs(context).size }
                                }
                            },
                            onDismiss = { showCrashLogsDialog = false },
                        )
                    }

                    // Interaction #17: Floating Liquid-Glass Toast Open/Close Banner
                    BoooqdGlassToastHost(
                        message = activeToastMessage,
                        isSuccess = true,
                        onDismiss = {
                            activeToastMessage = null
                            viewModel.clearSnackbar()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(85f)
                            .navigationBarsPadding()
                            .padding(
                                horizontal = 16.dp,
                                vertical = if (state.selectedBook == null && state.activeReader == null) 96.dp else 20.dp,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabHostContainer(
    state: OpenShelfUiState,
    viewModel: OpenShelfViewModel,
    isOnMainCapsuleTab: Boolean,
    mainTabs: List<CapsuleTabItemSpec>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    beyondViewportPages: Int,
    hasUnsavedUploadDraft: Boolean,
    discardUploadDraftToken: Int,
    crashLogCount: Int,
    openAppearanceToken: Int,
    onOpenCrashLogs: () -> Unit,
    onUnsavedUploadDraftChanged: (Boolean) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onExportBook: (Book) -> Unit,
) {
    val targetPair = isOnMainCapsuleTab to (if (isOnMainCapsuleTab) null else state.activeTab)
    AnimatedContent(
        targetState = targetPair,
        transitionSpec = { BoooqdMotion.fadeThrough() },
        label = "tab_host_container",
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) { (usePager, nonMainTab) ->
        if (usePager) {
            // Tab Idea #6: Swipe horizontally across main tabs (lock swipe while an upload draft is unsaved)
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = beyondViewportPages,
                key = { pageIdx -> mainTabs[pageIdx.coerceIn(0, mainTabs.lastIndex)].tab.name },
                userScrollEnabled = !(state.activeTab == OpenShelfTab.UPLOAD && hasUnsavedUploadDraft),
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
            ) { pageIdx ->
                val tabAtPage = mainTabs[pageIdx.coerceIn(0, mainTabs.lastIndex)].tab
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                ) {
                    SingleTabContent(
                        targetTab = tabAtPage,
                        state = state,
                        viewModel = viewModel,
                        discardUploadDraftToken = discardUploadDraftToken,
                        crashLogCount = crashLogCount,
                        openAppearanceToken = openAppearanceToken,
                        onOpenCrashLogs = onOpenCrashLogs,
                        onUnsavedUploadDraftChanged = onUnsavedUploadDraftChanged,
                        onResumeReading = onResumeReading,
                        onExportBook = onExportBook,
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
            ) {
                SingleTabContent(
                    targetTab = nonMainTab ?: state.activeTab,
                    state = state,
                    viewModel = viewModel,
                    discardUploadDraftToken = discardUploadDraftToken,
                    crashLogCount = crashLogCount,
                    openAppearanceToken = openAppearanceToken,
                    onOpenCrashLogs = onOpenCrashLogs,
                    onUnsavedUploadDraftChanged = onUnsavedUploadDraftChanged,
                    onResumeReading = onResumeReading,
                    onExportBook = onExportBook,
                )
            }
        }
    }
}

@Composable
private fun SingleTabContent(
    targetTab: OpenShelfTab,
    state: OpenShelfUiState,
    viewModel: OpenShelfViewModel,
    discardUploadDraftToken: Int,
    crashLogCount: Int,
    openAppearanceToken: Int,
    onOpenCrashLogs: () -> Unit,
    onUnsavedUploadDraftChanged: (Boolean) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onExportBook: (Book) -> Unit,
) {
    when (targetTab) {
        OpenShelfTab.HOME -> HomeScreen(
            state = state,
            onSelectBook = { viewModel.openBookDetail(it) },
            onResumeReading = onResumeReading,
            onExploreAllBooks = { viewModel.openCatalogBrowse() },
            onDismissAnnouncement = { viewModel.dismissAnnouncement() },
            onRetry = { viewModel.refreshHome(isUserPull = false) },
            onRefresh = { viewModel.refreshHome(isUserPull = true) },
            onOpenOfflineDownloads = { viewModel.openOfflineDownloads() },
            onOpenRequests = { viewModel.openRequestsScreen() },
            onToggleRequestVote = { viewModel.toggleRequestVote(it) },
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
            onSelectAuthor = { viewModel.openAuthorMiniApp(it) },
            onToggleBookmark = { viewModel.toggleBookmark(it) },
            onSelectCollection = { viewModel.openCollection(it) },
            onOpenDemandHub = { viewModel.selectHubSection(0) },
            onOpenCollectionsHub = { viewModel.selectHubSection(1) },
            onOpenAuthorsHub = { viewModel.selectHubSection(2) },
            onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
            onLoadMoreHomeFeed = { viewModel.loadMoreHomeFeed() },
            onRetryHomeFeed = { viewModel.retryHomeFeed() },
            onOpenPublicProfile = { viewModel.openPublicProfile(it) },
            onLoadMore = { viewModel.reloadBrowse(loadMore = true) },
            onRefresh = { viewModel.refreshBrowse() },
        )

        OpenShelfTab.UPLOAD -> {
            val liveUploadProgress by viewModel.uploadProgressFlow.collectAsStateWithLifecycle()
            UploadScreen(
                session = state.prefs.session,
                categories = state.categories,
                authors = state.authorDirectory,
                availableTags = state.availableTags,
                quota = state.userQuota,
                lang = state.prefs.lang,
                useBnDigits = state.useBnDigits,
                isUploading = state.isUploadingBook,
                uploadProgress = liveUploadProgress,
                uploadCloudAnimationEnabled = state.prefs.uploadCloudAnimationEnabled,
                uploadError = state.uploadError,
                existingDuplicateBook = state.existingDuplicateBook,
                isCheckingDuplicatePdf = state.isCheckingDuplicatePdf,
                activeUploadTitle = state.activeUploadTitle,
                activeUploadAuthor = state.activeUploadAuthor,
                activeUploadBytes = state.activeUploadBytes,
                activeUploadPages = state.activeUploadPages,
                uploadSuccessToken = state.uploadSuccessToken,
                pendingUploadSource = state.pendingUploadSource,
                onConsumePendingUploadSource = { token -> viewModel.consumePendingUploadSource(token) },
                onCheckDuplicatePdf = { sha256, titleGuess, authorGuess ->
                    viewModel.checkExistingBookByPdfHash(sha256, titleGuess, authorGuess)
                },
                onClearExistingDuplicateBook = { viewModel.clearExistingDuplicateBook() },
                onOpenExistingBook = { book -> viewModel.openBookDetail(book) },
                onReadExistingBook = { book -> viewModel.openBookInReader(book) },
                onClearUploadError = { viewModel.clearUploadError() },
                onCancelUpload = { viewModel.cancelActiveUpload() },
                onOpenAuth = { viewModel.setAuthDialogOpen(true) },
                onUploadBook = { pdf, cover, title, author, cat, catId, langCode, desc, hashtags, year, edition, priv, sha256, headHex, ownedByStaging, pageCount, authorAvatarUrl, publishedDate, editionNumber, parentBookId, workGroupId, onDone ->
                    viewModel.uploadBook(
                        pdfFile = pdf,
                        coverFile = cover,
                        title = title,
                        author = author,
                        authorAvatarUrl = authorAvatarUrl,
                        category = cat,
                        categoryId = catId,
                        language = langCode,
                        description = desc,
                        publishedYear = year,
                        editionLabel = edition,
                        isPrivate = priv,
                        hashtags = hashtags,
                        precomputedSha256 = sha256,
                        precomputedHeadHex = headHex,
                        ownedByStaging = ownedByStaging,
                        pageCount = pageCount,
                        publishedDate = publishedDate,
                        editionNumber = editionNumber,
                        parentBookId = parentBookId,
                        workGroupId = workGroupId,
                        onSuccess = onDone,
                    )
                },
                pendingEditionParentBook = state.pendingEditionParentBook,
                onClearPendingEdition = { viewModel.clearPendingEditionParentBook() },
                pendingFulfillRequest = state.pendingFulfillRequest,
                onClearPendingFulfillRequest = { viewModel.clearPendingFulfillRequest() },
                discardDraftToken = discardUploadDraftToken,
                onUnsavedDraftChanged = onUnsavedUploadDraftChanged,
            )
        }

        OpenShelfTab.LIBRARY -> LibraryScreen(
            state = state,
            onSelectBook = { viewModel.openBookDetail(it) },
            onResumeReading = onResumeReading,
            onSelectCollection = { viewModel.openCollection(it) },
            onSaveBooklist = { existingId, name, desc, accentTone, orderedBooks ->
                viewModel.saveOrUpdateLocalCollection(existingId, name, desc, accentTone, orderedBooks)
            },
            onBooklistSearchQueryChange = { viewModel.onBooklistSearchQueryChanged(it) },
            onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
            onClearHistory = { viewModel.clearHistory() },
            onToggleCollectionBooks = { colId, books ->
                viewModel.toggleBooksInManagedCollection(colId, books)
            },
            onAddBooksToCollections = { colIds, books ->
                viewModel.addBooksToManagedCollections(colIds, books)
            },
            onRemoveBooksFromCollection = { colId, bookIds ->
                viewModel.removeBooksFromManagedCollection(colId, bookIds)
            },
            onCreateCollectionWithBooks = { name, books ->
                viewModel.createBooklistAndAddBooks(name, books)
            },
            onReorderCollectionBooks = { colId, orderedIds ->
                viewModel.reorderBooksInManagedCollection(colId, orderedIds)
            },
            onRenameCollection = { colId, newName ->
                viewModel.updateManagedCollectionMetadata(colId, newName)
            },
            onDeleteCollection = { colId ->
                viewModel.deleteManagedCollection(colId)
            },
            onPauseDownload = { viewModel.pauseBookDownload(it) },
            onResumeDownload = { viewModel.startOrResumeBookDownload(it) },
            onDeleteDownload = { viewModel.deleteBookDownload(it) },
            onExportDownload = onExportBook,
            onReadOffline = { viewModel.openBookInReader(it) },
            requestedFeedId = state.requestedLibraryFeed,
            onConsumeRequestedFeed = { viewModel.consumeRequestedLibraryFeed() },
            onLoadBooksByIds = { ids -> viewModel.loadBooksByIdsCached(ids) },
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
            onSelectAuthor = { viewModel.openAuthorMiniApp(it) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onToggleBookmark = { viewModel.toggleBookmark(it) },
            onSelectCategory = { viewModel.navigateToCategory(it) },
            onExploreAllBooks = { viewModel.openCatalogBrowse() },
            onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
            onLoadMoreHomeFeed = { viewModel.loadMoreHomeFeed() },
            onRetryHomeFeed = { viewModel.retryHomeFeed() },
            onOpenPublicProfile = { viewModel.openPublicProfile(it) },
            onRefresh = { viewModel.refreshHub() },
        )

        OpenShelfTab.PROFILE -> ProfileScreen(
            state = state,
            onOpenAuth = { viewModel.setAuthDialogOpen(true) },
            onSignOut = { viewModel.signOut() },
            onUpdateProfile = { name, username, bio -> viewModel.updateProfile(name, username, bio) },
            onOpenPublicProfile = { idOrUser -> viewModel.openPublicProfile(idOrUser) },
            onOpenAuthorMiniApp = { authorName -> viewModel.openAuthorMiniApp(authorName) },
            onSaveShowcasePrefs = { key, prefs -> viewModel.saveShowcasePrefs(key, prefs) },
            onOpenSettings = { viewModel.selectTab(OpenShelfTab.SETTINGS) },
            onOpenNotifications = { viewModel.setNotificationsOpen(true) },
            onOpenAdmin = { viewModel.selectTab(OpenShelfTab.ADMIN) },
            onToggleBookVisibility = { bookId, isPriv -> viewModel.toggleBookVisibility(bookId, isPriv) },
            onDeleteOwnBook = { bookId -> viewModel.deleteOwnBook(bookId) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onOpenLibrary = { viewModel.selectTab(OpenShelfTab.LIBRARY) },
            onOpenUpload = { viewModel.selectTab(OpenShelfTab.UPLOAD) },
            onSelectCollection = { viewModel.openCollection(it) },
        )

        OpenShelfTab.SETTINGS -> SettingsScreen(
            state = state,
            onOpenAuth = { viewModel.setAuthDialogOpen(true) },
            onSignOut = { viewModel.signOut() },
            onUpdateProfile = { name, username, bio -> viewModel.updateProfile(name, username, bio) },
            onOpenMoodModal = { viewModel.setMoodModalOpen(true) },
            onSelectMoodPreset = { viewModel.applyMoodPreset(it) },
            onOpenAdmin = { viewModel.selectTab(OpenShelfTab.ADMIN) },
            onOpenLegal = { doc -> viewModel.openLegalDoc(doc) },
            onSelectLangSetting = { viewModel.setLangSetting(it) },
            onSelectTheme = { viewModel.setTheme(it) },
            onSelectPalette = { viewModel.setPalette(it) },
            onSelectColorTone = { viewModel.setColorTone(it) },
            onSelectBottomNavGlassStyle = { viewModel.setBottomNavGlassStyle(it) },
            onChangeGlassFrostLevel = { viewModel.setGlassFrostLevel(it) },
            onUpdateBottomNavPrefs = { viewModel.setBottomNavPrefs(it) },
            onResetBottomNavPrefs = { viewModel.resetBottomNavPrefs() },
            onToggleBengaliDigits = { viewModel.setBengaliDigits(it) },
            onToggleUploadCloudAnimation = { viewModel.setUploadCloudAnimationEnabled(it) },
            onClearPdfCache = { viewModel.clearPdfCache() },
            onClearStreamCache = { viewModel.clearStreamCacheOnly() },
            onClearOfflineDownloads = { viewModel.clearOfflineDownloadsOnly() },
            onSelectOpenWithFilePref = { viewModel.setOpenWithFilePref(it) },
            onSelectShareToFilePref = { viewModel.setShareToFilePref(it) },
            onCheckForUpdate = { viewModel.checkForAppUpdate(manual = true) },
            onOpenUpdateDialog = { viewModel.openUpdateDialog() },
            onSelectHeroMode = { viewModel.setHeroFeedMode(it) },
            onToggleHomeAnnouncements = { viewModel.setShowHomeAnnouncements(it) },
            onMoveHomeFeedSection = { id, dir -> viewModel.moveHomeFeedSection(id, dir) },
            onToggleHomeFeedSection = { viewModel.toggleHomeFeedSection(it) },
            onResetHomeFeed = { viewModel.resetHomeFeedPrefs() },
            onMoveExploreFeedSection = { id, dir -> viewModel.moveExploreFeedSection(id, dir) },
            onToggleExploreFeedSection = { viewModel.toggleExploreFeedSection(it) },
            onResetExploreFeed = { viewModel.resetExploreFeedPrefs() },
            onSelectFeedLangFilter = { viewModel.setFeedLangFilter(it) },
            onSelectDefaultBrowseSort = { viewModel.setDefaultBrowseSort(it) },
            onTogglePreferredCategory = { viewModel.togglePreferredCategory(it) },
            onClearPreferredCategories = { viewModel.clearPreferredCategories() },
            onMoveLibraryFeedSection = { id, dir -> viewModel.moveLibraryFeedSection(id, dir) },
            onToggleLibraryFeedSection = { viewModel.toggleLibraryFeedSection(it) },
            onResetLibraryFeed = { viewModel.resetLibraryFeedPrefs() },
            onSelectReaderTheme = { viewModel.setReaderTheme(it) },
            onSelectReaderViewMode = { viewModel.setReaderViewMode(it) },
            onSelectReaderFitMode = { viewModel.setReaderFitMode(it) },
            onSelectReaderInvertMode = { viewModel.setReaderInvertMode(it) },
            onChangeReaderWarmth = { viewModel.setReaderWarmth(it) },
            onSelectReaderDoubleTapZoom = { viewModel.setReaderDoubleTapZoom(it) },
            onToggleReaderTapZones = { viewModel.setReaderTapZones(it) },
            onToggleReaderInvertDark = { viewModel.setReaderInvertDark(it) },
            onToggleReaderKeepScreenOn = { viewModel.setReaderKeepScreenOn(it) },
            onMoveMenuShortcut = { id, dir -> viewModel.moveMenuShortcut(id, dir) },
            onToggleMenuShortcut = { viewModel.toggleMenuShortcut(it) },
            onResetMenuShortcuts = { viewModel.resetMenuShortcuts() },
            onSearchBooksInDatabase = { viewModel.onSpotlightQueryChanged(it) },
            onSubmitDatabaseSearch = { viewModel.submitDatabaseSearch(it) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onQuickReadBook = { viewModel.openBookInReader(it) },
            onOpenBrowseWithQuery = { viewModel.openBrowseWithQuery(it) },
            crashLogCount = crashLogCount,
            onOpenCrashLogs = onOpenCrashLogs,
            openAppearanceToken = openAppearanceToken,
        )

        OpenShelfTab.ADMIN -> AdminScreen(
            userProfile = state.userProfile,
            pendingBooks = state.adminPendingBooks,
            reports = state.adminReports,
            isLoading = state.isLoadingAdmin,
            isRefreshing = state.isRefreshingAdmin,
            lang = state.prefs.lang,
            useBnDigits = state.useBnDigits,
            onInitialLoad = { viewModel.loadAdminQueue(isUserPull = false) },
            onRefresh = { viewModel.loadAdminQueue(isUserPull = true) },
            onApproveBook = { viewModel.adminApproveBook(it) },
            onRejectBook = { id, reason -> viewModel.adminRejectBook(id, reason) },
            onDeleteBook = { viewModel.adminDeleteBook(it) },
            onResolveReport = { id, status -> viewModel.adminResolveReport(id, status) },
            onOpenBookById = { viewModel.openFulfilledBook(it) },
            adminStats = state.adminStats,
            catalogBooks = state.adminCatalogBooks,
            catalogQuery = state.adminCatalogQuery,
            requests = state.adminRequests,
            categories = state.adminCategories,
            users = state.adminUsers,
            usersQuery = state.adminUsersQuery,
            onSearchCatalog = { viewModel.searchAdminCatalogBooks(it) },
            onToggleBookVisibility = { id, priv -> viewModel.adminToggleBookVisibility(id, priv) },
            onFulfillRequest = { reqId, bookId -> viewModel.adminFulfillRequest(reqId, bookId) },
            onRejectRequest = { reqId, reason -> viewModel.adminRejectRequest(reqId, reason) },
            onCreateCategory = { name, slug, kind -> viewModel.adminCreateCategory(name, slug, kind) },
            onToggleCategoryActive = { id, active -> viewModel.adminToggleCategoryActive(id, active) },
            onSearchUsers = { viewModel.searchAdminUsers(it) },
            onBanUser = { uid, reason -> viewModel.adminBanUser(uid, reason) },
            onUnbanUser = { viewModel.adminUnbanUser(it) },
            hfAccounts = state.adminHfAccounts,
            isLoadingHfAccounts = state.isLoadingHfAccounts,
            isSavingHfAccount = state.isSavingHfAccount,
            workerHealth = state.workerHealth,
            isCheckingHealth = state.isCheckingHealth,
            onRefreshHfAccounts = { viewModel.refreshAdminHfAccounts() },
            onSaveHfAccount = { token, repo, capGb, usedGb, label, active, onDone ->
                viewModel.saveAdminHfAccount(
                    token = token,
                    repo = repo,
                    capacityGb = capGb,
                    usedGb = usedGb,
                    label = label,
                    active = active,
                    onSuccess = onDone,
                )
            },
            onCheckWorkerHealth = { key -> viewModel.checkWorkerHealth(key) },
        )
    }
}

@Composable
private fun CollectionDetailOverlay(
    collection: BookCollection,
    books: List<Book>,
    isLoading: Boolean,
    canManageCollection: Boolean,
    currentUserId: String?,
    isAdminOrMod: Boolean,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book>,
    historyBooks: List<Book> = emptyList(),
    bookmarkBooks: List<Book> = emptyList(),
    myUploads: List<Book>,
    userCreatedAuthorGroups: List<com.example.openshelf.model.CreatedAuthorWithBooks>,
    booklistSearchQuery: String = "",
    booklistSearchResults: List<com.example.openshelf.model.BooklistSearchCandidate> = emptyList(),
    isBooklistSearching: Boolean = false,
    onBooklistSearchQueryChange: (String) -> Unit = {},
    isSavedPublicCollection: Boolean = false,
    onToggleSavePublicCollection: () -> Unit = {},
    lang: AppLang,
    useBnDigits: Boolean,
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
    onBack: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onExploreAuthor: (String) -> Unit,
    onRemoveBookFromLocal: (String) -> Unit,
    onRemoveBooksFromLocal: (Set<String>) -> Unit = { ids -> ids.forEach(onRemoveBookFromLocal) },
    onToggleCollectionBooks: (String, List<Book>) -> Unit,
    onAddBooksToCollections: (Set<String>, List<Book>) -> Unit = { colIds, bks ->
        colIds.forEach { onToggleCollectionBooks(it, bks) }
    },
    onRemoveBooksFromCollection: (String, Set<String>) -> Unit = { _, _ -> },
    onCreateCollectionWithBooks: (String, List<Book>) -> Unit,
    onReorderCollectionBooks: (String, List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onUpdateCollectionMetadata: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteCollectionById: (String) -> Unit = {},
    onDeleteLocalCollection: () -> Unit,
    onCustomizeCopy: () -> Unit = {},
    onQuickEditBook: (Book, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
) {
    BackHandler(onBack = onBack)
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    var showAddBooksDialog by remember { mutableStateOf(false) }
    var addBooksInitialTab by remember { mutableIntStateOf(0) }
    var showEditCollectionDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var inlineReorderMode by remember(collection.id) { mutableStateOf(false) }
    var multiSelectRemoveMode by remember(collection.id) { mutableStateOf(false) }
    val selectedRemoveIds = remember(collection.id) { mutableStateMapOf<String, Boolean>() }
    var editingBook by remember { mutableStateOf<Book?>(null) }
    var detailPage by remember(collection.id) { mutableIntStateOf(0) }
    val detailPageSize = 15
    val myUploadIds = remember(myUploads) { myUploads.mapTo(HashSet(myUploads.size)) { it.id } }
    val pagedDetailBooks = remember(books, detailPage) {
        BooklistAssignmentLogic.paginate(books, detailPage, detailPageSize)
    }
    LaunchedEffect(books) {
        val present = books.mapTo(HashSet()) { it.id }
        selectedRemoveIds.keys.filter { it !in present }.forEach { selectedRemoveIds.remove(it) }
        if (books.isEmpty()) {
            multiSelectRemoveMode = false
        }
    }

    BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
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
                if (canManageCollection) {
                    IconButton(
                        onClick = { showEditCollectionDialog = true },
                        modifier = Modifier.testTag("collection_edit_info_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = if (isBn) "তথ্য সম্পাদনা" else "Edit booklist details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showAddBooksDialog = true },
                        modifier = Modifier.testTag("collection_top_add_books_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = if (isBn) "বই যোগ ও সাজান" else "Manage books in booklist",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("collection_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = if (isBn) "বুকলিস্ট মুছুন" else "Delete booklist",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (!collection.id.startsWith("col_author_")) {
                    IconButton(
                        onClick = onCustomizeCopy,
                        modifier = Modifier.testTag("collection_top_customize_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = if (isBn) "আমার লিস্ট হিসেবে এডিট করুন" else "Customize as my booklist",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onToggleSavePublicCollection,
                        modifier = Modifier.testTag("collection_save_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isSavedPublicCollection) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSavedPublicCollection) {
                                if (isBn) "সংরক্ষিত থেকে সরান" else "Remove saved booklist"
                            } else {
                                if (isBn) "বুকলিস্ট সংরক্ষণ করুন" else "Save booklist"
                            },
                            tint = if (isSavedPublicCollection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = glass.borderSubtle)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "col_showcase") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tone = BoooqdGlassTone.CARD,
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp),
                            ) {
                                val normalizedCover = remember(collection.coverUrl) {
                                    OpenShelfConfig.normalizeWorkerCoverUrl(collection.coverUrl)
                                }
                                var coverLoaded by remember(normalizedCover) { mutableStateOf(false) }
                                if (normalizedCover.isNullOrBlank() || !coverLoaded) {
                                    CollectionSpineShelfGraphic(collection)
                                }
                                if (!normalizedCover.isNullOrBlank()) {
                                    AsyncImage(
                                        model = normalizedCover,
                                        contentDescription = collection.name,
                                        contentScale = ContentScale.Crop,
                                        onSuccess = { coverLoaded = true },
                                        onError = { coverLoaded = false },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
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
                                        (if (isBn) "টি বই" else if (collection.bookCount == 1) " book" else " books") +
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
                                if (books.isNotEmpty() || canManageCollection || !collection.id.startsWith("col_author_")) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (books.isNotEmpty()) {
                                            val playInteraction = remember { MutableInteractionSource() }
                                            Button(
                                                onClick = { onQuickRead(books.first()) },
                                                interactionSource = playInteraction,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .boooqdPressScale(playInteraction)
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (isBn) "পড়া শুরু করুন" else "Start Reading",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (canManageCollection) {
                                            FilledTonalButton(
                                                onClick = {
                                                    addBooksInitialTab = 0
                                                    showAddBooksDialog = true
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .then(if (books.isEmpty()) Modifier.fillMaxWidth() else Modifier)
                                                    .height(48.dp)
                                                    .testTag("collection_add_books_button"),
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isBn) "ডেটাবেস থেকে যোগ" else "Add from DB")
                                            }
                                        } else if (!collection.id.startsWith("col_author_")) {
                                            FilledTonalButton(
                                                onClick = onCustomizeCopy,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .then(if (books.isEmpty()) Modifier.fillMaxWidth() else Modifier)
                                                    .height(48.dp)
                                                    .testTag("collection_customize_copy_button"),
                                            ) {
                                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isBn) "কাস্টমাইজ করুন" else "Customize List")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    isLoading && books.isEmpty() -> {
                        item(key = "col_loading") {
                            BookListSkeletonRows(count = 4, showRankNumber = true)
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
                                    text = if (canManageCollection) {
                                        if (isBn) "এই বুকলিস্টে এখনো কোনো বই যোগ করা হয়নি" else "No books added to this booklist yet"
                                    } else {
                                        if (isBn) "এই কালেকশনের বইগুলো ক্যাটালগে খুঁজুন" else "Explore books from this collection in the catalog"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                if (!collection.authorFocus.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { onExploreAuthor(collection.authorFocus) },
                                        shape = CircleShape,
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
                        if (canManageCollection) {
                            item(key = "col_manage_bar") {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (isBn) {
                                                "তালিকার বই (${Formatters.number(books.size, useBnDigits)})"
                                            } else {
                                                "Books in List (${books.size})"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            BoooqdFilterChip(
                                                selected = multiSelectRemoveMode,
                                                onClick = {
                                                    multiSelectRemoveMode = !multiSelectRemoveMode
                                                    if (multiSelectRemoveMode) {
                                                        inlineReorderMode = false
                                                    } else {
                                                        selectedRemoveIds.clear()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Checklist,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                },
                                                label = { Text(if (isBn) "একাধিক সরান" else "Multi-Remove") },
                                                modifier = Modifier.testTag("collection_multi_remove_toggle"),
                                            )
                                            if (books.size > 1) {
                                                BoooqdFilterChip(
                                                    selected = inlineReorderMode,
                                                    onClick = {
                                                        inlineReorderMode = !inlineReorderMode
                                                        if (inlineReorderMode) {
                                                            multiSelectRemoveMode = false
                                                            selectedRemoveIds.clear()
                                                        }
                                                    },
                                                    leadingIcon = {
                                                        Icon(
                                                            imageVector = Icons.Rounded.SwapVert,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(16.dp),
                                                        )
                                                    },
                                                    label = { Text(if (isBn) "ক্রম" else "Reorder") },
                                                    modifier = Modifier.testTag("collection_inline_reorder_toggle"),
                                                )
                                            }
                                        }
                                    }

                                    if (multiSelectRemoveMode) {
                                        val selectedCount = selectedRemoveIds.count { it.value }
                                        BoooqdGlassSurface(
                                            shape = RoundedCornerShape(18.dp),
                                            tone = BoooqdGlassTone.SHEET,
                                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.45f),
                                            borderWidth = 1.dp,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("collection_batch_remove_bar"),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                            ) {
                                                Text(
                                                    text = if (selectedCount > 0) {
                                                        if (isBn) {
                                                            "${Formatters.number(selectedCount, useBnDigits)}টি নির্বাচিত"
                                                        } else {
                                                            "$selectedCount selected"
                                                        }
                                                    } else {
                                                        if (isBn) "সরাতে বই নির্বাচন করুন" else "Tap books to select"
                                                    },
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selectedCount > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                TextButton(
                                                    onClick = {
                                                        val allSelected = books.isNotEmpty() && books.all { selectedRemoveIds[it.id] == true }
                                                        if (allSelected) {
                                                            selectedRemoveIds.clear()
                                                        } else {
                                                            books.forEach { selectedRemoveIds[it.id] = true }
                                                        }
                                                    },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("collection_batch_select_all"),
                                                ) {
                                                    val allSelected = books.isNotEmpty() && books.all { selectedRemoveIds[it.id] == true }
                                                    Text(
                                                        if (allSelected) {
                                                            if (isBn) "বাদ দিন" else "Clear"
                                                        } else {
                                                            if (isBn) "সব" else "Select All"
                                                        },
                                                    )
                                                }
                                                Button(
                                                    onClick = {
                                                        val toRemove = selectedRemoveIds.filterValues { it }.keys.toSet()
                                                        if (toRemove.isNotEmpty()) {
                                                            onRemoveBooksFromLocal(toRemove)
                                                            selectedRemoveIds.clear()
                                                            multiSelectRemoveMode = false
                                                        }
                                                    },
                                                    enabled = selectedCount > 0,
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = MaterialTheme.colorScheme.error,
                                                        contentColor = MaterialTheme.colorScheme.onError,
                                                    ),
                                                    shape = CircleShape,
                                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("collection_batch_remove_confirm"),
                                                ) {
                                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = if (isBn) {
                                                            "সরান (${Formatters.number(selectedCount, useBnDigits)})"
                                                        } else {
                                                            "Remove ($selectedCount)"
                                                        },
                                                        style = MaterialTheme.typography.labelMedium,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        itemsIndexed(pagedDetailBooks.items, key = { idxInPage, book -> "col_bk_${idxInPage}_${book.id}" }) { idxInPage, book ->
                            val globalIdx = pagedDetailBooks.page * detailPageSize + idxInPage
                            val rankNum = globalIdx + 1
                            val canEditThisBook = (currentUserId != null && book.uploaderId == currentUserId) ||
                                myUploadIds.contains(book.id) || isAdminOrMod
                            val isCheckedForRemoval = multiSelectRemoveMode && selectedRemoveIds[book.id] == true
                            BoooqdGlassSurface(
                                onClick = {
                                    if (multiSelectRemoveMode) {
                                        if (isCheckedForRemoval) {
                                            selectedRemoveIds.remove(book.id)
                                        } else {
                                            selectedRemoveIds[book.id] = true
                                        }
                                    } else {
                                        onSelectBook(book)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                tone = BoooqdGlassTone.CARD,
                                borderColor = if (isCheckedForRemoval) MaterialTheme.colorScheme.error else glass.border,
                                borderWidth = if (isCheckedForRemoval) 1.25.dp else 0.dp,
                                enableBorderBeam = false,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    if (multiSelectRemoveMode) {
                                        Checkbox(
                                            checked = isCheckedForRemoval,
                                            onCheckedChange = { checked ->
                                                if (checked) {
                                                    selectedRemoveIds[book.id] = true
                                                } else {
                                                    selectedRemoveIds.remove(book.id)
                                                }
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("collection_select_book_${book.id}"),
                                        )
                                    } else {
                                        Text(
                                            text = Formatters.digits(rankNum.toString().padStart(2, '0'), useBnDigits),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.width(26.dp),
                                        )
                                    }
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
                                    if (!multiSelectRemoveMode) {
                                        if (canManageCollection && inlineReorderMode) {
                                            if (globalIdx > 0) {
                                                IconButton(
                                                    onClick = {
                                                        val ids = books.map { it.id }
                                                        val moved = BooklistAssignmentLogic.reorderBookIds(ids, globalIdx, globalIdx - 1)
                                                        onReorderCollectionBooks(collection.id, moved)
                                                    },
                                                    modifier = Modifier.testTag("collection_move_up_${book.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowUp,
                                                        contentDescription = if (isBn) "উপরে নিন" else "Move up",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                            if (globalIdx < books.lastIndex) {
                                                IconButton(
                                                    onClick = {
                                                        val ids = books.map { it.id }
                                                        val moved = BooklistAssignmentLogic.reorderBookIds(ids, globalIdx, globalIdx + 1)
                                                        onReorderCollectionBooks(collection.id, moved)
                                                    },
                                                    modifier = Modifier.testTag("collection_move_down_${book.id}"),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                                        contentDescription = if (isBn) "নিচে নিন" else "Move down",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                    )
                                                }
                                            }
                                        } else if (canEditThisBook) {
                                            IconButton(
                                                onClick = { editingBook = book },
                                                modifier = Modifier.testTag("collection_edit_book_${book.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = if (isBn) "বই সম্পাদনা করুন" else "Edit uploaded book",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        if (canManageCollection) {
                                            IconButton(
                                                onClick = { onRemoveBookFromLocal(book.id) },
                                                modifier = Modifier.testTag("collection_remove_book_${book.id}"),
                                            ) {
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
                        if (pagedDetailBooks.totalPages > 1) {
                            item(key = "collection_detail_pagination") {
                                PaginationControlsBar(
                                    page = pagedDetailBooks.page,
                                    totalPages = pagedDetailBooks.totalPages,
                                    totalCount = pagedDetailBooks.totalCount,
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                    onPrev = { detailPage = (pagedDetailBooks.page - 1).coerceAtLeast(0) },
                                    onNext = { detailPage = (pagedDetailBooks.page + 1).coerceAtMost(pagedDetailBooks.totalPages - 1) },
                                    prevTag = "collection_detail_prev",
                                    nextTag = "collection_detail_next",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBooksDialog) {
        BooklistMultiAssignDialog(
            initialBook = null,
            localCollections = localCollections,
            candidateBooks = candidateBooks,
            historyBooks = historyBooks,
            bookmarkBooks = bookmarkBooks,
            myUploads = myUploads,
            userCreatedAuthorGroups = userCreatedAuthorGroups,
            lang = lang,
            useBnDigits = useBnDigits,
            preselectedCollectionId = collection.id,
            startInEditMode = true,
            initialWorkspaceTab = addBooksInitialTab,
            booklistSearchQuery = booklistSearchQuery,
            booklistSearchResults = booklistSearchResults,
            isBooklistSearching = isBooklistSearching,
            onBooklistSearchQueryChange = onBooklistSearchQueryChange,
            onLoadBooksByIds = onLoadBooksByIds,
            onToggleBooksInCollection = onToggleCollectionBooks,
            onAddBooksToCollections = onAddBooksToCollections,
            onRemoveBooksFromCollection = onRemoveBooksFromCollection,
            onCreateCollectionWithBooks = onCreateCollectionWithBooks,
            onReorderCollectionBooks = onReorderCollectionBooks,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollectionById,
            onDismiss = {
                onBooklistSearchQueryChange("")
                showAddBooksDialog = false
            },
        )
    }

    if (showEditCollectionDialog) {
        var nameDraft by remember(collection.id) { mutableStateOf(collection.name) }
        var descDraft by remember(collection.id) { mutableStateOf(collection.description.orEmpty()) }
        var toneDraft by remember(collection.id) { mutableStateOf(collection.accentTone) }
        val tones = remember { listOf("evergreen", "teal", "indigo", "terracotta", "plum", "amber") }
        AlertDialog(
            onDismissRequest = { showEditCollectionDialog = false },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "বুকলিস্ট তথ্য সম্পাদনা" else "Edit Booklist Info",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text(if (isBn) "বুকলিস্টের নাম" else "Booklist Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_meta_name_input"),
                    )
                    OutlinedTextField(
                        value = descDraft,
                        onValueChange = { descDraft = it },
                        label = { Text(if (isBn) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_meta_desc_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tones.forEach { t ->
                            BoooqdFilterChip(
                                selected = toneDraft.equals(t, ignoreCase = true),
                                onClick = { toneDraft = t },
                                label = { Text(t.replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCollectionMetadata(nameDraft, descDraft, toneDraft)
                        showEditCollectionDialog = false
                    },
                    enabled = nameDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("collection_meta_save_button"),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditCollectionDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "বুকলিস্ট মুছবেন?" else "Delete Booklist?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (isBn) {
                        "\"${collection.name}\" বুকলিস্টটি স্থায়ীভাবে মুছে যাবে। বইগুলো লাইব্রেরিতে আগের মতোই থাকবে।"
                    } else {
                        "\"${collection.name}\" will be deleted permanently. The books themselves stay in the library."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteLocalCollection()
                    },
                    modifier = Modifier.testTag("collection_confirm_delete_button"),
                ) {
                    Text(
                        text = if (isBn) "মুছুন" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    editingBook?.let { targetBook ->
        var titleDraft by remember(targetBook.id) { mutableStateOf(targetBook.title) }
        var authorDraft by remember(targetBook.id) { mutableStateOf(targetBook.author) }
        var catDraft by remember(targetBook.id) { mutableStateOf(targetBook.category) }
        var descDraft by remember(targetBook.id) { mutableStateOf(targetBook.description.orEmpty()) }
        var langDraft by remember(targetBook.id) { mutableStateOf(targetBook.language.ifBlank { "bn" }) }
        AlertDialog(
            onDismissRequest = { editingBook = null },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "আপলোড করা বই সম্পাদনা" else "Edit Uploaded Book",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text(if (isBn) "বইয়ের নাম" else "Book Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_title"),
                    )
                    OutlinedTextField(
                        value = authorDraft,
                        onValueChange = { authorDraft = it },
                        label = { Text(if (isBn) "লেখক" else "Author") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_author"),
                    )
                    OutlinedTextField(
                        value = catDraft,
                        onValueChange = { catDraft = it },
                        label = { Text(if (isBn) "বিভাগ" else "Category") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_category"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("bn" to "বাংলা", "en" to "English").forEach { (code, label) ->
                            BoooqdFilterChip(
                                selected = langDraft.equals(code, ignoreCase = true),
                                onClick = { langDraft = code },
                                label = { Text(label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = descDraft,
                        onValueChange = { descDraft = it },
                        label = { Text(if (isBn) "সংক্ষিপ্ত বিবরণ" else "Description") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_desc"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onQuickEditBook(targetBook, titleDraft, authorDraft, catDraft, descDraft, langDraft)
                        editingBook = null
                    },
                    enabled = titleDraft.trim().isNotEmpty() && authorDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("quick_edit_book_save"),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBook = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
