package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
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
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact native port of `BookvoidBd-main/src/components/screens/BookDetailScreen.tsx`:
 * - Minimal editorial top bar (Back link left, Report flag right)
 * - Above-the-fold 2:3 depth cover + inline category/language/private badges, serif title,
 *   author, year/edition, and clean typographic stat strip
 * - #Tags pill strip
 * - Side-by-side Read Online + Download PDF primary CTAs + Icon-first secondary pill row
 *   (Bookmark, Add to List, Like + count, Share, Web)
 * - Animated `BookDownloadSignatureCard` during offline PDF export/download
 * - Folded Synopsis / Description panel with rotating chevron
 * - Clean editorial divider reviews + 2-column Related Books grid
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
    downloadRecord: BookDownloadRecord? = null,
    onPauseDownload: (Book) -> Unit = {},
    onResumeDownload: (Book) -> Unit = {},
    onDeleteDownload: (Book) -> Unit = {},
    onSelectHashtag: (String) -> Unit = {},
    backAttemptToken: Int = 0,
    onHasUnsavedReviewChanged: (Boolean) -> Unit = {},
    isOffline: Boolean = false,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isBn = lang == AppLang.BN

    val glass = LocalBoooqdGlass.current
    val celebration = LocalBoooqdCelebration.current
    var showAddToColDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showUnsavedReviewWarning by remember { mutableStateOf(false) }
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
            // Minimal Editorial Top Bar (`BookDetailScreen.tsx`: Back left, Report right)
            item(key = "topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = ::attemptBack)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("detail_back_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ফিরে যান" else "Back",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    IconButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.testTag("detail_report_button"),
                    ) {
                        Icon(
                            Icons.Outlined.Flag,
                            contentDescription = if (isBn) "রিপোর্ট করুন" else "Report book",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }

            // Hero Header: 2:3 Spine Book Cover + Editorial Metadata & Inline Stats
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        BookCoverVisual(
                            book = book,
                            modifier = Modifier
                                .width(122.dp)
                                .boooqdSharedElement(BoooqdSharedKeys.bookCover(book.id))
                                .boooqd3DTilt(maxAngleDeg = 8f),
                            cornerRadius = 11.dp,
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
                                    modifier = Modifier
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
                                if (book.ratingAvg > 0.0) add("★ ${Formatters.digits(String.format("%.1f", book.ratingAvg), useBnDigits)}")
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
                                containerColor = glass.pillBg,
                                contentColor = if (isUserHashtag) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (isUserHashtag) FontWeight.SemiBold else FontWeight.Normal,
                                onClick = if (isClickable) {
                                    {
                                        if (isUserHashtag) onSelectHashtag(target!!)
                                        else onSelectCategory(target!!)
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
                    if (isOffline) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isCachedOffline) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.errorContainer
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("detail_offline_status_pill"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCachedOffline) Icons.Rounded.OfflinePin else Icons.Rounded.WifiOff,
                                    contentDescription = null,
                                    tint = if (isCachedOffline) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (isCachedOffline) {
                                        if (isBn) "অফলাইনে পড়া যাবে — ডিভাইসে সংরক্ষিত" else "Available Offline — Saved on this device"
                                    } else {
                                        if (isBn) "অফলাইন মোড — ডাউনলোড বা পড়তে ইন্টারনেট প্রয়োজন" else "Offline Mode — Internet needed to stream or download"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isCachedOffline) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onErrorContainer
                                    },
                                )
                            }
                        }
                    }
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
                        OutlinedButton(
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

                    // Secondary Icon-First Pill Row (Bookmark, Add to List, AnimatedLikePill, Share, Web)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                        DetailActionPill(
                            icon = Icons.Outlined.PlaylistAdd,
                            label = if (isBn) "তালিকায়" else "Add to List",
                            active = false,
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
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                ) {
                    LearnMoreAccordionCard(
                        title = if (isBn) "ফাইল ও আর্কাইভ তথ্য" else "Learn more • Edition & PDF Details",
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
                itemsIndexed(relatedPairs, key = { _, pair -> "relrow_${pair.first().id}" }) { rowIdx, pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 5.dp)
                            .boooqdStaggeredEntrance(rowIdx),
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

            // Reviews Section + Write Review (Editorial divider layout)
            item(key = "reviews_header") {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (isBn) "পাঠক রিভিউ (${Formatters.number(reviews.size, useBnDigits)})" else "Reader Reviews (${reviews.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(8.dp))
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
                        Spacer(Modifier.height(10.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (s in 1..5) {
                            IconButton(onClick = { reviewRating = s }) {
                                Icon(
                                    imageVector = if (s <= reviewRating) Icons.Filled.Star else Icons.Outlined.StarOutline,
                                    contentDescription = "$s stars",
                                    tint = MaterialTheme.colorScheme.secondary,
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
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .boooqdErrorShake(reviewErrorShake),
                    )
                    Spacer(Modifier.height(8.dp))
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
                                    celebration?.fireConfetti()
                                } else {
                                    reviewErrorShake++
                                }
                            },
                            interactionSource = postInteraction,
                            shape = CircleShape,
                            modifier = Modifier
                                .boooqdPressScale(postInteraction)
                                .testTag("detail_post_review_button"),
                        ) {
                            Text(if (isBn) "রিভিউ পোস্ট করুন" else "Post Review")
                        }
                        AnimatedSuccessCheck(
                            visible = reviewSubmittedCheck,
                            size = 32.dp,
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            itemsIndexed(reviews, key = { _, rev -> "rev_${rev.id}" }) { idx, rev ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .boooqdStaggeredEntrance(idx),
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(rev.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
        var activeBookForList by remember(book.id, showAddToColDialog) { mutableStateOf(book) }
        var newPlaylistName by remember(showAddToColDialog) { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddToColDialog = false },
            containerColor = glass.sheetBg,
            title = {
                Text(
                    text = if (isBn) "বুকলিস্টে যোগ করুন" else "Add to Booklist",
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "active_target_book") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(14.dp),
                            tone = BoooqdGlassTone.SUBTLE,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                BookCoverVisual(
                                    book = activeBookForList,
                                    modifier = Modifier.width(36.dp),
                                    cornerRadius = 5.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isBn) "নির্বাচিত বই" else "Adding book",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = activeBookForList.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = activeBookForList.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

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
                                        text = if (isBn) "নতুন প্লেলিস্টের নাম..." else "New playlist name...",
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
                                        onCreateCollectionWithBook(clean, activeBookForList)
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

                    item(key = "playlists_header") {
                        Text(
                            text = if (isBn) {
                                "আপনার প্লেলিস্ট (চেকমার্কে ট্যাপ করলেই যোগ হবে)"
                            } else {
                                "Your Playlists (tap a checkmark to add)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    if (localCollections.isEmpty()) {
                        item(key = "playlists_empty") {
                            Text(
                                text = if (isBn) {
                                    "উপরে নাম লিখে প্রথম প্লেলিস্ট তৈরি করুন, অথবা নিচের যেকোনো বইয়ে \"Add to booklist\" ট্যাপ করুন।"
                                } else {
                                    "Create a playlist above, or tap \"Add to booklist\" on any of your books below."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        itemsIndexed(localCollections, key = { _, col -> "chk_${col.id}" }) { _, col ->
                            val isChecked = col.bookIds.contains(activeBookForList.id)
                            BoooqdGlassSurface(
                                onClick = {
                                    onToggleCollection(col.id, activeBookForList)
                                    if (!isChecked) celebration?.fireConfetti()
                                },
                                shape = RoundedCornerShape(14.dp),
                                tone = if (isChecked) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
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
                                            fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "${Formatters.number(col.bookCount, useBnDigits)}টি বই"
                                            } else {
                                                "${col.bookCount} books"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            onToggleCollection(col.id, activeBookForList)
                                            if (!isChecked) celebration?.fireConfetti()
                                        },
                                        modifier = Modifier.testTag("booklist_checkmark_${col.id}"),
                                    ) {
                                        Icon(
                                            imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                            contentDescription = if (isChecked) {
                                                if (isBn) "${col.name} থেকে সরান" else "Added to ${col.name}"
                                            } else {
                                                if (isBn) "${col.name}-এ যোগ করুন" else "Add to ${col.name}"
                                            },
                                            tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (userCreatedAuthorGroups.isNotEmpty()) {
                        item(key = "created_authors_header") {
                            Spacer(Modifier.height(4.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isBn) {
                                    "আপনার তৈরি লেখক ও তাদের বই"
                                } else {
                                    "Your Created Authors & Their Books"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        itemsIndexed(userCreatedAuthorGroups, key = { idx, g -> "grp_${idx}_${g.name}" }) { _, group ->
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
                                                .size(30.dp)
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
                                                "${Formatters.number(group.books.size, useBnDigits)} বই"
                                            } else {
                                                "${group.books.size} books"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    if (group.books.isEmpty()) {
                                        Text(
                                            text = if (isBn) {
                                                "এই লেখকের অধীনে এখনো কোনো বই নেই।"
                                            } else {
                                                "No books uploaded under this author yet."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    } else {
                                        group.books.forEach { authorBook ->
                                            val isCurrentTarget = activeBookForList.id == authorBook.id
                                            val isInAnyList = localCollections.any { it.bookIds.contains(authorBook.id) }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (isCurrentTarget) {
                                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                                        } else {
                                                            Color.Transparent
                                                        },
                                                    )
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                BookCoverVisual(
                                                    book = authorBook,
                                                    modifier = Modifier.width(30.dp),
                                                    cornerRadius = 4.dp,
                                                )
                                                Text(
                                                    text = authorBook.title,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                FilledTonalButton(
                                                    onClick = {
                                                        activeBookForList = authorBook
                                                        if (localCollections.isEmpty()) {
                                                            onCreateCollectionWithBook(
                                                                if (isBn) "আমার বুকলিস্ট" else "My Booklist",
                                                                authorBook,
                                                            )
                                                            celebration?.fireConfetti()
                                                        } else {
                                                            val firstUnchecked = localCollections.firstOrNull {
                                                                !it.bookIds.contains(authorBook.id)
                                                            }
                                                            if (firstUnchecked != null) {
                                                                onAddToCollection(firstUnchecked.id, authorBook)
                                                                celebration?.fireConfetti()
                                                            }
                                                        }
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                    shape = CircleShape,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .testTag("created_author_add_book_${authorBook.id}"),
                                                ) {
                                                    Text(
                                                        text = if (isBn) {
                                                            if (isInAnyList) "তালিকায় আছে" else "Add to booklist"
                                                        } else {
                                                            "Add to booklist"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAddToColDialog = false },
                    modifier = Modifier.testTag("booklist_dialog_done"),
                ) {
                    Text(if (isBn) "সম্পন্ন" else "Done")
                }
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
                        OutlinedButton(
                            onClick = onPause,
                            shape = CircleShape,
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
                    OutlinedButton(
                        onClick = onDelete,
                        shape = CircleShape,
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
