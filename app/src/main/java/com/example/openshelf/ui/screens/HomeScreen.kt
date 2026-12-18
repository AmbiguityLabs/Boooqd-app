package com.example.openshelf.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.FoldedSectionPanel
import com.example.openshelf.ui.components.HomeDiscoverSkeleton
import com.example.openshelf.ui.components.InteractiveBookCardStack
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.components.TopTenShelfShowcase
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Focused Home screen showcase:
 * - Live announcement banner (when active)
 * - Centered 3D Poster Deck Hero + 4-second live waiting timer dots
 * - Top 10 Stage: Rank 1 elevated center, Ranks 2 & 3 tilted flanking, Ranks 4–10 bookshelf
 * - Finish Reading (`অসমাপ্ত পড়া`) when reading progress exists
 * All catalog discovery sections (Newly Added through Bookshelf Feed) live in the Explore tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: OpenShelfUiState,
    onSelectBook: (Book) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onExploreAllBooks: () -> Unit,
    onDismissAnnouncement: () -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    onOpenOfflineDownloads: () -> Unit = {},
    onOpenRequests: () -> Unit = {},
    onToggleRequestVote: (BookRequest) -> Unit = {},
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var heroIndex by remember { mutableIntStateOf(0) }
    var continueExpanded by remember { mutableStateOf(false) }

    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
    }

    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val homeTitle = if (isBn) "হোম শেল্ফ" else "Discover"
    LaunchedEffect(listState, isBn) {
        snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
            .collectLatest { (idx, off) ->
                val fraction = if (idx > 0) 1f else (off / 180f).coerceIn(0f, 1f)
                scrollCollapse?.reportScroll(OpenShelfTab.HOME, homeTitle, fraction)
            }
    }

    val homePhase = when {
        state.isLoadingHome && state.trendingBooks.isEmpty() -> "loading"
        state.homeError != null && state.trendingBooks.isEmpty() -> "error"
        else -> "content"
    }

    AnimatedContent(
        targetState = homePhase,
        transitionSpec = { BoooqdMotion.fadeThrough() },
        label = "home_phase",
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds(),
    ) { phase ->
        if (phase == "loading") {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = boooqdBottomNavClearance()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ShimmerSweepText(
                    text = if (isBn) "লোড হচ্ছে..." else "Loading...",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    baseColor = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HomeDiscoverSkeleton()
            }
            return@AnimatedContent
        }

        if (phase == "error") {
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
                            Icon(
                                imageVector = if (state.isOffline) Icons.Rounded.WifiOff else Icons.Rounded.Refresh,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(28.dp),
                            )
                            Text(
                                text = if (state.isOffline) {
                                    if (isBn) "সংযোগ নেই" else "Offline"
                                } else {
                                    state.homeError.orEmpty().ifBlank { if (isBn) "লোড হয়নি" else "Couldn't load" }
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRetry,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_retry_button"),
                                ) {
                                    Text(if (isBn) "আবার" else "Retry")
                                }
                                if (state.offlineReadyCount > 0) {
                                    FilledTonalButton(
                                        onClick = onOpenOfflineDownloads,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("home_open_offline_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.OfflinePin,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(Formatters.number(state.offlineReadyCount, bnDigits))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            return@AnimatedContent
        }

        val feedPrefs = state.prefs.feedPrefs
        val topTen = remember(state.trendingBooks) { state.trendingBooks.take(10) }
        val heroPosters = remember(state.newestBooks, state.trendingBooks, feedPrefs.heroMode) {
            val newestPool = state.newestBooks.filter { !it.coverUrl.isNullOrBlank() }
                .ifEmpty { state.newestBooks }
            val trendingPool = state.trendingBooks.filter { !it.coverUrl.isNullOrBlank() }
                .ifEmpty { state.trendingBooks }
            when (feedPrefs.heroMode) {
                HeroFeedMode.TRENDING -> trendingPool.take(10).ifEmpty { topTen }
                HeroFeedMode.NEWEST -> newestPool.take(10).ifEmpty { topTen }
                HeroFeedMode.MIXED -> {
                    val half1 = newestPool.take(5)
                    val seen = half1.map { it.id }.toSet()
                    val half2 = trendingPool.filterNot { seen.contains(it.id) }.take(5)
                    (half1 + half2).ifEmpty { topTen }
                }
            }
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
                contentPadding = PaddingValues(top = 6.dp, bottom = boooqdBottomNavClearance()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 0. Live Site Announcement Banner (configurable in Settings)
                val announcement = state.activeAnnouncement
                if (feedPrefs.showHomeAnnouncements && announcement != null && !state.announcementDismissed) {
                    item(key = "live_announcement", contentType = "announcement") {
                        val accentColor = MaterialTheme.colorScheme.primary
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tone = BoooqdGlassTone.BAR,
                            borderColor = accentColor.copy(alpha = 0.22f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_announcement_banner"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .drawBehind {
                                        drawRect(
                                            color = accentColor.copy(alpha = 0.85f),
                                            size = androidx.compose.ui.geometry.Size(3.5.dp.toPx(), size.height),
                                        )
                                    }
                                    .padding(start = 15.dp, end = 4.dp, top = 11.dp, bottom = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.12f),
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.Notifications,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.width(11.dp))
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    if (announcement.title.isNotBlank()) {
                                        Text(
                                            text = announcement.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    if (announcement.message.isNotBlank()) {
                                        Text(
                                            text = announcement.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                feedPrefs.visibleHomeSections.forEach { sectionId ->
                    when (sectionId) {
                        HomeFeedSectionId.HERO_POSTER -> {
                            // 1. Centered Poster Deck Hero + Waiting Period Dots Underneath
                            if (heroPosters.isNotEmpty()) {
                                item(key = "hero_poster_deck", contentType = "hero") {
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
                        }

                        HomeFeedSectionId.TOP_TEN -> {
                            // 2. Top 10 Podium + Angled Bookshelf (Ranks 4..10)
                            if (topTen.isNotEmpty()) {
                                item(key = "top_ten_chart", contentType = "top_ten") {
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
                        }

                        HomeFeedSectionId.CONTINUE_READING -> {
                            // 3. Folded: Finish My Reading (`অসমাপ্ত পড়া`)
                            if (state.readingProgress.isNotEmpty()) {
                                item(key = "continue_reading", contentType = "continue_reading") {
                                    val first = state.readingProgress.first()
                                    val firstPct = (first.fraction * 100f).toInt().coerceIn(4, 100)
                                    val firstBookStub = remember(first.bookId, first.bookTitle, first.bookAuthor, first.coverUrl) {
                                        Book(
                                            id = first.bookId,
                                            title = first.bookTitle,
                                            author = first.bookAuthor,
                                            category = "",
                                            coverUrl = first.coverUrl,
                                        )
                                    }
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
                                                    book = firstBookStub,
                                                    modifier = Modifier.width(30.dp),
                                                    cornerRadius = 4.dp,
                                                )
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                                ) {
                                                    Text(
                                                        text = first.bookTitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(3.5.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxHeight()
                                                                .fillMaxWidth(first.fraction.coerceIn(0.04f, 1f))
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.primary),
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = "${Formatters.digits("$firstPct%", bnDigits)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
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
                        }
                    }
                }

                // Minimalist Requests strip on Home
                item(key = "home_requests_strip", contentType = "requests_strip") {
                    val context = LocalContext.current
                    val activeReqs = remember(state.bookRequests) {
                        state.bookRequests.filter {
                            !it.status.equals("fulfilled", true) && !it.status.equals("rejected", true)
                        }.ifEmpty { state.bookRequests }
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_requests_section"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isBn) "অনুরোধ" else "Requests",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (activeReqs.isNotEmpty()) {
                                    Text(
                                        text = Formatters.number(activeReqs.size, bnDigits),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Surface(
                                onClick = onOpenRequests,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_requests_all_button"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                    Text(
                                        text = if (isBn) "সব" else "All",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }

                        if (activeReqs.isEmpty()) {
                            Surface(
                                onClick = onOpenRequests,
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                                ) {
                                    Text(
                                        text = if (isBn) "লিংক বা অনুরোধ যোগ করুন" else "Add a link or request",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(activeReqs.take(8), key = { "home_req_${it.id}" }) { req ->
                                    val isVoted = req.id in state.votedRequestIds
                                    val thumb = req.coverUrl ?: req.referenceImageUrls.firstOrNull()
                                    val link = req.resourceLink?.takeIf { it.isNotBlank() }
                                    Surface(
                                        onClick = onOpenRequests,
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.width(220.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier.padding(10.dp),
                                        ) {
                                            if (!thumb.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = thumb,
                                                    contentDescription = req.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier
                                                        .size(width = 40.dp, height = 52.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                                )
                                            }
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                            ) {
                                                Text(
                                                    text = req.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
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
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Surface(
                                                        onClick = { onToggleRequestVote(req) },
                                                        shape = CircleShape,
                                                        color = if (isVoted) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isVoted) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                                                                contentDescription = null,
                                                                tint = if (isVoted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                                modifier = Modifier.size(12.dp),
                                                            )
                                                            Text(
                                                                text = Formatters.number(req.voteCount, bnDigits),
                                                                style = MaterialTheme.typography.labelSmall,
                                                                fontWeight = FontWeight.Bold,
                                                                color = if (isVoted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            )
                                                        }
                                                    }
                                                    if (link != null) {
                                                        IconButton(
                                                            onClick = { openLinkInChrome(context, link) },
                                                            modifier = Modifier.size(48.dp),
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                                                contentDescription = if (isBn) "ক্রোমে খুলুন" else "Open in Chrome",
                                                                tint = MaterialTheme.colorScheme.primary,
                                                                modifier = Modifier.size(16.dp),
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

            // Scroll-to-Top Floating Orb
            AnimatedVisibility(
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
                        coroutineScope.launch { listState.animateScrollToItem(0) }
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
}

@Composable
private fun CenteredPosterDeckHero(
    posters: List<Book>,
    activeIndex: Int,
    rankById: Map<String, Int>,
    useBnDigits: Boolean,
    onChangeIndex: (Int) -> Unit,
    onSelectBook: (Book) -> Unit,
) {
    val motionPolicy = LocalBoooqdMotionPolicy.current
    val dotProgress = remember { Animatable(0f) }
    LaunchedEffect(activeIndex, posters.size, motionPolicy.reducedMotion) {
        if (posters.size > 1 && !motionPolicy.reducedMotion) {
            dotProgress.snapTo(0f)
            dotProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 4000, easing = LinearEasing),
            )
            onChangeIndex(activeIndex + 1)
        } else {
            dotProgress.snapTo(1f)
        }
    }

    val primaryHalo = MaterialTheme.colorScheme.primary
    val glass = LocalBoooqdGlass.current
    val haloAlpha = if (glass.isDark) 0.14f else 0.08f
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clipToBounds()
            .drawBehind {
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val radius = (size.minDimension * 0.88f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryHalo.copy(alpha = haloAlpha),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    center = center,
                    radius = radius,
                )
            },
    ) {
        InteractiveBookCardStack(
            books = posters,
            activeIndex = activeIndex,
            rankById = rankById,
            useBnDigits = useBnDigits,
            onChangeIndex = onChangeIndex,
            onSelectBook = onSelectBook,
        )

        if (posters.size > 1) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(48.dp)
                    .zIndex(40f),
            ) {
                BoooqdGlassSurface(
                    onClick = { onChangeIndex(activeIndex - 1) },
                    shape = CircleShape,
                    tone = BoooqdGlassTone.ORB,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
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
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 6.dp)
                    .size(48.dp)
                    .zIndex(40f),
            ) {
                BoooqdGlassSurface(
                    onClick = { onChangeIndex(activeIndex + 1) },
                    shape = CircleShape,
                    tone = BoooqdGlassTone.ORB,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(42.dp)
                        .minimumInteractiveComponentSize()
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
                    val pillWidth by animateDpAsState(
                        targetValue = if (isActive) 28.dp else 6.dp,
                        animationSpec = BoooqdMotion.silkyEnterTween(360),
                        label = "hero_dot_width_$idx",
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(pillWidth)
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
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        transformOrigin = TransformOrigin(0f, 0.5f)
                                        scaleX = dotProgress.value.coerceIn(0.05f, 1f)
                                    }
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
        borderWidth = 0.dp,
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
