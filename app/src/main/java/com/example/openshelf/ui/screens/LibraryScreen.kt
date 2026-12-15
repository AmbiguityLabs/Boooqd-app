package com.example.openshelf.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.CollectionCardItem
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.viewmodel.OpenShelfUiState
import java.util.Locale

private data class LibraryTabSpec(
    val titleEn: String,
    val titleBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val count: Int,
)

@Composable
fun LibraryScreen(
    state: OpenShelfUiState,
    onSelectBook: (Book) -> Unit,
    onResumeReading: (ReadingProgress) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onCreateCollection: (String, String) -> Unit,
    onOpenLocalPdf: () -> Unit,
    onOpenUpload: () -> Unit,
    onClearHistory: () -> Unit,
) {
    val lang = state.prefs.lang
    val isBn = lang == AppLang.BN
    val bnDigits = state.useBnDigits
    val glass = LocalBoooqdGlass.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showCreateColDialog by remember { mutableStateOf(false) }
    var colScope by remember { mutableStateOf("all") } // all, mine, public
    var colKind by remember { mutableStateOf("all") }  // all, somogro, curated, series, reading_list

    val allCols = remember(state.localCollections, state.publicCollections) {
        state.localCollections + state.publicCollections
    }

    val tabs = listOf(
        LibraryTabSpec("Booklists", "বুকলিস্ট", Icons.Filled.CollectionsBookmark, Icons.Outlined.CollectionsBookmark, allCols.size),
        LibraryTabSpec("Bookmarks", "বুকমার্ক", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder, state.bookmarks.size),
        LibraryTabSpec("Reading", "চলমান পড়া", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, state.readingProgress.size),
        LibraryTabSpec("My Uploads", "আমার আপলোড", Icons.Filled.CloudUpload, Icons.Outlined.CloudUpload, state.myUploads.size),
        LibraryTabSpec("History", "ইতিহাস", Icons.Filled.History, Icons.Outlined.History, state.history.size),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Editorial Header + Device Local PDF + New Booklist Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (isBn) "আমার লাইব্রেরি" else "Library",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Surface(
                onClick = onOpenLocalPdf,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("library_open_local_pdf"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (isBn) "লোকাল PDF" else "Local PDF",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Surface(
                onClick = { showCreateColDialog = true },
                shape = CircleShape,
                color = glass.orbBg,
                border = BorderStroke(1.dp, glass.border),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("library_new_collection"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (isBn) "নতুন" else "New List",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Exact Liquid-Glass 5-Tab Capsule (`LibraryScreen.tsx`)
        Surface(
            shape = CircleShape,
            color = glass.barBg,
            border = BorderStroke(1.dp, glass.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEachIndexed { idx, spec ->
                    val active = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = CircleShape,
                        color = if (active) glass.lensBg else Color.Transparent,
                        border = if (active) BorderStroke(1.dp, glass.lensBorder) else null,
                        modifier = Modifier.testTag("library_tab_${spec.titleEn.lowercase(Locale.US).replace(' ', '_')}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (active) spec.selectedIcon else spec.unselectedIcon,
                                contentDescription = null,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (isBn) spec.titleBn else spec.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            if (spec.count > 0) {
                                Text(
                                    text = Formatters.digits(spec.count.toString(), bnDigits),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { BoooqdMotion.fadeThrough() },
            label = "library_tab_content",
            modifier = Modifier.weight(1f),
        ) { currentTab ->
            when (currentTab) {
            0 -> {
                // Booklists Tab with Scope + Kind Filter Pills
                val filteredCols = remember(allCols, colScope, colKind) {
                    allCols.filter { col ->
                        val scopeOk = when (colScope) {
                            "mine" -> col.isLocal
                            "public" -> !col.isLocal
                            else -> true
                        }
                        val kindNorm = col.kind.lowercase(Locale.US)
                        val kindOk = when (colKind) {
                            "all" -> true
                            "reading_list" -> kindNorm == "reading_list" || kindNorm == "personal"
                            else -> kindNorm == colKind
                        }
                        scopeOk && kindOk
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            "all" to (if (isBn) "সব" else "All"),
                            "mine" to (if (isBn) "আমার তালিকা" else "Mine"),
                            "public" to (if (isBn) "পাবলিক" else "Public"),
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = colScope == key,
                                onClick = { colScope = key },
                                label = { Text(label) },
                            )
                        }
                        listOf(
                            "somogro" to (if (isBn) "সমগ্র" else "Somogro"),
                            "curated" to (if (isBn) "নির্বাচিত" else "Curated"),
                            "series" to (if (isBn) "সিরিজ" else "Series"),
                        ).forEach { (key, label) ->
                            FilterChip(
                                selected = colKind == key,
                                onClick = { colKind = if (colKind == key) "all" else key },
                                label = { Text(label) },
                            )
                        }
                    }

                    if (filteredCols.isEmpty()) {
                        EmptyShelfPlaceholder(
                            icon = Icons.Outlined.CollectionsBookmark,
                            message = if (isBn) "এই ফিল্টারে কোনো বুকলিস্ট নেই।" else "No booklists match these filters.",
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 108.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(filteredCols, key = { "libcol_${it.id}" }) { col ->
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
            }
            1 -> {
                if (state.bookmarks.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Outlined.BookmarkBorder,
                        message = if (isBn) "কোনো বই এখনো বুকমার্ক করা হয়নি।" else "No bookmarked books yet.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.bookmarks, key = { "bm_${it.id}" }) { book ->
                            ShelfBookRow(book = book, lang = lang, useBnDigits = bnDigits, onClick = { onSelectBook(book) })
                        }
                    }
                }
            }
            2 -> {
                if (state.readingProgress.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Outlined.MenuBook,
                        message = if (isBn) "এখনো কোনো বই পড়া শুরু করেননি।" else "Start reading a book to track your progress here.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.readingProgress, key = { "rp_${it.bookId}" }) { prog ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onResumeReading(prog) },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    BookCoverVisual(
                                        book = Book(
                                            id = prog.bookId,
                                            title = prog.bookTitle,
                                            author = prog.bookAuthor,
                                            category = "",
                                            coverUrl = prog.coverUrl,
                                        ),
                                        modifier = Modifier.width(52.dp),
                                        cornerRadius = 7.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = prog.bookTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = prog.bookAuthor,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        LinearProgressIndicator(
                                            progress = { prog.fraction },
                                            strokeCap = StrokeCap.Round,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(CircleShape),
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        val pct = (prog.fraction * 100f).toInt()
                                        Text(
                                            text = if (isBn) {
                                                "পৃষ্ঠা ${Formatters.digits("${prog.lastPage + 1}", bnDigits)} / ${Formatters.digits("${prog.totalPages}", bnDigits)} (${Formatters.digits("$pct%", bnDigits)})"
                                            } else {
                                                "Page ${prog.lastPage + 1} of ${prog.totalPages} ($pct%)"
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
            }
            3 -> {
                if (state.myUploads.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = if (isBn) "আপনি এখনো কোনো বই আপলোড করেননি।" else "You haven't uploaded any books yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = onOpenUpload,
                                shape = CircleShape,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("library_empty_upload_cta"),
                            ) {
                                Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (isBn) "বই আপলোড করুন" else "Upload a Book")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.myUploads, key = { "myup_${it.id}" }) { book ->
                            UploadLibraryRow(
                                book = book,
                                isBn = isBn,
                                onClick = { onSelectBook(book) },
                            )
                        }
                    }
                }
            }
            else -> {
                if (state.history.isEmpty()) {
                    EmptyShelfPlaceholder(
                        icon = Icons.Outlined.History,
                        message = if (isBn) "সাম্প্রতিক কোনো পড়ার ইতিহাস নেই।" else "No reading history yet.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 108.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item(key = "clear_hist") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = onClearHistory) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (isBn) "ইতিহাস মুছুন" else "Clear history")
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
    }

    if (showCreateColDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateColDialog = false },
            title = { Text(if (isBn) "নতুন বুকলিস্ট তৈরি" else "Create Personal Booklist") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isBn) "তালিকার নাম" else "Booklist Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isBn) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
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
                    Text(if (isBn) "তৈরি করুন" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateColDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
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
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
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
                        if (isNotEmpty()) append(" · ")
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
private fun UploadLibraryRow(
    book: Book,
    isBn: Boolean,
    onClick: () -> Unit,
) {
    val statusText = when (book.status.lowercase(Locale.US)) {
        "approved" -> if (isBn) "অনুমোদিত" else "Approved"
        "rejected" -> if (isBn) "বাতিল" else "Rejected"
        else -> if (isBn) "অপেক্ষমান" else "Pending"
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BookCoverVisual(book = book, modifier = Modifier.width(52.dp), cornerRadius = 8.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(book.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(book.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(
                            imageVector = if (book.isPrivate) Icons.Filled.Lock else Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (book.isPrivate) (if (isBn) "প্রাইভেট" else "Private") else (if (isBn) "পাবলিক" else "Public"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyShelfPlaceholder(
    icon: ImageVector,
    message: String,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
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
