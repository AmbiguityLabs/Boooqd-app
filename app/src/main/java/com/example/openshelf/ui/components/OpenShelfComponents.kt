package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.R
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BOOOQD_MOOD_PRESETS
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.BoooqdSharedKeys
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import java.util.Locale

private data class ArchivalBookEdition(
    val bg: Color,
    val border: Color,
    val text: Color,
    val muted: Color,
    val rule: Color,
)

// Exact 5 archival cloth editions from BookvoidBd `src/components/ui/BookCard.tsx`
private val ARCHIVAL_BOOK_EDITIONS = listOf(
    ArchivalBookEdition(
        bg = Color(0xFF1B3B36),
        border = Color(0xFF2D5E56),
        text = Color(0xFFF3F8F6),
        muted = Color(0xFFA7C9C2),
        rule = Color(0xFF4B8A7E),
    ),
    ArchivalBookEdition(
        bg = Color(0xFF381E1A),
        border = Color(0xFF61362E),
        text = Color(0xFFFAF3F0),
        muted = Color(0xFFD6B8AD),
        rule = Color(0xFF8F5F51),
    ),
    ArchivalBookEdition(
        bg = Color(0xFF1A2433),
        border = Color(0xFF334663),
        text = Color(0xFFEEF3FA),
        muted = Color(0xFFAFC2DB),
        rule = Color(0xFF526F99),
    ),
    ArchivalBookEdition(
        bg = Color(0xFF2A261F),
        border = Color(0xFF4D4539),
        text = Color(0xFFF5F1E8),
        muted = Color(0xFFCEC5B4),
        rule = Color(0xFF877961),
    ),
    ArchivalBookEdition(
        bg = Color(0xFF2B1B24),
        border = Color(0xFF523546),
        text = Color(0xFFF6ECF2),
        muted = Color(0xFFD4B0C5),
        rule = Color(0xFF8C5875),
    ),
)

// Exact 10 archival spine cloth pairs from `src/components/ui/CollectionCard.tsx`
private val SPINE_CLOTH_COLORS = listOf(
    Color(0xFF134E4A) to Color(0xFFECFDF5),
    Color(0xFF7C2D12) to Color(0xFFFFF7ED),
    Color(0xFF1E3A8A) to Color(0xFFEFF6FF),
    Color(0xFF78350F) to Color(0xFFFFFBEB),
    Color(0xFF881337) to Color(0xFFFFF1F2),
    Color(0xFF0F4C5C) to Color(0xFFF0FDFA),
    Color(0xFF3F4E4F) to Color(0xFFF8FAFC),
    Color(0xFF581C87) to Color(0xFFFAF5FF),
    Color(0xFF365314) to Color(0xFFF7FEE7),
    Color(0xFF9A3412) to Color(0xFFFFF7ED),
)

private val VOLUME_HEIGHT_CADENCE = listOf(0.94f, 0.82f, 0.90f, 0.78f, 0.96f, 0.86f)

private fun collectionAccentGlow(tone: String): List<Color> = when (tone.lowercase(Locale.US)) {
    "rust" -> listOf(Color(0xFF9A3412).copy(alpha = 0.14f), Color.Transparent, Color(0xFF5C1D09).copy(alpha = 0.12f))
    "cobalt" -> listOf(Color(0xFF0369A1).copy(alpha = 0.15f), Color.Transparent, Color(0xFF0C4A6E).copy(alpha = 0.12f))
    "indigo" -> listOf(Color(0xFF364FC7).copy(alpha = 0.14f), Color.Transparent, Color(0xFF1C2866).copy(alpha = 0.12f))
    "plum" -> listOf(Color(0xFF6D28D9).copy(alpha = 0.15f), Color.Transparent, Color(0xFF4C1D95).copy(alpha = 0.12f))
    "amber" -> listOf(Color(0xFF92400E).copy(alpha = 0.14f), Color.Transparent, Color(0xFF451A03).copy(alpha = 0.12f))
    "crimson" -> listOf(Color(0xFF881337).copy(alpha = 0.14f), Color.Transparent, Color(0xFF4C0519).copy(alpha = 0.12f))
    else -> listOf(Color(0xFF0F5E54).copy(alpha = 0.14f), Color.Transparent, Color(0xFF08342F).copy(alpha = 0.12f))
}

