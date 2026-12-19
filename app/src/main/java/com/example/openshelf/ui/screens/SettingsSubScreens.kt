package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.openshelf.model.BOOOQD_MOOD_PRESETS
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
import com.example.openshelf.model.MoodPreset
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.BoooqdFrostedGlassBackdrop
import com.example.openshelf.ui.components.BoooqdFrostedInteractionPill
import com.example.openshelf.ui.components.ExploreFeedConfiguratorCard
import com.example.openshelf.ui.components.HomeFeedConfiguratorCard
import com.example.openshelf.ui.components.LibraryFeedConfiguratorCard
import com.example.openshelf.ui.components.MenuShortcutsConfiguratorCard
import com.example.openshelf.ui.components.NumberFlowText
import com.example.openshelf.ui.components.ReaderDefaultsSettingsCard
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassHoverPop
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
    onSelectMoodPreset: (MoodPreset) -> Unit = {},
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onSelectBottomNavGlassStyle: (BottomNavGlassStyle) -> Unit = {},
    onChangeGlassFrostLevel: (Float) -> Unit = {},
) {
    val glass = LocalBoooqdGlass.current
    val activeStyle = state.prefs.bottomNavGlassStyle
    val frostLevel = state.prefs.glassFrostLevel.coerceIn(0.25f, 1.0f)
    val activeMood = remember(state.prefs.palette) {
        BOOOQD_MOOD_PRESETS.firstOrNull { it.palette == state.prefs.palette }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Unified Mode & Inline Mood Check-In Card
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
                            Icons.Rounded.SettingsBrightness,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isBn) "মোড ও চেক-ইন" else "Mode & Mood Check-In",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Surface(
                        onClick = onOpenMoodModal,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("settings_mood_checkin_button"),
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
                                text = if (isBn) "চেক-ইন" else "Check-In",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                // Mode Switcher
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
                        val icon = when (mode) {
                            AppThemeSetting.SYSTEM -> Icons.Rounded.SettingsBrightness
                            AppThemeSetting.LIGHT -> Icons.Rounded.LightMode
                            AppThemeSetting.DARK -> Icons.Rounded.DarkMode
                        }
                        val tag = "settings_mode_${mode.name.lowercase()}"
                        BoooqdFilterChip(
                            selected = state.prefs.themeSetting == mode,
                            onClick = { onSelectTheme(mode) },
                            leadingIcon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                )
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag(tag),
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                )

                // Unified Inline Mood Check-In Presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "আজকের পাঠের মুড" else "Reading Mood Check-In",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (isBn) {
                                "যেকোনো মুডে ট্যাপ করলেই থিম ও রঙ মানিয়ে নেবে"
                            } else {
                                "Check in inline to adapt both palette & atmosphere"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (activeMood != null) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        ) {
                            Text(
                                text = if (isBn) activeMood.labelBn else activeMood.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BOOOQD_MOOD_PRESETS.forEach { preset ->
                        val selected = state.prefs.palette == preset.palette
                        val swatch = if (glass.isDark) preset.darkSwatch else preset.lightSwatch
                        BoooqdFilterChip(
                            selected = selected,
                            onClick = { onSelectMoodPreset(preset) },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(swatch),
                                )
                            },
                            label = {
                                Text(if (isBn) preset.labelBn else preset.labelEn)
                            },
                            modifier = Modifier.testTag("settings_mood_inline_${preset.id}"),
                        )
                    }
                }
            }
        }

        // 2. Visual Frosted Glass Customizer Stage (Clear iOS vs Blur One UI)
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
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "ভিজ্যুয়াল ফ্রস্টেড গ্লাস" else "Visual Frosted Glass",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) {
                                "হোভার বা ট্যাপ করে Clear (iOS) ও Blur (One UI) লাইভ প্রিভিউ দেখে সাজান"
                            } else {
                                "Hover or tap cards to preview bounce pop & compare Clear (iOS) vs Blur (One UI)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        NumberFlowText(
                            text = "${Formatters.number((frostLevel * 100).toInt(), state.useBnDigits)}%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                VisualFrostedGlassStudioStage(
                    activeStyle = activeStyle,
                    frostLevel = frostLevel,
                    isDark = glass.isDark,
                    isBn = isBn,
                    onSelectStyle = onSelectBottomNavGlassStyle,
                )

                // Quick variant chips for accessibility + keyboard users
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BoooqdFilterChip(
                        selected = activeStyle == BottomNavGlassStyle.TRANSPARENT,
                        onClick = { onSelectBottomNavGlassStyle(BottomNavGlassStyle.TRANSPARENT) },
                        label = {
                            Text(if (isBn) "Clear (iOS ক্লিয়ার)" else "Clear (iOS)")
                        },
                        modifier = Modifier.testTag("settings_nav_glass_transparent"),
                    )
                    BoooqdFilterChip(
                        selected = activeStyle == BottomNavGlassStyle.BLUR,
                        onClick = { onSelectBottomNavGlassStyle(BottomNavGlassStyle.BLUR) },
                        label = {
                            Text(if (isBn) "Blur (One UI ব্লার)" else "Blur (One UI)")
                        },
                        modifier = Modifier.testTag("settings_nav_glass_blur"),
                    )
                }

                // Interactive Frost & Clarity Slider
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isBn) "গ্লাসের স্বচ্ছতা ও ফ্রস্ট মাত্রা" else "Frost & Clarity Intensity",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = when {
                                frostLevel < 0.48f -> if (isBn) "হালকা ক্লিয়ার" else "Sheer"
                                frostLevel < 0.80f -> if (isBn) "ব্যালেন্সড" else "Balanced"
                                else -> if (isBn) "ঘন ফ্রস্ট" else "Rich Frost"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Slider(
                        value = frostLevel,
                        onValueChange = onChangeGlassFrostLevel,
                        valueRange = 0.25f..1.0f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_glass_frost_slider"),
                    )
                }
            }
        }

        // 3. Theme Palette & Surface Atmosphere Card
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
                        Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = if (isBn) "থিম ও কালার অ্যাটমোস্ফিয়ার" else "Theme Palette & Atmosphere",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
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
            }
        }
    }
}

