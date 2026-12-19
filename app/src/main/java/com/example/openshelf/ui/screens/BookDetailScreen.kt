package com.example.openshelf.ui.screens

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HideImage
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import coil.compose.AsyncImage
import com.example.R
import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.data.BookReviewDraftSnapshot
import com.example.openshelf.data.DraftAutosaveStore
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.AnimatedLikePill
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookDownloadSignatureCard
import com.example.openshelf.ui.components.BooklistMultiAssignDialog
import com.example.openshelf.ui.components.BoooqdIconSwap
import com.example.openshelf.ui.components.DraftRestoredBanner
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.MaskedTextReveal
import com.example.openshelf.ui.components.RegisterUnsavedGuard
import com.example.openshelf.ui.components.SwappingStateText
import com.example.openshelf.ui.components.UnsavedWarningContext
import com.example.openshelf.ui.components.boooqd3DTilt
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.components.boooqdSharedBounds
import com.example.openshelf.ui.components.boooqdSharedElement
import com.example.openshelf.ui.theme.BoooqdAtmosphericBackdrop
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.BoooqdPill
import com.example.openshelf.ui.theme.BoooqdSharedKeys
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.theme.boooqdTextFieldColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Book Detail view:
 * - Minimal editorial top bar (Back link left, Report flag right)
 * - Above-the-fold 2:3 depth cover + inline category/language/private badges, serif title,
 *   author, year/edition, and clean typographic stat strip
 * - #Tags pill strip, Editions selector, and Featured Booklists
 * - Side-by-side Read Online + Download PDF primary CTAs + Icon-first secondary pill row
 * - Owner/Admin privacy toggle & delete controls when authorized
 */
