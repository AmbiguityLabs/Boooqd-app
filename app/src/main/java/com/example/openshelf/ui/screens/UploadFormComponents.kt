package com.example.openshelf.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.engine.rust.RustCompressionMode
import com.example.engine.rust.RustCompressionProgress
import com.example.engine.rust.RustCompressionResult
import com.example.engine.rust.RustPdfTriageReport
import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.Category
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdChipBorder

@Composable
internal fun DynamicNicheSelectorSection(
    nicheText: String,
    onNicheTextChange: (String) -> Unit,
    categories: List<Category>,
    isError: Boolean,
    enabled: Boolean,
    isBn: Boolean,
) {
    val glass = LocalBoooqdGlass.current
    val cleanQuery = HashtagUtils.normalizeNicheName(nicheText)

    val exactMatch = remember(cleanQuery, categories) {
        if (cleanQuery.isBlank()) null
        else categories.firstOrNull { it.name.equals(cleanQuery, ignoreCase = true) }
    }

    val filteredCategories = remember(cleanQuery, categories) {
        if (cleanQuery.isBlank()) {
            categories.take(14)
        } else {
            categories
                .filter { it.name.contains(cleanQuery, ignoreCase = true) }
                .take(12)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = nicheText,
            onValueChange = { onNicheTextChange(it.take(80)) },
            label = { Text(if (isBn) "ক্যাটাগরি বা নিশ *" else "Category or Niche *") },
            placeholder = {
                Text(
                    if (isBn) "যেকোনো ক্যাটাগরি বা নতুন নিশ লিখুন..."
                    else "Type or pick any category / niche...",
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Category,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            trailingIcon = {
                if (nicheText.isNotEmpty() && enabled) {
                    IconButton(
                        onClick = { onNicheTextChange("") },
                        modifier = Modifier.testTag("upload_clear_niche_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = if (isBn) "মুছুন" else "Clear niche",
                        )
                    }
                }
            },
            supportingText = {
                Text(
                    text = when {
                        exactMatch != null ->
                            if (isBn) "বিদ্যমান ক্যাটাগরি নির্বাচিত: ${exactMatch.name}"
                            else "Existing niche selected: ${exactMatch.name}"
                        cleanQuery.length >= 2 ->
                            if (isBn) "নতুন নিশ \"$cleanQuery\" ডাটাবেসে যোগ হয়ে বইটি সেখানে সংরক্ষিত হবে।"
                            else "New niche \"$cleanQuery\" will be registered and assigned to this book."
                        else ->
                            if (isBn) "তালিকা থেকে বাছুন অথবা নিজের মতো নতুন নিশ লিখুন।"
                            else "Pick from existing niches or type your own new niche."
                    },
                    color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            isError = isError,
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_niche_input"),
        )

        if (cleanQuery.length >= 2 && exactMatch == null) {
            BoooqdGlassSurface(
                onClick = { onNicheTextChange(cleanQuery) },
                enabled = enabled,
                shape = RoundedCornerShape(14.dp),
                tone = BoooqdGlassTone.SUBTLE,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                borderWidth = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_create_niche_chip"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (isBn) {
                            "নতুন নিশ তৈরি হবে: \"$cleanQuery\""
                        } else {
                            "Create new niche: \"$cleanQuery\""
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (filteredCategories.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filteredCategories, key = { "${it.id}_${it.name}" }) { cat ->
                    val isSel = cleanQuery.equals(cat.name, ignoreCase = true)
                    FilterChip(
                        selected = isSel,
                        onClick = { onNicheTextChange(cat.name) },
                        enabled = enabled,
                        border = boooqdChipBorder(selected = isSel, enabled = enabled),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = { Text(cat.name) },
                        modifier = Modifier.testTag("upload_niche_suggestion_${cat.slug}"),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DynamicHashtagSelectorSection(
    hashtagInput: String,
    onHashtagInputChange: (String) -> Unit,
    hashtags: List<String>,
    onAddHashtag: (String) -> Unit,
    onRemoveHashtag: (String) -> Unit,
    availableTags: List<BookTag>,
    enabled: Boolean,
    isBn: Boolean,
) {
    val glass = LocalBoooqdGlass.current
    val existingLower = remember(hashtags) { hashtags.map { it.lowercase() }.toSet() }
    val cleanQuery = remember(hashtagInput) { HashtagUtils.normalizeTagName(hashtagInput) }

    val suggestedTags = remember(cleanQuery, availableTags, existingLower) {
        availableTags
            .filter { tag ->
                val norm = HashtagUtils.normalizeTagName(tag.name)
                norm.isNotEmpty() &&
                    norm.lowercase() !in existingLower &&
                    (cleanQuery.isBlank() || norm.contains(cleanQuery, ignoreCase = true))
            }
            .take(10)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = hashtagInput,
            onValueChange = { raw ->
                if (raw.endsWith(" ") || raw.endsWith(",") || raw.endsWith("\n")) {
                    val tokens = raw.split(Regex("""[\s,\n]+"""))
                    tokens.forEach { tok ->
                        val cleaned = HashtagUtils.normalizeTagName(tok)
                        if (cleaned.isNotEmpty()) onAddHashtag(cleaned)
                    }
                    onHashtagInputChange("")
                } else {
                    onHashtagInputChange(raw.take(50))
                }
            },
            label = { Text(if (isBn) "হ্যাশট্যাগ (ঐচ্ছিক)" else "Hashtags (Optional)") },
            placeholder = {
                Text(
                    if (isBn) "#গল্প #উপন্যাস #প্রোগ্রামিং (স্পেস বা কমা দিয়ে যোগ করুন)"
                    else "#fiction #notes #science (space or comma to add)",
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Tag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            },
            trailingIcon = {
                if (cleanQuery.isNotEmpty() && enabled) {
                    IconButton(
                        onClick = {
                            onAddHashtag(cleanQuery)
                            onHashtagInputChange("")
                        },
                        modifier = Modifier.testTag("upload_add_hashtag_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = if (isBn) "হ্যাশট্যাগ যোগ করুন" else "Add hashtag",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            },
            singleLine = true,
            enabled = enabled,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (cleanQuery.isNotEmpty()) {
                        onAddHashtag(cleanQuery)
                        onHashtagInputChange("")
                    }
                },
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_hashtag_input"),
        )

        if (hashtags.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                hashtags.forEach { tag ->
                    InputChip(
                        selected = true,
                        onClick = { if (enabled) onRemoveHashtag(tag) },
                        enabled = enabled,
                        label = { Text("#$tag") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "সরান" else "Remove #$tag",
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        colors = InputChipDefaults.inputChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("upload_hashtag_chip_$tag"),
                    )
                }
            }
        }

        if (suggestedTags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestedTags, key = { "${it.id}_${it.slug}" }) { suggestion ->
                    val norm = HashtagUtils.normalizeTagName(suggestion.name)
                    AssistChip(
                        onClick = {
                            onAddHashtag(norm)
                            onHashtagInputChange("")
                        },
                        enabled = enabled,
                        label = { Text("#$norm") },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = glass.orbBg,
                        ),
                        border = boooqdChipBorder(selected = false, enabled = enabled),
                    )
                }
            }
        }
    }
}

@Composable
internal fun UploadMoreOptionsContent(
    language: String,
    onLanguageChange: (String) -> Unit,
    isPrivate: Boolean,
    onPrivateChange: (Boolean) -> Unit,
    publishedYearText: String,
    onPublishedYearChange: (String) -> Unit,
    editionLabel: String,
    onEditionLabelChange: (String) -> Unit,
    triage: RustPdfTriageReport?,
    optimizationMode: RustCompressionMode,
    onOptimizationModeChange: (RustCompressionMode) -> Unit,
    isOptimizingPdf: Boolean,
    optimizeProgress: RustCompressionProgress?,
    optimizedResult: RustCompressionResult?,
    onRunOptimization: () -> Unit,
    lang: AppLang,
    useBnDigits: Boolean,
    enabled: Boolean,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = if (isBn) "বইয়ের ভাষা" else "Book Language",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
        val langs = listOf("bn", "en", "ar", "hi", "ur")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(langs) { code ->
                val isSel = language == code
                FilterChip(
                    selected = isSel,
                    onClick = { onLanguageChange(code) },
                    enabled = enabled,
                    border = boooqdChipBorder(selected = isSel, enabled = enabled),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = glass.orbBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    label = { Text(Formatters.langLabel(code, lang)) },
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Icon(
                    imageVector = if (isPrivate) Icons.Filled.Lock else Icons.Outlined.LockOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text(
                        text = if (isBn) "প্রাইভেট আপলোড" else "Keep Private",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (isBn) "শুধুমাত্র আপনার নিজের লাইব্রেরিতে দেখা যাবে"
                        else "Visible only to you in your personal shelf",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            AnimatedStretchSwitch(
                checked = isPrivate,
                onCheckedChange = { if (enabled) onPrivateChange(it) },
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = publishedYearText,
                onValueChange = { onPublishedYearChange(it.filter(Char::isDigit).take(4)) },
                label = { Text(if (isBn) "প্রকাশকাল" else "Year") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = editionLabel,
                onValueChange = onEditionLabelChange,
                label = { Text(if (isBn) "সংস্করণ" else "Edition") },
                singleLine = true,
                enabled = enabled,
                modifier = Modifier.weight(1.4f),
            )
        }

        if (triage != null) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Outlined.Memory,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "স্মার্ট PDF অপটিমাইজেশন" else "Smart PDF Optimization",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBn) "মান অক্ষুণ্ণ রেখে ফাইলের আকার ছোট করুন"
                        else "Reduce file size without losing reading clarity",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TriageBadgePill(
                    label = "${Formatters.number(triage.objectCount, useBnDigits)} ${if (isBn) "অবজেক্ট" else "objs"}",
                )
                if (triage.vectorPages > 0) {
                    TriageBadgePill("${Formatters.number(triage.vectorPages, useBnDigits)} Vector")
                }
                if (triage.bwScanPages > 0) {
                    TriageBadgePill("${Formatters.number(triage.bwScanPages, useBnDigits)} B&W Scan")
                }
                if (triage.colorScanPages > 0) {
                    TriageBadgePill("${Formatters.number(triage.colorScanPages, useBnDigits)} Color")
                }
                if (triage.duplicateStreamsFound > 0) {
                    TriageBadgePill("${Formatters.number(triage.duplicateStreamsFound, useBnDigits)} Dup")
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS,
                    onClick = { onOptimizationModeChange(RustCompressionMode.MRC_VISUALLY_LOSSLESS) },
                    enabled = enabled && !isOptimizingPdf,
                    border = boooqdChipBorder(
                        selected = optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS,
                        enabled = enabled && !isOptimizingPdf,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = glass.orbBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    label = { Text(if (isBn) "ভিজ্যুয়াল লসলেস (MRC)" else "Visually Lossless") },
                )
                FilterChip(
                    selected = optimizationMode == RustCompressionMode.ZERO_LOSS_STRICT,
                    onClick = { onOptimizationModeChange(RustCompressionMode.ZERO_LOSS_STRICT) },
                    enabled = enabled && !isOptimizingPdf,
                    border = boooqdChipBorder(
                        selected = optimizationMode == RustCompressionMode.ZERO_LOSS_STRICT,
                        enabled = enabled && !isOptimizingPdf,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = glass.orbBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    label = { Text(if (isBn) "১০০% লসলেস" else "Zero-Loss") },
                )
                FilterChip(
                    selected = optimizationMode == RustCompressionMode.HYBRID_SMART,
                    onClick = { onOptimizationModeChange(RustCompressionMode.HYBRID_SMART) },
                    enabled = enabled && !isOptimizingPdf,
                    border = boooqdChipBorder(
                        selected = optimizationMode == RustCompressionMode.HYBRID_SMART,
                        enabled = enabled && !isOptimizingPdf,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = glass.orbBg,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    label = { Text(if (isBn) "হাইব্রিড স্মার্ট" else "Hybrid Smart") },
                )
            }

            if (isOptimizingPdf) {
                M3ExpressiveLinearProgress(
                    progress = { (optimizeProgress?.progressFraction ?: 0.1f).coerceIn(0.05f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
                ShimmerSweepText(
                    text = optimizeProgress?.currentDetail
                        ?: if (isBn) "PDF অপটিমাইজ হচ্ছে..." else "Optimizing your PDF...",
                    style = MaterialTheme.typography.labelSmall,
                    baseColor = MaterialTheme.colorScheme.primary,
                    highlightColor = MaterialTheme.colorScheme.tertiary,
                )
            } else if (optimizedResult != null) {
                val saved = (optimizedResult.originalBytes - optimizedResult.compressedBytes).coerceAtLeast(0L)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedSuccessCheck(
                            visible = true,
                            size = 24.dp,
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = if (saved > 0L) {
                                if (isBn) "অপটিমাইজ সম্পন্ন • সাশ্রয় ${Formatters.fileSize(saved, useBnDigits)}"
                                else "Optimized • Saved ${Formatters.fileSize(saved, useBnDigits)}"
                            } else {
                                if (isBn) "ফাইলটি আগে থেকেই অপটিমাল"
                                else "File is already optimal"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onRunOptimization,
                    enabled = enabled,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upload_optimize_pdf_button"),
                ) {
                    Icon(
                        Icons.Outlined.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (isBn) "PDF অপটিমাইজ করুন" else "Optimize PDF")
                }
            }
        }
    }
}

@Composable
internal fun TriageBadgePill(label: String) {
    Surface(
        shape = CircleShape,
        color = LocalBoooqdGlass.current.pillBg,
        border = BorderStroke(0.75.dp, LocalBoooqdGlass.current.border),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}
