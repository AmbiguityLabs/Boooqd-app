package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AuthorListSkeletonRows
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookGridSkeletonRows
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.DissolvingSearchInput
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.components.exploreDirectoryItems
import com.example.openshelf.ui.components.rememberExploreDirectoryFoldState
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdChipBorder
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale

private enum class BrowseEntityMode { EXPLORE, BOOKS, AUTHORS }
private enum class BrowseLayoutMode { GRID, LIST }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BrowseScreen(
    state: OpenShelfUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelect: (String?) -> Unit,
    onLanguageSelect: (String?) -> Unit,
    onClearAuthor: () -> Unit,
    onSortSelect: (BookSort) -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onSelectCollection: (BookCollection) -> Unit = {},
    onOpenDemandHub: () -> Unit = {},
    onOpenCollectionsHub: () -> Unit = {},
    onOpenAuthorsHub: () -> Unit = {},
    onOpenUpload: () -> Unit = {},
    onLoadMoreHomeFeed: () -> Unit = {},
    onRetryHomeFeed: () -> Unit = {},
    onOpenPublicProfile: (String) -> Unit = {},
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current

    val hasActiveFilterOrQuery = state.browseQuery.isNotBlank() ||
        state.browseCategory != null ||
        state.browseLanguage != null ||
        !state.browseAuthor.isNullOrBlank()

    var entityMode by remember {
        mutableStateOf(
            if (hasActiveFilterOrQuery) BrowseEntityMode.BOOKS else BrowseEntityMode.EXPLORE,
        )
    }
    var layoutMode by remember { mutableStateOf(BrowseLayoutMode.GRID) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var quickLangFilter by remember { mutableStateOf<FeedLangFilter?>(null) }
    var surpriseSeed by remember { mutableIntStateOf(0) }

    LaunchedEffect(
        state.preferBrowseCatalogToken,
        state.browseQuery,
        state.browseCategory,
        state.browseLanguage,
        state.browseAuthor,
    ) {
        if (state.preferBrowseCatalogToken > 0 ||
            state.browseQuery.isNotBlank() ||
            state.browseCategory != null ||
            state.browseLanguage != null ||
            !state.browseAuthor.isNullOrBlank()
        ) {
            entityMode = BrowseEntityMode.BOOKS
        }
    }

    val exploreListState = rememberLazyListState()
    val foldState = rememberExploreDirectoryFoldState()
    val coroutineScope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val booksListState = rememberLazyListState()
    val authorsListState = rememberLazyListState()
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val browseHeaderTitle = if (entityMode == BrowseEntityMode.EXPLORE) {
        if (isBn) "এক্সপ্লোর" else "Explore"
    } else {
        if (isBn) "ক্যাটালগ" else "Browse Catalog"
    }

    val shouldLoadMoreFeed by remember(
        entityMode,
        state.homeFeedBooks.size,
        state.hasMoreHomeFeed,
        state.isLoadingHomeFeed,
        state.homeFeedError,
    ) {
        derivedStateOf {
            if (entityMode != BrowseEntityMode.EXPLORE ||
                !state.hasMoreHomeFeed ||
                state.isLoadingHomeFeed ||
                state.homeFeedError != null
            ) {
                false
            } else {
                val layoutInfo = exploreListState.layoutInfo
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

    LaunchedEffect(entityMode, layoutMode, isBn) {
        snapshotFlow {
            when {
                entityMode == BrowseEntityMode.EXPLORE -> exploreListState.firstVisibleItemIndex to exploreListState.firstVisibleItemScrollOffset
                entityMode == BrowseEntityMode.AUTHORS -> authorsListState.firstVisibleItemIndex to authorsListState.firstVisibleItemScrollOffset
                layoutMode == BrowseLayoutMode.GRID -> gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
                else -> booksListState.firstVisibleItemIndex to booksListState.firstVisibleItemScrollOffset
            }
        }.collectLatest { (idx, off) ->
            val fraction = if (idx > 0) 1f else (off / 160f).coerceIn(0f, 1f)
            scrollCollapse?.reportScroll(OpenShelfTab.BROWSE, browseHeaderTitle, fraction)
        }
    }

    BackHandler(enabled = showFilterSheet) {
        showFilterSheet = false
    }

    val activeFilterCount = (if (state.browseCategory != null) 1 else 0) +
        (if (state.browseLanguage != null) 1 else 0) +
        (if (!state.browseAuthor.isNullOrBlank()) 1 else 0)

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Mode Pill (`Explore | Books | Authors`) + Filter & View Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoooqdGlassSurface(
                shape = CircleShape,
                tone = BoooqdGlassTone.BAR,
            ) {
                Row(
                    modifier = Modifier.padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    val exploreActive = entityMode == BrowseEntityMode.EXPLORE
                    val exploreInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { entityMode = BrowseEntityMode.EXPLORE },
                        interactionSource = exploreInteraction,
                        shape = CircleShape,
                        color = if (exploreActive) glass.lensBg else Color.Transparent,
                        modifier = Modifier
                            .boooqdPressScale(exploreInteraction)
                            .testTag("browse_mode_explore"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BoooqdIconSwap(
                                icon = if (exploreActive) Icons.Filled.Explore else Icons.Outlined.Explore,
                                contentDescription = null,
                                tint = if (exploreActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 14.dp,
                            )
                            Text(
                                text = if (isBn) "এক্সপ্লোর" else "Explore",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (exploreActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (exploreActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    val booksActive = entityMode == BrowseEntityMode.BOOKS
                    val booksInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { entityMode = BrowseEntityMode.BOOKS },
                        interactionSource = booksInteraction,
                        shape = CircleShape,
                        color = if (booksActive) glass.lensBg else Color.Transparent,
                        modifier = Modifier
                            .boooqdPressScale(booksInteraction)
                            .testTag("browse_mode_books"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BoooqdIconSwap(
                                icon = if (booksActive) Icons.Filled.MenuBook else Icons.Outlined.MenuBook,
                                contentDescription = null,
                                tint = if (booksActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 14.dp,
                            )
                            Text(
                                text = if (isBn) "বই" else "Books",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (booksActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (booksActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    val authorsActive = entityMode == BrowseEntityMode.AUTHORS
                    val authorsInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = { entityMode = BrowseEntityMode.AUTHORS },
                        interactionSource = authorsInteraction,
                        shape = CircleShape,
                        color = if (authorsActive) glass.lensBg else Color.Transparent,
                        modifier = Modifier
                            .boooqdPressScale(authorsInteraction)
                            .testTag("browse_mode_authors"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BoooqdIconSwap(
                                icon = if (authorsActive) Icons.Filled.Group else Icons.Outlined.Group,
                                contentDescription = null,
                                tint = if (authorsActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 14.dp,
                            )
                            Text(
                                text = if (isBn) "লেখক" else "Authors",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (authorsActive) FontWeight.Bold else FontWeight.Medium,
                                color = if (authorsActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }

            if (entityMode == BrowseEntityMode.BOOKS) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val filterInteraction = remember { MutableInteractionSource() }
                    BoooqdGlassSurface(
                        onClick = { showFilterSheet = true },
                        shape = CircleShape,
                        tone = if (activeFilterCount > 0) BoooqdGlassTone.SHEET else BoooqdGlassTone.ORB,
                        borderColor = if (activeFilterCount > 0) glass.lensBorder else glass.border,
                        modifier = Modifier
                            .boooqdPressScale(filterInteraction)
                            .minimumInteractiveComponentSize()
                            .height(40.dp)
                            .testTag("browse_filter_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                Icons.Outlined.Tune,
                                contentDescription = if (isBn) "ফিল্টার" else "Filters",
                                tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp),
                            )
                            if (activeFilterCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ) {
                                    RollingNumberText(
                                        text = Formatters.digits(activeFilterCount.toString(), bnDigits),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                    }

                    val toggleInteraction = remember { MutableInteractionSource() }
                    BoooqdGlassSurface(
                        onClick = {
                            layoutMode = if (layoutMode == BrowseLayoutMode.GRID) BrowseLayoutMode.LIST else BrowseLayoutMode.GRID
                        },
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        modifier = Modifier
                            .boooqdPressScale(toggleInteraction)
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .testTag("browse_layout_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            BoooqdIconSwap(
                                icon = if (layoutMode == BrowseLayoutMode.GRID) {
                                    Icons.AutoMirrored.Outlined.FormatListBulleted
                                } else {
                                    Icons.Outlined.GridView
                                },
                                contentDescription = if (layoutMode == BrowseLayoutMode.GRID) "List view" else "Grid view",
                                tint = MaterialTheme.colorScheme.onSurface,
                                size = 18.dp,
                            )
                        }
                    }
                }
            }
        }

        // Catalog filter input only shown inside Books / Authors mode (Explore uses top bar search)
        if (entityMode != BrowseEntityMode.EXPLORE) {
            BoooqdGlassSurface(
                shape = CircleShape,
                tone = BoooqdGlassTone.BAR,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
            ) {
                DissolvingSearchInput(
                    query = state.browseQuery,
                    onQueryChange = onQueryChange,
                    placeholder = if (entityMode == BrowseEntityMode.AUTHORS) {
                        if (isBn) "লেখকের নাম খুঁজুন..." else "Search authors..."
                    } else {
                        if (isBn) "বই বা লেখকের নাম লিখুন..." else "Search catalog by title, author..."
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(start = 12.dp, end = 6.dp)
                                .size(19.dp),
                        )
                    },
                    testTagName = "browse_search_input",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp),
                )
            }
        }

        val pullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshingBrowse,
            onRefresh = onRefresh,
            state = pullState,
            modifier = Modifier.weight(1f),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pullState,
                    isRefreshing = state.isRefreshingBrowse,
                    containerColor = glass.orbBg,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            AnimatedContent(
                targetState = entityMode,
                transitionSpec = { BoooqdMotion.fadeThrough() },
                label = "browse_entity_mode",
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds(),
            ) { currentEntityMode ->
            when (currentEntityMode) {
            BrowseEntityMode.EXPLORE -> {
                val showExploreScrollTop by remember {
                    derivedStateOf { exploreListState.firstVisibleItemIndex >= 2 }
                }
                val surprisePool = remember(state.trendingBooks, state.newestBooks, state.homeFeedBooks) {
                    (state.trendingBooks + state.newestBooks + state.homeFeedBooks).distinctBy { it.id }
                }
                val surpriseBook = remember(surprisePool, surpriseSeed) {
                    if (surprisePool.isEmpty()) null else surprisePool[surpriseSeed % surprisePool.size]
                }
                val activeQuickLang = quickLangFilter ?: state.prefs.feedPrefs.feedLangFilter

                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = exploreListState,
                        contentPadding = PaddingValues(top = 6.dp, bottom = boooqdBottomNavClearance()),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        item(key = "browse_explore_hero_bento") {
                            ExploreDiscoveryHeroBento(
                                state = state,
                                isBn = isBn,
                                bnDigits = bnDigits,
                                surpriseBook = surpriseBook,
                                surpriseSeed = surpriseSeed,
                                onShuffleSurprise = { surpriseSeed++ },
                                onSelectBook = onSelectBook,
                                onExploreAllBooks = { entityMode = BrowseEntityMode.BOOKS },
                                onOpenBooklists = onOpenCollectionsHub,
                                onOpenAuthors = { entityMode = BrowseEntityMode.AUTHORS },
                            )
                        }

                        item(key = "browse_explore_quick_lang_strip") {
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
                                )
                                ExploreSegmentedChip(
                                    selected = activeQuickLang == FeedLangFilter.BN,
                                    onClick = { quickLangFilter = FeedLangFilter.BN },
                                    label = if (isBn) "বাংলা বই" else "Bengali",
                                )
                                ExploreSegmentedChip(
                                    selected = activeQuickLang == FeedLangFilter.EN,
                                    onClick = { quickLangFilter = FeedLangFilter.EN },
                                    label = if (isBn) "ইংরেজি বই" else "English",
                                )
                            }
                        }

                        exploreDirectoryItems(
                            state = state,
                            foldState = foldState,
                            onSelectBook = onSelectBook,
                            onToggleBookmark = onToggleBookmark,
                            onSelectCategory = { cat ->
                                entityMode = BrowseEntityMode.BOOKS
                                onCategorySelect(cat)
                            },
                            onSelectAuthor = onSelectAuthor,
                            onSelectCollection = onSelectCollection,
                            onExploreAllBooks = { entityMode = BrowseEntityMode.BOOKS },
                            onOpenDemandHub = onOpenDemandHub,
                            onOpenCollectionsHub = onOpenCollectionsHub,
                            onOpenAuthorsHub = onOpenAuthorsHub,
                            onOpenUpload = onOpenUpload,
                            onRetryHomeFeed = onRetryHomeFeed,
                            onOpenPublicProfile = onOpenPublicProfile,
                            quickLangFilter = quickLangFilter,
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showExploreScrollTop,
                        enter = BoooqdMotion.fabEnter(),
                        exit = BoooqdMotion.fabExit(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .navigationBarsPadding()
                            .padding(end = 16.dp, bottom = 82.dp),
                    ) {
                        BoooqdGlassSurface(
                            onClick = {
                                coroutineScope.launch { exploreListState.animateScrollToItem(0) }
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
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
            BrowseEntityMode.BOOKS -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(8.dp))
                    // Quick Sort + Active Filters Strip
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (!state.browseAuthor.isNullOrBlank()) {
                            item(key = "author_active") {
                                FilterChip(
                                    selected = true,
                                    onClick = onClearAuthor,
                                    border = boooqdChipBorder(selected = true),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = glass.orbBg,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    label = { Text(state.browseAuthor) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                )
                            }
                        }
                        if (state.browseCategory != null) {
                            item(key = "cat_active") {
                                FilterChip(
                                    selected = true,
                                    onClick = { onCategorySelect(null) },
                                    border = boooqdChipBorder(selected = true),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = glass.orbBg,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    label = { Text(state.browseCategory) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                )
                            }
                        }
                        if (state.browseLanguage != null) {
                            item(key = "lang_active") {
                                FilterChip(
                                    selected = true,
                                    onClick = { onLanguageSelect(null) },
                                    border = boooqdChipBorder(selected = true),
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = glass.orbBg,
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    ),
                                    label = { Text(Formatters.langLabel(state.browseLanguage, lang)) },
                                    trailingIcon = {
                                        Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                )
                            }
                        }
                        items(BookSort.entries, key = { it.name }) { sort ->
                            val label = when (sort) {
                                BookSort.POPULAR -> if (isBn) "জনপ্রিয়" else "Popular"
                                BookSort.NEWEST -> if (isBn) "নতুন" else "Newest"
                                BookSort.TOP_RATED -> if (isBn) "সেরা রেটিং" else "Top Rated"
                                BookSort.MOST_VIEWED -> if (isBn) "সর্বাধিক পঠিত" else "Most Viewed"
                            }
                            FilterChip(
                                selected = state.browseSort == sort,
                                onClick = { onSortSelect(sort) },
                                border = boooqdChipBorder(selected = state.browseSort == sort),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(label) },
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    when {
                        state.isLoadingBrowse && state.browseResults.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = boooqdBottomNavClearance()),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                ShimmerSweepText(
                                    text = if (isBn) "বই লোড হচ্ছে..." else "Fetching catalog...",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    baseColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (layoutMode == BrowseLayoutMode.LIST) {
                                    BookListSkeletonRows(count = 5)
                                } else {
                                    BookGridSkeletonRows(rows = 3)
                                }
                            }
                        }
                state.browseResults.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = if (isBn) "এই ফিল্টারে কোনো বই পাওয়া যায়নি।" else "No books match these filters.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (activeFilterCount > 0 || state.browseQuery.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    onQueryChange("")
                                    onCategorySelect(null)
                                    onLanguageSelect(null)
                                    onClearAuthor()
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(if (isBn) "সব ফিল্টার মুছুন" else "Reset Filters")
                            }
                        }
                    }
                }
                layoutMode == BrowseLayoutMode.GRID -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = boooqdBottomNavClearance()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(state.browseResults, key = { _, it -> it.id }) { idx, book ->
                            BookCardItem(
                                book = book,
                                isBookmarked = state.bookmarkedIds.contains(book.id),
                                useBnDigits = bnDigits,
                                onClick = { onSelectBook(book) },
                                onBookmarkClick = { onToggleBookmark(book) },
                                modifier = Modifier.boooqdStaggeredEntrance(idx),
                            )
                        }
                        if (state.hasMoreBrowse) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                BrowseLoadMoreRow(
                                    isLoading = state.isLoadingBrowse,
                                    isBn = isBn,
                                    onLoadMore = onLoadMore,
                                )
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = booksListState,
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = boooqdBottomNavClearance()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(state.browseResults, key = { _, it -> "list_${it.id}" }) { idx, book ->
                            BrowseListBookRow(
                                book = book,
                                isBookmarked = state.bookmarkedIds.contains(book.id),
                                lang = lang,
                                useBnDigits = bnDigits,
                                onClick = { onSelectBook(book) },
                                onQuickRead = { onQuickRead(book) },
                                onBookmarkClick = { onToggleBookmark(book) },
                                modifier = Modifier.boooqdStaggeredEntrance(idx),
                            )
                        }
                        if (state.hasMoreBrowse) {
                            item(key = "load_more_list") {
                                BrowseLoadMoreRow(
                                    isLoading = state.isLoadingBrowse,
                                    isBn = isBn,
                                    onLoadMore = onLoadMore,
                                )
                            }
                        }
                        }
                    }
                }
            }
            }
            BrowseEntityMode.AUTHORS -> {
                // Authors Directory Mode inside Browse (`BrowseScreen.tsx` mode switcher)
                val filteredAuthors = remember(state.authors, state.browseQuery) {
                    val q = state.browseQuery.trim().lowercase(Locale.US)
                    if (q.isEmpty()) state.authors else state.authors.filter { it.name.lowercase(Locale.US).contains(q) }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Spacer(Modifier.height(8.dp))
                    if (state.isLoadingHome && filteredAuthors.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = boooqdBottomNavClearance()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AuthorListSkeletonRows(count = 6)
                        }
                    } else if (filteredAuthors.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = if (isBn) "কোনো লেখক পাওয়া যায়নি।" else "No authors found.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            state = authorsListState,
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = boooqdBottomNavClearance()),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(filteredAuthors, key = { _, it -> "bauth_${it.name}" }) { idx, author ->
                                BrowseAuthorShowcaseRow(
                                    author = author,
                                    isBn = isBn,
                                    useBnDigits = bnDigits,
                                    onClick = {
                                        entityMode = BrowseEntityMode.BOOKS
                                        onSelectAuthor(author.name)
                                    },
                                    modifier = Modifier.boooqdStaggeredEntrance(idx),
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

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = glass.sheetBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isBn) "ক্যাটালগ ফিল্টার" else "Catalog Filters",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    TextButton(
                        onClick = {
                            onCategorySelect(null)
                            onLanguageSelect(null)
                            onClearAuthor()
                            showFilterSheet = false
                        },
                    ) {
                        Text(if (isBn) "রিসেট" else "Clear All")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = if (isBn) "ভাষা" else "Language",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = state.browseLanguage == null,
                        onClick = { onLanguageSelect(null) },
                        border = boooqdChipBorder(selected = state.browseLanguage == null),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(if (isBn) "সব ভাষা" else "All") },
                    )
                    FilterChip(
                        selected = state.browseLanguage == "bn",
                        onClick = { onLanguageSelect(if (state.browseLanguage == "bn") null else "bn") },
                        border = boooqdChipBorder(selected = state.browseLanguage == "bn"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(if (isBn) "বাংলা" else "Bengali") },
                    )
                    FilterChip(
                        selected = state.browseLanguage == "en",
                        onClick = { onLanguageSelect(if (state.browseLanguage == "en") null else "en") },
                        border = boooqdChipBorder(selected = state.browseLanguage == "en"),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(if (isBn) "ইংরেজি" else "English") },
                    )
                }

                if (state.categories.isNotEmpty()) {
                    Text(
                        text = if (isBn) "বিষয়" else "Topics",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilterChip(
                            selected = state.browseCategory == null,
                            onClick = { onCategorySelect(null) },
                            border = boooqdChipBorder(selected = state.browseCategory == null),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(if (isBn) "সব বিষয়" else "All Topics") },
                        )
                        state.categories.forEach { cat ->
                            FilterChip(
                                selected = state.browseCategory == cat.name,
                                onClick = {
                                    onCategorySelect(if (state.browseCategory == cat.name) null else cat.name)
                                },
                                border = boooqdChipBorder(selected = state.browseCategory == cat.name),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(cat.name) },
                            )
                        }
                    }
                }

                Button(
                    onClick = { showFilterSheet = false },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text(if (isBn) "ফলাফল দেখুন" else "Apply Filters")
                }
            }
        }
    }
}

@Composable
private fun BrowseLoadMoreRow(
    isLoading: Boolean,
    isBn: Boolean,
    onLoadMore: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        OutlinedButton(
            onClick = onLoadMore,
            enabled = !isLoading,
            shape = CircleShape,
            modifier = Modifier
                .height(48.dp)
                .testTag("browse_load_more"),
        ) {
            if (isLoading) {
                com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                    size = 20.dp,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Text(if (isBn) "আরও বই লোড করুন" else "Load More Books")
            }
        }
    }
}

@Composable
private fun BrowseListBookRow(
    book: Book,
    isBookmarked: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    onQuickRead: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
            BookCoverVisual(
                book = book,
                modifier = Modifier.width(62.dp),
                cornerRadius = 7.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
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
                val metaParts = buildList {
                    if (book.category.isNotBlank()) add(book.category)
                    add(Formatters.langLabel(book.language, lang))
                    Formatters.fileSize(book.sizeBytes, useBnDigits).takeIf { it.isNotEmpty() }?.let { add(it) }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (book.ratingAvg > 0.0) {
                        Icon(
                            Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = Formatters.digits(String.format(Locale.US, "%.1f", book.ratingAvg), useBnDigits),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Surface(
                    onClick = onQuickRead,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(40.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.AutoStories,
                            contentDescription = "Quick Read",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(
                    onClick = onBookmarkClick,
                    modifier = Modifier.minimumInteractiveComponentSize(),
                ) {
                    Icon(
                        imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = stringResource(R.string.action_bookmark),
                        tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowseAuthorShowcaseRow(
    author: AuthorSummary,
    isBn: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val coverBackdrop = remember(author.previewCovers) {
        author.previewCovers.firstOrNull { !it.isNullOrBlank() }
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
        Box(modifier = Modifier.fillMaxWidth()) {
            if (!coverBackdrop.isNullOrBlank()) {
                AsyncImage(
                    model = coverBackdrop,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.08f),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f),
                                Color.Transparent,
                            )
                        )
                    )
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.size(50.dp),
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
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${Formatters.number(author.bookCount, useBnDigits)} ${if (isBn) "টি বই" else "books"}" +
                            " · ${Formatters.number(author.totalDownloads, useBnDigits)} ${if (isBn) "ডাউনলোড" else "downloads"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (author.avgRating > 0.0) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFF59E0B).copy(alpha = 0.14f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                Icons.Filled.Star,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = Formatters.digits(String.format(Locale.US, "%.1f", author.avgRating), useBnDigits),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}
