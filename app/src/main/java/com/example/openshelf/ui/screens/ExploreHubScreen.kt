package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AvatarStackGroup
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CreatorBadgeSpec
import com.example.openshelf.ui.components.CreatorBadgeTone
import com.example.openshelf.ui.components.DissolvingSearchInput
import com.example.openshelf.ui.components.HexBadgeMedallion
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
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdPrismLensEffect
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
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
    val count: Int,
)

private val REQUEST_EDITION_COLORS = listOf(
    Color(0xFF1B3B36) to Color(0xFF4B8A7E),
    Color(0xFF381E1A) to Color(0xFF8F5F51),
    Color(0xFF1A2433) to Color(0xFF526F99),
    Color(0xFF2B1B24) to Color(0xFF8C5875),
)

/**
 * OpenShelf Community Hub mirroring BookvoidBd's Hub screens:
 * - Tab 0: `DemandScreen.tsx` (Active vs Fulfilled book requests, archival 2:3 request covers & orange Vote pills)
 * - Tab 1: `CollectionsScreen.tsx` (Somogro / Curated / Series booklists)
 * - Tab 2: `AuthorsScreen.tsx` (Showcase cards with blurred cover backdrop, avatar, 3-col metrics & HexBadgeMedallions)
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
    onRefresh: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val tabIdx = state.activeHubSection.coerceIn(0, 3)

    var showRequestDialog by remember { mutableStateOf(false) }
    var demandTab by remember { mutableStateOf("open") } // open vs fulfilled
    var demandQuery by remember { mutableStateOf("") }
    var demandSortNewest by remember { mutableStateOf(false) }
    var collectionKindFilter by remember { mutableStateOf("all") }
    var authorQuery by remember { mutableStateOf("") }
    var spotlightAuthor by remember { mutableStateOf<AuthorSummary?>(null) }

    val listStates = remember { List(4) { androidx.compose.foundation.lazy.LazyListState() } }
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

    BackHandler(enabled = spotlightAuthor != null) {
        spotlightAuthor = null
    }

    val tabs = listOf(
        HubTabSpec(3, "Explore", "সব", Icons.Filled.Explore, Icons.Outlined.Explore, state.homeFeedBooks.size),
        HubTabSpec(0, "Requests", "চাহিদা", Icons.Filled.Whatshot, Icons.Outlined.Whatshot, state.bookRequests.size),
        HubTabSpec(1, "Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, state.publicCollections.size),
        HubTabSpec(2, "Authors", "লেখক", Icons.Filled.Group, Icons.Outlined.Group, state.authors.size),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Prism Warp Liquid-Glass 4-Section Capsule
        BoooqdGlassSurface(
            shape = CircleShape,
            tone = BoooqdGlassTone.BAR,
            prismStrength = 1.25f,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                tabs.forEach { tab ->
                    val active = tabIdx == tab.index
                    val tabInteraction = remember { MutableInteractionSource() }
                    val pillModifier = Modifier
                        .weight(1f)
                        .boooqdPressScale(tabInteraction)
                        .clip(CircleShape)
                        .let { base ->
                            if (active) {
                                base.boooqdPrismLensEffect(
                                    cornerRadiusDp = 24f,
                                    animated = true,
                                    prismStrength = 1.15f,
                                    borderWidthDp = 0.9f,
                                )
                            } else {
                                base
                            }
                        }
                        .testTag("hub_tab_${tab.titleEn.lowercase(Locale.US)}")
                    Surface(
                        onClick = { onSelectSection(tab.index) },
                        interactionSource = tabInteraction,
                        shape = CircleShape,
                        color = if (active) glass.lensBg else Color.Transparent,
                        modifier = pillModifier,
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
                                size = 14.dp,
                            )
                            Spacer(Modifier.width(3.dp))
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
            AnimatedContent(
                targetState = tabIdx,
                transitionSpec = { BoooqdMotion.fadeThrough() },
                label = "hub_tab_content",
                modifier = Modifier.fillMaxSize(),
            ) { currentTab ->
            when (currentTab) {
            3 -> {
                val showExploreScrollTop by remember {
                    derivedStateOf { listStates[3].firstVisibleItemIndex >= 2 }
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        state = listStates[3],
                        contentPadding = PaddingValues(top = 8.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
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
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = showExploreScrollTop,
                        enter = BoooqdMotion.fabEnter(),
                        exit = BoooqdMotion.fabExit(),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 96.dp),
                    ) {
                        BoooqdGlassSurface(
                            onClick = {
                                coroutineScope.launch { listStates[3].animateScrollToItem(0) }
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
            0 -> {
                val filteredRequests = remember(state.bookRequests, demandTab, demandQuery, demandSortNewest) {
                    val q = demandQuery.trim().lowercase(Locale.US)
                    state.bookRequests
                        .filter { req ->
                            val statusOk = if (demandTab == "fulfilled") req.status == "fulfilled" else req.status != "fulfilled"
                            val queryOk = q.isEmpty() || req.title.lowercase(Locale.US).contains(q) || req.author.lowercase(Locale.US).contains(q)
                            statusOk && queryOk
                        }
                        .let { list ->
                            if (demandSortNewest) list.sortedByDescending { it.createdAt }
                            else list.sortedByDescending { it.voteCount }
                        }
                }

                LazyColumn(
                    state = listStates[0],
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "req_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "পাঠকদের বইয়ের চাহিদা" else "Community Book Requests",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = if (isBn) "যে বইগুলো চান সেগুলোতে ভোট দিন" else "Vote on books you want added next",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = { showRequestDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("demand_new_request_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "অনুরোধ" else "Request")
                                }
                            }

                            BoooqdGlassSurface(
                                shape = CircleShape,
                                tone = BoooqdGlassTone.BAR,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                            ) {
                                DissolvingSearchInput(
                                    query = demandQuery,
                                    onQueryChange = { demandQuery = it },
                                    placeholder = if (isBn) "অনুরোধ খুঁজুন..." else "Filter requested books...",
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(start = 12.dp, end = 6.dp)
                                                .size(18.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                FilterChip(
                                    selected = demandTab == "open",
                                    onClick = { demandTab = "open" },
                                    label = { Text(if (isBn) "চলমান" else "Active") },
                                )
                                FilterChip(
                                    selected = demandTab == "fulfilled",
                                    onClick = { demandTab = "fulfilled" },
                                    label = { Text(if (isBn) "সম্পন্ন" else "Fulfilled") },
                                )
                                Spacer(Modifier.weight(1f))
                                FilterChip(
                                    selected = !demandSortNewest,
                                    onClick = { demandSortNewest = false },
                                    label = { Text(if (isBn) "সর্বোচ্চ ভোট" else "Top Voted") },
                                )
                                FilterChip(
                                    selected = demandSortNewest,
                                    onClick = { demandSortNewest = true },
                                    label = { Text(if (isBn) "নতুন" else "Newest") },
                                )
                            }
                        }
                    }

                    if (filteredRequests.isEmpty()) {
                        item(key = "req_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 42.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (isBn) "কোনো অনুরোধ পাওয়া যায়নি।" else "No matching requests found.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(filteredRequests, key = { _, it -> "req_${it.id}" }) { idx, req ->
                            val voted = state.votedRequestIds.contains(req.id)
                            val fulfilledId = req.fulfilledBookId?.takeIf { req.status == "fulfilled" && it.isNotBlank() }
                            DemandRequestCard(
                                request = req,
                                voted = voted,
                                fulfilledBookId = fulfilledId,
                                isBn = isBn,
                                bnDigits = bnDigits,
                                onToggleVote = { onToggleVote(req) },
                                onOpenFulfilledBook = onOpenFulfilledBook,
                                modifier = Modifier.boooqdStaggeredEntrance(idx),
                            )
                        }
                    }
                }
            }
            1 -> {
                val filteredCollections = remember(state.publicCollections, collectionKindFilter) {
                    if (collectionKindFilter == "all") {
                        state.publicCollections
                    } else {
                        state.publicCollections.filter { it.kind.equals(collectionKindFilter, ignoreCase = true) }
                    }
                }
                LazyColumn(
                    state = listStates[1],
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "col_filters") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                "all" to (if (isBn) "সব" else "All"),
                                "somogro" to (if (isBn) "সমগ্র" else "Complete Works"),
                                "curated" to (if (isBn) "নির্বাচিত" else "Curated"),
                                "series" to (if (isBn) "সিরিজ" else "Series"),
                            ).forEach { (key, label) ->
                                FilterChip(
                                    selected = collectionKindFilter == key,
                                    onClick = { collectionKindFilter = key },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                    itemsIndexed(filteredCollections, key = { _, it -> "hubcol_${it.id}" }) { idx, col ->
                        CollectionCardItem(
                            collection = col,
                            lang = lang,
                            useBnDigits = bnDigits,
                            onClick = { onSelectCollection(col) },
                            modifier = Modifier
                                .boooqdStaggeredEntrance(idx)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
            else -> {
                val filteredAuthors = remember(state.authors, authorQuery) {
                    val q = authorQuery.trim().lowercase(Locale.US)
                    if (q.isEmpty()) state.authors else state.authors.filter { it.name.lowercase(Locale.US).contains(q) }
                }
                LazyColumn(
                    state = listStates[2],
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "auth_search") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BoooqdGlassSurface(
                                shape = CircleShape,
                                tone = BoooqdGlassTone.BAR,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                            ) {
                                DissolvingSearchInput(
                                    query = authorQuery,
                                    onQueryChange = { authorQuery = it },
                                    placeholder = if (isBn) "লেখকের নাম খুঁজুন..." else "Search authors...",
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .padding(start = 12.dp, end = 6.dp)
                                                .size(18.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 4.dp),
                                )
                            }
                            if (filteredAuthors.isNotEmpty()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                ) {
                                    AvatarStackGroup(
                                        authors = filteredAuthors,
                                        onAuthorClick = { spotlightAuthor = it },
                                    )
                                    Text(
                                        text = if (isBn) "লেখক দেখতে ট্যাপ করুন" else "Tap avatars to fan & spotlight",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                    itemsIndexed(filteredAuthors, key = { _, it -> "hubauth_${it.name}" }) { idx, author ->
                        AuthorDirectoryShowcaseCard(
                            author = author,
                            isBn = isBn,
                            useBnDigits = bnDigits,
                            onClick = { onSelectAuthor(author.name) },
                            modifier = Modifier.boooqdStaggeredEntrance(idx),
                        )
                    }
                }
            }
        }
        }
        }
    }

    // Author Spotlight Modal Bottom Sheet (shows books by author + Browse All button)
    spotlightAuthor?.let { author ->
        val authorBooks = remember(state.allCachedBooks, state.browseResults, author.name) {
            (state.allCachedBooks + state.browseResults)
                .distinctBy { it.id }
                .filter { it.author.equals(author.name, ignoreCase = true) }
        }
        ModalBottomSheet(
            onDismissRequest = { spotlightAuthor = null },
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
                                SubcomposeAsyncImage(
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
                            onClick = {
                                spotlightAuthor = null
                                onSelectBook(bk)
                            },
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
                                Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val name = author.name
                        spotlightAuthor = null
                        onSelectAuthor(name)
                    },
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

    if (showRequestDialog) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var shakeTrigger by remember { mutableIntStateOf(0) }
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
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
                            onCreateRequest(title, author, null, note.ifBlank { null })
                            celebration?.fireConfetti()
                            showRequestDialog = false
                        }
                    },
                ) {
                    Text(if (isBn) "জমা দিন" else "Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun DemandRequestCard(
    request: BookRequest,
    voted: Boolean,
    fulfilledBookId: String?,
    isBn: Boolean,
    bnDigits: Boolean,
    onToggleVote: () -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val paletteIdx = (request.title.length + (request.author.firstOrNull()?.code ?: 0)) % REQUEST_EDITION_COLORS.size
    val (bgColor, ruleColor) = REQUEST_EDITION_COLORS[paletteIdx]
    val voteOrange = Color(0xFFF59E0B)

    BoooqdGlassSurface(
        onClick = fulfilledBookId?.let { id -> { onOpenFulfilledBook(id) } },
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Archival 2:3 Mini Spine Request Cover (`DemandScreen.tsx`)
            Box(
                modifier = Modifier
                    .width(50.dp)
                    .aspectRatio(2f / 3f)
                    .clip(RoundedCornerShape(topStart = 2.dp, bottomStart = 2.dp, topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(bgColor)
                    .padding(5.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier = Modifier
                            .width(12.dp)
                            .height(1.dp)
                            .background(ruleColor),
                    )
                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = request.author,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = request.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = request.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!request.note.isNullOrBlank()) {
                    Text(
                        text = request.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (request.status == "fulfilled") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (fulfilledBookId != null) {
                                if (isBn) "লাইব্রেরিতে যুক্ত • পড়ুন" else "Fulfilled • Tap to open"
                            } else {
                                if (isBn) "লাইব্রেরিতে যুক্ত হয়েছে" else "Fulfilled"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            // Orange/Amber Animated VoteButton Pill (#18 Animated Like/Vote + #2 Number pop-in)
            val voteInteraction = remember { MutableInteractionSource() }
            val ringProgress = remember { Animatable(1f) }
            var pulseSeed by remember { mutableIntStateOf(0) }
            LaunchedEffect(voted) {
                if (voted && pulseSeed > 0) {
                    ringProgress.snapTo(0f)
                    ringProgress.animateTo(1f, tween(380, easing = BoooqdMotion.EaseOutCurve))
                }
            }

            Box(contentAlignment = Alignment.Center) {
                if (ringProgress.value < 1f) {
                    val p = ringProgress.value
                    Canvas(modifier = Modifier.size(62.dp)) {
                        drawCircle(
                            color = voteOrange.copy(alpha = (1f - p) * 0.55f),
                            radius = size.minDimension * (0.30f + p * 0.42f),
                            style = Stroke(width = 2.5f * (1f - p * 0.5f)),
                        )
                    }
                }
                Surface(
                    onClick = {
                        pulseSeed++
                        onToggleVote()
                    },
                    interactionSource = voteInteraction,
                    shape = RoundedCornerShape(14.dp),
                    color = if (voted) voteOrange else voteOrange.copy(alpha = 0.14f),
                    contentColor = if (voted) Color.White else voteOrange,
                    modifier = Modifier
                        .boooqdPressScale(voteInteraction)
                        .minimumInteractiveComponentSize()
                        .width(56.dp)
                        .testTag("vote_req_${request.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BoooqdIconSwap(
                            icon = if (voted) Icons.Filled.ArrowUpward else Icons.Outlined.ArrowUpward,
                            contentDescription = "Upvote",
                            tint = if (voted) Color.White else voteOrange,
                            size = 18.dp,
                        )
                        RollingNumberText(
                            text = Formatters.number(request.voteCount, bnDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (voted) Color.White else voteOrange,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorDirectoryShowcaseCard(
    author: AuthorSummary,
    isBn: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val validCovers = remember(author.previewCovers) {
        author.previewCovers.filterNotNull().filter { it.isNotBlank() }.take(3)
    }
    val badges = remember(author, isBn) {
        listOf(
            CreatorBadgeSpec(
                id = "author_shelf",
                title = if (isBn) "প্রকাশিত লেখক" else "Published Author",
                description = "",
                tone = CreatorBadgeTone.INDIGO,
                unlocked = author.bookCount >= 1,
                icon = Icons.Filled.AutoStories,
            ),
            CreatorBadgeSpec(
                id = "reader_fav",
                title = if (isBn) "পাঠকপ্রিয়" else "Reader Favorite",
                description = "",
                tone = CreatorBadgeTone.AMBER,
                unlocked = author.totalDownloads >= 500 || author.avgRating >= 4.3,
                icon = Icons.Filled.Star,
            ),
            CreatorBadgeSpec(
                id = "prolific",
                title = if (isBn) "সমৃদ্ধ সংগ্রহ" else "Prolific Voice",
                description = "",
                tone = CreatorBadgeTone.EMERALD,
                unlocked = author.bookCount >= 3,
                icon = Icons.Filled.WorkspacePremium,
            ),
        )
    }

    val glass = LocalBoooqdGlass.current

    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .fillMaxWidth()
            .testTag("author_showcase_${author.name}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top Blurred Cover Strip Banner + Overlapping Avatar
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                )
                            )
                        ),
                ) {
                    if (validCovers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.32f)
                                .blur(3.dp),
                        ) {
                            validCovers.forEach { coverUrl ->
                                SubcomposeAsyncImage(
                                    model = coverUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize(),
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, glass.cardBg.copy(alpha = 0.85f))
                                )
                            ),
                    )
                }

                // Centered Overlapping Circular Avatar
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 26.dp)
                        .size(64.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!author.avatarUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = author.avatarUrl,
                                contentDescription = author.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = author.name.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (author.bookCount >= 3) {
                        Icon(
                            Icons.Filled.Verified,
                            contentDescription = "Verified",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                val primaryCategory = author.categories.firstOrNull()
                if (!primaryCategory.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = primaryCategory,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                }

                // 3-Column Metrics Strip (`Books | Downloads | ★`)
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    tone = BoooqdGlassTone.SUBTLE,
                    borderWidth = 0.75.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            RollingNumberText(
                                text = Formatters.number(author.bookCount, useBnDigits),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = if (isBn) "বই" else "Books",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            RollingNumberText(
                                text = Formatters.number(author.totalDownloads, useBnDigits),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = if (isBn) "ডাউনলোড" else "Downloads",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            val ratingStr = if (author.avgRating > 0.0) {
                                Formatters.digits(String.format(Locale.US, "%.1f ★", author.avgRating), useBnDigits)
                            } else "—"
                            RollingNumberText(
                                text = ratingStr,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF59E0B),
                            )
                            Text(
                                text = if (isBn) "রেটিং" else "Rating",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Mini Hexagonal Medallions Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    badges.forEach { badge ->
                        HexBadgeMedallion(badge = badge, sizeDp = 30.dp)
                    }
                }
            }
        }
    }
}
