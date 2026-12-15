package com.example.openshelf.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookOpeningLoader
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.TopTenShelfShowcase
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Modernized native Jetpack Compose home feed aligned with `BookvoidBd-main`:
 * - Same Centered 3D Poster Deck Hero + 4-second live waiting timer dots underneath
 * - Redesigned Top 10 Stage: Rank 1 elevated center, Ranks 2 & 3 tilted outward on left/right,
 *   and Ranks 4–10 leaning inside a 3D bookshelf with numbered level plaques 4..10
 * - All secondary sections cleanly folded by default with liquid-glass headers & quick previews
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: OpenShelfUiState,
    onSelectBook: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onExploreAllBooks: () -> Unit,
    onOpenDemandHub: () -> Unit,
    onOpenCollectionsHub: () -> Unit,
    onOpenAuthorsHub: () -> Unit,
    onOpenUpload: () -> Unit,
    onDismissAnnouncement: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMoreHomeFeed: () -> Unit = {},
    onRetryHomeFeed: () -> Unit = {},
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var heroIndex by remember { mutableIntStateOf(0) }

    // All auxiliary sections below Top 10 start cleanly folded
    var continueExpanded by remember { mutableStateOf(false) }
    var newlyAddedExpanded by remember { mutableStateOf(false) }
    var requestsExpanded by remember { mutableStateOf(false) }
    var topicsExpanded by remember { mutableStateOf(false) }
    var collectionsExpanded by remember { mutableStateOf(false) }
    var authorsExpanded by remember { mutableStateOf(false) }

    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    val shouldLoadMoreFeed by remember(
        state.homeFeedBooks.size,
        state.hasMoreHomeFeed,
        state.isLoadingHomeFeed,
        state.homeFeedError,
    ) {
        derivedStateOf {
            if (!state.hasMoreHomeFeed || state.isLoadingHomeFeed || state.homeFeedError != null) {
                false
            } else {
                val layoutInfo = listState.layoutInfo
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

    if (state.isLoadingHome && state.trendingBooks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BookOpeningLoader(sizeDp = 74.dp)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (isBn) "boooqd লাইব্রেরি লোড হচ্ছে..." else "Loading boooqd library...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    if (state.homeError != null && state.trendingBooks.isEmpty()) {
        val errorPullState = rememberPullToRefreshState()
        PullToRefreshBox(
            isRefreshing = state.isRefreshingHome,
            onRefresh = onRefresh,
            state = errorPullState,
            modifier = Modifier.fillMaxSize(),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = errorPullState,
                    isRefreshing = state.isRefreshingHome,
                    containerColor = glass.orbBg,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tone = BoooqdGlassTone.CARD,
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = state.homeError,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                        )
                        Button(
                            onClick = onRetry,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_retry_button"),
                        ) {
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Try Again")
                        }
                    }
                }
            }
        }
        return
    }

    val topTen = remember(state.trendingBooks) { state.trendingBooks.take(10) }
    val heroPosters = remember(state.newestBooks, state.trendingBooks) {
        val newestPool = state.newestBooks.filter { !it.coverUrl.isNullOrBlank() }
            .ifEmpty { state.newestBooks }
        val trendingPool = state.trendingBooks.filter { !it.coverUrl.isNullOrBlank() }
            .ifEmpty { state.trendingBooks }
        val half1 = newestPool.take(5)
        val seen = half1.map { it.id }.toSet()
        val half2 = trendingPool.filterNot { seen.contains(it.id) }.take(5)
        (half1 + half2).ifEmpty { topTen }
    }
    val rankById = remember(topTen) {
        topTen.mapIndexed { idx, book -> book.id to (idx + 1) }.toMap()
    }
    val safeHeroIdx = if (heroPosters.isNotEmpty()) heroIndex.coerceIn(0, heroPosters.lastIndex) else 0
    val activeHeroBookId = heroPosters.getOrNull(safeHeroIdx)?.id

    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = state.isRefreshingHome,
        onRefresh = onRefresh,
        state = pullState,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = state.isRefreshingHome,
                containerColor = glass.orbBg,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 0. Live Site Announcement Banner
            val announcement = state.activeAnnouncement
            if (announcement != null && !state.announcementDismissed) {
                item(key = "live_announcement") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.BAR,
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_announcement_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Outlined.Campaign,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                if (announcement.title.isNotBlank()) {
                                    Text(
                                        text = announcement.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                if (announcement.message.isNotBlank()) {
                                    Text(
                                        text = announcement.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onDismissAnnouncement,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 1. Centered Poster Deck Hero + Waiting Period Dots Underneath (Kept Same)
            if (heroPosters.isNotEmpty()) {
                item(key = "hero_poster_deck") {
                    CenteredPosterDeckHero(
                        posters = heroPosters,
                        activeIndex = safeHeroIdx,
                        rankById = rankById,
                        useBnDigits = bnDigits,
                        onChangeIndex = { next ->
                            heroIndex = ((next % heroPosters.size) + heroPosters.size) % heroPosters.size
                        },
                        onSelectBook = onSelectBook,
                    )
                }
            }

            // 2. Redesigned Top 10 Podium (1 elevated center, 2 & 3 tilted flanking) + Angled Shelf (4..10)
            if (topTen.isNotEmpty()) {
                item(key = "top_ten_chart") {
                    TopTenShelfShowcase(
                        topTen = topTen,
                        activeHeroBookId = activeHeroBookId,
                        isBn = isBn,
                        useBnDigits = bnDigits,
                        onSelectBook = onSelectBook,
                        onExploreAllBooks = onExploreAllBooks,
                    )
                }
            }

            // 3. Folded: Finish My Reading (`অসমাপ্ত পড়া`)
            if (state.readingProgress.isNotEmpty()) {
                item(key = "continue_reading") {
                    val first = state.readingProgress.first()
                    val firstPct = (first.fraction * 100f).toInt().coerceIn(4, 100)
                    FoldedSectionPanel(
                        title = if (isBn) "অসমাপ্ত পড়া" else "Finish Reading",
                        countText = Formatters.number(state.readingProgress.size, bnDigits),
                        icon = Icons.Outlined.AutoStories,
                        expanded = continueExpanded,
                        onToggleExpand = { continueExpanded = !continueExpanded },
                        testTag = "home_section_continue",
                        collapsedPreview = {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onResumeReading(first) }
                                    .padding(vertical = 2.dp),
                            ) {
                                BookCoverVisual(
                                    book = Book(
                                        id = first.bookId,
                                        title = first.bookTitle,
                                        author = first.bookAuthor,
                                        category = "",
                                        coverUrl = first.coverUrl,
                                    ),
                                    modifier = Modifier.width(26.dp),
                                    cornerRadius = 3.dp,
                                )
                                Text(
                                    text = first.bookTitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${Formatters.digits("${first.lastPage + 1}/${first.totalPages}", bnDigits)} (${Formatters.digits("$firstPct%", bnDigits)})",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.readingProgress.take(6).forEach { prog ->
                                ContinueReadingRowCard(
                                    prog = prog,
                                    lang = lang,
                                    useBnDigits = bnDigits,
                                    onClick = { onResumeReading(prog) },
                                )
                            }
                        }
                    }
                }
            }

            // 4. Folded: Newly Added Books (`নতুন যুক্ত হওয়া বই`)
            if (state.newestBooks.isNotEmpty()) {
                item(key = "newly_added_folded") {
                    val newestList = state.newestBooks.take(8)
                    FoldedSectionPanel(
                        title = if (isBn) "নতুন যুক্ত হওয়া বই" else "Newly Added",
                        countText = Formatters.number(newestList.size, bnDigits),
                        icon = Icons.Outlined.NewReleases,
                        expanded = newlyAddedExpanded,
                        onToggleExpand = { newlyAddedExpanded = !newlyAddedExpanded },
                        actionText = if (isBn) "সব" else "All",
                        onAction = onExploreAllBooks,
                        testTag = "home_section_newly_added",
                        foldedSummary = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-8).dp)) {
                                    newestList.take(3).forEachIndexed { idx, b ->
                                        Box(modifier = Modifier.zIndex((3 - idx).toFloat())) {
                                            BookCoverVisual(
                                                book = b,
                                                modifier = Modifier.width(20.dp),
                                                cornerRadius = 3.dp,
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = newestList.first().title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        },
                    ) {
                        val newestPairs = newestList.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            newestPairs.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BookCardItem(
                                        book = pair[0],
                                        isBookmarked = state.bookmarkedIds.contains(pair[0].id),
                                        useBnDigits = bnDigits,
                                        onClick = { onSelectBook(pair[0]) },
                                        onBookmarkClick = { onToggleBookmark(pair[0]) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (pair.size > 1) {
                                        BookCardItem(
                                            book = pair[1],
                                            isBookmarked = state.bookmarkedIds.contains(pair[1].id),
                                            useBnDigits = bnDigits,
                                            onClick = { onSelectBook(pair[1]) },
                                            onBookmarkClick = { onToggleBookmark(pair[1]) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Folded: Community Book Requests (`বইয়ের চাহিদা`)
            item(key = "requests_showcase_panel") {
                val topReqs = state.bookRequests.take(3)
                FoldedSectionPanel(
                    title = if (isBn) "বইয়ের চাহিদা" else "Book Requests",
                    countText = if (topReqs.isNotEmpty()) Formatters.number(topReqs.size, bnDigits) else null,
                    icon = Icons.Outlined.Whatshot,
                    expanded = requestsExpanded,
                    onToggleExpand = { requestsExpanded = !requestsExpanded },
                    actionText = if (isBn) "সব" else "All",
                    onAction = onOpenDemandHub,
                    testTag = "home_demand_banner",
                    foldedSummary = {
                        val leadReq = topReqs.firstOrNull()
                        if (leadReq != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = leadReq.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Text(
                                    text = "• ${Formatters.number(leadReq.voteCount, bnDigits)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        } else {
                            Text(
                                text = if (isBn) "নতুন বইয়ের অনুরোধ ও অবদান" else "Request or contribute books",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (topReqs.isEmpty()) {
                            Text(
                                text = if (isBn) "কোনো বই খুঁজে পাচ্ছেন না? নতুন অনুরোধ করুন" else "Can't find a book? Submit a community request",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            topReqs.forEach { req ->
                                BoooqdGlassSurface(
                                    onClick = onOpenDemandHub,
                                    shape = RoundedCornerShape(14.dp),
                                    tone = BoooqdGlassTone.SUBTLE,
                                    borderWidth = 0.75.dp,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (req.author.isNotBlank()) {
                                                Text(
                                                    text = req.author,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = Formatters.number(req.voteCount, bnDigits),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BoooqdGlassSurface(
                                onClick = onOpenDemandHub,
                                shape = RoundedCornerShape(12.dp),
                                tone = BoooqdGlassTone.PILL,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isBn) "বই অনুরোধ করুন" else "Request a Book",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenUpload,
                                shape = RoundedCornerShape(12.dp),
                                color = glass.lensBg,
                                border = BorderStroke(1.dp, glass.lensBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (isBn) "অবদান রাখুন" else "Contribute",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Folded: Explore Topics Directory (`বিষয়ভিত্তিক তালিকা`)
            if (state.categories.isNotEmpty()) {
                item(key = "topics_directory") {
                    val cats = state.categories.take(24)
                    FoldedSectionPanel(
                        title = if (isBn) "বিষয়ভিত্তিক তালিকা" else "Explore Topics",
                        countText = Formatters.number(state.categories.size, bnDigits),
                        icon = Icons.Outlined.Category,
                        expanded = topicsExpanded,
                        onToggleExpand = { topicsExpanded = !topicsExpanded },
                        actionText = if (isBn) "সব" else "All",
                        onAction = onExploreAllBooks,
                        testTag = "home_section_topics",
                        foldedSummary = {
                            Text(
                                text = cats.take(3).joinToString(" · ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    ) {
                        val rows = cats.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            rows.forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    pair.forEach { cat ->
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { onSelectCategory(cat.name) }
                                                .testTag("topic_chip_${cat.id}"),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = cat.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            )
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Folded: Curated Booklists & Somogro (`নির্বাচিত বুকলিস্ট ও সমগ্র`)
            if (state.publicCollections.isNotEmpty()) {
                item(key = "collections_rail") {
                    val colList = state.publicCollections.take(10)
                    FoldedSectionPanel(
                        title = if (isBn) "নির্বাচিত বুকলিস্ট ও সমগ্র" else "Curated Booklists",
                        countText = Formatters.number(colList.size, bnDigits),
                        icon = Icons.Outlined.PlaylistPlay,
                        expanded = collectionsExpanded,
                        onToggleExpand = { collectionsExpanded = !collectionsExpanded },
                        actionText = if (isBn) "সব" else "All",
                        onAction = onOpenCollectionsHub,
                        testTag = "home_section_collections",
                        foldedSummary = {
                            Text(
                                text = colList.take(2).joinToString(" · ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(colList, key = { "col_${it.id}" }) { col ->
                                CollectionCardItem(
                                    collection = col,
                                    lang = lang,
                                    useBnDigits = bnDigits,
                                    onClick = { onSelectCollection(col) },
                                    modifier = Modifier.width(236.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 8. Folded: Featured Authors (`জনপ্রিয় লেখকবৃন্দ`)
            if (state.authors.isNotEmpty()) {
                item(key = "authors_rail") {
                    val authorList = state.authors.take(12)
                    FoldedSectionPanel(
                        title = if (isBn) "জনপ্রিয় লেখকবৃন্দ" else "Featured Authors",
                        countText = Formatters.number(authorList.size, bnDigits),
                        icon = Icons.Outlined.Group,
                        expanded = authorsExpanded,
                        onToggleExpand = { authorsExpanded = !authorsExpanded },
                        actionText = if (isBn) "সব" else "All",
                        onAction = onOpenAuthorsHub,
                        testTag = "home_section_authors",
                        foldedSummary = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy((-6).dp)) {
                                    authorList.take(3).forEachIndexed { idx, a ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface),
                                            modifier = Modifier
                                                .size(22.dp)
                                                .zIndex((3 - idx).toFloat()),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = a.name.take(1).uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = authorList.take(2).joinToString(", ") { it.name },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                        },
                    ) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(authorList, key = { "auth_${it.name}" }) { author ->
                                FeaturedAuthorVerticalCard(
                                    author = author,
                                    lang = lang,
                                    useBnDigits = bnDigits,
                                    onClick = { onSelectAuthor(author.name) },
                                )
                            }
                        }
                    }
                }
            }

            // 9. Vertical 2-Column Bookshelf Feed (5 rows x 2 columns = 10 books per auto-paginated chunk)
            val shelfFeedBooks = state.homeFeedBooks.ifEmpty { state.newestBooks.take(10) }
            if (shelfFeedBooks.isNotEmpty()) {
                item(key = "home_shelf_feed_header") {
                    val glass = LocalBoooqdGlass.current
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = if (isBn) "আরও বইয়ের শেল্ফ" else "Bookshelf Feed",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Surface(
                                shape = CircleShape,
                                color = glass.barBg,
                                border = BorderStroke(1.dp, glass.border),
                            ) {
                                Text(
                                    text = Formatters.number(shelfFeedBooks.size, bnDigits),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(CircleShape)
                                .clickable(onClick = onExploreAllBooks)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("home_shelf_view_all"),
                        ) {
                            Text(
                                text = if (isBn) "সব দেখুন" else "View All",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(3.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }

                val shelfPairs = shelfFeedBooks.chunked(2)
                items(
                    count = shelfPairs.size,
                    key = { idx -> "home_shelf_row_${shelfPairs[idx].first().id}_$idx" },
                ) { rowIdx ->
                    val pair = shelfPairs[rowIdx]
                    val glass = LocalBoooqdGlass.current
                    val plankColor = lerp(
                        MaterialTheme.colorScheme.surfaceVariant,
                        MaterialTheme.colorScheme.primary,
                        if (glass.isDark) 0.14f else 0.08f,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_shelf_row_$rowIdx"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BookCardItem(
                                book = pair[0],
                                isBookmarked = state.bookmarkedIds.contains(pair[0].id),
                                useBnDigits = bnDigits,
                                onClick = { onSelectBook(pair[0]) },
                                onBookmarkClick = { onToggleBookmark(pair[0]) },
                                modifier = Modifier.weight(1f),
                            )
                            if (pair.size > 1) {
                                BookCardItem(
                                    book = pair[1],
                                    isBookmarked = state.bookmarkedIds.contains(pair[1].id),
                                    useBnDigits = bnDigits,
                                    onClick = { onSelectBook(pair[1]) },
                                    onBookmarkClick = { onToggleBookmark(pair[1]) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }

                        // Subtle architectural shelf plank ledge beneath every 2-book row
                        Spacer(Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(plankColor),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = if (glass.isDark) 0.36f else 0.08f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                        )
                    }
                }

                // Auto-pagination Footer Status
                item(key = "home_shelf_pagination_footer") {
                    val glass = LocalBoooqdGlass.current
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            state.isLoadingHomeFeed -> {
                                Surface(
                                    shape = CircleShape,
                                    color = glass.barBg,
                                    border = BorderStroke(1.dp, glass.border),
                                    modifier = Modifier.testTag("home_shelf_loading_more"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(15.dp),
                                            strokeWidth = 2.dp,
                                            strokeCap = StrokeCap.Round,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = if (isBn) "আরও বই লোড হচ্ছে..." else "Loading more books...",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            state.homeFeedError != null -> {
                                Surface(
                                    onClick = onRetryHomeFeed,
                                    shape = CircleShape,
                                    color = glass.barBg,
                                    border = boooqdGlassStroke(borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("home_shelf_retry_more"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudDownload,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isBn) "আরও লোড করতে ট্যাপ করুন" else "Tap to load more",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                            }

                            !state.hasMoreHomeFeed -> {
                                Text(
                                    text = if (isBn) "সব বই দেখানো হয়েছে" else "You've reached the end of the shelf",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scroll-to-Top Floating Liquid-Glass Orb (`ScrollToTopButton`)
        AnimatedVisibility(
            visible = showScrollTop,
            enter = BoooqdMotion.fabEnter(),
            exit = BoooqdMotion.fabExit(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 92.dp),
        ) {
            Surface(
                onClick = {
                    coroutineScope.launch { listState.animateScrollToItem(0) }
                },
                shape = CircleShape,
                color = glass.orbBg,
                border = boooqdGlassStroke(),
                modifier = Modifier
                    .size(48.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape, clip = false),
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

/**
 * Reusable liquid-glass collapsible panel (`vector-panel` / `liquid-glass-card`) so every
 * secondary section on the Home screen remains neatly folded until tapped.
 */
@Composable
private fun FoldedSectionPanel(
    title: String,
    countText: String?,
    icon: ImageVector,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    testTag: String,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    foldedSummary: (@Composable () -> Unit)? = null,
    collapsedPreview: (@Composable ColumnScope.() -> Unit)? = null,
    expandedContent: @Composable ColumnScope.() -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "${testTag}_chevron",
    )

    BoooqdGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.BAR,
        shadowElevation = if (glass.isDark) 0.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .animateContentSize(animationSpec = BoooqdMotion.spatialSpring())
            .testTag(testTag),
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (!countText.isNullOrBlank()) {
                                Text(
                                    text = "($countText)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (!expanded && foldedSummary != null) {
                            Spacer(Modifier.height(2.dp))
                            foldedSummary()
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (expanded && actionText != null && onAction != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onAction)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = actionText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = glass.orbBg,
                        border = boooqdGlassStroke(width = 0.75.dp),
                        modifier = Modifier.size(34.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = if (expanded) "Collapse" else "Expand",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(chevronRot),
                            )
                        }
                    }
                }
            }

            if (!expanded && collapsedPreview != null) {
                collapsedPreview()
            }

            AnimatedVisibility(
                visible = expanded,
                enter = BoooqdMotion.expandPanelEnter(),
                exit = BoooqdMotion.collapsePanelExit(),
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    expandedContent()
                }
            }
        }
    }
}

/**
 * Exact native port of `HeroPosterCarousel` from `BookvoidBd/src/components/screens/HomeScreen.tsx`.
 * Auto-advances every 4000ms unless dragging, displays animated progress dot indicator and rank numerals.
 */
@Composable
private fun CenteredPosterDeckHero(
    posters: List<Book>,
    activeIndex: Int,
    rankById: Map<String, Int>,
    useBnDigits: Boolean,
    onChangeIndex: (Int) -> Unit,
    onSelectBook: (Book) -> Unit,
) {
    val activeBook = posters[activeIndex]
    val glass = LocalBoooqdGlass.current
    val bgColor = MaterialTheme.colorScheme.background
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    // 4-second auto-advance waiting period timer matching `HERO_AUTO_ADVANCE_MS = 4000`
    val dotProgress = remember { Animatable(0f) }
    LaunchedEffect(activeIndex, isDragging, posters.size) {
        if (!isDragging && posters.size > 1) {
            dotProgress.snapTo(0f)
            dotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4000, easing = LinearEasing),
            )
            onChangeIndex(activeIndex + 1)
        } else if (posters.size <= 1) {
            dotProgress.snapTo(1f)
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(312.dp)
                .pointerInput(posters.size, activeIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragAccum = 0f
                            isDragging = true
                        },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum = (dragAccum + dragAmount).coerceIn(-160f, 160f)
                        },
                        onDragEnd = {
                            isDragging = false
                            if (dragAccum <= -42f) {
                                onChangeIndex(activeIndex + 1)
                            } else if (dragAccum >= 42f) {
                                onChangeIndex(activeIndex - 1)
                            }
                            dragAccum = 0f
                        },
                        onDragCancel = {
                            isDragging = false
                            dragAccum = 0f
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            if (!activeBook.coverUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = activeBook.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(18.dp)
                        .graphicsLayer { alpha = if (glass.isDark) 0.18f else 0.12f },
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to bgColor.copy(alpha = 0.16f),
                            0.45f to Color.Transparent,
                            1f to bgColor.copy(alpha = 0.28f),
                        ),
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to bgColor.copy(alpha = 0.30f),
                            0.25f to Color.Transparent,
                            0.75f to Color.Transparent,
                            1f to bgColor.copy(alpha = 0.30f),
                        ),
                    ),
            )

            // Centered 3D-Scaled Poster Deck (rel in -2..2)
            val total = posters.size
            posters.forEachIndexed { idx, posterBook ->
                var rel = idx - activeIndex
                if (total > 2) {
                    if (rel > total / 2) rel -= total
                    if (rel < -total / 2) rel += total
                }
                val absRel = abs(rel)
                if (absRel <= 2) {
                    val isCenter = rel == 0
                    val targetScale = when (absRel) {
                        0 -> 1.0f
                        1 -> 0.80f
                        else -> 0.64f
                    }
                    val targetAlpha = when (absRel) {
                        0 -> 1.0f
                        1 -> 0.82f
                        else -> 0.44f
                    }
                    val scale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = BoooqdMotion.spatialSpring(),
                        label = "deck_scale_$idx",
                    )
                    val alpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        animationSpec = BoooqdMotion.effectsSpring(),
                        label = "deck_alpha_$idx",
                    )
                    val translateXPx by animateFloatAsState(
                        targetValue = rel * 138f,
                        animationSpec = BoooqdMotion.spatialSpring(),
                        label = "deck_tx_$idx",
                    )

                    Box(
                        modifier = Modifier
                            .zIndex(if (isCenter) 30f else if (absRel == 1) 20f else 10f)
                            .graphicsLayer {
                                translationX = translateXPx * density + dragAccum * 0.35f
                                scaleX = scale
                                scaleY = scale
                                this.alpha = alpha
                            }
                            .width(184.dp)
                            .clickable {
                                if (isCenter) onSelectBook(posterBook) else onChangeIndex(idx)
                            }
                            .testTag(if (isCenter) "hero_center_poster" else "hero_side_poster_$idx"),
                    ) {
                        BookCoverVisual(
                            book = posterBook,
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 12.dp,
                            rankBadge = rankById[posterBook.id],
                            useBnDigits = useBnDigits,
                        )
                    }
                }
            }

            // Left / Right Circular Liquid-Glass Controls
            if (posters.size > 1) {
                Surface(
                    onClick = { onChangeIndex(activeIndex - 1) },
                    shape = CircleShape,
                    color = glass.orbBg,
                    border = boooqdGlassStroke(),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 10.dp)
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .zIndex(40f)
                        .testTag("hero_prev_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    onClick = { onChangeIndex(activeIndex + 1) },
                    shape = CircleShape,
                    color = glass.orbBg,
                    border = boooqdGlassStroke(),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .minimumInteractiveComponentSize()
                        .size(42.dp)
                        .zIndex(40f)
                        .testTag("hero_next_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Minimal Interactive Slide Dots with Live Auto-Advance Waiting Pill Progress
            if (posters.size > 1) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 4.dp)
                        .zIndex(40f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    posters.forEachIndexed { idx, _ ->
                        val isActive = idx == activeIndex
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (isActive) 28.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                                )
                                .clickable { onChangeIndex(idx) },
                        ) {
                            if (isActive) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(dotProgress.value.coerceIn(0.05f, 1f))
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinueReadingRowCard(
    prog: ReadingProgress,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        tone = BoooqdGlassTone.SUBTLE,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverVisual(
                book = Book(
                    id = prog.bookId,
                    title = prog.bookTitle,
                    author = prog.bookAuthor,
                    category = "",
                    coverUrl = prog.coverUrl,
                ),
                modifier = Modifier.width(38.dp),
                cornerRadius = 5.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = prog.bookTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(prog.fraction.coerceIn(0.04f, 1f))
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
                Text(
                    text = if (lang == AppLang.BN) {
                        "পৃষ্ঠা ${Formatters.digits("${prog.lastPage + 1}", useBnDigits)} / ${Formatters.digits("${prog.totalPages}", useBnDigits)}"
                    } else {
                        "${prog.lastPage + 1}/${prog.totalPages}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FeaturedAuthorVerticalCard(
    author: AuthorSummary,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.width(136.dp),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(46.dp),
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
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${Formatters.number(author.bookCount, useBnDigits)} " +
                        if (lang == AppLang.BN) "টি বই" else "books",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
