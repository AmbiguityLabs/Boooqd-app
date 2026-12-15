package com.example.openshelf.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Native Jetpack Compose port of `BookvoidBd-main/src/components/screens/HomeScreen.tsx`.
 * Features:
 * - Auto-advancing 4s Centered 3D Poster Deck Hero with rank badges & animated dot progress
 * - Top 10 Frameless Poster Chart (Ranks 1–3 Grid + Ranks 4–10 Rail) synced with Hero
 * - Compact foldable Finish My Reading panel
 * - Newly Added Books 2-column grid + Community Requests panel
 * - 2-column hairline Explore Topics Directory
 * - Curated Booklists & Featured Authors
 * - Floating Scroll-to-Top liquid-glass orb
 */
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
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var heroIndex by remember { mutableIntStateOf(0) }
    var continueExpanded by remember { mutableStateOf(false) }

    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex >= 2 }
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = state.homeError,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onRetry, modifier = Modifier.testTag("home_retry_button")) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "আবার চেষ্টা করুন" else "Try Again")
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

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            // 0. Live Site Announcement Banner
            val announcement = state.activeAnnouncement
            if (announcement != null && !state.announcementDismissed) {
                item(key = "live_announcement") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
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
                                Icons.Rounded.Campaign,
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
                            IconButton(onClick = onDismissAnnouncement, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Dismiss",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 1. Centered Poster Deck Hero (No heavy CTA block underneath — pure BookvoidBd editorial aesthetic)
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

            // 2. Top 10 Frameless Poster Chart (`শীর্ষ ১০` / `Top 10`) synced with Hero
            if (topTen.isNotEmpty()) {
                item(key = "top_ten_chart") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                Text(
                                    text = if (isBn) "শীর্ষ ১০" else "Top 10",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = if (isBn) "জনপ্রিয় বই" else "Trending Now",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onExploreAllBooks)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = if (isBn) "সব দেখুন" else "View All",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(3.dp))
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }

                        // Ranks 1–3 Prominent 3-Column Poster Grid
                        val podium = topTen.take(3)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            podium.forEachIndexed { idx, book ->
                                val isHighlighted = book.id == activeHeroBookId
                                val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 10.dp, bottomEnd = 10.dp)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onSelectBook(book) }
                                        .testTag("top10_podium_${idx + 1}"),
                                    verticalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (isHighlighted) {
                                                    Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                                                } else Modifier
                                            ),
                                    ) {
                                        BookCoverVisual(
                                            book = book,
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 10.dp,
                                            rankBadge = idx + 1,
                                            useBnDigits = bnDigits,
                                        )
                                    }
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = book.author,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        // Ranks 4–10 Horizontal Frameless Poster Strip
                        val shelf = topTen.drop(3)
                        if (shelf.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(shelf.size, key = { "shelf_${shelf[it].id}" }) { sIdx ->
                                    val book = shelf[sIdx]
                                    val rankNum = sIdx + 4
                                    val isHighlighted = book.id == activeHeroBookId
                                    val shape = RoundedCornerShape(topStart = 3.dp, bottomStart = 3.dp, topEnd = 9.dp, bottomEnd = 9.dp)
                                    Column(
                                        modifier = Modifier
                                            .width(104.dp)
                                            .clickable { onSelectBook(book) },
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (isHighlighted) {
                                                        Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                                                    } else Modifier
                                                ),
                                        ) {
                                            BookCoverVisual(
                                                book = book,
                                                modifier = Modifier.fillMaxWidth(),
                                                cornerRadius = 9.dp,
                                                rankBadge = rankNum,
                                                useBnDigits = bnDigits,
                                            )
                                        }
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = book.author,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Finish My Reading (Compact Folded Panel matching `vector-panel`)
            if (state.readingProgress.isNotEmpty()) {
                item(key = "continue_reading") {
                    val first = state.readingProgress.first()
                    val firstPct = (first.fraction * 100f).toInt().coerceIn(4, 100)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .animateContentSize(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = if (isBn) "অসমাপ্ত পড়া" else "Finish Reading",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "(${Formatters.number(state.readingProgress.size, bnDigits)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    onClick = { continueExpanded = !continueExpanded },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        val rot by animateFloatAsState(
                                            targetValue = if (continueExpanded) 180f else 0f,
                                            label = "continue_chevron",
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = "Expand",
                                            modifier = Modifier
                                                .size(18.dp)
                                                .rotate(rot),
                                        )
                                    }
                                }
                            }

                            if (!continueExpanded) {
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
                                        .clickable { onResumeReading(first) },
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
                            } else {
                                Spacer(Modifier.height(10.dp))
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

            // 4. Newly Added Books (2-column Grid)
            if (state.newestBooks.isNotEmpty()) {
                item(key = "newly_added_header") {
                    HomeSectionHeader(
                        title = if (isBn) "নতুন যুক্ত হওয়া বই" else "Newly Added",
                        actionText = if (isBn) "সব" else "All",
                        onAction = onExploreAllBooks,
                    )
                }
                val newestPairs = state.newestBooks.take(8).chunked(2)
                items(newestPairs, key = { "newrow_${it.first().id}" }) { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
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

            // 5. Community Requests Showcase Panel (`vector-panel`)
            item(key = "requests_showcase_panel") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_demand_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isBn) "বইয়ের চাহিদা" else "Book Requests",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(
                                onClick = onOpenDemandHub,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "All Requests",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        val topReqs = state.bookRequests.take(3)
                        if (topReqs.isEmpty()) {
                            Text(
                                text = if (isBn) "কোনো বই খুঁজে পাচ্ছেন না? নতুন অনুরোধ করুন" else "Can't find a book? Submit a community request",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            topReqs.forEach { req ->
                                Surface(
                                    onClick = onOpenDemandHub,
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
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
                            Surface(
                                onClick = onOpenDemandHub,
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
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
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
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

            // 6. Explore Topics — 2-Column Organic Hairline Directory (`HomeScreen.tsx`)
            if (state.categories.isNotEmpty()) {
                item(key = "topics_directory") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isBn) "বিষয়ভিত্তিক তালিকা" else "Explore Topics",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "সব বিষয়" else "All Topics",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onExploreAllBooks)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        val rows = state.categories.take(24).chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                pair.forEach { cat ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { onSelectCategory(cat.name) }
                                            .testTag("topic_chip_${cat.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 9.dp),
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
                                            Text(
                                                text = "→",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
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

            // 7. Curated Booklists & Somogro (`CollectionCardItem`)
            if (state.publicCollections.isNotEmpty()) {
                item(key = "collections_rail") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeSectionHeader(
                            title = if (isBn) "নির্বাচিত বুকলিস্ট ও সমগ্র" else "Curated Booklists",
                            actionText = if (isBn) "সব" else "All",
                            leadingIcon = Icons.Rounded.PlaylistPlay,
                            onAction = onOpenCollectionsHub,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(state.publicCollections.take(10), key = { "col_${it.id}" }) { col ->
                                CollectionCardItem(
                                    collection = col,
                                    lang = lang,
                                    useBnDigits = bnDigits,
                                    onClick = { onSelectCollection(col) },
                                    modifier = Modifier.width(248.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 8. Featured Authors (`HomeScreen.tsx` centered portrait cards)
            if (state.authors.isNotEmpty()) {
                item(key = "authors_rail") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        HomeSectionHeader(
                            title = if (isBn) "জনপ্রিয় লেখকবৃন্দ" else "Featured Authors",
                            actionText = if (isBn) "সব" else "All",
                            onAction = onOpenAuthorsHub,
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(state.authors.take(12), key = { "auth_${it.name}" }) { author ->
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
        }

        // Scroll-to-Top Floating Liquid-Glass Orb (`ScrollToTopButton`)
        val glass = LocalBoooqdGlass.current
        AnimatedVisibility(
            visible = showScrollTop,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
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
                border = BorderStroke(1.dp, glass.border),
                modifier = Modifier
                    .size(44.dp)
                    .shadow(elevation = 8.dp, shape = CircleShape, clip = false),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowUpward,
                        contentDescription = if (isBn) "উপরে যান" else "Back to top",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(19.dp),
                    )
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

    // 4-second auto-advance timer matching `HERO_AUTO_ADVANCE_MS = 4000`
    LaunchedEffect(activeIndex, isDragging, posters.size) {
        if (!isDragging && posters.size > 1) {
            delay(4000L)
            onChangeIndex(activeIndex + 1)
        }
    }

    val progressTransition = rememberInfiniteTransition(label = "hero_dot_progress")
    val dotProgress by progressTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
        ),
        label = "dot_fill",
    )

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
                            0f to bgColor.copy(alpha = 0.45f),
                            0.45f to Color.Transparent,
                            1f to bgColor,
                        )
                    ),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to bgColor.copy(alpha = 0.85f),
                            0.25f to Color.Transparent,
                            0.75f to Color.Transparent,
                            1f to bgColor.copy(alpha = 0.85f),
                        )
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
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "deck_scale_$idx",
                    )
                    val alpha by animateFloatAsState(
                        targetValue = targetAlpha,
                        label = "deck_alpha_$idx",
                    )
                    val translateXPx by animateFloatAsState(
                        targetValue = rel * 138f,
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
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
                    border = BorderStroke(1.dp, glass.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                        .size(38.dp)
                        .zIndex(40f)
                        .testTag("hero_prev_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Previous",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Surface(
                    onClick = { onChangeIndex(activeIndex + 1) },
                    shape = CircleShape,
                    color = glass.orbBg,
                    border = BorderStroke(1.dp, glass.border),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 12.dp)
                        .size(38.dp)
                        .zIndex(40f)
                        .testTag("hero_next_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Next",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Minimal Interactive Slide Dots with Live Auto-Advance Pill Progress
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
                                        .fillMaxWidth(if (isDragging) 0.5f else dotProgress)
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
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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

@Composable
private fun HomeSectionHeader(
    title: String,
    actionText: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAction)
                .padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(3.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
