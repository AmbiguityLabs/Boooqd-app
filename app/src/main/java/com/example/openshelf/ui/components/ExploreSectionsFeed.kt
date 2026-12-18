package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Category
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.TopUserSummary
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import com.example.ui.theme.BengaliBodyFontFamily
import com.example.ui.theme.BengaliDisplayFontFamily
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import java.util.Locale

@Stable
class ExploreDirectoryFoldState {
    var newlyAddedExpanded by mutableStateOf(false)
    var requestsExpanded by mutableStateOf(false)
    var topicsExpanded by mutableStateOf(false)
    var collectionsExpanded by mutableStateOf(false)
    var authorsExpanded by mutableStateOf(false)
    var topUsersExpanded by mutableStateOf(false)
}

@Composable
fun rememberExploreDirectoryFoldState(): ExploreDirectoryFoldState = remember {
    ExploreDirectoryFoldState()
}

/**
 * Rich, immediately-discoverable Explore directory sections:
 * - Newly Added (`home_section_newly_added`): Horizontal showcase rail + toggleable 2-col view
 * - Book Requests (`home_demand_banner`): Community Wishlist Pulse card with live requests & rounded CTAs
 * - Curated Booklists (`home_section_collections`): Horizontal shelf rail of Booklists & Somogro
 * - Featured Authors (`home_section_authors`): Avatar stack + horizontal author cards
 * - Bookshelf Feed (`home_shelf_feed_header` + architectural plank rows + pagination)
 * (Topics data lives inside the folded top nav drawer.)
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
    onOpenPublicProfile: (String) -> Unit = {},
    quickLangFilter: FeedLangFilter? = null,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val feedPrefs = state.prefs.feedPrefs
    val effectiveLangFilter = quickLangFilter ?: feedPrefs.feedLangFilter

    val catLow: Set<String> = if (feedPrefs.preferredCategories.isEmpty()) {
        emptySet()
    } else {
        feedPrefs.preferredCategories.mapTo(HashSet(feedPrefs.preferredCategories.size)) {
            it.trim().lowercase(Locale.US)
        }
    }

    fun List<Book>.applyPersonalFeedFilters(): List<Book> {
        val langFiltered = when (effectiveLangFilter) {
            FeedLangFilter.ALL -> this
            FeedLangFilter.BN -> filter { it.language.trim().equals("bn", ignoreCase = true) }
            FeedLangFilter.EN -> filter { it.language.trim().equals("en", ignoreCase = true) }
        }.ifEmpty { this }
        if (catLow.isEmpty()) return langFiltered
        return langFiltered.filter { it.category.trim().lowercase(Locale.US) in catLow }.ifEmpty { langFiltered }
    }

    feedPrefs.visibleExploreSections.forEach { sectionId ->
        when (sectionId) {
            ExploreFeedSectionId.NEWLY_ADDED -> {
                val filteredNewest = state.newestBooks.applyPersonalFeedFilters()
                if (filteredNewest.isNotEmpty()) {
                    item(key = "newly_added_folded") {
                        val newestList = filteredNewest.take(10)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(animationSpec = BoooqdMotion.spatialSpring())
                                .testTag("home_section_newly_added"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExploreEditorialSectionHeader(
                                title = if (isBn) "নতুন সংযোজন" else "Fresh Arrivals",
                                subtitle = if (isBn) "সদ্য যুক্ত হওয়া বইয়ের সম্ভার" else "Recently archived titles ready to read",
                                countText = Formatters.number(newestList.size, bnDigits),
                                icon = Icons.Outlined.NewReleases,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.primary,
                                secondaryToggleText = if (foldState.newlyAddedExpanded) {
                                    if (isBn) "স্লাইড" else "Rail"
                                } else {
                                    if (isBn) "গ্রিড" else "Grid"
                                },
                                onSecondaryToggle = { foldState.newlyAddedExpanded = !foldState.newlyAddedExpanded },
                                actionText = if (isBn) "সব দেখুন" else "See All",
                                onAction = onExploreAllBooks,
                            )

                            if (!foldState.newlyAddedExpanded) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    items(newestList.size, key = { idx -> "new_rail_${idx}_${newestList[idx].id}" }) { idx ->
                                        val book = newestList[idx]
                                        EditorialArrivalCard(
                                            book = book,
                                            rankNumber = idx + 1,
                                            isBn = isBn,
                                            isBookmarked = state.bookmarkedIds.contains(book.id),
                                            useBnDigits = bnDigits,
                                            onClick = { onSelectBook(book) },
                                            onBookmarkClick = { onToggleBookmark(book) },
                                            modifier = Modifier.width(154.dp),
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    newestList.take(8).chunked(2).forEachIndexed { rowIdx, pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        ) {
                                            EditorialArrivalCard(
                                                book = pair[0],
                                                rankNumber = rowIdx * 2 + 1,
                                                isBn = isBn,
                                                isBookmarked = state.bookmarkedIds.contains(pair[0].id),
                                                useBnDigits = bnDigits,
                                                onClick = { onSelectBook(pair[0]) },
                                                onBookmarkClick = { onToggleBookmark(pair[0]) },
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (pair.size > 1) {
                                                EditorialArrivalCard(
                                                    book = pair[1],
                                                    rankNumber = rowIdx * 2 + 2,
                                                    isBn = isBn,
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
            }

            ExploreFeedSectionId.TOPICS -> {
                // Topic Atlas removed from inline feed; topics live inside the folded top nav bar.
            }

            ExploreFeedSectionId.BOOKLISTS -> {
                if (state.publicCollections.isNotEmpty()) {
                    item(key = "collections_rail") {
                        val colList = state.publicCollections.take(10)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_section_collections"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExploreEditorialSectionHeader(
                                title = if (isBn) "বুকলিস্ট ও সমগ্র" else "Booklists",
                                subtitle = if (isBn) "বিষয় ও লেখকভিত্তিক গুচ্ছ সংগ্রহ" else "Complete works, editions & reading paths",
                                countText = Formatters.number(state.publicCollections.size, bnDigits),
                                icon = Icons.Outlined.PlaylistPlay,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                actionText = if (isBn) "সব দেখুন" else "All",
                                onAction = onOpenCollectionsHub,
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(colList.size, key = { idx -> "col_${idx}_${colList[idx].id}" }) { idx ->
                                    val col = colList[idx]
                                    CollectionCardItem(
                                        collection = col,
                                        lang = lang,
                                        useBnDigits = bnDigits,
                                        onClick = { onSelectCollection(col) },
                                        modifier = Modifier.width(246.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ExploreFeedSectionId.REQUESTS -> {
                item(key = "requests_showcase_panel") {
                    val activeReqs = remember(state.bookRequests) {
                        state.bookRequests.filter { it.status != "fulfilled" }.ifEmpty { state.bookRequests }
                    }
                    val topReqs = activeReqs.take(2)
                    val glass = LocalBoooqdGlass.current

                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tone = BoooqdGlassTone.CARD,
                        borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_demand_banner"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
                                            Color.Transparent,
                                        ),
                                    ),
                                )
                                .padding(15.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier.size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Whatshot,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = if (isBn) "পাঠকদের বইয়ের চাহিদা" else "Community Wishlist",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "পছন্দের বই চাইতে ভোট দিন বা অবদান রাখুন"
                                            } else {
                                                "Vote on wanted books or contribute PDFs"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                if (state.bookRequests.isNotEmpty()) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
                                    ) {
                                        RollingNumberText(
                                            text = Formatters.number(activeReqs.size, bnDigits),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            if (topReqs.isEmpty()) {
                                Text(
                                    text = if (isBn) {
                                        "লাইব্রেরিতে কোনো বই খুঁজে পাচ্ছেন না? নতুন বইয়ের অনুরোধ করুন।"
                                    } else {
                                        "Can't find a title in the archive? Submit a community request."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    topReqs.forEach { req ->
                                        BoooqdGlassSurface(
                                            onClick = onOpenDemandHub,
                                            shape = RoundedCornerShape(14.dp),
                                            tone = BoooqdGlassTone.SUBTLE,
                                            borderWidth = 0.dp,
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
                                                }
                                                Spacer(Modifier.width(10.dp))
                                                Surface(
                                                    shape = CircleShape,
                                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                                ) {
                                                    RollingNumberText(
                                                        text = "▲ ${Formatters.number(req.voteCount, bnDigits)}",
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = onOpenDemandHub,
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Text(
                                        text = if (isBn) "ভোট ও অনুরোধ" else "Requests Hub",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onOpenUpload,
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, glass.lensBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CloudUpload,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "অবদান রাখুন" else "Contribute",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            ExploreFeedSectionId.AUTHORS -> {
                if (state.authors.isNotEmpty()) {
                    item(key = "authors_rail") {
                        val authorList = state.authors.take(12)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_section_authors"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExploreEditorialSectionHeader(
                                title = if (isBn) "জনপ্রিয় লেখকবৃন্দ" else "Featured Voices",
                                subtitle = if (isBn) "লেখকের সব বই একসাথে দেখুন" else "Authors & bibliographies",
                                countText = Formatters.number(state.authors.size, bnDigits),
                                icon = Icons.Outlined.Group,
                                iconContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                iconTint = MaterialTheme.colorScheme.primary,
                                actionText = if (isBn) "সব লেখক" else "Directory",
                                onAction = onOpenAuthorsHub,
                            )

                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(authorList.size, key = { idx -> "auth_${idx}_${authorList[idx].name}" }) { idx ->
                                    val author = authorList[idx]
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

            ExploreFeedSectionId.TOP_USERS -> {
                if (state.topUsers.isNotEmpty()) {
                    item(key = "top_users_section") {
                        val userList = state.topUsers.take(15)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateContentSize(animationSpec = BoooqdMotion.spatialSpring())
                                .testTag("home_section_top_users"),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ExploreEditorialSectionHeader(
                                title = if (isBn) "শীর্ষ অবদানকারী" else "Top Contributors",
                                subtitle = if (isBn) "কমিউনিটি র‍্যাংকিং ও সক্রিয় আপলোডার" else "Community leaderboard ranked by uploads & downloads",
                                countText = Formatters.number(state.topUsers.size, bnDigits),
                                icon = Icons.Filled.WorkspacePremium,
                                iconContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                                secondaryToggleText = if (foldState.topUsersExpanded) {
                                    if (isBn) "স্লাইড" else "Rail"
                                } else {
                                    if (isBn) "গ্রিড" else "Grid"
                                },
                                onSecondaryToggle = { foldState.topUsersExpanded = !foldState.topUsersExpanded },
                                actionText = if (isBn) "সবাই" else "Browse",
                                onAction = onOpenAuthorsHub,
                            )

                            if (!foldState.topUsersExpanded) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(userList.size, key = { idx -> "top_user_${idx}_${userList[idx].id}" }) { idx ->
                                        val topUser = userList[idx]
                                        TopContributorCard(
                                            rank = idx + 1,
                                            user = topUser,
                                            lang = lang,
                                            useBnDigits = bnDigits,
                                            onClick = { onOpenPublicProfile(topUser.id) },
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    userList.take(8).chunked(2).forEachIndexed { pairIdx, pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            TopContributorCard(
                                                rank = pairIdx * 2 + 1,
                                                user = pair[0],
                                                lang = lang,
                                                useBnDigits = bnDigits,
                                                onClick = { onOpenPublicProfile(pair[0].id) },
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (pair.size > 1) {
                                                TopContributorCard(
                                                    rank = pairIdx * 2 + 2,
                                                    user = pair[1],
                                                    lang = lang,
                                                    useBnDigits = bnDigits,
                                                    onClick = { onOpenPublicProfile(pair[1].id) },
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
            }

            ExploreFeedSectionId.BOOKSHELF_FEED -> {
                val shelfFeedBooks = (state.homeFeedBooks.ifEmpty { state.newestBooks.take(10) }).applyPersonalFeedFilters()
                if (state.isLoadingHome && shelfFeedBooks.isEmpty()) {
                    item(key = "home_shelf_loading_skeleton") {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            BookGridSkeletonRows(rows = 2)
                        }
                    }
                } else if (shelfFeedBooks.isNotEmpty()) {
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
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoStories,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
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
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Surface(
                                onClick = onExploreAllBooks,
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("home_shelf_view_all"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                ) {
                                    Text(
                                        text = if (isBn) "সব দেখুন" else "View All",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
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
                                            M3ExpressiveLoadingIndicator(
                                                size = 18.dp,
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

@Composable
private fun EditorialArrivalCard(
    book: Book,
    rankNumber: Int,
    isBn: Boolean,
    isBookmarked: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalBoooqdGlass.current
    val isDark = glass.isDark
    val displayFont = if (isBn) BengaliDisplayFontFamily else DisplayFontFamily
    val bodyFont = if (isBn) BengaliBodyFontFamily else BodyFontFamily
    val cardInteraction = remember { MutableInteractionSource() }
    val indexLabel = Formatters.number(rankNumber, useBnDigits).let {
        if (!useBnDigits && rankNumber < 10) "0$it" else it
    }
    val metaLine = listOfNotNull(
        book.category.takeIf { it.isNotBlank() }?.uppercase(Locale.US),
        Formatters.fileSize(book.sizeBytes, useBnDigits).takeIf { it.isNotEmpty() },
    ).joinToString(" · ")

    Column(
        modifier = modifier
            .boooqdPressScale(cardInteraction)
            .clickable(interactionSource = cardInteraction, indication = null, onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Frameless gallery cover with realistic spine fold, subtle index badge & bookmark orb
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = RoundedCornerShape(9.dp),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.55f else 0.24f),
                )
                .clip(RoundedCornerShape(9.dp)),
        ) {
            BookCoverVisual(
                book = book,
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 9.dp,
            )

            // Realistic book spine crease & soft top scrim so overlays stay legible on any cover
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawBehind {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = 0.24f),
                                0.045f to Color.White.copy(alpha = 0.14f),
                                0.10f to Color.Transparent,
                            ),
                        )
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.30f),
                                0.28f to Color.Transparent,
                            ),
                        )
                    },
            )

            // Crisp numbered edition stamp
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.22f)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
            ) {
                Text(
                    text = indexLabel,
                    fontFamily = if (isBn) bodyFont else MonoFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = if (isBn) 0.sp else 0.8.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
                )
            }

            // Accessible frosted bookmark toggle (48.dp touch target)
            val bmInteraction = remember { MutableInteractionSource() }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .clickable(interactionSource = bmInteraction, indication = null, onClick = onBookmarkClick),
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isBookmarked) scheme.primary else Color.Black.copy(alpha = 0.52f),
                    border = BorderStroke(
                        0.6.dp,
                        if (isBookmarked) scheme.primary else Color.White.copy(alpha = 0.22f),
                    ),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isBookmarked) {
                                if (isBn) "সংরক্ষিত সরান" else "Remove bookmark"
                            } else {
                                if (isBn) "সংরক্ষণ করুন" else "Bookmark"
                            },
                            tint = if (isBookmarked) scheme.onPrimary else Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }

        // Open editorial metadata directly on canvas — zero puffy card frame
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = book.title,
                fontFamily = displayFont,
                fontWeight = FontWeight.Bold,
                fontSize = if (isBn) 15.sp else 14.5.sp,
                lineHeight = if (isBn) 21.sp else 19.sp,
                letterSpacing = if (isBn) 0.sp else (-0.15).sp,
                color = scheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (book.author.isNotBlank()) {
                Text(
                    text = book.author,
                    fontFamily = bodyFont,
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (metaLine.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                HorizontalDivider(thickness = 0.6.dp, color = scheme.outlineVariant)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = metaLine,
                    fontFamily = if (isBn) bodyFont else MonoFontFamily,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = if (isBn) 0.sp else 0.9.sp,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ExploreEditorialSectionHeader(
    title: String,
    subtitle: String,
    countText: String?,
    icon: ImageVector,
    iconContainerColor: Color,
    iconTint: Color,
    actionText: String,
    onAction: () -> Unit,
    secondaryToggleText: String? = null,
    onSecondaryToggle: (() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalBoooqdGlass.current
    val isBn = subtitle.any { it in '\u0980'..'\u09FF' } || title.any { it in '\u0980'..'\u09FF' }
    val displayFont = if (isBn) BengaliDisplayFontFamily else DisplayFontFamily
    val bodyFont = if (isBn) BengaliBodyFontFamily else BodyFontFamily

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(thickness = 0.75.dp, color = scheme.outlineVariant)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                    )
                    Text(
                        text = buildString {
                            append(subtitle.uppercase(Locale.US))
                            if (!countText.isNullOrBlank()) {
                                append("  ·  ")
                                append(countText)
                            }
                        },
                        fontFamily = if (isBn) bodyFont else MonoFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = if (isBn) 0.sp else 1.2.sp,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    fontFamily = displayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isBn) 21.sp else 23.sp,
                    lineHeight = if (isBn) 28.sp else 27.sp,
                    letterSpacing = if (isBn) 0.sp else (-0.4).sp,
                    color = scheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (secondaryToggleText != null && onSecondaryToggle != null) {
                    Surface(
                        onClick = onSecondaryToggle,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(0.8.dp, glass.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = secondaryToggleText,
                                fontFamily = if (isBn) bodyFont else MonoFontFamily,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = if (isBn) 0.sp else 0.7.sp,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                val actionInteraction = remember { MutableInteractionSource() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .boooqdPressScale(actionInteraction)
                        .clip(CircleShape)
                        .clickable(interactionSource = actionInteraction, indication = null, onClick = onAction)
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = actionText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.primary,
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }
    }
}

@Composable
internal fun FoldedTopicsTopNavTrigger(
    expanded: Boolean,
    activeCategory: String?,
    topicCount: Int,
    isBn: Boolean,
    useBnDigits: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val glass = LocalBoooqdGlass.current
    val hasSelection = !activeCategory.isNullOrBlank()
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "topics_top_nav_chevron",
    )

    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = when {
            expanded || hasSelection -> scheme.primaryContainer
            else -> glass.barBg
        },
        border = BorderStroke(
            width = 0.8.dp,
            color = if (expanded || hasSelection) scheme.primary.copy(alpha = 0.55f) else glass.border,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(36.dp)
            .testTag("top_nav_topics_toggle"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Category,
                contentDescription = null,
                tint = if (expanded || hasSelection) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = activeCategory?.takeIf { it.isNotBlank() }
                    ?: if (isBn) "বিষয়" else "Topics",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (expanded || hasSelection) FontWeight.Bold else FontWeight.SemiBold,
                color = if (expanded || hasSelection) scheme.primary else scheme.onSurface,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
            if (topicCount > 0 && !hasSelection) {
                Text(
                    text = Formatters.number(topicCount, useBnDigits),
                    fontFamily = if (isBn) BengaliBodyFontFamily else MonoFontFamily,
                    fontSize = 10.sp,
                    color = if (expanded) scheme.primary else scheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = if (expanded) {
                    if (isBn) "বিষয় তালিকা বন্ধ করুন" else "Collapse topics"
                } else {
                    if (isBn) "বিষয় তালিকা খুলুন" else "Expand topics"
                },
                tint = if (expanded || hasSelection) scheme.primary else scheme.onSurfaceVariant,
                modifier = Modifier
                    .size(15.dp)
                    .rotate(chevronRotation),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoldedTopicsTopNavDrawer(
    expanded: Boolean,
    categories: List<Category>,
    activeCategory: String?,
    preferredCategories: Set<String>,
    isBn: Boolean,
    useBnDigits: Boolean,
    onSelectCategory: (String?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val orderedCategories = remember(categories, preferredCategories) {
        if (preferredCategories.isEmpty()) {
            categories
        } else {
            val prefLow = preferredCategories.map { it.trim().lowercase(Locale.US) }.toSet()
            categories.sortedByDescending { it.name.trim().lowercase(Locale.US) in prefLow }
        }
    }

    AnimatedVisibility(
        visible = expanded && orderedCategories.isNotEmpty(),
        enter = BoooqdMotion.expandPanelEnter(),
        exit = BoooqdMotion.collapsePanelExit(),
        modifier = modifier,
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(14.dp),
            tone = BoooqdGlassTone.SUBTLE,
            borderWidth = 0.75.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("top_nav_topics_drawer"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Category,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = if (isBn) {
                                "সব বিষয় (${Formatters.number(orderedCategories.size, useBnDigits)})"
                            } else {
                                "All Topics (${orderedCategories.size})"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!activeCategory.isNullOrBlank()) {
                            Surface(
                                onClick = {
                                    onSelectCategory(null)
                                    onDismiss()
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Text(
                                    text = if (isBn) "সব দেখুন" else "All",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        Surface(
                            onClick = onDismiss,
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = if (isBn) "বন্ধ করুন" else "Close topics",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 216.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        orderedCategories.forEach { cat ->
                            val isSelected = activeCategory?.equals(cat.name, ignoreCase = true) == true
                            val icon = remember(cat.name, cat.slug) {
                                topicIconForCategory("${cat.name} ${cat.slug}")
                            }
                            Surface(
                                onClick = {
                                    onSelectCategory(cat.name)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.dp else 0.75.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                    },
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("topic_chip_${cat.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    }
}

internal fun topicIconForCategory(label: String): ImageVector {
    val lower = label.lowercase(Locale.US)
    return when {
        lower.contains("বিজ্ঞান") || lower.contains("science") || lower.contains("physics") -> Icons.Outlined.Science
        lower.contains("ইতিহাস") || lower.contains("history") || lower.contains("মুক্তিযুদ্ধ") -> Icons.Outlined.HistoryEdu
        lower.contains("দর্শন") || lower.contains("philosophy") || lower.contains("মনো") || lower.contains("psych") -> Icons.Outlined.Psychology
        lower.contains("কবিতা") || lower.contains("poetry") || lower.contains("নাটক") || lower.contains("drama") -> Icons.Outlined.TheaterComedy
        lower.contains("প্রযুক্তি") || lower.contains("tech") || lower.contains("comp") || lower.contains("code") -> Icons.Rounded.Code
        lower.contains("শিশু") || lower.contains("কিশোর") || lower.contains("child") || lower.contains("kids") -> Icons.Rounded.ChildCare
        lower.contains("অনুবাদ") || lower.contains("translat") || lower.contains("ভাষা") -> Icons.Outlined.Translate
        lower.contains("ভ্রমণ") || lower.contains("travel") || lower.contains("বিশ্ব") || lower.contains("world") -> Icons.Outlined.Public
        lower.contains("থ্রিলার") || lower.contains("রহস্য") || lower.contains("detective") || lower.contains("mystery") -> Icons.Outlined.Search
        lower.contains("রোমান্স") || lower.contains("প্রেম") || lower.contains("romance") -> Icons.Rounded.FavoriteBorder
        lower.contains("প্রবন্ধ") || lower.contains("essay") || lower.contains("গবেষণা") || lower.contains("self") -> Icons.Outlined.Lightbulb
        else -> Icons.AutoMirrored.Rounded.MenuBook
    }
}

/**
 * Reusable liquid-glass collapsible panel (`vector-panel` / `liquid-glass-card`).
 * Kept intact for HomeScreen & other screens.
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
        shape = RoundedCornerShape(20.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.width(146.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.48f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .padding(top = 0.dp)
                        .size(50.dp),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = author.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (author.bookCount >= 3) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                ) {
                    Text(
                        text = "${Formatters.number(author.bookCount, useBnDigits)} " +
                            if (lang == AppLang.BN) "টি বই" else "books",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun TopContributorCard(
    rank: Int,
    user: TopUserSummary,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val badgeBg = when (rank) {
        1 -> Color(0xFFF59E0B)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val badgeFg = if (rank <= 3) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
    val isVerified = user.role.equals("admin", ignoreCase = true) ||
        user.role.equals("moderator", ignoreCase = true) ||
        user.bookCount >= 3

    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .width(156.dp)
            .testTag("top_user_card_${user.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                ) {
                    Text(
                        text = "#${Formatters.number(rank, useBnDigits)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                if (isVerified) {
                    Icon(
                        imageVector = Icons.Filled.Verified,
                        contentDescription = if (isBn) "যাচাইকৃত" else "Verified",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (!user.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = user.avatarUrl,
                            contentDescription = user.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = user.displayName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = user.displayName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                if (!user.username.isNullOrBlank()) {
                    Text(
                        text = "@${user.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            ) {
                Text(
                    text = "${Formatters.number(user.bookCount, useBnDigits)} ${if (isBn) "বই" else "books"} · " +
                        "${Formatters.number(user.totalDownloads, useBnDigits)} ${if (isBn) "ডা." else "dl"}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
    }
}
