package com.example.openshelf.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistAddCheck
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BooklistCandidateSource
import com.example.openshelf.model.BooklistSearchCandidate
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import java.util.Locale

private enum class DatabasePickerFilter {
    ALL,
    DATABASE,
    HISTORY,
    ACTIVITY,
    NOT_IN_LIST,
}

private fun booklistAccentColor(tone: String): Color = when (tone.lowercase(Locale.US)) {
    "cobalt", "teal" -> Color(0xFF0369A1)
    "indigo" -> Color(0xFF364FC7)
    "plum" -> Color(0xFF6D28D9)
    "crimson", "terracotta" -> Color(0xFF9F1239)
    "amber" -> Color(0xFFB45309)
    else -> Color(0xFF0F5E54)
}

/**
 * Flow A: Focused, 1-tap "Add to Booklist" sheet opened before reading a book (BookDetailScreen
 * or single-book quick action). Immediately lists existing booklists so the reader taps a list
 * once to add/remove it cleanly, plus a quick inline "+ Create Booklist" option.
 */
@Composable
fun QuickAddBookToBooklistSheet(
    book: Book,
    localCollections: List<BookCollection>,
    candidateBooks: List<Book>,
    lang: AppLang,
    useBnDigits: Boolean,
    onToggleBookInCollection: (collectionId: String, book: Book) -> Unit,
    onCreateCollectionWithBook: (name: String, book: Book) -> Unit,
    onOpenFullWorkspace: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val booksById = remember(book, candidateBooks) {
        (listOf(book) + candidateBooks).associateBy { it.id }
    }

    var filterQuery by remember { mutableStateOf("") }
    var showCreateInline by remember(localCollections.isEmpty()) {
        mutableStateOf(localCollections.isEmpty())
    }
    var newListName by remember { mutableStateOf("") }

    val filteredCollections = remember(localCollections, filterQuery) {
        val q = filterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) localCollections
        else localCollections.filter { it.name.lowercase(Locale.US).contains(q) }
    }
    val memberCount = remember(localCollections, book.id) {
        localCollections.count { it.bookIds.contains(book.id) }
    }

    BackHandler(onBack = onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.46f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(26.dp),
                tone = BoooqdGlassTone.SHEET,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 500.dp)
                    .heightIn(max = 620.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .testTag("quick_add_booklist_sheet"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Drag handle visual
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
                    )

                    // Target Book Compact Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        BookCoverVisual(
                            book = book,
                            modifier = Modifier.width(44.dp),
                            cornerRadius = 7.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to Booklist",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = listOf(book.title, book.author)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (memberCount > 0) {
                                Text(
                                    text = if (isBn) {
                                        "${Formatters.number(memberCount, useBnDigits)}টি বুকলিস্টে আছে"
                                    } else {
                                        "In $memberCount booklist${if (memberCount == 1) "" else "s"}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("quick_booklist_close"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                            )
                        }
                    }

                    HorizontalDivider(color = glass.borderSubtle)

                    // Inline creator only shown when expanded or when user has zero booklists
                    AnimatedVisibility(visible = showCreateInline) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = glass.cardBg,
                            border = androidx.compose.foundation.BorderStroke(0.75.dp, glass.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (isBn) "নতুন বুকলিস্ট তৈরি করুন" else "New booklist",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    if (localCollections.isNotEmpty()) {
                                        IconButton(
                                            onClick = {
                                                showCreateInline = false
                                                newListName = ""
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = if (isBn) "বাতিল" else "Cancel",
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    OutlinedTextField(
                                        value = newListName,
                                        onValueChange = { newListName = it },
                                        placeholder = {
                                            Text(if (isBn) "বুকলিস্টের নাম..." else "Booklist name...")
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = glass.orbBg,
                                            unfocusedContainerColor = glass.orbBg,
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            unfocusedBorderColor = glass.border,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quick_create_booklist_input"),
                                    )
                                    Button(
                                        onClick = {
                                            val clean = newListName.trim()
                                            if (clean.isNotEmpty()) {
                                                onCreateCollectionWithBook(clean, book)
                                                newListName = ""
                                                showCreateInline = false
                                            }
                                        },
                                        enabled = newListName.trim().isNotEmpty(),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("quick_create_booklist_confirm"),
                                    ) {
                                        Text(if (isBn) "তৈরি" else "Create")
                                    }
                                }
                            }
                        }
                    }

                    // Section header row with subtle Manage All link
                    if (localCollections.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isBn) "আপনার বুকলিস্ট" else "YOUR BOOKLISTS",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (onOpenFullWorkspace != null) {
                                TextButton(
                                    onClick = onOpenFullWorkspace,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("quick_open_full_workspace"),
                                ) {
                                    Text(
                                        text = if (isBn) "সব ম্যানেজ" else "Manage all",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                        }
                    }


                    // Filter box if user has more than 5 lists
                    if (localCollections.size > 5) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                if (filterQuery.isNotEmpty()) {
                                    IconButton(onClick = { filterQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = if (isBn) "মুছুন" else "Clear", modifier = Modifier.size(18.dp))
                                    }
                                }
                            },
                            placeholder = {
                                Text(if (isBn) "বুকলিস্ট খুঁজুন..." else "Filter your booklists...")
                            },
                            singleLine = true,
                            shape = CircleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = glass.orbBg,
                                unfocusedContainerColor = glass.orbBg,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quick_booklist_filter_input"),
                        )
                    }

                    // Existing Booklists List — 1-Tap Instant Add/Remove
                    if (filteredCollections.isEmpty()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 22.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CollectionsBookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (localCollections.isEmpty()) {
                                    if (isBn) "আপনার এখনো কোনো বুকলিস্ট নেই। উপরে নাম লিখে তৈরি করুন।" else "You don't have any booklists yet. Create one above."
                                } else {
                                    if (isBn) "কোনো বুকলিস্ট মেলেনি।" else "No matching booklists."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .heightIn(max = 330.dp)
                                .testTag("quick_existing_booklists_list"),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                filteredCollections,
                                key = { idx, col -> "qcol_${idx}_${col.id}" },
                            ) { _, col ->
                                val isAdded = col.bookIds.contains(book.id)
                                val topCovers = remember(col.id, col.bookIds, col.previewCovers, booksById) {
                                    BooklistAssignmentLogic.resolveTopBookPreviews(col, booksById, limit = 3)
                                }
                                val listCount = maxOf(col.bookCount, col.bookIds.size)
                                val accent = remember(col.accentTone) { booklistAccentColor(col.accentTone) }

                                val coverThumb = topCovers.firstOrNull()
                                Surface(
                                    onClick = { onToggleBookInCollection(col.id, book) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isAdded) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (glass.isDark) 0.42f else 0.55f)
                                    } else {
                                        glass.cardSubtleBg
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isAdded) 1.25.dp else 0.75.dp,
                                        color = if (isAdded) MaterialTheme.colorScheme.primary else glass.border,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quick_booklist_row_${col.id}"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                    ) {
                                        // Clean single rounded-square thumbnail so the booklist title stays readable
                                        if (coverThumb != null) {
                                            BookCoverVisual(
                                                book = coverThumb,
                                                modifier = Modifier.width(38.dp),
                                                cornerRadius = 7.dp,
                                            )
                                        } else {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(38.dp, 48.dp)
                                                    .clip(RoundedCornerShape(7.dp))
                                                    .background(accent.copy(alpha = 0.16f)),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.CollectionsBookmark,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }

                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = col.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (isAdded) FontWeight.Bold else FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (isBn) {
                                                    "${Formatters.number(listCount, useBnDigits)}টি বই"
                                                } else {
                                                    "$listCount book${if (listCount == 1) "" else "s"}"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isAdded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isAdded) MaterialTheme.colorScheme.primary else Color.Transparent,
                                                )
                                                .border(
                                                    width = if (isAdded) 0.dp else 1.25.dp,
                                                    color = if (isAdded) Color.Transparent else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape,
                                                ),
                                        ) {
                                            Icon(
                                                imageVector = if (isAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                                contentDescription = if (isAdded) {
                                                    if (isBn) "যুক্ত আছে" else "Added"
                                                } else {
                                                    if (isBn) "যোগ করুন" else "Add"
                                                },
                                                tint = if (isAdded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = glass.borderSubtle)

                    // Balanced footer: secondary New List action + primary Done button safely above gesture bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    ) {
                        if (!showCreateInline) {
                            FilledTonalButton(
                                onClick = { showCreateInline = true },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("quick_new_booklist_toggle"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isBn) "নতুন লিস্ট" else "New list",
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("quick_booklist_done"),
                        ) {
                            Text(
                                text = if (isBn) "সম্পন্ন" else "Done",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Flow B: Full-screen Booklist Workspace opened from the main Booklists tab or Collection Detail.
 * Supports:
 * 1) Selecting 1 or multiple target booklists (plus quick-creating new ones).
 * 2) Live remote book database search (`onBooklistSearchQueryChange` / `booklistSearchResults`) + history/activity browsing.
 * 3) Multi-selection to add multiple books to one or more booklists in one batch.
 * 4) Multi-selection removal tab ("Manage & Remove") to batch-remove multiple books from a booklist, plus reorder/rename/delete.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BooklistDatabaseWorkspaceSheet(
    localCollections: List<BookCollection>,
    candidateBooks: List<Book>,
    historyBooks: List<Book> = emptyList(),
    bookmarkBooks: List<Book> = emptyList(),
    myUploads: List<Book>,
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    booklistSearchQuery: String,
    booklistSearchResults: List<BooklistSearchCandidate>,
    isBooklistSearching: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    preselectedCollectionId: String? = null,
    initialTab: Int = 0, // 0 = Add from Database, 1 = Manage & Remove
    onBooklistSearchQueryChange: (String) -> Unit,
    onLoadBooksByIds: (suspend (List<String>) -> List<Book>)? = null,
    onAddBooksToCollections: (Set<String>, List<Book>) -> Unit,
    onRemoveBooksFromCollection: (String, Set<String>) -> Unit,
    onCreateCollectionWithBooks: (String, List<Book>) -> Unit,
    onReorderCollectionBooks: (String, List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onDeleteCollection: (String) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current

    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val selectedTargetIds = remember(localCollections.map { it.id }, preselectedCollectionId) {
        mutableStateMapOf<String, Boolean>().apply {
            val initialTarget = preselectedCollectionId?.takeIf { id -> localCollections.any { it.id == id } }
                ?: localCollections.firstOrNull()?.id
            if (initialTarget != null) {
                put(initialTarget, true)
            }
        }
    }
    var activeManageCollectionId by remember(preselectedCollectionId, localCollections) {
        mutableStateOf(
            preselectedCollectionId?.takeIf { id -> localCollections.any { it.id == id } }
                ?: localCollections.firstOrNull()?.id,
        )
    }

    LaunchedEffect(localCollections) {
        val validIds = localCollections.map { it.id }.toSet()
        selectedTargetIds.keys.filter { it !in validIds }.forEach { selectedTargetIds.remove(it) }
        if (selectedTargetIds.isEmpty() && localCollections.isNotEmpty()) {
            val fallbackId = preselectedCollectionId?.takeIf { it in validIds } ?: localCollections.first().id
            selectedTargetIds[fallbackId] = true
        }
        if (activeManageCollectionId == null || activeManageCollectionId !in validIds) {
            activeManageCollectionId = preselectedCollectionId?.takeIf { it in validIds }
                ?: localCollections.firstOrNull()?.id
        }
    }

    val activeTargetIds = selectedTargetIds.filterValues { it }.keys.toSet()
    val activeManageCollection = localCollections.firstOrNull { it.id == activeManageCollectionId }
        ?: localCollections.firstOrNull()

    // Hydrate remote books missing from local pool for active target collections
    val fetchedBooksById = remember { mutableStateMapOf<String, Book>() }
    val activeInspectBookIds = activeManageCollection?.bookIds.orEmpty()
    val missingInspectIds = remember(activeInspectBookIds, candidateBooks, fetchedBooksById.size) {
        val localIds = candidateBooks.mapTo(HashSet()) { it.id }
        activeInspectBookIds.filter { it !in localIds && !fetchedBooksById.containsKey(it) }
    }
    var isLoadingManageBooks by remember { mutableStateOf(false) }
    LaunchedEffect(missingInspectIds, onLoadBooksByIds) {
        if (missingInspectIds.isNotEmpty() && onLoadBooksByIds != null) {
            isLoadingManageBooks = true
            val loaded = runCatching { onLoadBooksByIds(missingInspectIds) }.getOrDefault(emptyList())
            loaded.forEach { fetchedBooksById[it.id] = it }
            isLoadingManageBooks = false
        } else {
            isLoadingManageBooks = false
        }
    }

    val allKnownBooksById = remember(candidateBooks, historyBooks, bookmarkBooks, myUploads, booklistSearchResults, fetchedBooksById.size) {
        LinkedHashMap<String, Book>().apply {
            candidateBooks.forEach { put(it.id, it) }
            historyBooks.forEach { put(it.id, it) }
            bookmarkBooks.forEach { put(it.id, it) }
            myUploads.forEach { put(it.id, it) }
            booklistSearchResults.forEach { put(it.book.id, it.book) }
            fetchedBooksById.values.forEach { put(it.id, it) }
        }
    }

    // Multi-select state for ADDING books
    val selectedAddBooks = remember { mutableStateMapOf<String, Book>() }
    var addFilter by remember { mutableStateOf(DatabasePickerFilter.ALL) }

    // Multi-select state for REMOVING books from activeManageCollection
    val selectedRemoveIds = remember(activeManageCollection?.id) { mutableStateMapOf<String, Boolean>() }
    var manageFilterQuery by remember(activeManageCollection?.id) { mutableStateOf("") }

    // Quick Create / Rename / Delete dialogs
    var showCreateDialog by remember { mutableStateOf(false) }
    var newListTitle by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<BookCollection?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<BookCollection?>(null) }

    val historyIds = remember(historyBooks) { historyBooks.mapTo(HashSet()) { it.id } }
    val activityIds = remember(bookmarkBooks, myUploads) {
        (bookmarkBooks.map { it.id } + myUploads.map { it.id }).toSet()
    }
    val myUploadIds = remember(myUploads) { myUploads.mapTo(HashSet()) { it.id } }

    // Build displayed candidates when searching vs browsing default catalog/history
    val displayedCandidates: List<BooklistSearchCandidate> = remember(
        booklistSearchQuery,
        booklistSearchResults,
        candidateBooks,
        historyBooks,
        bookmarkBooks,
        myUploads,
        addFilter,
        activeTargetIds,
        localCollections,
    ) {
        val targetCols = localCollections.filter { it.id in activeTargetIds }
        fun isInAllTargets(bookId: String): Boolean =
            targetCols.isNotEmpty() && targetCols.all { it.bookIds.contains(bookId) }

        val rawList: List<BooklistSearchCandidate> = if (booklistSearchQuery.trim().isNotEmpty()) {
            booklistSearchResults
        } else {
            val ordered = LinkedHashMap<String, Book>()
            val sourceMap = LinkedHashMap<String, MutableSet<BooklistCandidateSource>>()
            fun push(b: Book, src: BooklistCandidateSource) {
                ordered.putIfAbsent(b.id, b)
                sourceMap.getOrPut(b.id) { linkedSetOf() }.add(src)
            }
            historyBooks.forEach { push(it, BooklistCandidateSource.HISTORY) }
            bookmarkBooks.forEach { push(it, BooklistCandidateSource.ACTIVITY) }
            myUploads.forEach { push(it, BooklistCandidateSource.ACTIVITY) }
            candidateBooks.forEach { push(it, BooklistCandidateSource.CATALOG) }
            ordered.values.map { b ->
                BooklistSearchCandidate(
                    book = b,
                    sources = sourceMap[b.id] ?: setOf(BooklistCandidateSource.CATALOG),
                )
            }
        }

        rawList.filter { cand ->
            when (addFilter) {
                DatabasePickerFilter.ALL -> true
                DatabasePickerFilter.DATABASE -> BooklistCandidateSource.CATALOG in cand.sources
                DatabasePickerFilter.HISTORY -> BooklistCandidateSource.HISTORY in cand.sources || cand.book.id in historyIds
                DatabasePickerFilter.ACTIVITY -> BooklistCandidateSource.ACTIVITY in cand.sources || cand.book.id in activityIds
                DatabasePickerFilter.NOT_IN_LIST -> !isInAllTargets(cand.book.id)
            }
        }
    }

    val manageBooksList: List<Book> = remember(activeManageCollection, allKnownBooksById, manageFilterQuery) {
        val col = activeManageCollection ?: return@remember emptyList()
        val resolved = col.bookIds.distinct().mapIndexed { idx, id ->
            allKnownBooksById[id] ?: Book(
                id = id,
                title = if (isBn) "বই #${idx + 1}" else "Book #${idx + 1}",
                author = "",
                category = "",
                coverUrl = col.previewCovers.getOrNull(idx),
            )
        }
        val q = manageFilterQuery.trim().lowercase(Locale.US)
        if (q.isEmpty()) resolved
        else resolved.filter {
            it.title.lowercase(Locale.US).contains(q) ||
                it.author.lowercase(Locale.US).contains(q) ||
                it.category.lowercase(Locale.US).contains(q)
        }
    }

    BackHandler {
        onBooklistSearchQueryChange("")
        onDismiss()
    }

    Dialog(
        onDismissRequest = {
            onBooklistSearchQueryChange("")
            onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BoooqdAtmosphericBackdrop(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        IconButton(
                            onClick = {
                                onBooklistSearchQueryChange("")
                                onDismiss()
                            },
                            modifier = Modifier.testTag("workspace_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isBn) "ফিরে যান" else "Close",
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isBn) "বুকলিস্ট ওয়ার্কস্পেস" else "Booklist Workspace",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (activeTab == 0) {
                                    if (isBn) "ডেটাবেস থেকে খুঁজে একাধিক বই যোগ করুন" else "Search book database & multi-select books"
                                } else {
                                    if (isBn) "তালিকা থেকে একাধিক বই একসাথে সরান" else "Select & remove multiple books at once"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilledTonalButton(
                            onClick = { showCreateDialog = true },
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("workspace_new_list_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "নতুন" else "New List", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Target Booklists Selector Strip
                    if (localCollections.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                        ) {
                            localCollections.forEach { col ->
                                val isSelected = if (activeTab == 0) {
                                    selectedTargetIds[col.id] == true
                                } else {
                                    activeManageCollection?.id == col.id
                                }
                                val count = maxOf(col.bookCount, col.bookIds.size)
                                val accent = booklistAccentColor(col.accentTone)
                                BoooqdFilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        if (activeTab == 0) {
                                            val next = !(selectedTargetIds[col.id] ?: false)
                                            if (next) {
                                                selectedTargetIds[col.id] = true
                                            } else if (selectedTargetIds.count { it.value } > 1) {
                                                selectedTargetIds.remove(col.id)
                                            }
                                            activeManageCollectionId = col.id
                                        } else {
                                            activeManageCollectionId = col.id
                                        }
                                    },
                                    leadingIcon = {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(accent),
                                            )
                                        }
                                    },
                                    label = {
                                        Text(
                                            text = "${col.name} (${Formatters.number(count, useBnDigits)})",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.testTag("workspace_target_col_${col.id}"),
                                )
                            }
                        }
                    } else {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Text(
                                    text = if (isBn) "শুরু করতে একটি বুকলিস্ট তৈরি করুন" else "Create a booklist to start adding books",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { showCreateDialog = true },
                                    shape = CircleShape,
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Text(if (isBn) "তৈরি করুন" else "Create")
                                }
                            }
                        }
                    }

                    // Mode Switcher: "Search DB & Add" vs "Manage & Remove"
                    if (localCollections.isNotEmpty()) {
                        val activeColCount = activeManageCollection?.let { maxOf(it.bookCount, it.bookIds.size) } ?: 0
                        Surface(
                            shape = CircleShape,
                            color = glass.barBg,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                listOf(
                                    Triple(
                                        0,
                                        if (isBn) "ডেটাবেস থেকে যোগ" else "Add from Database",
                                        Icons.Rounded.Search,
                                    ),
                                    Triple(
                                        1,
                                        if (isBn) {
                                            "সরান ও সাজান (${Formatters.number(activeColCount, useBnDigits)})"
                                        } else {
                                            "In List (${activeColCount}) · Remove"
                                        },
                                        Icons.Rounded.Checklist,
                                    ),
                                ).forEach { (tabIdx, label, icon) ->
                                    val selected = activeTab == tabIdx
                                    Surface(
                                        onClick = { activeTab = tabIdx },
                                        shape = CircleShape,
                                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 44.dp)
                                            .testTag(if (tabIdx == 0) "workspace_tab_add" else "workspace_tab_remove"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Active Tab Body
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "workspace_tab_body",
                        modifier = Modifier.weight(1f),
                    ) { currentTab ->
                        if (currentTab == 0) {
                            // TAB 0: Search Database & Multi-Select Add
                            val addBottomInset = if (selectedAddBooks.isNotEmpty() && activeTargetIds.isNotEmpty()) 96.dp else 20.dp
                            Column(modifier = Modifier.fillMaxSize()) {
                                OutlinedTextField(
                                    value = booklistSearchQuery,
                                    onValueChange = onBooklistSearchQueryChange,
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isBooklistSearching) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier
                                                        .padding(end = 6.dp)
                                                        .size(18.dp),
                                                    strokeWidth = 2.dp,
                                                )
                                            }
                                            if (booklistSearchQuery.isNotEmpty()) {
                                                IconButton(onClick = { onBooklistSearchQueryChange("") }) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Close,
                                                        contentDescription = if (isBn) "পরিষ্কার করুন" else "Clear search",
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    placeholder = {
                                        Text(
                                            text = if (isBn) {
                                                "বইয়ের নাম, লেখক বা বিভাগ দিয়ে ডেটাবেসে খুঁজুন..."
                                            } else {
                                                "Search full book database by title, author..."
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    singleLine = true,
                                    shape = CircleShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = glass.orbBg,
                                        unfocusedContainerColor = glass.orbBg,
                                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                                        unfocusedBorderColor = Color.Transparent,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 4.dp)
                                        .testTag("booklist_db_search_input"),
                                )

                                // Filter Chips + Multi-Select Controls
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 16.dp, vertical = 4.dp),
                                ) {
                                    listOf(
                                        DatabasePickerFilter.ALL to (if (isBn) "সব" else "All"),
                                        DatabasePickerFilter.DATABASE to (if (isBn) "ডেটাবেস" else "Database"),
                                        DatabasePickerFilter.HISTORY to (if (isBn) "ইতিহাস" else "History"),
                                        DatabasePickerFilter.ACTIVITY to (if (isBn) "বুকমার্ক ও আপলোড" else "Bookmarks & Uploads"),
                                        DatabasePickerFilter.NOT_IN_LIST to (if (isBn) "তালিকায় নেই" else "Not in List"),
                                    ).forEach { (filter, label) ->
                                        BoooqdFilterChip(
                                            selected = addFilter == filter,
                                            onClick = { addFilter = filter },
                                            label = { Text(label) },
                                        )
                                    }
                                }

                                // Selection Counter + Select All / Clear
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = if (selectedAddBooks.isNotEmpty()) {
                                            if (isBn) {
                                                "${Formatters.number(selectedAddBooks.size, useBnDigits)}টি নির্বাচিত"
                                            } else {
                                                "${selectedAddBooks.size} selected"
                                            }
                                        } else {
                                            if (isBn) {
                                                "${Formatters.number(displayedCandidates.size, useBnDigits)}টি বই পাওয়া গেছে"
                                            } else {
                                                "${displayedCandidates.size} book${if (displayedCandidates.size == 1) "" else "s"}"
                                            }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (selectedAddBooks.isNotEmpty()) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (displayedCandidates.isNotEmpty()) {
                                            TextButton(
                                                onClick = {
                                                    displayedCandidates.forEach { cand ->
                                                        selectedAddBooks[cand.book.id] = cand.book
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("workspace_select_all_add"),
                                            ) {
                                                Text(if (isBn) "সব বাছুন" else "Select All")
                                            }
                                        }
                                        if (selectedAddBooks.isNotEmpty()) {
                                            TextButton(
                                                onClick = { selectedAddBooks.clear() },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("workspace_clear_add"),
                                            ) {
                                                Text(if (isBn) "বাতিল" else "Clear")
                                            }
                                        }
                                    }
                                }

                                LazyColumn(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .testTag("workspace_db_results_list"),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 6.dp,
                                        bottom = addBottomInset,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (booklistSearchQuery.trim().isEmpty() && userCreatedAuthorGroups.isNotEmpty()) {
                                        item(key = "author_groups_quick_row") {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(
                                                    text = if (isBn) "আপনার লেখকদের বই" else "Books from Your Authors",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .horizontalScroll(rememberScrollState()),
                                                ) {
                                                    userCreatedAuthorGroups.forEach { group ->
                                                        FilledTonalButton(
                                                            onClick = {
                                                                group.books.forEach { b -> selectedAddBooks[b.id] = b }
                                                            },
                                                            shape = CircleShape,
                                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                                        ) {
                                                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(5.dp))
                                                            Text(
                                                                text = "${group.name} (${Formatters.number(group.books.size, useBnDigits)})",
                                                                style = MaterialTheme.typography.labelMedium,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (displayedCandidates.isEmpty()) {
                                        item(key = "db_search_empty") {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 36.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Search,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(34.dp),
                                                )
                                                Text(
                                                    text = if (isBooklistSearching) {
                                                        if (isBn) "বইয়ের ডেটাবেসে খোঁজা হচ্ছে..." else "Searching book database..."
                                                    } else if (booklistSearchQuery.isNotBlank()) {
                                                        if (isBn) "ডেটাবেসে কোনো বই পাওয়া যায়নি।" else "No matching books found in database."
                                                    } else {
                                                        if (isBn) "ডেটাবেস থেকে বই খুঁজতে উপরে লিখুন।" else "Type above to search the book database."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    } else {
                                        val targetCols = localCollections.filter { it.id in activeTargetIds }
                                        itemsIndexed(
                                            displayedCandidates,
                                            key = { idx, c -> "db_pick_${idx}_${c.book.id}" },
                                        ) { _, cand ->
                                            val book = cand.book
                                            val isSelected = selectedAddBooks.containsKey(book.id)
                                            val alreadyInCount = targetCols.count { it.bookIds.contains(book.id) }
                                            val alreadyInAllTargets = targetCols.isNotEmpty() && alreadyInCount == targetCols.size
                                            val sourceBadge = when {
                                                BooklistCandidateSource.HISTORY in cand.sources -> if (isBn) "ইতিহাস" else "History"
                                                myUploadIds.contains(book.id) -> if (isBn) "আপলোড" else "Upload"
                                                BooklistCandidateSource.ACTIVITY in cand.sources -> if (isBn) "বুকমার্ক" else "Saved"
                                                else -> if (isBn) "ডেটাবেস" else "Database"
                                            }

                                            WorkspaceSelectableBookRow(
                                                book = book,
                                                isSelected = isSelected,
                                                statusLabel = if (alreadyInAllTargets) {
                                                    if (isBn) "তালিকায় আছে" else "In list"
                                                } else if (alreadyInCount > 0) {
                                                    if (isBn) "${Formatters.number(alreadyInCount, useBnDigits)}টিতে আছে" else "In $alreadyInCount"
                                                } else {
                                                    sourceBadge
                                                },
                                                statusIsHighlighted = alreadyInAllTargets,
                                                selectionToneIsError = false,
                                                rowTag = "workspace_pick_book_${book.id}",
                                                onToggle = {
                                                    if (isSelected) {
                                                        selectedAddBooks.remove(book.id)
                                                    } else {
                                                        selectedAddBooks[book.id] = book
                                                    }
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // TAB 1: Manage Existing Books & Multi-Select Removal
                            val activeCol = activeManageCollection
                            val removeBottomInset = if (selectedRemoveIds.isNotEmpty()) 96.dp else 20.dp
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (activeCol != null) {
                                    // Booklist Management Sub-header (Rename / Delete / Filter)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 4.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = activeCol.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (selectedRemoveIds.isNotEmpty()) {
                                                    if (isBn) {
                                                        "সরাতে ${Formatters.number(selectedRemoveIds.size, useBnDigits)}টি নির্বাচিত"
                                                    } else {
                                                        "${selectedRemoveIds.size} selected to remove"
                                                    }
                                                } else {
                                                    val total = maxOf(activeCol.bookCount, activeCol.bookIds.size)
                                                    if (isBn) {
                                                        "মোট ${Formatters.number(total, useBnDigits)}টি বই — একাধিক বাছাই করে সরান"
                                                    } else {
                                                        "$total book${if (total == 1) "" else "s"} — check books to batch remove"
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selectedRemoveIds.isNotEmpty()) {
                                                    MaterialTheme.colorScheme.error
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = {
                                                    renameTarget = activeCol
                                                    renameDraft = activeCol.name
                                                },
                                                modifier = Modifier.testTag("workspace_rename_list_${activeCol.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Edit,
                                                    contentDescription = if (isBn) "নাম বদলান" else "Rename booklist",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            IconButton(
                                                onClick = { deleteTarget = activeCol },
                                                modifier = Modifier.testTag("workspace_delete_list_${activeCol.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = if (isBn) "বুকলিস্ট মুছুন" else "Delete booklist",
                                                    tint = MaterialTheme.colorScheme.error,
                                                )
                                            }
                                        }
                                    }

                                    if (activeCol.bookIds.size > 5) {
                                        OutlinedTextField(
                                            value = manageFilterQuery,
                                            onValueChange = { manageFilterQuery = it },
                                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                            trailingIcon = {
                                                if (manageFilterQuery.isNotEmpty()) {
                                                    IconButton(onClick = { manageFilterQuery = "" }) {
                                                        Icon(Icons.Rounded.Close, contentDescription = if (isBn) "মুছুন" else "Clear", modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            },
                                            placeholder = {
                                                Text(if (isBn) "এই বুকলিস্টের ভেতর খুঁজুন..." else "Filter books in this list...")
                                            },
                                            singleLine = true,
                                            shape = CircleShape,
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = glass.orbBg,
                                                unfocusedContainerColor = glass.orbBg,
                                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                                unfocusedBorderColor = Color.Transparent,
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 4.dp)
                                                .testTag("workspace_manage_filter_input"),
                                        )
                                    }

                                    if (manageBooksList.isNotEmpty()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.End,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp),
                                        ) {
                                            TextButton(
                                                onClick = {
                                                    val allSelected = manageBooksList.all { selectedRemoveIds[it.id] == true }
                                                    if (allSelected) {
                                                        selectedRemoveIds.clear()
                                                    } else {
                                                        manageBooksList.forEach { selectedRemoveIds[it.id] = true }
                                                    }
                                                },
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("workspace_select_all_remove"),
                                            ) {
                                                val allSelected = manageBooksList.isNotEmpty() && manageBooksList.all { selectedRemoveIds[it.id] == true }
                                                Text(
                                                    if (allSelected) {
                                                        if (isBn) "নির্বাচন সরান" else "Deselect All"
                                                    } else {
                                                        if (isBn) "সব বাছুন" else "Select All"
                                                    },
                                                )
                                            }
                                            if (selectedRemoveIds.isNotEmpty()) {
                                                TextButton(
                                                    onClick = { selectedRemoveIds.clear() },
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("workspace_clear_remove"),
                                                ) {
                                                    Text(if (isBn) "পরিষ্কার" else "Clear")
                                                }
                                            }
                                        }
                                    }

                                    if (isLoadingManageBooks && manageBooksList.isEmpty()) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                        ) {
                                            CircularProgressIndicator()
                                        }
                                    } else if (manageBooksList.isEmpty()) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .weight(1f)
                                                .padding(28.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.BookmarkBorder,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(36.dp),
                                            )
                                            Text(
                                                text = if (activeCol.bookIds.isEmpty()) {
                                                    if (isBn) "এই বুকলিস্টে এখনো কোনো বই নেই।" else "This booklist has no books yet."
                                                } else {
                                                    if (isBn) "খোঁজার সাথে কোনো বই মেলেনি।" else "No matching books in this booklist."
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            FilledTonalButton(
                                                onClick = { activeTab = 0 },
                                                shape = CircleShape,
                                                modifier = Modifier.minimumInteractiveComponentSize(),
                                            ) {
                                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (isBn) "ডেটাবেস থেকে বই যোগ করুন" else "Add Books from Database")
                                            }
                                        }
                                    } else {
                                        val isFiltered = manageFilterQuery.isNotBlank()
                                        LazyColumn(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth()
                                                .testTag("workspace_remove_list"),
                                            contentPadding = PaddingValues(
                                                start = 16.dp,
                                                end = 16.dp,
                                                top = 4.dp,
                                                bottom = removeBottomInset,
                                            ),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            itemsIndexed(
                                                manageBooksList,
                                                key = { idx, b -> "rm_${activeCol.id}_${idx}_${b.id}" },
                                            ) { idx, book ->
                                                val checked = selectedRemoveIds[book.id] == true
                                                WorkspaceManageRemovalRow(
                                                    book = book,
                                                    rank = idx + 1,
                                                    isChecked = checked,
                                                    canMoveUp = !isFiltered && idx > 0 && selectedRemoveIds.isEmpty(),
                                                    canMoveDown = !isFiltered && idx < manageBooksList.lastIndex && selectedRemoveIds.isEmpty(),
                                                    useBnDigits = useBnDigits,
                                                    isBn = isBn,
                                                    onToggle = {
                                                        if (checked) {
                                                            selectedRemoveIds.remove(book.id)
                                                        } else {
                                                            selectedRemoveIds[book.id] = true
                                                        }
                                                    },
                                                    onMoveUp = {
                                                        val moved = BooklistAssignmentLogic.reorderBookIds(
                                                            activeCol.bookIds,
                                                            idx,
                                                            idx - 1,
                                                        )
                                                        onReorderCollectionBooks(activeCol.id, moved)
                                                    },
                                                    onMoveDown = {
                                                        val moved = BooklistAssignmentLogic.reorderBookIds(
                                                            activeCol.bookIds,
                                                            idx,
                                                            idx + 1,
                                                        )
                                                        onReorderCollectionBooks(activeCol.id, moved)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Sticky Bottom Action Bar for Batch Add
                AnimatedVisibility(
                    visible = activeTab == 0 && selectedAddBooks.isNotEmpty() && activeTargetIds.isNotEmpty(),
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    val addCount = selectedAddBooks.size
                    val listLabel = if (activeTargetIds.size == 1) {
                        localCollections.firstOrNull { it.id == activeTargetIds.first() }?.name.orEmpty()
                    } else ""
                    BoooqdGlassSurface(
                        shape = CircleShape,
                        tone = BoooqdGlassTone.SHEET,
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            IconButton(
                                onClick = { selectedAddBooks.clear() },
                                modifier = Modifier.testTag("workspace_bottom_clear_add"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = if (isBn) "পরিষ্কার করুন" else "Clear selection",
                                )
                            }
                            Button(
                                onClick = {
                                    onAddBooksToCollections(activeTargetIds, selectedAddBooks.values.toList())
                                    selectedAddBooks.clear()
                                },
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("workspace_confirm_add"),
                            ) {
                                Icon(Icons.Rounded.PlaylistAddCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (activeTargetIds.size == 1 && listLabel.isNotEmpty()) {
                                        if (isBn) {
                                            "\"$listLabel\"-এ ${Formatters.number(addCount, useBnDigits)}টি যোগ করুন"
                                        } else {
                                            "Add $addCount to \"$listLabel\""
                                        }
                                    } else {
                                        if (isBn) {
                                            "${Formatters.number(activeTargetIds.size, useBnDigits)}টি লিস্টে ${Formatters.number(addCount, useBnDigits)}টি যোগ করুন"
                                        } else {
                                            "Add $addCount to ${activeTargetIds.size} lists"
                                        }
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Floating Sticky Bottom Action Bar for Batch Removal
                AnimatedVisibility(
                    visible = activeTab == 1 && selectedRemoveIds.isNotEmpty() && activeManageCollection != null,
                    enter = slideInVertically { it } + fadeIn(),
                    exit = slideOutVertically { it } + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    val col = activeManageCollection
                    val removeCount = selectedRemoveIds.size
                    if (col != null) {
                        BoooqdGlassSurface(
                            shape = CircleShape,
                            tone = BoooqdGlassTone.SHEET,
                            borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.55f),
                            borderWidth = 1.dp,
                            shadowElevation = 10.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                            ) {
                                IconButton(
                                    onClick = { selectedRemoveIds.clear() },
                                    modifier = Modifier.testTag("workspace_bottom_clear_remove"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = if (isBn) "বাতিল" else "Cancel selection",
                                    )
                                }
                                Button(
                                    onClick = {
                                        val idsToRemove = selectedRemoveIds.filterValues { it }.keys.toSet()
                                        onRemoveBooksFromCollection(col.id, idsToRemove)
                                        selectedRemoveIds.clear()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError,
                                    ),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("workspace_confirm_remove"),
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isBn) {
                                            "${Formatters.number(removeCount, useBnDigits)}টি বই তালিকা থেকে সরান"
                                        } else {
                                            "Remove $removeCount book${if (removeCount == 1) "" else "s"}"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = {
                showCreateDialog = false
                newListTitle = ""
            },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "নতুন বুকলিস্ট তৈরি করুন" else "New Booklist",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                OutlinedTextField(
                    value = newListTitle,
                    onValueChange = { newListTitle = it },
                    label = { Text(if (isBn) "বুকলিস্টের নাম" else "Booklist name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("workspace_create_list_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newListTitle.trim()
                        if (clean.isNotEmpty()) {
                            val selected = selectedAddBooks.values.toList()
                            onCreateCollectionWithBooks(clean, selected)
                            if (selected.isNotEmpty()) selectedAddBooks.clear()
                            newListTitle = ""
                            showCreateDialog = false
                        }
                    },
                    enabled = newListTitle.trim().isNotEmpty(),
                    shape = CircleShape,
                    modifier = Modifier.testTag("workspace_create_list_confirm"),
                ) {
                    Text(if (isBn) "তৈরি করুন" else "Create")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showCreateDialog = false
                        newListTitle = ""
                    },
                ) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    renameTarget?.let { col ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বুকলিস্টের নাম পরিবর্তন" else "Rename Booklist") },
            text = {
                OutlinedTextField(
                    value = renameDraft,
                    onValueChange = { renameDraft = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = renameDraft.trim()
                        if (clean.isNotEmpty()) {
                            onRenameCollection(col.id, clean)
                            renameTarget = null
                        }
                    },
                    enabled = renameDraft.trim().isNotEmpty(),
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "সংরক্ষণ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    deleteTarget?.let { col ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বুকলিস্ট মুছবেন?" else "Delete Booklist?") },
            text = {
                Text(
                    if (isBn) {
                        "\"${col.name}\" বুকলিস্টটি মুছে যাবে। বইগুলো লাইব্রেরিতে থাকবে।"
                    } else {
                        "\"${col.name}\" will be deleted permanently. The books themselves remain in the library."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCollection(col.id)
                        deleteTarget = null
                    },
                ) {
                    Text(
                        text = if (isBn) "মুছুন" else "Delete",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun WorkspaceSelectableBookRow(
    book: Book,
    isSelected: Boolean,
    statusLabel: String,
    statusIsHighlighted: Boolean,
    selectionToneIsError: Boolean,
    rowTag: String,
    onToggle: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val highlightColor = if (selectionToneIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        tone = if (isSelected) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
        borderColor = if (isSelected) highlightColor else glass.border,
        borderWidth = if (isSelected) 1.5.dp else 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(rowTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onToggle() },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
            BookCoverVisual(
                book = book,
                modifier = Modifier.width(38.dp),
                cornerRadius = 6.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val metaLine = listOf(book.author, book.category)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (metaLine.isNotBlank()) {
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (statusLabel.isNotBlank()) {
                Surface(
                    shape = CircleShape,
                    color = if (statusIsHighlighted) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        glass.orbBg
                    },
                ) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (statusIsHighlighted) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkspaceManageRemovalRow(
    book: Book,
    rank: Int,
    isChecked: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    useBnDigits: Boolean,
    isBn: Boolean,
    onToggle: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(16.dp),
        tone = if (isChecked) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
        borderColor = if (isChecked) MaterialTheme.colorScheme.error else glass.border,
        borderWidth = if (isChecked) 1.5.dp else 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("workspace_remove_row_${book.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
            Checkbox(
                checked = isChecked,
                onCheckedChange = { onToggle() },
                modifier = Modifier.minimumInteractiveComponentSize(),
            )
            Text(
                text = Formatters.digits(rank.toString().padStart(2, '0'), useBnDigits),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(24.dp),
            )
            BookCoverVisual(
                book = book,
                modifier = Modifier.width(36.dp),
                cornerRadius = 5.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isChecked) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1,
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
            }
            if (canMoveUp) {
                IconButton(onClick = onMoveUp) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = if (isBn) "উপরে নিন" else "Move up",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (isBn) "নিচে নিন" else "Move down",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
