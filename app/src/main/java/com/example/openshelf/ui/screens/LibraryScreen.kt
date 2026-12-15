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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.viewmodel.OpenShelfUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    state: OpenShelfUiState,
    onSelectBook: (Book) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onOpenLocalPdf: () -> Unit,
    onClearHistory: () -> Unit,
) {
    val lang = state.prefs.lang
    val bnDigits = state.useBnDigits
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateColDialog by remember { mutableStateOf(false) }

    val tabs = if (lang == AppLang.BN) {
        listOf("বুকমার্ক", "চলমান পড়া", "বুকলিস্ট", "ইতিহাস")
    } else {
        listOf("Bookmarks", "Reading", "Booklists", "History")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick action bar: Open Local PDF from device via zero-permission SAF
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onOpenLocalPdf,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("library_open_local_pdf"),
            ) {
                Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (lang == AppLang.BN) "ফোন থেকে PDF পড়ুন" else "Open Local PDF")
            }
            OutlinedButton(
                onClick = { showCreateColDialog = true },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("library_new_collection"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (lang == AppLang.BN) "নতুন তালিকা" else "New List")
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        when (selectedTab) {
            0 -> {
                if (state.bookmarks.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Rounded.Bookmark,
                        message = if (lang == AppLang.BN) "কোনো বই এখনো বুকমার্ক করা হয়নি।" else "No bookmarked books yet.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.bookmarks, key = { "bm_${it.id}" }) { book ->
                            ShelfBookRow(book = book, lang = lang, useBnDigits = bnDigits, onClick = { onSelectBook(book) })
                        }
                    }
                }
            }
            1 -> {
                if (state.readingProgress.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Rounded.MenuBook,
                        message = if (lang == AppLang.BN) "এখনো কোনো বই পড়া শুরু করেননি।" else "Start reading a book to track your progress here.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.readingProgress, key = { "rp_${it.bookId}" }) { prog ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onResumeReading(prog) },
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(prog.bookTitle, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(prog.bookAuthor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { prog.fraction },
                                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (lang == AppLang.BN) {
                                            "পৃষ্ঠা ${Formatters.digits("${prog.lastPage + 1}", bnDigits)} / ${Formatters.digits("${prog.totalPages}", bnDigits)}"
                                        } else {
                                            "Page ${prog.lastPage + 1} of ${prog.totalPages}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val allCols = state.localCollections + state.publicCollections
                if (allCols.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Rounded.Bookmark,
                        message = if (lang == AppLang.BN) "কোনো বুকলিস্ট পাওয়া যায়নি।" else "No booklists yet.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(allCols, key = { "libcol_${it.id}" }) { col ->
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
            }
            else -> {
                if (state.history.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Rounded.MenuBook,
                        message = if (lang == AppLang.BN) "সাম্প্রতিক কোনো পড়ার ইতিহাস নেই।" else "No reading history yet.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "clear_hist") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = onClearHistory) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (lang == AppLang.BN) "ইতিহাস মুছুন" else "Clear history")
                                }
                            }
                        }
                        items(state.history, key = { "hist_${it.id}" }) { book ->
                            ShelfBookRow(book = book, lang = lang, useBnDigits = bnDigits, onClick = { onSelectBook(book) })
                        }
                    }
                }
            }
        }
    }

    if (showCreateColDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateColDialog = false },
            title = { Text(if (lang == AppLang.BN) "নতুন বুকলিস্ট তৈরি" else "Create Personal Booklist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (lang == AppLang.BN) "তালিকার নাম" else "Booklist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (lang == AppLang.BN) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCollection(name, desc)
                        showCreateColDialog = false
                    },
                    enabled = name.trim().isNotEmpty(),
                ) {
                    Text(if (lang == AppLang.BN) "তৈরি করুন" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateColDialog = false }) {
                    Text(if (lang == AppLang.BN) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun ShelfBookRow(
    book: Book,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverVisual(book = book, modifier = Modifier.width(52.dp), cornerRadius = 8.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                val meta = buildString {
                    if (book.category.isNotBlank()) append(book.category)
                    val sz = Formatters.fileSize(book.sizeBytes, useBnDigits)
                    if (sz.isNotEmpty()) {
                        if (isNotEmpty()) append(" • ")
                        append(sz)
                    }
                    if (isEmpty()) append(Formatters.langLabel(book.language, lang))
                }
                Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun EmptyShelfPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
