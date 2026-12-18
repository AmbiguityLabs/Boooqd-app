package com.example.openshelf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistSearchCandidate
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.Formatters

@Composable
fun BooklistMultiAssignDialog(
    initialBook: Book? = null,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book> = emptyList(),
    historyBooks: List<Book> = emptyList(),
    bookmarkBooks: List<Book> = emptyList(),
    myUploads: List<Book> = emptyList(),
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    lang: AppLang,
    useBnDigits: Boolean,
    preselectedCollectionId: String? = null,
    startInEditMode: Boolean = false,
    initialWorkspaceTab: Int = 0,
    booklistSearchQuery: String = "",
    booklistSearchResults: List<BooklistSearchCandidate> = emptyList(),
    isBooklistSearching: Boolean = false,
    onBooklistSearchQueryChange: (String) -> Unit = {},
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
    onToggleBooksInCollection: (collectionId: String, books: List<Book>) -> Unit,
    onAddBooksToCollections: ((Set<String>, List<Book>) -> Unit)? = null,
    onRemoveBooksFromCollection: ((String, Set<String>) -> Unit)? = null,
    onCreateCollectionWithBooks: (name: String, books: List<Book>) -> Unit,
    onReorderCollectionBooks: (collectionId: String, orderedBookIds: List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (collectionId: String, newName: String) -> Unit = { _, _ -> },
    onDeleteCollection: (collectionId: String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var openWorkspaceFromQuick by remember(initialBook?.id, startInEditMode) {
        mutableStateOf(initialBook == null || startInEditMode)
    }

    if (initialBook != null && !openWorkspaceFromQuick) {
        QuickAddBookToBooklistSheet(
            book = initialBook,
            localCollections = localCollections,
            candidateBooks = candidateBooks,
            lang = lang,
            useBnDigits = useBnDigits,
            onToggleBookInCollection = { colId, b ->
                onToggleBooksInCollection(colId, listOf(b))
            },
            onCreateCollectionWithBook = { name, b ->
                onCreateCollectionWithBooks(name, listOf(b))
            },
            onOpenFullWorkspace = { openWorkspaceFromQuick = true },
            onDismiss = onDismiss,
        )
    } else {
        BooklistDatabaseWorkspaceSheet(
            localCollections = localCollections,
            candidateBooks = candidateBooks,
            historyBooks = historyBooks,
            bookmarkBooks = bookmarkBooks,
            myUploads = myUploads,
            userCreatedAuthorGroups = userCreatedAuthorGroups,
            booklistSearchQuery = booklistSearchQuery,
            booklistSearchResults = booklistSearchResults,
            isBooklistSearching = isBooklistSearching,
            lang = lang,
            useBnDigits = useBnDigits,
            preselectedCollectionId = preselectedCollectionId,
            initialTab = initialWorkspaceTab,
            onBooklistSearchQueryChange = onBooklistSearchQueryChange,
            onLoadBooksByIds = onLoadBooksByIds,
            onAddBooksToCollections = { targetIds, books ->
                if (onAddBooksToCollections != null) {
                    onAddBooksToCollections(targetIds, books)
                } else {
                    targetIds.forEach { id -> onToggleBooksInCollection(id, books) }
                }
            },
            onRemoveBooksFromCollection = { colId, bookIds ->
                if (onRemoveBooksFromCollection != null) {
                    onRemoveBooksFromCollection(colId, bookIds)
                } else {
                    val colBooks = (candidateBooks + historyBooks + bookmarkBooks + myUploads)
                        .filter { it.id in bookIds }
                        .distinctBy { it.id }
                    if (colBooks.isNotEmpty()) {
                        onToggleBooksInCollection(colId, colBooks)
                    }
                }
            },
            onCreateCollectionWithBooks = onCreateCollectionWithBooks,
            onReorderCollectionBooks = onReorderCollectionBooks,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollection,
            onDismiss = onDismiss,
        )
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
