package com.example.openshelf.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.BooklistMultiAssignDialog
import com.example.openshelf.ui.components.CollectionSpineShelfGraphic
import com.example.openshelf.ui.components.PaginationControlsBar
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale

@Composable
internal fun CollectionDetailOverlay(
    collection: BookCollection,
    books: List<Book>,
    isLoading: Boolean,
    canManageCollection: Boolean,
    currentUserId: String?,
    isAdminOrMod: Boolean,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book>,
    myUploads: List<Book>,
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks>,
    isSavedPublicCollection: Boolean = false,
    onToggleSavePublicCollection: () -> Unit = {},
    lang: AppLang,
    useBnDigits: Boolean,
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
    onBack: () -> Unit,
    onSelectBook: (Book) -> Unit,
    onQuickRead: (Book) -> Unit,
    onExploreAuthor: (String) -> Unit,
    onRemoveBookFromLocal: (String) -> Unit,
    onToggleCollectionBooks: (String, List<Book>) -> Unit,
    onCreateCollectionWithBooks: (String, List<Book>) -> Unit,
    onReorderCollectionBooks: (String, List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onUpdateCollectionMetadata: (String, String, String) -> Unit = { _, _, _ -> },
    onDeleteCollectionById: (String) -> Unit = {},
    onDeleteLocalCollection: () -> Unit,
    onCustomizeCopy: () -> Unit = {},
    onQuickEditBook: (Book, String, String, String, String, String) -> Unit = { _, _, _, _, _, _ -> },
) {
    BackHandler(onBack = onBack)
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    var showAddBooksDialog by remember { mutableStateOf(false) }
    var showEditCollectionDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var inlineReorderMode by remember(collection.id) { mutableStateOf(false) }
    var editingBook by remember { mutableStateOf<Book?>(null) }
    var detailPage by remember(collection.id) { mutableIntStateOf(0) }
    val detailPageSize = 15
    val myUploadIds = remember(myUploads) { myUploads.mapTo(HashSet(myUploads.size)) { it.id } }
    val pagedDetailBooks = remember(books, detailPage) {
        BooklistAssignmentLogic.paginate(books, detailPage, detailPageSize)
    }

    BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("collection_detail_back"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                    )
                }
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (canManageCollection) {
                    IconButton(
                        onClick = { showEditCollectionDialog = true },
                        modifier = Modifier.testTag("collection_edit_info_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = if (isBn) "তথ্য সম্পাদনা" else "Edit booklist details",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = { showAddBooksDialog = true },
                        modifier = Modifier.testTag("collection_top_add_books_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistAdd,
                            contentDescription = if (isBn) "বই যোগ ও সাজান" else "Manage books in booklist",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirmDialog = true },
                        modifier = Modifier.testTag("collection_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = if (isBn) "বুকলিস্ট মুছুন" else "Delete booklist",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                } else if (!collection.id.startsWith("col_author_")) {
                    IconButton(
                        onClick = onCustomizeCopy,
                        modifier = Modifier.testTag("collection_top_customize_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LibraryAdd,
                            contentDescription = if (isBn) "আমার লিস্ট হিসেবে এডিট করুন" else "Customize as my booklist",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = onToggleSavePublicCollection,
                        modifier = Modifier.testTag("collection_save_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (isSavedPublicCollection) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (isSavedPublicCollection) {
                                if (isBn) "সংরক্ষিত থেকে সরান" else "Remove saved booklist"
                            } else {
                                if (isBn) "বুকলিস্ট সংরক্ষণ করুন" else "Save booklist"
                            },
                            tint = if (isSavedPublicCollection) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            HorizontalDivider(color = glass.borderSubtle)

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                item(key = "col_showcase") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tone = BoooqdGlassTone.CARD,
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(164.dp),
                            ) {
                                val normalizedCover = remember(collection.coverUrl) {
                                    collection.coverUrl?.trim()?.takeIf { it.isNotBlank() }
                                }
                                var coverLoaded by remember(normalizedCover) { mutableStateOf(false) }
                                if (normalizedCover.isNullOrBlank() || !coverLoaded) {
                                    CollectionSpineShelfGraphic(collection)
                                }
                                if (!normalizedCover.isNullOrBlank()) {
                                    AsyncImage(
                                        model = normalizedCover,
                                        contentDescription = collection.name,
                                        contentScale = ContentScale.Crop,
                                        onSuccess = { coverLoaded = true },
                                        onError = { coverLoaded = false },
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = collection.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${Formatters.number(collection.bookCount, useBnDigits)}" +
                                        (if (isBn) "টি বই" else " books") +
                                        if (!collection.authorFocus.isNullOrBlank()) " · ${collection.authorFocus}" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                if (!collection.description.isNullOrBlank()) {
                                    Text(
                                        text = collection.description,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (books.isNotEmpty() || canManageCollection || !collection.id.startsWith("col_author_")) {
                                    Spacer(Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (books.isNotEmpty()) {
                                            val playInteraction = remember { MutableInteractionSource() }
                                            Button(
                                                onClick = { onQuickRead(books.first()) },
                                                interactionSource = playInteraction,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .boooqdPressScale(playInteraction)
                                                    .weight(1f)
                                                    .height(48.dp),
                                            ) {
                                                Icon(Icons.Rounded.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = if (isBn) "পড়া শুরু করুন" else "Start Reading",
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (canManageCollection) {
                                            FilledTonalButton(
                                                onClick = { showAddBooksDialog = true },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .then(if (books.isEmpty()) Modifier.fillMaxWidth() else Modifier)
                                                    .height(48.dp)
                                                    .testTag("collection_add_books_button"),
                                            ) {
                                                Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isBn) "ম্যানেজ" else "Manage Books")
                                            }
                                        } else if (!collection.id.startsWith("col_author_")) {
                                            FilledTonalButton(
                                                onClick = onCustomizeCopy,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .then(if (books.isEmpty()) Modifier.fillMaxWidth() else Modifier)
                                                    .height(48.dp)
                                                    .testTag("collection_customize_copy_button"),
                                            ) {
                                                Icon(Icons.Rounded.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isBn) "কাস্টমাইজ করুন" else "Customize List")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                when {
                    isLoading && books.isEmpty() -> {
                        item(key = "col_loading") {
                            BookListSkeletonRows(count = 4, showRankNumber = true)
                        }
                    }
                    books.isEmpty() -> {
                        item(key = "col_empty") {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp),
                            ) {
                                Text(
                                    text = if (canManageCollection) {
                                        if (isBn) "এই বুকলিস্টে এখনো কোনো বই যোগ করা হয়নি" else "No books added to this booklist yet"
                                    } else {
                                        if (isBn) "এই কালেকশনের বইগুলো ক্যাটালগে খুঁজুন" else "Explore books from this collection in the catalog"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                if (!collection.authorFocus.isNullOrBlank()) {
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { onExploreAuthor(collection.authorFocus) },
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp),
                                    ) {
                                        Text(
                                            if (isBn) "${collection.authorFocus}-এর বই দেখুন" else "Browse ${collection.authorFocus}",
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (canManageCollection && books.size > 1) {
                            item(key = "col_manage_bar") {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (isBn) {
                                            "তালিকার বই (${Formatters.number(books.size, useBnDigits)})"
                                        } else {
                                            "Books in List (${books.size})"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    BoooqdFilterChip(
                                        selected = inlineReorderMode,
                                        onClick = { inlineReorderMode = !inlineReorderMode },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.SwapVert,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        },
                                        label = { Text(if (isBn) "ক্রম সাজান" else "Reorder") },
                                        modifier = Modifier.testTag("collection_inline_reorder_toggle"),
                                    )
                                }
                            }
                        }
                        itemsIndexed(pagedDetailBooks.items, key = { idxInPage, book -> "col_bk_${idxInPage}_${book.id}" }) { idxInPage, book ->
                            val globalIdx = pagedDetailBooks.page * detailPageSize + idxInPage
                            val rankNum = globalIdx + 1
                            val canEditThisBook = (currentUserId != null && book.uploaderId == currentUserId) ||
                                myUploadIds.contains(book.id) || isAdminOrMod
                            BoooqdGlassSurface(
                                onClick = { onSelectBook(book) },
                                shape = RoundedCornerShape(16.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(10.dp),
                                ) {
                                    Text(
                                        text = Formatters.digits(rankNum.toString().padStart(2, '0'), useBnDigits),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.width(26.dp),
                                    )
                                    BookCoverVisual(
                                        book = book,
                                        modifier = Modifier.width(50.dp),
                                        cornerRadius = 7.dp,
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = book.author,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val sizeLabel = Formatters.fileSize(book.sizeBytes, useBnDigits)
                                        if (sizeLabel.isNotEmpty() || book.category.isNotBlank()) {
                                            Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = listOf(book.category, sizeLabel)
                                                    .filter { it.isNotBlank() }
                                                    .joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (canManageCollection && inlineReorderMode) {
                                        if (globalIdx > 0) {
                                            IconButton(
                                                onClick = {
                                                    val ids = books.map { it.id }
                                                    val moved = BooklistAssignmentLogic.reorderBookIds(ids, globalIdx, globalIdx - 1)
                                                    onReorderCollectionBooks(collection.id, moved)
                                                },
                                                modifier = Modifier.testTag("collection_move_up_${book.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowUp,
                                                    contentDescription = if (isBn) "উপরে নিন" else "Move up",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                        if (globalIdx < books.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    val ids = books.map { it.id }
                                                    val moved = BooklistAssignmentLogic.reorderBookIds(ids, globalIdx, globalIdx + 1)
                                                    onReorderCollectionBooks(collection.id, moved)
                                                },
                                                modifier = Modifier.testTag("collection_move_down_${book.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                                    contentDescription = if (isBn) "নিচে নিন" else "Move down",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    } else if (canEditThisBook) {
                                        IconButton(
                                            onClick = { editingBook = book },
                                            modifier = Modifier.testTag("collection_edit_book_${book.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Edit,
                                                contentDescription = if (isBn) "বই সম্পাদনা করুন" else "Edit uploaded book",
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (canManageCollection) {
                                        IconButton(
                                            onClick = { onRemoveBookFromLocal(book.id) },
                                            modifier = Modifier.testTag("collection_remove_book_${book.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.RemoveCircleOutline,
                                                contentDescription = if (isBn) "সরিয়ে ফেলুন" else "Remove book",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pagedDetailBooks.totalPages > 1) {
                            item(key = "collection_detail_pagination") {
                                PaginationControlsBar(
                                    page = pagedDetailBooks.page,
                                    totalPages = pagedDetailBooks.totalPages,
                                    totalCount = pagedDetailBooks.totalCount,
                                    isBn = isBn,
                                    useBnDigits = useBnDigits,
                                    onPrev = { detailPage = (pagedDetailBooks.page - 1).coerceAtLeast(0) },
                                    onNext = { detailPage = (pagedDetailBooks.page + 1).coerceAtMost(pagedDetailBooks.totalPages - 1) },
                                    prevTag = "collection_detail_prev",
                                    nextTag = "collection_detail_next",
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddBooksDialog) {
        BooklistMultiAssignDialog(
            initialBook = null,
            localCollections = localCollections,
            candidateBooks = candidateBooks,
            myUploads = myUploads,
            userCreatedAuthorGroups = userCreatedAuthorGroups,
            lang = lang,
            useBnDigits = useBnDigits,
            preselectedCollectionId = collection.id,
            startInEditMode = true,
            onLoadBooksByIds = onLoadBooksByIds,
            onToggleBooksInCollection = onToggleCollectionBooks,
            onCreateCollectionWithBooks = onCreateCollectionWithBooks,
            onReorderCollectionBooks = onReorderCollectionBooks,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollectionById,
            onDismiss = { showAddBooksDialog = false },
        )
    }

    if (showEditCollectionDialog) {
        var nameDraft by remember(collection.id) { mutableStateOf(collection.name) }
        var descDraft by remember(collection.id) { mutableStateOf(collection.description.orEmpty()) }
        var toneDraft by remember(collection.id) { mutableStateOf(collection.accentTone) }
        val tones = remember { listOf("evergreen", "teal", "indigo", "terracotta", "plum", "amber") }
        AlertDialog(
            onDismissRequest = { showEditCollectionDialog = false },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "বুকলিস্ট তথ্য সম্পাদনা" else "Edit Booklist Info",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text(if (isBn) "বুকলিস্টের নাম" else "Booklist Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_meta_name_input"),
                    )
                    OutlinedTextField(
                        value = descDraft,
                        onValueChange = { descDraft = it },
                        label = { Text(if (isBn) "বিবরণ (ঐচ্ছিক)" else "Description (optional)") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("collection_meta_desc_input"),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tones.forEach { t ->
                            BoooqdFilterChip(
                                selected = toneDraft.equals(t, ignoreCase = true),
                                onClick = { toneDraft = t },
                                label = { Text(t.replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateCollectionMetadata(nameDraft, descDraft, toneDraft)
                        showEditCollectionDialog = false
                    },
                    enabled = nameDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("collection_meta_save_button"),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditCollectionDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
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
                        "\"${collection.name}\" বুকলিস্টটি স্থায়ীভাবে মুছে যাবে। বইগুলো লাইব্রেরিতে আগের মতোই থাকবে।"
                    } else {
                        "\"${collection.name}\" will be deleted permanently. The books themselves stay in the library."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmDialog = false
                        onDeleteLocalCollection()
                    },
                    modifier = Modifier.testTag("collection_confirm_delete_button"),
                ) {
                    Text(
                        text = if (isBn) "মুছুন" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    editingBook?.let { targetBook ->
        var titleDraft by remember(targetBook.id) { mutableStateOf(targetBook.title) }
        var authorDraft by remember(targetBook.id) { mutableStateOf(targetBook.author) }
        var catDraft by remember(targetBook.id) { mutableStateOf(targetBook.category) }
        var descDraft by remember(targetBook.id) { mutableStateOf(targetBook.description.orEmpty()) }
        var langDraft by remember(targetBook.id) { mutableStateOf(targetBook.language.ifBlank { "bn" }) }
        AlertDialog(
            onDismissRequest = { editingBook = null },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "আপলোড করা বই সম্পাদনা" else "Edit Uploaded Book",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = titleDraft,
                        onValueChange = { titleDraft = it },
                        label = { Text(if (isBn) "বইয়ের নাম" else "Book Title") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_title"),
                    )
                    OutlinedTextField(
                        value = authorDraft,
                        onValueChange = { authorDraft = it },
                        label = { Text(if (isBn) "লেখক" else "Author") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_author"),
                    )
                    OutlinedTextField(
                        value = catDraft,
                        onValueChange = { catDraft = it },
                        label = { Text(if (isBn) "বিভাগ" else "Category") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_category"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("bn" to "বাংলা", "en" to "English").forEach { (code, label) ->
                            BoooqdFilterChip(
                                selected = langDraft.equals(code, ignoreCase = true),
                                onClick = { langDraft = code },
                                label = { Text(label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = descDraft,
                        onValueChange = { descDraft = it },
                        label = { Text(if (isBn) "সংক্ষিপ্ত বিবরণ" else "Description") },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_edit_book_desc"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onQuickEditBook(targetBook, titleDraft, authorDraft, catDraft, descDraft, langDraft)
                        editingBook = null
                    },
                    enabled = titleDraft.trim().isNotEmpty() && authorDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("quick_edit_book_save"),
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingBook = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