@Composable
fun BookDetailScreen(
    book: Book,
    isBookmarked: Boolean,
    isLiked: Boolean,
    isCachedOffline: Boolean,
    relatedBooks: List<Book>,
    reviews: List<BookReview>,
    localCollections: List<BookCollection>,
    bookmarkedIds: Set<String>,
    isPreparingPdf: Boolean,
    pdfDownloadProgress: Float,
    lang: AppLang,
    useBnDigits: Boolean,
    onBack: () -> Unit,
    onReadOnline: (Book) -> Unit,
    onDownloadPdf: (Book) -> Unit,
    onToggleBookmark: (Book) -> Unit,
    onToggleLike: (Book) -> Unit,
    onSelectAuthor: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onSelectRelatedBook: (Book) -> Unit,
    onAddToCollection: (String, Book) -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onReportBook: (String, String, String) -> Unit,
    userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    onToggleCollection: (String, Book) -> Unit = { colId, b -> onAddToCollection(colId, b) },
    onCreateCollectionWithBook: (String, Book) -> Unit = { _, _ -> },
    candidateBooksForBooklist: List<Book> = emptyList(),
    myUploadsForBooklist: List<Book> = emptyList(),
    onLoadBooksByIdsForBooklist: (suspend (List<String>) -> List<Book>)? = null,
    onToggleCollectionBooks: (String, List<Book>) -> Unit = { colId, books ->
        books.forEach { onToggleCollection(colId, it) }
    },
    onCreateCollectionWithBooks: (String, List<Book>) -> Unit = { name, books ->
        books.firstOrNull()?.let { onCreateCollectionWithBook(name, it) }
    },
    onReorderCollectionBooks: (String, List<String>) -> Unit = { _, _ -> },
    onRenameCollection: (String, String) -> Unit = { _, _ -> },
    onDeleteCollection: (String) -> Unit = {},
    booklistSearchQuery: String = "",
    booklistSearchResults: List<com.example.openshelf.model.BooklistSearchCandidate> = emptyList(),
    isBooklistSearching: Boolean = false,
    onBooklistSearchQueryChange: (String) -> Unit = {},
    onAddBooksToCollections: ((Set<String>, List<Book>) -> Unit)? = null,
    onRemoveBooksFromCollection: ((String, Set<String>) -> Unit)? = null,
    downloadRecord: BookDownloadRecord? = null,
    onPauseDownload: (Book) -> Unit = {},
    onResumeDownload: (Book) -> Unit = {},
    onDeleteDownload: (Book) -> Unit = {},
    onSelectHashtag: (String) -> Unit = {},
    backAttemptToken: Int = 0,
    onHasUnsavedReviewChanged: (Boolean) -> Unit = {},
    isOffline: Boolean = false,
    editions: List<Book> = emptyList(),
    publicCollections: List<BookCollection> = emptyList(),
    canManageBook: Boolean = false,
    onSelectEdition: (Book) -> Unit = onSelectRelatedBook,
    onUploadNewEdition: (Book) -> Unit = {},
    onSelectPublicCollection: (BookCollection) -> Unit = {},
    onTogglePrivacy: (Book, Boolean) -> Unit = { _, _ -> },
    onDeleteOwnBook: (Book) -> Unit = {},
    isUpdatingCover: Boolean = false,
    onUpdateBookCover: (Book, Uri) -> Unit = { _, _ -> },
    onDeleteBookCover: (Book) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    val glass = LocalBoooqdGlass.current
    val celebration = LocalBoooqdCelebration.current
    var showAddToColDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showDeleteCoverConfirm by remember { mutableStateOf(false) }
    var showUnsavedReviewWarning by remember { mutableStateOf(false) }
    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUpdateBookCover(book, uri)
        }
    }
    var descriptionExpanded by remember { mutableStateOf(false) }
    var detailsExpanded by remember { mutableStateOf(false) }
    val cleanDescription = remember(book.description) {
        HashtagUtils.stripTrailingHashtagBlock(book.description)
    }
    var reviewRating by remember(book.id) { mutableIntStateOf(5) }
    var reviewBody by remember(book.id) { mutableStateOf("") }
    var restorableReviewDraft by remember(book.id) { mutableStateOf<BookReviewDraftSnapshot?>(null) }
    var reviewErrorShake by remember { mutableIntStateOf(0) }
    var reviewSubmittedCheck by remember { mutableStateOf(false) }
    var lastHandledBackAttempt by remember { mutableIntStateOf(backAttemptToken) }

    val hasUnsavedReview = reviewBody.isNotBlank()
    fun attemptBack() {
        if (hasUnsavedReview) showUnsavedReviewWarning = true else onBack()
    }

    BackHandler(onBack = ::attemptBack)

    RegisterUnsavedGuard(
        key = "book_review_${book.id}",
        warningContext = UnsavedWarningContext.BOOK_REVIEW,
        isDirty = hasUnsavedReview,
    )

    // Load any crash-safe saved review draft for this book
    LaunchedEffect(book.id) {
        val saved = DraftAutosaveStore.loadReviewDraft(context, book.id)
        if (saved != null && reviewBody.isBlank()) {
            restorableReviewDraft = saved
        }
    }

    // Debounced atomic autosave while composing a review
    LaunchedEffect(book.id, reviewRating, reviewBody, restorableReviewDraft) {
        if (restorableReviewDraft != null) return@LaunchedEffect
        if (reviewBody.isBlank()) return@LaunchedEffect
        delay(500L)
        DraftAutosaveStore.saveReviewDraft(
            context,
            BookReviewDraftSnapshot(
                bookId = book.id,
                rating = reviewRating,
                body = reviewBody,
            ),
        )
    }

    LaunchedEffect(hasUnsavedReview) {
        onHasUnsavedReviewChanged(hasUnsavedReview)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onHasUnsavedReviewChanged(false) }
    }
    LaunchedEffect(backAttemptToken) {
        if (backAttemptToken > lastHandledBackAttempt) {
            lastHandledBackAttempt = backAttemptToken
            attemptBack()
        }
    }

    LaunchedEffect(reviewSubmittedCheck) {
        if (reviewSubmittedCheck) {
            delay(2000L)
            reviewSubmittedCheck = false
        }
    }

    BoooqdAtmosphericBackdrop(
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 42.dp),
        ) {
            // Minimal edgeless header with circular floating glass orbs matching CollapsingLiquidHeader
            item(key = "topbar") {
                val orbIconTint = if (glass.isDark) Color.White else Color(0xFF09090B)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    BoooqdGlassSurface(
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("detail_back_button"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(onClick = ::attemptBack),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = orbIconTint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    BoooqdGlassSurface(
                        shape = CircleShape,
                        tone = BoooqdGlassTone.ORB,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .testTag("detail_report_button"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable { showReportDialog = true },
                        ) {
                            Icon(
                                Icons.Outlined.Flag,
                                contentDescription = if (isBn) "রিপোর্ট করুন" else "Report book",
                                tint = orbIconTint,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            // Hero Header: Elevated rounded surface framing 2:3 cover + metadata
            item(key = "hero", contentType = "book_hero") {
                val heroPrimary = MaterialTheme.colorScheme.primary
                val coverGlowAlpha = if (glass.isDark) 0.14f else 0.06f
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawBehind {
                                val center = Offset(78.dp.toPx(), size.height * 0.45f)
                                val radius = (size.width * 0.72f).coerceAtLeast(1f)
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            heroPrimary.copy(alpha = coverGlowAlpha),
                                            Color.Transparent,
                                        ),
                                        center = center,
                                        radius = radius,
                                    ),
                                    center = center,
                                    radius = radius,
                                )
                            }
                            .padding(16.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Top) {
                        BookCoverVisual(
                            book = book,
                            modifier = Modifier
                                .width(126.dp)
                                .shadow(
                                    elevation = if (glass.isDark) 0.dp else 14.dp,
                                    shape = RoundedCornerShape(12.dp),
                                    clip = false,
                                )
                                .boooqdSharedElement(BoooqdSharedKeys.bookCover(book.id))
                                .boooqd3DTilt(maxAngleDeg = 8f),
                            cornerRadius = 12.dp,
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (book.category.isNotBlank()) {
                                    BoooqdPill(
                                        label = book.category,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary,
                                        border = null,
                                        fontWeight = FontWeight.SemiBold,
                                        onClick = { onSelectCategory(book.category) },
                                    )
                                }
                                BoooqdPill(
                                    label = Formatters.langLabel(book.language, lang),
                                    containerColor = glass.pillBg,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = null,
                                )
                                if (book.isPrivate) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = "Private",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }

                            MaskedTextReveal(
                                text = book.title,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                                delayMs = BoooqdMotion.DetailSettleStepMs,
                                modifier = Modifier.boooqdSharedBounds(BoooqdSharedKeys.bookTitle(book.id)),
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = book.author,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectAuthor(book.author) }
                                        .padding(vertical = 2.dp),
                                )
                                book.publishedYear?.let { yr ->
                                    Text(
                                        text = "· ${Formatters.digits(yr.toString(), useBnDigits)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            if (!book.editionLabel.isNullOrBlank()) {
                                Text(
                                    text = book.editionLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }

                            // Clean typographic inline stats strip (replacing bulky boxes)
                            val inlineStats = buildList {
                                book.pages?.let { add("${Formatters.digits(it.toString(), useBnDigits)} ${if (isBn) "পৃ." else "p"}") }
                                Formatters.fileSize(book.sizeBytes, useBnDigits).takeIf { it.isNotEmpty() }?.let { add(it) }
                                add("${Formatters.number(book.downloadCount, useBnDigits)} ${if (isBn) "ডা." else "dl"}")
                                if (book.ratingAvg > 0.0) add("★ ${Formatters.digits(String.format(Locale.US, "%.1f", book.ratingAvg), useBnDigits)}")
                            }
                            Text(
                                text = inlineStats.joinToString(" · "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )

                            if (!book.uploaderId.isNullOrBlank()) {
                                Surface(
                                    onClick = { onOpenPublicProfile(book.uploaderId) },
                                    shape = CircleShape,
                                    color = glass.pillBg,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("detail_uploader_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = if (isBn) "আপলোডকারী প্রোফাইল" else "Contributor",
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
            }

            // #Tags Strip (user-defined #hashtags + niche/language badges)
            item(key = "tags_strip") {
                val parsedUserHashtags = remember(book.description) {
                    HashtagUtils.extractHashtags(book.description)
                }
                val tagItems = remember(book, parsedUserHashtags, isCachedOffline, lang) {
                    val out = mutableListOf<Triple<String, String?, Boolean>>()
                    val seen = HashSet<String>()
                    fun addChip(display: String, searchTarget: String?, isUserHashtag: Boolean) {
                        val key = display.lowercase()
                        if (seen.add(key)) out.add(Triple(display, searchTarget, isUserHashtag))
                    }
                    parsedUserHashtags.forEach { tag ->
                        addChip("#$tag", tag, true)
                    }
                    book.category.takeIf { it.isNotBlank() }?.let {
                        addChip("#${it.replace(' ', '_')}", it, false)
                    }
                    addChip("#${Formatters.langLabel(book.language, lang)}", null, false)
                    book.editionLabel?.takeIf { it.isNotBlank() }?.let {
                        addChip("#${it.replace(' ', '_')}", null, false)
                    }
                    if (isCachedOffline) {
                        addChip(if (isBn) "#অফলাইন_প্রস্তুত" else "#OfflineReady", null, false)
                    }
                    out
                }
                if (tagItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tagItems.forEach { (label, target, isUserHashtag) ->
                            val isClickable = target != null
                            BoooqdPill(
                                label = label,
                                containerColor = if (isUserHashtag) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                contentColor = if (isUserHashtag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                border = null,
                                fontWeight = if (isUserHashtag) FontWeight.SemiBold else FontWeight.Medium,
                                onClick = if (isClickable) {
                                    {
                                        val safeTarget = target
                                        if (safeTarget != null) {
                                            if (isUserHashtag) onSelectHashtag(safeTarget)
                                            else onSelectCategory(safeTarget)
                                        }
                                    }
                                } else {
                                    null
                                },
                                modifier = if (isClickable) {
                                    Modifier.testTag("detail_tag_chip_$label")
                                } else {
                                    Modifier
                                },
                            )
                        }
                    }
                }
            }

            // Primary Side-by-Side CTAs + Icon-First Utility Pill Row + Signature Download Stage
            item(key = "actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        val readInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onReadOnline(book) },
                            enabled = !isPreparingPdf,
                            interactionSource = readInteraction,
                            shape = CircleShape,
                            modifier = Modifier
                                .boooqdPressScale(readInteraction)
                                .weight(1.15f)
                                .height(50.dp)
                                .testTag("detail_read_online_button"),
                        ) {
                            if (isPreparingPdf) {
                                M3ExpressiveLoadingIndicator(
                                    size = 20.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                SwappingStateText(
                                    text = if (isBn) "প্রস্তুত..." else "Opening...",
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            } else {
                                Icon(Icons.Outlined.AutoStories, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(7.dp))
                                SwappingStateText(
                                    text = if (isCachedOffline) {
                                        if (isBn) "পড়ুন (অফলাইন)" else "Read Offline"
                                    } else {
                                        if (isBn) "অনলাইনে পড়ুন" else "Read Online"
                                    },
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                            }
                        }

                        val dlInteraction = remember { MutableInteractionSource() }
                        val dlStatus = downloadRecord?.status
                        val isActivelyDownloading = dlStatus == DownloadStatus.DOWNLOADING || dlStatus == DownloadStatus.QUEUED
                        val isPausedDownload = dlStatus == DownloadStatus.PAUSED
                        val isFailedDownload = dlStatus == DownloadStatus.FAILED
                        FilledTonalButton(
                            onClick = {
                                when {
                                    isActivelyDownloading -> onPauseDownload(book)
                                    isPausedDownload || isFailedDownload -> onResumeDownload(book)
                                    else -> onDownloadPdf(book)
                                }
                            },
                            enabled = !isPreparingPdf,
                            interactionSource = dlInteraction,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .boooqdPressScale(dlInteraction)
                                .weight(0.85f)
                                .height(50.dp)
                                .testTag("detail_download_pdf_button"),
                        ) {
                            BoooqdIconSwap(
                                icon = when {
                                    isActivelyDownloading -> Icons.Rounded.Pause
                                    isPausedDownload -> Icons.Rounded.PlayArrow
                                    isFailedDownload -> Icons.Rounded.Refresh
                                    isCachedOffline -> Icons.Filled.DownloadDone
                                    else -> Icons.Outlined.Download
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                size = 18.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            SwappingStateText(
                                text = when {
                                    isActivelyDownloading -> if (isBn) "পজ" else "Pause"
                                    isPausedDownload -> if (isBn) "চালু" else "Resume"
                                    isFailedDownload -> if (isBn) "পুনরায়" else "Retry"
                                    isCachedOffline -> if (isBn) "এক্সপোর্ট" else "Export PDF"
                                    else -> if (isBn) "ডাউনলোড" else "Download"
                                },
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // Live Material You Download Progress + Pause / Resume / Delete Storage Card
                    AnimatedVisibility(
                        visible = downloadRecord != null || isCachedOffline || (isPreparingPdf && pdfDownloadProgress > 0f),
                        enter = BoooqdMotion.expandPanelEnter(),
                        exit = BoooqdMotion.collapsePanelExit(),
                    ) {
                        val rec = downloadRecord
                        if (rec != null || isCachedOffline) {
                            BookDownloadControlCard(
                                book = book,
                                record = rec,
                                isCachedOffline = isCachedOffline,
                                lang = lang,
                                useBnDigits = useBnDigits,
                                onPause = { onPauseDownload(book) },
                                onResume = { onResumeDownload(book) },
                                onDelete = { onDeleteDownload(book) },
                            )
                        } else if (isPreparingPdf && pdfDownloadProgress > 0f) {
                            BookDownloadSignatureCard(
                                bookTitle = book.title,
                                progress = pdfDownloadProgress,
                                totalBytes = book.sizeBytes,
                                lang = lang,
                                useBnDigits = useBnDigits,
                            )
                        }
                    }

                    // Unified Rounded Utility Action Bar
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                        DetailActionPill(
                            icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            label = if (isBookmarked) {
                                if (isBn) "সংরক্ষিত" else "Saved"
                            } else {
                                if (isBn) "বুকমার্ক" else "Bookmark"
                            },
                            active = isBookmarked,
                            onClick = { onToggleBookmark(book) },
                            modifier = Modifier.testTag("detail_bookmark_button"),
                        )
                        val inListCount = localCollections.count { it.bookIds.contains(book.id) }
                        DetailActionPill(
                            icon = Icons.Outlined.PlaylistAdd,
                            label = when {
                                inListCount > 0 -> if (isBn) "লিস্ট (${Formatters.number(inListCount, useBnDigits)})" else "In $inListCount List${if (inListCount > 1) "s" else ""}"
                                else -> if (isBn) "তালিকায়" else "Add to List"
                            },
                            active = inListCount > 0,
                            onClick = { showAddToColDialog = true },
                            modifier = Modifier.testTag("detail_add_collection_button"),
                        )
                        val likesLabel = Formatters.number(book.likeCount + if (isLiked) 1 else 0, useBnDigits)
                        AnimatedLikePill(
                            isActive = isLiked,
                            activeIcon = Icons.Filled.Favorite,
                            inactiveIcon = Icons.Outlined.FavoriteBorder,
                            label = likesLabel,
                            activeColor = MaterialTheme.colorScheme.error,
                            onClick = { onToggleLike(book) },
                            modifier = Modifier.testTag("detail_like_button"),
                        )
                        DetailActionPill(
                            icon = Icons.Outlined.Share,
                            label = if (isBn) "শেয়ার" else "Share",
                            active = false,
                            onClick = {
                                val shareUrl = "${OpenShelfConfig.WEB_BASE_URL}/book/${book.id}"
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, book.title)
                                    putExtra(Intent.EXTRA_TEXT, "${book.title} — ${book.author}\n$shareUrl")
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                            },
                            modifier = Modifier.testTag("detail_share_button"),
                        )
                        DetailActionPill(
                            icon = Icons.Rounded.Public,
                            label = if (isBn) "ওয়েব" else "Web",
                            active = false,
                            onClick = {
                                val url = "${OpenShelfConfig.WEB_BASE_URL}/book/${book.id}"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            modifier = Modifier.testTag("detail_open_web_button"),
                        )
                        DetailActionPill(
                            icon = Icons.Rounded.Add,
                            label = if (isBn) "নতুন সংস্করণ" else "New Edition",
                            active = false,
                            onClick = { onUploadNewEdition(book) },
                            modifier = Modifier.testTag("detail_upload_edition_button"),
                        )
                        if (canManageBook) {
                            DetailActionPill(
                                icon = Icons.Outlined.Image,
                                label = if (isUpdatingCover) {
                                    if (isBn) "আপডেট হচ্ছে..." else "Updating..."
                                } else {
                                    if (isBn) "কভার বদলান" else "Change Cover"
                                },
                                active = isUpdatingCover,
                                onClick = {
                                    if (!isUpdatingCover) {
                                        coverPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    }
                                },
                                modifier = Modifier.testTag("detail_change_cover_button"),
                            )
                            if (!book.coverUrl.isNullOrBlank()) {
                                DetailActionPill(
                                    icon = Icons.Outlined.HideImage,
                                    label = if (isBn) "কভার মুছুন" else "Remove Cover",
                                    active = false,
                                    onClick = {
                                        if (!isUpdatingCover) {
                                            showDeleteCoverConfirm = true
                                        }
                                    },
                                    modifier = Modifier.testTag("detail_remove_cover_button"),
                                )
                            }
                            DetailActionPill(
                                icon = if (book.isPrivate) Icons.Outlined.LockOpen else Icons.Filled.Lock,
                                label = if (book.isPrivate) {
                                    if (isBn) "পাবলিক করুন" else "Make Public"
                                } else {
                                    if (isBn) "প্রাইভেট করুন" else "Make Private"
                                },
                                active = book.isPrivate,
                                onClick = { onTogglePrivacy(book, !book.isPrivate) },
                                modifier = Modifier.testTag("detail_toggle_privacy_button"),
                            )
                            DetailActionPill(
                                icon = Icons.Rounded.DeleteOutline,
                                label = if (isBn) "মুছুন" else "Delete",
                                active = true,
                                activeColor = MaterialTheme.colorScheme.error,
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("detail_delete_book_button"),
                            )
                        }
                    }
                    }
                }
            }

            if (editions.size > 1) {
                item(key = "editions_strip") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (isBn) "সংস্করণসমূহ (${Formatters.number(editions.size, useBnDigits)})" else "Editions & Versions (${editions.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            editions.forEachIndexed { idx, ed ->
                                val isCurrent = ed.id == book.id
                                val labelText = ed.editionLabel?.takeIf { it.isNotBlank() }
                                    ?: ed.editionNumber?.let { num ->
                                        if (isBn) "${Formatters.number(num, useBnDigits)}ম সংস্করণ" else "Edition $num"
                                    }
                                    ?: ed.publishedYear?.let { yr -> Formatters.digits(yr.toString(), useBnDigits) }
                                    ?: if (isBn) "সংস্করণ ${Formatters.number(idx + 1, useBnDigits)}" else "Version ${idx + 1}"
                                BoooqdFilterChip(
                                    selected = isCurrent,
                                    onClick = { if (!isCurrent) onSelectEdition(ed) },
                                    label = { Text(labelText) },
                                    modifier = Modifier.testTag("detail_edition_chip_${ed.id}"),
                                )
                            }
                        }
                    }
                }
            }

            if (publicCollections.isNotEmpty()) {
                item(key = "public_booklists_strip") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Outlined.CollectionsBookmark,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isBn) "যেসব বুকলিস্টে রয়েছে" else "Included in Booklists",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            publicCollections.forEach { col ->
                                BoooqdPill(
                                    label = col.name,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    onClick = { onSelectPublicCollection(col) },
                                    modifier = Modifier.testTag("detail_booklist_chip_${col.id}"),
                                )
                            }
                        }
                    }
                }
            }

            // Learn More Synopsis / Description + Technical Archive Specs (#19)
            if (cleanDescription.isNotBlank()) {
                item(key = "desc") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                    ) {
                        LearnMoreAccordionCard(
                            title = if (isBn) "বইয়ের বিবরণ" else "Synopsis & About",
                            expanded = descriptionExpanded,
                            onToggle = { descriptionExpanded = !descriptionExpanded },
                        ) {
                            Text(
                                text = cleanDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "tech_details") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Box(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
                        LearnMoreAccordionCard(
                            title = if (isBn) "ফাইল ও আর্কাইভ তথ্য" else "Edition & PDF Details",
                            expanded = detailsExpanded,
                            onToggle = { detailsExpanded = !detailsExpanded },
                        ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${if (isBn) "ভাষা" else "Language"}: ${Formatters.langLabel(book.language, lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            book.pages?.let { p ->
                                Text(
                                    text = "${if (isBn) "মোট পৃষ্ঠা" else "Pages"}: ${Formatters.digits(p.toString(), useBnDigits)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Formatters.fileSize(book.sizeBytes, useBnDigits).takeIf { it.isNotEmpty() }?.let { sz ->
                                Text(
                                    text = "${if (isBn) "ফাইলের আকার" else "Archive Size"}: $sz",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = if (isCachedOffline) {
                                    if (isBn) "অবস্থা: অফলাইনে পড়ার জন্য সংরক্ষিত" else "Status: Saved on device for offline reading"
                                } else {
                                    if (isBn) "অবস্থা: তাৎক্ষণিক অনলাইন পড়ার জন্য প্রস্তুত" else "Status: Ready for instant online reading"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    }
                }
            }

            // Related Books — 2-Column Grid (`BookDetailScreen.tsx`)
            if (relatedBooks.isNotEmpty()) {
                item(key = "related_header") {
                    Text(
                        text = if (isBn) "অনুরূপ বইসমূহ" else "Related Books",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 8.dp),
                    )
                }
                val relatedPairs = relatedBooks.take(6).chunked(2)
                itemsIndexed(relatedPairs, key = { rowIdx, pair -> "relrow_${rowIdx}_${pair.first().id}" }) { rowIdx, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BookCardItem(
                            book = pair[0],
                            isBookmarked = bookmarkedIds.contains(pair[0].id),
                            useBnDigits = useBnDigits,
                            onClick = { onSelectRelatedBook(pair[0]) },
                            onBookmarkClick = { onToggleBookmark(pair[0]) },
                            modifier = Modifier.weight(1f),
                        )
                        if (pair.size > 1) {
                            BookCardItem(
                                book = pair[1],
                                isBookmarked = bookmarkedIds.contains(pair[1].id),
                                useBnDigits = useBnDigits,
                                onClick = { onSelectRelatedBook(pair[1]) },
                                onBookmarkClick = { onToggleBookmark(pair[1]) },
                                modifier = Modifier.weight(1f),
                            )
                        } else {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Reviews Section + Cohesive Framed Review Composer Card
            item(key = "reviews_header") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (isBn) "পাঠক রিভিউ (${Formatters.number(reviews.size, useBnDigits)})" else "Reader Reviews (${reviews.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (isBn) "মতামত দিন" else "Leave a rating",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val savedReview = restorableReviewDraft
                        if (savedReview != null) {
                            DraftRestoredBanner(
                                titleEn = "Unfinished review draft",
                                titleBn = "অসমাপ্ত রিভিউ খসড়া আছে",
                                subtitleEn = "Restore what you started writing for this book?",
                                subtitleBn = "এই বই নিয়ে আপনার আগের লেখাটি ফিরিয়ে আনবেন?",
                                lang = lang,
                                testTagPrefix = "review_draft_restore",
                                onRestore = {
                                    reviewRating = savedReview.rating
                                    reviewBody = savedReview.body
                                    restorableReviewDraft = null
                                },
                                onDismiss = {
                                    restorableReviewDraft = null
                                    scope.launch { DraftAutosaveStore.clearReviewDraft(context, book.id) }
                                },
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            for (s in 1..5) {
                                IconButton(onClick = { reviewRating = s }) {
                                    Icon(
                                        imageVector = if (s <= reviewRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                        contentDescription = "$s stars",
                                        tint = if (s <= reviewRating) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = reviewBody,
                            onValueChange = { reviewBody = it },
                            placeholder = {
                                Text(if (isBn) "এই বই সম্পর্কে আপনার মতামত লিখুন..." else "Write your thoughts on this book...")
                            },
                            isError = reviewErrorShake > 0 && reviewBody.isBlank(),
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(14.dp),
                            colors = boooqdTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdErrorShake(reviewErrorShake),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val postInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = {
                                    if (reviewBody.isNotBlank()) {
                                        onSubmitReview(reviewRating, reviewBody)
                                        reviewBody = ""
                                        restorableReviewDraft = null
                                        scope.launch { DraftAutosaveStore.clearReviewDraft(context, book.id) }
                                        reviewSubmittedCheck = true
                                    } else {
                                        reviewErrorShake++
                                    }
                                },
                                interactionSource = postInteraction,
                                shape = CircleShape,
                                modifier = Modifier
                                    .boooqdPressScale(postInteraction)
                                    .height(48.dp)
                                    .testTag("detail_post_review_button"),
                            ) {
                                Text(if (isBn) "রিভিউ পোস্ট করুন" else "Post Review", fontWeight = FontWeight.SemiBold)
                            }
                            AnimatedSuccessCheck(
                                visible = reviewSubmittedCheck,
                                size = 32.dp,
                                accentColor = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            itemsIndexed(reviews, key = { idx, rev -> "rev_${idx}_${rev.id}" }) { idx, rev ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = rev.authorName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(rev.rating.coerceIn(0, 5)) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(rev.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                }
            }
        }
    }

    if (showAddToColDialog) {
        val poolForDialog = remember(book, relatedBooks, candidateBooksForBooklist) {
            (listOf(book) + relatedBooks + candidateBooksForBooklist).distinctBy { it.id }
        }
        BooklistMultiAssignDialog(
            initialBook = book,
            localCollections = localCollections,
            candidateBooks = poolForDialog,
            myUploads = myUploadsForBooklist,
            userCreatedAuthorGroups = userCreatedAuthorGroups,
            lang = lang,
            useBnDigits = useBnDigits,
            booklistSearchQuery = booklistSearchQuery,
            booklistSearchResults = booklistSearchResults,
            isBooklistSearching = isBooklistSearching,
            onBooklistSearchQueryChange = onBooklistSearchQueryChange,
            onLoadBooksByIds = onLoadBooksByIdsForBooklist,
            onToggleBooksInCollection = onToggleCollectionBooks,
            onAddBooksToCollections = onAddBooksToCollections,
            onRemoveBooksFromCollection = onRemoveBooksFromCollection,
            onCreateCollectionWithBooks = onCreateCollectionWithBooks,
            onReorderCollectionBooks = onReorderCollectionBooks,
            onRenameCollection = onRenameCollection,
            onDeleteCollection = onDeleteCollection,
            onDismiss = {
                onBooklistSearchQueryChange("")
                showAddToColDialog = false
            },
        )
    }

    if (showReportDialog) {
        val reasons = listOf(
            "Copyright / DMCA" to if (isBn) "কপিরাইট / DMCA" else "Copyright / DMCA",
            "Broken PDF" to if (isBn) "নষ্ট বা অপাঠ্য PDF" else "Broken PDF",
            "Wrong metadata" to if (isBn) "ভুল তথ্য" else "Wrong metadata",
            "Spam / Other" to if (isBn) "স্প্যাম / অন্যান্য" else "Spam / Other",
        )
        var selectedReason by remember { mutableStateOf(reasons[0].first) }
        var details by remember { mutableStateOf("") }
        var showReportUnsavedWarning by remember { mutableStateOf(false) }
        fun attemptDismissReport() {
            if (details.isNotBlank()) showReportUnsavedWarning = true else showReportDialog = false
        }

        AlertDialog(
            onDismissRequest = ::attemptDismissReport,
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বইটি রিপোর্ট করুন" else "Report this Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasons.forEach { (key, label) ->
                        BoooqdFilterChip(
                            selected = selectedReason == key,
                            onClick = { selectedReason = key },
                            label = { Text(label) },
                        )
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        placeholder = {
                            Text(if (isBn) "অতিরিক্ত বিবরণ (ঐচ্ছিক)..." else "Additional details (optional)...")
                        },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReportBook(book.id, selectedReason, details)
                        showReportDialog = false
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "জমা দিন" else "Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = ::attemptDismissReport) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )

        if (showReportUnsavedWarning) {
            com.example.openshelf.ui.components.UnsavedChangesDialog(
                warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.BOOK_REPORT,
                lang = lang,
                onKeepEditing = { showReportUnsavedWarning = false },
                onDiscard = {
                    showReportUnsavedWarning = false
                    showReportDialog = false
                },
                onSaveAndLeave = {
                    showReportUnsavedWarning = false
                    onReportBook(book.id, selectedReason, details)
                    showReportDialog = false
                },
            )
        }
    }

    if (showUnsavedReviewWarning) {
        com.example.openshelf.ui.components.UnsavedChangesDialog(
            warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.BOOK_REVIEW,
            lang = lang,
            onKeepEditing = { showUnsavedReviewWarning = false },
            onDiscard = {
                showUnsavedReviewWarning = false
                reviewBody = ""
                restorableReviewDraft = null
                scope.launch { DraftAutosaveStore.clearReviewDraft(context, book.id) }
                onBack()
            },
            onSaveAndLeave = if (reviewBody.isNotBlank()) {
                {
                    showUnsavedReviewWarning = false
                    onSubmitReview(reviewRating, reviewBody.trim())
                    reviewBody = ""
                    restorableReviewDraft = null
                    scope.launch { DraftAutosaveStore.clearReviewDraft(context, book.id) }
                    onBack()
                }
            } else {
                null
            },
        )
    }

    if (showDeleteCoverConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCoverConfirm = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "কভার ছবি মুছবেন?" else "Remove Cover Image?") },
            text = {
                Text(
                    if (isBn) {
                        "\"${book.title}\" বইটির কভার ছবি সার্ভার থেকে মুছে যাবে।"
                    } else {
                        "This removes the custom cover image for \"${book.title}\" from storage."
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteCoverConfirm = false
                        onDeleteBookCover(book)
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("detail_confirm_remove_cover_button"),
                ) {
                    Text(if (isBn) "মুছে ফেলুন" else "Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCoverConfirm = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বইটি মুছে ফেলবেন?" else "Delete this Book?") },
            text = {
                Text(
                    if (isBn) {
                        "\"${book.title}\" স্থায়ীভাবে মুছে যাবে। আপনি কি নিশ্চিত?"
                    } else {
                        "Are you sure you want to permanently remove \"${book.title}\"?"
                    },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteOwnBook(book)
                    },
                    shape = CircleShape,
                    modifier = Modifier.testTag("detail_confirm_delete_button"),
                ) {
                    Text(if (isBn) "মুছুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun BookDownloadControlCard(
    book: Book,
    record: BookDownloadRecord?,
    isCachedOffline: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val status = record?.status ?: if (isCachedOffline) DownloadStatus.COMPLETED else DownloadStatus.PAUSED
    val totalBytes = maxOf(record?.totalBytes ?: 0L, book.sizeBytes)
    val downloadedBytes = record?.downloadedBytes ?: if (status == DownloadStatus.COMPLETED) totalBytes else 0L
    val progress = record?.progressFraction ?: if (status == DownloadStatus.COMPLETED) 1f else 0f

    val statusLabel = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> if (isBn) "ডাউনলোড হচ্ছে" else "Downloading"
        DownloadStatus.PAUSED -> if (isBn) "পজ করা আছে" else "Paused"
        DownloadStatus.COMPLETED -> if (isBn) "অফলাইনে সংরক্ষিত" else "Saved Offline"
        DownloadStatus.FAILED -> if (isBn) "ব্যর্থ হয়েছে" else "Failed"
    }
    val statusColor = when (status) {
        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> MaterialTheme.colorScheme.primary
        DownloadStatus.PAUSED -> MaterialTheme.colorScheme.tertiary
        DownloadStatus.COMPLETED -> MaterialTheme.colorScheme.primary
        DownloadStatus.FAILED -> MaterialTheme.colorScheme.error
    }

    BoooqdGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detail_download_status_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = statusLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                    )
                    val bytesText = buildString {
                        if (downloadedBytes > 0L) {
                            append(Formatters.fileSize(downloadedBytes, useBnDigits))
                            if (totalBytes > 0L && totalBytes >= downloadedBytes && status != DownloadStatus.COMPLETED) {
                                append(" / ")
                                append(Formatters.fileSize(totalBytes, useBnDigits))
                            }
                        } else if (totalBytes > 0L) {
                            append(Formatters.fileSize(totalBytes, useBnDigits))
                        }
                    }
                    if (bytesText.isNotBlank()) {
                        Text(
                            text = bytesText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!record?.errorMessage.isNullOrBlank() && status == DownloadStatus.FAILED) {
                        Text(
                            text = record?.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED) {
                        FilledTonalButton(
                            onClick = onPause,
                            shape = CircleShape,
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_download_pause_button"),
                        ) {
                            Icon(Icons.Rounded.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isBn) "পজ" else "Pause")
                        }
                    } else if (status == DownloadStatus.PAUSED || status == DownloadStatus.FAILED) {
                        Button(
                            onClick = onResume,
                            shape = CircleShape,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("detail_download_resume_button"),
                        ) {
                            Icon(
                                imageVector = if (status == DownloadStatus.FAILED) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (status == DownloadStatus.FAILED) {
                                    if (isBn) "পুনরায়" else "Retry"
                                } else {
                                    if (isBn) "চালু করুন" else "Resume"
                                }
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = onDelete,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("detail_download_delete_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isBn) "মুছুন" else "Delete",
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (status == DownloadStatus.DOWNLOADING || status == DownloadStatus.QUEUED || status == DownloadStatus.PAUSED) {
                M3ExpressiveLinearProgress(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DetailActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = CircleShape,
        color = if (active) activeColor.copy(alpha = 0.16f) else glass.pillBg,
        modifier = modifier
            .boooqdPressScale(interaction)
            .minimumInteractiveComponentSize()
            .height(40.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            BoooqdIconSwap(
                icon = icon,
                contentDescription = null,
                tint = if (active) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                size = 16.dp,
            )
            SwappingStateText(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = if (active) activeColor else MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
