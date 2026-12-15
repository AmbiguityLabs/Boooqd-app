package com.example.openshelf.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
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
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlin.math.abs

/**
 * Native Kotlin port of BookvoidBd `src/components/screens/HomeScreen.tsx`.
 * Features the interactive 3D-scaled Centered Poster Deck Hero with blurred backdrop,
 * collapsible Finish My Reading strip, Topics, Newly Added, Curated Booklists, Authors,
 * and Community Requests CTA.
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
    onDismissAnnouncement: () -> Unit,
    onRetry: () -> Unit,
) {
    val lang = state.prefs.lang
    val bnDigits = state.useBnDigits
    var heroIndex by remember { mutableIntStateOf(0) }
    var continueExpanded by remember { mutableStateOf(false) }

    if (state.isLoadingHome && state.trendingBooks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(
                    text = if (lang == AppLang.BN) "boooqd লাইব্রেরি লোড হচ্ছে..." else "Loading boooqd library...",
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
                    Text(if (lang == AppLang.BN) "আবার চেষ্টা করুন" else "Try Again")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 6.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // 0. Live Site Announcement Banner (when active & not dismissed)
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

        // 1. Exact BookvoidBd Interactive Centered Poster Deck Hero (Top 10 Trending)
        val heroPosters = state.trendingBooks.take(10)
        if (heroPosters.isNotEmpty()) {
            item(key = "hero_poster_deck") {
                CenteredPosterDeckHero(
                    posters = heroPosters,
                    activeIndex = heroIndex.coerceIn(0, heroPosters.lastIndex),
                    lang = lang,
                    useBnDigits = bnDigits,
                    onChangeIndex = { next ->
                        heroIndex = ((next % heroPosters.size) + heroPosters.size) % heroPosters.size
                    },
                    onSelectBook = onSelectBook,
                )
            }
        }

        // 2. Finish My Reading (Folded by default, exact web pattern)
        if (state.readingProgress.isNotEmpty()) {
            item(key = "continue_reading") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .animateContentSize(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (lang == AppLang.BN) "অসমাপ্ত পড়া শেষ করুন" else "Finish My Reading",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (state.readingProgress.size > 1) {
                            TextButton(onClick = { continueExpanded = !continueExpanded }) {
                                Text(
                                    if (continueExpanded) {
                                        if (lang == AppLang.BN) "ভাঁজ করুন" else "Fold"
                                    } else {
                                        if (lang == AppLang.BN) "সব দেখুন" else "Expand"
                                    },
                                )
                                Icon(
                                    imageVector = if (continueExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val shown = if (continueExpanded) state.readingProgress.take(6) else state.readingProgress.take(1)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        shown.forEach { prog ->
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

        // 3. Explore Topics Directory
        if (state.categories.isNotEmpty()) {
            item(key = "topics_directory") {
                Column {
                    HomeSectionHeader(
                        title = if (lang == AppLang.BN) "বিষয়ভিত্তিক টপিক" else "Explore Topics",
                        actionText = if (lang == AppLang.BN) "সব" else "All",
                        onAction = onExploreAllBooks,
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(state.categories.take(20), key = { "cat_${it.id}" }) { cat ->
                            Surface(
                                onClick = { onSelectCategory(cat.name) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.testTag("topic_chip_${cat.id}"),
                            ) {
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Newly Added Books
        if (state.newestBooks.isNotEmpty()) {
            item(key = "newly_added") {
                Column {
                    HomeSectionHeader(
                        title = if (lang == AppLang.BN) "নতুন যুক্ত হওয়া বই" else "Newly Added Books",
                        actionText = if (lang == AppLang.BN) "সব" else "All",
                        onAction = onExploreAllBooks,
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.newestBooks.take(12), key = { "new_${it.id}" }) { book ->
                            BookCardItem(
                                book = book,
                                isBookmarked = state.bookmarkedIds.contains(book.id),
                                useBnDigits = bnDigits,
                                onClick = { onSelectBook(book) },
                                onBookmarkClick = { onToggleBookmark(book) },
                                modifier = Modifier.width(152.dp),
                            )
                        }
                    }
                }
            }
        }

        // 5. Curated Booklists & Somogro (using exact CollectionSpineStack)
        if (state.publicCollections.isNotEmpty()) {
            item(key = "collections_rail") {
                Column {
                    HomeSectionHeader(
                        title = if (lang == AppLang.BN) "নির্বাচিত বুকলিস্ট ও সমগ্র" else "Curated Booklists",
                        actionText = if (lang == AppLang.BN) "সব" else "All",
                        onAction = onOpenDemandHub,
                    )
                    Spacer(Modifier.height(10.dp))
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
                                modifier = Modifier.width(244.dp),
                            )
                        }
                    }
                }
            }
        }

        // 6. Featured Authors
        if (state.authors.isNotEmpty()) {
            item(key = "authors_rail") {
                Column {
                    HomeSectionHeader(
                        title = if (lang == AppLang.BN) "জনপ্রিয় লেখকবৃন্দ" else "Featured Authors",
                        actionText = if (lang == AppLang.BN) "সব" else "All",
                        onAction = onOpenDemandHub,
                    )
                    Spacer(Modifier.height(10.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.authors.take(12), key = { "auth_${it.name}" }) { author ->
                            AuthorPillCard(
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

        // 7. Community Demand Banner
        item(key = "demand_cta") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenDemandHub)
                    .testTag("home_demand_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Whatshot, contentDescription = null)
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (lang == AppLang.BN) "পছন্দের বই খুঁজে পাচ্ছেন না?" else "Can't find a book?",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        Text(
                            text = if (lang == AppLang.BN) {
                                "${Formatters.number(state.bookRequests.size, bnDigits)}টি চাহিদা চলছে — ভোট দিন বা অনুরোধ করুন"
                            } else {
                                "${state.bookRequests.size} active requests — upvote or request a book"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}

/**
 * Exact native port of `CenteredPosterDeckHero` from `BookvoidBd/src/components/screens/HomeScreen.tsx`.
 */
