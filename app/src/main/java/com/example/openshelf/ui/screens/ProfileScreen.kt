package com.example.openshelf.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.Book
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.QuotaBucket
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
    onSelectLang: (AppLang) -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
    onClearPdfCache: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val session = state.prefs.session
    val profile = state.userProfile
    val unreadCount = state.notifications.count { !it.isRead }

    var showEditProfileDialog by remember { mutableStateOf(false) }
    var deleteCandidateBook by remember { mutableStateOf<Book?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Account Card
        item(key = "account") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(54.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: session?.displayName ?: if (isBn) "অতিথি পাঠক" else "Guest Reader",
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val subtitle = when {
                                !profile?.username.isNullOrBlank() -> "@${profile!!.username} • ${session?.email.orEmpty()}"
                                session != null -> session.email
                                isBn -> "PDFGate রিডার, আপলোড, রিভিউ ও ভোট সিঙ্ক করতে সাইন ইন করুন"
                                else -> "Sign in for PDFGate tickets, uploads, reviews & sync"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (session != null) {
                            IconButton(
                                onClick = { showEditProfileDialog = true },
                                modifier = Modifier.testTag("profile_edit_button"),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = if (isBn) "প্রোফাইল এডিট" else "Edit profile")
                            }
                        }
                    }

                    if (!profile?.bio.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = profile!!.bio!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    if (session == null) {
                        Button(
                            onClick = onOpenAuth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signin_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "Google দিয়ে সাইন ইন করুন" else "Continue with Google")
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenPublicProfile(profile?.username?.takeIf { it.isNotBlank() } ?: session.userId) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isBn) "পাবলিক পেজ" else "Public Page", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (unreadCount > 0) {
                                        if (isBn) "নোটিশ (${Formatters.number(unreadCount, bnDigits)})" else "Inbox ($unreadCount)"
                                    } else {
                                        if (isBn) "নোটিফিকেশন" else "Inbox"
                                    },
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        if (profile?.isAdminOrMod == true) {
                            Button(
                                onClick = onOpenAdmin,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("profile_admin_button"),
                            ) {
                                Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isBn) "অ্যাডমিন মডারেশন প্যানেল" else "Admin Moderation Dashboard")
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("profile_signout_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBn) "সাইন আউট" else "Sign Out")
                        }
                    }
                }
            }
        }

        // Personal Shelf Summary
        item(key = "summary") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileStatCard(
                    title = if (isBn) "বুকমার্ক" else "Bookmarks",
                    value = Formatters.number(state.bookmarks.size, bnDigits),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    title = if (isBn) "পড়ছেন" else "Reading",
                    value = Formatters.number(state.readingProgress.size, bnDigits),
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    title = if (isBn) "নোটস" else "Notes",
                    value = Formatters.number(state.pageNotes.size, bnDigits),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Daily Quotas Card (from PDFGate `/me/quota`)
        if (session != null && state.userQuota != null) {
            val q = state.userQuota
            item(key = "quotas") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                                fontWeight = FontWeight.SemiBold,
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

        // My Uploads Management
        if (session != null && state.myUploads.isNotEmpty()) {
            item(key = "my_uploads") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = if (isBn) "আমার আপলোডসমূহ (${Formatters.number(state.myUploads.size, bnDigits)})" else "My Uploads (${state.myUploads.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        state.myUploads.forEach { book ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clickable { onSelectBook(book) }
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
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
                                            text = "$statusLabel • $visLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleBookVisibility(book.id, !book.isPrivate) },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (book.isPrivate) Icons.Rounded.Lock else Icons.Rounded.Public,
                                            contentDescription = if (isBn) "প্রাইভেসি পরিবর্তন" else "Toggle privacy",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteCandidateBook = book },
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = if (isBn) "মুছুন" else "Delete upload",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme, Mood Check-In & Palette Settings
        item(key = "appearance") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        )
                        OutlinedButton(
                            onClick = onOpenMoodModal,
                            modifier = Modifier.testTag("profile_mood_checkin_button"),
                        ) {
                            Icon(Icons.Rounded.Mood, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectPalette(pal) },
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor),
                                )
                            }
                        }
                    }

                    Text(
                        text = if (isBn) "পটভূমির আভা (Atmosphere)" else "Surface Atmosphere",
                        style = MaterialTheme.typography.titleSmall,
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

        // Language & Bengali Digits Settings
        item(key = "language") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (isBn) "ভাষা ও সংখ্যা" else "Language & Numerals",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = lang == AppLang.BN,
                            onClick = { onSelectLang(AppLang.BN) },
                            label = { Text("বাংলা") },
                        )
                        FilterChip(
                            selected = lang == AppLang.EN,
                            onClick = { onSelectLang(AppLang.EN) },
                            label = { Text("English") },
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "বাংলা সংখ্যা ব্যবহার করুন (১২৩)" else "Use Bengali Numerals (১২৩)",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        Switch(
                            checked = state.prefs.bengaliDigits,
                            onCheckedChange = onToggleBengaliDigits,
                        )
                    }
                }
            }
        }

        // Offline PDF Cache Management
        item(key = "offline_cache") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "পরিষ্কার" else "Clear")
                    }
                }
            }
        }

        // Legal Policies Card (Privacy, DMCA, Terms)
        item(key = "legal") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isBn) "নীতিমালা ও আইনি তথ্য" else "Legal & Policies",
                            style = MaterialTheme.typography.titleMedium,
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

        // About boooqd & Core Engine
        item(key = "about") {
            Column(
                modifier = Modifier.padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = if (isBn) {
                        "boooqd (boooqd.com) • নেটিভ Google সাইন-ইন ও PDFGate সংযুক্ত অ্যান্ড্রয়েড সংস্করণ"
                    } else {
                        "boooqd (boooqd.com) • Native Android with Google Sign-In & PDFGate"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Core Engine: ${BoooqdNativeCore.engineLabel()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item(key = "bottom_spacer") {
            Spacer(Modifier.height(84.dp))
        }
    }

    if (showEditProfileDialog && session != null) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: session.displayName) }
        var usernameInput by remember { mutableStateOf(profile?.username.orEmpty()) }
        var bioInput by remember { mutableStateOf(profile?.bio.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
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
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape),
        )
    }
}

@Composable
private fun ProfileStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
