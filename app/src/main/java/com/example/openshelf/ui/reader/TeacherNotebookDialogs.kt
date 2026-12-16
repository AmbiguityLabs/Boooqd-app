package com.example.openshelf.ui.reader

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.NotebookFontScale
import com.example.openshelf.model.NotebookPaperStyle
import com.example.openshelf.model.NotebookPaperTint
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke

/**
 * Paper & Studio Customization Bottom Sheet for the Teacher Notepad:
 * Paper Template, Paper Tint, Text Size, Hold-to-Shape, High Contrast, and Stylus-Only mode.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NotebookStudioCustomizerSheet(
    prefs: NotebookWorkspacePrefs,
    lang: AppLang,
    onUpdatePrefs: (NotebookWorkspacePrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "নোটবুক পেপার ও স্টুডিও" else "Paper & Studio Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close")
                }
            }

            Text(
                text = if (isBn) "পেপার টেমপ্লেট" else "Paper Template",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val labels = mapOf(
                    NotebookPaperStyle.RULED to if (isBn) "রুলড" else "Ruled",
                    NotebookPaperStyle.CORNELL to if (isBn) "কর্নেল" else "Cornell",
                    NotebookPaperStyle.GRID to if (isBn) "গ্রিড" else "Grid",
                    NotebookPaperStyle.DOTS to if (isBn) "ডটস" else "Dots",
                    NotebookPaperStyle.BLANK to if (isBn) "খালি" else "Blank",
                )
                NotebookPaperStyle.entries.forEach { style ->
                    BoooqdFilterChip(
                        selected = prefs.paperStyle == style,
                        onClick = { onUpdatePrefs(prefs.copy(paperStyle = style)) },
                        label = { Text(labels[style] ?: style.name) },
                        modifier = Modifier.testTag("paper_style_${style.name.lowercase()}"),
                    )
                }
            }

            Text(
                text = if (isBn) "পেপারের রঙ" else "Paper Surface",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val tints = listOf(
                    NotebookPaperTint.AUTO to (if (isBn) "অটো" else "Auto") to Color(0xFFE2E8F0),
                    NotebookPaperTint.WHITE to (if (isBn) "সাদা" else "White") to Color(0xFFFFFFFF),
                    NotebookPaperTint.CREAM to (if (isBn) "ক্রিম" else "Cream") to Color(0xFFFFFDF7),
                    NotebookPaperTint.PARCHMENT to (if (isBn) "পার্চমেন্ট" else "Parchment") to Color(0xFFFBF3E2),
                    NotebookPaperTint.SLATE to (if (isBn) "স্লেট" else "Slate") to Color(0xFF1E2430),
                    NotebookPaperTint.NIGHT to (if (isBn) "নাইট" else "Night") to Color(0xFF0B0F17),
                )
                tints.forEach { (pair, swatchColor) ->
                    val (tint, title) = pair
                    val active = prefs.paperTint == tint
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdatePrefs(prefs.copy(paperTint = tint)) }
                            .padding(4.dp)
                            .testTag("paper_tint_${tint.name.lowercase()}"),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (active) 2.5.dp else 1.dp,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isBn) "নোট ফন্ট সাইজ" else "Note Font Size",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    NotebookFontScale.entries.forEach { scale ->
                        BoooqdFilterChip(
                            selected = prefs.fontScale == scale,
                            onClick = { onUpdatePrefs(prefs.copy(fontScale = scale)) },
                            label = { Text(scale.label) },
                        )
                    }
                }
            }

            SettingSwitchRow(
                title = if (isBn) "হোল্ড-টু-শেপ (অটো জ্যামিতি)" else "Hold-to-Shape Snapping",
                subtitle = if (isBn) "আঁকার পর থামলে নিখুঁত লাইন, বৃত্ত বা চতুর্ভুজ হবে" else "Hold briefly after drawing to snap clean geometry",
                checked = prefs.smartShapes,
                onCheckedChange = { onUpdatePrefs(prefs.copy(smartShapes = it)) },
            )
            SettingSwitchRow(
                title = if (isBn) "হাই কনট্রাস্ট পেপার" else "High Contrast Lines",
                subtitle = if (isBn) "গাইডলাইন ও গ্রিড আরও স্পষ্ট করে দেখান" else "Sharper ruling and grid visibility",
                checked = prefs.highContrast,
                onCheckedChange = { onUpdatePrefs(prefs.copy(highContrast = it)) },
            )
            SettingSwitchRow(
                title = if (isBn) "শুধুমাত্র স্টাইলাস ড্রয়িং" else "Stylus-Only Ink (Palm Rejection)",
                subtitle = if (isBn) "হাতের স্পর্শে ক্যানভাসে দাগ পড়া বন্ধ করুন" else "Ignore finger touch on ink canvas; fingers still scroll",
                checked = prefs.stylusOnly,
                onCheckedChange = { onUpdatePrefs(prefs.copy(stylusOnly = it)) },
            )
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Study Composer Dialog for adding structured Notes, Checklists, Formulas, or Voice Dictation cards.
 */
