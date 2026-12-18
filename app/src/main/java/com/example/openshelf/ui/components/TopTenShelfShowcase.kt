package com.example.openshelf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdSharedKeys
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance

/**
 * Modern Architectural Top 10 Showcase:
 * - Podium (Ranks 1–3): Rank 1 elevated at center, Ranks 2 & 3 flanking and tilted outward/inward on both sides.
 * - Tilted Bookshelf (Ranks 4–10): Angled leaning books seated on a continuous 3D shelf ledge with numbered level plaques 4..10.
 */
@Composable
fun TopTenShelfShowcase(
    topTen: List<Book>,
    activeHeroBookId: String?,
    isBn: Boolean,
    useBnDigits: Boolean,
    onSelectBook: (Book) -> Unit,
    onExploreAllBooks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (topTen.isEmpty()) return

    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val rankOne = topTen.getOrNull(0)
    val rankTwo = topTen.getOrNull(1)
    val rankThree = topTen.getOrNull(2)
    val shelfBooks = topTen.drop(3).take(7)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clipToBounds()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Editorial Section Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = if (isBn) "শীর্ষ ১০ বই" else "Top 10 Books",
                    style = MaterialTheme.typography.titleLarge.copy(
                        letterSpacing = if (isBn) 0.sp else (-0.35).sp,
                    ),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = if (isBn) "জনপ্রিয় বই" else "Trending Now",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onExploreAllBooks)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("top10_view_all_button"),
            ) {
                Text(
                    text = if (isBn) "সব দেখুন" else "View All",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = primary,
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }

        // 1. Podium Stage: Top 1 Elevated Center + Top 2 (Left) & Top 3 (Right) Tilted/Angled
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .drawBehind {
                    val center = Offset(size.width * 0.5f, size.height * 0.38f)
                    val radius = (size.width * 0.42f).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFD4AF37).copy(alpha = if (glass.isDark) 0.14f else 0.10f),
                                primary.copy(alpha = if (glass.isDark) 0.06f else 0.04f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = radius,
                        ),
                        center = center,
                        radius = radius,
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            val stageWidth = maxWidth.coerceAtMost(540.dp)
            val centerCoverWidth = (stageWidth * 0.34f).coerceIn(106.dp, 148.dp)
            val sideCoverWidth = centerCoverWidth * 0.84f

            Row(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.Top,
            ) {
                // Left Flanking Slot: Rank 2 (tilted outward left)
                if (rankTwo != null) {
                    PodiumBookColumn(
                        book = rankTwo,
                        rank = 2,
                        coverWidth = sideCoverWidth,
                        topOffset = 24.dp,
                        tiltZ = -8.5f,
                        tiltY = 15f,
                        pivotX = 0.78f,
                        isElevatedCenter = false,
                        isHighlighted = rankTwo.id == activeHeroBookId,
                        useBnDigits = useBnDigits,
                        onClick = { onSelectBook(rankTwo) },
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(15f),
                    )
                } else if (rankThree != null) {
                    Spacer(Modifier.weight(1f))
                }

                // Center Elevated Slot: Rank 1
                if (rankOne != null) {
                    PodiumBookColumn(
                        book = rankOne,
                        rank = 1,
                        coverWidth = centerCoverWidth,
                        topOffset = 0.dp,
                        tiltZ = 0f,
                        tiltY = 0f,
                        pivotX = 0.5f,
                        isElevatedCenter = true,
                        isHighlighted = rankOne.id == activeHeroBookId,
                        useBnDigits = useBnDigits,
                        onClick = { onSelectBook(rankOne) },
                        modifier = Modifier
                            .weight(1.14f)
                            .zIndex(30f),
                    )
                }

                // Right Flanking Slot: Rank 3 (tilted outward right)
                if (rankThree != null) {
                    PodiumBookColumn(
                        book = rankThree,
                        rank = 3,
                        coverWidth = sideCoverWidth,
                        topOffset = 28.dp,
                        tiltZ = 8.5f,
                        tiltY = -15f,
                        pivotX = 0.22f,
                        isElevatedCenter = false,
                        isHighlighted = rankThree.id == activeHeroBookId,
                        useBnDigits = useBnDigits,
                        onClick = { onSelectBook(rankThree) },
                        modifier = Modifier
                            .weight(1f)
                            .zIndex(15f),
                    )
                } else if (rankTwo != null) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // 2. Ranks 4 to 10 Tilted Bookshelf Stage with Level Labels 4..10
        if (shelfBooks.isNotEmpty()) {
            val shelfPlankTopColor = lerp(
                MaterialTheme.colorScheme.surfaceVariant,
                primary,
                if (glass.isDark) 0.14f else 0.08f,
            )
            val shelfPlankBottomColor = lerp(
                MaterialTheme.colorScheme.surfaceVariant,
                Color.Black,
                if (glass.isDark) 0.45f else 0.08f,
            )
            val shelfEdgeHighlight = if (glass.isDark) {
                Color.White.copy(alpha = 0.22f)
            } else {
                Color.White.copy(alpha = 0.90f)
            }

            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.BAR,
                shadowElevation = if (glass.isDark) 0.dp else 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("top10_bookshelf_panel"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Subtle Shelf Header Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isBn) {
                                "শেল্ফ র‍্যাংক ${Formatters.digits("4", useBnDigits)}–${Formatters.digits("10", useBnDigits)}"
                            } else {
                                "Shelf Ranks 4–10"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = if (isBn) "বই বাছাই করুন" else "Swipe",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }

                    // Bookshelf Stage: Tilted Leaning Books + Continuous 3D Plank + Level Badges 4..10
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Continuous 3D Shelf Ledge running under all leaning books
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 132.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.5.dp)
                                    .background(shelfEdgeHighlight),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(22.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(shelfPlankTopColor, shelfPlankBottomColor),
                                        ),
                                    ),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = if (glass.isDark) 0.55f else 0.14f),
                                                Color.Transparent,
                                            ),
                                        ),
                                    ),
                            )
                        }

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(shelfBooks.size, key = { sIdx -> "shelf_${sIdx}_${shelfBooks[sIdx].id}" }) { sIdx ->
                                val book = shelfBooks[sIdx]
                                val rankNum = sIdx + 4
                                val isHighlighted = book.id == activeHeroBookId
                                val rankLabel = Formatters.digits(rankNum.toString(), useBnDigits)
                                val bookShape = RoundedCornerShape(
                                    topStart = 2.dp,
                                    bottomStart = 2.dp,
                                    topEnd = 8.dp,
                                    bottomEnd = 8.dp,
                                )
                                val shelfInteraction = remember { MutableInteractionSource() }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(106.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(
                                            interactionSource = shelfInteraction,
                                            indication = null,
                                        ) { onSelectBook(book) }
                                        .semantics {
                                            contentDescription = if (isBn) {
                                                "স্তর $rankLabel: ${book.title}"
                                            } else {
                                                "Rank $rankLabel: ${book.title}"
                                            }
                                        }
                                        .padding(bottom = 12.dp)
                                        .testTag("top10_shelf_$rankNum"),
                                ) {
                                    // Tilted/Leaning Book resting on the Shelf Edge
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(133.dp),
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        // Soft contact shadow directly on the shelf surface
                                        Box(
                                            modifier = Modifier
                                                .width(64.dp)
                                                .height(6.dp)
                                                .offset(x = (-3).dp, y = 1.dp)
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(
                                                            Color.Transparent,
                                                            Color.Black.copy(alpha = if (glass.isDark) 0.65f else 0.22f),
                                                            Color.Transparent,
                                                        ),
                                                    ),
                                                ),
                                        )

                                        Box(
                                            modifier = Modifier
                                                .padding(bottom = 2.dp)
                                                .width(74.dp)
                                                .graphicsLayer {
                                                    rotationZ = -9.5f
                                                    rotationY = 10f
                                                    cameraDistance = 12f * density
                                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                                }
                                                .shadow(
                                                    elevation = if (isHighlighted) 10.dp else 4.dp,
                                                    shape = bookShape,
                                                    clip = false,
                                                ),
                                        ) {
                                            BookCoverVisual(
                                                book = book,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .boooqdSharedElement(BoooqdSharedKeys.bookCover(book.id)),
                                                cornerRadius = 8.dp,
                                                rankBadge = null,
                                                useBnDigits = useBnDigits,
                                            )
                                        }
                                    }

                                    // Level Badge Plaque (4 to 10) aligned on the Shelf Ledge
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(22.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isHighlighted) primary else glass.orbBg,
                                            shadowElevation = 2.dp,
                                        ) {
                                            Text(
                                                text = rankLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = if (isHighlighted) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    primary
                                                },
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(9.dp))

                                    Text(
                                        text = book.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isHighlighted) primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    )
                                    Text(
                                        text = book.author.ifBlank { if (isBn) "অজানা লেখক" else "Unknown" },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp),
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
private fun PodiumBookColumn(
    book: Book,
    rank: Int,
    coverWidth: Dp,
    topOffset: Dp,
    tiltZ: Float,
    tiltY: Float,
    pivotX: Float,
    isElevatedCenter: Boolean,
    isHighlighted: Boolean,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val rankLabel = Formatters.digits(rank.toString(), useBnDigits)
    val bookCorner = if (isElevatedCenter) 12.dp else 10.dp
    val bookShape = RoundedCornerShape(
        topStart = 3.dp,
        bottomStart = 3.dp,
        topEnd = bookCorner,
        bottomEnd = bookCorner,
    )

    val podiumInteraction = remember { MutableInteractionSource() }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .boooqdPressScale(podiumInteraction)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = podiumInteraction,
                indication = null,
                onClick = onClick,
            )
            .padding(top = topOffset, start = 2.dp, end = 2.dp, bottom = 4.dp)
            .semantics {
                contentDescription = "#$rankLabel ${book.title}"
            }
            .testTag("top10_podium_$rank"),
    ) {
        if (isElevatedCenter) {
            val goldBg = if (glass.isDark) Color(0xFF2B220A) else Color(0xFFFBF3D5)
            val goldInk = if (glass.isDark) Color(0xFFF2CF66) else Color(0xFF7A5600)
            Surface(
                shape = CircleShape,
                color = goldBg,
                contentColor = goldInk,
                shadowElevation = if (glass.isDark) 0.dp else 2.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = 0.75.dp,
                    color = goldInk.copy(alpha = if (glass.isDark) 0.45f else 0.28f),
                ),
                modifier = Modifier.padding(bottom = 7.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                    )
                    RollingNumberText(
                        text = "#$rankLabel",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = goldInk,
                    )
                }
            }
        } else {
            val isSilver = rank == 2
            val medalBg = when {
                glass.isDark && isSilver -> Color(0xFF1F2329)
                glass.isDark -> Color(0xFF271B13)
                isSilver -> Color(0xFFF0F2F5)
                else -> Color(0xFFF7ECE3)
            }
            val medalInk = when {
                glass.isDark && isSilver -> Color(0xFFD0D7DE)
                glass.isDark -> Color(0xFFE1A57A)
                isSilver -> Color(0xFF4B5563)
                else -> Color(0xFF8C4F24)
            }
            Surface(
                shape = CircleShape,
                color = medalBg,
                border = androidx.compose.foundation.BorderStroke(
                    width = 0.75.dp,
                    color = medalInk.copy(alpha = 0.24f),
                ),
                modifier = Modifier.padding(bottom = 7.dp),
            ) {
                RollingNumberText(
                    text = "#$rankLabel",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = medalInk,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.5.dp),
                )
            }
        }

        Box(
            modifier = Modifier
                .width(coverWidth)
                .boooqd3DTilt(maxAngleDeg = 7f)
                .graphicsLayer {
                    rotationZ = tiltZ
                    rotationY = tiltY
                    cameraDistance = 14f * density
                    transformOrigin = TransformOrigin(pivotX, 0.88f)
                }
                .shadow(
                    elevation = if (isElevatedCenter) 16.dp else 8.dp,
                    shape = bookShape,
                    clip = false,
                ),
        ) {
            BookCoverVisual(
                book = book,
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdSharedElement(BoooqdSharedKeys.bookCover(book.id)),
                cornerRadius = bookCorner,
                rankBadge = rank,
                useBnDigits = useBnDigits,
            )
        }

        Spacer(Modifier.height(if (isElevatedCenter) 12.dp else 14.dp))

        Text(
            text = book.title,
            style = if (isElevatedCenter) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (isHighlighted || isElevatedCenter) primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        Text(
            text = book.author,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
    }
}
