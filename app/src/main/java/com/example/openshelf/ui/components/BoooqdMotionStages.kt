package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.SubcomposeAsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1. Signature Animated 3D Book-Opening Loader (`BookOpeningLoader.tsx`).
 * Features open hardcover cradle, spine, fluttering translucent paper pages,
 * and a crimson-gold swinging bookmark ribbon.
 */
@Composable
fun BookOpeningLoader(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 68.dp,
) {
    val inf = rememberInfiniteTransition(label = "book_open_loader")
    val pagePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "page_flip",
    )
    val ribbonSway by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ribbon_sway",
    )

    val brand = MaterialTheme.colorScheme.primary
    val paper = MaterialTheme.colorScheme.surface
    val inkLine = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)

    Canvas(modifier = modifier.size(sizeDp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val topY = h * 0.22f
        val botY = h * 0.80f
        val pageH = botY - topY

        // Soft floating desk shadow
        drawOval(
            color = Color.Black.copy(alpha = 0.14f),
            topLeft = Offset(w * 0.12f, h * 0.83f),
            size = Size(w * 0.76f, h * 0.08f),
        )

        // Hardcover left & right wings
        drawRoundRect(
            color = brand,
            topLeft = Offset(w * 0.08f, topY - 3f),
            size = Size(w * 0.42f, pageH + 6f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        drawRoundRect(
            color = brand,
            topLeft = Offset(cx, topY - 3f),
            size = Size(w * 0.42f, pageH + 6f),
            cornerRadius = CornerRadius(6f, 6f),
        )

        // Static cream paper base pages
        drawRoundRect(
            color = paper,
            topLeft = Offset(w * 0.12f, topY),
            size = Size(w * 0.37f, pageH),
            cornerRadius = CornerRadius(3f, 3f),
        )
        drawRoundRect(
            color = paper,
            topLeft = Offset(cx + 1f, topY),
            size = Size(w * 0.37f, pageH),
            cornerRadius = CornerRadius(3f, 3f),
        )

        // Turning page sweeping right -> left in perspective
        val angle = pagePhase * PI.toFloat()
        val pageEdgeX = cx + cos(angle) * (w * 0.36f)
        val archLift = sin(angle) * (h * 0.14f)
        val flipPath = Path().apply {
            moveTo(cx, topY)
            lineTo(pageEdgeX, topY - archLift)
            lineTo(pageEdgeX, botY - archLift)
            lineTo(cx, botY)
            close()
        }
        drawPath(flipPath, color = paper.copy(alpha = 0.94f))
        drawPath(flipPath, color = inkLine, style = Stroke(width = 1.4f))

        // Printed ink lines on left & right pages
        for (i in 1..4) {
            val ly = topY + pageH * (i / 5.5f)
            drawLine(inkLine, Offset(w * 0.16f, ly), Offset(w * 0.43f, ly), strokeWidth = 1.6f)
            drawLine(inkLine, Offset(cx + w * 0.05f, ly), Offset(w * 0.84f, ly), strokeWidth = 1.6f)
        }

        // Center spine crease
        drawLine(
            color = brand.copy(alpha = 0.45f),
            start = Offset(cx, topY - 3f),
            end = Offset(cx, botY + 3f),
            strokeWidth = 3f,
        )

        // Swinging crimson bookmark ribbon
        rotate(degrees = ribbonSway, pivot = Offset(cx + 2f, botY)) {
            val ribbon = Path().apply {
                moveTo(cx + 1f, botY - 4f)
                lineTo(cx + 8f, botY - 4f)
                lineTo(cx + 8f, h * 0.94f)
                lineTo(cx + 4.5f, h * 0.89f)
                lineTo(cx + 1f, h * 0.94f)
                close()
            }
            drawPath(ribbon, color = Color(0xFFB42318))
        }
    }
}

/**
 * 2. Live Book Read Opening Stage (`BookReadOpeningStage.tsx`).
 * Appears smoothly when preparing/streaming a PDF for online/offline reading.
 */
@Composable
fun BookReadOpeningStageOverlay(
    book: Book,
    progress: Float,
    lang: AppLang,
    useBnDigits: Boolean,
    onDismiss: (() -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    val brand = MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 16.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(120.dp),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 4.dp.toPx()
                        drawArc(
                            color = brand.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke),
                        )
                        drawArc(
                            color = brand,
                            startAngle = -90f,
                            sweepAngle = (progress.coerceIn(0.08f, 1f)) * 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    BookOpeningLoader(sizeDp = 76.dp)
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = if (isBn) "বইটি খোলা হচ্ছে..." else "Opening Manuscript...",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    )
                }

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                LinearProgressIndicator(
                    progress = { progress.coerceIn(0.05f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                )

                Text(
                    text = "${Formatters.digits("$pct%", useBnDigits)}" +
                        if (book.sizeBytes > 0L) " • ${Formatters.fileSize(book.sizeBytes, useBnDigits)}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (onDismiss != null) {
                    TextButton(onClick = onDismiss) {
                        Text(if (isBn) "পেছনে যান" else "Hide")
                    }
                }
            }
        }
    }
}

