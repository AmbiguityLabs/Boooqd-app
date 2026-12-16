package com.example.openshelf.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun BooklistMultiAssignDialog(
    initialBook: Book? = null,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book> = emptyList(),
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    lang: AppLang,
    useBnDigits: Boolean,
    preselectedCollectionId: String? = null,
    onToggleBooksInCollection: (collectionId: String, books: List<Book>) -> Unit,
    onCreateCollectionWithBooks: (name: String, books: List<Book>) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val celebration = LocalBoooqdCelebration.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val selectedBooks = remember(initialBook?.id) {
        mutableStateListOf<Book>().apply {
            initialBook?.let { add(it) }
        }
    }
    var newPlaylistName by remember { mutableStateOf("") }
    var bookFilterQuery by remember { mutableStateOf("") }
    var showOnlyUnlisted by remember { mutableStateOf(false) }
    var missingSelectionShake by remember { mutableIntStateOf(0) }

    val booksInAnyListIds = remember(localCollections) {
        BooklistAssignmentLogic.booksInAnyListIds(localCollections)
    }
    val orderedCollections = remember(localCollections, preselectedCollectionId) {
        if (preselectedCollectionId.isNullOrBlank()) {
            localCollections
        } else {
            val top = localCollections.filter { it.id == preselectedCollectionId }
            val rest = localCollections.filterNot { it.id == preselectedCollectionId }
            top + rest
        }
    }

    val authorGroupBookIds = remember(userCreatedAuthorGroups) {
        userCreatedAuthorGroups.flatMap { it.books }.map { it.id }.toSet()
    }
    val allExtraPickBooks = remember(candidateBooks, initialBook, authorGroupBookIds) {
        val merged = LinkedHashMap<String, Book>()
        initialBook?.let { merged[it.id] = it }
        candidateBooks.forEach { merged.putIfAbsent(it.id, it) }
        merged.values.filterNot { it.id in authorGroupBookIds }
    }
    val filteredPickBooks = remember(allExtraPickBooks, bookFilterQuery, showOnlyUnlisted, booksInAnyListIds) {
        val q = bookFilterQuery.trim().lowercase(Locale.US)
        allExtraPickBooks.filter { b ->
            val matchesUnlisted = !showOnlyUnlisted || !booksInAnyListIds.contains(b.id)
            val matchesQuery = q.isEmpty() ||
                b.title.lowercase(Locale.US).contains(q) ||
                b.author.lowercase(Locale.US).contains(q) ||
                b.category.lowercase(Locale.US).contains(q)
            matchesUnlisted && matchesQuery
        }.take(40)
    }

    val selectedList = selectedBooks.toList()
    val selectedIds = selectedList.map { it.id }.toSet()

    fun toggleBookSelection(book: Book) {
        val idx = selectedBooks.indexOfFirst { it.id == book.id }
        if (idx >= 0) {
            selectedBooks.removeAt(idx)
        } else {
            selectedBooks.add(book)
            if (!booksInAnyListIds.contains(book.id)) {
                scope.launch {
                    listState.animateScrollToItem(1)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = glass.sheetBg,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlaylistAdd,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to Booklists",
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        text = {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 0: Selected books summary tray (supports 1 or multiple selected books)
                item(key = "selected_books_tray") {
                    val newBooksCount = selectedList.count { !booksInAnyListIds.contains(it.id) }
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        modifier = Modifier
                            .fillMaxWidth()
                            .boooqdErrorShake(missingSelectionShake)
                            .testTag("booklist_selected_tray"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = if (selectedList.isEmpty()) {
                                        if (isBn) "নিচ থেকে এক বা একাধিক বই বাছাই করুন" else "Select one or more books below"
                                    } else if (selectedList.size == 1) {
                                        val isNew = newBooksCount == 1
                                        if (isNew) {
                                            if (isBn) "নতুন বই — নিচের কোন কোন লিস্টে রাখবেন বাছাই করুন" else "New book — pick which lists to include it in"
                                        } else {
                                            if (isBn) "১টি নির্বাচিত বই (একাধিক লিস্টে রাখা যাবে)" else "1 selected book (can belong to multiple lists)"
                                        }
                                    } else {
                                        if (isBn) {
                                            "${Formatters.number(selectedList.size, useBnDigits)}টি বই একসাথে নির্বাচিত"
                                        } else {
                                            "${selectedList.size} books selected together"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selectedList.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selectedList.size > 1) {
                                    TextButton(
                                        onClick = { selectedBooks.clear() },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("booklist_clear_selection"),
                                    ) {
                                        Text(
                                            text = if (isBn) "সব মুছুন" else "Clear",
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }

                            if (selectedList.size == 1) {
                                val sole = selectedList.first()
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    BookCoverVisual(
                                        book = sole,
                                        modifier = Modifier.width(34.dp),
                                        cornerRadius = 5.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sole.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = sole.author,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (!booksInAnyListIds.contains(sole.id)) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                        ) {
                                            Text(
                                                text = if (isBn) "নতুন" else "New",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                    }
                                }
                            } else if (selectedList.size > 1) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    selectedList.forEach { sel ->
                                        Surface(
                                            onClick = { selectedBooks.removeAll { it.id == sel.id } },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 10.dp, top = 5.dp, end = 6.dp, bottom = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = sel.title,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.width(84.dp),
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = if (isBn) "${sel.title} বাদ দিন" else "Remove ${sel.title}",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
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

                // 1: Quick create new booklist (adds all currently selected books immediately)
                item(key = "quick_create_playlist") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newPlaylistName,
                            onValueChange = { newPlaylistName = it },
                            placeholder = {
                                Text(
                                    text = if (isBn) "নতুন বুকলিস্টের নাম..." else "New booklist name...",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("booklist_quick_create_input"),
                        )
                        FilledTonalButton(
                            onClick = {
                                val clean = newPlaylistName.trim()
                                if (clean.isNotEmpty()) {
                                    onCreateCollectionWithBooks(clean, selectedList)
                                    celebration?.fireConfetti()
                                    newPlaylistName = ""
                                }
                            },
                            enabled = newPlaylistName.trim().isNotEmpty(),
                            shape = CircleShape,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("booklist_quick_create_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "তৈরি" else "Create")
                        }
                    }
                }

                // 2: Created lists header
                item(key = "playlists_header") {
                    Text(
                        text = if (isBn) {
                            "আপনার তৈরি বুকলিস্ট (একাধিক লিস্টে টিক দিতে পারেন)"
                        } else {
                            "Your Created Lists (check one or more)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (orderedCollections.isEmpty()) {
                    item(key = "playlists_empty") {
                        Text(
                            text = if (isBn) {
                                "উপরে নাম লিখে প্রথম বুকলিস্ট তৈরি করুন — নির্বাচিত সব বই স্বয়ংক্রিয়ভাবে যোগ হবে।"
                            } else {
                                "Enter a name above to create your first list — all selected books will be included automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    itemsIndexed(orderedCollections, key = { _, col -> "chk_${col.id}" }) { _, col ->
                        val includedCount = selectedList.count { col.bookIds.contains(it.id) }
                        val allIncluded = selectedList.isNotEmpty() && includedCount == selectedList.size
                        val partiallyIncluded = includedCount > 0 && includedCount < selectedList.size

                        fun handleListToggle() {
                            if (selectedList.isEmpty()) {
                                missingSelectionShake++
                                return
                            }
                            onToggleBooksInCollection(col.id, selectedList)
                            if (!allIncluded) celebration?.fireConfetti()
                        }

                        BoooqdGlassSurface(
                            onClick = ::handleListToggle,
                            shape = RoundedCornerShape(14.dp),
                            tone = if (allIncluded || partiallyIncluded) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("booklist_row_${col.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = col.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (allIncluded) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val subtitle = buildString {
                                        append(
                                            if (isBn) "${Formatters.number(col.bookCount, useBnDigits)}টি বই"
                                            else "${col.bookCount} books",
                                        )
                                        if (partiallyIncluded) {
                                            append(" · ")
                                            append(
                                                if (isBn) "${Formatters.number(includedCount, useBnDigits)}/${Formatters.number(selectedList.size, useBnDigits)} যুক্ত"
                                                else "$includedCount/${selectedList.size} in list",
                                            )
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (allIncluded || partiallyIncluded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = ::handleListToggle,
                                    modifier = Modifier.testTag("booklist_checkmark_${col.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (allIncluded) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (allIncluded) {
                                            if (isBn) "${col.name} থেকে সরান" else "Added to ${col.name}"
                                        } else {
                                            if (isBn) "${col.name}-এ যোগ করুন" else "Add to ${col.name}"
                                        },
                                        tint = when {
                                            allIncluded -> MaterialTheme.colorScheme.primary
                                            partiallyIncluded -> MaterialTheme.colorScheme.tertiary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-book selection section (Created Authors + Catalog/History/Bookmarks)
                if (userCreatedAuthorGroups.isNotEmpty() || allExtraPickBooks.isNotEmpty()) {
                    item(key = "pick_more_header") {
                        Spacer(Modifier.height(4.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (isBn) {
                                "একাধিক বই বাছাই করুন (নতুন বইয়ে ক্লিক করলে লিস্ট দেখাবে)"
                            } else {
                                "Select Books Together (tap any book to assign lists)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    item(key = "pick_filters") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = bookFilterQuery,
                                onValueChange = { bookFilterQuery = it },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                trailingIcon = {
                                    if (bookFilterQuery.isNotEmpty()) {
                                        IconButton(onClick = { bookFilterQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = if (isBn) "মুছুন" else "Clear", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                },
                                placeholder = {
                                    Text(
                                        text = if (isBn) "বই বা লেখক খুঁজুন..." else "Filter books or authors...",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                singleLine = true,
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("booklist_assign_search"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                BoooqdFilterChip(
                                    selected = !showOnlyUnlisted,
                                    onClick = { showOnlyUnlisted = false },
                                    label = { Text(if (isBn) "সব বই" else "All Books") },
                                )
                                BoooqdFilterChip(
                                    selected = showOnlyUnlisted,
                                    onClick = { showOnlyUnlisted = true },
                                    label = { Text(if (isBn) "নতুন / তালিকাভুক্ত নয়" else "New / Not in Lists") },
                                )
                            }
                        }
                    }
                }

                if (userCreatedAuthorGroups.isNotEmpty()) {
                    val q = bookFilterQuery.trim().lowercase(Locale.US)
                    itemsIndexed(userCreatedAuthorGroups, key = { idx, g -> "grp_${idx}_${g.name}" }) { _, group ->
                        val visibleGroupBooks = group.books.filter { b ->
                            val matchesUnlisted = !showOnlyUnlisted || !booksInAnyListIds.contains(b.id)
                            val matchesQuery = q.isEmpty() ||
                                b.title.lowercase(Locale.US).contains(q) ||
                                group.name.lowercase(Locale.US).contains(q)
                            matchesUnlisted && matchesQuery
                        }
                        if (q.isEmpty() || visibleGroupBooks.isNotEmpty() || group.name.lowercase(Locale.US).contains(q)) {
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(14.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            val avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(group.avatarUrl)
                                            if (!avatarUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = avatarUrl,
                                                    contentDescription = group.name,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Text(
                                                    text = group.name.take(1).uppercase(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                )
                                            }
                                        }
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "${Formatters.number(visibleGroupBooks.size, useBnDigits)} বই"
                                            } else {
                                                "${visibleGroupBooks.size} books"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (visibleGroupBooks.isEmpty()) {
                                        Text(
                                            text = if (isBn) {
                                                "এই ফিল্টারে কোনো বই পাওয়া যায়নি।"
                                            } else {
                                                "No books match the current filter."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        visibleGroupBooks.forEach { authorBook ->
                                            val isSelected = selectedIds.contains(authorBook.id)
                                            val isNewBook = !booksInAnyListIds.contains(authorBook.id)
                                            SelectableBookPickRow(
                                                book = authorBook,
                                                isSelected = isSelected,
                                                isNewBook = isNewBook,
                                                listCount = localCollections.count { it.bookIds.contains(authorBook.id) },
                                                isBn = isBn,
                                                useBnDigits = useBnDigits,
                                                rowTag = "created_author_add_book_${authorBook.id}",
                                                onToggle = { toggleBookSelection(authorBook) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (filteredPickBooks.isNotEmpty()) {
                    itemsIndexed(filteredPickBooks, key = { _, b -> "pick_${b.id}" }) { _, candBook ->
                        val isSelected = selectedIds.contains(candBook.id)
                        val isNewBook = !booksInAnyListIds.contains(candBook.id)
                        SelectableBookPickRow(
                            book = candBook,
                            isSelected = isSelected,
                            isNewBook = isNewBook,
                            listCount = localCollections.count { it.bookIds.contains(candBook.id) },
                            isBn = isBn,
                            useBnDigits = useBnDigits,
                            rowTag = "booklist_pick_book_${candBook.id}",
                            onToggle = { toggleBookSelection(candBook) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("booklist_dialog_done"),
            ) {
                Text(if (isBn) "সম্পন্ন" else "Done")
            }
        },
    )
}

@Composable
private fun SelectableBookPickRow(
    book: Book,
    isSelected: Boolean,
    isNewBook: Boolean,
    listCount: Int,
    isBn: Boolean,
    useBnDigits: Boolean,
    rowTag: String,
    onToggle: () -> Unit,
) {
    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(12.dp),
        tone = if (isSelected) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(rowTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
            BookCoverVisual(
                book = book,
                modifier = Modifier.width(30.dp),
                cornerRadius = 4.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isNewBook) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        text = if (isBn) "নতুন" else "New",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            } else if (listCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                ) {
                    Text(
                        text = if (isBn) {
                            "${Formatters.number(listCount, useBnDigits)} লিস্ট"
                        } else {
                            "$listCount list${if (listCount > 1) "s" else ""}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
