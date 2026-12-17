package com.example.openshelf.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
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

private enum class BookPickFilter {
    ALL,
    MY_UPLOADS,
    NEW_UNLISTED,
}

private const val BOOKLIST_PICK_PAGE_SIZE = 10
private const val BOOKLIST_INSPECT_PAGE_SIZE = 6

@Composable
fun BooklistMultiAssignDialog(
    initialBook: Book? = null,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book> = emptyList(),
    myUploads: List<Book> = emptyList(),
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    lang: AppLang,
    useBnDigits: Boolean,
    preselectedCollectionId: String? = null,
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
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
    var pickFilter by remember { mutableStateOf(BookPickFilter.ALL) }
    var pickPage by remember { mutableIntStateOf(0) }
    var missingSelectionShake by remember { mutableIntStateOf(0) }

    // Clicked overlapping-cover preview -> inspects paginated books inside that created playlist
    var inspectingCollectionId by remember { mutableStateOf<String?>(null) }
    var inspectPage by remember { mutableIntStateOf(0) }
    var inspectSearchQuery by remember { mutableStateOf("") }
    var isLoadingInspectBooks by remember { mutableStateOf(false) }
    val resolvedExtraBooks = remember { mutableStateMapOf<String, Book>() }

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

    val myUploadIds = remember(myUploads) { myUploads.map { it.id }.toSet() }
    val authorGroupBookIds = remember(userCreatedAuthorGroups) {
        userCreatedAuthorGroups.flatMap { it.books }.map { it.id }.toSet()
    }
    val allKnownBooksById = remember(
        initialBook,
        myUploads,
        userCreatedAuthorGroups,
        candidateBooks,
        resolvedExtraBooks.size,
    ) {
        LinkedHashMap<String, Book>().apply {
            resolvedExtraBooks.values.forEach { put(it.id, it) }
            candidateBooks.forEach { put(it.id, it) }
            userCreatedAuthorGroups.flatMap { it.books }.forEach { put(it.id, it) }
            myUploads.forEach { put(it.id, it) }
            initialBook?.let { put(it.id, it) }
        }
    }

    // Deduplicated pool for "My Uploads" mode (shows every uploaded book directly)
    val myUploadPool = remember(myUploads, userCreatedAuthorGroups, initialBook, candidateBooks) {
        val merged = LinkedHashMap<String, Book>()
        myUploads.forEach { merged[it.id] = it }
        merged.values.toList()
    }

    // Pool for "All Books" / "New / Not in Lists" (keeps created-author grouping while ensuring uploads not in groups appear)
    val allExtraPickBooks = remember(candidateBooks, myUploads, initialBook, authorGroupBookIds) {
        val merged = LinkedHashMap<String, Book>()
        initialBook?.let { merged[it.id] = it }
        myUploads.forEach { merged.putIfAbsent(it.id, it) }
        candidateBooks.forEach { merged.putIfAbsent(it.id, it) }
        merged.values.filterNot { it.id in authorGroupBookIds }
    }

    val filteredFlatBooks = remember(
        pickFilter,
        myUploadPool,
        allExtraPickBooks,
        bookFilterQuery,
        booksInAnyListIds,
    ) {
        val q = bookFilterQuery.trim().lowercase(Locale.US)
        val sourcePool = if (pickFilter == BookPickFilter.MY_UPLOADS) myUploadPool else allExtraPickBooks
        sourcePool.filter { b ->
            val matchesFilter = when (pickFilter) {
                BookPickFilter.ALL -> true
                BookPickFilter.MY_UPLOADS -> true
                BookPickFilter.NEW_UNLISTED -> !booksInAnyListIds.contains(b.id)
            }
            val matchesQuery = q.isEmpty() ||
                b.title.lowercase(Locale.US).contains(q) ||
                b.author.lowercase(Locale.US).contains(q) ||
                b.category.lowercase(Locale.US).contains(q)
            matchesFilter && matchesQuery
        }
    }

    val pagedPickBooks = remember(filteredFlatBooks, pickPage) {
        BooklistAssignmentLogic.paginate(filteredFlatBooks, pickPage, BOOKLIST_PICK_PAGE_SIZE)
    }

    LaunchedEffect(bookFilterQuery, pickFilter) {
        pickPage = 0
    }

    val inspectingCollection = remember(localCollections, inspectingCollectionId) {
        inspectingCollectionId?.let { targetId -> localCollections.firstOrNull { it.id == targetId } }
    }

    // Fetch missing book metadata once (via cached API) when inspecting a playlist with uncached IDs
    LaunchedEffect(inspectingCollection?.id, inspectingCollection?.bookIds) {
        val col = inspectingCollection ?: return@LaunchedEffect
        val loader = onLoadBooksByIds ?: return@LaunchedEffect
        val missingIds = col.bookIds.filterNot { allKnownBooksById.containsKey(it) }
        if (missingIds.isNotEmpty()) {
            isLoadingInspectBooks = true
            val fetched = runCatching { loader(missingIds) }.getOrDefault(emptyList())
            fetched.forEach { b -> resolvedExtraBooks[b.id] = b }
            isLoadingInspectBooks = false
        }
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
        onDismissRequest = {
            if (inspectingCollection != null) {
                inspectingCollectionId = null
            } else {
                onDismiss()
            }
        },
        containerColor = glass.sheetBg,
        title = {
            AnimatedContent(
                targetState = inspectingCollection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "booklist_dialog_title",
            ) { inspected ->
                if (inspected != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = { inspectingCollectionId = null },
                            modifier = Modifier.testTag("booklist_inspect_back"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isBn) "লিস্টে ফিরুন" else "Back to lists",
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inspected.name,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isBn) {
                                    "${Formatters.number(inspected.bookCount, useBnDigits)}টি বই প্লেলিস্টে রয়েছে"
                                } else {
                                    "${inspected.bookCount} book${if (inspected.bookCount == 1) "" else "s"} in this list"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                } else {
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
                }
            }
        },
        text = {
            AnimatedContent(
                targetState = inspectingCollection,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "booklist_dialog_body",
            ) { inspected ->
                if (inspected != null) {
                    BackHandler { inspectingCollectionId = null }
                    PaginatedPlaylistInspectorContent(
                        collection = inspected,
                        booksById = allKnownBooksById,
                        myUploadIds = myUploadIds,
                        selectedToAdd = selectedList,
                        isLoadingMissing = isLoadingInspectBooks,
                        page = inspectPage,
                        searchQuery = inspectSearchQuery,
                        isBn = isBn,
                        useBnDigits = useBnDigits,
                        onPageChange = { inspectPage = it },
                        onSearchQueryChange = {
                            inspectSearchQuery = it
                            inspectPage = 0
                        },
                        onAddSelectedBooks = {
                            val missingSelected = selectedList.filterNot { inspected.bookIds.contains(it.id) }
                            if (missingSelected.isNotEmpty()) {
                                onToggleBooksInCollection(inspected.id, missingSelected)
                                celebration?.fireConfetti()
                            }
                        },
                        onRemoveBookFromPlaylist = { book ->
                            onToggleBooksInCollection(inspected.id, listOf(book))
                        },
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 510.dp),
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
                                                if (isBn) "নিচ থেকে আপনার আপলোড বা যেকোনো বই বাছাই করুন" else "Select your uploads or any books below"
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
                                    "আপনার তৈরি বুকলিস্ট (বই দেখতে বৃত্তে ট্যাপ করুন)"
                                } else {
                                    "Your Created Lists (tap covers to view books)"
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
                                val topPreviews = remember(col, allKnownBooksById) {
                                    BooklistAssignmentLogic.resolveTopBookPreviews(
                                        collection = col,
                                        booksById = allKnownBooksById,
                                        limit = 3,
                                    )
                                }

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
                                                    else "${col.bookCount} book${if (col.bookCount == 1) "" else "s"}",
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

                                        // Overlapping top-3 circular book covers -> click to inspect paginated playlist books
                                        if (topPreviews.isNotEmpty() || col.bookCount > 0) {
                                            OverlappingTopBookCircles(
                                                books = topPreviews,
                                                totalCount = col.bookCount,
                                                ringColor = glass.sheetBg,
                                                useBnDigits = useBnDigits,
                                                contentDesc = if (isBn) {
                                                    "${col.name}-এর বইগুলো দেখুন"
                                                } else {
                                                    "View books in ${col.name}"
                                                },
                                                onClick = {
                                                    inspectPage = 0
                                                    inspectSearchQuery = ""
                                                    inspectingCollectionId = col.id
                                                },
                                                modifier = Modifier.testTag("booklist_preview_books_${col.id}"),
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

                        // Multi-book selection section (My Uploads + Created Authors + Catalog/History/Bookmarks)
                        if (userCreatedAuthorGroups.isNotEmpty() || allExtraPickBooks.isNotEmpty() || myUploadPool.isNotEmpty()) {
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
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BoooqdFilterChip(
                                            selected = pickFilter == BookPickFilter.ALL,
                                            onClick = { pickFilter = BookPickFilter.ALL },
                                            label = { Text(if (isBn) "সব বই" else "All Books") },
                                            modifier = Modifier.testTag("booklist_filter_all"),
                                        )
                                        BoooqdFilterChip(
                                            selected = pickFilter == BookPickFilter.MY_UPLOADS,
                                            onClick = { pickFilter = BookPickFilter.MY_UPLOADS },
                                            label = {
                                                Text(
                                                    if (isBn) {
                                                        "আমার আপলোড (${Formatters.number(myUploadPool.size, useBnDigits)})"
                                                    } else {
                                                        "My Uploads (${myUploadPool.size})"
                                                    },
                                                )
                                            },
                                            modifier = Modifier.testTag("booklist_filter_my_uploads"),
                                        )
                                        BoooqdFilterChip(
                                            selected = pickFilter == BookPickFilter.NEW_UNLISTED,
                                            onClick = { pickFilter = BookPickFilter.NEW_UNLISTED },
                                            label = { Text(if (isBn) "নতুন / তালিকাভুক্ত নয়" else "New / Not in Lists") },
                                            modifier = Modifier.testTag("booklist_filter_unlisted"),
                                        )
                                    }
                                }
                            }
                        }

                        // Created author groups (shown under All Books and New/Unlisted)
                        if (pickFilter != BookPickFilter.MY_UPLOADS && userCreatedAuthorGroups.isNotEmpty()) {
                            val q = bookFilterQuery.trim().lowercase(Locale.US)
                            itemsIndexed(userCreatedAuthorGroups, key = { idx, g -> "grp_${idx}_${g.name}" }) { _, group ->
                                val visibleGroupBooks = group.books.filter { b ->
                                    val matchesUnlisted = pickFilter != BookPickFilter.NEW_UNLISTED || !booksInAnyListIds.contains(b.id)
                                    val matchesQuery = q.isEmpty() ||
                                        b.title.lowercase(Locale.US).contains(q) ||
                                        group.name.lowercase(Locale.US).contains(q)
                                    matchesUnlisted && matchesQuery
                                }
                                var groupPage by remember(group.name, visibleGroupBooks.size) { mutableIntStateOf(0) }
                                val pagedGroupBooks = remember(visibleGroupBooks, groupPage) {
                                    BooklistAssignmentLogic.paginate(visibleGroupBooks, groupPage, BOOKLIST_PICK_PAGE_SIZE)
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
                                                pagedGroupBooks.items.forEach { authorBook ->
                                                    val isSelected = selectedIds.contains(authorBook.id)
                                                    val isNewBook = !booksInAnyListIds.contains(authorBook.id)
                                                    SelectableBookPickRow(
                                                        book = authorBook,
                                                        isSelected = isSelected,
                                                        isNewBook = isNewBook,
                                                        isMyUpload = myUploadIds.contains(authorBook.id),
                                                        listCount = localCollections.count { it.bookIds.contains(authorBook.id) },
                                                        isBn = isBn,
                                                        useBnDigits = useBnDigits,
                                                        rowTag = "created_author_add_book_${authorBook.id}",
                                                        onToggle = { toggleBookSelection(authorBook) },
                                                    )
                                                }
                                                if (pagedGroupBooks.totalPages > 1) {
                                                    PaginationControlsBar(
                                                        page = pagedGroupBooks.page,
                                                        totalPages = pagedGroupBooks.totalPages,
                                                        totalCount = pagedGroupBooks.totalCount,
                                                        isBn = isBn,
                                                        useBnDigits = useBnDigits,
                                                        onPrev = { groupPage = (pagedGroupBooks.page - 1).coerceAtLeast(0) },
                                                        onNext = { groupPage = (pagedGroupBooks.page + 1).coerceAtMost(pagedGroupBooks.totalPages - 1) },
                                                        prevTag = "created_author_prev_${group.name}",
                                                        nextTag = "created_author_next_${group.name}",
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Empty hint for My Uploads tab when user has 0 uploads or no query match
                        if (pickFilter == BookPickFilter.MY_UPLOADS && pagedPickBooks.items.isEmpty()) {
                            item(key = "my_uploads_empty") {
                                Text(
                                    text = if (myUploadPool.isEmpty()) {
                                        if (isBn) "আপনার কোনো আপলোড করা বই এখনো নেই।" else "You haven't uploaded any books yet."
                                    } else {
                                        if (isBn) "খোঁজার সাথে কোনো আপলোড করা বই মেলেনি।" else "No uploaded books match your search."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }

                        if (pagedPickBooks.items.isNotEmpty()) {
                            itemsIndexed(pagedPickBooks.items, key = { _, b -> "pick_${pickFilter.name}_${b.id}" }) { _, candBook ->
                                val isSelected = selectedIds.contains(candBook.id)
                                val isNewBook = !booksInAnyListIds.contains(candBook.id)
                                SelectableBookPickRow(
                                    book = candBook,
                                    isSelected = isSelected,
                                    isNewBook = isNewBook,
                                    isMyUpload = myUploadIds.contains(candBook.id),
                                    listCount = localCollections.count { it.bookIds.contains(candBook.id) },
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                    rowTag = "booklist_pick_book_${candBook.id}",
                                    onToggle = { toggleBookSelection(candBook) },
                                )
                            }

                            if (pagedPickBooks.totalPages > 1) {
                                item(key = "pick_pagination") {
                                    PaginationControlsBar(
                                        page = pagedPickBooks.page,
                                        totalPages = pagedPickBooks.totalPages,
                                        totalCount = pagedPickBooks.totalCount,
                                        isBn = isBn,
                                        useBnDigits = useBnDigits,
                                        onPrev = { pickPage = (pagedPickBooks.page - 1).coerceAtLeast(0) },
                                        onNext = { pickPage = (pagedPickBooks.page + 1).coerceAtMost(pagedPickBooks.totalPages - 1) },
                                        prevTag = "booklist_pick_prev",
                                        nextTag = "booklist_pick_next",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (inspectingCollection != null) {
                TextButton(
                    onClick = { inspectingCollectionId = null },
                    modifier = Modifier.testTag("booklist_inspect_done"),
                ) {
                    Text(if (isBn) "লিস্টে ফিরুন" else "Back to Lists")
                }
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("booklist_dialog_done"),
                ) {
                    Text(if (isBn) "সম্পন্ন" else "Done")
                }
            }
        },
    )
}

/**
 * Compact horizontal stack of up to 3 circular book cover thumbnails overlapping
 * one into the next (only cover images, zero text clutter), clickable to inspect
 * the playlist's paginated books.
 */
@Composable
fun OverlappingTopBookCircles(
    books: List<Book>,
    totalCount: Int,
    ringColor: Color,
    useBnDigits: Boolean,
    contentDesc: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    circleSize: Dp = 28.dp,
) {
    val shown = books.take(3)
    val extra = (totalCount - shown.size).coerceAtLeast(0)
    val step = 18.dp
    val totalCirclesWidth = if (shown.isEmpty()) 0.dp else circleSize + step * (shown.size - 1)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDesc }
            .padding(horizontal = 4.dp, vertical = 6.dp),
    ) {
        if (shown.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .width(totalCirclesWidth)
                    .height(circleSize),
                contentAlignment = Alignment.CenterStart,
            ) {
                shown.forEachIndexed { index, book ->
                    val normalizedCover = OpenShelfConfig.normalizeWorkerCoverUrl(book.coverUrl)
                    val paletteSeed = (book.id.hashCode() and 0x7FFFFFFF) % 3
                    val fallbackGradient = when (paletteSeed) {
                        0 -> listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer)
                        1 -> listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.primaryContainer)
                        else -> listOf(MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.secondaryContainer)
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(x = step * index)
                            .zIndex((shown.size - index).toFloat())
                            .size(circleSize)
                            .clip(CircleShape)
                            .border(1.5.dp, ringColor, CircleShape)
                            .background(Brush.linearGradient(fallbackGradient)),
                    ) {
                        if (!normalizedCover.isNullOrBlank()) {
                            AsyncImage(
                                model = normalizedCover,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }
            }
        }
        if (extra > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Text(
                    text = "+${Formatters.number(extra, useBnDigits)}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun PaginatedPlaylistInspectorContent(
    collection: BookCollection,
    booksById: Map<String, Book>,
    myUploadIds: Set<String>,
    selectedToAdd: List<Book>,
    isLoadingMissing: Boolean,
    page: Int,
    searchQuery: String,
    isBn: Boolean,
    useBnDigits: Boolean,
    onPageChange: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddSelectedBooks: () -> Unit,
    onRemoveBookFromPlaylist: (Book) -> Unit,
) {
    val resolvedBooks = remember(collection.bookIds, booksById) {
        collection.bookIds.distinct().mapIndexed { idx, id ->
            booksById[id] ?: Book(
                id = id,
                title = if (isBn) "বই #${idx + 1}" else "Book #${idx + 1}",
                author = "",
                category = "",
                coverUrl = collection.previewCovers.getOrNull(idx),
            )
        }
    }
    val filteredBooks = remember(resolvedBooks, searchQuery) {
        val q = searchQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) resolvedBooks
        else resolvedBooks.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.author.lowercase(Locale.US).contains(q) ||
                it.category.lowercase(Locale.US).contains(q)
        }
    }
    val paged = remember(filteredBooks, page) {
        BooklistAssignmentLogic.paginate(filteredBooks, page, BOOKLIST_INSPECT_PAGE_SIZE)
    }
    val pendingAddCount = remember(selectedToAdd, collection.bookIds) {
        selectedToAdd.count { !collection.bookIds.contains(it.id) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 500.dp)
            .testTag("booklist_inspect_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (pendingAddCount > 0) {
            item(key = "inspect_add_selected") {
                FilledTonalButton(
                    onClick = onAddSelectedBooks,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("booklist_inspect_add_selected"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isBn) {
                            "নির্বাচিত ${Formatters.number(pendingAddCount, useBnDigits)}টি বই এখানে যোগ করুন"
                        } else {
                            "Add $pendingAddCount Selected Book${if (pendingAddCount > 1) "s" else ""} Here"
                        },
                    )
                }
            }
        }

        if (resolvedBooks.size > BOOKLIST_INSPECT_PAGE_SIZE) {
            item(key = "inspect_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = if (isBn) "মুছুন" else "Clear", modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            text = if (isBn) "প্লেলিস্টে খুঁজুন..." else "Search inside this list...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booklist_inspect_search"),
                )
            }
        }

        if (isLoadingMissing && resolvedBooks.isNotEmpty()) {
            item(key = "inspect_loading") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(
                        text = if (isBn) "বইয়ের তথ্য লোড হচ্ছে..." else "Loading book details...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (paged.items.isEmpty()) {
            item(key = "inspect_empty") {
                Text(
                    text = if (resolvedBooks.isEmpty()) {
                        if (isBn) "এই বুকলিস্টে এখনো কোনো বই যোগ করা হয়নি।" else "No books have been added to this list yet."
                    } else {
                        if (isBn) "খোঁজার সাথে কোনো বই মেলেনি।" else "No matching books in this list."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            }
        } else {
            itemsIndexed(paged.items, key = { _, b -> "insp_${b.id}" }) { idxInPage, book ->
                val globalIndex = paged.page * BOOKLIST_INSPECT_PAGE_SIZE + idxInPage + 1
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(12.dp),
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booklist_inspect_book_${book.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = Formatters.digits(globalIndex.toString().padStart(2, '0'), useBnDigits),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(22.dp),
                        )
                        BookCoverVisual(
                            book = book,
                            modifier = Modifier.width(32.dp),
                            cornerRadius = 5.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (book.author.isNotBlank()) {
                                Text(
                                    text = book.author,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (myUploadIds.contains(book.id)) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = if (isBn) "আপলোড" else "Upload",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onRemoveBookFromPlaylist(book) },
                            modifier = Modifier.testTag("booklist_inspect_remove_${book.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.RemoveCircleOutline,
                                contentDescription = if (isBn) "লিস্ট থেকে সরান" else "Remove from list",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            if (paged.totalPages > 1 || paged.totalCount > 0) {
                item(key = "inspect_pagination") {
                    PaginationControlsBar(
                        page = paged.page,
                        totalPages = paged.totalPages,
                        totalCount = paged.totalCount,
                        isBn = isBn,
                        useBnDigits = useBnDigits,
                        onPrev = { onPageChange((paged.page - 1).coerceAtLeast(0)) },
                        onNext = { onPageChange((paged.page + 1).coerceAtMost(paged.totalPages - 1)) },
                        prevTag = "booklist_inspect_prev",
                        nextTag = "booklist_inspect_next",
                    )
                }
            }
        }
    }
}

@Composable
fun PaginationControlsBar(
    page: Int,
    totalPages: Int,
    totalCount: Int,
    isBn: Boolean,
    useBnDigits: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    prevTag: String = "pagination_prev",
    nextTag: String = "pagination_next",
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
    ) {
        IconButton(
            onClick = onPrev,
            enabled = page > 0,
            modifier = Modifier.testTag(prevTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                contentDescription = if (isBn) "আগের পাতা" else "Previous page",
            )
        }
        Text(
            text = if (isBn) {
                "পাতা ${Formatters.number(page + 1, useBnDigits)} / ${Formatters.number(totalPages, useBnDigits)} · ${Formatters.number(totalCount, useBnDigits)} বই"
            } else {
                "Page ${page + 1} / $totalPages · $totalCount book${if (totalCount == 1) "" else "s"}"
            },
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(
            onClick = onNext,
            enabled = page + 1 < totalPages,
            modifier = Modifier.testTag(nextTag),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = if (isBn) "পরের পাতা" else "Next page",
            )
        }
    }
}

@Composable
private fun SelectableBookPickRow(
    book: Book,
    isSelected: Boolean,
    isNewBook: Boolean,
    isMyUpload: Boolean,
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
            if (isMyUpload) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = if (isBn) "আপলোড" else "Upload",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }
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
