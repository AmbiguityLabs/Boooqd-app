@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.example.openshelf.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.platform.LocalConfiguration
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
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.resolveAppLang
import com.example.openshelf.ui.components.AnimatedBottomNavUploadIcon
import com.example.openshelf.ui.components.AuthModalDialog
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookReadOpeningStageOverlay
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.BoooqdCelebrationController
import com.example.openshelf.ui.components.BoooqdGlassToastHost
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.BoooqdScrollCollapseState
import com.example.openshelf.ui.components.BoooqdSlideOverDrawer
import com.example.openshelf.ui.components.BoooqdUpgradedBottomBar
import com.example.openshelf.ui.components.CapsuleTabItemSpec
import com.example.openshelf.ui.components.CollapsingLiquidHeader
import com.example.openshelf.ui.components.ConfettiBurstOverlay
import com.example.openshelf.ui.components.EdgeSwipeBackWrapper
import com.example.openshelf.ui.components.HubDestinationAction
import com.example.openshelf.ui.components.HubMenuItemSpec
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.MoodCheckInModal
import com.example.openshelf.ui.components.NotificationsDialog
import com.example.openshelf.ui.components.OfflineStatusBanner
import com.example.openshelf.ui.components.SlickAnimatedNavIcon
import com.example.openshelf.ui.components.TabLongPressShortcut
import com.example.openshelf.ui.components.ThemeCustomizationDialog
import com.example.openshelf.ui.components.LocalUnsavedGuardController
import com.example.openshelf.ui.components.TopSearchResultsOverlay
import com.example.openshelf.ui.components.UnsavedGuardController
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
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
fun OpenShelfApp() {
    var state by remember { mutableStateOf(OpenShelfUiState(isLoadingHome = false)) }
    val uploadProgressFlow = remember { MutableStateFlow(0f) }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val view = LocalView.current

    var hubMenuOpen by remember { mutableStateOf(false) }
    var drawerOpen by remember { mutableStateOf(false) }
    var activeToastMessage by remember { mutableStateOf<String?>(null) }

    val scrollCollapseState = remember { BoooqdScrollCollapseState() }
    val celebrationController = remember { BoooqdCelebrationController() }
    val unsavedGuardController = remember { UnsavedGuardController() }
    val motionPolicy = rememberBoooqdMotionPolicy()

    val systemLanguage = remember(configuration) {
        configuration.locales.get(0)?.language ?: Locale.getDefault().language
    }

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
        state = state.copy(showSpotlightSearch = false)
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
            !state.showUpdateDialog,
    ) {
        guardedLeaveUpload(OpenShelfTab.HOME) { state = state.copy(activeTab = OpenShelfTab.HOME) }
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

                val toggleDarkLight: () -> Unit = {
                    val next = if (glass.isDark) AppThemeSetting.LIGHT else AppThemeSetting.DARK
                    state = state.copy(prefs = state.prefs.copy(themeSetting = next))
                }

                // Synchronized HorizontalPager for main bottom-capsule tabs (#6 Swipe to switch tabs)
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
                                    state = state.copy(activeTab = target)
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
                                            .clickable { guardedLeaveUpload(OpenShelfTab.HOME) { state = state.copy(activeTab = OpenShelfTab.HOME) } },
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
                                            onClick = { guardedLeaveUpload(item.tab) { state = state.copy(activeTab = item.tab) } },
                                            icon = {
                                                if (item.tab == OpenShelfTab.UPLOAD) {
                                                    AnimatedBottomNavUploadIcon(
                                                        isUploading = state.isUploadingBook,
                                                        uploadProgressFlow = uploadProgressFlow,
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
                                        onClick = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { state = state.copy(activeTab = OpenShelfTab.SETTINGS) } },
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
                                                state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 3)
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
                                            onClick = { guardedLeaveUpload(OpenShelfTab.ADMIN) { state = state.copy(activeTab = OpenShelfTab.ADMIN) } },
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
                                        onClick = { state = state.copy(showSpotlightSearch = !state.showSpotlightSearch) },
                                        icon = {
                                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.action_search), modifier = Modifier.size(22.dp))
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
                                        onOpenDrawer = {
                                            drawerOpen = true
                                        },
                                        onBrandClick = { guardedLeaveUpload(OpenShelfTab.HOME) { state = state.copy(activeTab = OpenShelfTab.HOME) } },
                                        onSetSearchOpen = { state = state.copy(showSpotlightSearch = it) },
                                        onSearchQueryChange = { state = state.copy(spotlightQuery = it) },
                                        onSearchSubmit = { state = state.copy(showSpotlightSearch = true) },
                                    )
                                    OfflineStatusBanner(
                                        visible = state.isOffline,
                                        offlineBookCount = state.offlineReadyCount,
                                        lang = state.prefs.lang,
                                        useBnDigits = state.useBnDigits,
                                        showAction = state.activeTab != OpenShelfTab.LIBRARY,
                                        onOpenOfflineDownloads = { state = state.copy(activeTab = OpenShelfTab.LIBRARY) },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxWidth()
                                            .navigationBarsPadding(),
                                    ) {
                                        TabHostContainer(
                                            state = state,
                                            onUpdateState = { state = it },
                                            uploadProgressFlow = uploadProgressFlow,
                                            systemLanguage = systemLanguage,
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
                                                        onClick = { state = state.copy(showSpotlightSearch = false) },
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
                                            onSelectBook = {},
                                            onQuickRead = { state = state.copy(showSpotlightSearch = false) },
                                            onViewAll = {
                                                state = state.copy(
                                                    showSpotlightSearch = false,
                                                    activeTab = OpenShelfTab.BROWSE,
                                                )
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
                            // Compact Handheld: Collapsing Top Header + Top Search Bar + Pager Main Tabs + Capsule Bar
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
                                            guardedLeaveUpload(OpenShelfTab.HOME) { state = state.copy(activeTab = OpenShelfTab.HOME) }
                                        },
                                        onSetSearchOpen = { open ->
                                            hubMenuOpen = false
                                            state = state.copy(showSpotlightSearch = open)
                                        },
                                        onSearchQueryChange = { state = state.copy(spotlightQuery = it) },
                                        onSearchSubmit = { state = state.copy(showSpotlightSearch = true) },
                                    )
                                    OfflineStatusBanner(
                                        visible = state.isOffline,
                                        offlineBookCount = state.offlineReadyCount,
                                        lang = state.prefs.lang,
                                        useBnDigits = state.useBnDigits,
                                        showAction = state.activeTab != OpenShelfTab.LIBRARY,
                                        onOpenOfflineDownloads = {
                                            hubMenuOpen = false
                                            state = state.copy(activeTab = OpenShelfTab.LIBRARY)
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
                                            onUpdateState = { state = it },
                                            uploadProgressFlow = uploadProgressFlow,
                                            systemLanguage = systemLanguage,
                                            isOnMainCapsuleTab = isOnMainCapsuleTab,
                                            mainTabs = mainTabs,
                                            pagerState = pagerState,
                                            hasUnsavedUploadDraft = hasUnsavedUploadDraft,
                                            discardUploadDraftToken = discardUploadDraftToken,
                                            onUnsavedUploadDraftChanged = { hasUnsavedUploadDraft = it },
                                        )
                                        // Dismiss active top search or hub popover when tapping below the header
                                        if (state.showSpotlightSearch || hubMenuOpen) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .zIndex(15f)
                                                    .clickable(
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                        onClick = {
                                                            if (state.showSpotlightSearch) state = state.copy(showSpotlightSearch = false)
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
                                            onSelectBook = {},
                                            onQuickRead = { state = state.copy(showSpotlightSearch = false) },
                                            onViewAll = {
                                                state = state.copy(
                                                    showSpotlightSearch = false,
                                                    activeTab = OpenShelfTab.BROWSE,
                                                )
                                            },
                                            modifier = Modifier
                                                .align(Alignment.TopCenter)
                                                .padding(top = 6.dp, start = 14.dp, end = 14.dp)
                                                .zIndex(30f),
                                        )
                                    }
                                }

                                // Floating Prism Warp Capsule + Long-press Shortcuts + Detached Hub Orb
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
                                    uploadProgressFlow = uploadProgressFlow,
                                    avatarUrl = state.userProfile?.avatarUrl,
                                    lang = state.prefs.lang,
                                    hubMenuOpen = hubMenuOpen,
                                    shortcutsForTab = { tab ->
                                        when (tab) {
                                            OpenShelfTab.HOME -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                    icon = Icons.Rounded.CollectionsBookmark,
                                                    onClick = { state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 1) },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "মুড চেক-ইন" else "Mood Check-In",
                                                    icon = Icons.Rounded.Mood,
                                                    onClick = { state = state.copy(showMoodModal = true) },
                                                ),
                                            )
                                            OpenShelfTab.BROWSE -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বইয়ের চাহিদা" else "Requests",
                                                    icon = Icons.Rounded.LocalFireDepartment,
                                                    onClick = { state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 0) },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "লেখক" else "Authors",
                                                    icon = Icons.Rounded.Group,
                                                    onClick = { state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 2) },
                                                ),
                                            )
                                            OpenShelfTab.UPLOAD -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                    icon = Icons.Rounded.Explore,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { state = state.copy(activeTab = OpenShelfTab.BROWSE) } },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "সেটিংস" else "Settings",
                                                    icon = Icons.Rounded.Settings,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { state = state.copy(activeTab = OpenShelfTab.SETTINGS) } },
                                                ),
                                            )
                                            OpenShelfTab.LIBRARY -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "বুকলিস্ট" else "Booklists",
                                                    icon = Icons.Rounded.CollectionsBookmark,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.HUB) { state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 1) } },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog",
                                                    icon = Icons.Rounded.Explore,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.BROWSE) { state = state.copy(activeTab = OpenShelfTab.BROWSE) } },
                                                ),
                                            )
                                            OpenShelfTab.PROFILE -> listOf(
                                                TabLongPressShortcut(
                                                    label = if (isBn) "সেটিংস" else "Settings",
                                                    icon = Icons.Rounded.Settings,
                                                    onClick = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { state = state.copy(activeTab = OpenShelfTab.SETTINGS) } },
                                                ),
                                                TabLongPressShortcut(
                                                    label = if (isBn) "নোটিফিকেশন" else "Notifications",
                                                    icon = Icons.Rounded.Notifications,
                                                    onClick = { state = state.copy(showNotificationsDialog = true) },
                                                ),
                                            )
                                            else -> emptyList()
                                        }
                                    },
                                    onSelectMainTab = { tab ->
                                        hubMenuOpen = false
                                        guardedLeaveUpload(tab) { state = state.copy(activeTab = tab) }
                                    },
                                    onToggleHubMenu = {
                                        if (state.showSpotlightSearch) state = state.copy(showSpotlightSearch = false)
                                        hubMenuOpen = !hubMenuOpen
                                    },
                                    onHubAction = { action ->
                                        hubMenuOpen = false
                                        when (action) {
                                            is HubDestinationAction.Section -> guardedLeaveUpload(OpenShelfTab.HUB) {
                                                state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = action.index)
                                            }
                                            is HubDestinationAction.Tab -> guardedLeaveUpload(action.tab) {
                                                state = state.copy(activeTab = action.tab)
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

                    // Full-screen Author Mini-App overlay wrapped in EdgeSwipeBackWrapper
                    AnimatedVisibility(
                        visible = state.activeAuthorMiniApp != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.activeAuthorMiniApp?.let { authorName ->
                            val key = "author_${authorName.trim().lowercase()}"
                            val showcasePrefs = state.showcasePrefsMap[key] ?: com.example.openshelf.model.AuthorShowcasePrefs()
                            val normAuthorKey = com.example.openshelf.model.BookArchiveMetaCodec.normalizeAuthorKey(authorName)
                            val authorMetaEntry = (state.remoteAuthors + state.createdAuthors).firstOrNull {
                                com.example.openshelf.model.BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normAuthorKey
                            }
                            EdgeSwipeBackWrapper(onBack = { state = state.copy(activeAuthorMiniApp = null) }) {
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
                                    onSelectTab = { state = state.copy(activeAuthorMiniAppTab = it) },
                                    onSaveShowcasePrefs = {},
                                    onSelectBook = {},
                                    onQuickRead = {},
                                    onToggleBookmark = {},
                                    onSelectCollection = {},
                                    onBack = { state = state.copy(activeAuthorMiniApp = null) },
                                    authorBio = authorMetaEntry?.bio,
                                    authorAvatarOverride = authorMetaEntry?.avatarUrl,
                                    isFollowing = normAuthorKey in state.followedAuthors,
                                    isNotifying = normAuthorKey in state.notifiedAuthors,
                                    canEditAuthorMeta = false,
                                    onToggleFollow = {},
                                    onToggleNotify = {},
                                    onSaveAuthorMeta = { _, _ -> },
                                )
                            }
                        }
                    }

                    // Full-screen Collection Detail overlay wrapped in EdgeSwipeBackWrapper
                    AnimatedVisibility(
                        visible = state.selectedCollection != null,
                        enter = BoooqdMotion.overlayEnter(),
                        exit = BoooqdMotion.overlayExit(),
                    ) {
                        state.selectedCollection?.let { collection ->
                            EdgeSwipeBackWrapper(onBack = { state = state.copy(selectedCollection = null) }) {
                                val currentUserId = state.prefs.session?.userId
                                val isAdminOrModLocal = state.userProfile?.isAdminOrMod == true
                                CollectionDetailOverlay(
                                    collection = collection,
                                    books = state.selectedCollectionBooks,
                                    isLoading = state.isLoadingCollectionBooks,
                                    canManageCollection = false,
                                    currentUserId = currentUserId,
                                    isAdminOrMod = isAdminOrModLocal,
                                    localCollections = state.localCollections,
                                    candidateBooks = emptyList(),
                                    myUploads = state.myUploads,
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    isSavedPublicCollection = state.savedPublicCollections.any { it.id == collection.id },
                                    onToggleSavePublicCollection = {},
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onLoadBooksByIds = { emptyList() },
                                    onBack = { state = state.copy(selectedCollection = null) },
                                    onSelectBook = {},
                                    onQuickRead = {},
                                    onExploreAuthor = {},
                                    onRemoveBookFromLocal = {},
                                    onToggleCollectionBooks = { _, _ -> },
                                    onCreateCollectionWithBooks = { _, _ -> },
                                    onReorderCollectionBooks = { _, _ -> },
                                    onRenameCollection = { _, _ -> },
                                    onUpdateCollectionMetadata = { _, _, _ -> },
                                    onDeleteCollectionById = {},
                                    onDeleteLocalCollection = {},
                                    onCustomizeCopy = {},
                                    onQuickEditBook = { _, _, _, _, _, _ -> },
                                )
                            }
                        }
                    }

                    // Full-screen Book Detail overlay wrapped in EdgeSwipeBackWrapper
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
                                        state = state.copy(selectedBook = null)
                                    }
                                },
                            ) {
                                BookDetailScreen(
                                    book = selectedBook,
                                    isBookmarked = state.bookmarkedIds.contains(selectedBook.id),
                                    isLiked = state.likedBookIds.contains(selectedBook.id),
                                    isCachedOffline = false,
                                    relatedBooks = state.relatedBooks,
                                    reviews = state.bookReviews,
                                    localCollections = state.localCollections,
                                    bookmarkedIds = state.bookmarkedIds,
                                    isPreparingPdf = state.isPreparingPdf,
                                    pdfDownloadProgress = 0f,
                                    lang = state.prefs.lang,
                                    useBnDigits = state.useBnDigits,
                                    onBack = { state = state.copy(selectedBook = null) },
                                    onReadOnline = {},
                                    onDownloadPdf = {},
                                    onToggleBookmark = {},
                                    onToggleLike = {},
                                    onSelectAuthor = {},
                                    onSelectCategory = {},
                                    onSelectRelatedBook = {},
                                    onAddToCollection = { _, _ -> },
                                    onSubmitReview = { _, _ -> },
                                    onOpenPublicProfile = {},
                                    onReportBook = { _, _, _ -> },
                                    userCreatedAuthorGroups = state.userCreatedAuthorGroups,
                                    onToggleCollection = { _, _ -> },
                                    onCreateCollectionWithBook = { _, _ -> },
                                    candidateBooksForBooklist = emptyList(),
                                    myUploadsForBooklist = state.myUploads,
                                    onLoadBooksByIdsForBooklist = { emptyList() },
                                    onToggleCollectionBooks = { _, _ -> },
                                    onCreateCollectionWithBooks = { _, _ -> },
                                    onReorderCollectionBooks = { _, _ -> },
                                    onRenameCollection = { _, _ -> },
                                    onDeleteCollection = {},
                                    downloadRecord = state.downloadRecords[selectedBook.id],
                                    onPauseDownload = {},
                                    onResumeDownload = {},
                                    onDeleteDownload = {},
                                    onSelectHashtag = {},
                                    backAttemptToken = bookDetailBackAttemptToken,
                                    onHasUnsavedReviewChanged = { bookDetailHasUnsavedReview = it },
                                    isOffline = state.isOffline,
                                    editions = state.selectedBookEditions,
                                    publicCollections = state.selectedBookPublicCollections,
                                    canManageBook = false,
                                    onSelectEdition = {},
                                    onUploadNewEdition = {},
                                    onSelectPublicCollection = {},
                                    onTogglePrivacy = { _, _ -> },
                                    onDeleteOwnBook = {},
                                )
                            }
                        }
                    }

                    // Live Book Read Opening Stage
                    val prepBook = state.preparingBook
                    if (state.isPreparingPdf && !state.isPreparingForDownload && prepBook != null) {
                        BookReadOpeningStageOverlay(
                            book = prepBook,
                            progress = 0f,
                            lang = state.prefs.lang,
                            useBnDigits = state.useBnDigits,
                        )
                    }

                    // Full-screen Public Contributor Profile overlay
                    if (state.publicProfile != null || state.isLoadingPublicProfile) {
                        EdgeSwipeBackWrapper(onBack = { state = state.copy(publicProfile = null, isLoadingPublicProfile = false) }) {
                            PublicProfileScreen(
                                profile = state.publicProfile,
                                books = state.publicProfileBooks,
                                isLoading = state.isLoadingPublicProfile,
                                bookmarkedIds = state.bookmarkedIds,
                                lang = state.prefs.lang,
                                useBnDigits = state.useBnDigits,
                                onSelectBook = {},
                                onToggleBookmark = {},
                                onBack = { state = state.copy(publicProfile = null, isLoadingPublicProfile = false) },
                                publicCollections = state.publicProfileCollections,
                                followerCount = state.publicProfileFollowerCount,
                                isFollowing = state.publicProfileIFollow,
                                currentUserId = state.prefs.session?.userId,
                                onToggleFollow = {},
                                onSelectCollection = {},
                            )
                        }
                    }

                    // Full-screen Legal Policies overlay
                    state.activeLegalDoc?.let { docKind ->
                        EdgeSwipeBackWrapper(onBack = { state = state.copy(activeLegalDoc = null) }) {
                            LegalScreen(
                                docKind = docKind,
                                lang = state.prefs.lang,
                                onSelectDoc = { state = state.copy(activeLegalDoc = it) },
                                onBack = { state = state.copy(activeLegalDoc = null) },
                            )
                        }
                    }

                    // Full-screen Native PDF Reader overlay with safe edge-swipe back
                    state.activeReader?.let { readerSession ->
                        EdgeSwipeBackWrapper(onBack = { state = state.copy(activeReader = null) }) {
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
                                isCachedOffline = false,
                                isSavingOffline = false,
                                offlineSaveProgress = 0f,
                                notebookPrefs = state.prefs.notebookPrefs,
                                annotations = state.activeBookAnnotations,
                                canUndo = false,
                                canRedo = false,
                                lang = state.prefs.lang,
                                useBnDigits = state.useBnDigits,
                                onChangeReaderTheme = { theme -> state = state.copy(prefs = state.prefs.copy(readerTheme = theme)) },
                                onChangeViewMode = { mode -> state = state.copy(prefs = state.prefs.copy(readerViewMode = mode)) },
                                onChangeFitMode = { fit -> state = state.copy(prefs = state.prefs.copy(readerFitMode = fit)) },
                                onChangeInvertMode = { inv -> state = state.copy(prefs = state.prefs.copy(readerInvertMode = inv)) },
                                onChangeWarmth = { w -> state = state.copy(prefs = state.prefs.copy(readerWarmth = w)) },
                                onChangeDoubleTapZoom = { z -> state = state.copy(prefs = state.prefs.copy(readerDoubleTapZoom = z)) },
                                onToggleTapZones = { en -> state = state.copy(prefs = state.prefs.copy(readerTapZones = en)) },
                                onToggleKeepScreenOn = { keep -> state = state.copy(prefs = state.prefs.copy(readerKeepScreenOn = keep)) },
                                onSaveOffline = {},
                                onUpdateNotebookPrefs = { prefs -> state = state.copy(prefs = state.prefs.copy(notebookPrefs = prefs)) },
                                onPageChanged = { _, _, _ -> },
                                onToggleBookmarkPage = {},
                                onAddMark = {},
                                onUpdateMark = {},
                                onEraseStep = { _, _, _, _, _ -> },
                                onDeleteMark = {},
                                onClearScopeMarks = { _, _ -> },
                                onUndoMark = {},
                                onRedoMark = {},
                                onAddExtraNotebookPage = {},
                                onClose = { state = state.copy(activeReader = null) },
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
                        crashLogCount = 0,
                        isAdminOrMod = isSignedIn && isAdminOrMod,
                        feedPrefs = state.prefs.feedPrefs,
                        hasContinueReading = state.readingProgress.isNotEmpty(),
                        onDismiss = { drawerOpen = false },
                        onSelectTab = { tab -> guardedLeaveUpload(tab) { state = state.copy(activeTab = tab) } },
                        onSelectHubSection = { idx ->
                            guardedLeaveUpload(OpenShelfTab.HUB) {
                                state = state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = idx)
                            }
                        },
                        onOpenThumbSearch = { state = state.copy(showSpotlightSearch = true) },
                        onOpenMood = { state = state.copy(showMoodModal = true) },
                        onOpenNotifications = { state = state.copy(showNotificationsDialog = true) },
                        onOpenCrashLogs = {},
                        onOpenAuth = { state = state.copy(showAuthDialog = true) },
                        onQuickContinueReading = {},
                        onToggleDarkLight = toggleDarkLight,
                        onOpenThemes = { state = state.copy(showThemeDialog = true) },
                        onCustomizeMenu = { guardedLeaveUpload(OpenShelfTab.SETTINGS) { state = state.copy(activeTab = OpenShelfTab.SETTINGS) } },
                    )

                    // Modals
                    if (state.showMoodModal) {
                        MoodCheckInModal(
                            currentPalette = state.prefs.palette,
                            isDark = glass.isDark,
                            lang = state.prefs.lang,
                            onSelectMood = { preset ->
                                celebrationController.fireConfetti()
                                state = state.copy(
                                    showMoodModal = false,
                                    prefs = state.prefs.copy(
                                        palette = preset.palette,
                                        colorTone = preset.tone,
                                    ),
                                )
                            },
                            onDismiss = { state = state.copy(showMoodModal = false) },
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
                            onSelectTheme = { state = state.copy(prefs = state.prefs.copy(themeSetting = it)) },
                            onSelectPalette = { state = state.copy(prefs = state.prefs.copy(palette = it)) },
                            onSelectColorTone = { state = state.copy(prefs = state.prefs.copy(colorTone = it)) },
                            onSelectLangSetting = { setting ->
                                state = state.copy(
                                    prefs = state.prefs.copy(
                                        langSetting = setting,
                                        lang = resolveAppLang(setting, systemLanguage),
                                    ),
                                )
                            },
                            onDismiss = { state = state.copy(showThemeDialog = false) },
                        )
                    }

                    if (state.showNotificationsDialog) {
                        NotificationsDialog(
                            notifications = state.notifications,
                            lang = state.prefs.lang,
                            onMarkAllRead = {},
                            onDismiss = { state = state.copy(showNotificationsDialog = false) },
                        )
                    }

                    if (state.showAuthDialog) {
                        AuthModalDialog(
                            lang = state.prefs.lang,
                            isLoading = state.authLoading,
                            errorMessage = state.authError,
                            onContinueWithEmail = { _, _ -> },
                            onContinueWithGoogle = {},
                            onDismiss = { state = state.copy(showAuthDialog = false) },
                        )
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

                    // Interaction #17: Floating Liquid-Glass Toast Open/Close Banner
                    BoooqdGlassToastHost(
                        message = activeToastMessage,
                        isSuccess = true,
                        onDismiss = {
                            activeToastMessage = null
                            state = state.copy(snackbarMessage = null)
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

                    // Interaction #4: Global Confetti Burst Overlay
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
    onUpdateState: (OpenShelfUiState) -> Unit,
    uploadProgressFlow: MutableStateFlow<Float>,
    systemLanguage: String,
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
            // Tab Idea #6: Swipe horizontally across main tabs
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
                        onUpdateState = onUpdateState,
                        systemLanguage = systemLanguage,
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
                    onUpdateState = onUpdateState,
                    systemLanguage = systemLanguage,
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
    onUpdateState: (OpenShelfUiState) -> Unit,
    systemLanguage: String,
    discardUploadDraftToken: Int,
    onUnsavedUploadDraftChanged: (Boolean) -> Unit,
) {
    when (targetTab) {
        OpenShelfTab.HOME -> HomeScreen(
            state = state,
            onSelectBook = {},
            onResumeReading = {},
            onExploreAllBooks = { onUpdateState(state.copy(activeTab = OpenShelfTab.BROWSE)) },
            onDismissAnnouncement = { onUpdateState(state.copy(announcementDismissed = true)) },
            onRetry = {},
            onRefresh = {},
            onOpenOfflineDownloads = { onUpdateState(state.copy(activeTab = OpenShelfTab.LIBRARY)) },
        )

        OpenShelfTab.BROWSE -> BrowseScreen(
            state = state,
            onQueryChange = { q -> onUpdateState(state.copy(browseQuery = q)) },
            onCategorySelect = { cat -> onUpdateState(state.copy(browseCategory = cat)) },
            onLanguageSelect = { langCode -> onUpdateState(state.copy(browseLanguage = langCode)) },
            onClearAuthor = { onUpdateState(state.copy(browseAuthor = null)) },
            onSortSelect = { sort -> onUpdateState(state.copy(browseSort = sort)) },
            onSelectBook = {},
            onQuickRead = {},
            onSelectAuthor = {},
            onToggleBookmark = {},
            onSelectCollection = {},
            onOpenDemandHub = { onUpdateState(state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 0)) },
            onOpenCollectionsHub = { onUpdateState(state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 1)) },
            onOpenAuthorsHub = { onUpdateState(state.copy(activeTab = OpenShelfTab.HUB, activeHubSection = 2)) },
            onOpenUpload = { onUpdateState(state.copy(activeTab = OpenShelfTab.UPLOAD)) },
            onLoadMoreHomeFeed = {},
            onRetryHomeFeed = {},
            onOpenPublicProfile = {},
            onLoadMore = {},
            onRefresh = {},
        )

        OpenShelfTab.UPLOAD -> {
            UploadScreen(
                session = state.prefs.session,
                categories = state.categories,
                authors = state.authorDirectory,
                availableTags = state.availableTags,
                quota = state.userQuota,
                lang = state.prefs.lang,
                useBnDigits = state.useBnDigits,
                isUploading = state.isUploadingBook,
                uploadProgress = 0f,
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
                onConsumePendingUploadSource = {},
                onCheckDuplicatePdf = { _, _, _ -> },
                onClearExistingDuplicateBook = {},
                onOpenExistingBook = {},
                onReadExistingBook = {},
                onClearUploadError = {},
                onCancelUpload = {},
                onOpenAuth = { onUpdateState(state.copy(showAuthDialog = true)) },
                onUploadBook = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
                pendingEditionParentBook = state.pendingEditionParentBook,
                onClearPendingEdition = {},
                discardDraftToken = discardUploadDraftToken,
                onUnsavedDraftChanged = onUnsavedUploadDraftChanged,
            )
        }

        OpenShelfTab.LIBRARY -> LibraryScreen(
            state = state,
            onSelectBook = {},
            onResumeReading = {},
            onSelectCollection = {},
            onSaveBooklist = { _, _, _, _, _ -> },
            onBooklistSearchQueryChange = { onUpdateState(state.copy(booklistSearchQuery = it)) },
            onOpenUpload = { onUpdateState(state.copy(activeTab = OpenShelfTab.UPLOAD)) },
            onClearHistory = {},
            onToggleCollectionBooks = { _, _ -> },
            onCreateCollectionWithBooks = { _, _ -> },
            onReorderCollectionBooks = { _, _ -> },
            onRenameCollection = { _, _ -> },
            onDeleteCollection = {},
            onPauseDownload = {},
            onResumeDownload = {},
            onDeleteDownload = {},
            onExportDownload = {},
            onReadOffline = {},
            requestedFeedId = state.requestedLibraryFeed,
            onConsumeRequestedFeed = { onUpdateState(state.copy(requestedLibraryFeed = null)) },
            onLoadBooksByIds = { emptyList() },
        )

        OpenShelfTab.HUB -> ExploreHubScreen(
            state = state,
            onSelectSection = { idx -> onUpdateState(state.copy(activeHubSection = idx)) },
            onToggleVote = {},
            onCreateRequest = { _, _, _, _ -> },
            onOpenFulfilledBook = {},
            onSelectCollection = {},
            onSelectAuthor = {},
            onSelectBook = {},
            onToggleBookmark = {},
            onSelectCategory = {},
            onExploreAllBooks = { onUpdateState(state.copy(activeTab = OpenShelfTab.BROWSE)) },
            onOpenUpload = { onUpdateState(state.copy(activeTab = OpenShelfTab.UPLOAD)) },
            onLoadMoreHomeFeed = {},
            onRetryHomeFeed = {},
            onOpenPublicProfile = {},
            onRefresh = {},
        )

        OpenShelfTab.PROFILE -> ProfileScreen(
            state = state,
            onOpenAuth = { onUpdateState(state.copy(showAuthDialog = true)) },
            onSignOut = {},
            onUpdateProfile = { _, _, _ -> },
            onOpenPublicProfile = {},
            onOpenAuthorMiniApp = {},
            onSaveShowcasePrefs = { _, _ -> },
            onOpenSettings = { onUpdateState(state.copy(activeTab = OpenShelfTab.SETTINGS)) },
            onOpenNotifications = { onUpdateState(state.copy(showNotificationsDialog = true)) },
            onOpenAdmin = { onUpdateState(state.copy(activeTab = OpenShelfTab.ADMIN)) },
            onToggleBookVisibility = { _, _ -> },
            onDeleteOwnBook = {},
            onSelectBook = {},
            onOpenLibrary = { onUpdateState(state.copy(activeTab = OpenShelfTab.LIBRARY)) },
            onOpenUpload = { onUpdateState(state.copy(activeTab = OpenShelfTab.UPLOAD)) },
            onSelectCollection = {},
        )

        OpenShelfTab.SETTINGS -> SettingsScreen(
            state = state,
            onOpenAuth = { onUpdateState(state.copy(showAuthDialog = true)) },
            onSignOut = {},
            onUpdateProfile = { _, _, _ -> },
            onOpenMoodModal = { onUpdateState(state.copy(showMoodModal = true)) },
            onOpenAdmin = { onUpdateState(state.copy(activeTab = OpenShelfTab.ADMIN)) },
            onOpenLegal = { doc -> onUpdateState(state.copy(activeLegalDoc = doc)) },
            onSelectLangSetting = { setting ->
                onUpdateState(
                    state.copy(
                        prefs = state.prefs.copy(
                            langSetting = setting,
                            lang = resolveAppLang(setting, systemLanguage),
                        ),
                    ),
                )
            },
            onSelectTheme = { onUpdateState(state.copy(prefs = state.prefs.copy(themeSetting = it))) },
            onSelectPalette = { onUpdateState(state.copy(prefs = state.prefs.copy(palette = it))) },
            onSelectColorTone = { onUpdateState(state.copy(prefs = state.prefs.copy(colorTone = it))) },
            onToggleBengaliDigits = { onUpdateState(state.copy(prefs = state.prefs.copy(bengaliDigits = it))) },
            onToggleUploadCloudAnimation = { onUpdateState(state.copy(prefs = state.prefs.copy(uploadCloudAnimationEnabled = it))) },
            onClearPdfCache = {},
            onClearStreamCache = {},
            onClearOfflineDownloads = {},
            onSelectOpenWithFilePref = { onUpdateState(state.copy(prefs = state.prefs.copy(openWithFilePref = it))) },
            onSelectShareToFilePref = { onUpdateState(state.copy(prefs = state.prefs.copy(shareToFilePref = it))) },
            onCheckForUpdate = {},
            onOpenUpdateDialog = {},
            onSelectHeroMode = { onUpdateState(state.copy(prefs = state.prefs.copy(feedPrefs = state.prefs.feedPrefs.copy(heroMode = it)))) },
            onToggleHomeAnnouncements = { onUpdateState(state.copy(prefs = state.prefs.copy(feedPrefs = state.prefs.feedPrefs.copy(showHomeAnnouncements = it)))) },
            onMoveHomeFeedSection = { _, _ -> },
            onToggleHomeFeedSection = {},
            onResetHomeFeed = {},
            onMoveExploreFeedSection = { _, _ -> },
            onToggleExploreFeedSection = {},
            onResetExploreFeed = {},
            onSelectFeedLangFilter = { onUpdateState(state.copy(prefs = state.prefs.copy(feedPrefs = state.prefs.feedPrefs.copy(feedLangFilter = it)))) },
            onSelectDefaultBrowseSort = { onUpdateState(state.copy(prefs = state.prefs.copy(feedPrefs = state.prefs.feedPrefs.copy(defaultBrowseSort = it)))) },
            onTogglePreferredCategory = {},
            onClearPreferredCategories = {},
            onMoveLibraryFeedSection = { _, _ -> },
            onToggleLibraryFeedSection = {},
            onResetLibraryFeed = {},
            onSelectReaderTheme = { onUpdateState(state.copy(prefs = state.prefs.copy(readerTheme = it))) },
            onSelectReaderViewMode = { onUpdateState(state.copy(prefs = state.prefs.copy(readerViewMode = it))) },
            onSelectReaderFitMode = { onUpdateState(state.copy(prefs = state.prefs.copy(readerFitMode = it))) },
            onSelectReaderInvertMode = { onUpdateState(state.copy(prefs = state.prefs.copy(readerInvertMode = it))) },
            onChangeReaderWarmth = { onUpdateState(state.copy(prefs = state.prefs.copy(readerWarmth = it))) },
            onSelectReaderDoubleTapZoom = { onUpdateState(state.copy(prefs = state.prefs.copy(readerDoubleTapZoom = it))) },
            onToggleReaderTapZones = { onUpdateState(state.copy(prefs = state.prefs.copy(readerTapZones = it))) },
            onToggleReaderInvertDark = {},
            onToggleReaderKeepScreenOn = { onUpdateState(state.copy(prefs = state.prefs.copy(readerKeepScreenOn = it))) },
            onMoveMenuShortcut = { _, _ -> },
            onToggleMenuShortcut = {},
            onResetMenuShortcuts = {},
            onSearchBooksInDatabase = { onUpdateState(state.copy(spotlightQuery = it)) },
            onSubmitDatabaseSearch = {},
            onSelectBook = {},
            onQuickReadBook = {},
            onOpenBrowseWithQuery = { onUpdateState(state.copy(browseQuery = it, activeTab = OpenShelfTab.BROWSE)) },
            crashLogCount = 0,
            onOpenCrashLogs = {},
        )

        OpenShelfTab.ADMIN -> AdminScreen(
            userProfile = state.userProfile,
            pendingBooks = state.adminPendingBooks,
            reports = state.adminReports,
            isLoading = state.isLoadingAdmin,
            isRefreshing = state.isRefreshingAdmin,
            lang = state.prefs.lang,
            useBnDigits = state.useBnDigits,
            onInitialLoad = {},
            onRefresh = {},
            onApproveBook = {},
            onRejectBook = { _, _ -> },
            onDeleteBook = {},
            onResolveReport = { _, _ -> },
            onOpenBookById = {},
            adminStats = state.adminStats,
            catalogBooks = state.adminCatalogBooks,
            catalogQuery = state.adminCatalogQuery,
            requests = state.adminRequests,
            categories = state.adminCategories,
            users = state.adminUsers,
            usersQuery = state.adminUsersQuery,
            onSearchCatalog = { onUpdateState(state.copy(adminCatalogQuery = it)) },
            onToggleBookVisibility = { _, _ -> },
            onFulfillRequest = { _, _ -> },
            onRejectRequest = { _, _ -> },
            onCreateCategory = { _, _, _ -> },
            onToggleCategoryActive = { _, _ -> },
            onSearchUsers = { onUpdateState(state.copy(adminUsersQuery = it)) },
            onBanUser = { _, _ -> },
            onUnbanUser = {},
        )
    }
}

