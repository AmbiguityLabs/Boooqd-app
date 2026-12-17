@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example.openshelf.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.SystemClock
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.ui.components.AnimatedBottomNavUploadIcon
import com.example.openshelf.ui.components.AppUpdateAvailableDialog
import com.example.openshelf.ui.components.AuthModalDialog
import com.example.openshelf.ui.components.BookReadOpeningStageOverlay
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.BoooqdCelebrationController
import com.example.openshelf.ui.components.BoooqdGlassToastHost
import com.example.openshelf.ui.components.BoooqdScrollCollapseState
import com.example.openshelf.ui.components.BoooqdSlideOverDrawer
import com.example.openshelf.ui.components.BoooqdUpgradedBottomBar
import com.example.openshelf.ui.components.CapsuleTabItemSpec
import com.example.openshelf.ui.components.CollapsingLiquidHeader
import com.example.openshelf.ui.components.ConfettiBurstOverlay
import com.example.openshelf.ui.components.CrashLogViewerDialog
import com.example.openshelf.ui.components.EdgeSwipeBackWrapper
import com.example.openshelf.ui.components.HubDestinationAction
import com.example.openshelf.ui.components.HubMenuItemSpec
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.LocalUnsavedGuardController
import com.example.openshelf.ui.components.MoodCheckInModal
import com.example.openshelf.ui.components.NotificationsDialog
import com.example.openshelf.ui.components.OfflineStatusBanner
import com.example.openshelf.ui.components.SlickAnimatedNavIcon
import com.example.openshelf.ui.components.TabLongPressShortcut
import com.example.openshelf.ui.components.ThemeCustomizationDialog
import com.example.openshelf.ui.components.TopSearchResultsOverlay
import com.example.openshelf.ui.components.UnreadCrashPromptDialog
import com.example.openshelf.ui.components.UnsavedChangesDialog
import com.example.openshelf.ui.components.UnsavedGuardController
import com.example.openshelf.ui.components.UnsavedWarningContext
import com.example.openshelf.ui.reader.EbookReaderView
import com.example.openshelf.ui.screens.AdminScreen
import com.example.openshelf.ui.screens.AuthorMiniAppScreen
import com.example.openshelf.ui.screens.BookDetailScreen
import com.example.openshelf.ui.screens.BrowseScreen
import com.example.openshelf.ui.screens.CollectionDetailOverlay
import com.example.openshelf.ui.screens.ExploreHubScreen
import com.example.openshelf.ui.screens.HomeScreen
import com.example.openshelf.ui.screens.LegalScreen
import com.example.openshelf.ui.screens.LibraryScreen
import com.example.openshelf.ui.screens.PdfReaderScreen
import com.example.openshelf.ui.screens.ProfileScreen
import com.example.openshelf.ui.screens.PublicProfileScreen
import com.example.openshelf.ui.screens.SettingsScreen
import com.example.openshelf.ui.screens.UploadScreen
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.openshelf.ui.theme.OpenShelfTheme
import com.example.openshelf.ui.theme.rememberBoooqdMotionPolicy
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import com.example.openshelf.ui.viewmodel.OpenShelfViewModel
import com.example.openshelf.ui.viewmodel.addExtraNotebookPage
import com.example.openshelf.ui.viewmodel.addPageMark
import com.example.openshelf.ui.viewmodel.applyMoodPreset
import com.example.openshelf.ui.viewmodel.approvePendingBook
import com.example.openshelf.ui.viewmodel.banAdminUser
import com.example.openshelf.ui.viewmodel.cancelActiveUpload
import com.example.openshelf.ui.viewmodel.checkDuplicateForUpload
import com.example.openshelf.ui.viewmodel.checkForAppUpdate
import com.example.openshelf.ui.viewmodel.clearAllOfflineDownloads
import com.example.openshelf.ui.viewmodel.clearDuplicateUpload
import com.example.openshelf.ui.viewmodel.clearPdfCache
import com.example.openshelf.ui.viewmodel.clearPendingEdition
import com.example.openshelf.ui.viewmodel.clearPreferredCategories
import com.example.openshelf.ui.viewmodel.clearReadingHistory
import com.example.openshelf.ui.viewmodel.clearScopeMarks
import com.example.openshelf.ui.viewmodel.clearStreamCache
import com.example.openshelf.ui.viewmodel.clearUploadError
import com.example.openshelf.ui.viewmodel.closeAuthorMiniApp
import com.example.openshelf.ui.viewmodel.closeCollection
import com.example.openshelf.ui.viewmodel.closePublicProfile
import com.example.openshelf.ui.viewmodel.closeReader
import com.example.openshelf.ui.viewmodel.consumePendingUploadSource
import com.example.openshelf.ui.viewmodel.consumeRequestedLibraryFeed
import com.example.openshelf.ui.viewmodel.createAdminCategory
import com.example.openshelf.ui.viewmodel.createBookRequest
import com.example.openshelf.ui.viewmodel.createCollectionWithBooks
import com.example.openshelf.ui.viewmodel.customizeCopyOfCollection
import com.example.openshelf.ui.viewmodel.deleteAdminBook
import com.example.openshelf.ui.viewmodel.deleteBookDownload
import com.example.openshelf.ui.viewmodel.deleteCollection
import com.example.openshelf.ui.viewmodel.deletePageMark
import com.example.openshelf.ui.viewmodel.dismissActiveAnnouncement
import com.example.openshelf.ui.viewmodel.dismissCrashLogViewer
import com.example.openshelf.ui.viewmodel.dismissExternalFilePrompt
import com.example.openshelf.ui.viewmodel.dismissUnreadCrashPrompt
import com.example.openshelf.ui.viewmodel.dismissUpdateDialog
import com.example.openshelf.ui.viewmodel.downloadAndInstallUpdate
import com.example.openshelf.ui.viewmodel.erasePageMarkStep
import com.example.openshelf.ui.viewmodel.executeBookUpload
import com.example.openshelf.ui.viewmodel.exportBookToDevice
import com.example.openshelf.ui.viewmodel.fallbackToSystemApkInstaller
import com.example.openshelf.ui.viewmodel.fulfillAdminRequest
import com.example.openshelf.ui.viewmodel.loadAdminDashboard
import com.example.openshelf.ui.viewmodel.loadBooksByIds
import com.example.openshelf.ui.viewmodel.markAllNotificationsRead
import com.example.openshelf.ui.viewmodel.moveExploreFeedSection
import com.example.openshelf.ui.viewmodel.moveHomeFeedSection
import com.example.openshelf.ui.viewmodel.moveLibraryFeedSection
import com.example.openshelf.ui.viewmodel.moveMenuShortcut
import com.example.openshelf.ui.viewmodel.onReaderPageChanged
import com.example.openshelf.ui.viewmodel.openAuthorMiniApp
import com.example.openshelf.ui.viewmodel.openCollection
import com.example.openshelf.ui.viewmodel.openCrashLogViewer
import com.example.openshelf.ui.viewmodel.openPublicProfile
import com.example.openshelf.ui.viewmodel.openUpdateDialog
import com.example.openshelf.ui.viewmodel.openUploadWithLocalFile
import com.example.openshelf.ui.viewmodel.pauseBookDownload
import com.example.openshelf.ui.viewmodel.prepareEbookFile
import com.example.openshelf.ui.viewmodel.quickEditBook
import com.example.openshelf.ui.viewmodel.readBookOnline
import com.example.openshelf.ui.viewmodel.redoPageMark
import com.example.openshelf.ui.viewmodel.refreshCrashLogs
import com.example.openshelf.ui.viewmodel.refreshExploreHub
import com.example.openshelf.ui.viewmodel.rejectAdminRequest
import com.example.openshelf.ui.viewmodel.rejectPendingBook
import com.example.openshelf.ui.viewmodel.removeBookFromCollection
import com.example.openshelf.ui.viewmodel.reorderCollectionBooks
import com.example.openshelf.ui.viewmodel.renameCollection
import com.example.openshelf.ui.viewmodel.resolveAdminReport
import com.example.openshelf.ui.viewmodel.resolveExternalFilePrompt
import com.example.openshelf.ui.viewmodel.resumeReadingProgress
import com.example.openshelf.ui.viewmodel.retryActivePdf
import com.example.openshelf.ui.viewmodel.retryEbookSession
import com.example.openshelf.ui.viewmodel.retryInstallDownloadedApk
import com.example.openshelf.ui.viewmodel.saveAuthorMeta
import com.example.openshelf.ui.viewmodel.saveAuthorShowcasePrefs
import com.example.openshelf.ui.viewmodel.saveBooklist
import com.example.openshelf.ui.viewmodel.searchAdminCatalog
import com.example.openshelf.ui.viewmodel.searchAdminUsers
import com.example.openshelf.ui.viewmodel.setActiveLegalDoc
import com.example.openshelf.ui.viewmodel.setAuthorMiniAppTab
import com.example.openshelf.ui.viewmodel.setBooklistSearchQuery
import com.example.openshelf.ui.viewmodel.setMoodModalOpen
import com.example.openshelf.ui.viewmodel.setNotificationsDialogOpen
import com.example.openshelf.ui.viewmodel.setThemeDialogOpen
import com.example.openshelf.ui.viewmodel.shareAnnotatedPage
import com.example.openshelf.ui.viewmodel.startBookDownload
import com.example.openshelf.ui.viewmodel.toggleAdminCategoryActive
import com.example.openshelf.ui.viewmodel.toggleBengaliDigits
import com.example.openshelf.ui.viewmodel.toggleCollectionBooks
import com.example.openshelf.ui.viewmodel.toggleExploreFeedSection
import com.example.openshelf.ui.viewmodel.toggleFollowAuthor
import com.example.openshelf.ui.viewmodel.toggleFollowCreator
import com.example.openshelf.ui.viewmodel.toggleHomeFeedSection
import com.example.openshelf.ui.viewmodel.toggleLibraryFeedSection
import com.example.openshelf.ui.viewmodel.toggleMenuShortcut
import com.example.openshelf.ui.viewmodel.toggleNotifyAuthor
import com.example.openshelf.ui.viewmodel.togglePreferredCategory
import com.example.openshelf.ui.viewmodel.toggleReaderBookmarkPage
import com.example.openshelf.ui.viewmodel.toggleSavePublicCollection
import com.example.openshelf.ui.viewmodel.toggleUploadCloudAnimation
import com.example.openshelf.ui.viewmodel.toggleVoteRequest
import com.example.openshelf.ui.viewmodel.unbanAdminUser
import com.example.openshelf.ui.viewmodel.undoPageMark
import com.example.openshelf.ui.viewmodel.updateBrandPalette
import com.example.openshelf.ui.viewmodel.updateCollectionMetadata
import com.example.openshelf.ui.viewmodel.updateColorTone
import com.example.openshelf.ui.viewmodel.updateExternalFilePrefs
import com.example.openshelf.ui.viewmodel.updateFeedPrefs
import com.example.openshelf.ui.viewmodel.updateLangSetting
import com.example.openshelf.ui.viewmodel.updateNotebookPrefs
import com.example.openshelf.ui.viewmodel.updatePageMark
import com.example.openshelf.ui.viewmodel.updateReaderPrefs
import com.example.openshelf.ui.viewmodel.updateThemeSetting
import com.example.openshelf.ui.viewmodel.resetExploreFeed
import com.example.openshelf.ui.viewmodel.resetHomeFeed
import com.example.openshelf.ui.viewmodel.resetLibraryFeed
import com.example.openshelf.ui.viewmodel.resetMenuShortcuts
import kotlinx.coroutines.delay
import java.util.Locale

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
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        tag = "nav_tab_home",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.BROWSE,
        labelEn = "Explore",
        labelBn = "এক্সপ্লোর",
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        tag = "nav_tab_browse",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.UPLOAD,
        labelEn = "Upload",
        labelBn = "আপলোড",
        selectedIcon = Icons.Filled.AddCircle,
        unselectedIcon = Icons.Outlined.AddCircleOutline,
        tag = "nav_tab_upload",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.LIBRARY,
        labelEn = "Library",
        labelBn = "লাইব্রেরি",
        selectedIcon = Icons.Filled.LibraryBooks,
        unselectedIcon = Icons.Outlined.LibraryBooks,
        tag = "nav_tab_library",
    ),
    CapsuleTabItemSpec(
        tab = OpenShelfTab.PROFILE,
        labelEn = "You",
        labelBn = "প্রোফাইল",
        selectedIcon = Icons.Filled.AccountCircle,
        unselectedIcon = Icons.Outlined.AccountCircle,
        tag = "nav_tab_profile",
    ),
)