/**
 * Exact native port of `BookCoverVisual` from BookvoidBd (`src/components/ui/BookCard.tsx`).
 * Uses real-book asymmetric corners (`rounded-r-lg rounded-l-[2px]`), realistic spine crease,
 * and framed archival cloth typographic editions when cover images are absent.
 */
@Composable
fun BookCoverVisual(
    book: Book,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    rankBadge: Int? = null,
    useBnDigits: Boolean = false,
    shadowElevation: Dp = 0.dp,
    enableCrossfade: Boolean = false,
    targetWidthPx: Int = 360,
) {
    val bookShape = remember(cornerRadius) {
        RoundedCornerShape(
            topStart = 2.dp,
            bottomStart = 2.dp,
            topEnd = cornerRadius,
            bottomEnd = cornerRadius,
        )
    }
    val titleStr = book.title
    val edition = remember(titleStr) {
        val editionHash = (titleStr.firstOrNull()?.code ?: 0) +
            (titleStr.lastOrNull()?.code ?: 0) +
            titleStr.length
        ARCHIVAL_BOOK_EDITIONS[editionHash % ARCHIVAL_BOOK_EDITIONS.size]
    }
    val coverUrl = remember(book.coverUrl) {
        OpenShelfConfig.normalizeWorkerCoverUrl(book.coverUrl)
    }

    val hasCoverUrl = !coverUrl.isNullOrBlank()
    var coverFailed by remember(coverUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .aspectRatio(2f / 3f)
            .then(
                if (shadowElevation > 0.dp) {
                    Modifier.shadow(elevation = shadowElevation, shape = bookShape, clip = false)
                } else {
                    Modifier
                },
            )
            .clip(bookShape)
            .background(
                if (hasCoverUrl && !coverFailed) {
                    edition.bg.copy(alpha = 0.25f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .border(0.5.dp, Color.Black.copy(alpha = 0.12f), bookShape),
    ) {
        if (!hasCoverUrl || coverFailed) {
            ArchivalTypographicCover(book, edition)
        }
        if (hasCoverUrl && !coverFailed) {
            val context = LocalContext.current
            val reqWidthPx = targetWidthPx.coerceIn(96, 720)
            val reqHeightPx = (reqWidthPx * 3) / 2
            val coverReq = remember(coverUrl, reqWidthPx, reqHeightPx, enableCrossfade, context) {
                ImageRequest.Builder(context)
                    .data(coverUrl)
                    .size(reqWidthPx, reqHeightPx)
                    .precision(Precision.INEXACT)
                    .crossfade(enableCrossfade)
                    .build()
            }
            AsyncImage(
                model = coverReq,
                contentDescription = book.title,
                contentScale = ContentScale.Crop,
                onError = { coverFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Exact `.book-spine-effect` vertical lighting sheen along left spine
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.28f),
                        0.035f to Color.White.copy(alpha = 0.16f),
                        0.065f to Color.Black.copy(alpha = 0.10f),
                        0.12f to Color.Transparent,
                    )
                ),
        )

        // Exact Hero rank numeral style: bottom gradient scrim + large bold serif rank at bottom-left
        if (rankBadge != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.78f),
                            )
                        )
                    ),
            )
            Text(
                text = Formatters.digits(rankBadge.toString(), useBnDigits),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 8.dp),
            )
        }
    }
}

