package com.example.openshelf.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private enum class RequestFilter { ACTIVE, FULFILLED, TOP, NEWEST }

fun normalizeExternalUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://", ignoreCase = true) || trimmed.startsWith("https://", ignoreCase = true)) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

fun openLinkInChrome(context: Context, rawUrl: String) {
    val normalized = normalizeExternalUrl(rawUrl)
    if (normalized.isBlank()) return
    val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return
    val chromeIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.android.chrome")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(chromeIntent)
    } catch (_: ActivityNotFoundException) {
        val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(fallback) }
    }
}

private fun persistReferenceImageLocally(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "request_refs").apply { mkdirs() }
        val ext = context.contentResolver.getType(uri)?.substringAfterLast('/')?.takeIf { it.length in 2..5 } ?: "jpg"
        val dest = File(dir, "ref_${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            dest.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        dest.toURI().toString()
    }.getOrNull()
}

private fun displayHost(url: String): String {
    val normalized = normalizeExternalUrl(url)
    return runCatching { Uri.parse(normalized).host?.removePrefix("www.") ?: normalized }
        .getOrDefault(normalized)
}

@Composable
fun RequestsScreen(
    state: OpenShelfUiState,
    onBack: () -> Unit,
    onToggleVote: (BookRequest) -> Unit,
    onFetchLinkMetadata: suspend (String) -> Result<OpenShelfApiClient.LinkMetadataResult>,
    onCreateRequest: (
        title: String,
        author: String,
        categoryId: Int?,
        note: String?,
        resourceLink: String?,
        customNiche: String?,
        coverUrl: String?,
        referenceImageUrls: List<String>,
    ) -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
    onOpenUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val isBn = state.prefs.lang == AppLang.BN
    val bnDigits = state.useBnDigits
    var filter by remember { mutableStateOf(RequestFilter.ACTIVE) }
    var showComposer by remember { mutableStateOf(false) }

    BackHandler(enabled = !showComposer, onBack = onBack)

    val openCount = remember(state.bookRequests) {
        state.bookRequests.count { !it.status.equals("fulfilled", true) && !it.status.equals("rejected", true) }
    }
    val fulfilledCount = remember(state.bookRequests) {
        state.bookRequests.count { it.status.equals("fulfilled", true) }
    }

    val filteredRequests = remember(state.bookRequests, filter) {
        val base = when (filter) {
            RequestFilter.ACTIVE -> state.bookRequests.filter {
                !it.status.equals("fulfilled", true) && !it.status.equals("rejected", true)
            }
            RequestFilter.FULFILLED -> state.bookRequests.filter { it.status.equals("fulfilled", true) }
            RequestFilter.TOP -> state.bookRequests.sortedByDescending { it.voteCount }
            RequestFilter.NEWEST -> state.bookRequests.sortedByDescending { it.createdAt }
        }
        base
    }

    val categoryById = remember(state.categories) {
        state.categories.associateBy({ it.id }, { it.name })
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Dedicated screen top bar
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("requests_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isBn) "ফিরে যান" else "Back",
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "বইয়ের অনুরোধ" else "Requests",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Button(
                        onClick = { showComposer = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("requests_new_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "নতুন" else "New", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Hero banner with exact requested copy: "easy upload resources to all"
                item(key = "requests_hero") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                                        ),
                                    ),
                                )
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "অনুরোধ ও লিংক" else "Links & Wishes",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "সবার জন্য সহজে রিসোর্স আপলোড করুন।"
                                        } else {
                                            "Easy upload resources to all."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                RequestStatPill(
                                    label = if (isBn) "চলমান" else "Open",
                                    value = Formatters.number(openCount, bnDigits),
                                    modifier = Modifier.weight(1f),
                                )
                                RequestStatPill(
                                    label = if (isBn) "পূরণ হয়েছে" else "Fulfilled",
                                    value = Formatters.number(fulfilledCount, bnDigits),
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = { showComposer = true },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("requests_hero_share_link"),
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "লিংক / অনুরোধ" else "Add Link",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        onBack()
                                        onOpenUpload()
                                    },
                                    shape = CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("requests_hero_upload"),
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "ফাইল আপলোড" else "Upload File",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Filter chips (no redundant inline search bar)
                item(key = "requests_filters") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                    ) {
                        val filters = listOf(
                            RequestFilter.ACTIVE to if (isBn) "চলমান" else "Active",
                            RequestFilter.FULFILLED to if (isBn) "পূরণ হয়েছে" else "Fulfilled",
                            RequestFilter.TOP to if (isBn) "সর্বোচ্চ ভোট" else "Top Voted",
                            RequestFilter.NEWEST to if (isBn) "নতুন" else "Newest",
                        )
                        filters.forEach { (id, label) ->
                            val selected = filter == id
                            FilterChip(
                                selected = selected,
                                onClick = { filter = id },
                                label = { Text(label, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }

                if (filteredRequests.isEmpty()) {
                    item(key = "requests_empty") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(28.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    text = if (isBn) "কোনো অনুরোধ নেই" else "No requests yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                FilledTonalButton(
                                    onClick = { showComposer = true },
                                    shape = CircleShape,
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "নতুন" else "Add")
                                }
                            }
                        }
                    }
                } else {
                    items(filteredRequests, key = { it.id }) { req ->
                        RequestFeedCard(
                            request = req,
                            nicheLabel = req.customNiche?.takeIf { it.isNotBlank() }
                                ?: req.categoryId?.let { categoryById[it] },
                            isVoted = req.id in state.votedRequestIds,
                            isBn = isBn,
                            bnDigits = bnDigits,
                            onVote = { onToggleVote(req) },
                            onOpenLink = { link -> openLinkInChrome(context, link) },
                            onOpenFulfilledBook = { bookId -> onOpenFulfilledBook(bookId) },
                        )
                    }
                }
            }
        }
    }

    if (showComposer) {
        RequestComposerDialog(
            isBn = isBn,
            onDismiss = { showComposer = false },
            onFetchLinkMetadata = onFetchLinkMetadata,
            onOpenInChrome = { link -> openLinkInChrome(context, link) },
            onSubmit = { title, author, note, resourceLink, customNiche, coverUrl, refs ->
                onCreateRequest(title, author, null, note, resourceLink, customNiche, coverUrl, refs)
                showComposer = false
            },
        )
    }
}

