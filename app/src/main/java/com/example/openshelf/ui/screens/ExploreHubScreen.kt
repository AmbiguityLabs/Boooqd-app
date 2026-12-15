package com.example.openshelf.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

/**
 * OpenShelf Community Hub mirroring BookvoidBd's Hub menu:
 * - Tab 0: Demand (Community Book Requests & Upvoting)
 * - Tab 1: Collections / Somogro
 * - Tab 2: Authors Directory
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreHubScreen(
    state: OpenShelfUiState,
    onSelectSection: (Int) -> Unit,
    onToggleVote: (BookRequest) -> Unit,
    onCreateRequest: (String, String, Int?, String?) -> Unit,
    onOpenFulfilledBook: (String) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onSelectAuthor: (String) -> Unit,
) {
    val lang = state.prefs.lang
    val bnDigits = state.useBnDigits
    val tabIdx = state.activeHubSection.coerceIn(0, 2)
    var showRequestDialog by remember { mutableStateOf(false) }

    val tabs = if (lang == AppLang.BN) {
        listOf("চাহিদা", "বুকলিস্ট", "লেখক")
    } else {
        listOf("Requests", "Booklists", "Authors")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = tabIdx) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIdx == idx,
                    onClick = { onSelectSection(idx) },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (tabIdx) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "req_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (lang == AppLang.BN) "সর্বাধিক অনুরোধকৃত বই" else "Top Book Demands",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Button(
                                onClick = { showRequestDialog = true },
                                modifier = Modifier.testTag("demand_new_request_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (lang == AppLang.BN) "অনুরোধ" else "Request")
                            }
                        }
                    }

                    items(state.bookRequests, key = { "req_${it.id}" }) { req ->
                        val voted = state.votedRequestIds.contains(req.id)
                        val fulfilledId = req.fulfilledBookId?.takeIf { req.status == "fulfilled" && it.isNotBlank() }
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .then(
                                    if (fulfilledId != null) {
                                        Modifier.clickable { onOpenFulfilledBook(fulfilledId) }
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = { onToggleVote(req) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (voted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (voted) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier
                                        .width(54.dp)
                                        .testTag("vote_req_${req.id}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Upvote", modifier = Modifier.size(18.dp))
                                        Text(
                                            text = Formatters.number(req.voteCount, bnDigits),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(req.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(req.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (!req.note.isNullOrBlank()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(req.note, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (req.status == "fulfilled") {
                                        Spacer(Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (fulfilledId != null) {
                                                    if (lang == AppLang.BN) "লাইব্রেরিতে যুক্ত হয়েছে • বইটি দেখুন" else "Fulfilled • Tap to open book"
                                                } else {
                                                    if (lang == AppLang.BN) "লাইব্রেরিতে যুক্ত হয়েছে" else "Fulfilled"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.publicCollections, key = { "hubcol_${it.id}" }) { col ->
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
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(state.authors, key = { "hubauth_${it.name}" }) { author ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectAuthor(author.name) },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(author.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = "${Formatters.number(author.bookCount, bnDigits)} " +
                                            (if (lang == AppLang.BN) "টি বই" else "books") +
                                            " • ${Formatters.number(author.totalDownloads, bnDigits)} " +
                                            (if (lang == AppLang.BN) "ডাউনলোড" else "downloads"),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequestDialog) {
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text(if (lang == AppLang.BN) "নতুন বইয়ের অনুরোধ" else "Request a Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (lang == AppLang.BN) "বইয়ের নাম" else "Book Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = author,
                        onValueChange = { author = it },
                        label = { Text(if (lang == AppLang.BN) "লেখকের নাম" else "Author") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (lang == AppLang.BN) "মন্তব্য (ঐচ্ছিক)" else "Note (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateRequest(title, author, null, note.ifBlank { null })
                        showRequestDialog = false
                    },
                    enabled = title.isNotBlank() && author.isNotBlank(),
                ) {
                    Text(if (lang == AppLang.BN) "জমা দিন" else "Submit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) {
                    Text(if (lang == AppLang.BN) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
