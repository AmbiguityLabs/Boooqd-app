package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.openshelf.data.ExternalFileActionPref
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BottomNavGlassStyle
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.ExploreFeedConfiguratorCard
import com.example.openshelf.ui.components.HomeFeedConfiguratorCard
import com.example.openshelf.ui.components.LibraryFeedConfiguratorCard
import com.example.openshelf.ui.components.MenuShortcutsConfiguratorCard
import com.example.openshelf.ui.components.ReaderDefaultsSettingsCard
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdTextFieldColors
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@Composable
internal fun AccountSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenAdmin: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val session = state.prefs.session
    val profile = state.userProfile
    var showEditDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (session == null) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "অতিথি হিসেবে পড়ছেন" else "Reading as Guest",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "বুকমার্ক সিঙ্ক, বই আপলোড ও প্রোফাইল সেট করতে সাইন ইন করুন।" else "Sign in to sync your shelf, upload books, and personalize your handle.",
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
                            .testTag("settings_signin_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isBn) "সাইন ইন করুন" else "Sign In")
                    }
                }
            } else {
                val displayName = profile?.displayName ?: session.displayName
                val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                    ?: if (isBn) "ইউজারনেম এখনো সেট করা হয়নি" else "No @username set yet"

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(52.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = handle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = session.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (!profile?.bio.isNullOrBlank()) {
                        Text(
                            text = profile?.bio.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("settings_edit_username_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "প্রোফাইল এডিট" else "Edit Profile")
                        }
                        OutlinedButton(
                            onClick = onSignOut,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(46.dp)
                                .testTag("settings_signout_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "সাইন আউট" else "Sign Out")
                        }
                    }
                }
            }
        }

        if (session != null && profile?.isAdminOrMod == true) {
            BoooqdGlassSurface(
                onClick = onOpenAdmin,
                shape = RoundedCornerShape(20.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_open_admin_button"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "মডারেশন কনসোল" else "Moderation Console",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "পেন্ডিং বই অনুমোদন ও রিপোর্ট পরিচালনা করুন" else "Review pending books and community reports",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    if (showEditDialog && session != null) {
        val initialName = remember(profile?.displayName, session.displayName) {
            profile?.displayName ?: session.displayName
        }
        val initialUsername = remember(profile?.username) { profile?.username.orEmpty() }
        val initialBio = remember(profile?.bio) { profile?.bio.orEmpty() }
        var nameInput by remember(initialName) { mutableStateOf(initialName) }
        var usernameInput by remember(initialUsername) { mutableStateOf(initialUsername) }
        var bioInput by remember(initialBio) { mutableStateOf(initialBio) }
        var showUnsavedProfileWarning by remember { mutableStateOf(false) }

        val hasUnsavedProfileEdits = nameInput.trim() != initialName.trim() ||
            usernameInput.trim() != initialUsername.trim() ||
            bioInput.trim() != initialBio.trim()

        fun attemptCloseEdit() {
            if (hasUnsavedProfileEdits) {
                showUnsavedProfileWarning = true
            } else {
                showEditDialog = false
            }
        }

        AlertDialog(
            onDismissRequest = ::attemptCloseEdit,
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "প্রোফাইল আপডেট করুন" else "Edit Profile") },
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
                        onValueChange = { usernameInput = it.filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' } },
                        label = { Text(if (isBn) "ইউজারনেম (@ ছাড়া)" else "Username (without @)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text(if (isBn) "সংক্ষিপ্ত পরিচয়" else "Short Bio") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(
                            nameInput.trim().ifBlank { session.displayName },
                            usernameInput.trim().ifBlank { null },
                            bioInput.trim().ifBlank { null },
                        )
                        showEditDialog = false
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "সংরক্ষণ করুন" else "Save")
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
                lang = if (isBn) AppLang.BN else AppLang.EN,
                onKeepEditing = { showUnsavedProfileWarning = false },
                onDiscard = {
                    showUnsavedProfileWarning = false
                    showEditDialog = false
                },
                onSaveAndLeave = {
                    showUnsavedProfileWarning = false
                    onUpdateProfile(
                        nameInput.trim().ifBlank { session.displayName },
                        usernameInput.trim().ifBlank { null },
                        bioInput.trim().ifBlank { null },
                    )
                    showEditDialog = false
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AppearanceSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    onOpenMoodModal: () -> Unit,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onSelectBottomNavGlassStyle: (BottomNavGlassStyle) -> Unit = {},
) {
    val glass = LocalBoooqdGlass.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isBn) "থিম ও কালার প্যালেট" else "Theme & Palette",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        onClick = onOpenMoodModal,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.testTag("settings_mood_checkin_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.Mood,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isBn) "মুড চেক-ইন" else "Mood Check-In",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppThemeSetting.entries.forEach { mode ->
                        val label = when (mode) {
                            AppThemeSetting.SYSTEM -> if (isBn) "সিস্টেম" else "System"
                            AppThemeSetting.LIGHT -> if (isBn) "লাইট" else "OLED White"
                            AppThemeSetting.DARK -> if (isBn) "ডার্ক" else "OLED Black"
                        }
                        BoooqdFilterChip(
                            selected = state.prefs.themeSetting == mode,
                            onClick = { onSelectTheme(mode) },
                            label = { Text(label) },
                        )
                    }
                }

                Text(
                    text = if (isBn) "অ্যাকসেন্ট রঙ" else "Accent Color",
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
                        val swatchInteraction = remember(pal) { MutableInteractionSource() }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .boooqdPressScale(swatchInteraction)
                                .minimumInteractiveComponentSize()
                                .size(46.dp)
                                .scale(if (selected) 1.08f else 0.96f)
                                .clip(CircleShape)
                                .background(
                                    if (selected) swatchColor.copy(alpha = 0.22f) else Color.Transparent,
                                )
                                .clickable(
                                    interactionSource = swatchInteraction,
                                    indication = null,
                                ) { onSelectPalette(pal) }
                                .testTag("settings_palette_${pal.name.lowercase()}"),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                            ) {
                                AnimatedSuccessCheck(
                                    visible = selected,
                                    size = 20.dp,
                                    accentColor = Color.White,
                                )
                            }
                        }
                    }
                }

                Text(
                    text = if (isBn) "পটভূমির আভা" else "Surface Atmosphere",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ColorTone.entries.forEach { tone ->
                        val label = when (tone) {
                            ColorTone.NEUTRAL -> if (isBn) "পিওর OLED" else "Pure OLED"
                            ColorTone.TINTED -> if (isBn) "হালকা আভা" else "Tinted"
                            ColorTone.VIVID -> if (isBn) "উজ্জ্বল আভা" else "Vivid"
                        }
                        BoooqdFilterChip(
                            selected = state.prefs.colorTone == tone,
                            onClick = { onSelectColorTone(tone) },
                            label = { Text(label) },
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )

                Text(
                    text = if (isBn) "নিচের বারের গ্লাস" else "Bottom Bar Glass",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = if (isBn) {
                        "ক্লিক বা হোভার করলে কোন ধরনের লিকুইড গ্লাস দেখাবে"
                    } else {
                        "Liquid glass style shown when clicking or hovering tabs"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BottomNavGlassStyle.entries.forEach { style ->
                        val label = when (style) {
                            BottomNavGlassStyle.TRANSPARENT -> if (isBn) "স্বচ্ছ (Transparent)" else "Transparent"
                            BottomNavGlassStyle.BLUR -> if (isBn) "ব্লার (Blur)" else "Blur"
                        }
                        val tag = when (style) {
                            BottomNavGlassStyle.TRANSPARENT -> "settings_nav_glass_transparent"
                            BottomNavGlassStyle.BLUR -> "settings_nav_glass_blur"
                        }
                        BoooqdFilterChip(
                            selected = state.prefs.bottomNavGlassStyle == style,
                            onClick = { onSelectBottomNavGlassStyle(style) },
                            label = { Text(label) },
                            modifier = Modifier.testTag(tag),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReaderSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    onSelectReaderTheme: (ReaderTheme) -> Unit,
    onSelectReaderViewMode: (PdfViewMode) -> Unit,
    onSelectReaderFitMode: (PdfFitMode) -> Unit,
    onSelectReaderInvertMode: (PdfInvertMode) -> Unit,
    onChangeReaderWarmth: (Float) -> Unit,
    onSelectReaderDoubleTapZoom: (Float) -> Unit,
    onToggleReaderTapZones: (Boolean) -> Unit,
    onToggleReaderKeepScreenOn: (Boolean) -> Unit,
) {
    ReaderDefaultsSettingsCard(
        readerTheme = state.prefs.readerTheme,
        viewMode = state.prefs.readerViewMode,
        fitMode = state.prefs.readerFitMode,
        invertMode = state.prefs.readerInvertMode,
        warmth = state.prefs.readerWarmth,
        doubleTapZoom = state.prefs.readerDoubleTapZoom,
        tapZonesEnabled = state.prefs.readerTapZones,
        keepScreenOn = state.prefs.readerKeepScreenOn,
        isBn = isBn,
        onSelectReaderTheme = onSelectReaderTheme,
        onSelectViewMode = onSelectReaderViewMode,
        onSelectFitMode = onSelectReaderFitMode,
        onSelectInvertMode = onSelectReaderInvertMode,
        onChangeWarmth = onChangeReaderWarmth,
        onSelectDoubleTapZoom = onSelectReaderDoubleTapZoom,
        onToggleTapZones = onToggleReaderTapZones,
        onToggleKeepScreenOn = onToggleReaderKeepScreenOn,
    )
}

private enum class FeedSubBranch { HOME, EXPLORE, LIBRARY, SHORTCUTS }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FeedsSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    bnDigits: Boolean,
    onSelectHeroMode: (HeroFeedMode) -> Unit,
    onToggleHomeAnnouncements: (Boolean) -> Unit,
    onMoveHomeFeedSection: (HomeFeedSectionId, Int) -> Unit,
    onToggleHomeFeedSection: (HomeFeedSectionId) -> Unit,
    onResetHomeFeed: () -> Unit,
    onMoveExploreFeedSection: (ExploreFeedSectionId, Int) -> Unit,
    onToggleExploreFeedSection: (ExploreFeedSectionId) -> Unit,
    onResetExploreFeed: () -> Unit,
    onSelectFeedLangFilter: (FeedLangFilter) -> Unit,
    onSelectDefaultBrowseSort: (BookSort) -> Unit,
    onTogglePreferredCategory: (String) -> Unit,
    onClearPreferredCategories: () -> Unit,
    onMoveLibraryFeedSection: (LibraryFeedId, Int) -> Unit,
    onToggleLibraryFeedSection: (LibraryFeedId) -> Unit,
    onResetLibraryFeed: () -> Unit,
    onMoveMenuShortcut: (MenuShortcutId, Int) -> Unit,
    onToggleMenuShortcut: (MenuShortcutId) -> Unit,
    onResetMenuShortcuts: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    var activeSub by remember { mutableStateOf(FeedSubBranch.HOME) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(
                FeedSubBranch.HOME to (if (isBn) "হোম ফিড" else "Home"),
                FeedSubBranch.EXPLORE to (if (isBn) "এক্সপ্লোর" else "Explore"),
                FeedSubBranch.LIBRARY to (if (isBn) "লাইব্রেরি" else "Library"),
                FeedSubBranch.SHORTCUTS to (if (isBn) "মেনু শর্টকাট" else "Shortcuts"),
            ).forEach { (branch, label) ->
                BoooqdFilterChip(
                    selected = activeSub == branch,
                    onClick = { activeSub = branch },
                    label = { Text(label) },
                    modifier = Modifier.testTag("settings_feeds_sub_${branch.name.lowercase()}"),
                )
            }
        }

        when (activeSub) {
            FeedSubBranch.HOME -> HomeFeedConfiguratorCard(
                feedPrefs = state.prefs.feedPrefs,
                isBn = isBn,
                useBnDigits = bnDigits,
                onHeroModeChange = onSelectHeroMode,
                onToggleAnnouncements = onToggleHomeAnnouncements,
                onMoveSection = onMoveHomeFeedSection,
                onToggleSection = onToggleHomeFeedSection,
                onReset = onResetHomeFeed,
            )
            FeedSubBranch.EXPLORE -> ExploreFeedConfiguratorCard(
                feedPrefs = state.prefs.feedPrefs,
                categories = state.categories,
                isBn = isBn,
                useBnDigits = bnDigits,
                onMoveSection = onMoveExploreFeedSection,
                onToggleSection = onToggleExploreFeedSection,
                onSelectLangFilter = onSelectFeedLangFilter,
                onSelectDefaultSort = onSelectDefaultBrowseSort,
                onTogglePreferredCategory = onTogglePreferredCategory,
                onClearPreferredCategories = onClearPreferredCategories,
                onReset = onResetExploreFeed,
            )
            FeedSubBranch.LIBRARY -> LibraryFeedConfiguratorCard(
                feedPrefs = state.prefs.feedPrefs,
                isBn = isBn,
                useBnDigits = bnDigits,
                onMoveSection = onMoveLibraryFeedSection,
                onToggleSection = onToggleLibraryFeedSection,
                onReset = onResetLibraryFeed,
            )
            FeedSubBranch.SHORTCUTS -> MenuShortcutsConfiguratorCard(
                feedPrefs = state.prefs.feedPrefs,
                isBn = isBn,
                useBnDigits = bnDigits,
                onMoveShortcut = onMoveMenuShortcut,
                onToggleShortcut = onToggleMenuShortcut,
                onReset = onResetMenuShortcuts,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LanguageSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onToggleBengaliDigits: (Boolean) -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Rounded.Translate,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = if (isBn) "অ্যাপের ভাষা ও সংখ্যা" else "App Language & Numerals",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BoooqdFilterChip(
                    selected = state.prefs.langSetting == AppLangSetting.SYSTEM,
                    onClick = { onSelectLangSetting(AppLangSetting.SYSTEM) },
                    label = { Text(if (isBn) "সিস্টেম ডিফল্ট" else "System Default") },
                    modifier = Modifier.testTag("settings_lang_system"),
                )
                BoooqdFilterChip(
                    selected = state.prefs.langSetting == AppLangSetting.EN,
                    onClick = { onSelectLangSetting(AppLangSetting.EN) },
                    label = { Text("English") },
                    modifier = Modifier.testTag("settings_lang_en"),
                )
                BoooqdFilterChip(
                    selected = state.prefs.langSetting == AppLangSetting.BN,
                    onClick = { onSelectLangSetting(AppLangSetting.BN) },
                    label = { Text("বাংলা") },
                    modifier = Modifier.testTag("settings_lang_bn"),
                )
            }

            if (state.prefs.lang == AppLang.BN) {
                HorizontalDivider(color = glass.borderSubtle)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "বাংলা সংখ্যা ব্যবহার করুন (১২৩)",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "পাতার সংখ্যা ও পরিসংখ্যান বাংলা অঙ্কে দেখাবে",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AnimatedStretchSwitch(
                        checked = state.prefs.bengaliDigits,
                        onCheckedChange = onToggleBengaliDigits,
                        modifier = Modifier.testTag("settings_bn_digits_switch"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StorageSettingsBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    bnDigits: Boolean,
    onClearStreamCache: () -> Unit,
    onClearOfflineDownloads: () -> Unit,
    onSelectOpenWithFilePref: (ExternalFileActionPref) -> Unit = {},
    onSelectShareToFilePref: (ExternalFileActionPref) -> Unit = {},
) {
    val glass = LocalBoooqdGlass.current
    var showConfirmClearStream by remember { mutableStateOf(false) }
    var showConfirmClearOffline by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Stream & Temporary Cache Card (cacheDir)
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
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
                        Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) "স্ট্রিম ও টেম্প ক্যাশ" else "Stream & Temp Cache",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.orbBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isBn) "স্ট্রিমকৃত বই" else "Streamed Books",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            RollingNumberText(
                                text = Formatters.number(state.streamCacheBookCount, bnDigits),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.orbBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isBn) "ক্যাশ সাইজ" else "Cache Used",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.fileSize(state.streamCacheBytes, bnDigits).ifBlank { if (isBn) "০ KB" else "0 KB" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Text(
                    text = if (isBn) {
                        "অনলাইন পড়ার রেঞ্জ ব্লক ও টেম্প ফাইল অটোমেটিক ম্যানেজ হয়। এটি পরিষ্কার করলে অফলাইনে ডাউনলোড করা বই মুছবে না।"
                    } else {
                        "Streaming chunks & temporary files are auto-trimmed by hardware LRU. Clearing this keeps all offline downloaded books safe."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = { showConfirmClearStream = true },
                    enabled = state.streamCacheBytes > 0L || state.streamCacheBookCount > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_stream_cache_button"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "স্ট্রিম ক্যাশ পরিষ্কার করুন" else "Clear Stream Cache")
                }
            }
        }

        // 2. Offline Downloads Card (filesDir)
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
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
                        Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) "অফলাইন ডাউনলোড" else "Offline Downloads",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.orbBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isBn) "সংরক্ষিত বই" else "Saved Books",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            RollingNumberText(
                                text = Formatters.number(state.cachedPdfIds.size, bnDigits),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = glass.orbBg,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isBn) "ব্যবহৃত জায়গা" else "Space Used",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = Formatters.fileSize(state.cachedPdfBytes, bnDigits).ifBlank { if (isBn) "০ KB" else "0 KB" },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                Text(
                    text = if (isBn) {
                        "অফলাইনে সংরক্ষিত PDF মুছলে আপনার বুকমার্ক, পড়ার অগ্রগতি বা নোট হারাবে না।"
                    } else {
                        "Removing offline books frees phone storage while keeping your bookmarks, reading progress, and notes safe."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Button(
                    onClick = { showConfirmClearOffline = true },
                    enabled = state.cachedPdfBytes > 0L || state.cachedPdfIds.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_clear_cache_button"),
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "অফলাইন ডাউনলোড মুছুন" else "Clear Offline Downloads")
                }
            }
        }

        // 3. External File Open & Share Default Action Card
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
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
                        Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) "বাইরের ফাইল খোলার ডিফল্ট" else "External File Default",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Text(
                    text = if (isBn) {
                        "অন্য অ্যাপ বা ফাইল ম্যানেজার থেকে PDF/ই-বুক খুললে বা শেয়ার করলে সরাসরি কী হবে তা ঠিক করুন।"
                    } else {
                        "Choose what happens automatically when opening or sharing PDF/ebook files from other apps."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Text(
                    text = if (isBn) "ফাইল ওপেন ডিফল্ট (Open with)" else "Open with boooqd",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BoooqdFilterChip(
                        selected = state.prefs.openWithFilePref == ExternalFileActionPref.ASK,
                        onClick = { onSelectOpenWithFilePref(ExternalFileActionPref.ASK) },
                        label = { Text(if (isBn) "প্রতিবার জিজ্ঞাসা" else "Ask every time") },
                        modifier = Modifier.testTag("settings_open_with_ask"),
                    )
                    BoooqdFilterChip(
                        selected = state.prefs.openWithFilePref == ExternalFileActionPref.VIEW,
                        onClick = { onSelectOpenWithFilePref(ExternalFileActionPref.VIEW) },
                        label = { Text(if (isBn) "সরাসরি রিডার" else "Open in Reader") },
                        modifier = Modifier.testTag("settings_open_with_view"),
                    )
                    BoooqdFilterChip(
                        selected = state.prefs.openWithFilePref == ExternalFileActionPref.UPLOAD,
                        onClick = { onSelectOpenWithFilePref(ExternalFileActionPref.UPLOAD) },
                        label = { Text(if (isBn) "সরাসরি আপলোড" else "Upload to Library") },
                        modifier = Modifier.testTag("settings_open_with_upload"),
                    )
                }

                HorizontalDivider(color = glass.borderSubtle)

                Text(
                    text = if (isBn) "শেয়ার ডিফল্ট (Share to)" else "Share to boooqd",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BoooqdFilterChip(
                        selected = state.prefs.shareToFilePref == ExternalFileActionPref.ASK,
                        onClick = { onSelectShareToFilePref(ExternalFileActionPref.ASK) },
                        label = { Text(if (isBn) "প্রতিবার জিজ্ঞাসা" else "Ask every time") },
                        modifier = Modifier.testTag("settings_share_to_ask"),
                    )
                    BoooqdFilterChip(
                        selected = state.prefs.shareToFilePref == ExternalFileActionPref.VIEW,
                        onClick = { onSelectShareToFilePref(ExternalFileActionPref.VIEW) },
                        label = { Text(if (isBn) "সরাসরি রিডার" else "Open in Reader") },
                        modifier = Modifier.testTag("settings_share_to_view"),
                    )
                    BoooqdFilterChip(
                        selected = state.prefs.shareToFilePref == ExternalFileActionPref.UPLOAD,
                        onClick = { onSelectShareToFilePref(ExternalFileActionPref.UPLOAD) },
                        label = { Text(if (isBn) "সরাসরি আপলোড" else "Upload to Library") },
                        modifier = Modifier.testTag("settings_share_to_upload"),
                    )
                }
            }
        }
    }

    if (showConfirmClearStream) {
        AlertDialog(
            onDismissRequest = { showConfirmClearStream = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "স্ট্রিম ক্যাশ মুছবেন?" else "Clear Stream Cache?") },
            text = {
                Text(
                    if (isBn) {
                        "অস্থায়ী স্ট্রিম ব্লকগুলো মুছে যাবে। অফলাইনে সংরক্ষিত বই, নোট ও প্রোগ্রেস অক্ষত থাকবে।"
                    } else {
                        "This removes temporary stream chunks. Your downloaded offline books, notes, and progress stay safe."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearStream = false
                        onClearStreamCache()
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "পরিষ্কার করুন" else "Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearStream = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    if (showConfirmClearOffline) {
        AlertDialog(
            onDismissRequest = { showConfirmClearOffline = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "অফলাইন ডাউনলোড মুছবেন?" else "Clear Offline Downloads?") },
            text = {
                Text(
                    if (isBn) {
                        "ডাউনলোড করা সব PDF কপি ফোন থেকে মুছে যাবে। প্রয়োজন হলে আবার ডাউনলোড করতে পারবেন।"
                    } else {
                        "This removes downloaded PDF copies from your device. You can re-download them anytime."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmClearOffline = false
                        onClearOfflineDownloads()
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                ) {
                    Text(if (isBn) "মুছে ফেলুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmClearOffline = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
internal fun UpdatesAndAboutBranch(
    state: OpenShelfUiState,
    isBn: Boolean,
    crashLogCount: Int = 0,
    onOpenCrashLogs: () -> Unit = {},
    onCheckForUpdate: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onOpenLegal: (LegalDocKind) -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalBoooqdGlass.current

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // App Updates Card
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "boooqd v${Formatters.digits(BuildConfig.VERSION_NAME, state.useBnDigits)} (${Formatters.digits(BuildConfig.VERSION_CODE.toString(), state.useBnDigits)})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val updateSummary = when {
                            state.isDownloadingUpdate -> {
                                val pct = (state.updateDownloadProgress * 100f).toInt().coerceIn(0, 100)
                                if (isBn) {
                                    "আপডেট ডাউনলোড হচ্ছে (${Formatters.digits(pct.toString(), state.useBnDigits)}%)"
                                } else {
                                    "Downloading update ($pct%)"
                                }
                            }
                            state.isCheckingUpdate -> if (isBn) "আপডেট খোঁজা হচ্ছে..." else "Checking for updates..."
                            !state.downloadedUpdateApkPath.isNullOrBlank() && state.appUpdateInfo?.isUpdateAvailable == true -> if (isBn) {
                                "v${Formatters.digits(state.appUpdateInfo.latestVersionName, state.useBnDigits)} ইনস্টল করার জন্য প্রস্তুত"
                            } else {
                                "v${state.appUpdateInfo.latestVersionName} ready to install"
                            }
                            state.appUpdateInfo?.isUpdateAvailable == true -> if (isBn) {
                                "নতুন সংস্করণ v${Formatters.digits(state.appUpdateInfo.latestVersionName, state.useBnDigits)} পাওয়া গেছে"
                            } else {
                                "Version ${state.appUpdateInfo.latestVersionName} is ready"
                            }
                            else -> if (isBn) "আপনার অ্যাপটি সর্বশেষ সংস্করণে আছে" else "Your app is up to date"
                        }
                        Text(
                            text = updateSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (state.isCheckingUpdate) {
                        com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(size = 24.dp)
                    }
                }

                if (state.isDownloadingUpdate) {
                    com.example.openshelf.ui.components.M3ExpressiveLinearProgress(
                        progress = { state.updateDownloadProgress.coerceIn(0.03f, 1f) },
                        wavy = true,
                    )
                }

                if (state.appUpdateInfo?.isUpdateAvailable == true || state.isDownloadingUpdate) {
                    Button(
                        onClick = onOpenUpdateDialog,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_install_update_button"),
                    ) {
                        Text(
                            when {
                                state.isDownloadingUpdate -> if (isBn) "ডাউনলোড অগ্রগতি দেখুন" else "View Download Progress"
                                !state.downloadedUpdateApkPath.isNullOrBlank() -> if (isBn) "এখনই ইনস্টল করুন" else "Install Update"
                                else -> if (isBn) "আপডেট দেখুন" else "View Update"
                            },
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onCheckForUpdate,
                        enabled = !state.isCheckingUpdate,
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_check_update_button"),
                    ) {
                        Text(
                            if (state.isCheckingUpdate) {
                                if (isBn) "খোঁজা হচ্ছে..." else "Checking..."
                            } else {
                                if (isBn) "আপডেট খুঁজুন" else "Check for Updates"
                            }
                        )
                    }
                }
            }
        }

        // Legal & Website Card (clean, human, zero dev diagnostics)
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                AboutActionRow(
                    icon = Icons.Rounded.Public,
                    title = if (isBn) "ওয়েবসাইট ভিজিট করুন" else "Visit boooqd.com",
                    trailingIcon = Icons.AutoMirrored.Rounded.OpenInNew,
                    onClick = {
                        OpenShelfConfig.openExternalWebsite(context, OpenShelfConfig.WEB_BASE_URL)
                    },
                )
                HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                AboutActionRow(
                    icon = Icons.Rounded.Gavel,
                    title = if (isBn) "প্রাইভেসি পলিসি" else "Privacy Policy",
                    onClick = { onOpenLegal(LegalDocKind.PRIVACY) },
                )
                HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                AboutActionRow(
                    icon = Icons.Rounded.Gavel,
                    title = if (isBn) "ব্যবহারের শর্তাবলী" else "Terms of Service",
                    onClick = { onOpenLegal(LegalDocKind.TERMS) },
                )
                HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                AboutActionRow(
                    icon = Icons.Rounded.Gavel,
                    title = if (isBn) "কপিরাইট ও DMCA" else "Copyright & DMCA",
                    onClick = { onOpenLegal(LegalDocKind.DMCA) },
                )
                HorizontalDivider(color = glass.borderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
                AboutActionRow(
                    icon = Icons.Rounded.BugReport,
                    title = when {
                        crashLogCount > 0 && isBn -> "ক্র্যাশ লগ ও ডায়াগনস্টিকস ($crashLogCount)"
                        crashLogCount > 0 -> "Crash Logs & Diagnostics ($crashLogCount)"
                        isBn -> "ক্র্যাশ লগ ও ডায়াগনস্টিকস"
                        else -> "Crash Logs & Diagnostics"
                    },
                    onClick = onOpenCrashLogs,
                    modifier = Modifier.testTag("about_crash_logs_row"),
                )
            }
        }
    }
}

@Composable
private fun AboutActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    trailingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
