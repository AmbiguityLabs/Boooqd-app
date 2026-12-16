package com.example.openshelf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.Category
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdChipBorder

@Composable
private fun SettingsOrderRow(
    position: Int,
    totalCount: Int,
    title: String,
    isVisible: Boolean,
    canHide: Boolean,
    isDefaultBadge: Boolean = false,
    useBnDigits: Boolean,
    isBn: Boolean,
    testTagPrefix: String,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisible: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(glass.orbBg.copy(alpha = if (isVisible) 0.55f else 0.25f))
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .alpha(if (isVisible) 1f else 0.6f),
    ) {
        Surface(
            shape = CircleShape,
            color = if (isVisible) MaterialTheme.colorScheme.primaryContainer else glass.orbBg,
            modifier = Modifier.size(26.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = Formatters.number(position + 1, useBnDigits),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isVisible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (isDefaultBadge) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = if (isBn) "ডিফল্ট" else "Default",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
        IconButton(
            onClick = onMoveUp,
            enabled = position > 0,
            modifier = Modifier
                .size(40.dp)
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_up"),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowUpward,
                contentDescription = if (isBn) "উপরে নিন" else "Move up",
                modifier = Modifier.size(18.dp),
            )
        }
        IconButton(
            onClick = onMoveDown,
            enabled = position < totalCount - 1,
            modifier = Modifier
                .size(40.dp)
                .minimumInteractiveComponentSize()
                .testTag("${testTagPrefix}_down"),
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = if (isBn) "নিচে নিন" else "Move down",
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedStretchSwitch(
            checked = isVisible,
            onCheckedChange = {
                if (!isVisible || canHide) {
                    onToggleVisible()
                }
            },
            modifier = Modifier.testTag("${testTagPrefix}_toggle"),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeFeedConfiguratorCard(
    feedPrefs: FeedPreferences,
    isBn: Boolean,
    useBnDigits: Boolean,
    onHeroModeChange: (HeroFeedMode) -> Unit,
    onToggleAnnouncements: (Boolean) -> Unit,
    onMoveSection: (HomeFeedSectionId, Int) -> Unit,
    onToggleSection: (HomeFeedSectionId) -> Unit,
    onReset: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val visibleSet = feedPrefs.visibleHomeSections
    val canHide = visibleSet.size > 1

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_home_feed_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isBn) "হোম ফিড কনফিগারেশন" else "Home Feed Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "হোম সেকশন সাজান ও চালু/বন্ধ করুন" else "Reorder & toggle sections shown on Home",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("settings_home_feed_reset"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রিসেট" else "Reset")
                }
            }

            Text(
                text = if (isBn) "হিরো পোস্টার শোকেস" else "Hero Poster Showcase",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HeroFeedMode.entries.forEach { mode ->
                    val label = when (mode) {
                        HeroFeedMode.MIXED -> if (isBn) "মিক্সড" else "Mixed"
                        HeroFeedMode.TRENDING -> if (isBn) "ট্রেন্ডিং" else "Trending"
                        HeroFeedMode.NEWEST -> if (isBn) "সর্বশেষ" else "Newest"
                    }
                    FilterChip(
                        selected = feedPrefs.heroMode == mode,
                        onClick = { onHeroModeChange(mode) },
                        border = boooqdChipBorder(selected = feedPrefs.heroMode == mode),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_hero_mode_${mode.name.lowercase()}"),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isBn) "সাইট ঘোষণা ব্যানার দেখান" else "Show Announcement Banner",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                AnimatedStretchSwitch(
                    checked = feedPrefs.showHomeAnnouncements,
                    onCheckedChange = onToggleAnnouncements,
                    modifier = Modifier.testTag("settings_home_announcements_switch"),
                )
            }

            HorizontalDivider(color = glass.borderSubtle)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                feedPrefs.homeOrder.forEachIndexed { idx, sectionId ->
                    val label = when (sectionId) {
                        HomeFeedSectionId.HERO_POSTER -> if (isBn) "পোস্টার ডেক হিরো" else "Hero Poster Deck"
                        HomeFeedSectionId.TOP_TEN -> if (isBn) "সেরা ১০ শেল্ফ" else "Top 10 Shelf"
                        HomeFeedSectionId.CONTINUE_READING -> if (isBn) "অসমাপ্ত পড়া" else "Finish Reading"
                    }
                    SettingsOrderRow(
                        position = idx,
                        totalCount = feedPrefs.homeOrder.size,
                        title = label,
                        isVisible = sectionId !in feedPrefs.homeHidden,
                        canHide = canHide,
                        useBnDigits = useBnDigits,
                        isBn = isBn,
                        testTagPrefix = "home_pref_${sectionId.name.lowercase()}",
                        onMoveUp = { onMoveSection(sectionId, -1) },
                        onMoveDown = { onMoveSection(sectionId, +1) },
                        onToggleVisible = { onToggleSection(sectionId) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExploreFeedConfiguratorCard(
    feedPrefs: FeedPreferences,
    categories: List<Category>,
    isBn: Boolean,
    useBnDigits: Boolean,
    onMoveSection: (ExploreFeedSectionId, Int) -> Unit,
    onToggleSection: (ExploreFeedSectionId) -> Unit,
    onSelectLangFilter: (FeedLangFilter) -> Unit,
    onSelectDefaultSort: (BookSort) -> Unit,
    onTogglePreferredCategory: (String) -> Unit,
    onClearPreferredCategories: () -> Unit,
    onReset: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val canHide = feedPrefs.visibleExploreSections.size > 1

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_explore_feed_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Explore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isBn) "এক্সপ্লোর ও ফিড সেটিংস" else "Explore Feed Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "ভাষা, বাছাই ও সেকশনের ক্রম নিজের মতো সেট করুন" else "Customize language, sorting, topics & section order",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("settings_explore_feed_reset"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রিসেট" else "Reset")
                }
            }

            Text(
                text = if (isBn) "ফিডে বইয়ের ভাষা" else "Default Book Language in Feed",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FeedLangFilter.entries.forEach { filter ->
                    val label = when (filter) {
                        FeedLangFilter.ALL -> if (isBn) "সব ভাষা" else "All Languages"
                        FeedLangFilter.BN -> if (isBn) "বাংলা" else "Bengali"
                        FeedLangFilter.EN -> if (isBn) "ইংরেজি" else "English"
                    }
                    FilterChip(
                        selected = feedPrefs.feedLangFilter == filter,
                        onClick = { onSelectLangFilter(filter) },
                        border = boooqdChipBorder(selected = feedPrefs.feedLangFilter == filter),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_feed_lang_${filter.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = if (isBn) "ডিফল্ট ক্যাটালগ সাজানো" else "Default Catalog Sort",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BookSort.entries.forEach { sort ->
                    val label = when (sort) {
                        BookSort.POPULAR -> if (isBn) "জনপ্রিয়" else "Popular"
                        BookSort.NEWEST -> if (isBn) "নতুন" else "Newest"
                        BookSort.TOP_RATED -> if (isBn) "সেরা রেটিং" else "Top Rated"
                        BookSort.MOST_VIEWED -> if (isBn) "সর্বাধিক দেখা" else "Most Viewed"
                    }
                    FilterChip(
                        selected = feedPrefs.defaultBrowseSort == sort,
                        onClick = { onSelectDefaultSort(sort) },
                        border = boooqdChipBorder(selected = feedPrefs.defaultBrowseSort == sort),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_feed_sort_${sort.name.lowercase()}"),
                    )
                }
            }

            if (categories.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (isBn) "পছন্দের বিষয় (ফিড ফিল্টার)" else "Preferred Topics (Feed Filter)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (feedPrefs.preferredCategories.isNotEmpty()) {
                        TextButton(
                            onClick = onClearPreferredCategories,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(if (isBn) "সব দেখান" else "All Topics")
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    categories.take(14).forEach { cat ->
                        val selected = cat.name in feedPrefs.preferredCategories
                        FilterChip(
                            selected = selected,
                            onClick = { onTogglePreferredCategory(cat.name) },
                            border = boooqdChipBorder(selected = selected),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(cat.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }

            HorizontalDivider(color = glass.borderSubtle)

            Text(
                text = if (isBn) "এক্সপ্লোর সেকশনের ক্রম" else "Explore Sections Order",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                feedPrefs.exploreOrder.forEachIndexed { idx, sectionId ->
                    val label = when (sectionId) {
                        ExploreFeedSectionId.NEWLY_ADDED -> if (isBn) "নতুন যুক্ত হওয়া বই" else "Newly Added"
                        ExploreFeedSectionId.REQUESTS -> if (isBn) "বইয়ের চাহিদা" else "Book Requests"
                        ExploreFeedSectionId.TOPICS -> if (isBn) "বিষয়ভিত্তিক তালিকা" else "Explore Topics"
                        ExploreFeedSectionId.BOOKLISTS -> if (isBn) "নির্বাচিত বুকলিস্ট" else "Curated Booklists"
                        ExploreFeedSectionId.AUTHORS -> if (isBn) "জনপ্রিয় লেখকবৃন্দ" else "Featured Authors"
                        ExploreFeedSectionId.TOP_USERS -> if (isBn) "শীর্ষ অবদানকারী" else "Top Contributors"
                        ExploreFeedSectionId.BOOKSHELF_FEED -> if (isBn) "আরও বইয়ের শেল্ফ" else "Bookshelf Feed"
                    }
                    SettingsOrderRow(
                        position = idx,
                        totalCount = feedPrefs.exploreOrder.size,
                        title = label,
                        isVisible = sectionId !in feedPrefs.exploreHidden,
                        canHide = canHide,
                        useBnDigits = useBnDigits,
                        isBn = isBn,
                        testTagPrefix = "explore_pref_${sectionId.name.lowercase()}",
                        onMoveUp = { onMoveSection(sectionId, -1) },
                        onMoveDown = { onMoveSection(sectionId, +1) },
                        onToggleVisible = { onToggleSection(sectionId) },
                    )
                }
            }
        }
    }
}

@Composable
fun LibraryFeedConfiguratorCard(
    feedPrefs: FeedPreferences,
    isBn: Boolean,
    useBnDigits: Boolean,
    onMoveSection: (LibraryFeedId, Int) -> Unit,
    onToggleSection: (LibraryFeedId) -> Unit,
    onReset: () -> Unit,
) {
    val defaultFeed = feedPrefs.defaultLibraryFeed
    val canHide = feedPrefs.visibleLibraryFeeds.size > 1

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_library_feed_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bookmarks,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isBn) "লাইব্রেরি ট্যাব কনফিগারেশন" else "Library Tabs Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "প্রথম দৃশ্যমান ট্যাবটি ডিফল্ট হিসেবে খুলবে" else "First visible tab opens by default",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("settings_library_feed_reset"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রিসেট" else "Reset")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                feedPrefs.libraryOrder.forEachIndexed { idx, feedId ->
                    val label = when (feedId) {
                        LibraryFeedId.BOOKLISTS -> if (isBn) "বুকলিস্ট" else "Booklists"
                        LibraryFeedId.READING -> if (isBn) "চলমান পড়া" else "Continue Reading"
                        LibraryFeedId.BOOKMARKS -> if (isBn) "বুকমার্ক" else "Bookmarks"
                        LibraryFeedId.HISTORY -> if (isBn) "ইতিহাস" else "History"
                        LibraryFeedId.UPLOADS -> if (isBn) "আমার আপলোড" else "Uploads"
                        LibraryFeedId.DOWNLOADS -> if (isBn) "ডাউনলোড ও অফলাইন" else "Downloads & Offline"
                    }
                    SettingsOrderRow(
                        position = idx,
                        totalCount = feedPrefs.libraryOrder.size,
                        title = label,
                        isVisible = feedId !in feedPrefs.libraryHidden,
                        canHide = canHide,
                        isDefaultBadge = feedId == defaultFeed,
                        useBnDigits = useBnDigits,
                        isBn = isBn,
                        testTagPrefix = "library_pref_${feedId.name.lowercase()}",
                        onMoveUp = { onMoveSection(feedId, -1) },
                        onMoveDown = { onMoveSection(feedId, +1) },
                        onToggleVisible = { onToggleSection(feedId) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderDefaultsSettingsCard(
    readerTheme: ReaderTheme,
    viewMode: PdfViewMode,
    fitMode: PdfFitMode,
    invertMode: PdfInvertMode,
    warmth: Float,
    doubleTapZoom: Float,
    tapZonesEnabled: Boolean,
    keepScreenOn: Boolean,
    isBn: Boolean,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onSelectViewMode: (PdfViewMode) -> Unit,
    onSelectFitMode: (PdfFitMode) -> Unit,
    onSelectInvertMode: (PdfInvertMode) -> Unit,
    onChangeWarmth: (Float) -> Unit,
    onSelectDoubleTapZoom: (Float) -> Unit,
    onToggleTapZones: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
) {
    val glass = LocalBoooqdGlass.current

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_reader_defaults_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoStories,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column {
                    Text(
                        text = if (isBn) "রিডার ডিফল্ট সেটিংস" else "Reader Defaults",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBn) "বই পড়ার থিম, ইনভার্সন, জুম ও স্ক্রিন অপশন" else "Default paper tone, dark inversion, zoom & paging controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = if (isBn) "পৃষ্ঠার থিম" else "Paper Theme",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ReaderTheme.entries.forEach { theme ->
                    val label = when (theme) {
                        ReaderTheme.PAPER -> if (isBn) "কাগজ" else "Paper"
                        ReaderTheme.SEPIA -> if (isBn) "সেপিয়া" else "Sepia"
                        ReaderTheme.SLATE -> if (isBn) "স্লেট" else "Slate"
                        ReaderTheme.DARK -> if (isBn) "নাইট" else "Night"
                    }
                    FilterChip(
                        selected = readerTheme == theme,
                        onClick = { onSelectReaderTheme(theme) },
                        border = boooqdChipBorder(selected = readerTheme == theme),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            Text(
                text = if (isBn) "পেজ ইনভার্সন (ডার্ক রিডিং)" else "Page Inversion Mode",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    PdfInvertMode.OFF to (if (isBn) "বন্ধ" else "Off"),
                    PdfInvertMode.SMART to (if (isBn) "স্মার্ট ডার্ক" else "Smart Dark"),
                    PdfInvertMode.CLASSIC to (if (isBn) "ক্লাসিক" else "Classic"),
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = invertMode == mode,
                        onClick = { onSelectInvertMode(mode) },
                        border = boooqdChipBorder(selected = invertMode == mode),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_reader_invert_${mode.name.lowercase()}"),
                    )
                }
            }
            Text(
                text = when (invertMode) {
                    PdfInvertMode.OFF -> if (isBn) "পাতার আসল রঙ দেখায়।" else "Displays original page colors."
                    PdfInvertMode.SMART -> if (isBn) "সাদা পাতা ডার্ক করে, কিন্তু ছবি ও রঙিন লেখার রঙ ঠিক রাখে।" else "Darkens white pages while keeping photos & artwork natural."
                    PdfInvertMode.CLASSIC -> if (isBn) "উচ্চ-কনট্রাস্ট নেগেটিভ — স্ক্যান বইয়ের জন্য সেরা।" else "High-contrast negative for crisp text & scanned pages."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            HorizontalDivider(color = glass.borderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "ওয়ার্ম আই-কমফোর্ট ফিল্টার" else "Warm Eye-Comfort Tint",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (warmth <= 0.01f) {
                        if (isBn) "বন্ধ" else "Off"
                    } else {
                        "${((warmth / 0.45f) * 100f).roundToInt()}%"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Slider(
                value = warmth,
                onValueChange = { onChangeWarmth(it.coerceIn(0f, 0.45f)) },
                valueRange = 0f..0.45f,
                modifier = Modifier.fillMaxWidth().testTag("settings_reader_warmth_slider"),
            )

            HorizontalDivider(color = glass.borderSubtle)

            Text(
                text = if (isBn) "পৃষ্ঠা প্রদর্শন" else "Page Layout",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PdfViewMode.entries.forEach { mode ->
                    val label = when (mode) {
                        PdfViewMode.CONTINUOUS -> if (isBn) "একটানা স্ক্রল" else "Continuous"
                        PdfViewMode.SINGLE -> if (isBn) "এক পৃষ্ঠা" else "Single Page"
                        PdfViewMode.SPREAD -> if (isBn) "দুই পৃষ্ঠা" else "2-Page Spread"
                    }
                    FilterChip(
                        selected = viewMode == mode,
                        onClick = { onSelectViewMode(mode) },
                        border = boooqdChipBorder(selected = viewMode == mode),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PdfFitMode.entries.forEach { fit ->
                    val label = when (fit) {
                        PdfFitMode.FIT_WIDTH -> if (isBn) "প্রস্থ ফিট" else "Fit Width"
                        PdfFitMode.FIT_PAGE -> if (isBn) "পূর্ণ পৃষ্ঠা" else "Fit Page"
                    }
                    FilterChip(
                        selected = fitMode == fit,
                        onClick = { onSelectFitMode(fit) },
                        border = boooqdChipBorder(selected = fitMode == fit),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            Text(
                text = if (isBn) "ডাবল-ট্যাপ জুম" else "Double-Tap Zoom Preset",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(1.5f to "1.5x", 2.0f to "2.0x", 2.5f to "2.5x").forEach { (preset, label) ->
                    val isZoomSelected = abs(doubleTapZoom - preset) < 0.05f
                    FilterChip(
                        selected = isZoomSelected,
                        onClick = { onSelectDoubleTapZoom(preset) },
                        border = boooqdChipBorder(selected = isZoomSelected),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(label) },
                    )
                }
            }

            HorizontalDivider(color = glass.borderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = if (isBn) "কিনারায় ট্যাপ করে পাতা উল্টান" else "Tap Edges to Turn Pages",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = if (isBn) "এক পৃষ্ঠা বা ২-পৃষ্ঠা মোডে বাম/ডানে ট্যাপ করুন" else "Tap left or right edges in Single or Spread mode",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                AnimatedStretchSwitch(
                    checked = tapZonesEnabled,
                    onCheckedChange = onToggleTapZones,
                    modifier = Modifier.testTag("settings_reader_tap_zones_switch"),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "পড়ার সময় স্ক্রিন চালু রাখুন" else "Keep screen awake while reading",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                AnimatedStretchSwitch(
                    checked = keepScreenOn,
                    onCheckedChange = onToggleKeepScreenOn,
                    modifier = Modifier.testTag("settings_reader_keep_on_switch"),
                )
            }
        }
    }
}

fun MenuShortcutId.localizedLabel(isBn: Boolean): String = when (this) {
    MenuShortcutId.HOME -> if (isBn) "হোম" else "Home"
    MenuShortcutId.BROWSE -> if (isBn) "ক্যাটালগ খুঁজুন" else "Browse Catalog"
    MenuShortcutId.UPLOAD -> if (isBn) "বই আপলোড" else "Upload Book"
    MenuShortcutId.LIBRARY -> if (isBn) "আমার লাইব্রেরি" else "Library"
    MenuShortcutId.SEARCH -> if (isBn) "বই খুঁজুন" else "Search Books"
    MenuShortcutId.EXPLORE_ALL -> if (isBn) "সব এক্সপ্লোর করুন" else "Explore All"
    MenuShortcutId.BOOKLISTS -> if (isBn) "বুকলিস্ট" else "Booklists"
    MenuShortcutId.REQUESTS -> if (isBn) "বইয়ের চাহিদা" else "Requests"
    MenuShortcutId.AUTHORS -> if (isBn) "লেখক ও অবদানকারী" else "Authors"
    MenuShortcutId.PROFILE -> if (isBn) "প্রোফাইল" else "Profile"
    MenuShortcutId.SETTINGS -> if (isBn) "সেটিংস ও থিম" else "Settings"
    MenuShortcutId.MOOD -> if (isBn) "মুড চেক-ইন" else "Mood Check-In"
    MenuShortcutId.NOTIFICATIONS -> if (isBn) "নোটিফিকেশন" else "Notifications"
    MenuShortcutId.CONTINUE_READING -> if (isBn) "সর্বশেষ বই পড়া চালান" else "Resume Last Book"
    MenuShortcutId.TOGGLE_THEME -> if (isBn) "হালকা / ডার্ক থিম বদলান" else "Switch Light / Dark"
    MenuShortcutId.APPEARANCE_THEMES -> if (isBn) "রূপ ও থিম স্টুডিও" else "Appearance & Themes"
}

@Composable
fun MenuShortcutsConfiguratorCard(
    feedPrefs: FeedPreferences,
    isBn: Boolean,
    useBnDigits: Boolean,
    onMoveShortcut: (MenuShortcutId, Int) -> Unit,
    onToggleShortcut: (MenuShortcutId) -> Unit,
    onReset: () -> Unit,
) {
    val canHide = feedPrefs.visibleMenuShortcuts.size > 1

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("settings_menu_shortcuts_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Menu,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = if (isBn) "মেনু শর্টকাট কাস্টমাইজ" else "Menu Shortcuts Studio",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) {
                                "সাইড মেনু ও দ্রুত অ্যাকশনে যা দেখাতে চান তা সাজান ও চালু/বন্ধ করুন"
                            } else {
                                "Choose & reorder shortcuts shown in your slide-over Menu"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                TextButton(
                    onClick = onReset,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("settings_menu_shortcuts_reset"),
                ) {
                    Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isBn) "রিসেট" else "Reset")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                feedPrefs.menuOrder.forEachIndexed { idx, shortcutId ->
                    SettingsOrderRow(
                        position = idx,
                        totalCount = feedPrefs.menuOrder.size,
                        title = shortcutId.localizedLabel(isBn),
                        isVisible = shortcutId !in feedPrefs.menuHidden,
                        canHide = canHide,
                        useBnDigits = useBnDigits,
                        isBn = isBn,
                        testTagPrefix = "menu_pref_${shortcutId.name.lowercase()}",
                        onMoveUp = { onMoveShortcut(shortcutId, -1) },
                        onMoveDown = { onMoveShortcut(shortcutId, +1) },
                        onToggleVisible = { onToggleShortcut(shortcutId) },
                    )
                }
            }
        }
    }
}