@Composable
fun NotebookNoteComposerDialog(
    initialText: String,
    lang: AppLang,
    onLaunchVoiceDictation: ((String) -> Unit) -> Unit,
    onConfirm: (text: String, isSticky: Boolean, tintArgb: Long, keyCard: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    var text by remember { mutableStateOf(initialText) }
    var isSticky by remember { mutableStateOf(true) }
    var keyCard by remember { mutableStateOf(false) }
    var selectedTint by remember { mutableLongStateOf(0xFFFEF3C7) }
    var showUnsavedWarning by remember { mutableStateOf(false) }

    val hasUnsavedChanges = text.trim() != initialText.trim() && text.isNotBlank()
    fun attemptDismiss() {
        if (hasUnsavedChanges) showUnsavedWarning = true else onDismiss()
    }

    AlertDialog(
        onDismissRequest = ::attemptDismiss,
        containerColor = glass.sheetBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(if (isBn) "নোট বা সূত্র যুক্ত করুন" else "Add Study Note Card")
                IconButton(
                    onClick = {
                        onLaunchVoiceDictation { spoken ->
                            text = if (text.isBlank()) spoken else "$text $spoken"
                        }
                    },
                    modifier = Modifier.testTag("note_voice_dictation_button"),
                ) {
                    Icon(
                        Icons.Outlined.Mic,
                        contentDescription = if (isBn) "ভয়েস টাইপিং" else "Voice dictation",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Study Templates strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    NotebookGeometry.STUDY_TEMPLATES.forEach { tpl ->
                        Surface(
                            onClick = {
                                text = tpl.prefix
                                selectedTint = tpl.tintArgb
                                if (tpl.labelEn == "Takeaway" || tpl.labelEn == "Key Formula") {
                                    keyCard = true
                                }
                            },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (isBn) tpl.labelBn else tpl.labelEn,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = {
                        Text(
                            if (isBn) "নোট, সূত্র বা '- [ ] কাজ' লিখুন..." else "Type notes, formula, or '- [ ] task'...",
                        )
                    },
                    minLines = 3,
                    maxLines = 7,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_composer_input"),
                )

                // Math Symbols Quick Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    NotebookGeometry.MATH_SYMBOLS.forEach { sym ->
                        Surface(
                            onClick = { text += sym },
                            shape = RoundedCornerShape(8.dp),
                            color = glass.pillBg,
                            border = boooqdGlassStroke(width = 0.75.dp),
                        ) {
                            Text(
                                text = sym,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                // Card style + Color tints
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoooqdFilterChip(
                        selected = isSticky,
                        onClick = { isSticky = !isSticky },
                        label = { Text(if (isBn) "স্টিকি কার্ড" else "Sticky") },
                    )
                    BoooqdFilterChip(
                        selected = keyCard,
                        onClick = { keyCard = !keyCard },
                        label = { Text(if (isBn) "গুরুত্বপূর্ণ" else "Key") },
                    )
                }

                if (isSticky) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0xFFFEF3C7L, 0xFFDCFCE7L, 0xFFDBEAFEL, 0xFFFCE7F3L, 0xFFEDE9FEL).forEach { tint ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(tint))
                                    .border(
                                        if (selectedTint == tint) 2.5.dp else 1.dp,
                                        if (selectedTint == tint) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        CircleShape,
                                    )
                                    .clickable { selectedTint = tint },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (text.isNotBlank()) onConfirm(text.trim(), isSticky, selectedTint, keyCard) },
                enabled = text.isNotBlank(),
                shape = androidx.compose.foundation.shape.CircleShape,
                modifier = Modifier.testTag("note_composer_save_button"),
            ) {
                Text(if (isBn) "সংরক্ষণ করুন" else "Add Card")
            }
        },
        dismissButton = {
            TextButton(onClick = ::attemptDismiss) {
                Text(if (isBn) "বাতিল" else "Cancel")
            }
        },
    )

    if (showUnsavedWarning) {
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.NOTE_COMPOSER,
            lang = lang,
            onKeepEditing = { showUnsavedWarning = false },
            onDiscard = {
                showUnsavedWarning = false
                onDismiss()
            },
            onSaveAndLeave = if (text.isNotBlank()) {
                {
                    showUnsavedWarning = false
                    onConfirm(text.trim(), isSticky, selectedTint, keyCard)
                }
            } else {
                null
            },
        )
    }
}

@Composable
fun NotebookExportDialog(
    pageIndex: Int,
    lang: AppLang,
    onExportPagePng: () -> Unit,
    onShareMarkdownGuide: () -> Unit,
    onCopyMarkdownGuide: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
        title = { Text(if (isBn) "নোটবুক এক্সপোর্ট করুন" else "Export Teacher Notebook") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { onExportPagePng(); onDismiss() },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.Image,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (isBn) "পাতা ${pageIndex + 1} এর 2x PNG শেয়ার করুন" else "Share Sheet ${pageIndex + 1} as HiDPI PNG",
                    )
                }
                OutlinedButton(
                    onClick = { onShareMarkdownGuide(); onDismiss() },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.Share,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (isBn) "সম্পূর্ণ স্টাডি গাইড (.md) শেয়ার" else "Share Full Study Guide (Markdown)")
                }
                OutlinedButton(
                    onClick = { onCopyMarkdownGuide(); onDismiss() },
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        Icons.Outlined.ContentCopy,
                        null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(if (isBn) "সব নোট কপি করুন" else "Copy All Notes to Clipboard")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "বন্ধ" else "Close")
            }
        },
    )
}

@Composable
fun ConfirmClearSheetDialog(
    pageIndex: Int,
    lang: AppLang,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
        title = { Text(if (isBn) "এই পাতার সব চিহ্ন মুছবেন?" else "Clear Sheet ${pageIndex + 1}?") },
        text = {
            Text(
                if (isBn) "পাতা ${pageIndex + 1}-এর সকল আঁকা ও নোট কার্ড মুছে যাবে। আনডু দিয়ে ফেরাতে পারবেন।"
                else "All sketches and note cards on Sheet ${pageIndex + 1} will be cleared (undoable).",
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(); onDismiss() },
                shape = androidx.compose.foundation.shape.CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) {
                Text(if (isBn) "পরিষ্কার করুন" else "Clear Sheet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isBn) "থাক" else "Cancel")
            }
        },
    )
}
