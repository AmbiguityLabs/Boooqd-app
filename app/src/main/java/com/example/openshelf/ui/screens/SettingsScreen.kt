package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.engine.rust.NativeRustPdfBridge
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.text.input.ImeAction
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.DissolvingSearchInput
import com.example.openshelf.ui.components.ExploreFeedConfiguratorCard
import com.example.openshelf.ui.components.HomeFeedConfiguratorCard
import com.example.openshelf.ui.components.LibraryFeedConfiguratorCard
import com.example.openshelf.ui.components.MenuShortcutsConfiguratorCard
import com.example.openshelf.ui.components.ReaderDefaultsSettingsCard
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.components.boooqdOrganicShimmer

private enum class SettingsCategoryFilter { ALL, FEEDS, READER, APPEARANCE, ACCOUNT }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: OpenShelfUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenMoodModal: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenLegal: (LegalDocKind) -> Unit,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onClearPdfCache: () -> Unit,
    onCheckForUpdate: () -> Unit = {},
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
    onToggleReaderInvertDark: (Boolean) -> Unit = {},
    onToggleReaderKeepScreenOn: (Boolean) -> Unit = {},
    onMoveMenuShortcut: (MenuShortcutId, Int) -> Unit = { _, _ -> },
    onToggleMenuShortcut: (MenuShortcutId) -> Unit = {},
    onResetMenuShortcuts: () -> Unit = {},
    onSearchBooksInDatabase: (String) -> Unit = {},
    onSubmitDatabaseSearch: (String) -> Unit = {},
    onSelectBook: (Book) -> Unit = {},
    onQuickReadBook: (Book) -> Unit = {},
    onOpenBrowseWithQuery: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val session = state.prefs.session
    val profile = state.userProfile

    var showEditAccountDialog by remember { mutableStateOf(false) }
    var enginesExpanded by remember { mutableStateOf(false) }
    var settingsQuery by remember { mutableStateOf("") }
    var showDbSearchCard by remember { mutableStateOf(false) }
    var selectedGroup by remember { mutableStateOf(SettingsCategoryFilter.ALL) }

    val qNorm = settingsQuery.trim().lowercase()
    fun matches(group: SettingsCategoryFilter, vararg keywords: String): Boolean {
        val groupOk = selectedGroup == SettingsCategoryFilter.ALL || selectedGroup == group
        if (!groupOk) return false
        if (qNorm.isEmpty()) return true
        return keywords.any { it.contains(qNorm) }
    }

    val showAccount = matches(SettingsCategoryFilter.ACCOUNT, "account", "sign", "profile", "handle", "username", "অ্যাকাউন্ট", "ইউজারনেম", "সাইন")
    val showHomeFeed = matches(SettingsCategoryFilter.FEEDS, "feed", "home", "hero", "top", "announcement", "order", "ফিড", "হোম", "পোস্টার", "ঘোষণা")
    val showExploreFeed = matches(SettingsCategoryFilter.FEEDS, "feed", "explore", "discover", "language", "sort", "topic", "category", "author", "booklist", "এক্সপ্লোর", "ফিড", "ভাষা", "বিষয়")
    val showLibraryFeed = matches(SettingsCategoryFilter.FEEDS, "feed", "library", "tab", "bookmark", "history", "upload", "লাইব্রেরি", "ট্যাব", "বুকলিস্ট")
    val showMenuShortcuts = matches(SettingsCategoryFilter.FEEDS, "menu", "shortcut", "drawer", "sidebar", "three", "dots", "মেনু", "শর্টকাট", "ড্রয়ার")
    val showReader = matches(SettingsCategoryFilter.READER, "reader", "pdf", "paper", "sepia", "dark", "invert", "screen", "fit", "page", "রিডার", "পৃষ্ঠা", "থিম")
    val showAppearance = matches(SettingsCategoryFilter.APPEARANCE, "theme", "appearance", "palette", "color", "mood", "oled", "surface", "থিম", "কালার", "মুড")
    val showLanguage = matches(SettingsCategoryFilter.APPEARANCE, "language", "bengali", "english", "digits", "numeral", "ভাষা", "বাংলা", "সংখ্যা")
    val showCache = matches(SettingsCategoryFilter.READER, "cache", "offline", "storage", "pdf", "clear", "ক্যাশ", "অফলাইন")
    val showAbout = matches(SettingsCategoryFilter.ACCOUNT, "about", "web", "rust", "engine", "update", "version", "legal", "privacy", "dmca", "terms", "আপডেট", "ভার্সন", "নীতিমালা")

    val hasAnySection = showAccount || showHomeFeed || showExploreFeed || showLibraryFeed || showMenuShortcuts || showReader || showAppearance || showLanguage || showCache || showAbout

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction, isBn) {
        scrollCollapse?.reportScroll(
            OpenShelfTab.SETTINGS,
            if (isBn) "সেটিংস" else "Settings",
            collapseFraction,
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = boooqdBottomNavClearance(108.dp)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = if (isBn) "সেটিংস ও ফিড স্টুডিও" else "Settings & Feed Studio",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .padding(end = 6.dp),
                    ) {
                        DissolvingSearchInput(
                            query = settingsQuery,
                            onQueryChange = { q ->
                                settingsQuery = q
                                if (q.isNotBlank()) showDbSearchCard = true
                                onSearchBooksInDatabase(q)
                            },
                            placeholder = if (isBn) "বই খুঁজছেন?" else "Finding out books?",
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(start = 14.dp, end = 8.dp)
                                        .size(18.dp),
                                )
                            },
                            imeAction = ImeAction.Search,
                            onSubmit = {
                                showDbSearchCard = true
                                onSubmitDatabaseSearch(settingsQuery)
                            },
                            testTagName = "settings_search_input",
                            modifier = Modifier.weight(1f),
                        )
                        if (settingsQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    settingsQuery = ""
                                    showDbSearchCard = false
                                    onSearchBooksInDatabase("")
                                },
                                modifier = Modifier
                                    .size(36.dp)
                                    .minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isBn) "মুছুন" else "Clear search",
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = {
                                showDbSearchCard = true
                                onSubmitDatabaseSearch(settingsQuery)
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .height(36.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_search_submit_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = if (isBn) "বই খুঁজুন" else "Search books",
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isBn) "খুঁজুন" else "Search",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsCategoryFilter.entries.forEach { cat ->
                        val label = when (cat) {
                            SettingsCategoryFilter.ALL -> if (isBn) "সব" else "All"
                            SettingsCategoryFilter.FEEDS -> if (isBn) "ফিড ও মেনু" else "Feeds & Menu"
                            SettingsCategoryFilter.READER -> if (isBn) "রিডার" else "Reader"
                            SettingsCategoryFilter.APPEARANCE -> if (isBn) "থিম ও ভাষা" else "Look & Lang"
                            SettingsCategoryFilter.ACCOUNT -> if (isBn) "অ্যাকাউন্ট" else "Account"
                        }
                        FilterChip(
                            selected = selectedGroup == cat,
                            onClick = { selectedGroup = cat },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(label) },
                            modifier = Modifier.testTag("settings_filter_${cat.name.lowercase()}"),
                        )
                    }
                }
            }
        }

        if (showDbSearchCard || qNorm.isNotEmpty()) {
            item(key = "settings_db_books") {
                val dbBooks = state.spotlightResults
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tone = BoooqdGlassTone.SHEET,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_db_book_results_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "ডেটাবেস থেকে বই" else "Books from Database",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (state.isSpotlightSearching) {
                                    ShimmerSweepText(
                                        text = if (isBn) "ডেটাবেস অনুসন্ধান চলছে..." else "Querying database...",
                                        style = MaterialTheme.typography.labelSmall,
                                        baseColor = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Text(
                                        text = if (qNorm.isEmpty()) {
                                            if (isBn) "${Formatters.number(dbBooks.size, bnDigits)} টি বই পাওয়া গেছে"
                                            else "${dbBooks.size} books returned"
                                        } else {
                                            if (isBn) "\"$settingsQuery\" — ${Formatters.number(dbBooks.size, bnDigits)} টি ফলাফল"
                                            else "${dbBooks.size} books matching \"$settingsQuery\""
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TextButton(
                                    onClick = { onOpenBrowseWithQuery(settingsQuery.trim()) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(if (isBn) "ক্যাটালগ" else "Catalog")
                                    Spacer(Modifier.width(3.dp))
                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                }
                                if (qNorm.isEmpty()) {
                                    IconButton(
                                        onClick = { showDbSearchCard = false },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        when {
                            state.isSpotlightSearching && dbBooks.isEmpty() -> {
                                repeat(3) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 36.dp, height = 50.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(glass.cardSubtleBg)
                                                .boooqdOrganicShimmer(),
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.7f)
                                                    .height(13.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(glass.cardSubtleBg)
                                                    .boooqdOrganicShimmer(),
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.45f)
                                                    .height(10.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(glass.cardSubtleBg)
                                                    .boooqdOrganicShimmer(),
                                            )
                                        }
                                    }
                                }
                            }
                            dbBooks.isEmpty() -> {
                                Text(
                                    text = if (isBn) "ডেটাবেসে কোনো মিল পাওয়া যায়নি।" else "No matching books found in the database.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp),
                                )
                            }
                            else -> {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dbBooks.take(8).forEach { book ->
                                        BoooqdGlassSurface(
                                            onClick = { onSelectBook(book) },
                                            shape = RoundedCornerShape(14.dp),
                                            tone = BoooqdGlassTone.SUBTLE,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            ) {
                                                BookCoverVisual(
                                                    book = book,
                                                    modifier = Modifier.width(36.dp),
                                                    cornerRadius = 5.dp,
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
                                                BoooqdGlassSurface(
                                                    onClick = { onQuickReadBook(book) },
                                                    shape = CircleShape,
                                                    tone = BoooqdGlassTone.ORB,
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .minimumInteractiveComponentSize(),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.AutoStories,
                                                            contentDescription = if (isBn) "দ্রুত পড়ুন" else "Quick Read",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(18.dp),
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

        if (!hasAnySection) {
            item(key = "settings_no_match") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isBn) "কোনো সেটিংস পাওয়া যায়নি" else "No matching settings found",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Button(
                            onClick = {
                                settingsQuery = ""
                                selectedGroup = SettingsCategoryFilter.ALL
                            },
                            shape = CircleShape,
                        ) {
                            Text(if (isBn) "সব দেখুন" else "Reset Filter")
                        }
                    }
                }
            }
        }

        // Self-Configurable Feeds (Home, Explore, Library)
        if (showHomeFeed) {
            item(key = "settings_home_feed") {
                HomeFeedConfiguratorCard(
                    feedPrefs = state.prefs.feedPrefs,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onHeroModeChange = onSelectHeroMode,
                    onToggleAnnouncements = onToggleHomeAnnouncements,
                    onMoveSection = onMoveHomeFeedSection,
                    onToggleSection = onToggleHomeFeedSection,
                    onReset = onResetHomeFeed,
                )
            }
        }
        if (showExploreFeed) {
            item(key = "settings_explore_feed") {
                ExploreFeedConfiguratorCard(
                    feedPrefs = state.prefs.feedPrefs,
                    categories = state.categories,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onMoveSection = onMoveExploreFeedSection,
                    onToggleSection = onToggleExploreFeedSection,
                    onSelectLangFilter = onSelectFeedLangFilter,
                    onSelectDefaultSort = onSelectDefaultBrowseSort,
                    onTogglePreferredCategory = onTogglePreferredCategory,
                    onClearPreferredCategories = onClearPreferredCategories,
                    onReset = onResetExploreFeed,
                )
            }
        }
        if (showLibraryFeed) {
            item(key = "settings_library_feed") {
                LibraryFeedConfiguratorCard(
                    feedPrefs = state.prefs.feedPrefs,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onMoveSection = onMoveLibraryFeedSection,
                    onToggleSection = onToggleLibraryFeedSection,
                    onReset = onResetLibraryFeed,
                )
            }
        }
        if (showMenuShortcuts) {
            item(key = "settings_menu_shortcuts") {
                MenuShortcutsConfiguratorCard(
                    feedPrefs = state.prefs.feedPrefs,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onMoveShortcut = onMoveMenuShortcut,
                    onToggleShortcut = onToggleMenuShortcut,
                    onReset = onResetMenuShortcuts,
                )
            }
        }

        // Reader Defaults
        if (showReader) {
            item(key = "settings_reader_defaults") {
                ReaderDefaultsSettingsCard(
                    readerTheme = state.prefs.readerTheme,
                    viewMode = state.prefs.readerViewMode,
                    fitMode = state.prefs.readerFitMode,
                    invertDark = state.prefs.readerInvertDark,
                    keepScreenOn = state.prefs.readerKeepScreenOn,
                    isBn = isBn,
                    onSelectReaderTheme = onSelectReaderTheme,
                    onSelectViewMode = onSelectReaderViewMode,
                    onSelectFitMode = onSelectReaderFitMode,
                    onToggleInvertDark = onToggleReaderInvertDark,
                    onToggleKeepScreenOn = onToggleReaderKeepScreenOn,
                )
            }
        }

        // Account & Username Setup
        if (showAccount) {
            item(key = "settings_account") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (session == null) {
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
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "অ্যাকাউন্ট" else "Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "সিঙ্ক ও আপলোড করতে সাইন ইন করুন" else "Sign in to sync your shelf & handle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onOpenAuth,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("settings_signin_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "সাইন ইন" else "Sign In")
                        }
                    }
                } else {
                    val displayName = profile?.displayName ?: session.displayName
                    val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: if (isBn) "ইউজারনেম সেট করা হয়নি" else "No @username set yet"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEditAccountDialog = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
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
                                text = "$handle · ${session.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = { showEditAccountDialog = true },
                            shape = CircleShape,
                            color = glass.orbBg,
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("settings_edit_username_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isBn) "ইউজারনেম" else "Handle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
            }
        }

        // 2. Appearance, Color Palette (moved here from header & profile!) & Mood Check-In
        if (showAppearance) {
            item(key = "settings_appearance") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (isBn) "থিম ও কালার প্যালেট" else "Appearance & Palette",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            onClick = onOpenMoodModal,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.testTag("settings_mood_checkin_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Mood,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (isBn) "মুড" else "Mood",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeSetting.entries.forEach { mode ->
                            val label = when (mode) {
                                AppThemeSetting.SYSTEM -> if (isBn) "সিস্টেম" else "System"
                                AppThemeSetting.LIGHT -> if (isBn) "লাইট" else "OLED White"
                                AppThemeSetting.DARK -> if (isBn) "ডার্ক" else "OLED Black"
                            }
                            FilterChip(
                                selected = state.prefs.themeSetting == mode,
                                onClick = { onSelectTheme(mode) },
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(label) },
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val swatches = listOf(
                            BrandPalette.EVERGREEN to Color(0xFF0F5E54),
                            BrandPalette.COBALT to Color(0xFF0369A1),
                            BrandPalette.INDIGO to Color(0xFF364FC7),
                            BrandPalette.PLUM to Color(0xFF6D28D9),
                            BrandPalette.CRIMSON to Color(0xFF9F1239),
                            BrandPalette.AMBER to Color(0xFFB45309),
                            BrandPalette.ROSE to Color(0xFFBE185D),
                            BrandPalette.EMERALD to Color(0xFF15803D),
                        )
                        swatches.forEach { (pal, swatchColor) ->
                            val selected = state.prefs.palette == pal
                            val swatchInteraction = remember(pal) { MutableInteractionSource() }
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .boooqdPressScale(swatchInteraction)
                                    .minimumInteractiveComponentSize()
                                    .size(46.dp)
                                    .scale(if (selected) 1.08f else 0.96f)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) swatchColor.copy(alpha = 0.22f) else Color.Transparent,
                                    )
                                    .clickable(
                                        interactionSource = swatchInteraction,
                                        indication = null,
                                    ) { onSelectPalette(pal) }
                                    .testTag("settings_palette_${pal.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor),
                                ) {
                                    AnimatedSuccessCheck(
                                        visible = selected,
                                        size = 20.dp,
                                        accentColor = Color.White,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (isBn) "পটভূমির আভা" else "Surface Atmosphere",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorTone.entries.forEach { tone ->
                            val label = when (tone) {
                                ColorTone.NEUTRAL -> if (isBn) "পিওর OLED" else "Pure OLED"
                                ColorTone.TINTED -> if (isBn) "হালকা আভা" else "Tinted"
                                ColorTone.VIVID -> if (isBn) "উজ্জ্বল আভা" else "Vivid"
                            }
                            FilterChip(
                                selected = state.prefs.colorTone == tone,
                                onClick = { onSelectColorTone(tone) },
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
            }
        }

        // 3. Language & Numerals
        if (showLanguage) {
            item(key = "settings_language") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isBn) "ভাষা ও সংখ্যা" else "Language & Numerals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.SYSTEM,
                            onClick = { onSelectLangSetting(AppLangSetting.SYSTEM) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(if (isBn) "সিস্টেম" else "System") },
                            modifier = Modifier.testTag("settings_lang_system"),
                        )
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.EN,
                            onClick = { onSelectLangSetting(AppLangSetting.EN) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text("English") },
                            modifier = Modifier.testTag("settings_lang_en"),
                        )
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.BN,
                            onClick = { onSelectLangSetting(AppLangSetting.BN) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text("বাংলা") },
                            modifier = Modifier.testTag("settings_lang_bn"),
                        )
                    }
                    if (lang == AppLang.BN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "বাংলা সংখ্যা ব্যবহার করুন (১২৩)",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            AnimatedStretchSwitch(
                                checked = state.prefs.bengaliDigits,
                                onCheckedChange = onToggleBengaliDigits,
                            )
                        }
                    }
                }
            }
            }
        }

        // 4. Offline PDF Cache
        if (showCache) {
            item(key = "settings_cache") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "অফলাইন পিডিএফ ক্যাশ" else "Offline PDF Cache",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val sizeText = Formatters.fileSize(state.cachedPdfBytes, bnDigits).ifEmpty {
                            Formatters.digits("0 KB", bnDigits)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            RollingNumberText(
                                text = Formatters.number(state.cachedPdfCount, bnDigits),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (isBn) "টি ফাইল · $sizeText" else "cached PDFs · $sizeText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        onClick = { if (state.cachedPdfCount > 0) onClearPdfCache() },
                        shape = CircleShape,
                        color = if (state.cachedPdfCount > 0) glass.orbBg else glass.orbBg.copy(alpha = 0.4f),
                        modifier = Modifier.testTag("settings_clear_cache_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = if (state.cachedPdfCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isBn) "পরিষ্কার" else "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            }
        }

        // 5. Web Identity (World icon) + About Rust Engines + Legal
        if (showAbout) {
            item(key = "settings_web_about") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OpenShelfConfig.WEB_BASE_URL))
                                context.startActivity(intent)
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "boooqd.com",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "ওয়েব প্ল্যাটফর্ম" else "Web Edition",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "boooqd.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        item(key = "settings_engines") {
            LearnMoreAccordionCard(
                title = if (isBn) "boooqd ও Rust নেটিভ ইঞ্জিন সম্পর্কে" else "About boooqd & Native Rust Engines",
                expanded = enginesExpanded,
                onToggle = { enginesExpanded = !enginesExpanded },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) {
                            "boooqd (boooqd.com) · নেটিভ Google সাইন-ইন, PDFGate রিডার ও Rust কোর সংযুক্ত অ্যান্ড্রয়েড সংস্করণ।"
                        } else {
                            "boooqd (boooqd.com) · Native Android edition with Google Sign-In, PDFGate reader & Rust cores."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "Catalog Engine: ${BoooqdNativeCore.engineLabel()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "PDF Compression Engine: ${NativeRustPdfBridge.engineVersionLabel()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        item(key = "settings_version_updates") {
            val updateInfo = state.appUpdateInfo
            val updatesConfigured = AppUpdateChecker.isConfigured()
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_version_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "অ্যাপ সংস্করণ ও আপডেট" else "App Version & Updates",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) · ${BuildConfig.APPLICATION_ID}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (updateInfo != null && updateInfo.isUpdateAvailable) {
                        Text(
                            text = if (!updateInfo.certMatches) {
                                if (isBn) {
                                    "সতর্কতা: নতুন রিলিজের (v${updateInfo.latestVersionName}) সাইনিং কী বর্তমান অ্যাপের সাথে মেলে না।"
                                } else {
                                    "Notice: Release v${updateInfo.latestVersionName} uses a different signing key."
                                }
                            } else {
                                if (isBn) {
                                    "ইন-প্লেস আপডেট প্রস্তুত: v${updateInfo.latestVersionName} (ডেটা অক্ষত থাকবে)"
                                } else {
                                    "In-place update ready: v${updateInfo.latestVersionName} (keeps local shelf data)"
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (updateInfo.certMatches) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }

                    if (updatesConfigured) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Surface(
                                onClick = { if (!state.isCheckingUpdate) onCheckForUpdate() },
                                shape = CircleShape,
                                color = glass.orbBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .testTag("settings_check_update_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = when {
                                            state.isCheckingUpdate -> if (isBn) "যাচাই হচ্ছে..." else "Checking..."
                                            else -> if (isBn) "আপডেট যাচাই" else "Check Updates"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                            if (updateInfo != null && updateInfo.isUpdateAvailable && updateInfo.certMatches) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.apkDownloadUrl)))
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .testTag("settings_download_update_button"),
                                ) {
                                    Text(if (isBn) "আপডেট নিন" else "Download APK")
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "settings_legal") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isBn) "নীতিমালা ও আইনি তথ্য" else "Legal & Policies",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            LegalDocKind.PRIVACY to (if (isBn) "গোপনীয়তা" else "Privacy"),
                            LegalDocKind.DMCA to "DMCA",
                            LegalDocKind.TERMS to (if (isBn) "শর্তাবলি" else "Terms"),
                        ).forEach { (kind, label) ->
                            Surface(
                                onClick = { onOpenLegal(kind) },
                                shape = CircleShape,
                                color = glass.orbBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }

        if (showAccount && session != null && profile?.isAdminOrMod == true) {
            item(key = "settings_admin") {
                Surface(
                    onClick = onOpenAdmin,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "অ্যাডমিন প্যানেল" else "Admin Moderation Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        if (showAccount && session != null) {
            item(key = "settings_signout") {
                Button(
                    onClick = onSignOut,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_signout_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "সাইন আউট" else "Sign Out")
                }
            }
        }
    }

    if (showEditAccountDialog && session != null) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: session.displayName) }
        var usernameInput by remember { mutableStateOf(profile?.username.orEmpty()) }
        var bioInput by remember { mutableStateOf(profile?.bio.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditAccountDialog = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "নাম ও ইউজারনেম" else "Profile Handle & Name") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isBn) "নাম" else "Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' } },
                        label = { Text(if (isBn) "ইউজারনেম" else "Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text(if (isBn) "পরিচিতি (Bio)" else "Bio") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, usernameInput.ifBlank { null }, bioInput)
                        celebration?.fireConfetti()
                        showEditAccountDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditAccountDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