@Composable
private fun VisualFrostedGlassStudioStage(
    activeStyle: BottomNavGlassStyle,
    frostLevel: Float,
    isDark: Boolean,
    isBn: Boolean,
    onSelectStyle: (BottomNavGlassStyle) -> Unit,
) {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    var bannerHovered by remember { mutableStateOf(false) }
    var bannerPopPulse by remember { mutableIntStateOf(0) }
    var clearHovered by remember { mutableStateOf(false) }
    var clearPopPulse by remember { mutableIntStateOf(0) }
    var blurHovered by remember { mutableStateOf(false) }
    var blurPopPulse by remember { mutableIntStateOf(0) }
    var miniNavSelected by remember { mutableIntStateOf(0) }
    var miniNavHovered by remember { mutableStateOf<Int?>(null) }
    var miniNavPopPulse by remember { mutableIntStateOf(0) }

    val bannerInteraction = remember { MutableInteractionSource() }
    val bannerPressed by bannerInteraction.collectIsPressedAsState()
    val clearInteraction = remember { MutableInteractionSource() }
    val clearPressed by clearInteraction.collectIsPressedAsState()
    val blurInteraction = remember { MutableInteractionSource() }
    val blurPressed by blurInteraction.collectIsPressedAsState()

    val stageShape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(stageShape)
            .border(
                width = 0.75.dp,
                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f),
                shape = stageShape,
            ),
    ) {
        // Rich miniature warm/cool study-bookshelf vector artwork underneath the frosted panes
        FrostedStudioBookshelfBackdrop(
            primary = primary,
            tertiary = tertiary,
            modifier = Modifier.matchParentSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top "Frosted / Concept" hero glass pill (reacts live to active style & frostLevel)
            val topPopActive = bannerHovered || bannerPressed
            val topShape = RoundedCornerShape(26.dp)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .boooqdGlassHoverPop(
                        active = topPopActive,
                        popScale = 1.035f,
                        velocityBoost = 1.65f,
                        popTrigger = bannerPopPulse,
                    )
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                when (event.type) {
                                    PointerEventType.Enter, PointerEventType.Move -> bannerHovered = true
                                    PointerEventType.Exit -> bannerHovered = false
                                    else -> Unit
                                }
                            }
                        }
                    }
                    .clip(topShape)
                    .clickable(
                        interactionSource = bannerInteraction,
                        indication = null,
                    ) {
                        bannerPopPulse++
                    },
            ) {
                BoooqdFrostedGlassBackdrop(
                    glassStyle = activeStyle,
                    isDark = isDark,
                    shape = topShape,
                    frostLevel = frostLevel,
                    hovered = topPopActive,
                    modifier = Modifier.fillMaxSize(),
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isBn) "ফ্রস্টেড" else "Frosted",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isDark || activeStyle == BottomNavGlassStyle.TRANSPARENT) Color.White else Color(0xFF111115),
                    )
                    Text(
                        text = if (activeStyle == BottomNavGlassStyle.TRANSPARENT) {
                            if (isBn) "ক্লিয়ার কনসেপ্ট · iOS" else "Concept · Clear (iOS)"
                        } else {
                            if (isBn) "ব্লার কনসেপ্ট · One UI" else "Concept · Blur (One UI)"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark || activeStyle == BottomNavGlassStyle.TRANSPARENT) {
                            Color.White.copy(alpha = 0.84f)
                        } else {
                            Color(0xFF111115).copy(alpha = 0.72f)
                        },
                    )
                }
            }

            // Middle Row: Side-by-side "Clear / iOS" & "Blur / One UI" interactive variant cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val clearSelected = activeStyle == BottomNavGlassStyle.TRANSPARENT
                val clearPopActive = clearHovered || clearPressed
                val tileShape = RoundedCornerShape(22.dp)

                // Left Tile: Clear (iOS)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                        .boooqdGlassHoverPop(
                            active = clearPopActive,
                            popScale = 1.06f,
                            velocityBoost = 1.8f,
                            popTrigger = clearPopPulse,
                        )
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    when (event.type) {
                                        PointerEventType.Enter, PointerEventType.Move -> clearHovered = true
                                        PointerEventType.Exit -> clearHovered = false
                                        else -> Unit
                                    }
                                }
                            }
                        }
                        .clip(tileShape)
                        .clickable(
                            interactionSource = clearInteraction,
                            indication = null,
                        ) {
                            clearPopPulse++
                            onSelectStyle(BottomNavGlassStyle.TRANSPARENT)
                        }
                        .testTag("settings_glass_preview_clear"),
                ) {
                    BoooqdFrostedGlassBackdrop(
                        glassStyle = BottomNavGlassStyle.TRANSPARENT,
                        isDark = isDark,
                        shape = tileShape,
                        frostLevel = frostLevel,
                        hovered = clearPopActive || clearSelected,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (clearSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.5.dp,
                                    color = primary,
                                    shape = tileShape,
                                ),
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (isBn) "Clear" else "Clear",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        Text(
                            text = "iOS",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.86f),
                        )
                    }
                }

                // Right Tile: Blur (One UI)
                val blurSelected = activeStyle == BottomNavGlassStyle.BLUR
                val blurPopActive = blurHovered || blurPressed
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(92.dp)
                        .boooqdGlassHoverPop(
                            active = blurPopActive,
                            popScale = 1.06f,
                            velocityBoost = 1.8f,
                            popTrigger = blurPopPulse,
                        )
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    when (event.type) {
                                        PointerEventType.Enter, PointerEventType.Move -> blurHovered = true
                                        PointerEventType.Exit -> blurHovered = false
                                        else -> Unit
                                    }
                                }
                            }
                        }
                        .clip(tileShape)
                        .clickable(
                            interactionSource = blurInteraction,
                            indication = null,
                        ) {
                            blurPopPulse++
                            onSelectStyle(BottomNavGlassStyle.BLUR)
                        }
                        .testTag("settings_glass_preview_blur"),
                ) {
                    // Static blurred shelf snippet behind the Blur (One UI) preview tile on Android 12+
                    FrostedStudioBookshelfBackdrop(
                        primary = primary,
                        tertiary = tertiary,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    Modifier.blur((10.dp + 12.dp * frostLevel))
                                } else {
                                    Modifier
                                },
                            ),
                    )
                    BoooqdFrostedGlassBackdrop(
                        glassStyle = BottomNavGlassStyle.BLUR,
                        isDark = isDark,
                        shape = tileShape,
                        frostLevel = frostLevel,
                        hovered = blurPopActive || blurSelected,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (blurSelected) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(
                                    width = 1.5.dp,
                                    color = primary,
                                    shape = tileShape,
                                ),
                        )
                    }
                    val blurTextColor = if (isDark) Color.White else Color(0xFF111115)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = if (isBn) "Blur" else "Blur",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = blurTextColor,
                        )
                        Text(
                            text = "One UI",
                            style = MaterialTheme.typography.labelSmall,
                            color = blurTextColor.copy(alpha = 0.78f),
                        )
                    }
                }
            }

            // Bottom Mini Live Navigation Capsule (interactive hover/tap bounce demo)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                BoooqdFrostedGlassBackdrop(
                    glassStyle = activeStyle,
                    isDark = isDark,
                    shape = CircleShape,
                    frostLevel = frostLevel,
                    hovered = miniNavHovered != null,
                    modifier = Modifier.fillMaxSize(),
                )
                val demoTabs = remember(isBn) {
                    listOf(
                        Icons.Rounded.Home to (if (isBn) "হোম" else "Home"),
                        Icons.Rounded.Explore to (if (isBn) "এক্সপ্লোর" else "Explore"),
                        Icons.Rounded.AutoStories to (if (isBn) "লাইব্রেরি" else "Library"),
                    )
                }
                val activeTint = if (isDark || activeStyle == BottomNavGlassStyle.TRANSPARENT) {
                    Color.White
                } else {
                    Color(0xFF111115)
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                ) {
                    demoTabs.forEachIndexed { idx, (icon, label) ->
                        val isSel = miniNavSelected == idx
                        val isHov = miniNavHovered == idx
                        val tabInteracting = isSel || isHov
                        val slotPopTrigger = if (isSel) miniNavPopPulse else 0
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .boooqdGlassHoverPop(
                                    active = isHov,
                                    popScale = 1.07f,
                                    velocityBoost = 1.7f,
                                    popTrigger = slotPopTrigger,
                                )
                                .pointerInput(idx) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            when (event.type) {
                                                PointerEventType.Enter, PointerEventType.Move -> miniNavHovered = idx
                                                PointerEventType.Exit -> if (miniNavHovered == idx) miniNavHovered = null
                                                else -> Unit
                                            }
                                        }
                                    }
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    miniNavSelected = idx
                                    miniNavPopPulse++
                                },
                        ) {
                            if (tabInteracting) {
                                BoooqdFrostedInteractionPill(
                                    glassStyle = activeStyle,
                                    isDark = isDark,
                                    shape = CircleShape,
                                    frostLevel = frostLevel,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = activeTint.copy(alpha = if (tabInteracting) 1f else 0.72f),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = activeTint.copy(alpha = if (tabInteracting) 1f else 0.72f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FrostedStudioBookshelfBackdrop(
    primary: Color,
    tertiary: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Rich warm-left to deep-teal-right study atmosphere background (inspired by Design Era reference)
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color(0xFF1D2430),
                    Color(0xFF15383E),
                    Color(0xFF473726),
                    Color(0xFF8C6239),
                ),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
        )

        // Bookshelf spines along left & upper edge for crisp Clear vs Blur optical contrast
        val spineColors = listOf(
            Color(0xFF9F1239),
            Color(0xFF0F5E54),
            Color(0xFFD97706),
            Color(0xFF1D4ED8),
            Color(0xFF6D28D9),
            Color(0xFF047857),
            Color(0xFFBE185D),
            Color(0xFFB45309),
        )
        var xCursor = w * 0.03f
        var idx = 0
        while (xCursor < w * 0.96f) {
            val spineW = w * (0.032f + (idx % 3) * 0.008f)
            val spineH = h * (0.28f + (idx % 4) * 0.08f)
            val col = spineColors[idx % spineColors.size]
            drawRoundRect(
                color = col.copy(alpha = 0.78f),
                topLeft = Offset(xCursor, h * 0.06f),
                size = Size(spineW, spineH),
                cornerRadius = CornerRadius(4f, 4f),
            )
            // Gold foil title band on spine
            drawRect(
                color = Color(0xFFFDE68A).copy(alpha = 0.55f),
                topLeft = Offset(xCursor + spineW * 0.18f, h * 0.11f),
                size = Size(spineW * 0.64f, 3.dp.toPx()),
            )
            xCursor += spineW + w * 0.014f
            idx++
        }

        // Open desk book pages & warm reading lamp orb on lower right
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFBBF24).copy(alpha = 0.55f),
                    primary.copy(alpha = 0.25f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.76f, h * 0.48f),
                radius = w * 0.46f,
            ),
            radius = w * 0.46f,
            center = Offset(w * 0.76f, h * 0.48f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    tertiary.copy(alpha = 0.48f),
                    Color(0xFF06B6D4).copy(alpha = 0.24f),
                    Color.Transparent,
                ),
                center = Offset(w * 0.26f, h * 0.66f),
                radius = w * 0.42f,
            ),
            radius = w * 0.42f,
            center = Offset(w * 0.26f, h * 0.66f),
        )

        // Open book pages at bottom
        drawRoundRect(
            color = Color(0xFFF5EFE6).copy(alpha = 0.88f),
            topLeft = Offset(w * 0.18f, h * 0.76f),
            size = Size(w * 0.64f, h * 0.18f),
            cornerRadius = CornerRadius(12f, 12f),
        )
        drawRoundRect(
            color = Color(0xFF0F172A).copy(alpha = 0.22f),
            topLeft = Offset(w * 0.495f, h * 0.76f),
            size = Size(2.dp.toPx(), h * 0.18f),
            cornerRadius = CornerRadius(2f, 2f),
        )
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
