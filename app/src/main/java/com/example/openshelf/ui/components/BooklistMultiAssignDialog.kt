package com.example.openshelf.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
    startInEditMode: Boolean = false,
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
    onToggleBooksInCollection: (collectionId: String, books: List<Book>) -> Unit,
    onCreateCollectionWithBooks: (name: String, books: List<Book>) -> Unit,
    onReorderCollectionBooks: (collectionId: String, orderedBookIds: List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (collectionId: String, newName: String) -> Unit = { _, _ -> },
    onDeleteCollection: (collectionId: String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val celebration = LocalBoooqdCelebration.current
    val scope = rememberCoroutineScope()

    var isEditMode by remember(startInEditMode) { mutableStateOf(startInEditMode) }
    var inspectingCollectionId by remember { mutableStateOf<String?>(null) }
    var inspectPage by remember { mutableIntStateOf(0) }
    var inspectSearchQuery by remember { mutableStateOf("") }
    var isLoadingInspectBooks by remember { mutableStateOf(false) }
    val resolvedExtraBooks = remember { mutableStateMapOf<String, Book>() }

    // Active booklist chosen by radio row in Normal Mode or chip in Edit Mode
    var activeCollectionId by remember(preselectedCollectionId) {
        mutableStateOf(
            preselectedCollectionId?.takeIf { id -> localCollections.any { it.id == id } }
                ?: localCollections.firstOrNull()?.id,
        )
    }
    LaunchedEffect(localCollections) {
        if (activeCollectionId == null || localCollections.none { it.id == activeCollectionId }) {
            activeCollectionId = localCollections.firstOrNull()?.id
        }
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
    val activeCollection = remember(localCollections, activeCollectionId) {
        localCollections.firstOrNull { it.id == activeCollectionId } ?: localCollections.firstOrNull()
    }
    val inspectingCollection = remember(localCollections, inspectingCollectionId) {
        inspectingCollectionId?.let { targetId -> localCollections.firstOrNull { it.id == targetId } }
    }

    val booksInAnyListIds = remember(localCollections) {
        BooklistAssignmentLogic.booksInAnyListIds(localCollections)
    }
    val myUploadIds = remember(myUploads) { myUploads.map { it.id }.toSet() }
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

    // Resolve any missing book IDs via cached API for whichever list is visible
    val idsToResolve = (inspectingCollection ?: activeCollection)?.bookIds.orEmpty()
    LaunchedEffect(activeCollection?.id, inspectingCollection?.id, idsToResolve) {
        val loader = onLoadBooksByIds ?: return@LaunchedEffect
        val missingIds = idsToResolve.filterNot { allKnownBooksById.containsKey(it) }
        if (missingIds.isNotEmpty()) {
            isLoadingInspectBooks = true
            val fetched = runCatching { loader(missingIds) }.getOrDefault(emptyList())
            fetched.forEach { b -> resolvedExtraBooks[b.id] = b }
            isLoadingInspectBooks = false
        }
    }

    // Reset added-books page when switching selected booklist
    var normalAddedPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeCollection?.id) {
        normalAddedPage = 0
    }

    // Edit-mode state
    var newPlaylistName by remember { mutableStateOf("") }
    var renameDraft by remember(activeCollection?.id) {
        mutableStateOf(activeCollection?.name.orEmpty())
    }
    LaunchedEffect(activeCollection?.name) {
        renameDraft = activeCollection?.name.orEmpty()
    }
    var pendingDeleteCollection by remember { mutableStateOf<BookCollection?>(null) }

    // Multi-book add state inside Edit Mode (and when opened with no initialBook)
    var bookFilterQuery by remember { mutableStateOf("") }
    var pickFilter by remember { mutableStateOf(BookPickFilter.ALL) }
    var pickPage by remember { mutableIntStateOf(0) }
    LaunchedEffect(bookFilterQuery, pickFilter) {
        pickPage = 0
    }

    val authorGroupBookIds = remember(userCreatedAuthorGroups) {
        userCreatedAuthorGroups.flatMap { it.books }.map { it.id }.toSet()
    }
    val myUploadPool = remember(myUploads) {
        myUploads.distinctBy { it.id }
    }
    val allPickPool = remember(candidateBooks, myUploads, initialBook, userCreatedAuthorGroups) {
        val merged = LinkedHashMap<String, Book>()
        initialBook?.let { merged[it.id] = it }
        myUploads.forEach { merged.putIfAbsent(it.id, it) }
        userCreatedAuthorGroups.flatMap { it.books }.forEach { merged.putIfAbsent(it.id, it) }
        candidateBooks.forEach { merged.putIfAbsent(it.id, it) }
        merged.values.toList()
    }
    val filteredPickBooks = remember(pickFilter, myUploadPool, allPickPool, bookFilterQuery, booksInAnyListIds) {
        val q = bookFilterQuery.trim().lowercase(Locale.US)
        val sourcePool = if (pickFilter == BookPickFilter.MY_UPLOADS) myUploadPool else allPickPool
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
    val pagedPickBooks = remember(filteredPickBooks, pickPage) {
        BooklistAssignmentLogic.paginate(filteredPickBooks, pickPage, BOOKLIST_PICK_PAGE_SIZE)
    }

    Dialog(
        onDismissRequest = {
            when {
                inspectingCollection != null -> inspectingCollectionId = null
                isEditMode -> isEditMode = false
                else -> onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(28.dp),
            tone = BoooqdGlassTone.SHEET,
            borderColor = glass.border,
            borderWidth = 1.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .heightIn(max = 680.dp)
                .testTag("booklist_assign_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Header: Clean Material 3 title + ONLY the single Pencil icon on top to enter Edit Mode
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (inspectingCollection != null) {
                            IconButton(
                                onClick = { inspectingCollectionId = null },
                                modifier = Modifier.testTag("booklist_inspect_back"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (isBn) "ফিরে যান" else "Back",
                                )
                            }
                        } else if (isEditMode) {
                            IconButton(
                                onClick = { isEditMode = false },
                                modifier = Modifier.testTag("booklist_edit_back"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (isBn) "সম্পন্ন" else "Back",
                                )
                            }
                        }
                        Text(
                            text = when {
                                inspectingCollection != null -> inspectingCollection.name
                                isEditMode -> if (isBn) "বুকলিস্ট ম্যানেজ" else "Manage Booklist"
                                else -> if (isBn) "বুকলিস্টে যোগ করুন" else "Add to Booklist"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Only one icon at the top in normal view: the Pencil icon to enter Edit Mode
                    if (inspectingCollection == null) {
                        if (!isEditMode) {
                            IconButton(
                                onClick = { isEditMode = true },
                                modifier = Modifier.testTag("booklist_dialog_edit_toggle"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = if (isBn) "বুকলিস্ট সাজান ও সম্পাদনা করুন" else "Manage & reorder booklist",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = { isEditMode = false },
                                modifier = Modifier.testTag("booklist_dialog_edit_done_icon"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = if (isBn) "সম্পন্ন" else "Done editing",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Body content switching cleanly between Normal View, Edit Mode, and Circle-Preview Inspector
                val viewModeKey = when {
                    inspectingCollection != null -> "inspect_${inspectingCollection.id}"
                    isEditMode -> "edit"
                    else -> "normal"
                }

                Box(modifier = Modifier.weight(1f, fill = false)) {
                    AnimatedContent(
                        targetState = viewModeKey,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "booklist_modal_mode",
                    ) { mode ->
                        when {
                            mode.startsWith("inspect_") && inspectingCollection != null -> {
                                BackHandler { inspectingCollectionId = null }
                                PaginatedPlaylistInspectorContent(
                                    collection = inspectingCollection,
                                    booksById = allKnownBooksById,
                                    myUploadIds = myUploadIds,
                                    selectedToAdd = listOfNotNull(initialBook),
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
                                        initialBook?.let { b ->
                                            if (!inspectingCollection.bookIds.contains(b.id)) {
                                                onToggleBooksInCollection(inspectingCollection.id, listOf(b))
                                                celebration?.fireConfetti()
                                            }
                                        }
                                    },
                                )
                            }

                            mode == "edit" -> {
                                BackHandler { isEditMode = false }
                                EditBooklistModeContent(
                                    orderedCollections = orderedCollections,
                                    activeCollection = activeCollection,
                                    booksById = allKnownBooksById,
                                    myUploadIds = myUploadIds,
                                    newPlaylistName = newPlaylistName,
                                    onNewPlaylistNameChange = { newPlaylistName = it },
                                    renameDraft = renameDraft,
                                    onRenameDraftChange = { renameDraft = it },
                                    onSelectCollection = { activeCollectionId = it.id },
                                    onCreateCollection = { name ->
                                        val clean = name.trim()
                                        if (clean.isNotEmpty()) {
                                            onCreateCollectionWithBooks(clean, listOfNotNull(initialBook))
                                            celebration?.fireConfetti()
                                            newPlaylistName = ""
                                        }
                                    },
                                    onRenameCollection = { colId, newName ->
                                        onRenameCollection(colId, newName)
                                    },
                                    onRequestDeleteCollection = { col ->
                                        pendingDeleteCollection = col
                                    },
                                    onReorderBooks = { colId, newOrder ->
                                        onReorderCollectionBooks(colId, newOrder)
                                    },
                                    onToggleBookInCollection = { colId, book ->
                                        onToggleBooksInCollection(colId, listOf(book))
                                    },
                                    bookFilterQuery = bookFilterQuery,
                                    onBookFilterQueryChange = { bookFilterQuery = it },
                                    pickFilter = pickFilter,
                                    onPickFilterChange = { pickFilter = it },
                                    myUploadPoolSize = myUploadPool.size,
                                    pagedPickBooks = pagedPickBooks,
                                    onPickPageChange = { pickPage = it },
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                )
                            }

                            else -> {
                                NormalBooklistAssignContent(
                                    initialBook = initialBook,
                                    orderedCollections = orderedCollections,
                                    activeCollection = activeCollection,
                                    booksById = allKnownBooksById,
                                    ringColor = glass.sheetBg,
                                    isLoadingMissing = isLoadingInspectBooks,
                                    addedPage = normalAddedPage,
                                    onAddedPageChange = { normalAddedPage = it },
                                    newPlaylistName = newPlaylistName,
                                    onNewPlaylistNameChange = { newPlaylistName = it },
                                    onCreateFirstList = { name ->
                                        val clean = name.trim()
                                        if (clean.isNotEmpty()) {
                                            onCreateCollectionWithBooks(clean, listOfNotNull(initialBook))
                                            celebration?.fireConfetti()
                                            newPlaylistName = ""
                                        }
                                    },
                                    onSelectActiveCollection = { col ->
                                        activeCollectionId = col.id
                                    },
                                    onInspectCollection = { col ->
                                        inspectPage = 0
                                        inspectSearchQuery = ""
                                        inspectingCollectionId = col.id
                                    },
                                    onAddOrToggleInitialBook = { col, book ->
                                        val alreadyIn = col.bookIds.contains(book.id)
                                        onToggleBooksInCollection(col.id, listOf(book))
                                        if (!alreadyIn) celebration?.fireConfetti()
                                    },
                                    onEnterEditMode = { isEditMode = true },
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                )
                            }
                        }
                    }
                }

                // Clean Material 3 Footer action
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    when {
                        inspectingCollection != null -> {
                            TextButton(
                                onClick = { inspectingCollectionId = null },
                                modifier = Modifier.testTag("booklist_inspect_done"),
                            ) {
                                Text(if (isBn) "ফিরে যান" else "Back")
                            }
                        }
                        isEditMode -> {
                            TextButton(
                                onClick = { isEditMode = false },
                                modifier = Modifier.testTag("booklist_edit_done"),
                            ) {
                                Text(if (isBn) "সম্পন্ন" else "Done")
                            }
                        }
                        else -> {
                            TextButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("booklist_dialog_done"),
                            ) {
                                Text(if (isBn) "সম্পন্ন" else "Done")
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDeleteCollection?.let { toDelete ->
        AlertDialog(
            onDismissRequest = { pendingDeleteCollection = null },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "বুকলিস্ট মুছবেন?" else "Delete Booklist?",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Text(
                    text = if (isBn) {
                        "\"${toDelete.name}\" বুকলিস্টটি স্থায়ীভাবে মুছে যাবে। বইগুলো লাইব্রেরিতে আগের মতোই থাকবে।"
                    } else {
                        "\"${toDelete.name}\" will be removed permanently. Books themselves stay in your library."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCollection(toDelete.id)
                        pendingDeleteCollection = null
                    },
                    modifier = Modifier.testTag("booklist_confirm_delete"),
                ) {
                    Text(
                        text = if (isBn) "মুছুন" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteCollection = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun NormalBooklistAssignContent(
    initialBook: Book?,
    orderedCollections: List<BookCollection>,
    activeCollection: BookCollection?,
    booksById: Map<String, Book>,
    ringColor: Color,
    isLoadingMissing: Boolean,
    addedPage: Int,
    onAddedPageChange: (Int) -> Unit,
    newPlaylistName: String,
    onNewPlaylistNameChange: (String) -> Unit,
    onCreateFirstList: (String) -> Unit,
    onSelectActiveCollection: (BookCollection) -> Unit,
    onInspectCollection: (BookCollection) -> Unit,
    onAddOrToggleInitialBook: (BookCollection, Book) -> Unit,
    onEnterEditMode: () -> Unit,
    isBn: Boolean,
    useBnDigits: Boolean,
) {
    val glass = LocalBoooqdGlass.current
    val resolvedAddedBooks = remember(activeCollection?.bookIds, booksById) {
        activeCollection?.bookIds?.distinct()?.mapIndexed { idx, id ->
            booksById[id] ?: Book(
                id = id,
                title = if (isBn) "বই #${idx + 1}" else "Book #${idx + 1}",
                author = "",
                category = "",
                coverUrl = activeCollection.previewCovers.getOrNull(idx),
            )
        }.orEmpty()
    }
    val pagedAdded = remember(resolvedAddedBooks, addedPage) {
        BooklistAssignmentLogic.paginate(resolvedAddedBooks, addedPage, BOOKLIST_INSPECT_PAGE_SIZE)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 530.dp)
            .testTag("booklist_normal_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. Selectable Booklist Rows (NO redundant bookmark/edit/delete icons; signature border on selected row)
        if (orderedCollections.isEmpty()) {
            item(key = "empty_create_first") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newPlaylistName,
                        onValueChange = onNewPlaylistNameChange,
                        placeholder = {
                            Text(
                                text = if (isBn) "প্রথম বুকলিস্টের নাম..." else "Create your first booklist...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("booklist_quick_create_input"),
                    )
                    FilledTonalButton(
                        onClick = { onCreateFirstList(newPlaylistName) },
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
        } else {
            itemsIndexed(orderedCollections, key = { idx, col -> "norm_col_${idx}_${col.id}" }) { _, col ->
                val isSelected = activeCollection?.id == col.id
                val topPreviews = remember(col, booksById) {
                    BooklistAssignmentLogic.resolveTopBookPreviews(
                        collection = col,
                        booksById = booksById,
                        limit = 3,
                    )
                }

                BoooqdGlassSurface(
                    onClick = { onSelectActiveCollection(col) },
                    shape = RoundedCornerShape(16.dp),
                    tone = if (isSelected) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
                    borderColor = if (isSelected) MaterialTheme.colorScheme.primary else glass.border,
                    borderWidth = if (isSelected) 1.4.dp else 0.75.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booklist_row_${col.id}"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelectActiveCollection(col) },
                            modifier = Modifier.testTag("booklist_radio_${col.id}"),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = col.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isBn) {
                                    "${Formatters.number(col.bookCount, useBnDigits)}টি বই"
                                } else {
                                    "${col.bookCount} book${if (col.bookCount == 1) "" else "s"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (topPreviews.isNotEmpty() || col.bookCount > 0) {
                            OverlappingTopBookCircles(
                                books = topPreviews,
                                totalCount = col.bookCount,
                                ringColor = ringColor,
                                useBnDigits = useBnDigits,
                                contentDesc = if (isBn) {
                                    "${col.name}-এর বইগুলো দেখুন"
                                } else {
                                    "View books in ${col.name}"
                                },
                                onClick = { onInspectCollection(col) },
                                modifier = Modifier.testTag("booklist_preview_books_${col.id}"),
                            )
                        }
                    }
                }
            }
        }

        // 2. Middle Book Card with Primary Material 3 "+ Add to Booklist" Button (when opened from a book)
        if (initialBook != null && activeCollection != null) {
            item(key = "target_book_card") {
                val isAlreadyInActive = activeCollection.bookIds.contains(initialBook.id)
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = if (isAlreadyInActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else glass.border,
                    borderWidth = if (isAlreadyInActive) 1.1.dp else 0.85.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booklist_target_book_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BookCoverVisual(
                            book = initialBook,
                            modifier = Modifier.width(54.dp),
                            cornerRadius = 10.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = initialBook.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (initialBook.author.isNotBlank()) {
                                Text(
                                    text = initialBook.author,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            if (isAlreadyInActive) {
                                FilledTonalButton(
                                    onClick = { onAddOrToggleInitialBook(activeCollection, initialBook) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("booklist_add_target_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "যুক্ত হয়েছে" else "Added",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onAddOrToggleInitialBook(activeCollection, initialBook) },
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("booklist_add_target_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to Booklist",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else if (initialBook == null && activeCollection != null) {
            item(key = "manage_hint_banner") {
                BoooqdGlassSurface(
                    onClick = onEnterEditMode,
                    shape = RoundedCornerShape(16.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = glass.border,
                    borderWidth = 0.85.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isBn) "বই যোগ বা সাজাতে উপরের পেন্সিলে ট্যাপ করুন" else "Tap the pencil above to reorder or add books",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // 3. Bottom Section: "Added Books" (Clean M3 list, NO direct edit or delete icons on rows)
        if (activeCollection != null) {
            item(key = "added_books_divider") {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            item(key = "added_books_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isBn) "যুক্ত বইসমূহ" else "Added Books",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBn) {
                            "${Formatters.number(resolvedAddedBooks.size, useBnDigits)}টি"
                        } else {
                            "${resolvedAddedBooks.size}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (isLoadingMissing && resolvedAddedBooks.isNotEmpty()) {
                item(key = "added_books_loading") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text(
                            text = if (isBn) "বইয়ের তথ্য লোড হচ্ছে..." else "Loading books...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (pagedAdded.items.isEmpty()) {
                item(key = "added_books_empty") {
                    Text(
                        text = if (isBn) "এই বুকলিস্টে এখনো কোনো বই নেই।" else "No books added to this booklist yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            } else {
                itemsIndexed(pagedAdded.items, key = { idx, b -> "added_${activeCollection.id}_${idx}_${b.id}" }) { _, book ->
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        borderColor = glass.border,
                        borderWidth = 0.75.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booklist_added_book_${book.id}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BookCoverVisual(
                                book = book,
                                modifier = Modifier.width(30.dp),
                                cornerRadius = 6.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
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
                        }
                    }
                }

                if (pagedAdded.totalPages > 1) {
                    item(key = "added_books_pagination") {
                        PaginationControlsBar(
                            page = pagedAdded.page,
                            totalPages = pagedAdded.totalPages,
                            totalCount = pagedAdded.totalCount,
                            isBn = isBn,
                            useBnDigits = useBnDigits,
                            onPrev = { onAddedPageChange((pagedAdded.page - 1).coerceAtLeast(0)) },
                            onNext = { onAddedPageChange((pagedAdded.page + 1).coerceAtMost(pagedAdded.totalPages - 1)) },
                            prevTag = "booklist_added_prev",
                            nextTag = "booklist_added_next",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditBooklistModeContent(
    orderedCollections: List<BookCollection>,
    activeCollection: BookCollection?,
    booksById: Map<String, Book>,
    myUploadIds: Set<String>,
    newPlaylistName: String,
    onNewPlaylistNameChange: (String) -> Unit,
    renameDraft: String,
    onRenameDraftChange: (String) -> Unit,
    onSelectCollection: (BookCollection) -> Unit,
    onCreateCollection: (String) -> Unit,
    onRenameCollection: (collectionId: String, newName: String) -> Unit,
    onRequestDeleteCollection: (BookCollection) -> Unit,
    onReorderBooks: (collectionId: String, orderedBookIds: List<String>) -> Unit,
    onToggleBookInCollection: (collectionId: String, book: Book) -> Unit,
    bookFilterQuery: String,
    onBookFilterQueryChange: (String) -> Unit,
    pickFilter: BookPickFilter,
    onPickFilterChange: (BookPickFilter) -> Unit,
    myUploadPoolSize: Int,
    pagedPickBooks: BooklistAssignmentLogic.PagedItems<Book>,
    onPickPageChange: (Int) -> Unit,
    isBn: Boolean,
    useBnDigits: Boolean,
) {
    val glass = LocalBoooqdGlass.current
    val editListState = rememberLazyListState()

    // Live drag-and-drop order buffer synced with activeCollection
    val liveOrderIds = remember(activeCollection?.id) { mutableStateListOf<String>() }
    var draggingBookId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeightsPx = remember { mutableStateMapOf<String, Int>() }

    LaunchedEffect(activeCollection?.id, activeCollection?.bookIds) {
        if (draggingBookId == null) {
            liveOrderIds.clear()
            liveOrderIds.addAll(activeCollection?.bookIds.orEmpty().distinct())
        }
    }

    val latestActiveCollectionId by rememberUpdatedState(activeCollection?.id)
    val latestOnReorderBooks by rememberUpdatedState(onReorderBooks)

    fun handleDragStep(bookId: String, deltaY: Float) {
        dragOffsetY += deltaY
        val currentIdx = liveOrderIds.indexOf(bookId)
        if (currentIdx < 0) return

        val currentHeight = (itemHeightsPx[bookId] ?: 140).coerceAtLeast(80).toFloat()
        if (dragOffsetY > currentHeight * 0.55f && currentIdx < liveOrderIds.lastIndex) {
            val nextId = liveOrderIds[currentIdx + 1]
            val swapDist = (itemHeightsPx[nextId] ?: currentHeight.toInt()).coerceAtLeast(80).toFloat()
            val moved = BooklistAssignmentLogic.reorderBookIds(liveOrderIds, currentIdx, currentIdx + 1)
            liveOrderIds.clear()
            liveOrderIds.addAll(moved)
            dragOffsetY -= swapDist
        } else if (dragOffsetY < -currentHeight * 0.55f && currentIdx > 0) {
            val prevId = liveOrderIds[currentIdx - 1]
            val swapDist = (itemHeightsPx[prevId] ?: currentHeight.toInt()).coerceAtLeast(80).toFloat()
            val moved = BooklistAssignmentLogic.reorderBookIds(liveOrderIds, currentIdx, currentIdx - 1)
            liveOrderIds.clear()
            liveOrderIds.addAll(moved)
            dragOffsetY += swapDist
        }
    }

    fun finishDrag() {
        val colId = latestActiveCollectionId
        if (colId != null && liveOrderIds.isNotEmpty()) {
            latestOnReorderBooks(colId, liveOrderIds.toList())
        }
        draggingBookId = null
        dragOffsetY = 0f
    }

    LazyColumn(
        state = editListState,
        userScrollEnabled = draggingBookId == null,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 530.dp)
            .testTag("booklist_edit_mode_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Switch active booklist to manage
        if (orderedCollections.isNotEmpty()) {
            item(key = "edit_switch_lists") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    orderedCollections.forEach { col ->
                        val selected = col.id == activeCollection?.id
                        BoooqdFilterChip(
                            selected = selected,
                            onClick = { onSelectCollection(col) },
                            label = { Text(col.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("booklist_edit_chip_${col.id}"),
                        )
                    }
                }
            }
        }

        // Create new booklist
        item(key = "edit_create_new") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = onNewPlaylistNameChange,
                    placeholder = {
                        Text(
                            text = if (isBn) "নতুন বুকলিস্টের নাম..." else "New booklist name...",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("booklist_quick_create_input"),
                )
                FilledTonalButton(
                    onClick = { onCreateCollection(newPlaylistName) },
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

        // Rename & Delete active booklist
        if (activeCollection != null) {
            item(key = "edit_rename_delete") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(16.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = glass.border,
                    borderWidth = 0.85.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = onRenameDraftChange,
                                label = { Text(if (isBn) "লিস্টের নাম" else "Booklist name") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("booklist_rename_input"),
                            )
                            val canSaveRename = renameDraft.trim().isNotEmpty() &&
                                renameDraft.trim() != activeCollection.name.trim()
                            FilledTonalButton(
                                onClick = { onRenameCollection(activeCollection.id, renameDraft) },
                                enabled = canSaveRename,
                                shape = CircleShape,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("booklist_rename_save"),
                            ) {
                                Text(if (isBn) "সেভ" else "Save")
                            }
                        }

                        OutlinedButton(
                            onClick = { onRequestDeleteCollection(activeCollection) },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("booklist_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isBn) "এই বুকলিস্টটি মুছুন" else "Delete Booklist",
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            // Drag-and-drop book ordering section
            item(key = "edit_reorder_header") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isBn) "বইয়ের ক্রম সাজান (টেনে আগে-পরে নিন)" else "Arrange Books (Drag & Drop)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = Formatters.number(liveOrderIds.size, useBnDigits),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (liveOrderIds.isEmpty()) {
                item(key = "edit_reorder_empty") {
                    Text(
                        text = if (isBn) "এই লিস্টে কোনো বই নেই। নিচ থেকে বই যোগ করুন।" else "No books in this list yet. Add books below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(liveOrderIds, key = { _, id -> "drag_${activeCollection.id}_$id" }) { index, bookId ->
                    val book = booksById[bookId] ?: Book(
                        id = bookId,
                        title = if (isBn) "বই #${index + 1}" else "Book #${index + 1}",
                        author = "",
                        category = "",
                        coverUrl = activeCollection.previewCovers.getOrNull(index),
                    )
                    val isDragging = draggingBookId == bookId
                    val yOffset = if (isDragging) dragOffsetY else 0f

                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        tone = if (isDragging) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
                        borderColor = if (isDragging) MaterialTheme.colorScheme.primary else glass.border,
                        borderWidth = if (isDragging) 1.6.dp else 0.75.dp,
                        shadowElevation = if (isDragging) 8.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .zIndex(if (isDragging) 10f else 0f)
                            .onSizeChanged { sz ->
                                if (sz.height > 0) itemHeightsPx[bookId] = sz.height
                            }
                            .graphicsLayer {
                                translationY = yOffset
                                val s = if (isDragging) 1.02f else 1f
                                scaleX = s
                                scaleY = s
                            }
                            .pointerInput(bookId) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = {
                                        draggingBookId = bookId
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        handleDragStep(bookId, dragAmount.y)
                                    },
                                    onDragEnd = { finishDrag() },
                                    onDragCancel = { finishDrag() },
                                )
                            }
                            .testTag("booklist_reorder_row_$bookId"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .pointerInput(bookId) {
                                        detectDragGestures(
                                            onDragStart = {
                                                draggingBookId = bookId
                                                dragOffsetY = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                handleDragStep(bookId, dragAmount.y)
                                            },
                                            onDragEnd = { finishDrag() },
                                            onDragCancel = { finishDrag() },
                                        )
                                    }
                                    .testTag("booklist_reorder_handle_$bookId"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DragHandle,
                                    contentDescription = if (isBn) "${book.title} টেনে সাজান" else "Drag to reorder ${book.title}",
                                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = Formatters.digits((index + 1).toString().padStart(2, '0'), useBnDigits),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.width(20.dp),
                            )
                            BookCoverVisual(
                                book = book,
                                modifier = Modifier.width(30.dp),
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
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onToggleBookInCollection(activeCollection.id, book) },
                                modifier = Modifier.testTag("booklist_edit_remove_$bookId"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RemoveCircleOutline,
                                    contentDescription = if (isBn) "লিস্ট থেকে সরান" else "Remove from list",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Add existing books / My Uploads directly into the active booklist inside Edit Mode
            item(key = "edit_add_books_header") {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (isBn) "লিস্টে আরও বই যোগ বা বাদ দিন" else "Add or Remove Existing Books",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }

            item(key = "edit_pick_filters") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bookFilterQuery,
                        onValueChange = onBookFilterQueryChange,
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        trailingIcon = {
                            if (bookFilterQuery.isNotEmpty()) {
                                IconButton(onClick = { onBookFilterQueryChange("") }) {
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
                            onClick = { onPickFilterChange(BookPickFilter.ALL) },
                            label = { Text(if (isBn) "সব বই" else "All Books") },
                            modifier = Modifier.testTag("booklist_filter_all"),
                        )
                        BoooqdFilterChip(
                            selected = pickFilter == BookPickFilter.MY_UPLOADS,
                            onClick = { onPickFilterChange(BookPickFilter.MY_UPLOADS) },
                            label = {
                                Text(
                                    if (isBn) {
                                        "আমার আপলোড (${Formatters.number(myUploadPoolSize, useBnDigits)})"
                                    } else {
                                        "My Uploads ($myUploadPoolSize)"
                                    },
                                )
                            },
                            modifier = Modifier.testTag("booklist_filter_my_uploads"),
                        )
                        BoooqdFilterChip(
                            selected = pickFilter == BookPickFilter.NEW_UNLISTED,
                            onClick = { onPickFilterChange(BookPickFilter.NEW_UNLISTED) },
                            label = { Text(if (isBn) "নতুন / তালিকাভুক্ত নয়" else "New / Not in Lists") },
                            modifier = Modifier.testTag("booklist_filter_unlisted"),
                        )
                    }
                }
            }

            if (pagedPickBooks.items.isEmpty()) {
                item(key = "edit_pick_empty") {
                    Text(
                        text = if (isBn) "কোনো বই পাওয়া যায়নি।" else "No matching books found.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                itemsIndexed(pagedPickBooks.items, key = { idx, b -> "edit_pick_${pickFilter.name}_${idx}_${b.id}" }) { _, candBook ->
                    val isInList = activeCollection.bookIds.contains(candBook.id)
                    SelectableBookPickRow(
                        book = candBook,
                        isSelected = isInList,
                        isMyUpload = myUploadIds.contains(candBook.id),
                        isBn = isBn,
                        rowTag = "booklist_pick_book_${candBook.id}",
                        onToggle = { onToggleBookInCollection(activeCollection.id, candBook) },
                    )
                }

                if (pagedPickBooks.totalPages > 1) {
                    item(key = "edit_pick_pagination") {
                        PaginationControlsBar(
                            page = pagedPickBooks.page,
                            totalPages = pagedPickBooks.totalPages,
                            totalCount = pagedPickBooks.totalCount,
                            isBn = isBn,
                            useBnDigits = useBnDigits,
                            onPrev = { onPickPageChange((pagedPickBooks.page - 1).coerceAtLeast(0)) },
                            onNext = { onPickPageChange((pagedPickBooks.page + 1).coerceAtMost(pagedPickBooks.totalPages - 1)) },
                            prevTag = "booklist_pick_prev",
                            nextTag = "booklist_pick_next",
                        )
                    }
                }
            }
        }
    }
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
    circleSize: Dp = 26.dp,
) {
    val shown = books.take(3)
    val extra = (totalCount - shown.size).coerceAtLeast(0)
    val step = 16.dp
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
                                modifier = Modifier.size(13.dp),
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
) {
    val glass = LocalBoooqdGlass.current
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
                        text = if (isBn) "এই বুকলিস্টে যোগ করুন" else "Add to this Booklist",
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
            itemsIndexed(paged.items, key = { idxInPage, b -> "insp_${idxInPage}_${b.id}" }) { idxInPage, book ->
                val globalIndex = paged.page * BOOKLIST_INSPECT_PAGE_SIZE + idxInPage + 1
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    tone = BoooqdGlassTone.SUBTLE,
                    borderColor = glass.border,
                    borderWidth = 0.75.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("booklist_inspect_book_${book.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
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
                            modifier = Modifier.width(30.dp),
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
    isMyUpload: Boolean,
    isBn: Boolean,
    rowTag: String,
    onToggle: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        tone = if (isSelected) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else glass.border,
        borderWidth = if (isSelected) 1.25.dp else 0.75.dp,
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
        }
    }
}