@Composable
private fun ArchivalTypographicCover(book: Book, edition: ArchivalBookEdition) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(edition.bg)
            .padding(8.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .border(1.dp, edition.border)
                .padding(8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = book.category.ifBlank { "Digital Edition" },
                style = MaterialTheme.typography.labelSmall,
                color = edition.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .height(1.dp)
                        .background(edition.rule),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = MaterialTheme.typography.titleLarge.fontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = edition.text,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column {
                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))
                Spacer(Modifier.height(4.dp))
                Text(
                    text = book.author.ifBlank { "Unknown" },
                    style = MaterialTheme.typography.labelSmall,
                    color = edition.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Exact native port of `BookCard` (`vector-card`) from BookvoidBd (`src/components/ui/BookCard.tsx`).
 */
@Composable
fun BookCardItem(
    book: Book,
    isBookmarked: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current

    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier.testTag("book_card_${book.id}"),
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Box {
                BookCoverVisual(
                    book = book,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 8.dp,
                    targetWidthPx = 320,
                )
                Surface(
                    onClick = onBookmarkClick,
                    shape = CircleShape,
                    color = glass.orbBg,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .minimumInteractiveComponentSize()
                        .size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.action_bookmark),
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(7.dp))
            Text(
                text = book.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = book.author.ifBlank { "Unknown" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            // Exact web BookCard metadata line: amber ★ rating · published_year · brand edition_label (or category)
            val hasRating = book.ratingAvg > 0.0
            val hasYear = book.publishedYear != null
            val hasEdition = !book.editionLabel.isNullOrBlank()
            val showMeta = hasRating || hasYear || hasEdition || book.category.isNotBlank()
            if (showMeta) {
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (hasRating) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B),
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = Formatters.digits(String.format(Locale.US, "%.1f", book.ratingAvg), useBnDigits),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (hasYear) {
                        if (hasRating) {
                            Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = Formatters.digits(book.publishedYear.toString(), useBnDigits),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (hasEdition) {
                        if (hasRating || hasYear) {
                            Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = book.editionLabel!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!hasRating && !hasYear && !hasEdition && book.category.isNotBlank()) {
                        Text(
                            text = book.category,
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
}

/**
 * Exact native port of `CollectionCard` + `CollectionSpineStack` from BookvoidBd (`src/components/ui/CollectionCard.tsx`).
 * Displays either the collection cover art OR a multi-volume library shelf spine showcase with
 * staggered archival cloth heights, leaning end-volume, and frosted dark bottom-right count pill.
 */
@Composable
fun CollectionCardItem(
    collection: BookCollection,
    lang: AppLang,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val countVal = (collection.bookCount.takeIf { it > 0 } ?: collection.bookIds.size)
    val kindLabel = when (collection.kind.lowercase(Locale.US)) {
        "somogro" -> if (lang == AppLang.BN) "সমগ্র" else "Complete Works"
        "curated" -> if (lang == AppLang.BN) "নির্বাচিত" else "Curated"
        "reading_list", "personal" -> if (lang == AppLang.BN) "পড়ার তালিকা" else "Reading List"
        else -> if (lang == AppLang.BN) "সিরিজ" else "Series"
    }

    BoooqdGlassSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier.testTag("collection_card_${collection.id}"),
    ) {
        Column {
            // Top Showcase: Collection Cover OR Archival Multi-Volume Spine Shelf
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                val colCoverUrl = remember(collection.coverUrl) {
                    OpenShelfConfig.normalizeWorkerCoverUrl(collection.coverUrl)
                }
                val hasColCoverUrl = !colCoverUrl.isNullOrBlank()
                var colCoverFailed by remember(colCoverUrl) { mutableStateOf(false) }
                if (!hasColCoverUrl || colCoverFailed) {
                    CollectionSpineShelfGraphic(collection)
                }
                if (hasColCoverUrl && !colCoverFailed) {
                    val context = LocalContext.current
                    val colCoverReq = remember(colCoverUrl, context) {
                        ImageRequest.Builder(context)
                            .data(colCoverUrl)
                            .size(560, 280)
                            .precision(Precision.INEXACT)
                            .crossfade(false)
                            .build()
                    }
                    AsyncImage(
                        model = colCoverReq,
                        contentDescription = collection.name,
                        contentScale = ContentScale.Crop,
                        onError = { colCoverFailed = true },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Bottom scrim + frosted dark pill badge (`X books`) matching web CollectionSpineStack
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        ),
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.58f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = "${Formatters.number(countVal, useBnDigits)}" +
                            if (lang == AppLang.BN) "টি বই" else " books",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            // Card Footer Metadata
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = kindLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (!collection.authorFocus.isNullOrBlank()) {
                        Text("·", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = collection.authorFocus,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!collection.description.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = collection.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionSpineShelfGraphic(collection: BookCollection) {
    val glowBrush = remember(collection.accentTone) {
        Brush.linearGradient(collectionAccentGlow(collection.accentTone))
    }
    val covers = remember(collection.previewCovers) {
        collection.previewCovers
            .mapNotNull { OpenShelfConfig.normalizeWorkerCoverUrl(it) }
            .distinct()
            .take(BooklistAssignmentLogic.MAX_PREVIEW_COVERS)
    }
    val effectiveCount = maxOf(covers.size, collection.bookCount, collection.bookIds.size)
    val slotCount = if (covers.isNotEmpty()) {
        maxOf(covers.size, effectiveCount.coerceAtMost(BooklistAssignmentLogic.MAX_PREVIEW_COVERS))
            .coerceIn(3, BooklistAssignmentLogic.MAX_PREVIEW_COVERS)
    } else {
        effectiveCount.coerceIn(4, 7)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glowBrush),
    ) {
        // Wooden / architectural shelf plank along bottom
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .align(Alignment.BottomCenter)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.Bottom,
        ) {
            for (idx in 0 until slotCount) {
                val heightFraction = VOLUME_HEIGHT_CADENCE[idx % VOLUME_HEIGHT_CADENCE.size]
                val (bg, foil) = SPINE_CLOTH_COLORS[idx % SPINE_CLOTH_COLORS.size]
                val isLeaningLast = idx == slotCount - 1 && slotCount >= 5
                val coverUrl = covers.getOrNull(idx)
                var spineCoverLoaded by remember(coverUrl) { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(heightFraction)
                        .then(if (isLeaningLast) Modifier.padding(start = 3.dp).rotate(4f) else Modifier)
                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp, bottomStart = 1.dp, bottomEnd = 1.dp))
                        .background(bg)
                        .border(
                            0.5.dp,
                            Color.White.copy(alpha = 0.16f),
                            RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                        ),
                ) {
                    if (coverUrl.isNullOrBlank() || !spineCoverLoaded) {
                        // Archival linen-bound spine details (foil bands + center emblem) when no cover image is rendered
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .height(2.dp)
                                .align(Alignment.TopCenter)
                                .background(foil.copy(alpha = 0.55f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 5.dp)
                                .height(1.dp)
                                .align(Alignment.Center)
                                .background(foil.copy(alpha = 0.35f)),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 10.dp)
                                .height(2.dp)
                                .align(Alignment.BottomCenter)
                                .background(foil.copy(alpha = 0.45f)),
                        )
                    }
                    if (!coverUrl.isNullOrBlank()) {
                        val context = LocalContext.current
                        val spineReq = remember(coverUrl, context) {
                            ImageRequest.Builder(context)
                                .data(coverUrl)
                                .size(96, 220)
                                .precision(Precision.INEXACT)
                                .crossfade(false)
                                .build()
                        }
                        AsyncImage(
                            model = spineReq,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onSuccess = { spineCoverLoaded = true },
                            onError = { spineCoverLoaded = false },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    // Tactile spine crease highlight
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(3.dp)
                            .background(Color.Black.copy(alpha = 0.28f)),
                    )
                }
            }
        }
    }
}

@Composable
fun AuthModalDialog(
    lang: AppLang,
    isLoading: Boolean,
    errorMessage: String?,
    onContinueWithEmail: (email: String, password: String) -> Unit,
    onContinueWithGoogle: () -> Unit,
    onDismiss: () -> Unit,
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    var shakeTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            shakeTrigger++
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 12.dp,
            modifier = Modifier.boooqdErrorShake(shakeTrigger),
        ) {
            val glass = LocalBoooqdGlass.current
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BoooqdBrandLogo(modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (lang == AppLang.BN) "boooqd" else "Continue to boooqd",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    singleLine = true,
                    placeholder = { Text(if (lang == AppLang.BN) "ইমেইল" else "Email address") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    singleLine = true,
                    placeholder = { Text(if (lang == AppLang.BN) "পাসওয়ার্ড (কমপক্ষে ৬ অক্ষর)" else "Password (min 6 chars)") },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (!isLoading) {
                                onContinueWithEmail(email, password)
                            }
                        },
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                )

                Button(
                    onClick = { if (!isLoading) onContinueWithEmail(email, password) },
                    enabled = !isLoading,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auth_email_submit_button"),
                ) {
                    if (isLoading) {
                        M3ExpressiveLoadingIndicator(
                            size = 22.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(
                            text = if (lang == AppLang.BN) "ইমেইল দিয়ে চালিয়ে যান" else "Continue with Email",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                    Text(
                        text = if (lang == AppLang.BN) "অথবা" else "OR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant)
                }

                val googleInteraction = remember { MutableInteractionSource() }
                Surface(
                    onClick = { if (!isLoading) onContinueWithGoogle() },
                    interactionSource = googleInteraction,
                    enabled = !isLoading,
                    shape = CircleShape,
                    color = glass.pillBg,
                    modifier = Modifier
                        .boooqdPressScale(googleInteraction)
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auth_google_signin_button"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        GoogleGMark(modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (lang == AppLang.BN) "Google দিয়ে চালিয়ে যান" else "Continue with Google",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleGMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.21f
        val inset = stroke / 2f
        val arcSize = Size(size.width - stroke, size.height - stroke)
        val topLeft = Offset(inset, inset)

        // Red top-left arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Yellow left arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 78f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Green bottom arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 40f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Blue right arc
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 56f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt),
        )
        // Blue horizontal crossbar
        val midY = size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, midY),
            end = Offset(size.width - inset, midY),
            strokeWidth = stroke,
            cap = StrokeCap.Butt,
        )
    }
}

/**
 * Exact native port of `MoodCheckInModal.tsx` from BookvoidBd:
 * 4x2 grid of circular mood swatches syncing both BrandPalette and Surface Atmosphere.
 */
@Composable
fun MoodCheckInModal(
    currentPalette: com.example.openshelf.model.BrandPalette,
    isDark: Boolean,
    lang: AppLang,
    onSelectMood: (com.example.openshelf.model.MoodPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val rows = com.example.openshelf.model.BOOOQD_MOOD_PRESETS.chunked(4)

    Dialog(onDismissRequest = onDismiss) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "আজ আপনার মুড কেমন?" else "How are you feeling today?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isBn) "মুড অনুযায়ী অ্যাপের রঙ ও আবহ বদলে যাবে" else "Your reading atmosphere adapts to your mood",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            rowItems.forEach { preset ->
                                val selected = preset.palette == currentPalette
                                val swatch = if (isDark) preset.darkSwatch else preset.lightSwatch
                                val swatchInteraction = remember { MutableInteractionSource() }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .weight(1f)
                                        .boooqdPressScale(swatchInteraction)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(
                                            interactionSource = swatchInteraction,
                                            indication = null,
                                        ) { onSelectMood(preset) }
                                        .padding(vertical = 6.dp)
                                        .testTag("mood_preset_${preset.id}"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (selected) 3.dp else 1.dp,
                                                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                                shape = CircleShape,
                                            )
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(swatch),
                                    ) {
                                        AnimatedSuccessCheck(
                                            visible = selected,
                                            size = 24.dp,
                                            accentColor = if (isDark) Color(0xFF041916) else Color.White,
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (isBn) preset.labelBn else preset.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
}

@Composable
fun NotificationsDialog(
    notifications: List<com.example.openshelf.model.AppNotification>,
    lang: AppLang,
    onMarkAllRead: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val hasUnread = notifications.any { !it.isRead }

    val glass = LocalBoooqdGlass.current
    Dialog(onDismissRequest = onDismiss) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(24.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Text(
                            text = if (isBn) "নোটিফিকেশন" else "Notifications",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (hasUnread) {
                            TextButton(onClick = onMarkAllRead) {
                                Text(if (isBn) "সব পড়া হয়েছে" else "Mark all read")
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                        }
                    }
                }

                if (notifications.isEmpty()) {
                    Text(
                        text = if (isBn) "কোনো নতুন নোটিফিকেশন নেই।" else "You're all caught up — no notifications yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(300.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(notifications, key = { idx, it -> "notif_${idx}_${it.id}" }) { _, item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (!item.isRead) {
                                    glass.lensBg
                                } else {
                                    glass.cardSubtleBg
                                },
                                border = boooqdGlassStroke(
                                    borderColor = if (!item.isRead) glass.lensBorder else glass.border,
                                    width = 0.75.dp,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold,
                                    )
                                    if (item.body.isNotBlank()) {
                                        Text(
                                            text = item.body,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeCustomizationDialog(
    themeSetting: AppThemeSetting,
    palette: BrandPalette,
    colorTone: ColorTone,
    langSetting: AppLangSetting,
    lang: AppLang,
    isDark: Boolean,
    onSelectTheme: (AppThemeSetting) -> Unit,
    onSelectPalette: (BrandPalette) -> Unit,
    onSelectColorTone: (ColorTone) -> Unit,
    onSelectLangSetting: (AppLangSetting) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val paletteLabels = remember(isBn) {
        mapOf(
            BrandPalette.EVERGREEN to if (isBn) "এভারগ্রিন" else "Evergreen",
            BrandPalette.COBALT to if (isBn) "কোবাল্ট" else "Cobalt",
            BrandPalette.INDIGO to if (isBn) "ইন্ডিগো" else "Indigo",
            BrandPalette.PLUM to if (isBn) "প্লাম" else "Plum",
            BrandPalette.CRIMSON to if (isBn) "ক্রিমসন" else "Crimson",
            BrandPalette.AMBER to if (isBn) "অ্যাম্বার" else "Amber",
            BrandPalette.ROSE to if (isBn) "রোজ" else "Rose",
            BrandPalette.EMERALD to if (isBn) "এমেরাল্ড" else "Emerald",
        )
    }

    Dialog(onDismissRequest = onDismiss) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column {
                            Text(
                                text = if (isBn) "রূপ ও থিম স্টুডিও" else "Appearance & Studio Themes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (isBn) "রঙ, মোড ও ভাষা তাৎক্ষণিকভাবে বদলান" else "Personalize mode, palette, atmosphere & language",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cd_close))
                    }
                }

                // Mode: System / Light / Dark
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "ডিসপ্লে মোড" else "Display Mode",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppThemeSetting.entries.forEach { mode ->
                            val (label, icon) = when (mode) {
                                AppThemeSetting.SYSTEM -> (if (isBn) "সিস্টেম" else "System") to Icons.Outlined.BrightnessAuto
                                AppThemeSetting.LIGHT -> (if (isBn) "লাইট" else "OLED White") to Icons.Outlined.LightMode
                                AppThemeSetting.DARK -> (if (isBn) "ডার্ক" else "OLED Black") to Icons.Outlined.DarkMode
                            }
                            BoooqdFilterChip(
                                selected = themeSetting == mode,
                                onClick = { onSelectTheme(mode) },
                                leadingIcon = {
                                    Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            )
                        }
                    }
                }

                // 8 Brand Color Palettes
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "ব্র্যান্ড কালার প্যালেট" else "Accent Palette",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val rows = BOOOQD_MOOD_PRESETS.chunked(4)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { rowPresets ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                rowPresets.forEach { preset ->
                                    val selected = preset.palette == palette
                                    val swatch = if (isDark) preset.darkSwatch else preset.lightSwatch
                                    val name = paletteLabels[preset.palette] ?: preset.labelEn
                                    val swatchInteraction = remember { MutableInteractionSource() }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .weight(1f)
                                            .boooqdPressScale(swatchInteraction)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(
                                                interactionSource = swatchInteraction,
                                                indication = null,
                                            ) { onSelectPalette(preset.palette) }
                                            .padding(vertical = 4.dp)
                                            .testTag("theme_palette_${preset.palette.name.lowercase()}"),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .border(
                                                    width = if (selected) 2.5.dp else 1.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                                                    shape = CircleShape,
                                                )
                                                .padding(4.dp)
                                                .clip(CircleShape)
                                                .background(swatch),
                                        ) {
                                            AnimatedSuccessCheck(
                                                visible = selected,
                                                size = 22.dp,
                                                accentColor = if (isDark) Color(0xFF041916) else Color.White,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Surface Atmosphere
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "পটভূমির আভা" else "Surface Atmosphere",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ColorTone.entries.forEach { tone ->
                            val label = when (tone) {
                                ColorTone.NEUTRAL -> if (isBn) "পিওর OLED" else "Pure OLED"
                                ColorTone.TINTED -> if (isBn) "হালকা আভা" else "Tinted"
                                ColorTone.VIVID -> if (isBn) "উজ্জ্বল আভা" else "Vivid"
                            }
                            BoooqdFilterChip(
                                selected = colorTone == tone,
                                onClick = { onSelectColorTone(tone) },
                                label = { Text(label) },
                                modifier = Modifier.testTag("theme_tone_${tone.name.lowercase()}"),
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Language quick switch (System / English primary / Bengali secondary)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) "ভাষা (ইংরেজি ডিফল্ট, বাংলা দ্বিতীয়)" else "Language",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BoooqdFilterChip(
                            selected = langSetting == AppLangSetting.SYSTEM,
                            onClick = { onSelectLangSetting(AppLangSetting.SYSTEM) },
                            label = { Text(if (isBn) "সিস্টেম" else "System") },
                            modifier = Modifier.testTag("theme_lang_system"),
                        )
                        BoooqdFilterChip(
                            selected = langSetting == AppLangSetting.EN,
                            onClick = { onSelectLangSetting(AppLangSetting.EN) },
                            label = { Text("English") },
                            modifier = Modifier.testTag("theme_lang_en"),
                        )
                        BoooqdFilterChip(
                            selected = langSetting == AppLangSetting.BN,
                            onClick = { onSelectLangSetting(AppLangSetting.BN) },
                            label = { Text("বাংলা") },
                            modifier = Modifier.testTag("theme_lang_bn"),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier.testTag("theme_dialog_done_button"),
                    ) {
                        Text(if (isBn) "সম্পন্ন" else "Done")
                    }
                }
            }
        }
    }
}

/**
 * Live Offline Status Banner shown when device connectivity drops, with quick jump to Offline Downloads.
 */
@Composable
fun OfflineStatusBanner(
    visible: Boolean,
    offlineBookCount: Int,
    lang: AppLang,
    useBnDigits: Boolean,
    onOpenOfflineDownloads: () -> Unit,
    showAction: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = BoooqdMotion.entranceTween(240)) +
            fadeIn(animationSpec = BoooqdMotion.entranceTween(220)),
        exit = shrinkVertically(animationSpec = BoooqdMotion.exitTween(200)) +
            fadeOut(animationSpec = BoooqdMotion.exitTween(180)),
        modifier = modifier,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.90f),
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
            tonalElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .testTag("offline_status_banner"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.WifiOff,
                            contentDescription = if (isBn) "অফলাইন মোড" else "Offline Mode",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = if (isBn) "অফলাইন মোড" else "Offline Mode",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (offlineBookCount > 0) {
                            if (isBn) {
                                "${Formatters.number(offlineBookCount, useBnDigits)}টি ডাউনলোড করা বই পড়ার জন্য প্রস্তুত"
                            } else {
                                "$offlineBookCount downloaded books ready to read"
                            }
                        } else {
                            if (isBn) "ইন্টারনেট সংযোগ নেই" else "No internet connection"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showAction) {
                    FilledTonalButton(
                        onClick = onOpenOfflineDownloads,
                        shape = CircleShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("offline_banner_downloads_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OfflinePin,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isBn) "অফলাইন বই" else "Offline",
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



