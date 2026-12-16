package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Category
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.FoldedTopicsTopNavDrawer
import com.example.openshelf.ui.components.FoldedTopicsTopNavTrigger
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.components.exploreDirectoryItems
import com.example.openshelf.ui.components.rememberExploreDirectoryFoldState
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

private data class HubTabSpec(
    val index: Int,
    val titleEn: String,
    val titleBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/**
 * Reconstructed OpenShelf Explore Hub:
 * - Tab 3: Editorial Discovery Bento Hero, Quick Search Launcher, Archive Pulse tiles,
 *   interactive "Surprise Pick" roulette, inline Language slice, and rich visual directory sections
 * - Tab 0: Community Book Requests & Upvote Hub
 * - Tab 1: Curated Booklists & Somogro with Featured Spotlight + Search
 * - Tab 2: Featured Authors & Bibliographies with Sort + Preview
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreHubScreen(
    state: OpenShelfUiState,
    onSelectSection: (Int) -> Unit,
    onToggleVote: (BookRequest) -> Unit,
    onCreateRequest: (String, String, Int?, String?) -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectBook: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit = {},
    onSelectCategory: (String) -> Unit = {},
    onExploreAllBooks: () -> Unit = {},
    onOpenUpload: () -> Unit = {},
    onLoadMoreHomeFeed: () -> Unit = {},
    onRetryHomeFeed: () -> Unit = {},
    onOpenPublicProfile: (String) -> Unit = {},
    onRefresh: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val tabIdx = state.activeHubSection.coerceIn(0, 3)

    var showRequestDialog by remember { mutableStateOf(false) }
    var spotlightAuthor by remember { mutableStateOf<AuthorSummary?>(null) }
    var topicsDrawerExpanded by remember { mutableStateOf(false) }
    var quickLangFilter by remember { mutableStateOf<FeedLangFilter?>(null) }
    var surpriseSeed by remember { mutableIntStateOf(0) }

    val listStates = remember { List(4) { LazyListState() } }
    val foldState = rememberExploreDirectoryFoldState()
    val coroutineScope = rememberCoroutineScope()
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val hubTitle = if (isBn) "এক্সপ্লোর হাব" else "Explore"

    val shouldLoadMoreFeed by remember(
        tabIdx,
        state.homeFeedBooks.size,
        state.hasMoreHomeFeed,
        state.isLoadingHomeFeed,
        state.homeFeedError,
    ) {
        derivedStateOf {
            if (tabIdx != 3 || !state.hasMoreHomeFeed || state.isLoadingHomeFeed || state.homeFeedError != null) {
                false
            } else {
                val layoutInfo = listStates[3].layoutInfo
                val totalItems = layoutInfo.totalItemsCount
                val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                totalItems > 0 && lastVisible >= (totalItems - 3).coerceAtLeast(0)
            }
        }
    }

    LaunchedEffect(shouldLoadMoreFeed) {
        if (shouldLoadMoreFeed) {
            onLoadMoreHomeFeed()
        }
    }

    LaunchedEffect(tabIdx, isBn) {
        val activeList = listStates[tabIdx]
        snapshotFlow { activeList.firstVisibleItemIndex to activeList.firstVisibleItemScrollOffset }
            .collectLatest { (idx, off) ->
                val fraction = if (idx > 0) 1f else (off / 160f).coerceIn(0f, 1f)
                scrollCollapse?.reportScroll(OpenShelfTab.HUB, hubTitle, fraction)
            }
    }

    BackHandler(enabled = spotlightAuthor != null || topicsDrawerExpanded) {
        if (topicsDrawerExpanded) {
            topicsDrawerExpanded = false
        } else {
            spotlightAuthor = null
        }
    }

    val tabs = listOf(
        HubTabSpec(3, "Explore", "সব", Icons.Filled.Explore, Icons.Outlined.Explore),
        HubTabSpec(0, "Requests", "চাহিদা", Icons.Filled.Whatshot, Icons.Outlined.Whatshot),
        HubTabSpec(1, "Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
        HubTabSpec(2, "Authors", "লেখক", Icons.Filled.Group, Icons.Outlined.Group),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Borderless Top Section Switcher (outer border removed) + Folded Topics Trigger
        BoooqdGlassSurface(
            shape = CircleShape,
            tone = BoooqdGlassTone.BAR,
            borderWidth = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val active = tabIdx == tab.index
                    val tabInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { onSelectSection(tab.index) },
                        interactionSource = tabInteraction,
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .boooqdPressScale(tabInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("hub_tab_${tab.titleEn.lowercase(Locale.US)}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            BoooqdIconSwap(
                                icon = if (active) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 15.dp,
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBn) tab.titleBn else tab.titleEn,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        if (state.categories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                FoldedTopicsTopNavTrigger(
                    expanded = topicsDrawerExpanded,
                    activeCategory = state.browseCategory,
                    topicCount = state.categories.size,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onToggle = { topicsDrawerExpanded = !topicsDrawerExpanded },
                )
            }
            FoldedTopicsTopNavDrawer(
                expanded = topicsDrawerExpanded,
                categories = state.categories,
                activeCategory = state.browseCategory,
                preferredCategories = state.prefs.feedPrefs.preferredCategories,
                isBn = isBn,
                useBnDigits = bnDigits,
                onSelectCategory = { selected ->
                    if (selected != null) {
                        onSelectCategory(selected)
                    } else {
                        onExploreAllBooks()
                    }
                },
                onDismiss = { topicsDrawerExpanded = false },
            )
        }

        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshingHub,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.weight(1f),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshingHub,
                    containerColor = glass.orbBg,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            val showScrollTop by remember(tabIdx) {
                derivedStateOf { listStates[tabIdx].firstVisibleItemIndex >= 2 }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = tabIdx,
                    transitionSpec = { BoooqdMotion.fadeThrough() },
                    label = "hub_tab_content",
                    modifier = Modifier.fillMaxSize(),
                ) { currentTab ->
                    when (currentTab) {
                        3 -> {
                            val surprisePool = remember(state.trendingBooks, state.newestBooks, state.homeFeedBooks) {
                                (state.trendingBooks + state.newestBooks + state.homeFeedBooks)
                                    .distinctBy { it.id }
                            }
                            val surpriseBook = remember(surprisePool, surpriseSeed) {
                                if (surprisePool.isEmpty()) null else surprisePool[surpriseSeed % surprisePool.size]
                            }
                            val activeQuickLang = quickLangFilter ?: state.prefs.feedPrefs.feedLangFilter

                            LazyColumn(
                                state = listStates[3],
                                contentPadding = PaddingValues(top = 6.dp, bottom = boooqdBottomNavClearance()),
                                verticalArrangement = Arrangement.spacedBy(18.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                item(key = "explore_hero_bento") {
                                    ExploreDiscoveryHeroBento(
                                        state = state,
                                        isBn = isBn,
                                        bnDigits = bnDigits,
                                        surpriseBook = surpriseBook,
                                        surpriseSeed = surpriseSeed,
                                        onShuffleSurprise = { surpriseSeed++ },
                                        onSelectBook = onSelectBook,
                                        onExploreAllBooks = onExploreAllBooks,
                                        onOpenBooklists = { onSelectSection(1) },
                                        onOpenAuthors = { onSelectSection(2) },
                                    )
                                }

                                item(key = "explore_quick_lang_strip") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 16.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ExploreSegmentedChip(
                                            selected = activeQuickLang == FeedLangFilter.ALL,
                                            onClick = { quickLangFilter = FeedLangFilter.ALL },
                                            label = if (isBn) "সব ভাষা" else "All Languages",
                                            modifier = Modifier.testTag("explore_quick_lang_all"),
                                        )
                                        ExploreSegmentedChip(
                                            selected = activeQuickLang == FeedLangFilter.BN,
                                            onClick = { quickLangFilter = FeedLangFilter.BN },
                                            label = if (isBn) "বাংলা বই" else "Bengali",
                                            modifier = Modifier.testTag("explore_quick_lang_bn"),
                                        )
                                        ExploreSegmentedChip(
                                            selected = activeQuickLang == FeedLangFilter.EN,
                                            onClick = { quickLangFilter = FeedLangFilter.EN },
                                            label = if (isBn) "ইংরেজি বই" else "English",
                                            modifier = Modifier.testTag("explore_quick_lang_en"),
                                        )
                                    }
                                }

                                exploreDirectoryItems(
                                    state = state,
                                    foldState = foldState,
                                    onSelectBook = onSelectBook,
                                    onToggleBookmark = onToggleBookmark,
                                    onSelectCategory = onSelectCategory,
                                    onSelectAuthor = onSelectAuthor,
                                    onSelectCollection = onSelectCollection,
                                    onExploreAllBooks = onExploreAllBooks,
                                    onOpenDemandHub = { onSelectSection(0) },
                                    onOpenCollectionsHub = { onSelectSection(1) },
                                    onOpenAuthorsHub = { onSelectSection(2) },
                                    onOpenUpload = onOpenUpload,
                                    onRetryHomeFeed = onRetryHomeFeed,
                                    onOpenPublicProfile = onOpenPublicProfile,
                                    quickLangFilter = quickLangFilter,
                                )
                            }
                        }

                        0 -> ExploreRequestsTab(
                            state = state,
                            listState = listStates[0],
                            isBn = isBn,
                            bnDigits = bnDigits,
                            onOpenCreateDialog = { showRequestDialog = true },
                            onOpenUpload = onOpenUpload,
                            onToggleVote = onToggleVote,
                            onOpenFulfilledBook = onOpenFulfilledBook,
                        )

                        1 -> ExploreBooklistsTab(
                            state = state,
                            listState = listStates[1],
                            lang = lang,
                            isBn = isBn,
                            bnDigits = bnDigits,
                            onSelectCollection = onSelectCollection,
                        )

                        else -> ExploreAuthorsTab(
                            state = state,
                            listState = listStates[2],
                            isBn = isBn,
                            bnDigits = bnDigits,
                            onSelectAuthor = onSelectAuthor,
                            onSpotlightAuthor = { spotlightAuthor = it },
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = showScrollTop,
                    enter = BoooqdMotion.fabEnter(),
                    exit = BoooqdMotion.fabExit(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 82.dp),
                ) {
                    BoooqdGlassSurface(
                        onClick = {
                            coroutineScope.launch { listStates[tabIdx].animateScrollToItem(0) }
                        },
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ArrowUpward,
                                contentDescription = if (isBn) "উপরে যান" else "Back to top",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    spotlightAuthor?.let { author ->
        AuthorSpotlightModalSheet(
            author = author,
            state = state,
            isBn = isBn,
            bnDigits = bnDigits,
            onDismiss = { spotlightAuthor = null },
            onSelectBook = { bk ->
                spotlightAuthor = null
                onSelectBook(bk)
            },
            onBrowseAuthor = { name ->
                spotlightAuthor = null
                onSelectAuthor(name)
            },
        )
    }

    if (showRequestDialog) {
        CreateBookRequestDialog(
            categories = state.categories,
            isBn = isBn,
            onDismiss = { showRequestDialog = false },
            onSubmit = { title, author, categoryId, note ->
                onCreateRequest(title, author, categoryId, note)
                celebration?.fireConfetti()
                showRequestDialog = false
            },
        )
    }
}

@Composable
internal fun ExploreDiscoveryHeroBento(
    state: OpenShelfUiState,
    isBn: Boolean,
    bnDigits: Boolean,
    surpriseBook: Book?,
    surpriseSeed: Int,
    onShuffleSurprise: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onExploreAllBooks: () -> Unit,
    onOpenBooklists: () -> Unit,
    onOpenAuthors: () -> Unit,
) {
    val totalBooksCount = remember(state.allCachedBooks, state.homeFeedBooks) {
        maxOf(state.allCachedBooks.size, state.homeFeedBooks.size)
    }
    val shuffleRotation by animateFloatAsState(
        targetValue = surpriseSeed * 180f,
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "surprise_shuffle_spin",
    )

    BoooqdGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isBn) "কিউরেটেড ডিসকভারি" else "CURATED DISCOVERY",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = if (isBn) {
                            "${Formatters.number(state.categories.size, bnDigits)} বিষয়"
                        } else {
                            "${state.categories.size} topics"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isBn) "আর্কাইভ ঘুরে দেখুন" else "Explore the Archive",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (isBn) {
                        "নতুন সংযোজন, বিষয়ভিত্তিক তালিকা, সমগ্র এবং প্রিয় লেখকদের সংগ্রহ এক জায়গায়"
                    } else {
                        "Fresh arrivals, subject shelves, complete editions, and community picks"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Quick Catalog Search Pill
            BoooqdGlassSurface(
                onClick = onExploreAllBooks,
                shape = CircleShape,
                tone = BoooqdGlassTone.BAR,
                borderWidth = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("explore_quick_search_cta"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp),
                    )
                    Text(
                        text = if (isBn) "বই, লেখক বা বিষয় খুঁজুন..." else "Search catalog by title, author, or topic...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // 3-Tile Live Archive Pulse Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ArchivePulseTile(
                    value = "${Formatters.number(totalBooksCount, bnDigits)}+",
                    label = if (isBn) "মোট বই" else "Books",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    accentColor = MaterialTheme.colorScheme.primary,
                    onClick = onExploreAllBooks,
                    modifier = Modifier.weight(1f),
                )
                ArchivePulseTile(
                    value = Formatters.number(state.publicCollections.size, bnDigits),
                    label = if (isBn) "বুকলিস্ট" else "Booklists",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    accentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenBooklists,
                    modifier = Modifier.weight(1f),
                )
                ArchivePulseTile(
                    value = Formatters.number(state.authors.size, bnDigits),
                    label = if (isBn) "লেখক" else "Authors",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                    accentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onOpenAuthors,
                    modifier = Modifier.weight(1f),
                )
            }

            // Interactive "Surprise Me" Serendipity Pick
            if (surpriseBook != null) {
                BoooqdGlassSurface(
                    onClick = { onSelectBook(surpriseBook) },
                    shape = RoundedCornerShape(18.dp),
                    tone = BoooqdGlassTone.SUBTLE,
                    borderWidth = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_surprise_pick_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BookCoverVisual(
                            book = surpriseBook,
                            modifier = Modifier.width(46.dp),
                            cornerRadius = 6.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (isBn) "আজকের বাছাই" else "SURPRISE PICK",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = surpriseBook.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = surpriseBook.author,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onShuffleSurprise,
                            modifier = Modifier.minimumInteractiveComponentSize(),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = if (isBn) "অন্য বই দেখান" else "Shuffle pick",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(shuffleRotation),
                            )
                        }
                        Button(
                            onClick = { onSelectBook(surpriseBook) },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(42.dp),
                        ) {
                            Text(
                                text = if (isBn) "পড়ুন" else "Open",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchivePulseTile(
    value: String,
    label: String,
    containerColor: Color,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            RollingNumberText(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accentColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthorSpotlightModalSheet(
    author: AuthorSummary,
    state: OpenShelfUiState,
    isBn: Boolean,
    bnDigits: Boolean,
    onDismiss: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onBrowseAuthor: (String) -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val authorBooks = remember(state.allCachedBooks, state.browseResults, author.name) {
        (state.allCachedBooks + state.browseResults)
            .distinctBy { it.id }
            .filter { it.author.equals(author.name, ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(54.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!author.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = author.avatarUrl,
                                contentDescription = author.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = author.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = author.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (author.bookCount >= 3) {
                            Icon(
                                Icons.Filled.Verified,
                                contentDescription = "Featured",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Text(
                        text = "${Formatters.number(author.bookCount, bnDigits)} ${if (isBn) "টি বই" else "books"} · " +
                            "${Formatters.number(author.totalDownloads, bnDigits)} ${if (isBn) "ডাউনলোড" else "downloads"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (authorBooks.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = if (isBn) "প্রকাশিত বইসমূহ" else "Featured Titles",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                authorBooks.take(4).forEach { bk ->
                    BoooqdGlassSurface(
                        onClick = { onSelectBook(bk) },
                        shape = RoundedCornerShape(14.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BookCoverVisual(book = bk, modifier = Modifier.width(42.dp), cornerRadius = 5.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(bk.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(bk.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                            }
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onBrowseAuthor(author.name) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBn) "ক্যাটালগে সব বই দেখুন" else "Browse All Books by Author")
            }
        }
    }
}

@Composable
private fun CreateBookRequestDialog(
    categories: List<Category>,
    isBn: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (title: String, author: String, categoryId: Int?, note: String?) -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Int?>(null) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var showUnsavedWarning by remember { mutableStateOf(false) }

    val hasUnsavedDraft = title.isNotBlank() ||
        author.isNotBlank() ||
        note.isNotBlank() ||
        selectedCategoryId != null

    fun attemptClose() {
        if (hasUnsavedDraft) {
            showUnsavedWarning = true
        } else {
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = ::attemptClose,
        containerColor = glass.sheetBg,
        title = { Text(if (isBn) "নতুন বইয়ের অনুরোধ" else "Request a Book") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.boooqdErrorShake(shakeTrigger),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isBn) "বইয়ের নাম" else "Book Title") },
                    singleLine = true,
                    isError = shakeTrigger > 0 && title.isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text(if (isBn) "লেখকের নাম" else "Author") },
                    singleLine = true,
                    isError = shakeTrigger > 0 && author.isBlank(),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (categories.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isBn) "বিষয় (ঐচ্ছিক)" else "Topic (optional)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            categories.take(12).forEach { cat ->
                                ExploreSegmentedChip(
                                    selected = selectedCategoryId == cat.id,
                                    onClick = {
                                        selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id
                                    },
                                    label = cat.name,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(if (isBn) "মন্তব্য (ঐচ্ছিক)" else "Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank() || author.isBlank()) {
                        shakeTrigger++
                    } else {
                        onSubmit(title, author, selectedCategoryId, note.ifBlank { null })
                    }
                },
                shape = CircleShape,
            ) {
                Text(if (isBn) "জমা দিন" else "Submit")
            }
        },
        dismissButton = {
            TextButton(onClick = ::attemptClose) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        },
    )

    if (showUnsavedWarning) {
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.BOOK_REQUEST,
            lang = if (isBn) AppLang.BN else AppLang.EN,
            onKeepEditing = { showUnsavedWarning = false },
            onDiscard = {
                showUnsavedWarning = false
                onDismiss()
            },
            onSaveAndLeave = if (title.isNotBlank() && author.isNotBlank()) {
                {
                    showUnsavedWarning = false
                    onSubmit(title, author, selectedCategoryId, note.ifBlank { null })
                }
            } else {
                null
            },
        )
    }
}
