package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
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
import com.example.ui.theme.BengaliBodyFontFamily
import com.example.ui.theme.BengaliDisplayFontFamily
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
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

    val tabs = remember {
        listOf(
            HubTabSpec(3, "Explore", "সব", Icons.Filled.Explore, Icons.Outlined.Explore),
            HubTabSpec(0, "Requests", "চাহিদা", Icons.Filled.Whatshot, Icons.Outlined.Whatshot),
            HubTabSpec(1, "Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
            HubTabSpec(2, "Authors", "লেখক", Icons.Filled.Group, Icons.Outlined.Group),
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Unified Editorial Frosted Section Switcher
        BoooqdGlassSurface(
            shape = CircleShape,
            tone = BoooqdGlassTone.BAR,
            borderColor = glass.borderSubtle,
            borderWidth = 0.75.dp,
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
                        color = if (active) glass.lensBg else Color.Transparent,
                        border = if (active) BorderStroke(0.75.dp, glass.lensBorder) else null,
                        modifier = Modifier
                            .weight(1f)
                            .boooqdPressScale(tabInteraction)
                            .minimumInteractiveComponentSize()
                            .testTag("hub_tab_${tab.titleEn.lowercase(Locale.US)}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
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
                                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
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
                            val nextSurpriseBook = remember(surprisePool, surpriseSeed) {
                                if (surprisePool.size < 2) null else surprisePool[(surpriseSeed + 1) % surprisePool.size]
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
                                        nextSurpriseBook = nextSurpriseBook,
                                        surprisePoolSize = surprisePool.size,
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
    nextSurpriseBook: Book? = null,
    surprisePoolSize: Int = 0,
) {
    val glass = LocalBoooqdGlass.current
    val isDark = glass.isDark
    val scheme = MaterialTheme.colorScheme
    val ink = scheme.onBackground
    val mutedInk = scheme.onSurfaceVariant
    val accent = scheme.primary
    val hairline = scheme.outline
    val displayFont = if (isBn) BengaliDisplayFontFamily else DisplayFontFamily
    val bodyFont = if (isBn) BengaliBodyFontFamily else BodyFontFamily

    val totalBooksCount = remember(state.allCachedBooks, state.homeFeedBooks) {
        maxOf(state.allCachedBooks.size, state.homeFeedBooks.size)
    }
    val shuffleRotation by animateFloatAsState(
        targetValue = surpriseSeed * 180f,
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "surprise_shuffle_spin",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // 1. Monumental Editorial Masthead — directly on the canvas, zero puffy outer card
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(accent),
                    )
                    Text(
                        text = if (isBn) {
                            "আর্কাইভ · ${Formatters.number(state.categories.size, bnDigits)} বিষয়"
                        } else {
                            "ARCHIVE · ${state.categories.size} TOPICS"
                        },
                        fontFamily = if (isBn) bodyFont else MonoFontFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = if (isBn) 0.sp else 1.5.sp,
                        color = mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Understated architectural Catalog action (keeps explore_quick_search_cta)
                val searchInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = onExploreAllBooks,
                    interactionSource = searchInteraction,
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.85.dp, hairline),
                    modifier = Modifier
                        .boooqdPressScale(searchInteraction)
                        .minimumInteractiveComponentSize()
                        .testTag("explore_quick_search_cta"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (isBn) "ক্যাটালগ" else "CATALOG",
                            fontFamily = if (isBn) bodyFont else MonoFontFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = if (isBn) 0.sp else 1.1.sp,
                            color = ink,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Sculptural display headline with high typographic contrast
            Column(verticalArrangement = Arrangement.spacedBy(if (isBn) 2.dp else (-2).dp)) {
                Text(
                    text = if (isBn) "আর্কাইভ" else "Explore the",
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Normal,
                    fontSize = if (isBn) 32.sp else 36.sp,
                    lineHeight = if (isBn) 40.sp else 40.sp,
                    letterSpacing = if (isBn) 0.sp else (-0.8).sp,
                    color = ink.copy(alpha = 0.68f),
                    maxLines = 1,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = if (isBn) "ঘুরে দেখুন" else "Archive",
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isBn) 36.sp else 44.sp,
                        lineHeight = if (isBn) 44.sp else 46.sp,
                        letterSpacing = if (isBn) 0.sp else (-1.4).sp,
                        color = ink,
                        maxLines = 1,
                    )
                    Text(
                        text = if (isBn) "।" else ".",
                        fontFamily = displayFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (isBn) 36.sp else 44.sp,
                        lineHeight = if (isBn) 44.sp else 46.sp,
                        color = accent,
                    )
                }
            }
        }

        // 2. Hairline Archive Index Ledger (replaces generic pastel KPI boxes)
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 0.75.dp, color = hairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(androidx.compose.foundation.layout.IntrinsicSize.Min),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArchiveIndexCell(
                    value = "${Formatters.number(totalBooksCount, bnDigits)}+",
                    label = if (isBn) "মোট বই" else "BOOKS",
                    isBn = isBn,
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    onClick = onExploreAllBooks,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(44.dp)
                        .background(hairline),
                )
                ArchiveIndexCell(
                    value = Formatters.number(state.publicCollections.size, bnDigits),
                    label = if (isBn) "বুকলিস্ট" else "LISTS",
                    isBn = isBn,
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    onClick = onOpenBooklists,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .height(44.dp)
                        .background(hairline),
                )
                ArchiveIndexCell(
                    value = Formatters.number(state.authors.size, bnDigits),
                    label = if (isBn) "লেখক" else "AUTHORS",
                    isBn = isBn,
                    displayFont = displayFont,
                    bodyFont = bodyFont,
                    ink = ink,
                    mutedInk = mutedInk,
                    accent = accent,
                    onClick = onOpenAuthors,
                    modifier = Modifier.weight(1f),
                )
            }
            HorizontalDivider(thickness = 0.75.dp, color = hairline)
        }

        // 3. The Curated Spotlight Folio Stage — fully synced to brand palette, tone & OLED mode
        if (surpriseBook != null) {
            val folioBg = lerp(
                scheme.surfaceContainerHigh,
                scheme.primaryContainer,
                if (isDark) 0.18f else 0.34f,
            )
            val folioBorder = glass.border
            val folioAura = accent.copy(alpha = if (isDark) 0.18f else 0.10f)
            val folioIndex = if (surprisePoolSize > 0) (surpriseSeed % surprisePoolSize) + 1 else 1
            val formattedIndex = Formatters.number(folioIndex, bnDigits).let {
                if (!bnDigits && folioIndex < 10) "0$it" else it
            }
            val formattedTotal = if (surprisePoolSize > 0) {
                Formatters.number(surprisePoolSize, bnDigits).let {
                    if (!bnDigits && surprisePoolSize < 10) "0$it" else it
                }
            } else null

            val cardInteraction = remember { MutableInteractionSource() }
            Surface(
                onClick = { onSelectBook(surpriseBook) },
                interactionSource = cardInteraction,
                shape = RoundedCornerShape(22.dp),
                color = folioBg,
                border = BorderStroke(0.75.dp, folioBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdPressScale(cardInteraction)
                    .testTag("explore_surprise_pick_card"),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Subtle directional gallery spotlight behind the fanned book cover
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(folioAura, Color.Transparent),
                                    center = Offset(size.width * 0.20f, size.height * 0.50f),
                                    radius = size.width * 0.56f,
                                ),
                                radius = size.width * 0.56f,
                                center = Offset(size.width * 0.20f, size.height * 0.50f),
                            )
                            // Whisper-thin editorial corner registration lines (theme-linked)
                            val markLen = 14.dp.toPx()
                            val markColor = folioBorder.copy(alpha = if (isDark) 0.65f else 0.90f)
                            val strokeW = 0.85.dp.toPx()
                            val inset = 12.dp.toPx()
                            drawLine(markColor, Offset(size.width - inset - markLen, inset), Offset(size.width - inset, inset), strokeW)
                            drawLine(markColor, Offset(size.width - inset, inset), Offset(size.width - inset, inset + markLen), strokeW)
                        }
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        // Left: Asymmetric 3D fanned cover stage
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .width(116.dp)
                                .height(152.dp),
                        ) {
                            // Peeking next book behind for real archive depth
                            if (nextSurpriseBook != null && nextSurpriseBook.id != surpriseBook.id) {
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            translationX = (-14).dp.toPx()
                                            translationY = 6.dp.toPx()
                                            rotationZ = -8.5f
                                            scaleX = 0.84f
                                            scaleY = 0.84f
                                            alpha = if (isDark) 0.44f else 0.56f
                                        }
                                        .zIndex(0f),
                                ) {
                                    BookCoverVisual(
                                        book = nextSurpriseBook,
                                        modifier = Modifier.width(92.dp),
                                        cornerRadius = 6.dp,
                                    )
                                }
                            }

                            // Active featured cover with crisp spine depth & smooth shuffle swap
                            AnimatedContent(
                                targetState = surpriseBook,
                                transitionSpec = {
                                    (fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 4 } +
                                        scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                                        .togetherWith(
                                            fadeOut(tween(170, easing = FastOutSlowInEasing)) +
                                                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 5 },
                                        )
                                },
                                label = "folio_cover_swap",
                                modifier = Modifier.zIndex(1f),
                            ) { activeBook ->
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            translationX = 6.dp.toPx()
                                            rotationZ = 1.6f
                                        }
                                        .shadow(
                                            elevation = if (isDark) 18.dp else 14.dp,
                                            shape = RoundedCornerShape(7.dp),
                                            spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.34f),
                                        )
                                        .clip(RoundedCornerShape(7.dp)),
                                ) {
                                    BookCoverVisual(
                                        book = activeBook,
                                        modifier = Modifier.width(96.dp),
                                        cornerRadius = 7.dp,
                                    )
                                    // Crisp subtle spine fold highlight along left edge
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .drawBehind {
                                                drawRect(
                                                    brush = Brush.horizontalGradient(
                                                        0f to Color.Black.copy(alpha = 0.24f),
                                                        0.06f to Color.White.copy(alpha = 0.14f),
                                                        0.12f to Color.Transparent,
                                                    ),
                                                )
                                            },
                                    )
                                }
                            }
                        }

                        // Right: Editorial metadata & high-contrast actions
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isBn) {
                                    if (formattedTotal != null) "নির্বাচিত · $formattedIndex / $formattedTotal" else "নির্বাচিত · $formattedIndex"
                                } else {
                                    if (formattedTotal != null) "CURATED · $formattedIndex / $formattedTotal" else "CURATED · $formattedIndex"
                                },
                                fontFamily = if (isBn) bodyFont else MonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = if (isBn) 0.sp else 1.4.sp,
                                color = accent,
                                maxLines = 1,
                            )

                            AnimatedContent(
                                targetState = surpriseBook,
                                transitionSpec = {
                                    (fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                                        slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { it / 8 })
                                        .togetherWith(fadeOut(tween(150)))
                                },
                                label = "folio_meta_swap",
                            ) { activeBook ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = activeBook.title,
                                        fontFamily = displayFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (isBn) 18.sp else 19.sp,
                                        lineHeight = if (isBn) 25.sp else 23.sp,
                                        letterSpacing = if (isBn) 0.sp else (-0.25).sp,
                                        color = ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val metaLine = listOf(activeBook.author, activeBook.category)
                                        .filter { it.isNotBlank() }
                                        .joinToString("  ·  ")
                                    Text(
                                        text = metaLine,
                                        fontFamily = bodyFont,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        color = mutedInk,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Spacer(Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val openInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = { onSelectBook(surpriseBook) },
                                    interactionSource = openInteraction,
                                    shape = CircleShape,
                                    color = accent,
                                    contentColor = scheme.onPrimary,
                                    modifier = Modifier
                                        .boooqdPressScale(openInteraction)
                                        .minimumInteractiveComponentSize()
                                        .height(38.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = if (isBn) "পড়ুন" else "Read",
                                            fontFamily = bodyFont,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }

                                val shuffleInteraction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = onShuffleSurprise,
                                    interactionSource = shuffleInteraction,
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    border = BorderStroke(0.85.dp, folioBorder),
                                    modifier = Modifier
                                        .boooqdPressScale(shuffleInteraction)
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Shuffle,
                                            contentDescription = if (isBn) "অন্য বই দেখান" else "Next pick",
                                            tint = ink,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .rotate(shuffleRotation),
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

@Composable
private fun ArchiveIndexCell(
    value: String,
    label: String,
    isBn: Boolean,
    displayFont: androidx.compose.ui.text.font.FontFamily,
    bodyFont: androidx.compose.ui.text.font.FontFamily,
    ink: Color,
    mutedInk: Color,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cellInteraction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .boooqdPressScale(cellInteraction)
            .clickable(interactionSource = cellInteraction, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            RollingNumberText(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    letterSpacing = if (isBn) 0.sp else (-0.4).sp,
                ),
                color = ink,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                contentDescription = null,
                tint = accent.copy(alpha = 0.72f),
                modifier = Modifier
                    .padding(top = 3.dp)
                    .size(13.dp)
                    .rotate(-45f),
            )
        }
        Text(
            text = label,
            fontFamily = if (isBn) bodyFont else MonoFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = if (isBn) 0.sp else 1.2.sp,
            color = mutedInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
                            val context = LocalContext.current
                            val spotlightAvatarReq = remember(author.avatarUrl, context) {
                                ImageRequest.Builder(context)
                                    .data(author.avatarUrl)
                                    .size(160, 160)
                                    .precision(Precision.INEXACT)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = spotlightAvatarReq,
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