private fun hubPopoverItemsFor(isSignedIn: Boolean, isAdminOrMod: Boolean): List<HubMenuItemSpec> = buildList {
    add(HubMenuItemSpec(HubDestinationAction.Section(3), "Explore All", "সব এক্সপ্লোর", Icons.Rounded.Explore, "hub_menu_explore"))
    add(HubMenuItemSpec(HubDestinationAction.Section(1), "Booklists", "বুকলিস্ট", Icons.Rounded.CollectionsBookmark, "hub_menu_collections"))
    add(HubMenuItemSpec(HubDestinationAction.Section(0), "Requests", "চাহিদা", Icons.Rounded.LocalFireDepartment, "hub_menu_demand"))
    add(HubMenuItemSpec(HubDestinationAction.Section(2), "Authors", "লেখক", Icons.Rounded.Group, "hub_menu_authors"))
    add(HubMenuItemSpec(HubDestinationAction.Tab(OpenShelfTab.PROFILE), "Profile", "প্রোফাইল", Icons.Rounded.Person, "hub_menu_profile"))
    add(HubMenuItemSpec(HubDestinationAction.Tab(OpenShelfTab.SETTINGS), "Settings", "সেটিংস", Icons.Rounded.Settings, "hub_menu_settings"))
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
    viewModel: OpenShelfViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val uploadProgress by viewModel.uploadProgressFlow.collectAsStateWithLifecycle()
    val activePdfDocument by viewModel.activePdfDocument.collectAsStateWithLifecycle()
    val isPdfLoading by viewModel.isPdfLoading.collectAsStateWithLifecycle()
    val pdfLoadError by viewModel.pdfLoadError.collectAsStateWithLifecycle()
    val crashLogCount by viewModel.crashLogCount.collectAsStateWithLifecycle()
    val unreadCrashEntry by viewModel.unreadCrashEntry.collectAsStateWithLifecycle()
    val showCrashLogViewer by viewModel.showCrashLogViewer.collectAsStateWithLifecycle()
    val pendingExternalFilePrompt by viewModel.pendingExternalFilePrompt.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val view = LocalView.current

    var hubMenuOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var activeToastMessage by remember { mutableStateOf<String?>(null) }
    var activeToastIsError by remember { mutableStateOf(false) }

    LaunchedEffect(state.snackbarToken, state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            activeToastMessage = msg
            activeToastIsError = state.snackbarIsError
            delay(if (state.snackbarIsError) 3600L else 2800L)
            activeToastMessage = null
            viewModel.clearSnackbar()
        } else {
            activeToastMessage = null
        }
    }

    var pendingVoiceCallback by remember { mutableStateOf<((String) -> Unit)?>(null) }
    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim().orEmpty()
        if (spoken.isNotEmpty()) {
            pendingVoiceCallback?.invoke(spoken)
        }
        pendingVoiceCallback = null
    }

    var ttsReady by remember { mutableStateOf(false) }
    val tts = remember(context) {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
            }
        }
        instance
    }
    DisposableEffect(tts) {
        onDispose {
            runCatching {
                tts.stop()
                tts.shutdown()
            }
        }
    }

    val scrollCollapseState = remember { BoooqdScrollCollapseState() }
    val celebrationController = remember { BoooqdCelebrationController() }
    val unsavedGuardController = remember { UnsavedGuardController() }
    val motionPolicy = rememberBoooqdMotionPolicy()

    LaunchedEffect(state.activeTab, state.prefs.lang) {
        scrollCollapseState.onTabChanged(state.activeTab, titleForTab(state.activeTab, state.prefs.lang))
    }

    LaunchedEffect(scrollCollapseState.isActivelyScrolling) {
        while (scrollCollapseState.isActivelyScrolling) {
            delay(65L)
            val elapsed = SystemClock.uptimeMillis() - scrollCollapseState.lastScrollDeltaAtMs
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
            !state.showThemeDialog &&
            !state.showNotificationsDialog &&
            !state.showUpdateDialog &&
            !showCrashLogViewer &&
            unreadCrashEntry == null &&
            pendingExternalFilePrompt == null,
    ) {
        guardedLeaveUpload(OpenShelfTab.HOME) { viewModel.setActiveTab(OpenShelfTab.HOME) }
    }

    OpenShelfTheme(
        themeSetting = state.prefs.themeSetting,
        palette = state.prefs.palette,
        colorTone = state.prefs.colorTone,
        lang = state.prefs.lang,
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
                val hubItems = remember(isSignedIn, isAdminOrMod) { hubPopoverItemsFor(isSignedIn, isAdminOrMod) }
                val unreadNotifs = remember(state.notifications) { state.notifications.count { !it.isRead } }
                val isBn = state.prefs.lang == AppLang.BN

                val candidateBooksPool = remember(
                    state.history,
                    state.bookmarks,
                    state.myUploads,
                    state.homeFeedBooks,
                    state.browseResults,
                    state.allCachedBooks,
                ) {
                    (state.history + state.bookmarks + state.myUploads + state.homeFeedBooks + state.browseResults + state.allCachedBooks)
                        .distinctBy { it.id }
                }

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

                val toggleDarkLight: () -> Unit = {
                    val next = if (glass.isDark) AppThemeSetting.LIGHT else AppThemeSetting.DARK
                    viewModel.updateThemeSetting(next)
                }

                val pagerState = rememberPagerState(initialPage = 0, pageCount = { mainTabs.size })
                val isOnMainCapsuleTab = mainTabs.any { it.tab == state.activeTab }
                var lastSyncedPagerIdx by remember { mutableIntStateOf(0) }
                var wasOnMainCapsuleTab by remember { mutableStateOf(isOnMainCapsuleTab) }

                LaunchedEffect(state.activeTab, isOnMainCapsuleTab, mainTabs) {
                    val idx = mainTabs.indexOfFirst { it.tab == state.activeTab }
                    if (idx >= 0) {
                        lastSyncedPagerIdx = idx
                        if (pagerState.currentPage != idx) {
                            if (wasOnMainCapsuleTab) {
                                pagerState.animateScrollToPage(idx, animationSpec = BoooqdMotion.moveTween(250))
                            } else {
                                pagerState.scrollToPage(idx)
                            }
                        }
                    }
                    wasOnMainCapsuleTab = isOnMainCapsuleTab
                }

                LaunchedEffect(pagerState, mainTabs) {
                    snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
                        .collect { (settled, scrolling) ->
                            if (!scrolling && settled != lastSyncedPagerIdx) {
                                lastSyncedPagerIdx = settled
                                val target = mainTabs[settled.coerceIn(0, mainTabs.lastIndex)].tab
                                if (target != state.activeTab) {
                                    viewModel.setActiveTab(target)
                                }
                            }
                        }
                }

                val pagerSlotFractionProvider: () -> Float? = remember(pagerState, isOnMainCapsuleTab) {
                    {
                        if (isOnMainCapsuleTab) {
                            pagerState.currentPage + pagerState.currentPageOffsetFraction
                        } else {
                            null
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val s = backdropScaleState.value
                                scaleX = s
                                scaleY = s
                            },
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val isWide = maxWidth >= 600.dp

                            if (isWide) {
                                Row(modifier = Modifier.fillMaxSize()) {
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
                                                .clickable {
                                                    guardedLeaveUpload(OpenShelfTab.HOME) {
                                                        viewModel.setActiveTab(OpenShelfTab.HOME)
                                                    }
                                                },
                                        ) {
                                            BoooqdBrandLogo(modifier = Modifier.size(30.dp))
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        NavigationRailItem(
                                            selected = drawerOpen,
                                            onClick = { drawerOpen = true },
                                            icon = {
                                                Icon(
                                                    Icons.Rounded.Menu,
                                                    contentDescription = if (isBn) "মেনু" else "Menu",
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            },
                                            label = null,
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        mainTabs.forEach { item ->
                                            val selected = state.activeTab == item.tab
                                            val label = if (isBn) item.labelBn else item.labelEn
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = {
                                                    guardedLeaveUpload(item.tab) { viewModel.setActiveTab(item.tab) }
                                                },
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
                                        val settingsSel = state.activeTab == OpenShelfTab.SETTINGS
                                        NavigationRailItem(
                                            selected = settingsSel,
                                            onClick = {
                                                guardedLeaveUpload(OpenShelfTab.SETTINGS) {
                                                    viewModel.setActiveTab(OpenShelfTab.SETTINGS)
                                                }
                                            },
                                            icon = {
                                                SlickAnimatedNavIcon(
                                                    selected = settingsSel,
                                                    selectedIcon = Icons.Filled.Settings,
                                                    unselectedIcon = Icons.Outlined.Settings,
                                                    contentDescription = if (isBn) "সেটিংস" else "Settings",
                                                    tint = if (settingsSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    size = 22.dp,
                                                    showActivePill = false,
                                                )
                                            },
                                            label = null,
                                            modifier = Modifier.testTag("nav_tab_settings"),
                                        )
                                        val hubSel = state.activeTab == OpenShelfTab.HUB
                                        NavigationRailItem(
                                            selected = hubSel,
                                            onClick = {
                                                guardedLeaveUpload(OpenShelfTab.HUB) {
                                                    viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 3)
                                                }
                                            },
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
                                                onClick = {
                                                    guardedLeaveUpload(OpenShelfTab.ADMIN) {
                                                        viewModel.setActiveTab(OpenShelfTab.ADMIN)
                                                    }
                                                },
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
                                        NavigationRailItem(
                                            selected = state.showSpotlightSearch,
                                            onClick = { viewModel.setSpotlightOpen(!state.showSpotlightSearch) },
                                            icon = {
                                                Icon(
                                                    Icons.Rounded.Search,
                                                    contentDescription = stringResource(R.string.action_search),
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            },
                                            label = null,
                                        )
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
                                            onOpenDrawer = { drawerOpen = true },
                                            onBrandClick = {
                                                guardedLeaveUpload(OpenShelfTab.HOME) {
                                                    viewModel.setActiveTab(OpenShelfTab.HOME)
                                                }
                                            },
                                            onSetSearchOpen = { viewModel.setSpotlightOpen(it) },
                                            onSearchQueryChange = { viewModel.setSpotlightQuery(it) },
                                            onSearchSubmit = {
                                                viewModel.setSpotlightOpen(false)
                                                viewModel.setBrowseQuery(state.spotlightQuery)
                                                viewModel.setActiveTab(OpenShelfTab.BROWSE)
                                            },
                                        )
                                        OfflineStatusBanner(
                                            visible = state.isOffline,
                                            offlineBookCount = state.offlineReadyCount,
                                            lang = state.prefs.lang,
                                            useBnDigits = state.useBnDigits,
                                            showAction = state.activeTab != OpenShelfTab.LIBRARY,
                                            onOpenOfflineDownloads = { viewModel.setActiveTab(OpenShelfTab.LIBRARY) },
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
                                                uploadProgress = uploadProgress,
                                                candidateBooksPool = candidateBooksPool,
                                                isOnMainCapsuleTab = isOnMainCapsuleTab,
                                                mainTabs = mainTabs,
                                                pagerState = pagerState,
                                                hasUnsavedUploadDraft = hasUnsavedUploadDraft,
                                                discardUploadDraftToken = discardUploadDraftToken,
                                                onUnsavedUploadDraftChanged = { hasUnsavedUploadDraft = it },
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
                                                    viewModel.readBookOnline(book)
                                                },
                                                onViewAll = {
                                                    viewModel.setSpotlightOpen(false)
                                                    viewModel.setBrowseQuery(state.spotlightQuery)
                                                    viewModel.setActiveTab(OpenShelfTab.BROWSE)
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                                                    .zIndex(30f),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(modifier = Modifier.fillMaxSize()) {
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
                                                guardedLeaveUpload(OpenShelfTab.HOME) {
                                                    viewModel.setActiveTab(OpenShelfTab.HOME)
                                                }
                                            },
                                            onSetSearchOpen = { open ->
                                                hubMenuOpen = false
                                                viewModel.setSpotlightOpen(open)
                                            },
                                            onSearchQueryChange = { viewModel.setSpotlightQuery(it) },
                                            onSearchSubmit = {
                                                viewModel.setSpotlightOpen(false)
                                                viewModel.setBrowseQuery(state.spotlightQuery)
                                                viewModel.setActiveTab(OpenShelfTab.BROWSE)
                                            },
                                        )
                                        OfflineStatusBanner(
                                            visible = state.isOffline,
                                            offlineBookCount = state.offlineReadyCount,
                                            lang = state.prefs.lang,
                                            useBnDigits = state.useBnDigits,
                                            showAction = state.activeTab != OpenShelfTab.LIBRARY,
                                            onOpenOfflineDownloads = {
                                                hubMenuOpen = false
                                                viewModel.setActiveTab(OpenShelfTab.LIBRARY)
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
                                            TabHostContainer(
                                                state = state,
                                                viewModel = viewModel,
                                                uploadProgress = uploadProgress,
                                                candidateBooksPool = candidateBooksPool,
                                                isOnMainCapsuleTab = isOnMainCapsuleTab,
                                                mainTabs = mainTabs,
                                                pagerState = pagerState,
                                                hasUnsavedUploadDraft = hasUnsavedUploadDraft,
                                                discardUploadDraftToken = discardUploadDraftToken,
                                                onUnsavedUploadDraftChanged = { hasUnsavedUploadDraft = it },
                                            )
                                            if (state.showSpotlightSearch || hubMenuOpen) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .zIndex(15f)
                                                        .clickable(
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                            onClick = {
                                                                if (state.showSpotlightSearch) viewModel.setSpotlightOpen(false)
                                                                if (hubMenuOpen) hubMenuOpen = false
                                                            },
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
                                                    viewModel.readBookOnline(book)
                                                },
                                                onViewAll = {
                                                    viewModel.setSpotlightOpen(false)
                                                    viewModel.setBrowseQuery(state.spotlightQuery)
                                                    viewModel.setActiveTab(OpenShelfTab.BROWSE)
                                                },
                                                modifier = Modifier
                                                    .align(Alignment.TopCenter)
                                                    .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                                                    .zIndex(30f),
                                            )
                                        }
                                    }

                                    BoooqdUpgradedBottomBar(
                                        mainTabs = mainTabs,
                                        hubItems = hubItems,
                                        activeTab = state.activeTab,
                                        activeHubSection = state.activeHubSection,
                                        pagerSlotFractionProvider = pagerSlotFractionProvider,
                                        collapseFraction = 0f,
                                        isScrollingHiddenProvider = {
                                            scrollCollapseState.isActivelyScrolling &&
                                                !scrollCollapseState.isBottomNavHoldRevealed &&
                                                !scrollCollapseState.isBottomNavForceRevealed
                                        },
                                        onHoldReveal = { scrollCollapseState.revealBottomNav(fromHold = true) },
                                        isUploadingBook = state.isUploadingBook,
                                        uploadProgressFlow = viewModel.uploadProgressFlow,
                                        avatarUrl = state.userProfile?.avatarUrl,
                                        lang = state.prefs.lang,
                                        hubMenuOpen = hubMenuOpen,
                                        shortcutsForTab = { tab ->
                                            when (tab) {
                                                OpenShelfTab.HOME -> listOf(
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                        icon = Icons.Rounded.CollectionsBookmark,
                                                        onClick = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 1) },
                                                    ),
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "মুড চেক-ইন" else "Mood Check-In",
                                                        icon = Icons.Rounded.Mood,
                                                        onClick = { viewModel.setMoodModalOpen(true) },
                                                    ),
                                                )
                                                OpenShelfTab.BROWSE -> listOf(
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "বইয়ের চাহিদা" else "Requests",
                                                        icon = Icons.Rounded.LocalFireDepartment,
                                                        onClick = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 0) },
                                                    ),
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "লেখক" else "Authors",
                                                        icon = Icons.Rounded.Group,
                                                        onClick = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 2) },
                                                    ),
                                                )
                                                OpenShelfTab.UPLOAD -> listOf(
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                        icon = Icons.Rounded.Explore,
                                                        onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { viewModel.setActiveTab(OpenShelfTab.BROWSE) } },
                                                    ),
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "সেটিংস" else "Settings",
                                                        icon = Icons.Rounded.Settings,
                                                        onClick = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { viewModel.setActiveTab(OpenShelfTab.SETTINGS) } },
                                                    ),
                                                )
                                                OpenShelfTab.LIBRARY -> listOf(
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                        icon = Icons.Rounded.CollectionsBookmark,
                                                        onClick = { guardedLeaveUpload(OpenShelfTab.HUB) { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 1) } },
                                                    ),
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                        icon = Icons.Rounded.Explore,
                                                        onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { viewModel.setActiveTab(OpenShelfTab.BROWSE) } },
                                                    ),
                                                )
                                                OpenShelfTab.PROFILE -> listOf(
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "সেটিংস" else "Settings",
                                                        icon = Icons.Rounded.Settings,
                                                        onClick = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { viewModel.setActiveTab(OpenShelfTab.SETTINGS) } },
                                                    ),
                                                    TabLongPressShortcut(
                                                        label = if (isBn) "নোটিফিকেশন" else "Notifications",
                                                        icon = Icons.Rounded.Notifications,
                                                        onClick = { viewModel.setNotificationsDialogOpen(true) },
                                                    ),
                                                )
                                                else -> emptyList()
                                            }
                                        },
                                        onSelectMainTab = { tab ->
                                            hubMenuOpen = false
                                            guardedLeaveUpload(tab) { viewModel.setActiveTab(tab) }
                                        },
                                        onToggleHubMenu = {
                                            if (state.showSpotlightSearch) viewModel.setSpotlightOpen(false)
                                            hubMenuOpen = !hubMenuOpen
                                        },
                                        onHubAction = { action ->
                                            hubMenuOpen = false
                                            when (action) {
                                                is HubDestinationAction.Section -> guardedLeaveUpload(OpenShelfTab.HUB) {
                                                    viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = action.index)
                                                }
                                                is HubDestinationAction.Tab -> guardedLeaveUpload(action.tab) {
                                                    viewModel.setActiveTab(action.tab)
                                                }
                                            }
                                        },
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

                    // Full-screen Author Mini-App overlay
                    AnimatedVisibility(
                        visible = state.activeAuthorMiniApp != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.activeAuthorMiniApp?.let { authorName ->
                            val key = "author_${authorName.trim().lowercase()}"
                            val showcasePrefs = state.showcasePrefsMap[key] ?: AuthorShowcasePrefs()
                            val normAuthorKey = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
                            val authorMetaEntry = (state.remoteAuthors + state.createdAuthors).firstOrNull {
                                BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normAuthorKey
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
                                    onSelectTab = { viewModel.setAuthorMiniAppTab(it) },
                                    onSaveShowcasePrefs = { prefs -> viewModel.saveAuthorShowcasePrefs(key, prefs) },
                                    onSelectBook = { book ->
                                        viewModel.closeAuthorMiniApp()
                                        viewModel.openBookDetail(book)
                                    },
                                    onQuickRead = { book ->
                                        viewModel.closeAuthorMiniApp()
                                        viewModel.readBookOnline(book)
                                    },
                                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                                    onSelectCollection = { col ->
                                        viewModel.closeAuthorMiniApp()
                                        viewModel.openCollection(col)
                                    },
                                    onBack = { viewModel.closeAuthorMiniApp() },
                                    authorBio = authorMetaEntry?.bio,
                                    authorAvatarOverride = authorMetaEntry?.avatarUrl,
                                    isFollowing = normAuthorKey in state.followedAuthors,
                                    isNotifying = normAuthorKey in state.notifiedAuthors,
                                    canEditAuthorMeta = isAdminOrMod,
                                    onToggleFollow = { viewModel.toggleFollowAuthor(authorName) },
                                    onToggleNotify = { viewModel.toggleNotifyAuthor(authorName) },
                                    onSaveAuthorMeta = { avatarUrl, bio -> viewModel.saveAuthorMeta(authorName, avatarUrl, bio) },
                                )
                            }
                        }
                    }

                    // Full-screen Collection Detail overlay
                    AnimatedVisibility(
                        visible = state.selectedCollection != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.selectedCollection?.let { collection ->
                            EdgeSwipeBackWrapper(onBack = { viewModel.closeCollection() }) {
                                val currentUserId = state.prefs.session?.userId
                                val canManage = collection.isLocal ||
                                    (currentUserId != null && collection.ownerId == currentUserId) ||
                                    isAdminOrMod
                                CollectionDetailOverlay(
                                    collection = collection,
                                    books = state.selectedCollectionBooks,
                                    isLoading = state.isLoadingCollectionBooks,
                                    canManageCollection = canManage,
                                    currentUserId = currentUserId,
                                    isAdminOrMod = isAdminOrMod,
                                    localCollections = state.localCollections,
                                    candidateBooks = candidateBooksPool,
                                    myUploads = state.myUploads,
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    isSavedPublicCollection = state.savedPublicCollections.any { it.id == collection.id },
                                    onToggleSavePublicCollection = { viewModel.toggleSavePublicCollection(collection) },
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onLoadBooksByIds = { ids -> viewModel.loadBooksByIds(ids) },
                                    onBack = { viewModel.closeCollection() },
                                    onSelectBook = { book ->
                                        viewModel.closeCollection()
                                        viewModel.openBookDetail(book)
                                    },
                                    onQuickRead = { book ->
                                        viewModel.closeCollection()
                                        viewModel.readBookOnline(book)
                                    },
                                    onExploreAuthor = { author ->
                                        viewModel.closeCollection()
                                        viewModel.openAuthorMiniApp(author)
                                    },
                                    onRemoveBookFromLocal = { bookId ->
                                        viewModel.removeBookFromCollection(collection.id, bookId)
                                    },
                                    onToggleCollectionBooks = { colId, books ->
                                        viewModel.toggleCollectionBooks(colId, books)
                                    },
                                    onCreateCollectionWithBooks = { name, books ->
                                        viewModel.createCollectionWithBooks(name, books)
                                    },
                                    onReorderCollectionBooks = { colId, ids ->
                                        viewModel.reorderCollectionBooks(colId, ids)
                                    },
                                    onRenameCollection = { colId, newName ->
                                        viewModel.renameCollection(colId, newName)
                                    },
                                    onUpdateCollectionMetadata = { colId, name, desc ->
                                        viewModel.updateCollectionMetadata(colId, name, desc)
                                    },
                                    onDeleteCollectionById = { colId -> viewModel.deleteCollection(colId) },
                                    onDeleteLocalCollection = { viewModel.deleteCollection(collection.id) },
                                    onCustomizeCopy = { viewModel.customizeCopyOfCollection(collection) },
                                    onQuickEditBook = { book, title, author, category, desc, tagsCsv ->
                                        viewModel.quickEditBook(book, title, author, category, desc, tagsCsv)
                                    },
                                )
                            }
                        }
                    }

                    // Full-screen Book Detail overlay
                    AnimatedVisibility(
                        visible = state.selectedBook != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.selectedBook?.let { selectedBook ->
                            EdgeSwipeBackWrapper(
                                onBack = {
                                    if (bookDetailHasUnsavedReview) {
                                        bookDetailBackAttemptToken++
                                    } else {
                                        viewModel.closeBookDetail()
                                    }
                                },
                            ) {
                                val canManageBook = (state.prefs.session?.userId != null &&
                                    state.prefs.session?.userId == selectedBook.uploaderId) || isAdminOrMod
                                BookDetailScreen(
                                    book = selectedBook,
                                    isBookmarked = state.bookmarkedIds.contains(selectedBook.id),
                                    isLiked = state.likedBookIds.contains(selectedBook.id),
                                    isCachedOffline = selectedBook.id in state.cachedPdfIds,
                                    relatedBooks = state.relatedBooks,
                                    reviews = state.bookReviews,
                                    localCollections = state.localCollections,
                                    bookmarkedIds = state.bookmarkedIds,
                                    isPreparingPdf = state.isPreparingPdf && state.preparingBook?.id == selectedBook.id,
                                    pdfDownloadProgress = state.pdfDownloadProgress,
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onBack = { viewModel.closeBookDetail() },
                                    onReadOnline = { book -> viewModel.readBookOnline(book) },
                                    onDownloadPdf = { book -> viewModel.startBookDownload(book, fromActiveReader = false) },
                                    onToggleBookmark = { book -> viewModel.toggleBookmark(book) },
                                    onToggleLike = { book -> viewModel.toggleLike(book) },
                                    onSelectAuthor = { author ->
                                        viewModel.closeBookDetail()
                                        viewModel.openAuthorMiniApp(author)
                                    },
                                    onSelectCategory = { category ->
                                        viewModel.closeBookDetail()
                                        viewModel.setBrowseCategory(category, switchToBrowse = true)
                                    },
                                    onSelectRelatedBook = { related -> viewModel.openBookDetail(related) },
                                    onAddToCollection = { colId, book ->
                                        viewModel.toggleCollectionBooks(colId, listOf(book))
                                    },
                                    onSubmitReview = { rating, body -> viewModel.submitReview(rating, body) },
                                    onOpenPublicProfile = { uid ->
                                        viewModel.closeBookDetail()
                                        viewModel.openPublicProfile(uid)
                                    },
                                    onReportBook = { targetId, reason, details ->
                                        viewModel.reportBook(targetId, reason, details)
                                    },
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    onToggleCollection = { colId, book ->
                                        viewModel.toggleCollectionBooks(colId, listOf(book))
                                    },
                                    onCreateCollectionWithBook = { name, book ->
                                        viewModel.createCollectionWithBooks(name, listOf(book))
                                    },
                                    candidateBooksForBooklist = candidateBooksPool,
                                    myUploadsForBooklist = state.myUploads,
                                    onLoadBooksByIdsForBooklist = { ids -> viewModel.loadBooksByIds(ids) },
                                    onToggleCollectionBooks = { colId, books ->
                                        viewModel.toggleCollectionBooks(colId, books)
                                    },
                                    onCreateCollectionWithBooks = { name, books ->
                                        viewModel.createCollectionWithBooks(name, books)
                                    },
                                    onReorderCollectionBooks = { colId, ids ->
                                        viewModel.reorderCollectionBooks(colId, ids)
                                    },
                                    onRenameCollection = { colId, newName ->
                                        viewModel.renameCollection(colId, newName)
                                    },
                                    onDeleteCollection = { colId -> viewModel.deleteCollection(colId) },
                                    downloadRecord = state.downloadRecords[selectedBook.id],
                                    onPauseDownload = { book -> viewModel.pauseBookDownload(book.id) },
                                    onResumeDownload = { book -> viewModel.startBookDownload(book) },
                                    onDeleteDownload = { book -> viewModel.deleteBookDownload(book.id) },
                                    onSelectHashtag = { tag ->
                                        viewModel.closeBookDetail()
                                        viewModel.setBrowseQuery("#${tag.removePrefix("#")}")
                                        viewModel.setActiveTab(OpenShelfTab.BROWSE)
                                    },
                                    backAttemptToken = bookDetailBackAttemptToken,
                                    onHasUnsavedReviewChanged = { bookDetailHasUnsavedReview = it },
                                    isOffline = state.isOffline,
                                    editions = state.selectedBookEditions,
                                    publicCollections = state.selectedBookPublicCollections,
                                    canManageBook = canManageBook,
                                    onSelectEdition = { edition -> viewModel.openBookDetail(edition) },
                                    onUploadNewEdition = { parent -> viewModel.openUploadForEdition(parent) },
                                    onSelectPublicCollection = { col ->
                                        viewModel.closeBookDetail()
                                        viewModel.openCollection(col)
                                    },
                                    onTogglePrivacy = { book, isPrivate ->
                                        viewModel.toggleBookPrivacy(book.id, isPrivate)
                                    },
                                    onDeleteOwnBook = { book -> viewModel.deleteOwnBook(book.id) },
                                )
                            }
                        }
                    }

                    // Live Book Read Opening Stage
                    val prepBook = state.preparingBook
                    if (state.isPreparingPdf && !state.isPreparingForDownload && prepBook != null) {
                        BookReadOpeningStageOverlay(
                            book = prepBook,
                            progress = 0.45f,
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
                                onToggleFollow = { viewModel.toggleFollowCreator() },
                                onSelectCollection = { col ->
                                    viewModel.closePublicProfile()
                                    viewModel.openCollection(col)
                                },
                            )
                        }
                    }

                    // Full-screen Legal Policies overlay
                    state.activeLegalDoc?.let { docKind ->
                        EdgeSwipeBackWrapper(onBack = { viewModel.setActiveLegalDoc(null) }) {
                            LegalScreen(
                                docKind = docKind,
                                lang = state.prefs.lang,
                                onSelectDoc = { viewModel.setActiveLegalDoc(it) },
                                onBack = { viewModel.setActiveLegalDoc(null) },
                            )
                        }
                    }

                    // Full-screen Reader overlay (Native PDF or Multi-Format Ebook/CBZ/Download-Only)
                    state.activeReader?.let { readerSession ->
                        val isCached = readerSession.book.id in state.cachedPdfIds ||
                            readerSession.localPdfFile != null
                        EdgeSwipeBackWrapper(onBack = { viewModel.closeReader() }) {
                            if (readerSession.engineKind == ReaderEngineKind.PDF) {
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
                                    isCachedOffline = isCached,
                                    isSavingOffline = state.isSavingReaderOffline,
                                    offlineSaveProgress = state.readerOfflineSaveProgress,
                                    notebookPrefs = state.prefs.notebookPrefs,
                                    annotations = state.activeBookAnnotations,
                                    canUndo = state.canUndoMark,
                                    canRedo = state.canRedoMark,
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onChangeReaderTheme = { viewModel.updateReaderPrefs(readerTheme = it) },
                                    onChangeViewMode = { viewModel.updateReaderPrefs(viewMode = it) },
                                    onChangeFitMode = { viewModel.updateReaderPrefs(fitMode = it) },
                                    onChangeInvertMode = { viewModel.updateReaderPrefs(invertMode = it) },
                                    onChangeWarmth = { viewModel.updateReaderPrefs(warmth = it) },
                                    onChangeDoubleTapZoom = { viewModel.updateReaderPrefs(doubleTapZoom = it) },
                                    onToggleTapZones = { viewModel.updateReaderPrefs(tapZones = it) },
                                    onToggleKeepScreenOn = { viewModel.updateReaderPrefs(keepScreenOn = it) },
                                    onSaveOffline = { book -> viewModel.startBookDownload(book, fromActiveReader = true) },
                                    onUpdateNotebookPrefs = { viewModel.updateNotebookPrefs(it) },
                                    onPageChanged = { book, zeroPage, total ->
                                        viewModel.onReaderPageChanged(book, zeroPage, total)
                                    },
                                    onToggleBookmarkPage = { viewModel.toggleReaderBookmarkPage(it) },
                                    onAddMark = { viewModel.addPageMark(it) },
                                    onUpdateMark = { viewModel.updatePageMark(it) },
                                    onEraseStep = { pageIdx, scopeKey, prev, curr, rad ->
                                        viewModel.erasePageMarkStep(pageIdx, scopeKey, prev, curr, rad)
                                    },
                                    onDeleteMark = { viewModel.deletePageMark(it) },
                                    onClearScopeMarks = { pageIdx, scopeKey ->
                                        viewModel.clearScopeMarks(pageIdx, scopeKey)
                                    },
                                    onUndoMark = { viewModel.undoPageMark() },
                                    onRedoMark = { viewModel.redoPageMark() },
                                    onAddExtraNotebookPage = { viewModel.addExtraNotebookPage() },
                                    onClose = { viewModel.closeReader() },
                                    pdfDocument = activePdfDocument,
                                    isPdfLoading = isPdfLoading,
                                    pdfLoadError = pdfLoadError,
                                    onRetryLoadPdf = { viewModel.retryActivePdf() },
                                    onLaunchVoiceDictation = { onResult ->
                                        pendingVoiceCallback = onResult
                                        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, if (isBn) "bn-BD" else "en-US")
                                        }
                                        runCatching { voiceLauncher.launch(speechIntent) }
                                    },
                                    onShareAnnotatedPage = { pageIdx, bmp ->
                                        viewModel.shareAnnotatedPage(pageIdx, bmp)
                                    },
                                    onSpeakText = { spokenText ->
                                        if (ttsReady && spokenText.isNotBlank()) {
                                            tts.language = if (isBn) Locale("bn", "BD") else Locale.US
                                            tts.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "boooqd_note_tts")
                                        }
                                    },
                                )
                            } else {
                                EbookReaderView(
                                    session = readerSession,
                                    engineKind = readerSession.engineKind,
                                    readerTheme = state.prefs.readerTheme,
                                    invertMode = state.prefs.readerInvertMode,
                                    tapZonesEnabled = state.prefs.readerTapZones,
                                    isCachedOffline = isCached,
                                    isSavingOffline = state.isSavingReaderOffline,
                                    offlineSaveProgress = state.readerOfflineSaveProgress,
                                    downloadRecord = state.downloadRecords[readerSession.book.id],
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onChangeReaderTheme = { viewModel.updateReaderPrefs(readerTheme = it) },
                                    onChangeInvertMode = { viewModel.updateReaderPrefs(invertMode = it) },
                                    onPrepareEbookFile = { s, onProg -> viewModel.prepareEbookFile(s, onProg) },
                                    onRetryEbookSession = { s -> viewModel.retryEbookSession(s) },
                                    onPageChanged = { book, zeroPage, total ->
                                        viewModel.onReaderPageChanged(book, zeroPage, total)
                                    },
                                    onSaveOffline = { book -> viewModel.startBookDownload(book, fromActiveReader = true) },
                                    onStartBookDownload = { book -> viewModel.startBookDownload(book, fromActiveReader = true) },
                                    onPauseBookDownload = { bookId -> viewModel.pauseBookDownload(bookId) },
                                    onExportBook = { book -> viewModel.exportBookToDevice(book) },
                                    onUploadLocalBook = { file, name -> viewModel.openUploadWithLocalFile(file, name) },
                                    onClose = { viewModel.closeReader() },
                                )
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
                        onSelectTab = { tab -> guardedLeaveUpload(tab) { viewModel.setActiveTab(tab) } },
                        onSelectHubSection = { idx ->
                            guardedLeaveUpload(OpenShelfTab.HUB) {
                                viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = idx)
                            }
                        },
                        onOpenThumbSearch = { viewModel.setSpotlightOpen(true) },
                        onOpenMood = { viewModel.setMoodModalOpen(true) },
                        onOpenNotifications = { viewModel.setNotificationsDialogOpen(true) },
                        onOpenCrashLogs = { viewModel.openCrashLogViewer() },
                        onOpenAuth = { viewModel.setAuthDialogOpen(true) },
                        onQuickContinueReading = {
                            state.readingProgress.firstOrNull()?.let { viewModel.resumeReadingProgress(it) }
                        },
                        onToggleDarkLight = toggleDarkLight,
                        onOpenThemes = { viewModel.setThemeDialogOpen(true) },
                        onCustomizeMenu = {
                            guardedLeaveUpload(OpenShelfTab.SETTINGS) {
                                viewModel.setActiveTab(OpenShelfTab.SETTINGS)
                            }
                        },
                    )

                    if (state.showMoodModal) {
                        MoodCheckInModal(
                            currentPalette = state.prefs.palette,
                            isDark = glass.isDark,
                            lang = state.prefs.lang,
                            onSelectMood = { preset ->
                                celebrationController.fireConfetti()
                                viewModel.applyMoodPreset(preset)
                            },
                            onDismiss = { viewModel.setMoodModalOpen(false) },
                        )
                    }

                    if (state.showThemeDialog) {
                        ThemeCustomizationDialog(
                            themeSetting = state.prefs.themeSetting,
                            palette = state.prefs.palette,
                            colorTone = state.prefs.colorTone,
                            langSetting = state.prefs.langSetting,
                            lang = state.prefs.lang,
                            isDark = glass.isDark,
                            onSelectTheme = { viewModel.updateThemeSetting(it) },
                            onSelectPalette = { viewModel.updateBrandPalette(it) },
                            onSelectColorTone = { viewModel.updateColorTone(it) },
                            onSelectLangSetting = { viewModel.updateLangSetting(it) },
                            onDismiss = { viewModel.setThemeDialogOpen(false) },
                        )
                    }

                    if (state.showNotificationsDialog) {
                        NotificationsDialog(
                            notifications = state.notifications,
                            lang = state.prefs.lang,
                            onMarkAllRead = { viewModel.markAllNotificationsRead() },
                            onDismiss = { viewModel.setNotificationsDialogOpen(false) },
                        )
                    }

                    if (state.showAuthDialog) {
                        AuthModalDialog(
                            lang = state.prefs.lang,
                            isLoading = state.authLoading,
                            errorMessage = state.authError,
                            onContinueWithEmail = { email, password ->
                                viewModel.continueWithEmail(email, password)
                            },
                            onContinueWithGoogle = {
                                viewModel.continueWithGoogle(context.findActivity())
                            },
                            onDismiss = { viewModel.setAuthDialogOpen(false) },
                        )
                    }

                    if (state.showUpdateDialog && state.appUpdateInfo != null) {
                        state.appUpdateInfo?.let { info ->
                            AppUpdateAvailableDialog(
                                updateInfo = info,
                                isDownloading = state.isDownloadingUpdate,
                                downloadProgress = state.updateDownloadProgress,
                                downloadedBytes = state.updateDownloadedBytes,
                                totalBytes = state.updateTotalBytes,
                                downloadError = state.updateDownloadError,
                                hasInstallPermission = state.hasInstallPermission,
                                downloadedApkPath = state.downloadedUpdateApkPath,
                                installState = state.updateInstallState,
                                lang = state.prefs.lang,
                                useBnDigits = state.useBnDigits,
                                onStartDownload = { viewModel.downloadAndInstallUpdate() },
                                onRetryInstall = { viewModel.retryInstallDownloadedApk() },
                                onFallbackSystemInstaller = { viewModel.fallbackToSystemApkInstaller() },
                                onDismiss = { viewModel.dismissUpdateDialog() },
                            )
                        }
                    }

                    unreadCrashEntry?.let { entry ->
                        UnreadCrashPromptDialog(
                            entry = entry,
                            lang = state.prefs.lang,
                            onViewLogs = { viewModel.openCrashLogViewer() },
                            onDismiss = { viewModel.dismissUnreadCrashPrompt() },
                        )
                    }

                    if (showCrashLogViewer) {
                        CrashLogViewerDialog(
                            lang = state.prefs.lang,
                            useBnDigits = state.useBnDigits,
                            onLogsChanged = { viewModel.refreshCrashLogs(checkUnreadPrompt = false) },
                            onDismiss = { viewModel.dismissCrashLogViewer() },
                        )
                    }

                    pendingExternalFilePrompt?.let { pending ->
                        AlertDialog(
                            onDismissRequest = { viewModel.dismissExternalFilePrompt() },
                            containerColor = glass.sheetBg,
                            title = {
                                Text(
                                    text = if (isBn) "বই ফাইল খোলা হয়েছে" else "Book File Received",
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = pending.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "আপনি কি এই ফাইলটি সরাসরি রিডারে পড়তে চান নাকি boooqd-এ আপলোড করতে চান?"
                                        } else {
                                            "Would you like to open this file directly in the reader or upload it to boooqd?"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = { viewModel.resolveExternalFilePrompt(openAsReader = true) },
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text(if (isBn) "রিডারে পড়ুন" else "Open in Reader")
                                }
                            },
                            dismissButton = {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton(
                                        onClick = { viewModel.dismissExternalFilePrompt() },
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(if (isBn) "বাতিল" else "Cancel")
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.resolveExternalFilePrompt(openAsReader = false) },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(if (isBn) "আপলোড" else "Upload")
                                    }
                                }
                            },
                        )
                    }

                    pendingUploadExitAction?.let { proceed ->
                        UnsavedChangesDialog(
                            warningContext = UnsavedWarningContext.UPLOAD_DRAFT,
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

                    BoooqdGlassToastHost(
                        message = activeToastMessage,
                        isSuccess = !activeToastIsError,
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

                    ConfettiBurstOverlay(
                        triggerKey = celebrationController.confettiTrigger,
                        modifier = Modifier.zIndex(95f),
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
    uploadProgress: Float,
    candidateBooksPool: List<com.example.openshelf.model.Book>,
    isOnMainCapsuleTab: Boolean,
    mainTabs: List<CapsuleTabItemSpec>,
    pagerState: androidx.compose.foundation.pager.PagerState,
    hasUnsavedUploadDraft: Boolean,
    discardUploadDraftToken: Int,
    onUnsavedUploadDraftChanged: (Boolean) -> Unit,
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
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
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
                        uploadProgress = uploadProgress,
                        candidateBooksPool = candidateBooksPool,
                        discardUploadDraftToken = discardUploadDraftToken,
                        onUnsavedUploadDraftChanged = onUnsavedUploadDraftChanged,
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
                    uploadProgress = uploadProgress,
                    candidateBooksPool = candidateBooksPool,
                    discardUploadDraftToken = discardUploadDraftToken,
                    onUnsavedUploadDraftChanged = onUnsavedUploadDraftChanged,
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
    uploadProgress: Float,
    candidateBooksPool: List<com.example.openshelf.model.Book>,
    discardUploadDraftToken: Int,
    onUnsavedUploadDraftChanged: (Boolean) -> Unit,
) {
    when (targetTab) {
        OpenShelfTab.HOME -> HomeScreen(
            state = state,
            onSelectBook = { viewModel.openBookDetail(it) },
            onResumeReading = { viewModel.resumeReadingProgress(it) },
            onExploreAllBooks = { viewModel.setActiveTab(OpenShelfTab.BROWSE) },
            onDismissAnnouncement = { viewModel.dismissActiveAnnouncement() },
            onRetry = { viewModel.refreshHome(silent = false) },
            onRefresh = { viewModel.refreshHome(silent = true) },
            onOpenOfflineDownloads = { viewModel.setActiveTab(OpenShelfTab.LIBRARY) },
        )

        OpenShelfTab.BROWSE -> BrowseScreen(
            state = state,
            onQueryChange = { viewModel.setBrowseQuery(it) },
            onCategorySelect = { viewModel.setBrowseCategory(it) },
            onLanguageSelect = { viewModel.setBrowseLanguage(it) },
            onClearAuthor = { viewModel.clearBrowseAuthor() },
            onSortSelect = { viewModel.setBrowseSort(it) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onQuickRead = { viewModel.readBookOnline(it) },
            onSelectAuthor = { viewModel.openAuthorMiniApp(it) },
            onToggleBookmark = { viewModel.toggleBookmark(it) },
            onSelectCollection = { viewModel.openCollection(it) },
            onOpenDemandHub = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 0) },
            onOpenCollectionsHub = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 1) },
            onOpenAuthorsHub = { viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = 2) },
            onOpenUpload = { viewModel.setActiveTab(OpenShelfTab.UPLOAD) },
            onLoadMoreHomeFeed = { viewModel.loadMoreHomeFeed() },
            onRetryHomeFeed = { viewModel.retryHomeFeed() },
            onOpenPublicProfile = { viewModel.openPublicProfile(it) },
            onLoadMore = { viewModel.loadMoreBrowse() },
            onRefresh = {
                viewModel.refreshBrowse(reset = true)
                viewModel.refreshHome(silent = true)
            },
        )

        OpenShelfTab.UPLOAD -> UploadScreen(
            session = state.prefs.session,
            categories = state.categories,
            authors = state.authorDirectory,
            availableTags = state.availableTags,
            quota = state.userQuota,
            lang = state.prefs.lang,
            useBnDigits = state.useBnDigits,
            isUploading = state.isUploadingBook,
            uploadProgress = uploadProgress,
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
            onConsumePendingUploadSource = { viewModel.consumePendingUploadSource(it) },
            onCheckDuplicatePdf = { sha256, titleGuess, authorGuess ->
                viewModel.checkDuplicateForUpload(sha256, titleGuess, authorGuess)
            },
            onClearExistingDuplicateBook = { viewModel.clearDuplicateUpload() },
            onOpenExistingBook = { viewModel.openBookDetail(it) },
            onReadExistingBook = { viewModel.readBookOnline(it) },
            onClearUploadError = { viewModel.clearUploadError() },
            onCancelUpload = { viewModel.cancelActiveUpload() },
            onOpenAuth = { viewModel.setAuthDialogOpen(true) },
            onUploadBook = { pdfFile, coverFile, title, author, category, categoryId, language, description,
                             hashtags, publishedYear, editionLabel, isPrivate, precomputedSha256, precomputedHeadHex,
                             ownedByStaging, pageCount, authorAvatarUrl, publishedDate, editionNumber, parentBookId,
                             workGroupId, onSuccess ->
                viewModel.executeBookUpload(
                    pdfFile = pdfFile,
                    coverFile = coverFile,
                    title = title,
                    author = author,
                    category = category,
                    categoryId = categoryId,
                    language = language,
                    description = description,
                    hashtags = hashtags,
                    publishedYear = publishedYear,
                    editionLabel = editionLabel,
                    isPrivate = isPrivate,
                    precomputedSha256 = precomputedSha256,
                    precomputedHeadHex = precomputedHeadHex,
                    ownedByStaging = ownedByStaging,
                    pageCount = pageCount,
                    authorAvatarUrl = authorAvatarUrl,
                    publishedDate = publishedDate,
                    editionNumber = editionNumber,
                    parentBookId = parentBookId,
                    workGroupId = workGroupId,
                    onSuccess = onSuccess,
                )
            },
            pendingEditionParentBook = state.pendingEditionParentBook,
            onClearPendingEdition = { viewModel.clearPendingEdition() },
            discardDraftToken = discardUploadDraftToken,
            onUnsavedDraftChanged = onUnsavedUploadDraftChanged,
        )

        OpenShelfTab.LIBRARY -> LibraryScreen(
            state = state,
            onSelectBook = { viewModel.openBookDetail(it) },
            onResumeReading = { viewModel.resumeReadingProgress(it) },
            onSelectCollection = { viewModel.openCollection(it) },
            onSaveBooklist = { existingId, name, desc, accentTone, books ->
                viewModel.saveBooklist(existingId, name, desc, accentTone, books)
            },
            onBooklistSearchQueryChange = { viewModel.setBooklistSearchQuery(it) },
            onOpenUpload = { viewModel.setActiveTab(OpenShelfTab.UPLOAD) },
            onClearHistory = { viewModel.clearReadingHistory() },
            onToggleCollectionBooks = { colId, books -> viewModel.toggleCollectionBooks(colId, books) },
            onCreateCollectionWithBooks = { name, books -> viewModel.createCollectionWithBooks(name, books) },
            onReorderCollectionBooks = { colId, ids -> viewModel.reorderCollectionBooks(colId, ids) },
            onRenameCollection = { colId, newName -> viewModel.renameCollection(colId, newName) },
            onDeleteCollection = { colId -> viewModel.deleteCollection(colId) },
            onPauseDownload = { bookId -> viewModel.pauseBookDownload(bookId) },
            onResumeDownload = { book -> viewModel.startBookDownload(book) },
            onDeleteDownload = { bookId -> viewModel.deleteBookDownload(bookId) },
            onExportDownload = { book -> viewModel.exportBookToDevice(book) },
            onReadOffline = { book -> viewModel.readBookOnline(book) },
            requestedFeedId = state.requestedLibraryFeed,
            onConsumeRequestedFeed = { viewModel.consumeRequestedLibraryFeed() },
            onLoadBooksByIds = { ids -> viewModel.loadBooksByIds(ids) },
        )

        OpenShelfTab.HUB -> ExploreHubScreen(
            state = state,
            onSelectSection = { idx -> viewModel.setActiveTab(OpenShelfTab.HUB, hubSection = idx) },
            onToggleVote = { req -> viewModel.toggleVoteRequest(req.id) },
            onCreateRequest = { title, author, categoryId, note ->
                viewModel.createBookRequest(title, author, categoryId, note)
            },
            onOpenFulfilledBook = { bookId -> viewModel.openBookById(bookId) },
            onSelectCollection = { viewModel.openCollection(it) },
            onSelectAuthor = { viewModel.openAuthorMiniApp(it) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onToggleBookmark = { viewModel.toggleBookmark(it) },
            onSelectCategory = { cat -> viewModel.setBrowseCategory(cat, switchToBrowse = true) },
            onExploreAllBooks = { viewModel.setActiveTab(OpenShelfTab.BROWSE) },
            onOpenUpload = { viewModel.setActiveTab(OpenShelfTab.UPLOAD) },
            onLoadMoreHomeFeed = { viewModel.loadMoreHomeFeed() },
            onRetryHomeFeed = { viewModel.retryHomeFeed() },
            onOpenPublicProfile = { viewModel.openPublicProfile(it) },
            onRefresh = { viewModel.refreshExploreHub() },
        )

        OpenShelfTab.PROFILE -> ProfileScreen(
            state = state,
            onOpenAuth = { viewModel.setAuthDialogOpen(true) },
            onSignOut = { viewModel.signOut() },
            onUpdateProfile = { displayName, bio, avatar ->
                viewModel.updateProfile(displayName, bio, avatar)
            },
            onOpenPublicProfile = { viewModel.openPublicProfile(it) },
            onOpenAuthorMiniApp = { viewModel.openAuthorMiniApp(it) },
            onSaveShowcasePrefs = { key, prefs -> viewModel.saveAuthorShowcasePrefs(key, prefs) },
            onOpenSettings = { viewModel.setActiveTab(OpenShelfTab.SETTINGS) },
            onOpenNotifications = { viewModel.setNotificationsDialogOpen(true) },
            onOpenAdmin = { viewModel.setActiveTab(OpenShelfTab.ADMIN) },
            onToggleBookVisibility = { bookId, isPrivate -> viewModel.toggleBookPrivacy(bookId, isPrivate) },
            onDeleteOwnBook = { bookId -> viewModel.deleteOwnBook(bookId) },
            onSelectBook = { viewModel.openBookDetail(it) },
            onOpenLibrary = { viewModel.setActiveTab(OpenShelfTab.LIBRARY) },
            onOpenUpload = { viewModel.setActiveTab(OpenShelfTab.UPLOAD) },
            onSelectCollection = { viewModel.openCollection(it) },
        )

        OpenShelfTab.SETTINGS -> SettingsScreen(
            state = state,
            onOpenAuth = { viewModel.setAuthDialogOpen(true) },
            onSignOut = { viewModel.signOut() },
            onUpdateProfile = { displayName, bio, avatar ->
                viewModel.updateProfile(displayName, bio, avatar)
            },
            onOpenMoodModal = { viewModel.setMoodModalOpen(true) },
            onOpenAdmin = { viewModel.setActiveTab(OpenShelfTab.ADMIN) },
            onOpenLegal = { doc -> viewModel.setActiveLegalDoc(doc) },
            onSelectLangSetting = { viewModel.updateLangSetting(it) },
            onSelectTheme = { viewModel.updateThemeSetting(it) },
            onSelectPalette = { viewModel.updateBrandPalette(it) },
            onSelectColorTone = { viewModel.updateColorTone(it) },
            onToggleBengaliDigits = { viewModel.toggleBengaliDigits(it) },
            onToggleUploadCloudAnimation = { viewModel.toggleUploadCloudAnimation(it) },
            onClearPdfCache = { viewModel.clearPdfCache() },
            onClearStreamCache = { viewModel.clearStreamCache() },
            onClearOfflineDownloads = { viewModel.clearAllOfflineDownloads() },
            onSelectOpenWithFilePref = { viewModel.updateExternalFilePrefs(openWith = it) },
            onSelectShareToFilePref = { viewModel.updateExternalFilePrefs(shareTo = it) },
            onCheckForUpdate = { viewModel.checkForAppUpdate(silent = false) },
            onOpenUpdateDialog = { viewModel.openUpdateDialog() },
            onSelectHeroMode = { mode -> viewModel.updateFeedPrefs { it.copy(heroMode = mode) } },
            onToggleHomeAnnouncements = { enabled -> viewModel.updateFeedPrefs { it.copy(showHomeAnnouncements = enabled) } },
            onMoveHomeFeedSection = { id, delta -> viewModel.moveHomeFeedSection(id, delta) },
            onToggleHomeFeedSection = { id -> viewModel.toggleHomeFeedSection(id) },
            onResetHomeFeed = { viewModel.resetHomeFeed() },
            onMoveExploreFeedSection = { id, delta -> viewModel.moveExploreFeedSection(id, delta) },
            onToggleExploreFeedSection = { id -> viewModel.toggleExploreFeedSection(id) },
            onResetExploreFeed = { viewModel.resetExploreFeed() },
            onSelectFeedLangFilter = { filter -> viewModel.updateFeedPrefs { it.copy(feedLangFilter = filter) } },
            onSelectDefaultBrowseSort = { sort -> viewModel.updateFeedPrefs { it.copy(defaultBrowseSort = sort) } },
            onTogglePreferredCategory = { cat -> viewModel.togglePreferredCategory(cat) },
            onClearPreferredCategories = { viewModel.clearPreferredCategories() },
            onMoveLibraryFeedSection = { id, delta -> viewModel.moveLibraryFeedSection(id, delta) },
            onToggleLibraryFeedSection = { id -> viewModel.toggleLibraryFeedSection(id) },
            onResetLibraryFeed = { viewModel.resetLibraryFeed() },
            onSelectReaderTheme = { viewModel.updateReaderPrefs(readerTheme = it) },
            onSelectReaderViewMode = { viewModel.updateReaderPrefs(viewMode = it) },
            onSelectReaderFitMode = { viewModel.updateReaderPrefs(fitMode = it) },
            onSelectReaderInvertMode = { viewModel.updateReaderPrefs(invertMode = it) },
            onChangeReaderWarmth = { viewModel.updateReaderPrefs(warmth = it) },
            onSelectReaderDoubleTapZoom = { viewModel.updateReaderPrefs(doubleTapZoom = it) },
            onToggleReaderTapZones = { viewModel.updateReaderPrefs(tapZones = it) },
            onToggleReaderInvertDark = { enabled ->
                viewModel.updateReaderPrefs(invertMode = if (enabled) PdfInvertMode.SMART else PdfInvertMode.OFF)
            },
            onToggleReaderKeepScreenOn = { viewModel.updateReaderPrefs(keepScreenOn = it) },
            onMoveMenuShortcut = { id, delta -> viewModel.moveMenuShortcut(id, delta) },
            onToggleMenuShortcut = { id -> viewModel.toggleMenuShortcut(id) },
            onResetMenuShortcuts = { viewModel.resetMenuShortcuts() },
            onSearchBooksInDatabase = { query -> viewModel.setSpotlightQuery(query) },
            onSubmitDatabaseSearch = { query ->
                viewModel.setBrowseQuery(query)
                viewModel.setActiveTab(OpenShelfTab.BROWSE)
            },
            onSelectBook = { viewModel.openBookDetail(it) },
            onQuickReadBook = { viewModel.readBookOnline(it) },
            onOpenBrowseWithQuery = { query ->
                viewModel.setBrowseQuery(query)
                viewModel.setActiveTab(OpenShelfTab.BROWSE)
            },
            crashLogCount = state.let { viewModel.crashLogCount.collectAsStateWithLifecycle().value },
            onOpenCrashLogs = { viewModel.openCrashLogViewer() },
        )

        OpenShelfTab.ADMIN -> AdminScreen(
            userProfile = state.userProfile,
            pendingBooks = state.adminPendingBooks,
            reports = state.adminReports,
            isLoading = state.isLoadingAdmin,
            isRefreshing = state.isRefreshingAdmin,
            lang = state.prefs.lang,
            useBnDigits = state.useBnDigits,
            onInitialLoad = { viewModel.loadAdminDashboard(refresh = false) },
            onRefresh = { viewModel.loadAdminDashboard(refresh = true) },
            onApproveBook = { bookId -> viewModel.approvePendingBook(bookId) },
            onRejectBook = { bookId, reason -> viewModel.rejectPendingBook(bookId, reason) },
            onDeleteBook = { bookId -> viewModel.deleteAdminBook(bookId) },
            onResolveReport = { reportId, status -> viewModel.resolveAdminReport(reportId, status) },
            onOpenBookById = { bookId -> viewModel.openBookById(bookId) },
            adminStats = state.adminStats,
            catalogBooks = state.adminCatalogBooks,
            catalogQuery = state.adminCatalogQuery,
            requests = state.adminRequests,
            categories = state.adminCategories,
            users = state.adminUsers,
            usersQuery = state.adminUsersQuery,
            onSearchCatalog = { query -> viewModel.searchAdminCatalog(query) },
            onToggleBookVisibility = { bookId, isPrivate -> viewModel.toggleBookPrivacy(bookId, isPrivate) },
            onFulfillRequest = { reqId, bookId -> viewModel.fulfillAdminRequest(reqId, bookId) },
            onRejectRequest = { reqId, reason -> viewModel.rejectAdminRequest(reqId, reason) },
            onCreateCategory = { name, slug, kind -> viewModel.createAdminCategory(name, slug, kind) },
            onToggleCategoryActive = { catId, active -> viewModel.toggleAdminCategoryActive(catId, active) },
            onSearchUsers = { query -> viewModel.searchAdminUsers(query) },
            onBanUser = { userId, reason -> viewModel.banAdminUser(userId, reason) },
            onUnbanUser = { userId -> viewModel.unbanAdminUser(userId) },
        )
    }
}
