package com.example.openshelf.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AvatarStackGroup
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CollectionSpineShelfGraphic
import com.example.openshelf.ui.components.CreatorBadgeSpec
import com.example.openshelf.ui.components.CreatorBadgeTone
import com.example.openshelf.ui.components.DissolvingSearchInput
import com.example.openshelf.ui.components.HexBadgeMedallion
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import java.util.Locale

private val REQUEST_EDITION_COLORS = listOf(
    Color(0xFF1B3B36) to Color(0xFF4B8A7E),
    Color(0xFF381E1A) to Color(0xFF8F5F51),
    Color(0xFF1A2433) to Color(0xFF526F99),
    Color(0xFF2B1B24) to Color(0xFF8C5875),
)

@Composable
internal fun ExploreRequestsTab(
    state: OpenShelfUiState,
    listState: LazyListState,
    isBn: Boolean,
    bnDigits: Boolean,
    onOpenCreateDialog: () -> Unit,
    onOpenUpload: () -> Unit,
    onToggleVote: (BookRequest) -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
) {
    var demandTab by remember { mutableStateOf("open") }
    var demandQuery by remember { mutableStateOf("") }
    var demandSortNewest by remember { mutableStateOf(false) }

    val openCount = remember(state.bookRequests) { state.bookRequests.count { it.status != "fulfilled" } }
    val fulfilledCount = remember(state.bookRequests) { state.bookRequests.count { it.status == "fulfilled" } }
    val categoryNameById = remember(state.categories) { state.categories.associate { it.id to it.name } }

    val filteredRequests = remember(state.bookRequests, demandTab, demandQuery, demandSortNewest) {
        val q = demandQuery.trim().lowercase(Locale.US)
        state.bookRequests
            .filter { req ->
                val statusOk = if (demandTab == "fulfilled") req.status == "fulfilled" else req.status != "fulfilled"
                val queryOk = q.isEmpty() ||
                    req.title.lowercase(Locale.US).contains(q) ||
                    req.author.lowercase(Locale.US).contains(q)
                statusOk && queryOk
            }
            .let { list ->
                if (demandSortNewest) list.sortedByDescending { it.createdAt }
                else list.sortedByDescending { it.voteCount }
            }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "req_summary_banner") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.24f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("demand_summary_banner"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.34f),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Whatshot,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = if (isBn) "পাঠকদের বইয়ের চাহিদা" else "Community Requests",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isBn) {
                                        "চাহিদা জানান ও পছন্দের বইয়ে ভোট দিন"
                                    } else {
                                        "Request missing editions or upvote community picks"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExploreMetricChip(
                            label = if (isBn) "চলমান অনুরোধ" else "Open",
                            value = Formatters.number(openCount, bnDigits),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            valueColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        ExploreMetricChip(
                            label = if (isBn) "সম্পন্ন হয়েছে" else "Fulfilled",
                            value = Formatters.number(fulfilledCount, bnDigits),
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                            valueColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onOpenCreateDialog,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("demand_new_request_button"),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "নতুন অনুরোধ" else "New Request", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenUpload,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "বই আপলোড" else "Contribute", maxLines = 1)
                        }
                    }
                }
            }
        }

        item(key = "req_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.BAR,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    DissolvingSearchInput(
                        query = demandQuery,
                        onQueryChange = { demandQuery = it },
                        placeholder = if (isBn) "অনুরোধ বা লেখক খুঁজুন..." else "Filter requested titles or authors...",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ExploreSegmentedChip(
                        selected = demandTab == "open",
                        onClick = { demandTab = "open" },
                        label = if (isBn) "চলমান (${Formatters.number(openCount, bnDigits)})" else "Active ($openCount)",
                    )
                    ExploreSegmentedChip(
                        selected = demandTab == "fulfilled",
                        onClick = { demandTab = "fulfilled" },
                        label = if (isBn) "সম্পন্ন (${Formatters.number(fulfilledCount, bnDigits)})" else "Fulfilled ($fulfilledCount)",
                    )
                    ExploreSegmentedChip(
                        selected = !demandSortNewest,
                        onClick = { demandSortNewest = false },
                        label = if (isBn) "সর্বোচ্চ ভোট" else "Top Voted",
                    )
                    ExploreSegmentedChip(
                        selected = demandSortNewest,
                        onClick = { demandSortNewest = true },
                        label = if (isBn) "নতুন" else "Newest",
                    )
                }
            }
        }

        if (filteredRequests.isEmpty()) {
            item(key = "req_empty") {
                ExploreEmptyStateCard(
                    icon = Icons.Outlined.Whatshot,
                    title = if (isBn) "কোনো অনুরোধ পাওয়া যায়নি" else "No matching requests",
                    subtitle = if (demandQuery.isNotBlank()) {
                        if (isBn) "অন্য কোনো নাম দিয়ে খুঁজুন অথবা নতুন অনুরোধ জমা দিন।" else "Try clearing your search or submit this title as a new request."
                    } else {
                        if (isBn) "এই তালিকায় এখনো কোনো অনুরোধ নেই। প্রথম অনুরোধটি আপনিই করুন!" else "Nothing here yet. Be the first to request a book!"
                    },
                    actionLabel = if (demandQuery.isNotBlank()) {
                        if (isBn) "ফিল্টার মুছুন" else "Clear Filter"
                    } else {
                        if (isBn) "বই অনুরোধ করুন" else "Request a Book"
                    },
                    onAction = {
                        if (demandQuery.isNotBlank()) demandQuery = "" else onOpenCreateDialog()
                    },
                )
            }
        } else {
            itemsIndexed(filteredRequests, key = { _, it -> "req_${it.id}" }) { idx, req ->
                val voted = state.votedRequestIds.contains(req.id)
                val fulfilledId = req.fulfilledBookId?.takeIf { req.status == "fulfilled" && it.isNotBlank() }
                val catLabel = req.categoryId?.let { categoryNameById[it] }
                DemandRequestCard(
                    request = req,
                    categoryLabel = catLabel,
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

@Composable
internal fun ExploreBooklistsTab(
    state: OpenShelfUiState,
    listState: LazyListState,
    lang: AppLang,
    isBn: Boolean,
    bnDigits: Boolean,
    onSelectCollection: (BookCollection) -> Unit,
) {
    var collectionKindFilter by remember { mutableStateOf("all") }
    var collectionQuery by remember { mutableStateOf("") }

    val filteredCollections = remember(state.publicCollections, collectionKindFilter, collectionQuery) {
        val q = collectionQuery.trim().lowercase(Locale.US)
        state.publicCollections.filter { col ->
            val kindOk = collectionKindFilter == "all" || col.kind.equals(collectionKindFilter, ignoreCase = true)
            val queryOk = q.isEmpty() ||
                col.name.lowercase(Locale.US).contains(q) ||
                col.authorFocus.orEmpty().lowercase(Locale.US).contains(q) ||
                col.description.orEmpty().lowercase(Locale.US).contains(q)
            kindOk && queryOk
        }
    }

    val kindCounts = remember(state.publicCollections) {
        mapOf(
            "all" to state.publicCollections.size,
            "somogro" to state.publicCollections.count { it.kind.equals("somogro", ignoreCase = true) },
            "curated" to state.publicCollections.count { it.kind.equals("curated", ignoreCase = true) },
            "series" to state.publicCollections.count { it.kind.equals("series", ignoreCase = true) },
        )
    }

    val featuredCol = filteredCollections.firstOrNull()
    val remainingCols = if (filteredCollections.size > 1) filteredCollections.drop(1) else emptyList()

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "col_search_and_filters") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.BAR,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    DissolvingSearchInput(
                        query = collectionQuery,
                        onQueryChange = { collectionQuery = it },
                        placeholder = if (isBn) "সমগ্র, সিরিজ বা লেখক খুঁজুন..." else "Search booklists, series or authors...",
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
                        val cnt = kindCounts[key] ?: 0
                        ExploreSegmentedChip(
                            selected = collectionKindFilter == key,
                            onClick = { collectionKindFilter = key },
                            label = "$label (${Formatters.number(cnt, bnDigits)})",
                        )
                    }
                }
            }
        }

        if (filteredCollections.isEmpty()) {
            item(key = "col_empty") {
                ExploreEmptyStateCard(
                    icon = Icons.Outlined.CollectionsBookmark,
                    title = if (isBn) "কোনো বুকলিস্ট পাওয়া যায়নি" else "No matching booklists",
                    subtitle = if (isBn) "অন্য ফিল্টার বা সার্চ কীওয়ার্ড চেষ্টা করে দেখুন।" else "Try switching categories or clearing your search.",
                    actionLabel = if (isBn) "সব বুকলিস্ট দেখুন" else "Reset Filters",
                    onAction = {
                        collectionKindFilter = "all"
                        collectionQuery = ""
                    },
                )
            }
        } else {
            if (featuredCol != null) {
                item(key = "col_hero_${featuredCol.id}") {
                    BooklistHeroSpotlightCard(
                        collection = featuredCol,
                        isBn = isBn,
                        useBnDigits = bnDigits,
                        onOpen = { onSelectCollection(featuredCol) },
                    )
                }
            }

            itemsIndexed(remainingCols, key = { _, it -> "hubcol_${it.id}" }) { idx, col ->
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
}

@Composable
internal fun ExploreAuthorsTab(
    state: OpenShelfUiState,
    listState: LazyListState,
    isBn: Boolean,
    bnDigits: Boolean,
    onSelectAuthor: (String) -> Unit,
    onSpotlightAuthor: (AuthorSummary) -> Unit,
) {
    var authorQuery by remember { mutableStateOf("") }
    var sortMode by remember { mutableStateOf("popular") } // popular, books, rating

    val filteredAuthors = remember(state.authors, authorQuery, sortMode) {
        val q = authorQuery.trim().lowercase(Locale.US)
        val matched = if (q.isEmpty()) {
            state.authors
        } else {
            state.authors.filter {
                it.name.lowercase(Locale.US).contains(q) ||
                    it.categories.any { c -> c.lowercase(Locale.US).contains(q) }
            }
        }
        when (sortMode) {
            "books" -> matched.sortedByDescending { it.bookCount }
            "rating" -> matched.sortedByDescending { it.avgRating }
            else -> matched.sortedByDescending { it.totalDownloads + it.totalViews }
        }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "auth_search") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BoooqdGlassSurface(
                    shape = CircleShape,
                    tone = BoooqdGlassTone.BAR,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    DissolvingSearchInput(
                        query = authorQuery,
                        onQueryChange = { authorQuery = it },
                        placeholder = if (isBn) "লেখকের নাম বা বিষয় খুঁজুন..." else "Search authors or genres...",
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExploreSegmentedChip(
                        selected = sortMode == "popular",
                        onClick = { sortMode = "popular" },
                        label = if (isBn) "জনপ্রিয়" else "Popular",
                    )
                    ExploreSegmentedChip(
                        selected = sortMode == "books",
                        onClick = { sortMode = "books" },
                        label = if (isBn) "সর্বাধিক বই" else "Most Books",
                    )
                    ExploreSegmentedChip(
                        selected = sortMode == "rating",
                        onClick = { sortMode = "rating" },
                        label = if (isBn) "সেরা রেটিং" else "Top Rated",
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
                            onAuthorClick = onSpotlightAuthor,
                        )
                        Text(
                            text = if (isBn) "দ্রুত প্রিভিউ দেখতে অ্যাভাটারে ট্যাপ করুন" else "Tap avatars for instant spotlight",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (filteredAuthors.isEmpty()) {
            item(key = "auth_empty") {
                ExploreEmptyStateCard(
                    icon = Icons.Outlined.Group,
                    title = if (isBn) "কোনো লেখক পাওয়া যায়নি" else "No authors match your search",
                    subtitle = if (isBn) "সার্চ মুছে সব লেখকের তালিকা দেখুন।" else "Clear your search query to browse all authors.",
                    actionLabel = if (isBn) "সব লেখক দেখুন" else "Show All Authors",
                    onAction = { authorQuery = "" },
                )
            }
        } else {
            itemsIndexed(filteredAuthors, key = { _, it -> "hubauth_${it.name}" }) { idx, author ->
                AuthorDirectoryShowcaseCard(
                    author = author,
                    isBn = isBn,
                    useBnDigits = bnDigits,
                    onClick = { onSelectAuthor(author.name) },
                    onQuickSpotlight = { onSpotlightAuthor(author) },
                    modifier = Modifier.boooqdStaggeredEntrance(idx),
                )
            }
        }
    }
}

@Composable
private fun BooklistHeroSpotlightCard(
    collection: BookCollection,
    isBn: Boolean,
    useBnDigits: Boolean,
    onOpen: () -> Unit,
) {
    val countVal = (collection.bookCount.takeIf { it > 0 } ?: collection.bookIds.size)
    val kindLabel = when (collection.kind.lowercase(Locale.US)) {
        "somogro" -> if (isBn) "সমগ্র" else "Complete Works"
        "curated" -> if (isBn) "নির্বাচিত" else "Curated"
        else -> if (isBn) "সিরিজ" else "Series"
    }

    BoooqdGlassSurface(
        onClick = onOpen,
        shape = RoundedCornerShape(24.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("collection_card_${collection.id}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val colCoverUrl = collection.coverUrl
                val colCoverLoaded = remember(colCoverUrl) { mutableStateOf(false) }
                if (!colCoverLoaded.value || colCoverUrl.isNullOrBlank()) {
                    CollectionSpineShelfGraphic(collection)
                }
                if (!colCoverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = colCoverUrl,
                        contentDescription = collection.name,
                        contentScale = ContentScale.Crop,
                        onSuccess = { colCoverLoaded.value = true },
                        onError = { colCoverLoaded.value = false },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.56f),
                                ),
                            ),
                        ),
                )

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (isBn) "বিশেষ সংগ্রহ · $kindLabel" else "Featured · $kindLabel",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.62f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                ) {
                    RollingNumberText(
                        text = "${Formatters.number(countVal, useBnDigits)} ${if (isBn) "টি বই" else "books"}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        useMonoTabular = false,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!collection.authorFocus.isNullOrBlank()) {
                    Text(
                        text = collection.authorFocus,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (!collection.description.isNullOrBlank()) {
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Button(
                    onClick = onOpen,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "সংগ্রহ খুলুন" else "Explore Booklist")
                }
            }
        }
    }
}

@Composable
private fun DemandRequestCard(
    request: BookRequest,
    categoryLabel: String?,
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
    val voteAccent = MaterialTheme.colorScheme.secondary

    BoooqdGlassSurface(
        onClick = fulfilledBookId?.let { id -> { onOpenFulfilledBook(id) } },
        shape = RoundedCornerShape(20.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(52.dp)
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
                            .height(1.5.dp)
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

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!categoryLabel.isNullOrBlank()) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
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
                            color = voteAccent.copy(alpha = (1f - p) * 0.55f),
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
                    shape = CircleShape,
                    color = if (voted) voteAccent else MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = if (voted) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .boooqdPressScale(voteInteraction)
                        .minimumInteractiveComponentSize()
                        .width(58.dp)
                        .testTag("vote_req_${request.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BoooqdIconSwap(
                            icon = if (voted) Icons.Filled.ArrowUpward else Icons.Outlined.ArrowUpward,
                            contentDescription = "Upvote",
                            tint = if (voted) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer,
                            size = 18.dp,
                        )
                        RollingNumberText(
                            text = Formatters.number(request.voteCount, bnDigits),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (voted) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer,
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
    onQuickSpotlight: () -> Unit,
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
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .fillMaxWidth()
            .testTag("author_showcase_${author.name}"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                ),
                            ),
                        ),
                ) {
                    if (validCovers.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .alpha(0.24f),
                        ) {
                            validCovers.forEach { coverUrl ->
                                AsyncImage(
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
                                    listOf(Color.Transparent, glass.cardBg.copy(alpha = 0.85f)),
                                ),
                            ),
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 26.dp)
                        .size(66.dp),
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

                val topCats = author.categories.take(2)
                if (topCats.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        topCats.forEach { cat ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }

                BoooqdGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tone = BoooqdGlassTone.SUBTLE,
                    borderWidth = 0.dp,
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
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                            Text(
                                text = if (isBn) "রেটিং" else "Rating",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    badges.forEach { badge ->
                        HexBadgeMedallion(badge = badge, sizeDp = 30.dp)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onQuickSpotlight,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (isBn) "প্রিভিউ" else "Spotlight",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = onClick,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text(
                            text = if (isBn) "সব বই" else "View Works",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExploreSegmentedChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            glass.orbBg
        },
        border = BorderStroke(
            width = if (selected) 1.dp else 0.75.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
            } else {
                glass.border
            },
        ),
        modifier = modifier.minimumInteractiveComponentSize(),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun ExploreMetricChip(
    label: String,
    value: String,
    containerColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            RollingNumberText(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = valueColor,
            )
        }
    }
}

@Composable
private fun ExploreEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.size(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Button(
                onClick = onAction,
                shape = CircleShape,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .height(48.dp),
            ) {
                Text(actionLabel)
            }
        }
    }
}
