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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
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
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: OpenShelfUiState,
    onOpenAuth: () -> Unit,
    onSignOut: () -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenMoodModal: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenLegal: (LegalDocKind) -> Unit,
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
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val session = state.prefs.session
    val profile = state.userProfile

    var showEditAccountDialog by remember { mutableStateOf(false) }
    var enginesExpanded by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction, isBn) {
        scrollCollapse?.reportScroll(
            OpenShelfTab.SETTINGS,
            if (isBn) "সেটিংস" else "Settings",
            collapseFraction,
        )
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 136.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "settings_header") {
            Text(
                text = if (isBn) "সেটিংস" else "Settings",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
        }

        // 1. Account & Username Setup (allows setting username after one-way email signup)
        item(key = "settings_account") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (session == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(44.dp),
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
                                text = if (isBn) "অ্যাকাউন্ট" else "Account",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "সিঙ্ক ও আপলোড করতে সাইন ইন করুন" else "Sign in to sync your shelf & handle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onOpenAuth,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("settings_signin_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "সাইন ইন" else "Sign In")
                        }
                    }
                } else {
                    val displayName = profile?.displayName ?: session.displayName
                    val handle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
                        ?: if (isBn) "ইউজারনেম সেট করা হয়নি" else "No @username set yet"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showEditAccountDialog = true }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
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
                                text = "$handle · ${session.email}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            onClick = { showEditAccountDialog = true },
                            shape = CircleShape,
                            color = glass.orbBg,
                            modifier = Modifier
                                .height(38.dp)
                                .testTag("settings_edit_username_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Edit,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (isBn) "ইউজারনেম" else "Handle",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Appearance, Color Palette (moved here from header & profile!) & Mood Check-In
        item(key = "settings_appearance") {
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
                                text = if (isBn) "থিম ও কালার প্যালেট" else "Appearance & Palette",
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
                                    text = if (isBn) "মুড" else "Mood",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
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
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(label) },
                            )
                        }
                    }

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
                                border = null,
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = glass.orbBg,
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        // 3. Language & Numerals
        item(key = "settings_language") {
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
                            Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = if (isBn) "ভাষা ও সংখ্যা" else "Language & Numerals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.SYSTEM,
                            onClick = { onSelectLangSetting(AppLangSetting.SYSTEM) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text(if (isBn) "সিস্টেম" else "System") },
                            modifier = Modifier.testTag("settings_lang_system"),
                        )
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.EN,
                            onClick = { onSelectLangSetting(AppLangSetting.EN) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
                            label = { Text("English") },
                            modifier = Modifier.testTag("settings_lang_en"),
                        )
                        FilterChip(
                            selected = state.prefs.langSetting == AppLangSetting.BN,
                            onClick = { onSelectLangSetting(AppLangSetting.BN) },
                            border = null,
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = glass.orbBg,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            ),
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
                            AnimatedStretchSwitch(
                                checked = state.prefs.bengaliDigits,
                                onCheckedChange = onToggleBengaliDigits,
                            )
                        }
                    }
                }
            }
        }

        // 4. Offline PDF Cache
        item(key = "settings_cache") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "অফলাইন পিডিএফ ক্যাশ" else "Offline PDF Cache",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        val sizeText = Formatters.fileSize(state.cachedPdfBytes, bnDigits).ifEmpty {
                            Formatters.digits("0 KB", bnDigits)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            RollingNumberText(
                                text = Formatters.number(state.cachedPdfCount, bnDigits),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (isBn) "টি ফাইল · $sizeText" else "cached PDFs · $sizeText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        onClick = { if (state.cachedPdfCount > 0) onClearPdfCache() },
                        shape = CircleShape,
                        color = if (state.cachedPdfCount > 0) glass.orbBg else glass.orbBg.copy(alpha = 0.4f),
                        modifier = Modifier.testTag("settings_clear_cache_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                Icons.Rounded.DeleteSweep,
                                contentDescription = null,
                                tint = if (state.cachedPdfCount > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isBn) "পরিষ্কার" else "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // 5. Web Identity (World icon) + About Rust Engines + Legal
        item(key = "settings_web_about") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            runCatching {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(OpenShelfConfig.WEB_BASE_URL))
                                context.startActivity(intent)
                            }
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = "boooqd.com",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "ওয়েব প্ল্যাটফর্ম" else "Web Edition",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "boooqd.com",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        item(key = "settings_engines") {
            LearnMoreAccordionCard(
                title = if (isBn) "boooqd ও Rust নেটিভ ইঞ্জিন সম্পর্কে" else "About boooqd & Native Rust Engines",
                expanded = enginesExpanded,
                onToggle = { enginesExpanded = !enginesExpanded },
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isBn) {
                            "boooqd (boooqd.com) · নেটিভ Google সাইন-ইন, PDFGate রিডার ও Rust কোর সংযুক্ত অ্যান্ড্রয়েড সংস্করণ।"
                        } else {
                            "boooqd (boooqd.com) · Native Android edition with Google Sign-In, PDFGate reader & Rust cores."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

        item(key = "settings_legal") {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Gavel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (isBn) "নীতিমালা ও আইনি তথ্য" else "Legal & Policies",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            LegalDocKind.PRIVACY to (if (isBn) "গোপনীয়তা" else "Privacy"),
                            LegalDocKind.DMCA to "DMCA",
                            LegalDocKind.TERMS to (if (isBn) "শর্তাবলি" else "Terms"),
                        ).forEach { (kind, label) ->
                            Surface(
                                onClick = { onOpenLegal(kind) },
                                shape = CircleShape,
                                color = glass.orbBg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (session != null && profile?.isAdminOrMod == true) {
            item(key = "settings_admin") {
                Surface(
                    onClick = onOpenAdmin,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isBn) "অ্যাডমিন প্যানেল" else "Admin Moderation Queue",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        if (session != null) {
            item(key = "settings_signout") {
                Button(
                    onClick = onSignOut,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_signout_button"),
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBn) "সাইন আউট" else "Sign Out")
                }
            }
        }
    }

    if (showEditAccountDialog && session != null) {
        var nameInput by remember { mutableStateOf(profile?.displayName ?: session.displayName) }
        var usernameInput by remember { mutableStateOf(profile?.username.orEmpty()) }
        var bioInput by remember { mutableStateOf(profile?.bio.orEmpty()) }

        AlertDialog(
            onDismissRequest = { showEditAccountDialog = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "নাম ও ইউজারনেম" else "Profile Handle & Name") },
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
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(nameInput, usernameInput.ifBlank { null }, bioInput)
                        celebration?.fireConfetti()
                        showEditAccountDialog = false
                    },
                    enabled = nameInput.trim().length >= 2,
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditAccountDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
