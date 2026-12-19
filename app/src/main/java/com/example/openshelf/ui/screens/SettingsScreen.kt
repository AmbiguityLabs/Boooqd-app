package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.openshelf.data.ExternalFileActionPref
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BOOOQD_MOOD_PRESETS
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BottomNavGlassStyle
import com.example.openshelf.model.BottomNavPrefs
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.MoodPreset
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.NavBarLivePreviewStage
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

private enum class SettingsBranch {
    ACCOUNT,
    APPEARANCE,
    READER,
    FEEDS,
    LANGUAGE,
    STORAGE,
    ABOUT,
}

private data class SettingsBranchSpec(
    val branch: SettingsBranch,
    val titleEn: String,
    val titleBn: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconBg: Color,
    val keywords: List<String>,
)

@Composable
fun SettingsScreen(
    state: OpenShelfUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenMoodModal: () -> Unit,
    onSelectMoodPreset: (MoodPreset) -> Unit = {},
    onOpenAdmin: () -> Unit,
    onOpenLegal: (LegalDocKind) -> Unit,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onSelectBottomNavGlassStyle: (BottomNavGlassStyle) -> Unit = {},
    onChangeGlassFrostLevel: (Float) -> Unit = {},
    onUpdateBottomNavPrefs: (BottomNavPrefs) -> Unit = {},
    onResetBottomNavPrefs: () -> Unit = {},
    onToggleBengaliDigits: (Boolean) -> Unit,
    onToggleUploadCloudAnimation: (Boolean) -> Unit = {},
    onClearPdfCache: () -> Unit,
    onClearStreamCache: () -> Unit = onClearPdfCache,
    onClearOfflineDownloads: () -> Unit = onClearPdfCache,
    onSelectOpenWithFilePref: (ExternalFileActionPref) -> Unit = {},
    onSelectShareToFilePref: (ExternalFileActionPref) -> Unit = {},
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateDialog: () -> Unit = {},
    onSelectHeroMode: (HeroFeedMode) -> Unit = {},
    onToggleHomeAnnouncements: (Boolean) -> Unit = {},
    onMoveHomeFeedSection: (HomeFeedSectionId, Int) -> Unit = { _, _ -> },
    onToggleHomeFeedSection: (HomeFeedSectionId) -> Unit = {},
    onResetHomeFeed: () -> Unit = {},
    onMoveExploreFeedSection: (ExploreFeedSectionId, Int) -> Unit = { _, _ -> },
    onToggleExploreFeedSection: (ExploreFeedSectionId) -> Unit = {},
    onResetExploreFeed: () -> Unit = {},
    onSelectFeedLangFilter: (FeedLangFilter) -> Unit = {},
    onSelectDefaultBrowseSort: (BookSort) -> Unit = {},
    onTogglePreferredCategory: (String) -> Unit = {},
    onClearPreferredCategories: () -> Unit = {},
    onMoveLibraryFeedSection: (LibraryFeedId, Int) -> Unit = { _, _ -> },
    onToggleLibraryFeedSection: (LibraryFeedId) -> Unit = {},
    onResetLibraryFeed: () -> Unit = {},
    onSelectReaderTheme: (ReaderTheme) -> Unit = {},
    onSelectReaderViewMode: (PdfViewMode) -> Unit = {},
    onSelectReaderFitMode: (PdfFitMode) -> Unit = {},
    onSelectReaderInvertMode: (PdfInvertMode) -> Unit = {},
    onChangeReaderWarmth: (Float) -> Unit = {},
    onSelectReaderDoubleTapZoom: (Float) -> Unit = {},
    onToggleReaderTapZones: (Boolean) -> Unit = {},
    onToggleReaderInvertDark: (Boolean) -> Unit = {},
    onToggleReaderKeepScreenOn: (Boolean) -> Unit = {},
    onMoveMenuShortcut: (MenuShortcutId, Int) -> Unit = { _, _ -> },
    onToggleMenuShortcut: (MenuShortcutId) -> Unit = {},
    onResetMenuShortcuts: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSearchBooksInDatabase: (String) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSubmitDatabaseSearch: (String) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onSelectBook: (Book) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onQuickReadBook: (Book) -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onOpenBrowseWithQuery: (String) -> Unit = {},
    crashLogCount: Int = 0,
    onOpenCrashLogs: () -> Unit = {},
    openAppearanceToken: Int = 0,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val session = state.prefs.session
    val profile = state.userProfile

    var activeBranch by remember { mutableStateOf<SettingsBranch?>(null) }
    var settingsQuery by remember { mutableStateOf("") }

    LaunchedEffect(openAppearanceToken) {
        if (openAppearanceToken > 0) {
            activeBranch = SettingsBranch.APPEARANCE
        }
    }

    BackHandler(enabled = activeBranch != null) {
        activeBranch = null
    }

    val invertSummary = when (state.prefs.readerInvertMode) {
        PdfInvertMode.OFF -> if (isBn) "ইনভার্সন বন্ধ" else "Inversion Off"
        PdfInvertMode.SMART -> if (isBn) "স্মার্ট ডার্ক" else "Smart Dark"
        PdfInvertMode.CLASSIC -> if (isBn) "ক্লাসিক ডার্ক" else "Classic Dark"
    }
    val viewModeSummary = when (state.prefs.readerViewMode) {
        PdfViewMode.CONTINUOUS -> if (isBn) "স্ক্রল" else "Scroll"
        PdfViewMode.SINGLE -> if (isBn) "এক পাতা" else "Single"
        PdfViewMode.SPREAD -> if (isBn) "২-পাতা" else "Spread"
    }
    val langSummary = when (state.prefs.langSetting) {
        AppLangSetting.SYSTEM -> if (isBn) "সিস্টেম ডিফল্ট" else "System Default"
        AppLangSetting.EN -> "English"
        AppLangSetting.BN -> "বাংলা"
    }
    val cacheSummary = buildString {
        val totalSavedAndStream = state.cachedPdfBytes + state.streamCacheBytes
        val cachedCount = state.cachedPdfIds.size
        append(Formatters.number(cachedCount, bnDigits))
        append(if (isBn) "টি বই" else if (cachedCount == 1) " book" else " books")
        val sizeStr = Formatters.fileSize(totalSavedAndStream, bnDigits)
        if (sizeStr.isNotBlank()) {
            append(" · ")
            append(sizeStr)
        }
    }
    val accountSummary = if (session == null) {
        if (isBn) "সাইন ইন করা নেই" else "Not signed in"
    } else {
        profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: session.email
    }
    val aboutSummary = if (state.appUpdateInfo?.isUpdateAvailable == true) {
        if (isBn) "আপডেট পাওয়া গেছে · v${state.appUpdateInfo.latestVersionName}" else "Update ready · v${state.appUpdateInfo.latestVersionName}"
    } else {
        "v${BuildConfig.VERSION_NAME}"
    }

    val personalizationBranches = remember(
        isBn,
        langSummary,
        state.prefs.themeSetting,
        state.prefs.palette,
        state.prefs.bottomNavGlassStyle,
    ) {
        val themeLabel = when (state.prefs.themeSetting) {
            AppThemeSetting.SYSTEM -> if (isBn) "সিস্টেম" else "System"
            AppThemeSetting.LIGHT -> if (isBn) "লাইট" else "Light"
            AppThemeSetting.DARK -> if (isBn) "ডার্ক" else "Dark"
        }
        val moodMatch = BOOOQD_MOOD_PRESETS.firstOrNull { it.palette == state.prefs.palette }
        val moodOrPalette = if (moodMatch != null) {
            if (isBn) moodMatch.labelBn else moodMatch.labelEn
        } else {
            state.prefs.palette.name.lowercase().replaceFirstChar { it.uppercase() }
        }
        val glassLabel = when (state.prefs.bottomNavGlassStyle) {
            BottomNavGlassStyle.TRANSPARENT -> if (isBn) "ক্লিয়ার (iOS)" else "Clear (iOS)"
            BottomNavGlassStyle.BLUR -> if (isBn) "ব্লার (One UI)" else "Blur (One UI)"
        }
        listOf(
            SettingsBranchSpec(
                branch = SettingsBranch.APPEARANCE,
                titleEn = "Theme",
                titleBn = "থিম",
                subtitle = "$themeLabel · $moodOrPalette · $glassLabel",
                icon = Icons.Rounded.Palette,
                iconBg = Color(0xFF7C3AED),
                keywords = listOf(
                    "mode", "check-in", "checkin", "theme", "appearance", "dark", "light",
                    "palette", "color", "mood", "frosted", "glass", "clear", "blur", "ios", "one ui",
                    "মোড", "চেক-ইন", "থিম", "মুড", "ফ্রস্টেড", "গ্লাস",
                ),
            ),
            SettingsBranchSpec(
                branch = SettingsBranch.FEEDS,
                titleEn = "Feeds",
                titleBn = "ফিড",
                subtitle = if (isBn) "হোম ও এক্সপ্লোর" else "Layout & shortcuts",
                icon = Icons.Rounded.DashboardCustomize,
                iconBg = Color(0xFF0284C7),
                keywords = listOf("feed", "home", "explore", "library", "shortcut", "menu"),
            ),
            SettingsBranchSpec(
                branch = SettingsBranch.LANGUAGE,
                titleEn = "Language",
                titleBn = "ভাষা",
                subtitle = langSummary,
                icon = Icons.Rounded.Translate,
                iconBg = Color(0xFF0D9488),
                keywords = listOf("language", "english", "bengali", "bangla", "numerals", "digits"),
            ),
        )
    }

    val readingAndStorageBranches = remember(invertSummary, viewModeSummary, cacheSummary) {
        listOf(
            SettingsBranchSpec(
                branch = SettingsBranch.READER,
                titleEn = "Reader",
                titleBn = "রিডার",
                subtitle = "$invertSummary · $viewModeSummary",
                icon = Icons.Rounded.AutoStories,
                iconBg = Color(0xFFD97706),
                keywords = listOf("pdf", "reader", "invert", "smart dark", "warm", "tint", "zoom", "tap", "screen", "awake", "sepia", "রিডার", "ইনভার্ট", "জুম"),
            ),
            SettingsBranchSpec(
                branch = SettingsBranch.STORAGE,
                titleEn = "Storage",
                titleBn = "স্টোরেজ",
                subtitle = cacheSummary,
                icon = Icons.Rounded.Storage,
                iconBg = Color(0xFF059669),
                keywords = listOf("storage", "cache", "offline", "clear", "space", "download", "open with", "share", "default", "external", "স্টোরেজ", "ক্যাশ", "অফলাইন", "ওপেন", "শেয়ার"),
            ),
        )
    }

    val accountAndAppBranches = remember(accountSummary, aboutSummary) {
        listOf(
            SettingsBranchSpec(
                branch = SettingsBranch.ACCOUNT,
                titleEn = "Account",
                titleBn = "অ্যাকাউন্ট",
                subtitle = accountSummary,
                icon = Icons.Rounded.Person,
                iconBg = Color(0xFF2563EB),
                keywords = listOf("account", "profile", "sign in", "sign out", "username", "handle", "bio", "অ্যাকাউন্ট", "প্রোফাইল", "ইউজারনেম"),
            ),
            SettingsBranchSpec(
                branch = SettingsBranch.ABOUT,
                titleEn = "Updates & About",
                titleBn = "আপডেট ও অ্যাপ তথ্য",
                subtitle = aboutSummary,
                icon = Icons.Rounded.Info,
                iconBg = Color(0xFF475569),
                keywords = listOf("update", "version", "about", "privacy", "terms", "dmca", "legal", "website", "আপডেট", "সংস্করণ", "তথ্য"),
            ),
        )
    }

    val allBranches = remember(personalizationBranches, readingAndStorageBranches, accountAndAppBranches) {
        personalizationBranches + readingAndStorageBranches + accountAndAppBranches
    }
    val qNorm = settingsQuery.trim().lowercase()
    val themeKeywords = remember {
        listOf(
            "theme", "appearance", "dark", "light", "oled", "palette",
            "color", "accent", "mood", "tone", "tinted", "vivid",
            "থিম", "ডার্ক", "কালার", "মুড", "আভা",
        )
    }
    val matchesInlineTheme = remember(qNorm, themeKeywords) {
        qNorm.isNotEmpty() && themeKeywords.any { kw ->
            kw.contains(qNorm) || (qNorm.length >= 3 && qNorm.contains(kw))
        }
    }
    val uploadAnimationKeywords = remember {
        listOf(
            "upload", "cloud", "heart", "animation", "choreography",
            "cover", "white", "আপলোড", "মেঘ", "অ্যানিমেশন",
        )
    }
    val matchesUploadAnimation = remember(qNorm, uploadAnimationKeywords) {
        qNorm.isNotEmpty() && uploadAnimationKeywords.any { kw ->
            kw.contains(qNorm) || (qNorm.length >= 3 && qNorm.contains(kw))
        }
    }
    val crashKeywords = remember {
        listOf(
            "crash", "log", "logs", "bug", "error", "diagnostic", "stacktrace",
            "ক্র্যাশ", "লগ", "সমস্যা", "ত্রুটি",
        )
    }
    val matchesCrashLogs = remember(qNorm, crashKeywords) {
        qNorm.isNotEmpty() && crashKeywords.any { kw ->
            kw.contains(qNorm) || (qNorm.length >= 3 && qNorm.contains(kw))
        }
    }
    val filteredMatches = remember(qNorm, allBranches) {
        if (qNorm.isEmpty()) emptyList()
        else allBranches.filter { spec ->
            spec.titleEn.lowercase().contains(qNorm) ||
                spec.titleBn.lowercase().contains(qNorm) ||
                spec.subtitle.lowercase().contains(qNorm) ||
                spec.keywords.any { it.contains(qNorm) }
        }
    }

    AnimatedContent(
        targetState = activeBranch,
        transitionSpec = {
            if (targetState != null) {
                (slideInHorizontally(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { it / 3 } +
                    fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(200)) { -it / 5 } + fadeOut(tween(140)))
            } else {
                (slideInHorizontally(tween(240, easing = BoooqdMotion.EmphasizedDecelerateEasing)) { -it / 3 } +
                    fadeIn(tween(180))) togetherWith
                    (slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(140)))
            }
        },
        label = "settings_tree_navigation",
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
    ) { branch ->
        if (branch == null) {
            val rootListState = rememberLazyListState()
            val scrolledOffset by remember {
                derivedStateOf {
                    rootListState.firstVisibleItemIndex * 240 + rootListState.firstVisibleItemScrollOffset
                }
            }
            LaunchedEffect(scrolledOffset, isBn, state.activeTab) {
                if (state.activeTab == OpenShelfTab.SETTINGS) {
                    scrollCollapse?.reportScroll(
                        OpenShelfTab.SETTINGS,
                        if (isBn) "সেটিংস" else "Settings",
                        (scrolledOffset / 240f).coerceIn(0f, 1f),
                    )
                }
            }

            LazyColumn(
                state = rootListState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 12.dp,
                    bottom = boooqdBottomNavClearance(),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(key = "settings_root_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (isBn) "সেটিংস" else "Settings",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "থিম, রিডার, স্টোরেজ ও অ্যাপ পছন্দ" else "Customize your reading, theme & app experience",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Compact Account Banner Card
                item(key = "settings_account_hero") {
                    val displayName = profile?.displayName ?: session?.displayName ?: if (isBn) "boooqd অ্যাকাউন্ট" else "boooqd Account"
                    val sub = if (session == null) {
                        if (isBn) "সাইন ইন করুন ও লাইব্রেরি সিঙ্ক করুন" else "Sign in to sync your shelf & handle"
                    } else {
                        "$accountSummary · ${if (isBn) "প্রোফাইল পরিচালনা করুন" else "Manage profile"}"
                    }
                    BoooqdGlassSurface(
                        onClick = {
                            if (session == null) onOpenAuth() else activeBranch = SettingsBranch.ACCOUNT
                        },
                        shape = RoundedCornerShape(22.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_account_hero_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (session == null) {
                                        Icon(
                                            Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    } else {
                                        Text(
                                            text = displayName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Group 1: Preferences (Appearance, Feeds, Language)
                item(key = "settings_group_preferences") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsGroupSectionLabel(if (isBn) "পছন্দসমূহ" else "PREFERENCES")
                        SettingsBranchGroupCard(
                            specs = personalizationBranches,
                            isBn = isBn,
                            onSelectBranch = { activeBranch = it },
                        )
                    }
                }

                // Group 2: Reading & Storage
                item(key = "settings_group_reading") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsGroupSectionLabel(if (isBn) "রিডিং ও স্টোরেজ" else "READING & STORAGE")
                        SettingsBranchGroupCard(
                            specs = readingAndStorageBranches,
                            isBn = isBn,
                            onSelectBranch = { activeBranch = it },
                        )
                    }
                }

                // Group 3: App & Support
                item(key = "settings_group_account_info") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsGroupSectionLabel(if (isBn) "অ্যাপ ও সহায়তা" else "APP & SUPPORT")
                        SettingsBranchGroupCard(
                            specs = accountAndAppBranches,
                            isBn = isBn,
                            onSelectBranch = { activeBranch = it },
                        )
                        SettingsCrashLogsCard(
                            crashLogCount = crashLogCount,
                            isBn = isBn,
                            useBnDigits = bnDigits,
                            onOpenCrashLogs = onOpenCrashLogs,
                        )
                    }
                }

                // Optional Admin Console shortcut for moderators
                if (session != null && profile?.isAdminOrMod == true) {
                    item(key = "settings_admin_shortcut") {
                        BoooqdGlassSurface(
                            onClick = onOpenAdmin,
                            shape = RoundedCornerShape(22.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_branch_admin"),
                        ) {
                            SettingsCategoryRow(
                                title = if (isBn) "মডারেশন কনসোল" else "Moderation Console",
                                subtitle = if (isBn) "পেন্ডিং বই ও রিপোর্ট" else "Pending uploads & reports",
                                icon = Icons.Rounded.AdminPanelSettings,
                                iconBg = Color(0xFFDC2626),
                                onClick = onOpenAdmin,
                            )
                        }
                    }
                }
            }
        } else {
            val branchSpec = allBranches.first { it.branch == branch }
            val branchTitle = if (isBn) branchSpec.titleBn else branchSpec.titleEn
            val subListState = rememberLazyListState()
            val subScrolledOffset by remember {
                derivedStateOf {
                    subListState.firstVisibleItemIndex * 240 + subListState.firstVisibleItemScrollOffset
                }
            }
            LaunchedEffect(subScrolledOffset, branchTitle, state.activeTab) {
                if (state.activeTab == OpenShelfTab.SETTINGS) {
                    scrollCollapse?.reportScroll(
                        OpenShelfTab.SETTINGS,
                        branchTitle,
                        (subScrolledOffset / 240f).coerceIn(0f, 1f),
                    )
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Sticky Sub-Settings Back Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                ) {
                    IconButton(
                        onClick = { activeBranch = null },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_sub_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isBn) "ফিরে যান" else "Back to Settings",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = branchTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (isBn) "সেটিংস / $branchTitle" else "Settings / $branchTitle",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (branch == SettingsBranch.APPEARANCE) {
                    val glass = LocalBoooqdGlass.current
                    NavBarLivePreviewStage(
                        navPrefs = state.prefs.bottomNavPrefs,
                        isDark = glass.isDark,
                        isBn = isBn,
                        accentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }

                LazyColumn(
                    state = subListState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = boooqdBottomNavClearance(),
                    ),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    item(key = "branch_content_${branch.name}") {
                        when (branch) {
                            SettingsBranch.ACCOUNT -> AccountSettingsBranch(
                                state = state,
                                isBn = isBn,
                                onOpenAuth = onOpenAuth,
                                onSignOut = onSignOut,
                                onUpdateProfile = onUpdateProfile,
                                onOpenAdmin = onOpenAdmin,
                            )
                            SettingsBranch.APPEARANCE -> Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AppearanceSettingsBranch(
                                    state = state,
                                    isBn = isBn,
                                    onOpenMoodModal = onOpenMoodModal,
                                    onSelectMoodPreset = onSelectMoodPreset,
                                    onSelectTheme = onSelectTheme,
                                    onSelectPalette = onSelectPalette,
                                    onSelectColorTone = onSelectColorTone,
                                    onSelectBottomNavGlassStyle = onSelectBottomNavGlassStyle,
                                    onChangeGlassFrostLevel = onChangeGlassFrostLevel,
                                    onUpdateBottomNavPrefs = onUpdateBottomNavPrefs,
                                    onResetBottomNavPrefs = onResetBottomNavPrefs,
                                )
                                UploadAnimationPreferenceCard(
                                    enabled = state.prefs.uploadCloudAnimationEnabled,
                                    isBn = isBn,
                                    onToggle = onToggleUploadCloudAnimation,
                                )
                            }
                            SettingsBranch.READER -> ReaderSettingsBranch(
                                state = state,
                                isBn = isBn,
                                onSelectReaderTheme = onSelectReaderTheme,
                                onSelectReaderViewMode = onSelectReaderViewMode,
                                onSelectReaderFitMode = onSelectReaderFitMode,
                                onSelectReaderInvertMode = { mode ->
                                    onSelectReaderInvertMode(mode)
                                    onToggleReaderInvertDark(mode != PdfInvertMode.OFF)
                                },
                                onChangeReaderWarmth = onChangeReaderWarmth,
                                onSelectReaderDoubleTapZoom = onSelectReaderDoubleTapZoom,
                                onToggleReaderTapZones = onToggleReaderTapZones,
                                onToggleReaderKeepScreenOn = onToggleReaderKeepScreenOn,
                            )
                            SettingsBranch.FEEDS -> FeedsSettingsBranch(
                                state = state,
                                isBn = isBn,
                                bnDigits = bnDigits,
                                onSelectHeroMode = onSelectHeroMode,
                                onToggleHomeAnnouncements = onToggleHomeAnnouncements,
                                onMoveHomeFeedSection = onMoveHomeFeedSection,
                                onToggleHomeFeedSection = onToggleHomeFeedSection,
                                onResetHomeFeed = onResetHomeFeed,
                                onMoveExploreFeedSection = onMoveExploreFeedSection,
                                onToggleExploreFeedSection = onToggleExploreFeedSection,
                                onResetExploreFeed = onResetExploreFeed,
                                onSelectFeedLangFilter = onSelectFeedLangFilter,
                                onSelectDefaultBrowseSort = onSelectDefaultBrowseSort,
                                onTogglePreferredCategory = onTogglePreferredCategory,
                                onClearPreferredCategories = onClearPreferredCategories,
                                onMoveLibraryFeedSection = onMoveLibraryFeedSection,
                                onToggleLibraryFeedSection = onToggleLibraryFeedSection,
                                onResetLibraryFeed = onResetLibraryFeed,
                                onMoveMenuShortcut = onMoveMenuShortcut,
                                onToggleMenuShortcut = onToggleMenuShortcut,
                                onResetMenuShortcuts = onResetMenuShortcuts,
                            )
                            SettingsBranch.LANGUAGE -> LanguageSettingsBranch(
                                state = state,
                                isBn = isBn,
                                onSelectLangSetting = onSelectLangSetting,
                                onToggleBengaliDigits = onToggleBengaliDigits,
                            )
                            SettingsBranch.STORAGE -> StorageSettingsBranch(
                                state = state,
                                isBn = isBn,
                                bnDigits = bnDigits,
                                onClearStreamCache = onClearStreamCache,
                                onClearOfflineDownloads = onClearOfflineDownloads,
                                onSelectOpenWithFilePref = onSelectOpenWithFilePref,
                                onSelectShareToFilePref = onSelectShareToFilePref,
                            )
                            SettingsBranch.ABOUT -> UpdatesAndAboutBranch(
                                state = state,
                                isBn = isBn,
                                crashLogCount = crashLogCount,
                                onOpenCrashLogs = onOpenCrashLogs,
                                onCheckForUpdate = onCheckForUpdate,
                                onOpenUpdateDialog = onOpenUpdateDialog,
                                onOpenLegal = onOpenLegal,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 6.dp),
    )
}

@Composable
private fun SettingsBranchGroupCard(
    specs: List<SettingsBranchSpec>,
    isBn: Boolean,
    onSelectBranch: (SettingsBranch) -> Unit,
) {
    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        enableBorderBeam = true,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            specs.forEachIndexed { idx, spec ->
                SettingsCategoryRow(
                    title = if (isBn) spec.titleBn else spec.titleEn,
                    subtitle = spec.subtitle,
                    icon = spec.icon,
                    iconBg = spec.iconBg,
                    modifier = Modifier.testTag("settings_branch_${spec.branch.name.lowercase()}"),
                    onClick = { onSelectBranch(spec.branch) },
                )
                if (idx < specs.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(start = 66.dp, end = 16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsCategoryRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = iconBg.copy(alpha = 0.16f),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconBg,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun UploadAnimationPreferenceCard(
    enabled: Boolean,
    isBn: Boolean,
    onToggle: (Boolean) -> Unit,
) {
    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_upload_cloud_animation_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle(!enabled) }
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            val iconBg = Color(0xFF6366F1)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.CloudUpload,
                        contentDescription = null,
                        tint = iconBg,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "মেঘ-হৃদয় আপলোড অ্যানিমেশন" else "Cloud Heart Upload Animation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (isBn) {
                        "আপলোডের সময় ৩-মেঘের হৃদয় ও ভাসমান সাদা বইয়ের দৃশ্য দেখান"
                    } else {
                        "Show 3-cloud heart & floating white book during upload"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AnimatedStretchSwitch(
                checked = enabled,
                onCheckedChange = onToggle,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("settings_upload_cloud_animation_switch"),
            )
        }
    }
}

@Composable
private fun SettingsCrashLogsCard(
    crashLogCount: Int,
    isBn: Boolean,
    useBnDigits: Boolean,
    onOpenCrashLogs: () -> Unit,
) {
    val hasCrash = crashLogCount > 0
    val iconBg = if (hasCrash) MaterialTheme.colorScheme.error else Color(0xFF0284C7)
    val countLabel = Formatters.number(crashLogCount, useBnDigits)

    BoooqdGlassSurface(
        onClick = onOpenCrashLogs,
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_crash_logs_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = iconBg.copy(alpha = 0.16f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.BugReport,
                        contentDescription = null,
                        tint = iconBg,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) "ক্র্যাশ লগ ও ডায়াগনস্টিকস" else "Crash Logs & Diagnostics",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        hasCrash && isBn -> "$countLabel টি সেভড রিপোর্ট · স্ট্যাক ট্রেস দেখুন বা শেয়ার করুন"
                        hasCrash -> "$countLabel saved report(s) · View, copy or share stack traces"
                        isBn -> "অ্যাপ ক্র্যাশ হলে স্বয়ংক্রিয়ভাবে এখানে সেভ হবে"
                        else -> "Auto-captured locally if the app ever crashes"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (hasCrash) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