/**
 * 3. Signature Inline Download Card (`BookDownloadSignature.tsx`).
 * Displays a fountain pen nib gliding over archival ink paper + progress seal.
 */
@Composable
fun BookDownloadSignatureCard(
    bookTitle: String,
    progress: Float,
    totalBytes: Long,
    lang: AppLang,
    useBnDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val inf = rememberInfiniteTransition(label = "pen_sign")
    val penSweep by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pen_x",
    )
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    val isComplete = progress >= 0.99f
    val brand = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Inkwell + calligraphic nib Canvas
                Canvas(modifier = Modifier.size(46.dp)) {
                    val w = size.width
                    val h = size.height
                    // Inkwell bottle
                    drawRoundRect(
                        color = brand.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.08f, h * 0.56f),
                        size = Size(w * 0.28f, h * 0.34f),
                        cornerRadius = CornerRadius(4f, 4f),
                    )
                    // Signature wave path
                    val wave = Path().apply {
                        val startX = w * 0.40f
                        val baseY = h * 0.78f
                        moveTo(startX, baseY)
                        val endX = startX + (w * 0.54f) * (if (isComplete) 1f else penSweep)
                        var x = startX
                        while (x <= endX) {
                            val dy = sin(((x - startX) / 8f).toDouble()).toFloat() * 3.5f
                            lineTo(x, baseY + dy)
                            x += 4f
                        }
                    }
                    drawPath(wave, color = brand, style = Stroke(width = 2.2f, cap = StrokeCap.Round))

                    // Animated dip pen nib
                    if (!isComplete) {
                        val nibX = w * 0.42f + (w * 0.50f) * penSweep
                        val nibY = h * 0.75f + sin((penSweep * 10f).toDouble()).toFloat() * 2.5f
                        drawLine(
                            color = accent,
                            start = Offset(nibX, nibY),
                            end = Offset(nibX + w * 0.22f, nibY - h * 0.45f),
                            strokeWidth = 3f,
                            cap = StrokeCap.Round,
                        )
                        drawCircle(color = brand, radius = 2.5f, center = Offset(nibX, nibY))
                    } else {
                        drawCircle(color = brand, radius = 10f, center = Offset(w * 0.74f, h * 0.42f))
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isComplete) {
                            if (isBn) "অফলাইন সংরক্ষণ সম্পন্ন" else "Signed & Saved Offline"
                        } else {
                            if (isBn) "ডিজিটাল কপি প্রস্তুত হচ্ছে..." else "Signing & Downloading PDF..."
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = bookTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Text(
                    text = Formatters.digits("$pct%", useBnDigits),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0.04f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(CircleShape),
            )

            if (totalBytes > 0L) {
                Text(
                    text = if (isBn) {
                        "মোট আকার: ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    } else {
                        "Archive size: ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 4. Signature Upload Manuscript Desk (`BookUploadManuscript.tsx`).
 * Displays calligraphy nib & archival parchment feedback while hashing/uploading.
 */
@Composable
fun BookUploadManuscriptCard(
    title: String,
    author: String,
    progress: Float,
    bytesTotal: Long,
    pageCount: Int,
    lang: AppLang,
    useBnDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val inf = rememberInfiniteTransition(label = "manuscript_quill")
    val quillBob by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "quill_bob",
    )
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    val brand = MaterialTheme.colorScheme.primary

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Canvas(modifier = Modifier.size(52.dp)) {
                    val w = size.width
                    val h = size.height
                    // Archival parchment card
                    drawRoundRect(
                        color = brand.copy(alpha = 0.12f),
                        topLeft = Offset(w * 0.08f, h * 0.12f),
                        size = Size(w * 0.62f, h * 0.78f),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                    for (r in 1..4) {
                        val y = h * (0.24f + r * 0.13f)
                        drawLine(
                            color = brand.copy(alpha = 0.4f),
                            start = Offset(w * 0.16f, y),
                            end = Offset(w * 0.60f, y),
                            strokeWidth = 2f,
                        )
                    }
                    // Animated calligraphy quill
                    val qx = w * 0.56f + quillBob * 4f
                    val qy = h * 0.68f - quillBob * 3f
                    drawLine(
                        color = brand,
                        start = Offset(qx, qy),
                        end = Offset(w * 0.90f, h * 0.16f),
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "পাণ্ডুলিপি আর্কাইভে জমা হচ্ছে..." else "Inscribing Manuscript to Archive...",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = title.ifBlank { if (isBn) "শিরোনামহীন পাণ্ডুলিপি" else "Untitled Book" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (author.isNotBlank()) {
                        Text(
                            text = author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0.05f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = listOfNotNull(
                        if (pageCount > 0) "${Formatters.number(pageCount, useBnDigits)} ${if (isBn) "পৃষ্ঠা" else "pages"}" else null,
                        if (bytesTotal > 0L) Formatters.fileSize(bytesTotal, useBnDigits) else null,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = Formatters.digits("$pct%", useBnDigits),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// =====================================================================
// 5. CreatorHeroCard + HexBadgeMedallion (`CreatorHeroCard.tsx`)
// =====================================================================

enum class CreatorBadgeTone { INDIGO, AMBER, EMERALD, CRIMSON, TEAL, SLATE }

data class CreatorStatSpec(
    val label: String,
    val value: String,
)

data class CreatorBadgeSpec(
    val id: String,
    val title: String,
    val description: String,
    val tone: CreatorBadgeTone,
    val unlocked: Boolean,
    val icon: ImageVector = Icons.Rounded.WorkspacePremium,
)

data class CreatorTabSpec(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
)

data class CreatorMenuSpec(
    val label: String,
    val onClick: () -> Unit,
    val isDanger: Boolean = false,
)

@Composable
fun HexBadgeMedallion(
    badge: CreatorBadgeSpec,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    val activeToneColor = when (if (badge.unlocked) badge.tone else CreatorBadgeTone.SLATE) {
        CreatorBadgeTone.INDIGO -> Color(0xFF818CF8)
        CreatorBadgeTone.AMBER -> Color(0xFFFCD34D)
        CreatorBadgeTone.EMERALD -> Color(0xFF6EE7B7)
        CreatorBadgeTone.CRIMSON -> Color(0xFFFDA4AF)
        CreatorBadgeTone.TEAL -> Color(0xFF5EEAD4)
        CreatorBadgeTone.SLATE -> Color(0xFFA1A1AA)
    }
    val hexFill = MaterialTheme.colorScheme.surfaceVariant
    val alphaMod = if (badge.unlocked) 1f else 0.42f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = sizeDp, height = sizeDp * 1.09f)
            .alpha(alphaMod)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            fun hexPath(insetRatio: Float): Path {
                val padX = w * insetRatio
                val padY = h * insetRatio
                val l = padX
                val r = w - padX
                val t = padY
                val b = h - padY
                val midX = w / 2f
                val upperY = t + (b - t) * 0.25f
                val lowerY = t + (b - t) * 0.75f
                return Path().apply {
                    moveTo(midX, t)
                    lineTo(r, upperY)
                    lineTo(r, lowerY)
                    lineTo(midX, b)
                    lineTo(l, lowerY)
                    lineTo(l, upperY)
                    close()
                }
            }
            val outer = hexPath(0.05f)
            val inner = hexPath(0.14f)
            drawPath(outer, color = hexFill)
            drawPath(
                outer,
                brush = Brush.linearGradient(
                    listOf(activeToneColor, activeToneColor.copy(alpha = 0.35f)),
                ),
                style = Stroke(width = 2.4.dp.toPx(), join = StrokeJoin.Round),
            )
            drawPath(
                inner,
                color = activeToneColor.copy(alpha = 0.35f),
                style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round),
            )
        }
        Icon(
            imageVector = badge.icon,
            contentDescription = badge.title,
            tint = activeToneColor,
            modifier = Modifier.size(sizeDp * 0.38f),
        )
    }
}

@Composable
fun CreatorHeroCard(
    displayName: String,
    avatarFallbackLetter: String,
    stats: List<CreatorStatSpec>,
    modifier: Modifier = Modifier,
    tabs: List<CreatorTabSpec> = emptyList(),
    activeTabId: String = "",
    onSelectTab: ((String) -> Unit)? = null,
    avatarUrl: String? = null,
    backdropCoverUrls: List<String?> = emptyList(),
    subtitle: String? = null,
    handleText: String? = null,
    bio: String? = null,
    verified: Boolean = false,
    onEditAvatar: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    menuOptions: List<CreatorMenuSpec> = emptyList(),
    primaryActionLabel: String? = null,
    primaryActionIcon: ImageVector? = null,
    onPrimaryAction: (() -> Unit)? = null,
    sideActionIcon: ImageVector? = null,
    sideActionBadgeCount: Int = 0,
    onSideAction: (() -> Unit)? = null,
    secondaryLeftLabel: String? = null,
    secondaryLeftIcon: ImageVector? = null,
    onSecondaryLeftAction: (() -> Unit)? = null,
    secondaryRightLabel: String? = null,
    secondaryRightIcon: ImageVector? = null,
    onSecondaryRightAction: (() -> Unit)? = null,
    badges: List<CreatorBadgeSpec> = emptyList(),
    badgesTitle: String = "Badges",
    showAllBadgesLabel: ((Int) -> String)? = null,
    hideBadgesLabel: String = "Show less",
    compact: Boolean = false,
    footerSlot: (@Composable () -> Unit)? = null,
) {
    val glass = LocalBoooqdGlass.current
    var menuExpanded by remember { mutableStateOf(false) }
    var badgesExpanded by remember { mutableStateOf(false) }
    var inspectedBadge by remember { mutableStateOf<CreatorBadgeSpec?>(null) }

    val validCovers = remember(backdropCoverUrls) {
        backdropCoverUrls.filterNotNull().filter { it.isNotBlank() }.take(4)
    }
    val unlockedCount = remember(badges) { badges.count { it.unlocked } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Optional Top Horizontal Frosted Dock Tab Strip
        if (tabs.isNotEmpty() && onSelectTab != null) {
            Surface(
                shape = CircleShape,
                color = glass.barBg,
                border = BorderStroke(1.dp, glass.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val active = tab.id == activeTabId
                        Surface(
                            onClick = { onSelectTab(tab.id) },
                            shape = CircleShape,
                            color = if (active) glass.lensBg else Color.Transparent,
                            border = if (active) BorderStroke(1.dp, glass.lensBorder) else null,
                            modifier = Modifier.testTag("creator_tab_${tab.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tab.icon?.let { ic ->
                                    Icon(
                                        imageVector = ic,
                                        contentDescription = null,
                                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                if ((tab.count ?: 0) > 0) {
                                    Text(
                                        text = tab.count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Vector Creator Showcase Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(),
        ) {
            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CreatorAvatarCircle(
                        avatarUrl = avatarUrl,
                        fallbackLetter = avatarFallbackLetter,
                        sizeDp = 44.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (verified) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = "Verified",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        if (!handleText.isNullOrBlank()) {
                            Text(
                                text = handleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (onShare != null) {
                        Surface(
                            onClick = onShare,
                            shape = CircleShape,
                            color = glass.orbBg,
                            border = BorderStroke(1.dp, glass.border),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Banner + Floating Top-Right Actions + Overlapping Circular Avatar
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                    )
                                ),
                        ) {
                            if (validCovers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(0.32f)
                                        .blur(4.dp),
                                ) {
                                    validCovers.forEach { cover ->
                                        SubcomposeAsyncImage(
                                            model = cover,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize(),
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                                            )
                                        )
                                    ),
                            )

                            // Top-right Share & Overflow menu orbs
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (onShare != null) {
                                    Surface(
                                        onClick = onShare,
                                        shape = CircleShape,
                                        color = glass.orbBg,
                                        border = BorderStroke(1.dp, glass.border),
                                        modifier = Modifier.size(36.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                if (menuOptions.isNotEmpty()) {
                                    Box {
                                        Surface(
                                            onClick = { menuExpanded = true },
                                            shape = CircleShape,
                                            color = glass.orbBg,
                                            border = BorderStroke(1.dp, glass.border),
                                            modifier = Modifier.size(36.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Rounded.MoreVert, contentDescription = "Options", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                        ) {
                                            menuOptions.forEach { opt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = opt.label,
                                                            color = if (opt.isDanger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        opt.onClick()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Overlapping Circular Avatar on Left
                        Box(
                            modifier = Modifier
                                .padding(start = 18.dp, top = 56.dp)
                                .align(Alignment.TopStart),
                        ) {
                            CreatorAvatarCircle(
                                avatarUrl = avatarUrl,
                                fallbackLetter = avatarFallbackLetter,
                                sizeDp = 80.dp,
                                borderColor = MaterialTheme.colorScheme.surface,
                            )
                            if (onEditAvatar != null) {
                                Surface(
                                    onClick = onEditAvatar,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(26.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.CameraAlt, contentDescription = "Edit photo", modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Identity Info + Actions + Stats + Badges
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (verified) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Verified",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            if (!handleText.isNullOrBlank() || !subtitle.isNullOrBlank()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!handleText.isNullOrBlank()) {
                                        Text(
                                            text = handleText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            if (!bio.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Primary CTA + Bell/Side Orb
                        if (primaryActionLabel != null && onPrimaryAction != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = onPrimaryAction,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("creator_primary_action"),
                                ) {
                                    if (primaryActionIcon != null) {
                                        Icon(primaryActionIcon, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(7.dp))
                                    }
                                    Text(primaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (sideActionIcon != null && onSideAction != null) {
                                    Surface(
                                        onClick = onSideAction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .size(46.dp)
                                            .testTag("creator_side_action"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = sideActionIcon,
                                                contentDescription = "Notifications",
                                                modifier = Modifier.size(20.dp),
                                            )
                                            if (sideActionBadgeCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(9.dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2-Column Tinted Secondary Actions
                        if (secondaryLeftLabel != null || secondaryRightLabel != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (secondaryLeftLabel != null && onSecondaryLeftAction != null) {
                                    Surface(
                                        onClick = onSecondaryLeftAction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (secondaryLeftIcon != null) {
                                                Icon(
                                                    secondaryLeftIcon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = secondaryLeftLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (secondaryRightLabel != null && onSecondaryRightAction != null) {
                                    Surface(
                                        onClick = onSecondaryRightAction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (secondaryRightIcon != null) {
                                                Icon(
                                                    secondaryRightIcon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = secondaryRightLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Column Metrics Strip
                        if (stats.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    stats.take(4).forEach { st ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Text(
                                                text = st.value,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = st.label,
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

                        // Hexagonal Achievement Badges Shelf
                        if (badges.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "$badgesTitle ($unlockedCount/${badges.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    TextButton(
                                        onClick = { badgesExpanded = !badgesExpanded },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (badgesExpanded) {
                                                hideBadgesLabel
                                            } else {
                                                showAllBadgesLabel?.invoke(badges.size) ?: "All"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        Icon(
                                            imageVector = if (badgesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                if (!badgesExpanded) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        badges.forEach { b ->
                                            HexBadgeMedallion(
                                                badge = b,
                                                onClick = {
                                                    inspectedBadge = if (inspectedBadge?.id == b.id) null else b
                                                },
                                            )
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        badges.forEach { b ->
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    HexBadgeMedallion(badge = b, sizeDp = 36.dp)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = b.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                        Text(
                                                            text = b.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(visible = !badgesExpanded && inspectedBadge != null) {
                                    inspectedBadge?.let { b ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(b.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(b.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Icon(
                                                    Icons.Rounded.Close,
                                                    contentDescription = "Close",
                                                    modifier = Modifier
                                                        .size(18.dp)
                                                        .clickable { inspectedBadge = null },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (footerSlot != null) {
                            footerSlot()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorAvatarCircle(
    avatarUrl: String?,
    fallbackLetter: String,
    sizeDp: Dp,
    borderColor: Color = MaterialTheme.colorScheme.surface,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = Modifier.size(sizeDp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!avatarUrl.isNullOrBlank()) {
                SubcomposeAsyncImage(
                    model = avatarUrl,
                    contentDescription = fallbackLetter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        Text(
                            text = fallbackLetter,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    },
                )
            } else {
                Text(
                    text = fallbackLetter,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}