@Composable
private fun RequestStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun RequestFeedCard(
    request: BookRequest,
    nicheLabel: String?,
    isVoted: Boolean,
    isBn: Boolean,
    bnDigits: Boolean,
    onVote: () -> Unit,
    onOpenLink: (String) -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
) {
    val isFulfilled = request.status.equals("fulfilled", true)
    val thumbUrl = request.coverUrl ?: request.referenceImageUrls.firstOrNull()

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (isFulfilled) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("request_card_${request.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!thumbUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = thumbUrl,
                        contentDescription = request.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 60.dp, height = 82.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!nicheLabel.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = nicheLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                        if (isFulfilled) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = if (isBn) "পূরণ হয়েছে" else "Fulfilled",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = request.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (request.author.isNotBlank()) {
                        Text(
                            text = request.author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!request.note.isNullOrBlank()) {
                        Text(
                            text = request.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Upvote pill with accessible 48.dp touch target
                Surface(
                    onClick = onVote,
                    shape = RoundedCornerShape(14.dp),
                    color = if (isVoted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHighest
                    },
                    modifier = Modifier
                        .size(width = 52.dp, height = 56.dp)
                        .testTag("request_vote_${request.id}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (isVoted) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
                            contentDescription = if (isBn) "ভোট দিন" else "Upvote",
                            tint = if (isVoted) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = Formatters.number(request.voteCount, bnDigits),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isVoted) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                }
            }

            // Extra attached reference image strip
            if (request.referenceImageUrls.size > 1 || (request.coverUrl != null && request.referenceImageUrls.isNotEmpty())) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    request.referenceImageUrls.forEach { refUrl ->
                        AsyncImage(
                            model = refUrl,
                            contentDescription = if (isBn) "রেফারেন্স ছবি" else "Reference image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                        )
                    }
                }
            }

            val link = request.resourceLink?.takeIf { it.isNotBlank() }
            val fulfilledId = request.fulfilledBookId?.takeIf { it.isNotBlank() }
            if (link != null || fulfilledId != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (link != null) {
                        Surface(
                            onClick = { onOpenLink(link) },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("request_link_${request.id}"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = displayHost(link),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = if (isBn) "ক্রোমে খুলুন" else "Open in Chrome",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                    if (fulfilledId != null) {
                        FilledTonalButton(
                            onClick = { onOpenFulfilledBook(fulfilledId) },
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "বই খুলুন" else "Open Book")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestComposerDialog(
    isBn: Boolean,
    onDismiss: () -> Unit,
    onFetchLinkMetadata: suspend (String) -> Result<OpenShelfApiClient.LinkMetadataResult>,
    onOpenInChrome: (String) -> Unit,
    onSubmit: (
        title: String,
        author: String,
        note: String?,
        resourceLink: String?,
        customNiche: String?,
        coverUrl: String?,
        referenceImageUrls: List<String>,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var resourceLink by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var customNiche by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var previewCoverUrl by remember { mutableStateOf<String?>(null) }
    var fetchedImageUrls by remember { mutableStateOf<List<String>>(emptyList()) }
    var refImageUris by remember { mutableStateOf<List<Uri>>(emptyList()) }

    var isFetching by remember { mutableStateOf(false) }
    var fetchStatus by remember { mutableStateOf<String?>(null) }
    var fetchSucceeded by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(4),
    ) { uris ->
        if (uris.isNotEmpty()) {
            refImageUris = (refImageUris + uris).distinct().take(4)
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = if (isBn) "বন্ধ করুন" else "Close")
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "লিংক বা অনুরোধ" else "New Request",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "সবার জন্য সহজে রিসোর্স আপলোড করুন" else "Easy upload resources to all",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = {
                                val cleanTitle = title.trim().ifBlank {
                                    resourceLink.trim().takeIf { it.isNotEmpty() }?.let { displayHost(it) } ?: ""
                                }
                                if (cleanTitle.isBlank()) return@Button
                                val savedRefs = refImageUris.mapNotNull { uri ->
                                    persistReferenceImageLocally(context, uri)
                                }
                                val normalizedLink = normalizeExternalUrl(resourceLink).takeIf { it.isNotBlank() }
                                onSubmit(
                                    cleanTitle,
                                    author.trim(),
                                    note.trim().ifBlank { null },
                                    normalizedLink,
                                    customNiche.trim().ifBlank { null },
                                    previewCoverUrl,
                                    savedRefs,
                                )
                            },
                            enabled = title.trim().isNotEmpty() || resourceLink.trim().isNotEmpty(),
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("request_submit_button"),
                        ) {
                            Text(if (isBn) "জমা দিন" else "Submit", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp)
                        .navigationBarsPadding(),
                ) {
                    // Direct resource link section with auto-populate metadata
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(14.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    text = if (isBn) "রিসোর্স লিংক" else "Link",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            OutlinedTextField(
                                value = resourceLink,
                                onValueChange = {
                                    resourceLink = it
                                    fetchStatus = null
                                },
                                label = { Text(if (isBn) "URL" else "https://...") },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("request_link_input"),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Button(
                                    onClick = {
                                        val target = resourceLink.trim()
                                        if (target.isEmpty() || isFetching) return@Button
                                        isFetching = true
                                        fetchStatus = null
                                        scope.launch {
                                            val result = onFetchLinkMetadata(target)
                                            isFetching = false
                                            result.onSuccess { meta ->
                                                if (meta.title != null && title.isBlank()) title = meta.title
                                                if (meta.author != null && author.isBlank()) author = meta.author
                                                if (meta.description != null && note.isBlank()) note = meta.description
                                                val allImgs = meta.imageUrls.ifEmpty { listOfNotNull(meta.imageUrl) }
                                                fetchedImageUrls = allImgs
                                                previewCoverUrl = allImgs.firstOrNull()
                                                if (meta.siteName != null && customNiche.isBlank()) customNiche = meta.siteName
                                                fetchSucceeded = true
                                                fetchStatus = if (allImgs.isNotEmpty()) {
                                                    if (isBn) "${allImgs.size}টি ছবি পাওয়া গেছে — সঠিকটি বেছে নিন।"
                                                    else "Found ${allImgs.size} ${if (allImgs.size == 1) "photo" else "photos"} — tap to pick."
                                                } else {
                                                    if (isBn) "তথ্য যুক্ত হয়েছে।" else "Loaded."
                                                }
                                            }.onFailure {
                                                fetchSucceeded = false
                                                fetchStatus = if (isBn) "লোড হয়নি — নিজে লিখুন।" else "Couldn't load — fill manually."
                                            }
                                        }
                                    },
                                    enabled = resourceLink.isNotBlank() && !isFetching,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("request_fetch_meta_button"),
                                ) {
                                    if (isFetching) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    } else {
                                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "লোড" else "Fetch")
                                }
                                OutlinedButton(
                                    onClick = { onOpenInChrome(resourceLink) },
                                    enabled = resourceLink.isNotBlank(),
                                    shape = CircleShape,
                                    border = BorderStroke(
                                        1.dp,
                                        if (resourceLink.isNotBlank()) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("request_preview_chrome_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "ক্রোম" else "Chrome")
                                }
                            }
                            AnimatedVisibility(visible = fetchStatus != null) {
                                Text(
                                    text = fetchStatus.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (fetchSucceeded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }

                    // Fetched webpage image chooser (lets user pick the right photo if auto-pick mismatches)
                    if (fetchedImageUrls.isNotEmpty() || !previewCoverUrl.isNullOrBlank()) {
                        val displayImages = remember(fetchedImageUrls, previewCoverUrl) {
                            (listOfNotNull(previewCoverUrl) + fetchedImageUrls).distinct()
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("request_fetched_images_picker"),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = if (previewCoverUrl != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isBn) "ওয়েবপেজের ছবি (${displayImages.size})" else "Choose Photo (${displayImages.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                    if (previewCoverUrl != null) {
                                        TextButton(
                                            onClick = { previewCoverUrl = null },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(if (isBn) "বাদ দিন" else "Clear")
                                        }
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                ) {
                                    displayImages.forEachIndexed { idx, imgUrl ->
                                        val isSelected = imgUrl == previewCoverUrl
                                        Surface(
                                            onClick = {
                                                previewCoverUrl = if (isSelected) null else imgUrl
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                            border = BorderStroke(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                            ),
                                            modifier = Modifier
                                                .size(width = 76.dp, height = 102.dp)
                                                .testTag("request_fetched_img_$idx"),
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize()) {
                                                AsyncImage(
                                                    model = imgUrl,
                                                    contentDescription = if (isBn) "পাওয়া ছবি ${idx + 1}" else "Webpage photo ${idx + 1}",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                                if (isSelected) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .padding(5.dp)
                                                            .size(22.dp)
                                                            .clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.primary),
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = if (isBn) "নির্বাচিত" else "Selected",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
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
                    }

                    // Fully editable, unrestricted fields
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isBn) "শিরোনাম" else "Title") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_title_input"),
                    )

                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(if (isBn) "লেখক / উৎস" else "Author") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_author_input"),
                    )

                    // Free-form custom niche (NO predetermined niche chips)
                    OutlinedTextField(
                        value = customNiche,
                        onValueChange = { customNiche = it },
                        label = { Text(if (isBn) "নিশ / বিষয়" else "Niche") },
                        singleLine = true,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_niche_input"),
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isBn) "নোট" else "Notes") },
                        minLines = 2,
                        maxLines = 5,
                        colors = fieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_note_input"),
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Reference images via zero-permission Android Photo Picker
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (isBn) "ছবি (${refImageUris.size}/৪)" else "Images (${refImageUris.size}/4)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        OutlinedButton(
                            onClick = {
                                imagePicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = refImageUris.size < 4,
                            shape = CircleShape,
                            border = BorderStroke(
                                1.dp,
                                if (refImageUris.size < 4) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("request_attach_images_button"),
                        ) {
                            Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "যোগ" else "Add")
                        }
                    }

                    if (refImageUris.isNotEmpty()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            refImageUris.forEach { uri ->
                                Box(modifier = Modifier.size(84.dp)) {
                                    AsyncImage(
                                        model = uri,
                                        contentDescription = if (isBn) "সংযুক্ত ছবি" else "Attached image",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    )
                                    IconButton(
                                        onClick = { refImageUris = refImageUris.filterNot { it == uri } },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(48.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.72f)),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = if (isBn) "মুছুন" else "Remove image",
                                                tint = MaterialTheme.colorScheme.surface,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
