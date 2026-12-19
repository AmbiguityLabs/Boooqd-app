package com.example.openshelf.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CreatorBadgeSpec
import com.example.openshelf.ui.components.CreatorBadgeTone
import com.example.openshelf.ui.components.CreatorHeroCard
import com.example.openshelf.ui.components.CreatorProfileSkeleton
import com.example.openshelf.ui.components.CreatorStatSpec
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    profile: UserProfile?,
    books: List<Book>,
    isLoading: Boolean,
    bookmarkedIds: Set<String>,
    lang: AppLang,
    useBnDigits: Boolean,
    onSelectBook: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onBack: () -> Unit,
    publicCollections: List<BookCollection> = emptyList(),
    followerCount: Int = profile?.followerCount ?: 0,
    isFollowing: Boolean = profile?.iFollow ?: false,
    currentUserId: String? = null,
    onToggleFollow: () -> Unit = {},
    onSelectCollection: (BookCollection) -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isBn = lang == AppLang.BN

    val shareProfileAction: (() -> Unit)? = profile?.let { p ->
        {
            val slug = p.username?.takeIf { it.isNotBlank() } ?: p.id
            val shareUrl = "${OpenShelfConfig.WEB_BASE_URL}/u/$slug"
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "${p.displayName} — boooqd")
                putExtra(Intent.EXTRA_TEXT, "${p.displayName} on boooqd\n$shareUrl")
            }
            context.startActivity(Intent.createChooser(sendIntent, null))
        }
    }

    BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        val glass = LocalBoooqdGlass.current
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = profile?.displayName ?: if (isBn) "কন্ট্রিবিউটর প্রোফাইল" else "Contributor Profile",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("public_profile_back")) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    },
                    actions = {
                        if (shareProfileAction != null) {
                            IconButton(
                                onClick = shareProfileAction,
                                modifier = Modifier.testTag("public_profile_share"),
                            ) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = if (isBn) "শেয়ার করুন" else "Share profile",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = glass.barBg),
                )
            },
            containerColor = Color.Transparent,
        ) { innerPadding ->
        if (isLoading && profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
            ) {
                CreatorProfileSkeleton()
            }
            return@Scaffold
        }

        if (profile == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (isBn) "প্রোফাইল পাওয়া যায়নি" else "Contributor profile not found",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            return@Scaffold
        }

        val totalDownloads = remember(books) { books.sumOf { it.downloadCount } }
        val avgRating = remember(books) {
            val rated = books.filter { it.ratingAvg > 0.0 }
            if (rated.isEmpty()) 0.0 else rated.sumOf { it.ratingAvg } / rated.size
        }
        val rows = remember(books) { books.chunked(2) }
        val isOwnProfile = !currentUserId.isNullOrBlank() && currentUserId == profile.id
        val badges = remember(books.size, totalDownloads, avgRating, profile.isAdminOrMod, isBn) {
            listOf(
                CreatorBadgeSpec(
                    id = "pub_upload",
                    title = if (isBn) "পাণ্ডুলিপি দাতা" else "Open Contributor",
                    description = if (isBn) "পাবলিক বই শেয়ার করেছেন" else "Shared books with the community",
                    tone = CreatorBadgeTone.EMERALD,
                    unlocked = books.isNotEmpty(),
                    icon = Icons.Filled.CloudUpload,
                ),
                CreatorBadgeSpec(
                    id = "pub_impact",
                    title = if (isBn) "পাঠকপ্রিয়" else "Community Favorite",
                    description = if (isBn) "১০০+ ডাউনলোড অর্জন" else "Reached 100+ reader downloads",
                    tone = CreatorBadgeTone.AMBER,
                    unlocked = totalDownloads >= 100,
                    icon = Icons.Filled.AutoStories,
                ),
                CreatorBadgeSpec(
                    id = "pub_star",
                    title = if (isBn) "উচ্চ রেটিং" else "Top Rated Shelf",
                    description = if (isBn) "গড় রেটিং ৪.০+" else "Maintained 4.0+ average rating",
                    tone = CreatorBadgeTone.INDIGO,
                    unlocked = avgRating >= 4.0,
                    icon = Icons.Filled.Star,
                ),
                CreatorBadgeSpec(
                    id = "pub_curator",
                    title = if (isBn) "সংগ্রাহক" else "Archive Curator",
                    description = if (isBn) "৫+ বই প্রকাশ করেছেন" else "Published 5+ editions",
                    tone = CreatorBadgeTone.TEAL,
                    unlocked = books.size >= 5,
                    icon = Icons.Filled.WorkspacePremium,
                ),
                CreatorBadgeSpec(
                    id = "pub_mod",
                    title = if (isBn) "অ্যাডমিন / মডারেটর" else "Verified Guardian",
                    description = if (isBn) "ভেরিফাইড কমিউনিটি টিম" else "Verified community moderator",
                    tone = CreatorBadgeTone.CRIMSON,
                    unlocked = profile.isAdminOrMod,
                    icon = Icons.Filled.Shield,
                ),
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "public_creator_hero") {
                CreatorHeroCard(
                    displayName = profile.displayName,
                    avatarFallbackLetter = profile.displayName.take(1).uppercase(),
                    stats = listOf(
                        CreatorStatSpec(if (isBn) "বই" else "Books", Formatters.number(books.size, useBnDigits)),
                        CreatorStatSpec(if (isBn) "ডাউনলোড" else "Downloads", Formatters.number(totalDownloads, useBnDigits)),
                        CreatorStatSpec(if (isBn) "অনুসারী" else "Followers", Formatters.number(followerCount, useBnDigits)),
                        CreatorStatSpec(
                            if (isBn) "রেটিং" else "Rating",
                            if (avgRating > 0.0) Formatters.digits(String.format(Locale.US, "%.1f", avgRating), useBnDigits) else "—",
                        ),
                    ),
                    avatarUrl = profile.avatarUrl,
                    backdropCoverUrls = books.mapNotNull { it.coverUrl },
                    handleText = profile.username?.takeIf { it.isNotBlank() }?.let { "@$it" },
                    subtitle = if (profile.isAdminOrMod) (if (isBn) "ভেরিফাইড টিম" else "Verified Team") else (if (isBn) "কন্ট্রিবিউটর" else "Contributor"),
                    bio = profile.bio,
                    verified = profile.isAdminOrMod,
                    onShare = shareProfileAction,
                    badges = badges,
                    badgesTitle = if (isBn) "ব্যাজ ও সম্মাননা" else "Badges",
                    showAllBadgesLabel = { cnt -> if (isBn) "সব ($cnt)" else "All ($cnt)" },
                    hideBadgesLabel = if (isBn) "সংক্ষিপ্ত" else "Hide",
                    footerSlot = if (!isOwnProfile) {
                        {
                            if (isFollowing) {
                                OutlinedButton(
                                    onClick = onToggleFollow,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("public_profile_follow_button"),
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) "অনুসরণ করছেন" else "Following",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            } else {
                                Button(
                                    onClick = onToggleFollow,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("public_profile_follow_button"),
                                ) {
                                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) "অনুসরণ করুন" else "Follow",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    } else {
                        null
                    },
                )
            }

            if (publicCollections.isNotEmpty()) {
                item(key = "public_booklists_header") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isBn) "পাবলিক বুকলিস্ট" else "Public Booklists",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                item(key = "public_booklists_row") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(publicCollections, key = { idx, col -> "pub_col_${idx}_${col.id}" }) { _, col ->
                            CollectionCardItem(
                                collection = col,
                                lang = lang,
                                useBnDigits = useBnDigits,
                                onClick = { onSelectCollection(col) },
                                modifier = Modifier.width(236.dp),
                            )
                        }
                    }
                }
            }

            item(key = "shared_header") {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.MenuBook, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (isBn) "শেয়ার করা বইসমূহ" else "Shared Books",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            if (rows.isEmpty()) {
                item(key = "shared_empty") {
                    Text(
                        text = if (isBn) "এখনো কোনো পাবলিক বই শেয়ার করা হয়নি।" else "No public books uploaded yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                    )
                }
            } else {
                itemsIndexed(rows, key = { idx, pair -> "pubrow_${idx}_${pair.first().id}" }) { _, pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BookCardItem(
                            book = pair[0],
                            isBookmarked = bookmarkedIds.contains(pair[0].id),
                            useBnDigits = useBnDigits,
                            onClick = { onSelectBook(pair[0]) },
                            onBookmarkClick = { onToggleBookmark(pair[0]) },
                            modifier = Modifier.weight(1f),
                        )
                        if (pair.size > 1) {
                            BookCardItem(
                                book = pair[1],
                                isBookmarked = bookmarkedIds.contains(pair[1].id),
                                useBnDigits = useBnDigits,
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
