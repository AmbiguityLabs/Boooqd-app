package com.example.openshelf.ui.components

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class UploadChoreographyPhase {
    IDLE,
    UPLOADING,
    ASCENDING,
    RESTORING_UI,
}

/**
 * Persistent top loading bar maintained throughout the entire upload lifecycle:
 * from initial form vanish, through cloud-heart levitation, ascent on completion,
 * and UI restoration.
 */
@Composable
fun PinnedUploadLoadingBar(
    progress: Float,
    phase: UploadChoreographyPhase,
    title: String,
    bytesTotal: Long,
    lang: AppLang,
    useBnDigits: Boolean,
    onCancelUpload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val targetFraction = when (phase) {
        UploadChoreographyPhase.ASCENDING,
        UploadChoreographyPhase.RESTORING_UI,
        -> 1f
        else -> progress.coerceIn(0.04f, 0.99f)
    }
    val smoothFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "pinned_upload_bar_progress",
    )
    val pct = (smoothFraction * 100f).roundToInt().coerceIn(0, 100)

    val statusText = when (phase) {
        UploadChoreographyPhase.ASCENDING ->
            if (isBn) "মেঘের সাথে বইটি লাইব্রেরিতে উঠছে..." else "Lifting your book to the library..."
        UploadChoreographyPhase.RESTORING_UI ->
            if (isBn) "সম্পন্ন হয়েছে!" else "Upload complete!"
        else -> when {
            smoothFraction < 0.24f -> if (isBn) "প্রস্তুত ও যাচাই হচ্ছে..." else "Preparing manuscript..."
            smoothFraction < 0.86f -> if (isBn) "নিরাপদভাবে আপলোড হচ্ছে..." else "Uploading safely..."
            else -> if (isBn) "সংরক্ষণ সম্পন্ন হচ্ছে..." else "Finalizing book..."
        }
    }

    BoooqdGlassSurface(
        shape = RoundedCornerShape(20.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.26f),
        borderWidth = 0.9.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("upload_loading_bar_container"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (phase == UploadChoreographyPhase.ASCENDING || phase == UploadChoreographyPhase.RESTORING_UI) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title.ifBlank { if (isBn) "নতুন বই" else "Uploading Book" },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(statusText)
                            if (bytesTotal > 0L) {
                                append(" • ")
                                append(Formatters.fileSize(bytesTotal, useBnDigits))
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = Formatters.digits("$pct%", useBnDigits),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (phase == UploadChoreographyPhase.UPLOADING) {
                    IconButton(
                        onClick = onCancelUpload,
                        modifier = Modifier.testTag("upload_cancel_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = if (isBn) "আপলোড বাতিল করুন" else "Cancel upload",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            M3ExpressiveLinearProgress(
                progress = { smoothFraction },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/**
 * Full-canvas choreographed cloud-heart upload scene:
 * 1. Top white cloud drops from the top while left & right white clouds glide in to join into a heart of 3 clouds.
 * 2. Beneath them, with NO visible connectors, the white-cover book levitates and trails the cloud heart's gentle float.
 * 3. On completion (ASCENDING phase), the cloud heart rises upward and pulls the white book up out of frame with it.
 */
@Composable
fun CloudHeartBookUploadStage(
    phase: UploadChoreographyPhase,
    progress: Float,
    bookTitle: String,
    bookAuthor: String,
    coverBitmap: Bitmap?,
    coverUri: Uri?,
    lang: AppLang,
    onAscendFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val policy = LocalBoooqdMotionPolicy.current
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary

    // 1. Entry convergence: 0f = separated (top/left/right off-center), 1f = joined heart of 3 clouds
    val joinProgress = remember { Animatable(0f) }
    // 2. Book emergence & invisible pull readiness
    val bookAppear = remember { Animatable(0f) }
    // 3. Exit ascent: 0f = hovering in stage, 1f = clouds & book have risen out the top
    val ascendProgress = remember { Animatable(0f) }

    LaunchedEffect(phase) {
        when (phase) {
            UploadChoreographyPhase.UPLOADING -> {
                ascendProgress.snapTo(0f)
                if (policy.allowDecorativeEffects) {
                    launch {
                        joinProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessLow,
                            ),
                        )
                    }
                    launch {
                        bookAppear.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        )
                    }
                } else {
                    joinProgress.snapTo(1f)
                    bookAppear.snapTo(1f)
                }
            }
            UploadChoreographyPhase.ASCENDING -> {
                joinProgress.snapTo(1f)
                bookAppear.snapTo(1f)
                val dur = if (policy.allowDecorativeEffects) 760 else 180
                ascendProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = dur,
                        easing = CubicBezierEasing(0.32f, 0f, 0.22f, 1f),
                    ),
                )
                onAscendFinished()
            }
            UploadChoreographyPhase.IDLE,
            UploadChoreographyPhase.RESTORING_UI,
            -> Unit
        }
    }

    // Continuous serene floating & cloud breathing while hovering
    val floatTransition = rememberInfiniteTransition(label = "cloud_heart_float")
    val phaseRad by floatTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "levitation_phase",
    )
    val breathScale by floatTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.018f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cloud_breath",
    )

    val cloudBobDp = if (policy.allowDecorativeEffects) sin(phaseRad) * 7f else 0f
    // Book lags behind the cloud by 0.55 rad so it visibly feels invisibly pulled & held by the cloud
    val bookBobDp = if (policy.allowDecorativeEffects) sin(phaseRad - 0.55f) * 8.5f else 0f
    val bookSwayX = if (policy.allowDecorativeEffects) cos(phaseRad * 0.5f) * 2.5f else 0f
    val bookTiltDeg = if (policy.allowDecorativeEffects) sin(phaseRad - 0.35f) * 1.4f else 0f

    val smoothedUpload by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "book_invisible_pull_lift",
    )
    val invisiblePullDp = smoothedUpload * 14f

    val ascVal = ascendProgress.value
    val cloudAscendDp = -(ascVal * 430f)
    // Book rises right alongside the cloud heart, trailing just 10dp behind the pull before closing the gap
    val bookAscendDp = -(ascVal * 455f)
    val stageAlpha = (1f - (ascVal - 0.45f).coerceAtLeast(0f) / 0.55f).coerceIn(0f, 1f)

    // White high-key color matrix to transform the cover photo into a luminous white presentation
    val whiteWashFilter = remember {
        ColorFilter.colorMatrix(
            ColorMatrix().apply {
                setToSaturation(0.18f)
            },
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .alpha(stageAlpha)
            .testTag("upload_cloud_heart_stage"),
        contentAlignment = Alignment.Center,
    ) {
        val stageW = constraints.maxWidth.toFloat()
        val stageH = constraints.maxHeight.toFloat()
        val unitPx = minOf(stageW, stageH).coerceAtLeast(240f) * 0.22f

        // Subtle atmospheric mist halo behind the white clouds so white silhouettes pop on light & dark themes
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.08f * stageAlpha),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.16f * stageAlpha),
                            Color.Transparent,
                        ),
                        center = Offset(stageW * 0.5f, stageH * 0.40f),
                        radius = (unitPx * 3.1f).coerceAtLeast(160f),
                    ),
                ),
        )

        // Heart of Three White Clouds (Top + Left + Right converging seamlessly)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val ascPx = with(density) { cloudAscendDp.dp.toPx() }
                    val bobPx = with(density) { cloudBobDp.dp.toPx() }
                    translationY = ascPx + bobPx
                },
        ) {
            val j = joinProgress.value.coerceIn(0f, 1f)
            val cx = size.width * 0.5f
            val cy = size.height * 0.30f
            val u = (minOf(size.width, size.height) * 0.19f).coerceIn(58.dp.toPx(), 96.dp.toPx()) *
                (if (policy.allowDecorativeEffects) breathScale else 1f)

            // 1) Top cloud arrives from top -> glides into lower central heart cradle
            val topT = (j / 0.72f).coerceIn(0f, 1f)
            val topEased = FastOutSlowInEasing.transform(topT)
            val topPos = Offset(
                x = cx,
                y = lerpFloat(cy - size.height * 0.42f, cy + u * 0.24f, topEased),
            )

            // 2) Left cloud arrives from left -> becomes upper-left lobe of the heart
            val sideT = ((j - 0.08f) / 0.88f).coerceIn(0f, 1f)
            val sideEased = FastOutSlowInEasing.transform(sideT)
            val leftPos = Offset(
                x = lerpFloat(-u * 1.4f, cx - u * 0.56f, sideEased),
                y = lerpFloat(cy - u * 0.65f, cy - u * 0.34f, sideEased),
            )

            // 3) Right cloud arrives from right -> becomes upper-right lobe of the heart
            val rightPos = Offset(
                x = lerpFloat(size.width + u * 1.4f, cx + u * 0.56f, sideEased),
                y = lerpFloat(cy - u * 0.65f, cy - u * 0.34f, sideEased),
            )

            val topCloudPath = buildCenterHeartBaseCloudPath(topPos, u)
            val leftCloudPath = buildSideHeartLobeCloudPath(leftPos, u, isLeft = true)
            val rightCloudPath = buildSideHeartLobeCloudPath(rightPos, u, isLeft = false)

            // Soft multi-pass ambient sky shadow beneath the 3 white clouds (zero harsh strokes)
            val shadowColor = Color(0xFF7B8FA8)
            val shadowOffsets = listOf(
                Triple(Offset(0f, 12.dp.toPx()), 0.06f, 1.04f),
                Triple(Offset(0f, 7.dp.toPx()), 0.09f, 1.02f),
                Triple(Offset(0f, 3.dp.toPx()), 0.11f, 1.005f),
            )
            for ((off, alpha, _) in shadowOffsets) {
                drawPath(
                    path = topCloudPath.translated(off),
                    color = shadowColor.copy(alpha = alpha * topEased),
                )
                drawPath(
                    path = leftCloudPath.translated(off),
                    color = shadowColor.copy(alpha = alpha * sideEased),
                )
                drawPath(
                    path = rightCloudPath.translated(off),
                    color = shadowColor.copy(alpha = alpha * sideEased),
                )
            }

            // Soft pearl-white gradient fill for each cloud so they merge into a glowing white heart
            val cloudBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFAFCFF),
                    Color(0xFFF0F4FA),
                ),
                startY = cy - u * 1.25f,
                endY = cy + u * 1.25f,
            )

            drawPath(path = topCloudPath, brush = cloudBrush, alpha = topEased)
            drawPath(path = leftCloudPath, brush = cloudBrush, alpha = sideEased)
            drawPath(path = rightCloudPath, brush = cloudBrush, alpha = sideEased)

            // Delicate top-lobe pearlescent highlight puffs so the 3-cloud craftsmanship reads softly
            if (sideEased > 0.2f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f * sideEased),
                    radius = u * 0.34f,
                    center = Offset(leftPos.x - u * 0.10f, leftPos.y - u * 0.18f),
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f * sideEased),
                    radius = u * 0.34f,
                    center = Offset(rightPos.x + u * 0.10f, rightPos.y - u * 0.18f),
                )
            }
            if (topEased > 0.2f) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.65f * topEased),
                    radius = u * 0.28f,
                    center = Offset(topPos.x, topPos.y - u * 0.08f),
                )
            }
        }

        // White-Covered Book levitating invisibly underneath the cloud heart (ZERO connectors!)
        val bookVisibleAlpha = bookAppear.value.coerceIn(0f, 1f)
        val uPx = with(density) {
            (minOf(stageW, stageH) * 0.19f).coerceIn(58.dp.toPx(), 96.dp.toPx())
        }
        val baseBookOffsetFromCenterPx = (stageH * 0.30f + uPx * 1.25f + with(density) { 104.dp.toPx() }) - (stageH * 0.5f)
        val bookOffsetPxY = (
            baseBookOffsetFromCenterPx + with(density) { (bookBobDp - invisiblePullDp + bookAscendDp).dp.toPx() }
            ).roundToInt()
        val bookOffsetPxX = with(density) { bookSwayX.dp.toPx().roundToInt() }

        Box(
            modifier = Modifier
                .offset { IntOffset(bookOffsetPxX, bookOffsetPxY) }
                .graphicsLayer {
                    rotationZ = bookTiltDeg
                    alpha = bookVisibleAlpha
                    val s = 0.88f + 0.12f * bookVisibleAlpha
                    scaleX = s
                    scaleY = s
                }
                .testTag("upload_floating_white_book"),
            contentAlignment = Alignment.Center,
        ) {
            WhiteUploadingBookCover(
                title = bookTitle,
                author = bookAuthor,
                coverBitmap = coverBitmap,
                coverUri = coverUri,
                whiteWashFilter = whiteWashFilter,
                isBn = isBn,
            )
        }
    }
}

