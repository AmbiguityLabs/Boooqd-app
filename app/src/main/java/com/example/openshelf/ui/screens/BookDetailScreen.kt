package com.example.openshelf.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.components.BookCardItem
import com.example.openshelf.ui.components.BookCoverVisual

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
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showAddToColDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reviewRating by remember { mutableIntStateOf(5) }
    var reviewBody by remember { mutableStateOf("") }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 36.dp),
        ) {
            // Top bar
            item(key = "topbar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Row {
                        IconButton(
                            onClick = { onToggleLike(book) },
                            modifier = Modifier.testTag("detail_like_button"),
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = stringResource(R.string.action_like),
                                tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
                            onClick = { onToggleBookmark(book) },
                            modifier = Modifier.testTag("detail_bookmark_button"),
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = stringResource(R.string.action_bookmark),
                                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        IconButton(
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
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share))
                        }
                        IconButton(
                            onClick = { showReportDialog = true },
                            modifier = Modifier.testTag("detail_report_button"),
                        ) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = if (lang == AppLang.BN) "রিপোর্ট করুন" else "Report book",
                            )
                        }
                    }
                }
            }

            // Editorial Hero Header
            item(key = "hero") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
                                    MaterialTheme.colorScheme.background,
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        BookCoverVisual(
                            book = book,
                            modifier = Modifier.width(126.dp),
                            cornerRadius = 12.dp,
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (book.category.isNotBlank()) {
                                Surface(
                                    onClick = { onSelectCategory(book.category) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Text(
                                        text = book.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = book.title,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = book.author,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onSelectAuthor(book.author) }
                                    .padding(vertical = 2.dp),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = Formatters.langLabel(book.language, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                val sizeStr = Formatters.fileSize(book.sizeBytes, useBnDigits)
                                if (sizeStr.isNotEmpty()) {
                                    Text("• $sizeStr", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                book.pages?.let { p ->
                                    Text(
                                        text = "• ${Formatters.digits(p.toString(), useBnDigits)} ${if (lang == AppLang.BN) "পৃষ্ঠা" else "pages"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (!book.uploaderId.isNullOrBlank()) {
                                Surface(
                                    onClick = { onOpenPublicProfile(book.uploaderId) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.testTag("detail_uploader_chip"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = if (lang == AppLang.BN) "আপলোডকারী প্রোফাইল" else "Contributor Profile",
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

            // Stats Strip
            item(key = "stats") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatChip(
                        label = if (lang == AppLang.BN) "ডাউনলোড" else "Downloads",
                        value = Formatters.number(book.downloadCount, useBnDigits),
                        modifier = Modifier.weight(1f),
                    )
                    StatChip(
                        label = if (lang == AppLang.BN) "দেখা হয়েছে" else "Views",
                        value = Formatters.number(book.viewCount, useBnDigits),
                        modifier = Modifier.weight(1f),
                    )
                    StatChip(
                        label = if (lang == AppLang.BN) "রেটিং" else "Rating",
                        value = if (book.ratingAvg > 0.0) {
                            Formatters.digits(String.format("%.1f ★", book.ratingAvg), useBnDigits)
                        } else "—",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Action Buttons (Read Online + Add to List + Web Link)
            item(key = "actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { onReadOnline(book) },
                        enabled = !isPreparingPdf,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("detail_read_online_button"),
                    ) {
                        if (isPreparingPdf) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(if (lang == AppLang.BN) "পিডিএফ প্রস্তুত হচ্ছে..." else "Preparing PDF...")
                        } else {
                            Icon(Icons.Rounded.AutoStories, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (isCachedOffline) {
                                    if (lang == AppLang.BN) "অফলাইনে পড়ুন (সংরক্ষিত)" else "Read Offline (Cached)"
                                } else {
                                    if (lang == AppLang.BN) "অনলাইনে পড়ুন (PDF রিডার)" else "Read Online in PDF Reader"
                                },
                            )
                        }
                    }

                    if (isPreparingPdf && pdfDownloadProgress > 0f) {
                        LinearProgressIndicator(
                            progress = { pdfDownloadProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                        )
                    }

                    OutlinedButton(
                        onClick = { onDownloadPdf(book) },
                        enabled = !isPreparingPdf,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_download_pdf_button"),
                    ) {
                        Icon(
                            imageVector = if (isCachedOffline) Icons.Rounded.DownloadDone else Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isCachedOffline) {
                                if (lang == AppLang.BN) "ফোনে PDF সেভ / এক্সপোর্ট করুন" else "Save / Export PDF to Device"
                            } else {
                                if (lang == AppLang.BN) "PDF ডাউনলোড ও সেভ করুন" else "Download & Save PDF"
                            },
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showAddToColDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_add_collection_button"),
                        ) {
                            Icon(Icons.Rounded.PlaylistAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (lang == AppLang.BN) "বুকলিস্টে যোগ" else "Add to List", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val url = "${OpenShelfConfig.WEB_BASE_URL}/book/${book.id}"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_open_web_button"),
                        ) {
                            Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (lang == AppLang.BN) "ওয়েবে দেখুন" else "Open Web", maxLines = 1)
                        }
                    }
                }
            }

            // Description
            if (!book.description.isNullOrBlank()) {
                item(key = "desc") {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        Text(
                            text = if (lang == AppLang.BN) "বই পরিচিতি" else "About this book",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = book.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Related Books
            if (relatedBooks.isNotEmpty()) {
                item(key = "related") {
                    Column(modifier = Modifier.padding(top = 12.dp)) {
                        Text(
                            text = if (lang == AppLang.BN) "অনুরূপ বইসমূহ" else "Related Books",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(relatedBooks, key = { "rel_${it.id}" }) { rel ->
                                BookCardItem(
                                    book = rel,
                                    isBookmarked = bookmarkedIds.contains(rel.id),
                                    useBnDigits = useBnDigits,
                                    onClick = { onSelectRelatedBook(rel) },
                                    onBookmarkClick = { onToggleBookmark(rel) },
                                    modifier = Modifier.width(146.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Reviews Section + Write Review
            item(key = "reviews_header") {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = if (lang == AppLang.BN) "পাঠক রিভিউ (${Formatters.number(reviews.size, useBnDigits)})" else "Reader Reviews (${reviews.size})",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        for (s in 1..5) {
                            IconButton(onClick = { reviewRating = s }) {
                                Icon(
                                    imageVector = if (s <= reviewRating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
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
                            Text(if (lang == AppLang.BN) "এই বই সম্পর্কে আপনার মতামত লিখুন..." else "Write your thoughts on this book...")
                        },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (reviewBody.isNotBlank()) {
                                onSubmitReview(reviewRating, reviewBody)
                                reviewBody = ""
                            }
                        },
                        enabled = reviewBody.isNotBlank(),
                        modifier = Modifier.testTag("detail_post_review_button"),
                    ) {
                        Text(if (lang == AppLang.BN) "রিভিউ পোস্ট করুন" else "Post Review")
                    }
                }
            }

            items(reviews, key = { "rev_${it.id}" }) { rev ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(rev.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("★".repeat(rev.rating), color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelMedium)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(rev.body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showAddToColDialog) {
        AlertDialog(
            onDismissRequest = { showAddToColDialog = false },
            title = { Text(if (lang == AppLang.BN) "বুকলিস্ট নির্বাচন করুন" else "Choose a Personal Booklist") },
            text = {
                if (localCollections.isEmpty()) {
                    Text(
                        if (lang == AppLang.BN) "আগে লাইব্রেরি ট্যাব থেকে একটি নতুন বুকলিস্ট তৈরি করুন।" else "Create a personal booklist in the Library tab first.",
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        localCollections.forEach { col ->
                            Surface(
                                onClick = {
                                    onAddToCollection(col.id, book)
                                    showAddToColDialog = false
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${col.name} (${col.bookCount})",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddToColDialog = false }) {
                    Text(if (lang == AppLang.BN) "বন্ধ করুন" else "Close")
                }
            },
        )
    }

    if (showReportDialog) {
        val reasons = listOf(
            "Copyright / DMCA" to if (lang == AppLang.BN) "কপিরাইট / DMCA" else "Copyright / DMCA",
            "Broken PDF" to if (lang == AppLang.BN) "নষ্ট বা অপাঠ্য PDF" else "Broken PDF",
            "Wrong metadata" to if (lang == AppLang.BN) "ভুল তথ্য" else "Wrong metadata",
            "Spam / Other" to if (lang == AppLang.BN) "স্প্যাম / অন্যান্য" else "Spam / Other",
        )
        var selectedReason by remember { mutableStateOf(reasons[0].first) }
        var details by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text(if (lang == AppLang.BN) "বইটি রিপোর্ট করুন" else "Report this Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    reasons.forEach { (key, label) ->
                        FilterChip(
                            selected = selectedReason == key,
                            onClick = { selectedReason = key },
                            label = { Text(label) },
                        )
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        placeholder = {
                            Text(if (lang == AppLang.BN) "অতিরিক্ত বিবরণ (ঐচ্ছিক)..." else "Additional details (optional)...")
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
                ) {
                    Text(if (lang == AppLang.BN) "জমা দিন" else "Submit Report")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text(if (lang == AppLang.BN) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun StatChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
