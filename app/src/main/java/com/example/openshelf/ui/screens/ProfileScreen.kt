package com.example.openshelf.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.CollectionsBookmark
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.QuotaBucket
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.BorderBeam
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CreatorBadgeSpec
import com.example.openshelf.ui.components.CreatorBadgeTone
import com.example.openshelf.ui.components.CreatorHeroCard
import com.example.openshelf.ui.components.CreatorMenuSpec
import com.example.openshelf.ui.components.CreatorStatSpec
import com.example.openshelf.ui.components.CreatorTabSpec
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.theme.boooqdTextFieldColors
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@Composable
fun ProfileScreen(
    state: OpenShelfUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenAuthorMiniApp: (String) -> Unit,
    onSaveShowcasePrefs: (String, AuthorShowcasePrefs) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdmin: () -> Unit,
    onToggleBookVisibility: (String, Boolean) -> Unit,
    onDeleteOwnBook: (String) -> Unit,
    onSelectBook: (Book) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenUpload: () -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
) {
    val context = LocalContext.current
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val session = state.prefs.session
    val profile = state.userProfile
    val unreadCount = state.notifications.count { !it.isRead }

    var activeTabId by remember { mutableStateOf("overview") }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showMiniAppCustomizer by remember { mutableStateOf(false) }
    var deleteCandidateBook by remember { mutableStateOf<Book?>(null) }

    val channelTabs = remember(isBn, state.myUploads.size, state.localCollections.size, session) {
        if (session == null) {
            listOf(
                CreatorTabSpec("overview", if (isBn) "সংক্ষিপ্ত" else "Overview", Icons.Rounded.Person),
            )
        } else {
            listOf(
                CreatorTabSpec("overview", if (isBn) "সংক্ষিপ্ত" else "Overview", Icons.Rounded.Person),
                CreatorTabSpec("books", if (isBn) "বই" else "Books", Icons.Rounded.MenuBook, state.myUploads.size),
                CreatorTabSpec("playlists", if (isBn) "বুকলিস্ট" else "Booklists", Icons.Rounded.CollectionsBookmark, state.localCollections.size),
            )
        }
    }

    val earnedBadges = remember(
        state.bookmarks.size,
        state.readingProgress.size,
        state.myUploads.size,
        state.cachedPdfCount,
        state.localCollections.size,
        profile?.isAdminOrMod,
        isBn,
    ) {
        listOf(
            CreatorBadgeSpec(
                id = "first_bookmark",
                title = if (isBn) "বই সংগ্রাহক" else "Shelf Curator",
                description = if (isBn) "১+ বই বুকমার্ক করেছেন" else "Saved 1+ bookmarked edition",
                tone = CreatorBadgeTone.INDIGO,
                unlocked = state.bookmarks.isNotEmpty(),
                icon = Icons.Filled.Bookmark,
            ),
            CreatorBadgeSpec(
                id = "active_reader",
                title = if (isBn) "নিয়মিত পাঠক" else "Active Reader",
                description = if (isBn) "পড়ার অগ্রগতি শুরু করেছেন" else "Tracked reading progress on boooqd",
                tone = CreatorBadgeTone.TEAL,
                unlocked = state.readingProgress.isNotEmpty(),
                icon = Icons.Filled.AutoStories,
            ),
            CreatorBadgeSpec(
                id = "contributor",
                title = if (isBn) "পাণ্ডুলিপি দাতা" else "Open Contributor",
                description = if (isBn) "কমিউনিটি লাইব্রেরিতে বই জমা দিয়েছেন" else "Contributed 1+ book to the archive",
                tone = CreatorBadgeTone.AMBER,
                unlocked = state.myUploads.isNotEmpty(),
                icon = Icons.Filled.CloudUpload,
            ),
            CreatorBadgeSpec(
                id = "offline_archivist",
                title = if (isBn) "অফলাইন আর্কাইভ" else "Offline Archivist",
                description = if (isBn) "অফলাইন পিডিএফ ক্যাশ সংরক্ষিত" else "Cached PDFs ready for offline reading",
                tone = CreatorBadgeTone.EMERALD,
                unlocked = state.cachedPdfCount > 0,
                icon = Icons.Filled.OfflinePin,
            ),
            CreatorBadgeSpec(
                id = "curator_lists",
                title = if (isBn) "তালিকা নির্মাতা" else "Booklist Architect",
                description = if (isBn) "নিজস্ব বুকলিস্ট তৈরি করেছেন" else "Created custom personal booklists",
                tone = CreatorBadgeTone.CRIMSON,
                unlocked = state.localCollections.isNotEmpty(),
                icon = Icons.Filled.WorkspacePremium,
            ),
            CreatorBadgeSpec(
                id = "guardian",
                title = if (isBn) "মডারেটর" else "Archive Guardian",
                description = if (isBn) "কমিউনিটি মডারেশন ভূমিকা" else "Verified moderator / admin role",
                tone = CreatorBadgeTone.INDIGO,
                unlocked = profile?.isAdminOrMod == true,
                icon = Icons.Filled.Shield,
            ),
        )
    }

    val profileListState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (profileListState.firstVisibleItemIndex > 0) 1f
            else (profileListState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction, isBn) {
        scrollCollapse?.reportScroll(
            OpenShelfTab.PROFILE,
            if (isBn) "প্রোফাইল" else "Profile",
            collapseFraction,
        )
    }

    LazyColumn(
        state = profileListState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = boooqdBottomNavClearance(108.dp)),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (session == null) {
            item(key = "guest_hero") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        BorderBeam(
                            size = 64.dp,
                            durationMillis = 6800,
                            colorFrom = MaterialTheme.colorScheme.primary,
                            colorTo = MaterialTheme.colorScheme.tertiary,
                            borderWidth = 1.dp,
                            cornerRadius = 22.dp,
                            modifier = Modifier.matchParentSize(),
                        )
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(58.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "অতিথি পাঠক" else "Guest Reader",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (isBn) {
                                        "আপনার ব্যক্তিগত প্রোফাইল, আপলোড ও কাস্টম শেলফ সিঙ্ক করতে সাইন ইন করুন।"
                                    } else {
                                        "Sign in with email or Google to unlock your author showcase, uploads & cloud sync."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("profile_guest_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = if (isBn) "সেটিংস" else "Settings",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Button(
                            onClick = onOpenAuth,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signin_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "সাইন ইন করুন" else "Sign In")
                        }
                    }
                    }
                }
            }
        } else {
            item(key = "creator_hero") {
                val displayName = profile?.displayName ?: session.displayName
                val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                val backdropCovers = remember(state.myUploads, state.bookmarks) {
                    (state.myUploads + state.bookmarks).mapNotNull { it.coverUrl }.distinct().take(4)
                }
                val isAdminOrMod = profile?.isAdminOrMod == true

                CreatorHeroCard(
                    displayName = displayName,
                    avatarFallbackLetter = displayName.take(1).uppercase(),
                    stats = listOf(
                        CreatorStatSpec(if (isBn) "পড়ছেন" else "Reading", Formatters.number(state.readingProgress.size, bnDigits)),
                        CreatorStatSpec(if (isBn) "বুকমার্ক" else "Saved", Formatters.number(state.bookmarks.size, bnDigits)),
                        CreatorStatSpec(if (isBn) "আপলোড" else "Uploads", Formatters.number(state.myUploads.size, bnDigits)),
                        CreatorStatSpec(if (isBn) "বুকলিস্ট" else "Lists", Formatters.number(state.localCollections.size, bnDigits)),
                    ),
                    tabs = channelTabs,
                    activeTabId = activeTabId,
                    onSelectTab = { activeTabId = it },
                    avatarUrl = profile?.avatarUrl,
                    backdropCoverUrls = backdropCovers,
                    subtitle = session.email,
                    handleText = handle,
                    bio = profile?.bio,
                    verified = isAdminOrMod,
                    onEditAvatar = { showEditProfileDialog = true },
                    onShare = {
                        val slug = profile?.username?.takeIf { it.isNotBlank() } ?: session.userId
                        val shareUrl = "${OpenShelfConfig.WEB_BASE_URL}/u/$slug"
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "$displayName — boooqd")
                            putExtra(Intent.EXTRA_TEXT, "$displayName on boooqd\n$shareUrl")
                        }
                        context.startActivity(Intent.createChooser(sendIntent, null))
                    },
                    menuOptions = listOf(
                        CreatorMenuSpec(
                            label = if (isBn) "মিনি-অ্যাপ প্রিভিউ" else "Preview Mini-App",
                            onClick = { onOpenAuthorMiniApp(displayName) },
                        ),
                        CreatorMenuSpec(
                            label = if (isBn) "পাবলিক চ্যানেল" else "Public Channel",
                            onClick = {
                                onOpenPublicProfile(profile?.username?.takeIf { it.isNotBlank() } ?: session.userId)
                            },
                        ),
                        CreatorMenuSpec(
                            label = if (isBn) "সেটিংস" else "Settings",
                            onClick = onOpenSettings,
                        ),
                        CreatorMenuSpec(
                            label = if (isBn) "সাইন আউট" else "Sign Out",
                            onClick = onSignOut,
                            isDanger = true,
                        ),
                    ),
                    primaryActionLabel = if (isBn) "প্রোফাইল এডিট" else "Edit Profile",
                    primaryActionIcon = Icons.Rounded.Edit,
                    onPrimaryAction = { showEditProfileDialog = true },
                    sideActionIcon = if (unreadCount > 0) Icons.Filled.Notifications else Icons.Rounded.Notifications,
                    sideActionBadgeCount = unreadCount,
                    onSideAction = onOpenNotifications,
                    secondaryLeftLabel = if (isBn) "বই আপলোড" else "Upload Book",
                    secondaryLeftIcon = Icons.Rounded.CloudUpload,
                    onSecondaryLeftAction = onOpenUpload,
                    secondaryRightLabel = if (isAdminOrMod) {
                        if (isBn) "অ্যাডমিন প্যানেল" else "Admin Panel"
                    } else {
                        if (isBn) "আমার লাইব্রেরি" else "My Library"
                    },
                    secondaryRightIcon = if (isAdminOrMod) Icons.Rounded.AdminPanelSettings else Icons.Rounded.LibraryBooks,
                    onSecondaryRightAction = if (isAdminOrMod) onOpenAdmin else onOpenLibrary,
                    badges = earnedBadges,
                    badgesTitle = if (isBn) "অর্জন ও ব্যাজ" else "Badges & Milestones",
                    showAllBadgesLabel = { count -> if (isBn) "সব ($count)" else "All ($count)" },
                    hideBadgesLabel = if (isBn) "সংক্ষিপ্ত" else "Hide",
                )
            }
        }

        // Sub-Tab Content
        when (activeTabId) {
            "overview" -> {
                if (session != null) {
                    val displayName = profile?.displayName ?: session.displayName
                    item(key = "miniapp_customizer_card") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(40.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.DashboardCustomize,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isBn) "আপনার প্রোফাইল মিনি-অ্যাপ" else "Author Profile Mini-App",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "বই, বুকলিস্ট ও সেরা ১০ তালিকা নিজের মতো সাজিয়ে নিন"
                                            } else {
                                                "Reorder Books, Booklists & curate up to 10 showcase picks"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        onClick = { showMiniAppCustomizer = true },
                                        shape = CircleShape,
                                        color = glass.orbBg,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("profile_customize_miniapp"),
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
                                                text = if (isBn) "সাজান" else "Customize",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Button(
                                        onClick = { onOpenAuthorMiniApp(displayName) },
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp)
                                            .testTag("profile_preview_miniapp"),
                                    ) {
                                        Text(
                                            text = if (isBn) "মিনি-অ্যাপ দেখুন" else "Open Showcase",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (session != null && state.userQuota != null) {
                    val q = state.userQuota
                    item(key = "quotas") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isBn) "দৈনিক ব্যবহারের সীমা" else "Daily Usage Limits",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    if (q.unlimited) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                        ) {
                                            Text(
                                                text = if (isBn) "আনলিমিটেড" else "Unlimited",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                }
                                if (!q.unlimited) {
                                    QuotaProgressRow(if (isBn) "পড়া / ভিউ" else "Views", q.views, bnDigits)
                                    QuotaProgressRow(if (isBn) "ডাউনলোড" else "Downloads", q.downloads, bnDigits)
                                    QuotaProgressRow(if (isBn) "আপলোড" else "Uploads", q.uploads, bnDigits)
                                }
                            }
                        }
                    }
                }

                if (state.bookmarks.isNotEmpty()) {
                    item(key = "overview_recent_saved") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isBn) "সংরক্ষিত বই" else "Saved Books",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    TextButton(onClick = onOpenLibrary) {
                                        Text(if (isBn) "লাইব্রেরি" else "Open Library")
                                    }
                                }
                                state.bookmarks.take(4).forEach { bk ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectBook(bk) }
                                            .padding(vertical = 4.dp),
                                    ) {
                                        BookCoverVisual(book = bk, modifier = Modifier.width(40.dp), cornerRadius = 5.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bk.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(bk.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            "books" -> {
                if (state.myUploads.isEmpty()) {
                    item(key = "uploads_empty") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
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
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (isBn) "এখনো কোনো বই আপলোড করেননি" else "No uploaded books yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Button(onClick = onOpenUpload, shape = CircleShape) {
                                    Text(if (isBn) "প্রথম বই আপলোড করুন" else "Upload Your First Book")
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(state.myUploads, key = { idx, b -> "prof_up_${idx}_${b.id}" }) { idx, book ->
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            enableBorderBeam = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdStaggeredEntrance(idx),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable { onSelectBook(book) }
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BookCoverVisual(book = book, modifier = Modifier.width(46.dp), cornerRadius = 6.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val statusLabel = when (book.status.lowercase()) {
                                        "approved" -> if (isBn) "অনুমোদিত" else "Approved"
                                        "rejected" -> if (isBn) "বাতিল" else "Rejected"
                                        else -> if (isBn) "অপেক্ষমান" else "Pending"
                                    }
                                    val visLabel = if (book.isPrivate) {
                                        if (isBn) "প্রাইভেট" else "Private"
                                    } else {
                                        if (isBn) "পাবলিক" else "Public"
                                    }
                                    Text(
                                        text = "$statusLabel · $visLabel",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBookVisibility(book.id, !book.isPrivate) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    BoooqdIconSwap(
                                        icon = if (book.isPrivate) Icons.Filled.Lock else Icons.Rounded.Public,
                                        contentDescription = if (isBn) "প্রাইভেসি পরিবর্তন" else "Toggle privacy",
                                        tint = MaterialTheme.colorScheme.primary,
                                        size = 20.dp,
                                    )
                                }
                                IconButton(
                                    onClick = { deleteCandidateBook = book },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isBn) "মুছুন" else "Delete upload",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                if (state.localCollections.isEmpty()) {
                    item(key = "playlists_empty") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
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
                                Text(
                                    text = if (isBn) "কোনো ব্যক্তিগত বুকলিস্ট তৈরি করা হয়নি।" else "No personal booklists created yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Button(onClick = onOpenLibrary, shape = CircleShape) {
                                    Text(if (isBn) "লাইব্রেরিতে তালিকা তৈরি করুন" else "Create in Library")
                                }
                            }
                        }
                    }
                } else {
                    itemsIndexed(state.localCollections, key = { idx, c -> "prof_col_${idx}_${c.id}" }) { idx, col ->
                        CollectionCardItem(
                            collection = col,
                            lang = lang,
                            useBnDigits = bnDigits,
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

    if (showEditProfileDialog && session != null) {
        val initialName = remember(profile?.displayName, session.displayName) {
            profile?.displayName ?: session.displayName
        }
        val initialUsername = remember(profile?.username) { profile?.username.orEmpty() }
        val initialBio = remember(profile?.bio) { profile?.bio.orEmpty() }
        var nameInput by remember { mutableStateOf(initialName) }
        var usernameInput by remember { mutableStateOf(initialUsername) }
        var bioInput by remember { mutableStateOf(initialBio) }
        var showUnsavedProfileWarning by remember { mutableStateOf(false) }

        val hasUnsavedProfileEdits = nameInput.trim() != initialName.trim() ||
            usernameInput.trim() != initialUsername.trim() ||
            bioInput.trim() != initialBio.trim()

        fun attemptCloseEdit() {
            if (hasUnsavedProfileEdits) {
                showUnsavedProfileWarning = true
            } else {
                showEditProfileDialog = false
            }
        }

        AlertDialog(
            onDismissRequest = ::attemptCloseEdit,
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isBn) "নাম" else "Display Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' } },
                        label = { Text(if (isBn) "ইউজারনেম" else "Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text(if (isBn) "পরিচিতি (Bio)" else "Bio") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, usernameInput.ifBlank { null }, bioInput)
                        celebration?.fireConfetti()
                        showEditProfileDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = ::attemptCloseEdit) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )

        if (showUnsavedProfileWarning) {
            com.example.openshelf.ui.components.UnsavedChangesDialog(
                warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.PROFILE_EDIT,
                lang = lang,
                onKeepEditing = { showUnsavedProfileWarning = false },
                onDiscard = {
                    showUnsavedProfileWarning = false
                    showEditProfileDialog = false
                },
                onSaveAndLeave = if (nameInput.trim().length >= 2) {
                    {
                        showUnsavedProfileWarning = false
                        onUpdateProfile(nameInput, usernameInput.ifBlank { null }, bioInput)
                        celebration?.fireConfetti()
                        showEditProfileDialog = false
                    }
                } else {
                    null
                },
            )
        }
    }

    if (showMiniAppCustomizer && session != null) {
        val displayName = profile?.displayName ?: session.displayName
        val showcaseKey = "author_${displayName.trim().lowercase()}"
        val currentPrefs = state.showcasePrefsMap[showcaseKey] ?: AuthorShowcasePrefs()
        val candidateBooks = (state.myUploads + state.bookmarks + state.history + state.allCachedBooks)
            .distinctBy { it.id }
            .take(40)
        AuthorMiniAppCustomizerDialog(
            authorName = displayName,
            availableBooks = candidateBooks,
            initialPrefs = currentPrefs,
            lang = lang,
            onSave = { prefs ->
                onSaveShowcasePrefs(showcaseKey, prefs)
                showMiniAppCustomizer = false
            },
            onDismiss = { showMiniAppCustomizer = false },
        )
    }

    deleteCandidateBook?.let { book ->
        AlertDialog(
            onDismissRequest = { deleteCandidateBook = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "আপলোড মুছে ফেলবেন?" else "Delete Upload Permanently?") },
            text = { Text(book.title) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteOwnBook(book.id)
                        deleteCandidateBook = null
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "মুছে ফেলুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateBook = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun QuotaProgressRow(label: String, bucket: QuotaBucket, bnDigits: Boolean) {
    val limit = bucket.limit.coerceAtLeast(1)
    val frac = (bucket.used.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = Formatters.digits("${bucket.used} / ${bucket.limit}", bnDigits),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        com.example.openshelf.ui.components.M3ExpressiveLinearProgress(
            progress = { frac },
            wavy = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
