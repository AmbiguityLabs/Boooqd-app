package com.example.openshelf.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ShowcaseSection
import com.example.openshelf.ui.components.AuthorShowcaseSkeleton
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CollectionListSkeletonRows
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance

private data class MiniAppTabSpec(
    val titleEn: String,
    val titleBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

/**
 * Full-screen customizable Author Profile Mini-App.
 * Mirrors the app's own feel inside an author's dedicated space:
 * - Internal borderless icon switcher: Home (ordered sections), Top 10 Showcase (#1-#10), Books, Booklists
 * - Authors & readers can customize section order (Books first / Booklists first / Top 10 first)
 *   and curate up to 10 ranked Top Books.
 */
@Composable
fun AuthorMiniAppScreen(
    authorName: String,
    books: List<Book>,
    collections: List<BookCollection>,
    activeTab: Int,
    isLoading: Boolean,
    showcaseKey: String,
    showcasePrefs: AuthorShowcasePrefs,
    bookmarkedIds: Set<String>,
    lang: AppLang,
    useBnDigits: Boolean,
    onSelectTab: (Int) -> Unit,
    onSaveShowcasePrefs: (AuthorShowcasePrefs) -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onBack: () -> Unit,
    authorBio: String? = null,
    authorAvatarOverride: String? = null,
    isFollowing: Boolean = false,
    isNotifying: Boolean = false,
    canEditAuthorMeta: Boolean = false,
    onToggleFollow: () -> Unit = {},
    onToggleNotify: () -> Unit = {},
    onSaveAuthorMeta: (avatarUrl: String?, bio: String?) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    var showCustomizer by remember { mutableStateOf(false) }
    var showEditMetaDialog by remember { mutableStateOf(false) }
    var selectedYearFilter by remember(authorName) { mutableStateOf<Int?>(null) }

    val distinctBooks = remember(books) { books.distinctBy { it.id } }
    val distinctCollections = remember(collections) { collections.distinctBy { it.id } }

    val availableYears = remember(distinctBooks) {
        distinctBooks.mapNotNull { it.publishedYear }.distinct().sortedDescending()
    }
    val filteredAuthorBooks = remember(distinctBooks, selectedYearFilter) {
        val yr = selectedYearFilter
        if (yr == null) distinctBooks else distinctBooks.filter { it.publishedYear == yr }
    }

    val top10Books = remember(distinctBooks, showcasePrefs.top10BookIds) {
        val byId = distinctBooks.associateBy { it.id }
        val explicit = showcasePrefs.top10BookIds.mapNotNull { byId[it] }
        val remaining = distinctBooks
            .filterNot { b -> explicit.any { it.id == b.id } }
            .sortedByDescending { it.downloadCount + it.viewCount + (it.ratingAvg * 50).toInt() }
        (explicit + remaining).distinctBy { it.id }.take(10)
    }

    val totalDownloads = remember(distinctBooks) { distinctBooks.sumOf { it.downloadCount } }
    val avgRating = remember(distinctBooks) {
        val rated = distinctBooks.filter { it.ratingAvg > 0.0 }
        if (rated.isEmpty()) 0.0 else rated.sumOf { it.ratingAvg } / rated.size
    }
    val heroCovers = remember(distinctBooks) { distinctBooks.mapNotNull { it.coverUrl }.distinct().take(4) }
    val avatarUrl = remember(distinctBooks, authorAvatarOverride) {
        authorAvatarOverride?.takeIf { it.isNotBlank() }
            ?: distinctBooks.firstNotNullOfOrNull { it.authorAvatarUrl }
    }

    val tabs = listOf(
        MiniAppTabSpec("Home", "হোম", Icons.Filled.Home, Icons.Outlined.Home),
        MiniAppTabSpec("Top 10", "সেরা ১০", Icons.Filled.Star, Icons.Outlined.StarOutline),
        MiniAppTabSpec("Books", "বই", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
        MiniAppTabSpec("Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark),
    )

    BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Minimal Borderless Mini-App Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("author_miniapp_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isBn) "ফিরে যান" else "Back",
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = authorName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isBn) {
                            "${Formatters.number(distinctBooks.size, useBnDigits)}টি বই · মিনি-অ্যাপ"
                        } else {
                            "${distinctBooks.size} editions · Author Space"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = { showCustomizer = true },
                    modifier = Modifier.testTag("author_miniapp_customize"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = if (isBn) "সাজান" else "Customize showcase",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "$authorName — boooqd")
                            putExtra(Intent.EXTRA_TEXT, "$authorName on boooqd\n${OpenShelfConfig.WEB_BASE_URL}")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = if (isBn) "শেয়ার" else "Share",
                    )
                }
            }

            // Icon-Only Internal Mini-App Navigation Capsule (Zero Labels)
            Surface(
                shape = CircleShape,
                color = glass.barBg,
                border = boooqdGlassStroke(width = 0.75.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEachIndexed { idx, spec ->
                        val active = activeTab == idx
                        val pillColor by animateColorAsState(
                            targetValue = if (active) glass.lensBg else Color.Transparent,
                            animationSpec = BoooqdMotion.moveTween(160),
                            label = "miniapp_tab_$idx",
                        )
                        val cd = if (isBn) spec.titleBn else spec.titleEn
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(pillColor)
                                .clickable { onSelectTab(idx) }
                                .testTag("author_miniapp_tab_$idx"),
                        ) {
                            BoooqdIconSwap(
                                icon = if (active) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = cd,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 21.dp,
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = { BoooqdMotion.fadeThrough() },
                label = "miniapp_body",
                modifier = Modifier.weight(1f),
            ) { currentTab ->
                when (currentTab) {
                    0 -> {
                        // Home Showcase rendered in user/author's custom ShowcaseSection order
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            item(key = "miniapp_hero") {
                                AuthorMiniAppHeroCard(
                                    authorName = authorName,
                                    tagline = showcasePrefs.customTagline,
                                    bio = authorBio,
                                    avatarUrl = avatarUrl,
                                    coverUrls = heroCovers,
                                    bookCount = distinctBooks.size,
                                    collectionCount = distinctCollections.size,
                                    totalDownloads = totalDownloads,
                                    avgRating = avgRating,
                                    isFollowing = isFollowing,
                                    isNotifying = isNotifying,
                                    canEditAuthorMeta = canEditAuthorMeta,
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                    onToggleFollow = onToggleFollow,
                                    onToggleNotify = onToggleNotify,
                                    onEditMeta = { showEditMetaDialog = true },
                                    onCustomize = { showCustomizer = true },
                                    onQuickReadFirst = {
                                        top10Books.firstOrNull()?.let(onQuickRead)
                                    },
                                )
                            }

                            if (isLoading && distinctBooks.isEmpty()) {
                                item(key = "miniapp_loading") { AuthorShowcaseSkeleton() }
                            } else {
                                showcasePrefs.sectionOrder.distinct().forEach { section ->
                                    when (section) {
                                        ShowcaseSection.TOP_TEN -> {
                                            if (top10Books.isNotEmpty()) {
                                                item(key = "sec_top10") {
                                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        MiniAppSectionTitle(
                                                            title = if (isBn) "লেখকের সেরা ১০ বই" else "Curated Top ${top10Books.size}",
                                                            actionLabel = if (isBn) "সব" else "See all",
                                                            onAction = { onSelectTab(1) },
                                                        )
                                                        LazyRow(
                                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                        ) {
                                                            itemsIndexed(top10Books, key = { idx, b -> "m_top_${idx}_${b.id}" }) { rankIdx, book ->
                                                                AuthorTopTenCard(
                                                                    rank = rankIdx + 1,
                                                                    book = book,
                                                                    useBnDigits = useBnDigits,
                                                                    onClick = { onSelectBook(book) },
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        ShowcaseSection.BOOKS -> {
                                            if (distinctBooks.isNotEmpty()) {
                                                item(key = "sec_books_header") {
                                                    MiniAppSectionTitle(
                                                        title = if (isBn) "প্রকাশিত বইসমূহ" else "Published Editions",
                                                        actionLabel = if (isBn) "সব দেখুন" else "All (${distinctBooks.size})",
                                                        onAction = { onSelectTab(2) },
                                                    )
                                                }
                                                itemsIndexed(distinctBooks.take(6), key = { idx, b -> "m_bk_${idx}_${b.id}" }) { idx, book ->
                                                    AuthorBookListRow(
                                                        book = book,
                                                        isBookmarked = bookmarkedIds.contains(book.id),
                                                        lang = lang,
                                                        useBnDigits = useBnDigits,
                                                        onSelect = { onSelectBook(book) },
                                                        onToggleBookmark = { onToggleBookmark(book) },
                                                        modifier = Modifier.boooqdStaggeredEntrance(idx),
                                                    )
                                                }
                                            }
                                        }
                                        ShowcaseSection.BOOKLISTS -> {
                                            if (distinctCollections.isNotEmpty()) {
                                                item(key = "sec_cols_header") {
                                                    MiniAppSectionTitle(
                                                        title = if (isBn) "সংকলন ও বুকলিস্ট" else "Author Booklists",
                                                        actionLabel = if (isBn) "সব" else "All (${distinctCollections.size})",
                                                        onAction = { onSelectTab(3) },
                                                    )
                                                }
                                                itemsIndexed(distinctCollections.take(4), key = { idx, c -> "m_col_${idx}_${c.id}" }) { idx, col ->
                                                    CollectionCardItem(
                                                        collection = col,
                                                        lang = lang,
                                                        useBnDigits = useBnDigits,
                                                        onClick = { onSelectCollection(col) },
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .boooqdStaggeredEntrance(idx),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        // Top 10 Ranked Showcase Tab
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "top10_banner") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isBn) "সেরা ১০ বাছাই" else "Top 10 Showcase",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Surface(
                                        onClick = { showCustomizer = true },
                                        shape = CircleShape,
                                        color = glass.orbBg,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                            Text(if (isBn) "র‍্যাংক সাজান" else "Rank", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                            if (isLoading && top10Books.isEmpty()) {
                                item(key = "top10_skel") { BookListSkeletonRows(count = 5, showRankNumber = true) }
                            } else {
                                itemsIndexed(top10Books, key = { idx, b -> "t10_${idx}_${b.id}" }) { idx, book ->
                                    AuthorBookListRow(
                                        rankNumber = idx + 1,
                                        book = book,
                                        isBookmarked = bookmarkedIds.contains(book.id),
                                        lang = lang,
                                        useBnDigits = useBnDigits,
                                        onSelect = { onSelectBook(book) },
                                        onToggleBookmark = { onToggleBookmark(book) },
                                        modifier = Modifier.boooqdStaggeredEntrance(idx),
                                    )
                                }
                            }
                        }
                    }
                    2 -> {
                        // All Books by Author with Publication Year Filter
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item(key = "all_books_hdr") {
                                Text(
                                    text = if (isBn) {
                                        "সকল বই (${Formatters.number(filteredAuthorBooks.size, useBnDigits)})"
                                    } else {
                                        "All Editions (${filteredAuthorBooks.size})"
                                    },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (availableYears.isNotEmpty()) {
                                item(key = "all_books_year_filter") {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.testTag("author_books_year_filter_row"),
                                    ) {
                                        item(key = "yr_all") {
                                            BoooqdFilterChip(
                                                selected = selectedYearFilter == null,
                                                onClick = { selectedYearFilter = null },
                                                label = { Text(if (isBn) "সব বছর" else "All Years") },
                                                modifier = Modifier.testTag("author_year_chip_all"),
                                            )
                                        }
                                        items(availableYears, key = { "yr_$it" }) { yr ->
                                            BoooqdFilterChip(
                                                selected = selectedYearFilter == yr,
                                                onClick = { selectedYearFilter = if (selectedYearFilter == yr) null else yr },
                                                label = { Text(Formatters.digits(yr.toString(), useBnDigits)) },
                                                modifier = Modifier.testTag("author_year_chip_$yr"),
                                            )
                                        }
                                    }
                                }
                            }
                            if (isLoading && distinctBooks.isEmpty()) {
                                item(key = "ab_skel") { BookListSkeletonRows(count = 5) }
                            } else {
                                itemsIndexed(filteredAuthorBooks, key = { idx, b -> "ab_${idx}_${b.id}" }) { idx, book ->
                                    AuthorBookListRow(
                                        book = book,
                                        isBookmarked = bookmarkedIds.contains(book.id),
                                        lang = lang,
                                        useBnDigits = useBnDigits,
                                        onSelect = { onSelectBook(book) },
                                        onToggleBookmark = { onToggleBookmark(book) },
                                        modifier = Modifier.boooqdStaggeredEntrance(idx),
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        // Collections / Booklists Tab
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            item(key = "all_cols_hdr") {
                                Text(
                                    text = if (isBn) "বুকলিস্ট ও সংকলন" else "Booklists & Series",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            if (isLoading && distinctCollections.isEmpty()) {
                                item(key = "author_cols_skel") { CollectionListSkeletonRows(count = 3) }
                            } else if (distinctCollections.isEmpty()) {
                                item(key = "no_author_cols") {
                                    BoooqdGlassSurface(
                                        shape = RoundedCornerShape(18.dp),
                                        tone = BoooqdGlassTone.CARD,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = if (isBn) "এই লেখকের এখনো কোনো বুকলিস্ট যুক্ত নেই।" else "No booklists featuring this author yet.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(20.dp),
                                        )
                                    }
                                }
                            } else {
                                itemsIndexed(distinctCollections, key = { idx, c -> "ac_${idx}_${c.id}" }) { idx, col ->
                                    CollectionCardItem(
                                        collection = col,
                                        lang = lang,
                                        useBnDigits = useBnDigits,
                                        onClick = { onSelectCollection(col) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .boooqdStaggeredEntrance(idx),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCustomizer) {
        AuthorMiniAppCustomizerDialog(
            authorName = authorName,
            availableBooks = distinctBooks,
            initialPrefs = showcasePrefs,
            lang = lang,
            onSave = { updated ->
                onSaveShowcasePrefs(updated)
                showCustomizer = false
            },
            onDismiss = { showCustomizer = false },
        )
    }

    if (showEditMetaDialog) {
        var avatarDraft by remember(authorName, avatarUrl) { mutableStateOf(avatarUrl.orEmpty()) }
        var bioDraft by remember(authorName, authorBio) { mutableStateOf(authorBio.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showEditMetaDialog = false },
            containerColor = glass.sheetBg,
            title = {
                Text(if (isBn) "লেখকের তথ্য সম্পাদনা" else "Edit Author Info")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = avatarDraft,
                        onValueChange = { avatarDraft = it },
                        label = { Text(if (isBn) "ছবির URL (ঐচ্ছিক)" else "Photo URL (optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("author_meta_avatar_input"),
                    )
                    OutlinedTextField(
                        value = bioDraft,
                        onValueChange = { bioDraft = it.take(500) },
                        label = { Text(if (isBn) "সংক্ষিপ্ত পরিচিতি" else "Author Bio") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("author_meta_bio_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveAuthorMeta(
                            avatarDraft.trim().ifBlank { null },
                            bioDraft.trim().ifBlank { null },
                        )
                        showEditMetaDialog = false
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("author_meta_save_button"),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditMetaDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun AuthorMiniAppHeroCard(
    authorName: String,
    tagline: String,
    bio: String?,
    avatarUrl: String?,
    coverUrls: List<String>,
    bookCount: Int,
    collectionCount: Int,
    totalDownloads: Int,
    avgRating: Double,
    isFollowing: Boolean,
    isNotifying: Boolean,
    canEditAuthorMeta: Boolean,
    isBn: Boolean,
    useBnDigits: Boolean,
    onToggleFollow: () -> Unit,
    onToggleNotify: () -> Unit,
    onEditMeta: () -> Unit,
    onCustomize: () -> Unit,
    onQuickReadFirst: () -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer

    BoooqdGlassSurface(
        shape = RoundedCornerShape(24.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(primaryContainer, primary.copy(alpha = 0.25f)),
                        ),
                    ),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    coverUrls.forEach { url ->
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alpha = 0.35f,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = primary,
                        modifier = Modifier.size(56.dp),
                    ) {
                        if (!avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = authorName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = authorName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = authorName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tagline.ifBlank {
                                if (isBn) "স্বতন্ত্র লেখক প্রোফাইল ও সংগ্রহশালা" else "Curated Author Shelf & Booklists"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (!bio.isNullOrBlank()) {
                Text(
                    text = bio,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                MiniAppStat(Formatters.number(bookCount, useBnDigits), if (isBn) "বই" else "Books")
                MiniAppStat(Formatters.number(collectionCount, useBnDigits), if (isBn) "বুকলিস্ট" else "Lists")
                MiniAppStat(Formatters.number(totalDownloads, useBnDigits), if (isBn) "পঠিত" else "Reads")
                MiniAppStat(
                    if (avgRating > 0.0) Formatters.digits(String.format("%.1f", avgRating), useBnDigits) else "—",
                    if (isBn) "রেটিং" else "Rating",
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isFollowing) {
                    OutlinedButton(
                        onClick = onToggleFollow,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("author_follow_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "অনুসরণ করছেন" else "Following", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                } else {
                    Button(
                        onClick = onToggleFollow,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("author_follow_button"),
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "অনুসরণ করুন" else "Follow", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                Surface(
                    onClick = onToggleNotify,
                    shape = CircleShape,
                    color = if (isNotifying) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("author_notify_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isNotifying) Icons.Filled.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = if (isBn) "নতুন বইয়ের নোটিফিকেশন" else "Notify on new books",
                            tint = if (isNotifying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                if (canEditAuthorMeta) {
                    Surface(
                        onClick = onEditMeta,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("author_edit_meta_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = if (isBn) "লেখকের তথ্য সম্পাদনা" else "Edit author info",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (bookCount > 0) {
                    Button(
                        onClick = onQuickReadFirst,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "শুরু থেকে পড়ুন" else "Read Top Pick",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = onCustomize,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "লেআউট সাজান" else "Layout Order",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniAppStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun MiniAppSectionTitle(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = actionLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onAction)
                .padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AuthorTopTenCard(
    rank: Int,
    book: Book,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .width(134.dp)
            .boooqdPressScale(interaction),
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box {
                BookCoverVisual(book = book, modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp)
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "#${Formatters.number(rank, useBnDigits)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AuthorBookListRow(
    book: Book,
    isBookmarked: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onSelect: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier,
    rankNumber: Int? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    BoooqdGlassSurface(
        onClick = onSelect,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .fillMaxWidth()
            .boooqdPressScale(interaction),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (rankNumber != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = Formatters.number(rankNumber, useBnDigits),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            BookCoverVisual(book = book, modifier = Modifier.width(50.dp), cornerRadius = 8.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    text = listOfNotNull(
                        book.category.takeIf { it.isNotBlank() },
                        Formatters.fileSize(book.sizeBytes, useBnDigits).takeIf { it.isNotBlank() },
                        Formatters.langLabel(book.language, lang),
                    ).distinct().joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            IconButton(onClick = onToggleBookmark) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    contentDescription = "Bookmark",
                    tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Shared Customizer Dialog used inside both AuthorMiniAppScreen and ProfileScreen:
 * - Reorder Mini-App Home sections (Books first, Booklists first, or Top 10 first)
 * - Set a custom Mini-App tagline
 * - Pick & rank up to 10 Top Books (#1..#10)
 */
@Composable
fun AuthorMiniAppCustomizerDialog(
    authorName: String,
    availableBooks: List<Book>,
    initialPrefs: AuthorShowcasePrefs,
    lang: AppLang,
    onSave: (AuthorShowcasePrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val celebration = LocalBoooqdCelebration.current
    val distinctAvailableBooks = remember(availableBooks) { availableBooks.distinctBy { it.id } }

    val sectionOrder = remember(initialPrefs) {
        mutableStateListOf<ShowcaseSection>().apply {
            addAll(initialPrefs.sectionOrder.distinct())
            ShowcaseSection.entries.forEach { if (!contains(it)) add(it) }
        }
    }
    var tagline by remember(initialPrefs) { mutableStateOf(initialPrefs.customTagline) }
    val selectedTopIds = remember(initialPrefs) {
        mutableStateListOf<String>().apply { addAll(initialPrefs.top10BookIds.take(10)) }
    }

    val initialOrder = remember(initialPrefs) {
        buildList {
            addAll(initialPrefs.sectionOrder.distinct())
            ShowcaseSection.entries.forEach { if (!contains(it)) add(it) }
        }
    }
    val initialTagline = remember(initialPrefs) { initialPrefs.customTagline.trim() }
    val initialTopIds = remember(initialPrefs) { initialPrefs.top10BookIds.take(10) }
    var showUnsavedWarning by remember { mutableStateOf(false) }

    val hasUnsavedChanges = tagline.trim() != initialTagline ||
        sectionOrder.toList() != initialOrder ||
        selectedTopIds.toList() != initialTopIds

    fun saveAndClose() {
        celebration?.fireConfetti()
        onSave(
            AuthorShowcasePrefs(
                sectionOrder = sectionOrder.toList(),
                top10BookIds = selectedTopIds.toList().take(10),
                customTagline = tagline.trim(),
            ),
        )
    }

    fun attemptClose() {
        if (hasUnsavedChanges) {
            showUnsavedWarning = true
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = ::attemptClose,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = ::attemptClose) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Close")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "মিনি-অ্যাপ সাজান" else "Customize Showcase",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = authorName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Button(
                        onClick = {
                            celebration?.fireConfetti()
                            onSave(
                                AuthorShowcasePrefs(
                                    sectionOrder = sectionOrder.toList(),
                                    top10BookIds = selectedTopIds.toList().take(10),
                                    customTagline = tagline.trim(),
                                ),
                            )
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("miniapp_customizer_save"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isBn) "সেভ" else "Save")
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "cust_tagline") {
                        OutlinedTextField(
                            value = tagline,
                            onValueChange = { tagline = it },
                            label = { Text(if (isBn) "প্রোফাইল স্লোগান (ঐচ্ছিক)" else "Showcase Tagline (optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = glass.orbBg,
                                unfocusedContainerColor = glass.orbBg,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    item(key = "cust_order_hdr") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (isBn) "সেকশনের ক্রম (কোনটি আগে দেখবে)" else "Section Priority Order",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) {
                                    "চাইলে বই আগে, বুকলিস্ট আগে বা সেরা ১০ আগে দেখান"
                                } else {
                                    "Place Books first, Booklists first, or Top 10 first"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    itemsIndexed(sectionOrder, key = { _, s -> "ord_${s.name}" }) { idx, sec ->
                        val label = when (sec) {
                            ShowcaseSection.TOP_TEN -> if (isBn) "সেরা ১০ বাছাই" else "Top 10 Showcase"
                            ShowcaseSection.BOOKS -> if (isBn) "প্রকাশিত বইসমূহ" else "Published Books"
                            ShowcaseSection.BOOKLISTS -> if (isBn) "বুকলিস্ট ও সংকলন" else "Booklists & Series"
                        }
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${idx + 1}.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (idx > 0) {
                                    IconButton(
                                        onClick = {
                                            val item = sectionOrder.removeAt(idx)
                                            sectionOrder.add(idx - 1, item)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move section up", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (idx < sectionOrder.lastIndex) {
                                    IconButton(
                                        onClick = {
                                            val item = sectionOrder.removeAt(idx)
                                            sectionOrder.add(idx + 1, item)
                                        },
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move section down", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    if (distinctAvailableBooks.isNotEmpty()) {
                        item(key = "cust_top10_hdr") {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (isBn) {
                                        "সেরা ১০ তালিকা বাছাই (${selectedTopIds.size}/১০)"
                                    } else {
                                        "Curate Top 10 List (${selectedTopIds.size}/10)"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isBn) {
                                        "সর্বোচ্চ ১০টি বই ট্যাপ করে র‍্যাংক করুন"
                                    } else {
                                        "Tap books in preferred rank order (max 10)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        itemsIndexed(distinctAvailableBooks, key = { idx, b -> "pick10_${idx}_${b.id}" }) { _, book ->
                            val rankIdx = selectedTopIds.indexOf(book.id)
                            val picked = rankIdx >= 0
                            BoooqdGlassSurface(
                                onClick = {
                                    if (picked) {
                                        selectedTopIds.removeAt(rankIdx)
                                    } else if (selectedTopIds.size < 10) {
                                        selectedTopIds.add(book.id)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BookCoverVisual(book = book, modifier = Modifier.width(38.dp), cornerRadius = 5.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(book.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = if (picked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (picked) {
                                                Text(
                                                    text = "#${rankIdx + 1}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            } else {
                                                Icon(
                                                    Icons.Rounded.Add,
                                                    contentDescription = "Add to Top 10",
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

    if (showUnsavedWarning) {
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.AUTHOR_SHOWCASE,
            lang = lang,
            onKeepEditing = { showUnsavedWarning = false },
            onDiscard = {
                showUnsavedWarning = false
                onDismiss()
            },
            onSaveAndLeave = {
                showUnsavedWarning = false
                saveAndClose()
            },
        )
    }
}
