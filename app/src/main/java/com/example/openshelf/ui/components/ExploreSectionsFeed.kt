package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import java.util.Locale

@Stable
class ExploreDirectoryFoldState {
    var newlyAddedExpanded by mutableStateOf(false)
    var requestsExpanded by mutableStateOf(false)
    var topicsExpanded by mutableStateOf(false)
    var collectionsExpanded by mutableStateOf(false)
    var authorsExpanded by mutableStateOf(false)
}

@Composable
fun rememberExploreDirectoryFoldState(): ExploreDirectoryFoldState = remember {
    ExploreDirectoryFoldState()
}

/**
 * Reusable Explore directory sections moved from HomeScreen:
 * - Newly Added (`newly_added_folded`)
 * - Book Requests (`requests_showcase_panel`)
 * - Explore Topics (`topics_directory`)
 * - Curated Booklists (`collections_rail`)
 * - Featured Authors (`authors_rail`)
 * - Paginated 2-Column Bookshelf Feed (`home_shelf_feed_header` + rows + footer)
 */
fun LazyListScope.exploreDirectoryItems(
    state: OpenShelfUiState,
    foldState: ExploreDirectoryFoldState,
    onSelectBook: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onExploreAllBooks: () -> Unit,
    onOpenDemandHub: () -> Unit,
    onOpenCollectionsHub: () -> Unit,
    onOpenAuthorsHub: () -> Unit,
    onOpenUpload: () -> Unit,
    onRetryHomeFeed: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val feedPrefs = state.prefs.feedPrefs

    fun List<Book>.applyPersonalFeedFilters(): List<Book> {
        val langFiltered = when (feedPrefs.feedLangFilter) {
            FeedLangFilter.ALL -> this
            FeedLangFilter.BN -> filter { it.language.trim().equals("bn", ignoreCase = true) }
            FeedLangFilter.EN -> filter { it.language.trim().equals("en", ignoreCase = true) }
        }.ifEmpty { this }
        if (feedPrefs.preferredCategories.isEmpty()) return langFiltered
        val catLow = feedPrefs.preferredCategories.map { it.trim().lowercase(Locale.US) }.toSet()
        return langFiltered.filter { it.category.trim().lowercase(Locale.US) in catLow }.ifEmpty { langFiltered }
    }

    feedPrefs.visibleExploreSections.forEach { sectionId ->
        when (sectionId) {
            ExploreFeedSectionId.NEWLY_ADDED -> {
    // 1. Folded: Newly Added Books (`নতুন যুক্ত হওয়া বই`)
    val filteredNewest = state.newestBooks.applyPersonalFeedFilters()
    if (filteredNewest.isNotEmpty()) {
        item(key = "newly_added_folded") {
            val newestList = filteredNewest.take(8)
            FoldedSectionPanel(
                title = if (isBn) "নতুন যুক্ত হওয়া বই" else "Newly Added",
                countText = Formatters.number(newestList.size, bnDigits),
                icon = Icons.Outlined.NewReleases,
                expanded = foldState.newlyAddedExpanded,
                onToggleExpand = { foldState.newlyAddedExpanded = !foldState.newlyAddedExpanded },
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
            }

            ExploreFeedSectionId.REQUESTS -> {
    // 2. Folded: Community Book Requests (`বইয়ের চাহিদা`)
    item(key = "requests_showcase_panel") {
        val topReqs = state.bookRequests.take(3)
        FoldedSectionPanel(
            title = if (isBn) "বইয়ের চাহিদা" else "Book Requests",
            countText = if (topReqs.isNotEmpty()) Formatters.number(topReqs.size, bnDigits) else null,
            icon = Icons.Outlined.Whatshot,
            expanded = foldState.requestsExpanded,
            onToggleExpand = { foldState.requestsExpanded = !foldState.requestsExpanded },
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
            val glass = LocalBoooqdGlass.current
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
            }

            ExploreFeedSectionId.TOPICS -> {
    // 3. Folded: Explore Topics Directory (`বিষয়ভিত্তিক তালিকা`)
    if (state.categories.isNotEmpty()) {
        item(key = "topics_directory") {
            val cats = if (feedPrefs.preferredCategories.isNotEmpty()) {
                val prefLow = feedPrefs.preferredCategories.map { it.trim().lowercase(Locale.US) }.toSet()
                state.categories.sortedByDescending { it.name.trim().lowercase(Locale.US) in prefLow }.take(24)
            } else {
                state.categories.take(24)
            }
            FoldedSectionPanel(
                title = if (isBn) "বিষয়ভিত্তিক তালিকা" else "Explore Topics",
                countText = Formatters.number(state.categories.size, bnDigits),
                icon = Icons.Outlined.Category,
                expanded = foldState.topicsExpanded,
                onToggleExpand = { foldState.topicsExpanded = !foldState.topicsExpanded },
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
            }

            ExploreFeedSectionId.BOOKLISTS -> {
    // 4. Folded: Curated Booklists & Somogro (`নির্বাচিত বুকলিস্ট ও সমগ্র`)
    if (state.publicCollections.isNotEmpty()) {
        item(key = "collections_rail") {
            val colList = state.publicCollections.take(10)
            FoldedSectionPanel(
                title = if (isBn) "নির্বাচিত বুকলিস্ট ও সমগ্র" else "Curated Booklists",
                countText = Formatters.number(colList.size, bnDigits),
                icon = Icons.Outlined.PlaylistPlay,
                expanded = foldState.collectionsExpanded,
                onToggleExpand = { foldState.collectionsExpanded = !foldState.collectionsExpanded },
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
            }

            ExploreFeedSectionId.AUTHORS -> {
    // 5. Folded: Featured Authors (`জনপ্রিয় লেখকবৃন্দ`)
    if (state.authors.isNotEmpty()) {
        item(key = "authors_rail") {
            val authorList = state.authors.take(12)
            FoldedSectionPanel(
                title = if (isBn) "জনপ্রিয় লেখকবৃন্দ" else "Featured Authors",
                countText = Formatters.number(authorList.size, bnDigits),
                icon = Icons.Outlined.Group,
                expanded = foldState.authorsExpanded,
                onToggleExpand = { foldState.authorsExpanded = !foldState.authorsExpanded },
                actionText = if (isBn) "সব" else "All",
                onAction = onOpenAuthorsHub,
                testTag = "home_section_authors",
                foldedSummary = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AvatarStackGroup(
                            authors = authorList,
                            onAuthorClick = { onSelectAuthor(it.name) },
                        )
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
            }

            ExploreFeedSectionId.BOOKSHELF_FEED -> {
    // 6. Vertical 2-Column Bookshelf Feed (5 rows x 2 columns = 10 books per auto-paginated chunk)
    val shelfFeedBooks = (state.homeFeedBooks.ifEmpty { state.newestBooks.take(10) }).applyPersonalFeedFilters()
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
                    ) {
                        RollingNumberText(
                            text = Formatters.number(shelfFeedBooks.size, bnDigits),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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
                    .boooqdStaggeredEntrance(rowIdx)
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
                        BoooqdGlassSurface(
                            shape = CircleShape,
                            tone = BoooqdGlassTone.BAR,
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
                        BoooqdGlassSurface(
                            onClick = onRetryHomeFeed,
                            shape = CircleShape,
                            tone = BoooqdGlassTone.BAR,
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
        }
    }
}

/**
 * Reusable liquid-glass collapsible panel (`vector-panel` / `liquid-glass-card`).
 */
@Composable
fun FoldedSectionPanel(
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
                    BoooqdGlassSurface(
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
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

@Composable
fun FeaturedAuthorVerticalCard(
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