@Composable
private fun CenteredPosterDeckHero(
    posters: List<Book>,
    activeIndex: Int,
    lang: AppLang,
    useBnDigits: Boolean,
    onChangeIndex: (Int) -> Unit,
    onSelectBook: (Book) -> Unit,
) {
    val activeBook = posters[activeIndex]
    val glass = LocalBoooqdGlass.current
    val bgColor = MaterialTheme.colorScheme.background
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(318.dp)
                .pointerInput(posters.size, activeIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragAccum = (dragAccum + dragAmount).coerceIn(-160f, 160f)
                        },
                        onDragEnd = {
                            if (dragAccum <= -45f) {
                                onChangeIndex(activeIndex + 1)
                            } else if (dragAccum >= 45f) {
                                onChangeIndex(activeIndex - 1)
                            }
                            dragAccum = 0f
                        },
                        onDragCancel = { dragAccum = 0f },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Faint blurred active cover backdrop fading seamlessly into canvas `--bg`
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

            // 3D-Scaled Centered Poster Deck (rel in -2..2)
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
                            rankBadge = idx + 1,
                            useBnDigits = useBnDigits,
                        )
                    }
                }
            }

            // Left / Right Circular Liquid-Glass Controls (`vector-dock-control`)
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
                        .size(40.dp)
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
                        .size(40.dp)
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
        }

        // Active Poster Caption + Liquid-Glass CTA Pill
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = activeBook.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${activeBook.author} • ${Formatters.number(activeBook.downloadCount, useBnDigits)} " +
                    if (lang == AppLang.BN) "ডাউনলোড" else "downloads",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = { onSelectBook(activeBook) },
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 22.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(42.dp)
                    .testTag("hero_read_cta"),
            ) {
                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (lang == AppLang.BN) "অনলাইনে পড়ুন" else "Read Now",
                    style = MaterialTheme.typography.labelLarge,
                )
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
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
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
                modifier = Modifier.width(46.dp),
                cornerRadius = 6.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = prog.bookTitle,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (lang == AppLang.BN) {
                        "পৃষ্ঠা ${Formatters.digits("${prog.lastPage + 1}", useBnDigits)} / ${Formatters.digits("${prog.totalPages}", useBnDigits)}"
                    } else {
                        "Page ${prog.lastPage + 1} of ${prog.totalPages}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { prog.fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape),
                )
            }
        }
    }
}

@Composable
private fun AuthorPillCard(
    author: AuthorSummary,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .width(172.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = author.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${Formatters.number(author.bookCount, useBnDigits)} " +
                        if (lang == AppLang.BN) "টি বই" else "books",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    actionText: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = onAction) {
            Text(actionText, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
