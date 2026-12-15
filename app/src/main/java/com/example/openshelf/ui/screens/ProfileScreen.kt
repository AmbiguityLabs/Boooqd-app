package com.example.openshelf.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OfflinePin
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.rust.NativeRustPdfBridge
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.QuotaBucket
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.components.CreatorBadgeSpec
import com.example.openshelf.ui.components.CreatorBadgeTone
import com.example.openshelf.ui.components.CreatorHeroCard
import com.example.openshelf.ui.components.CreatorMenuSpec
import com.example.openshelf.ui.components.CreatorStatSpec
import com.example.openshelf.ui.components.CreatorTabSpec
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    state: OpenShelfUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMoodModal: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenLegal: (LegalDocKind) -> Unit,
    onToggleBookVisibility: (String, Boolean) -> Unit,
    onDeleteOwnBook: (String) -> Unit,
    onSelectBook: (Book) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenUpload: () -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onClearPdfCache: () -> Unit,
) {
    val context = LocalContext.current
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current
    val session = state.prefs.session
    val profile = state.userProfile
    val unreadCount = state.notifications.count { !it.isRead }

    var activeTabId by remember { mutableStateOf("overview") }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var deleteCandidateBook by remember { mutableStateOf<Book?>(null) }

    val channelTabs = remember(isBn, state.myUploads.size, state.localCollections.size, session) {
        if (session == null) {
            listOf(
                CreatorTabSpec("overview", if (isBn) "সংক্ষিপ্ত" else "Overview", Icons.Outlined.Person),
                CreatorTabSpec("settings", if (isBn) "সেটিংস" else "Settings", Icons.Outlined.Tune),
                CreatorTabSpec("about", if (isBn) "তথ্য" else "About", Icons.Outlined.Info),
            )
        } else {
            listOf(
                CreatorTabSpec("overview", if (isBn) "সংক্ষিপ্ত" else "Overview", Icons.Outlined.Person),
                CreatorTabSpec("books", if (isBn) "বই" else "Books", Icons.Outlined.MenuBook, state.myUploads.size),
                CreatorTabSpec("playlists", if (isBn) "বুকলিস্ট" else "Playlists", Icons.Outlined.CollectionsBookmark, state.localCollections.size),
                CreatorTabSpec("about", if (isBn) "তথ্য" else "About", Icons.Outlined.Info),
                CreatorTabSpec("settings", if (isBn) "সেটিংস" else "Settings", Icons.Outlined.Tune),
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

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (session == null) {
            // Guest Channel Header + Tab Capsule (`ProfileScreen.tsx`)
            item(key = "guest_tabs") {
                Surface(
                    shape = CircleShape,
                    color = glass.barBg,
                    border = BorderStroke(1.dp, glass.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        channelTabs.forEach { tab ->
                            val active = activeTabId == tab.id
                            Surface(
                                onClick = { activeTabId = tab.id },
                                shape = CircleShape,
                                color = if (active) glass.lensBg else Color.Transparent,
                                border = if (active) BorderStroke(1.dp, glass.lensBorder) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("creator_tab_${tab.id}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    tab.icon?.let { ic ->
                                        Icon(
                                            ic,
                                            contentDescription = null,
                                            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (activeTabId == "overview") {
                item(key = "guest_hero") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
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
                                            Icons.Filled.Person,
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
                                            "PDFGate রিডার, আপলোড, রিভিউ ও বুকমার্ক সিঙ্ক করতে Google দিয়ে সাইন ইন করুন।"
                                        } else {
                                            "Sign in with Google for PDFGate reading tickets, uploads, reviews & cloud sync."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                Icon(Icons.AutoMirrored.Outlined.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isBn) "Google দিয়ে সাইন ইন করুন" else "Continue with Google")
                            }
                        }
                    }
                }
            }
        } else {
            // Signed-In Exact CreatorHeroCard (`CreatorHeroCard.tsx`)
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
                        CreatorStatSpec(if (isBn) "অফলাইন" else "Cached", Formatters.number(state.cachedPdfCount, bnDigits)),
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
                            label = if (isBn) "পাবলিক চ্যানেল দেখুন" else "View Public Channel",
                            onClick = {
                                onOpenPublicProfile(profile?.username?.takeIf { it.isNotBlank() } ?: session.userId)
                            },
                        ),
                        CreatorMenuSpec(
                            label = if (isBn) "সাইন আউট" else "Sign Out",
                            onClick = onSignOut,
                            isDanger = true,
                        ),
                    ),
                    primaryActionLabel = if (isBn) "প্রোফাইল এডিট" else "Edit Profile",
                    primaryActionIcon = Icons.Outlined.Edit,
                    onPrimaryAction = { showEditProfileDialog = true },
                    sideActionIcon = if (unreadCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                    sideActionBadgeCount = unreadCount,
                    onSideAction = onOpenNotifications,
                    secondaryLeftLabel = if (isBn) "বই আপলোড" else "Upload Book",
                    secondaryLeftIcon = Icons.Outlined.CloudUpload,
                    onSecondaryLeftAction = onOpenUpload,
                    secondaryRightLabel = if (isAdminOrMod) {
                        if (isBn) "অ্যাডমিন প্যানেল" else "Admin Panel"
                    } else {
                        if (isBn) "আমার লাইব্রেরি" else "My Library"
                    },
                    secondaryRightIcon = if (isAdminOrMod) Icons.Outlined.AdminPanelSettings else Icons.Outlined.LibraryBooks,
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
                                        text = if (isBn) "দৈনিক PDFGate কোটা" else "Daily PDFGate Quotas",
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

                // Mood Check-In Quick Banner
                item(key = "mood_card") {
                    Surface(
                        onClick = onOpenMoodModal,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_mood_checkin_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Mood, contentDescription = null, modifier = Modifier.size(22.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "আজ আপনার মুড কেমন?" else "Mood Check-In",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (isBn) "মুড অনুযায়ী পড়ার রঙ ও আবহ সাজান" else "Match reading colors & atmosphere to how you feel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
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
                                state.bookmarks.take(3).forEach { bk ->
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
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(34.dp))
                                Text(
                                    text = if (isBn) "এখনো কোনো বই আপলোড করেননি" else "No uploaded books yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Button(onClick = onOpenUpload, shape = CircleShape) {
                                    Text(if (isBn) "প্রথম বই আপলোড করুন" else "Upload Your First Book")
                                }
                            }
                        }
                    }
                } else {
                    items(state.myUploads, key = { "prof_up_${it.id}" }) { book ->
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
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
                                    Icon(
                                        imageVector = if (book.isPrivate) Icons.Filled.Lock else Icons.Outlined.Public,
                                        contentDescription = if (isBn) "প্রাইভেসি পরিবর্তন" else "Toggle privacy",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { deleteCandidateBook = book },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = if (isBn) "মুছুন" else "Delete upload",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            "playlists" -> {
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
                                )
                                Button(onClick = onOpenLibrary, shape = CircleShape) {
                                    Text(if (isBn) "লাইব্রেরিতে তালিকা তৈরি করুন" else "Create in Library")
                                }
                            }
                        }
                    }
                } else {
                    items(state.localCollections, key = { "prof_col_${it.id}" }) { col ->
                        CollectionCardItem(
                            collection = col,
                            lang = lang,
                            useBnDigits = bnDigits,
                            onClick = { onSelectCollection(col) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            "about" -> {
                item(key = "about_legal") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (isBn) "boooqd সম্পর্কে" else "About boooqd",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) {
                                    "boooqd (boooqd.com) • নেটিভ Google সাইন-ইন, PDFGate রিডার ও Rust কোর সংযুক্ত অ্যান্ড্রয়েড সংস্করণ।"
                                } else {
                                    "boooqd (boooqd.com) • Native Android edition with Google Sign-In, PDFGate reader & Rust cores."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Text(
                                text = "Catalog Engine: ${BoooqdNativeCore.engineLabel()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "PDF Compression Engine: ${NativeRustPdfBridge.engineVersionLabel()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                item(key = "legal_docs") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Outlined.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isBn) "নীতিমালা ও আইনি তথ্য" else "Legal & Policies",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onOpenLegal(LegalDocKind.PRIVACY) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isBn) "গোপনীয়তা" else "Privacy", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenLegal(LegalDocKind.DMCA) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("DMCA", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onOpenLegal(LegalDocKind.TERMS) },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(if (isBn) "শর্তাবলি" else "Terms", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Settings Sub-Tab: Theme, Palettes, Tone, Language, Bengali Numerals, Cache, Sign Out
                item(key = "appearance") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (isBn) "থিম ও ডিজাইন" else "Appearance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedButton(
                                    onClick = onOpenMoodModal,
                                    modifier = Modifier.testTag("profile_mood_checkin_button"),
                                ) {
                                    Icon(Icons.Outlined.Mood, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "মুড চেক-ইন" else "Mood Check-In", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppThemeSetting.entries.forEach { mode ->
                                    val label = when (mode) {
                                        AppThemeSetting.SYSTEM -> if (isBn) "সিস্টেম" else "System"
                                        AppThemeSetting.LIGHT -> if (isBn) "লাইট" else "OLED White"
                                        AppThemeSetting.DARK -> if (isBn) "ডার্ক" else "OLED Black"
                                    }
                                    FilterChip(
                                        selected = state.prefs.themeSetting == mode,
                                        onClick = { onSelectTheme(mode) },
                                        label = { Text(label) },
                                    )
                                }
                            }

                            Text(
                                text = if (isBn) "ব্র্যান্ড কালার প্যালেট" else "Brand Palette",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val swatches = listOf(
                                    BrandPalette.EVERGREEN to Color(0xFF0F5E54),
                                    BrandPalette.COBALT to Color(0xFF0369A1),
                                    BrandPalette.INDIGO to Color(0xFF364FC7),
                                    BrandPalette.PLUM to Color(0xFF6D28D9),
                                    BrandPalette.CRIMSON to Color(0xFF9F1239),
                                    BrandPalette.AMBER to Color(0xFFB45309),
                                    BrandPalette.ROSE to Color(0xFFBE185D),
                                    BrandPalette.EMERALD to Color(0xFF15803D),
                                )
                                swatches.forEach { (pal, swatchColor) ->
                                    val selected = state.prefs.palette == pal
                                    Surface(
                                        shape = CircleShape,
                                        border = BorderStroke(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onSelectPalette(pal) }
                                            .testTag("settings_palette_${pal.name.lowercase()}"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor),
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (isBn) "পটভূমির আভা (Atmosphere)" else "Surface Atmosphere",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ColorTone.entries.forEach { tone ->
                                    val label = when (tone) {
                                        ColorTone.NEUTRAL -> if (isBn) "পিওর OLED" else "Pure OLED"
                                        ColorTone.TINTED -> if (isBn) "হালকা আভা" else "Tinted"
                                        ColorTone.VIVID -> if (isBn) "উজ্জ্বল আভা" else "Vivid"
                                    }
                                    FilterChip(
                                        selected = state.prefs.colorTone == tone,
                                        onClick = { onSelectColorTone(tone) },
                                        label = { Text(label) },
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "language") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (isBn) "ভাষা ও সংখ্যা" else "Language & Numerals",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) {
                                    "ডিফল্ট হিসেবে ইংরেজি এবং সিস্টেম ভাষা অনুসরণ করে; বাংলা দ্বিতীয় ভাষা হিসেবে যুক্ত।"
                                } else {
                                    "Follows your system language (defaults to English, with Bengali as secondary)."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = state.prefs.langSetting == AppLangSetting.SYSTEM,
                                    onClick = { onSelectLangSetting(AppLangSetting.SYSTEM) },
                                    label = { Text(if (isBn) "সিস্টেম" else "System") },
                                    modifier = Modifier.testTag("settings_lang_system"),
                                )
                                FilterChip(
                                    selected = state.prefs.langSetting == AppLangSetting.EN,
                                    onClick = { onSelectLangSetting(AppLangSetting.EN) },
                                    label = { Text("English") },
                                    modifier = Modifier.testTag("settings_lang_en"),
                                )
                                FilterChip(
                                    selected = state.prefs.langSetting == AppLangSetting.BN,
                                    onClick = { onSelectLangSetting(AppLangSetting.BN) },
                                    label = { Text("বাংলা") },
                                    modifier = Modifier.testTag("settings_lang_bn"),
                                )
                            }
                            if (lang == AppLang.BN) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "বাংলা সংখ্যা ব্যবহার করুন (১২৩)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = state.prefs.bengaliDigits,
                                        onCheckedChange = onToggleBengaliDigits,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "offline_cache") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(18.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBn) "অফলাইন পিডিএফ ক্যাশ" else "Offline PDF Cache",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                val sizeText = Formatters.fileSize(state.cachedPdfBytes, bnDigits).ifEmpty {
                                    Formatters.digits("0 KB", bnDigits)
                                }
                                Text(
                                    text = if (isBn) {
                                        "${Formatters.number(state.cachedPdfCount, bnDigits)} টি ফাইল • $sizeText"
                                    } else {
                                        "${state.cachedPdfCount} cached PDFs • $sizeText"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(
                                onClick = onClearPdfCache,
                                enabled = state.cachedPdfCount > 0,
                                modifier = Modifier.testTag("profile_clear_cache_button"),
                            ) {
                                Icon(Icons.Outlined.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "পরিষ্কার" else "Clear")
                            }
                        }
                    }
                }

                if (session != null) {
                    item(key = "sign_out_btn") {
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signout_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "সাইন আউট" else "Sign Out")
                        }
                    }
                }
            }
        }
    }

    if (showEditProfileDialog && session != null) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: session.displayName) }
        var usernameInput by remember { mutableStateOf(profile?.username.orEmpty()) }
        var bioInput by remember { mutableStateOf(profile?.bio.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "প্রোফাইল সম্পাদনা" else "Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text(if (isBn) "নাম" else "Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { usernameInput = it.filter { c -> c.isLetterOrDigit() || c == '_' || c == '-' } },
                        label = { Text(if (isBn) "ইউজারনেম" else "Username") },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text(if (isBn) "পরিচিতি (Bio)" else "Bio") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, usernameInput.ifBlank { null }, bioInput)
                        showEditProfileDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfileDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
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
        LinearProgressIndicator(
            progress = { frac },
            strokeCap = StrokeCap.Round,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
        )
    }
}
