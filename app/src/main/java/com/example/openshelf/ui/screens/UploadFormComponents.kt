package com.example.openshelf.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.engine.rust.RustCompressionMode
import com.example.engine.rust.RustCompressionProgress
import com.example.engine.rust.RustCompressionResult
import com.example.engine.rust.RustPdfTriageReport
import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.Category
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AnimatedStretchSwitch
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.ShimmerSweepText
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdPill
import com.example.openshelf.ui.theme.LocalBoooqdGlass

internal val UploadEditorialFieldShape = RoundedCornerShape(20.dp)

@Composable
internal fun uploadEditorialFieldColors(): TextFieldColors {
    val cs = MaterialTheme.colorScheme
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = cs.surface,
        unfocusedContainerColor = cs.surfaceVariant.copy(alpha = 0.24f),
        disabledContainerColor = cs.surfaceVariant.copy(alpha = 0.14f),
        focusedBorderColor = cs.primary,
        unfocusedBorderColor = cs.outlineVariant.copy(alpha = 0.65f),
        disabledBorderColor = cs.outlineVariant.copy(alpha = 0.35f),
    )
}

@Composable
internal fun DynamicAuthorSelectorSection(
    authorText: String,
    selectedAvatarUrl: String?,
    onAuthorSelected: (name: String, avatarUrl: String?) -> Unit,
    authors: List<AuthorSummary>,
    enabled: Boolean,
    isBn: Boolean,
) {
    val cleanQuery = authorText.trim()
    val exactMatch = remember(cleanQuery, authors) {
        if (cleanQuery.isBlank()) null
        else authors.firstOrNull { it.name.trim().equals(cleanQuery, ignoreCase = true) }
    }
    val activeAvatar = exactMatch?.avatarUrl ?: selectedAvatarUrl

    val filteredAuthors = remember(cleanQuery, authors) {
        if (cleanQuery.isBlank()) {
            authors.take(18)
        } else {
            authors
                .filter { it.name.contains(cleanQuery, ignoreCase = true) }
                .take(15)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = authorText,
            onValueChange = { raw ->
                val clipped = raw.take(80)
                val match = authors.firstOrNull { it.name.trim().equals(clipped.trim(), ignoreCase = true) }
                onAuthorSelected(clipped, match?.avatarUrl)
            },
            label = { Text(if (isBn) "লেখকের নাম (ঐচ্ছিক)" else "Author (Optional)") },
            placeholder = {
                Text(
                    if (isBn) "বিদ্যমান লেখক বাছুন বা নতুন লেখকের নাম লিখুন..."
                    else "Pick an existing author or type a new author...",
                )
            },
            leadingIcon = {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                ) {
                    if (!activeAvatar.isNullOrBlank()) {
                        AsyncImage(
                            model = activeAvatar,
                            contentDescription = cleanQuery.ifBlank { "Author" },
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape),
                        )
                    } else if (cleanQuery.isNotBlank()) {
                        Text(
                            text = cleanQuery.first().uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            trailingIcon = {
                if (authorText.isNotEmpty() && enabled) {
                    IconButton(
                        onClick = { onAuthorSelected("", null) },
                        modifier = Modifier.testTag("upload_clear_author_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = if (isBn) "মুছুন" else "Clear author",
                        )
                    }
                }
            },
            supportingText = {
                Text(
                    text = when {
                        exactMatch != null ->
                            if (isBn) "বিদ্যমান লেখক নির্বাচিত: ${exactMatch.name}"
                            else "Existing author selected: ${exactMatch.name}"
                        cleanQuery.length >= 2 ->
                            if (isBn) "নতুন লেখক \"$cleanQuery\" স্বয়ংক্রিয়ভাবে তৈরি হবে।"
                            else "New author \"$cleanQuery\" will be automatically created."
                        else ->
                            if (isBn) "তালিকা থেকে ছবি ও নামসহ লেখক বাছুন অথবা নতুন নাম লিখুন।"
                            else "Pick an existing author with photo below or type a new name."
                    },
                    color = if (exactMatch != null || cleanQuery.length >= 2) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            },
            singleLine = true,
            enabled = enabled,
            shape = UploadEditorialFieldShape,
            colors = uploadEditorialFieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_author_input"),
        )

        if (cleanQuery.length >= 2 && exactMatch == null) {
            BoooqdGlassSurface(
                onClick = { onAuthorSelected(cleanQuery, null) },
                enabled = enabled,
                shape = RoundedCornerShape(18.dp),
                tone = BoooqdGlassTone.SUBTLE,
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                borderWidth = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("upload_create_author_chip"),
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
                            "নতুন লেখক তৈরি হবে: \"$cleanQuery\""
                        } else {
                            "Auto-create new author: \"$cleanQuery\""
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        if (filteredAuthors.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("upload_author_suggestions"),
            ) {
                items(filteredAuthors.size, key = { idx -> "uauth_${idx}_${filteredAuthors[idx].name.lowercase()}" }) { idx ->
                    val item = filteredAuthors[idx]
                    val isSel = cleanQuery.equals(item.name.trim(), ignoreCase = true)
                    val cardAvatar = item.avatarUrl ?: item.previewCovers.firstOrNull { !it.isNullOrBlank() }
                    BoooqdGlassSurface(
                        onClick = { onAuthorSelected(item.name, item.avatarUrl ?: cardAvatar) },
                        enabled = enabled,
                        shape = CircleShape,
                        tone = if (isSel) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
                        borderColor = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        borderWidth = if (isSel) 1.4.dp else 0.75.dp,
                        modifier = Modifier.testTag("upload_author_chip_${HashtagUtils.toSafeAsciiSlug(item.name, "author")}"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                if (!cardAvatar.isNullOrBlank()) {
                                    AsyncImage(
                                        model = cardAvatar,
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Text(
                                        text = item.name.trim().firstOrNull()?.uppercase() ?: "?",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = item.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.bookCount > 0) {
                                    Text(
                                        text = if (isBn) "${item.bookCount}টি বই" else "${item.bookCount} books",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (isSel) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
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
            shape = UploadEditorialFieldShape,
            colors = uploadEditorialFieldColors(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("upload_niche_input"),
        )

        if (cleanQuery.length >= 2 && exactMatch == null) {
            BoooqdGlassSurface(
                onClick = { onNicheTextChange(cleanQuery) },
                enabled = enabled,
                shape = RoundedCornerShape(18.dp),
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
                items(filteredCategories.size, key = { idx -> "ucat_${idx}_${filteredCategories[idx].id}_${filteredCategories[idx].name}" }) { idx ->
                    val cat = filteredCategories[idx]
                    val isSel = cleanQuery.equals(cat.name, ignoreCase = true)
                    BoooqdFilterChip(
                        selected = isSel,
                        onClick = { onNicheTextChange(cat.name) },
                        enabled = enabled,
                        label = { Text(cat.name) },
                        modifier = Modifier.testTag("upload_niche_suggestion_${cat.slug}"),
                    )
                }
            }
        }
    }
}

private val HASHTAG_SPLIT_REGEX = Regex("""[\s,\n]+""")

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
                    val tokens = raw.split(HASHTAG_SPLIT_REGEX)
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
            shape = UploadEditorialFieldShape,
            colors = uploadEditorialFieldColors(),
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
                    BoooqdFilterChip(
                        selected = true,
                        onClick = { if (enabled) onRemoveHashtag(tag) },
                        enabled = enabled,
                        label = { Text("#$tag") },
                        trailingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "সরান" else "Remove #$tag",
                                modifier = Modifier.size(14.dp),
                            )
                        },
                        modifier = Modifier.testTag("upload_hashtag_chip_$tag"),
                    )
                }
            }
        }

        if (suggestedTags.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(suggestedTags.size, key = { idx -> "utag_${idx}_${suggestedTags[idx].id}_${suggestedTags[idx].slug}" }) { idx ->
                    val suggestion = suggestedTags[idx]
                    val norm = HashtagUtils.normalizeTagName(suggestion.name)
                    BoooqdFilterChip(
                        selected = false,
                        onClick = {
                            onAddHashtag(norm)
                            onHashtagInputChange("")
                        },
                        enabled = enabled,
                        label = { Text("#$norm") },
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
    publishedDateText: String = "",
    onPublishedDateChange: (String) -> Unit = {},
    editionNumberText: String = "",
    onEditionNumberChange: (String) -> Unit = {},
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
                BoooqdFilterChip(
                    selected = isSel,
                    onClick = { onLanguageChange(code) },
                    enabled = enabled,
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
                shape = UploadEditorialFieldShape,
                colors = uploadEditorialFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = enabled,
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = editionLabel,
                onValueChange = onEditionLabelChange,
                label = { Text(if (isBn) "সংস্করণ" else "Edition") },
                singleLine = true,
                shape = UploadEditorialFieldShape,
                colors = uploadEditorialFieldColors(),
                enabled = enabled,
                modifier = Modifier.weight(1.4f),
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = editionNumberText,
                onValueChange = { onEditionNumberChange(it.filter(Char::isDigit).take(3)) },
                label = { Text(if (isBn) "সংস্করণ নং" else "Edition #") },
                singleLine = true,
                shape = UploadEditorialFieldShape,
                colors = uploadEditorialFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                enabled = enabled,
                modifier = Modifier
                    .weight(1f)
                    .testTag("upload_edition_number_input"),
            )
            OutlinedTextField(
                value = publishedDateText,
                onValueChange = { onPublishedDateChange(it.take(10)) },
                label = { Text(if (isBn) "তারিখ" else "Pub Date") },
                placeholder = { Text("YYYY-MM-DD") },
                singleLine = true,
                shape = UploadEditorialFieldShape,
                colors = uploadEditorialFieldColors(),
                enabled = enabled,
                modifier = Modifier
                    .weight(1.4f)
                    .testTag("upload_published_date_input"),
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
                BoooqdFilterChip(
                    selected = optimizationMode == RustCompressionMode.MRC_VISUALLY_LOSSLESS,
                    onClick = { onOptimizationModeChange(RustCompressionMode.MRC_VISUALLY_LOSSLESS) },
                    enabled = enabled && !isOptimizingPdf,
                    label = { Text(if (isBn) "ভিজ্যুয়াল লসলেস (MRC)" else "Visually Lossless") },
                )
                BoooqdFilterChip(
                    selected = optimizationMode == RustCompressionMode.ZERO_LOSS_STRICT,
                    onClick = { onOptimizationModeChange(RustCompressionMode.ZERO_LOSS_STRICT) },
                    enabled = enabled && !isOptimizingPdf,
                    label = { Text(if (isBn) "১০০% লসলেস" else "Zero-Loss") },
                )
                BoooqdFilterChip(
                    selected = optimizationMode == RustCompressionMode.HYBRID_SMART,
                    onClick = { onOptimizationModeChange(RustCompressionMode.HYBRID_SMART) },
                    enabled = enabled && !isOptimizingPdf,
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
                    shape = RoundedCornerShape(18.dp),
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
                    shape = RoundedCornerShape(18.dp),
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
    BoooqdPill(label = label)
}

@Composable
internal fun ExistingDatabaseBookCard(
    book: Book,
    currentUserId: String?,
    lang: AppLang,
    useBnDigits: Boolean,
    onReadNow: () -> Unit,
    onOpenDetails: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "upload_existing_book",
) {
    val isBn = lang == AppLang.BN
    val primaryColor = MaterialTheme.colorScheme.primary

    val catalogSection = when {
        book.isPrivate -> if (isBn) "প্রাইভেট শেলফ (লাইব্রেরি)" else "Private Shelf (Library)"
        book.status.equals("pending", ignoreCase = true) ->
            if (isBn) "অনুমোদনের অপেক্ষায় (আপনার আপলোড)" else "Pending Review Queue"
        book.status.equals("rejected", ignoreCase = true) ->
            if (isBn) "প্রত্যাখ্যাত তালিকা" else "Rejected Archive"
        else -> if (isBn) "পাবলিক লাইব্রেরি" else "Public Library"
    }
    val categoryPart = book.category.trim().takeIf { it.isNotBlank() }
    val ownerPart = if (!currentUserId.isNullOrBlank() && book.uploaderId == currentUserId) {
        if (isBn) "আপনার আপলোড" else "Your Uploads"
    } else null

    val locationPath = buildString {
        append(catalogSection)
        if (categoryPart != null) {
            append(" › ")
            append(categoryPart)
        }
        if (ownerPart != null) {
            append(" • ")
            append(ownerPart)
        }
    }

    val metaSummary = buildList {
        book.pages?.takeIf { it > 0 }?.let { pages ->
            val p = Formatters.digits(pages.toString(), useBnDigits)
            add(if (isBn) "$p পৃষ্ঠা" else "$p pages")
        }
        if (book.sizeBytes > 0L) {
            add(Formatters.fileSize(book.sizeBytes, useBnDigits))
        }
        if (book.language.isNotBlank()) {
            add(Formatters.langLabel(book.language, lang))
        }
    }.joinToString(" • ")

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = primaryColor.copy(alpha = 0.45f),
        borderWidth = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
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
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = primaryColor,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isBn) "বইটি ইতিমধ্যেই ডাটাবেসে রয়েছে" else "Already Available in Database",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                BookCoverVisual(
                    book = book,
                    cornerRadius = 10.dp,
                    useBnDigits = useBnDigits,
                    modifier = Modifier.width(58.dp),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = book.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (book.author.isNotBlank()) {
                        Text(
                            text = book.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (metaSummary.isNotBlank()) {
                        Text(
                            text = metaSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_location"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = if (isBn) "ডাটাবেস অবস্থান" else "Where it is",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        )
                        Text(
                            text = locationPath,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onReadNow,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_read_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "এখনই পড়ুন" else "Read Now",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = onOpenDetails,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_open_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) "বিস্তারিত" else "Open Book",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