@Composable
private fun WhiteUploadingBookCover(
    title: String,
    author: String,
    coverBitmap: Bitmap?,
    coverUri: Uri?,
    whiteWashFilter: ColorFilter,
    isBn: Boolean,
) {
    val bookShape = RoundedCornerShape(
        topStart = 3.dp,
        bottomStart = 3.dp,
        topEnd = 14.dp,
        bottomEnd = 14.dp,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(106.dp)
                .aspectRatio(2f / 3f)
                .shadow(
                    elevation = 16.dp,
                    shape = bookShape,
                    ambientColor = Color(0xFF7B8FA8),
                    spotColor = Color(0xFF7B8FA8),
                )
                .clip(bookShape)
                .background(Color.White)
                .border(1.dp, Color(0xFFE6ECF5), bookShape),
        ) {
            // Cover photo turned white while uploading
            when {
                coverUri != null -> {
                    AsyncImage(
                        model = coverUri,
                        contentDescription = title.ifBlank { if (isBn) "বইয়ের কভার" else "Book cover" },
                        contentScale = ContentScale.Crop,
                        colorFilter = whiteWashFilter,
                        alpha = 0.42f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                coverBitmap != null -> {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = title.ifBlank { if (isBn) "বইয়ের কভার" else "Book cover" },
                        contentScale = ContentScale.Crop,
                        colorFilter = whiteWashFilter,
                        alpha = 0.42f,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Luminous pearlescent white glaze over the cover photo
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.72f),
                                Color(0xFFFDFEFF).copy(alpha = 0.56f),
                                Color(0xFFF2F6FC).copy(alpha = 0.76f),
                            ),
                        ),
                    ),
            )

            // Subtle white book spine crease on the left edge
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to Color(0xFFCFD8E6).copy(alpha = 0.45f),
                            0.04f to Color.White.copy(alpha = 0.85f),
                            0.08f to Color(0xFFE2E8F0).copy(alpha = 0.35f),
                            0.14f to Color.Transparent,
                        ),
                    ),
            )

            // Soft minimal paper cover typography
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEAF0F8).copy(alpha = 0.75f))
                        .border(0.75.dp, Color(0xFFD5DFEC), CircleShape),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = title.ifBlank { if (isBn) "পাণ্ডুলিপি" else "Manuscript" },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (author.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = author,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Side cloud path (Left or Right upper lobe of the 3-cloud heart).
 * Features a plump top puff, rounded outer curve, and inward lower sweep that joins the central cloud.
 */
private fun buildSideHeartLobeCloudPath(
    center: Offset,
    u: Float,
    isLeft: Boolean,
): Path {
    val dir = if (isLeft) -1f else 1f
    val path = Path()
    // Start near upper inner cleft and sweep outward around the fluffy cloud lobe
    path.moveTo(center.x - dir * u * 0.42f, center.y + u * 0.14f)
    // Upper inner puff (top heart lobe crest)
    path.cubicTo(
        center.x - dir * u * 0.36f, center.y - u * 0.56f,
        center.x + dir * u * 0.16f, center.y - u * 0.68f,
        center.x + dir * u * 0.44f, center.y - u * 0.34f,
    )
    // Outer upper-flank puff
    path.cubicTo(
        center.x + dir * u * 0.84f, center.y - u * 0.34f,
        center.x + dir * u * 0.94f, center.y + u * 0.18f,
        center.x + dir * u * 0.58f, center.y + u * 0.46f,
    )
    // Lower curve tapering back in toward the heart center
    path.cubicTo(
        center.x + dir * u * 0.34f, center.y + u * 0.66f,
        center.x - dir * u * 0.22f, center.y + u * 0.60f,
        center.x - dir * u * 0.42f, center.y + u * 0.14f,
    )
    path.close()
    return path
}

/**
 * Central/top-arriving cloud path forming the lower central cradle & tip of the three-cloud heart.
 */
private fun buildCenterHeartBaseCloudPath(
    center: Offset,
    u: Float,
): Path {
    val path = Path()
    // Start at top-center cleft, puff left/right into fluffy cheeks, and converge smoothly into the bottom heart tip
    path.moveTo(center.x, center.y - u * 0.36f)
    path.cubicTo(
        center.x + u * 0.48f, center.y - u * 0.56f,
        center.x + u * 0.96f, center.y - u * 0.10f,
        center.x + u * 0.66f, center.y + u * 0.34f,
    )
    path.cubicTo(
        center.x + u * 0.44f, center.y + u * 0.68f,
        center.x + u * 0.12f, center.y + u * 0.86f,
        center.x, center.y + u * 0.96f,
    )
    path.cubicTo(
        center.x - u * 0.12f, center.y + u * 0.86f,
        center.x - u * 0.44f, center.y + u * 0.68f,
        center.x - u * 0.66f, center.y + u * 0.34f,
    )
    path.cubicTo(
        center.x - u * 0.96f, center.y - u * 0.10f,
        center.x - u * 0.48f, center.y - u * 0.56f,
        center.x, center.y - u * 0.36f,
    )
    path.close()
    return path
}

private fun Path.translated(offset: Offset): Path = Path().apply {
    addPath(this@translated, offset)
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction

