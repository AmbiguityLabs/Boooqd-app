package com.example.openshelf.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.SubcomposeAsyncImage
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * #1. 3D Tilt interaction on touch/pointer movement.
 * Zero tween lag while finger is held (`Don't tween while held`), glides smoothly back on release.
 */
fun Modifier.boooqd3DTilt(
    maxAngleDeg: Float = 10f,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    val density = LocalDensity.current.density
    var isHeld by remember { mutableStateOf(false) }
    var targetRx by remember { mutableFloatStateOf(0f) }
    var targetRy by remember { mutableFloatStateOf(0f) }

    val rx by animateFloatAsState(
        targetValue = targetRx,
        animationSpec = if (isHeld) tween(durationMillis = 16) else BoooqdMotion.playfulSpring(),
        label = "tilt_rx",
    )
    val ry by animateFloatAsState(
        targetValue = targetRy,
        animationSpec = if (isHeld) tween(durationMillis = 16) else BoooqdMotion.playfulSpring(),
        label = "tilt_ry",
    )
    val holdScale by animateFloatAsState(
        targetValue = if (isHeld) 1.02f else 1f,
        animationSpec = BoooqdMotion.entranceTween(140),
        label = "tilt_scale",
    )

    pointerInput(enabled) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            isHeld = true
            fun updateTilt(pos: Offset) {
                val w = size.width.toFloat().coerceAtLeast(1f)
                val h = size.height.toFloat().coerceAtLeast(1f)
                val nx = ((pos.x / w) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                val ny = ((pos.y / h) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
                targetRy = nx * maxAngleDeg
                targetRx = -ny * maxAngleDeg
            }
            updateTilt(down.position)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull() ?: break
                if (change.changedToUpIgnoreConsumed() || !change.pressed) {
                    isHeld = false
                    targetRx = 0f
                    targetRy = 0f
                    break
                }
                updateTilt(change.position)
            }
        }
    }.graphicsLayer {
        cameraDistance = 12f * density
        rotationX = rx
        rotationY = ry
        scaleX = holdScale
        scaleY = holdScale
    }
}

/**
 * #2. Number Pop-In (`tnum` tabular numerals with vertical roll + scale pop).
 */
@Composable
fun RollingNumberText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    useMonoTabular: Boolean = true,
) {
    val finalStyle = if (useMonoTabular) {
        style.copy(
            fontFamily = MonoFontFamily,
            fontFeatureSettings = "tnum",
        )
    } else {
        style.copy(fontFeatureSettings = "tnum")
    }
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = BoooqdMotion.entranceTween(180),
            ) + fadeIn(BoooqdMotion.entranceTween(180)) + scaleIn(
                initialScale = 0.88f,
                animationSpec = BoooqdMotion.entranceTween(180),
            )).togetherWith(
                slideOutVertically(
                    targetOffsetY = { -it / 2 },
                    animationSpec = BoooqdMotion.exitTween(180),
                ) + fadeOut(BoooqdMotion.exitTween(180)),
            )
        },
        label = "rolling_number_text",
        modifier = modifier,
    ) { value ->
        Text(
            text = value,
            style = finalStyle,
            color = color,
            maxLines = 1,
        )
    }
}

/**
 * #3. Text State Swaps (overlapping old & new label transitions, e.g., Bookmark <-> Saved).
 */
@Composable
fun SwappingStateText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelLarge,
    color: Color = MaterialTheme.colorScheme.onSurface,
    fontWeight: FontWeight? = null,
) {
    AnimatedContent(
        targetState = text,
        transitionSpec = {
            (slideInVertically(
                initialOffsetY = { (it * 0.45f).toInt() },
                animationSpec = BoooqdMotion.entranceTween(200),
            ) + fadeIn(BoooqdMotion.entranceTween(200))).togetherWith(
                slideOutVertically(
                    targetOffsetY = { -(it * 0.45f).toInt() },
                    animationSpec = BoooqdMotion.exitTween(200),
                ) + fadeOut(BoooqdMotion.exitTween(200)),
            )
        },
        label = "swapping_state_text",
        modifier = modifier.clipToBounds(),
    ) { target ->
        Text(
            text = target,
            style = style,
            color = color,
            fontWeight = fontWeight ?: style.fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * #6. Icon Swap (simultaneous crossfade + API 31+ blur peak + gentle scale).
 */
@Composable
fun BoooqdIconSwap(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(BoooqdMotion.entranceTween(180)) + scaleIn(
                initialScale = 0.78f,
                animationSpec = BoooqdMotion.entranceTween(180),
            )).togetherWith(
                fadeOut(BoooqdMotion.exitTween(180)) + scaleOut(
                    targetScale = 0.78f,
                    animationSpec = BoooqdMotion.exitTween(180),
                ),
            )
        },
        label = "icon_swap_blur",
        modifier = modifier,
    ) { targetIcon ->
        val transitionAlpha = transition.currentState != transition.targetState
        val blurModifier = if (transitionAlpha && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(2.dp)
        } else {
            Modifier
        }
        Icon(
            imageVector = targetIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier
                .size(size)
                .then(blurModifier),
        )
    }
}

/**
 * #4. Confetti Burst Particle Overlay (Canvas-based, non-blocking).
 */
private data class ConfettiParticle(
    val vx: Float,
    val vy: Float,
    val sizePx: Float,
    val spinSpeed: Float,
    val color: Color,
    val isCircle: Boolean,
)

@Composable
fun ConfettiBurstOverlay(
    triggerKey: Int,
    originNormalized: Offset = Offset(0.5f, 0.35f),
    modifier: Modifier = Modifier,
) {
    if (triggerKey <= 0) return
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val progress = remember(triggerKey) { Animatable(0f) }
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey * 9973)
        val palette = listOf(
            primary,
            secondary,
            tertiary,
            Color(0xFFF59E0B),
            Color(0xFF38BDF8),
            Color(0xFFF472B6),
        )
        List(36) { idx ->
            val angle = -PI.toFloat() * rng.nextFloat() // upward spread -180..0 deg
            val speed = 260f + rng.nextFloat() * 520f
            ConfettiParticle(
                vx = cos(angle) * speed + (rng.nextFloat() - 0.5f) * 140f,
                vy = sin(angle) * speed - 120f,
                sizePx = 6f + rng.nextFloat() * 8f,
                spinSpeed = (rng.nextFloat() - 0.5f) * 540f,
                color = palette[idx % palette.size],
                isCircle = idx % 3 == 0,
            )
        }
    }

    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1250, easing = BoooqdMotion.EaseOutCurve),
        )
    }

    val t = progress.value
    if (t < 1f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val ox = size.width * originNormalized.x
            val oy = size.height * originNormalized.y
            val gravity = 980f
            val fade = (1f - ((t - 0.55f) / 0.45f).coerceIn(0f, 1f))
            particles.forEach { p ->
                val x = ox + p.vx * t
                val y = oy + p.vy * t + 0.5f * gravity * t * t
                val rot = p.spinSpeed * t
                val c = p.color.copy(alpha = fade)
                if (p.isCircle) {
                    drawCircle(color = c, radius = p.sizePx * 0.48f, center = Offset(x, y))
                } else {
                    rotate(degrees = rot, pivot = Offset(x, y)) {
                        drawRoundRect(
                            color = c,
                            topLeft = Offset(x - p.sizePx * 0.6f, y - p.sizePx * 0.3f),
                            size = Size(p.sizePx * 1.2f, p.sizePx * 0.6f),
                            cornerRadius = CornerRadius(2f, 2f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * #7 & Motion #8. Animated Success Check with ring pulse.
 */
@Composable
fun AnimatedSuccessCheck(
    visible: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    accentColor: Color = MaterialTheme.colorScheme.primary,
) {
    val drawProgress = remember { Animatable(0f) }
    val pulseScale = remember { Animatable(0.85f) }

    LaunchedEffect(visible) {
        if (visible) {
            drawProgress.snapTo(0f)
            pulseScale.snapTo(0.85f)
            pulseScale.animateTo(
                targetValue = BoooqdMotion.SuccessPulseScale,
                animationSpec = tween(180, easing = BoooqdMotion.EaseOutCurve),
            )
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(280, easing = BoooqdMotion.EaseOutCurve),
            )
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = BoooqdMotion.entranceTween(180),
            )
        }
    }

    if (visible) {
        Canvas(
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    scaleX = pulseScale.value
                    scaleY = pulseScale.value
                },
        ) {
            val strokeW = this.size.minDimension * 0.09f
            drawCircle(
                color = accentColor.copy(alpha = 0.16f),
                radius = this.size.minDimension * 0.48f,
            )
            drawCircle(
                color = accentColor,
                radius = this.size.minDimension * 0.48f,
                style = Stroke(width = strokeW * 0.65f),
            )
            val fullCheck = Path().apply {
                moveTo(this@Canvas.size.width * 0.28f, this@Canvas.size.height * 0.52f)
                lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.68f)
                lineTo(this@Canvas.size.width * 0.74f, this@Canvas.size.height * 0.34f)
            }
            val trimmed = Path()
            val measure = PathMeasure().apply { setPath(fullCheck, false) }
            measure.getSegment(0f, measure.length * drawProgress.value, trimmed, true)
            drawPath(
                path = trimmed,
                color = accentColor,
                style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
        }
    }
}

/**
 * #10. Error State Shake Modifier (horizontal damped sine oscillation).
 */
fun Modifier.boooqdErrorShake(shakeTrigger: Int): Modifier = composed {
    val offsetPx = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            val offsets = listOf(-18f, 18f, -12f, 12f, -6f, 4f, 0f)
            offsets.forEach { target ->
                offsetPx.animateTo(target, tween(durationMillis = 42, easing = LinearEasing))
            }
        }
    }
    graphicsLayer { translationX = offsetPx.value }
}

/**
 * #11. Input Clear With Dissolve — smooth animated ghost dissolve of cleared characters.
 */
@Composable
fun DissolvingSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Search,
    onSubmit: () -> Unit = {},
    testTagName: String = "dissolving_search_input",
) {
    var dissolvingText by remember { mutableStateOf("") }
    val dissolveProgress = remember { Animatable(1f) }
    var dissolveSeed by remember { mutableIntStateOf(0) }

    LaunchedEffect(dissolveSeed) {
        if (dissolveSeed > 0 && dissolvingText.isNotEmpty()) {
            dissolveProgress.snapTo(0f)
            dissolveProgress.animateTo(1f, tween(240, easing = BoooqdMotion.EaseOutCurve))
            dissolvingText = ""
        }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (leadingIcon != null) {
            leadingIcon()
        }
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .clipToBounds(),
        ) {
            if (query.isEmpty() && dissolvingText.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (dissolvingText.isNotEmpty() && dissolveProgress.value < 1f) {
                val p = dissolveProgress.value
                val blurDp = (p * 4f).dp
                Text(
                    text = dissolvingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                    maxLines = 1,
                    modifier = Modifier
                        .graphicsLayer {
                            translationY = -p * 6f
                            scaleX = 1f + p * 0.04f
                        }
                        .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(blurDp) else Modifier),
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = imeAction),
                keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTagName),
            )
        }
        AnimatedVisibility(
            visible = query.isNotEmpty(),
            enter = fadeIn(BoooqdMotion.entranceTween(140)) + scaleIn(
                initialScale = 0.8f,
                animationSpec = BoooqdMotion.entranceTween(140),
            ),
            exit = fadeOut(BoooqdMotion.exitTween(140)) + scaleOut(
                targetScale = 0.8f,
                animationSpec = BoooqdMotion.exitTween(140),
            ),
        ) {
            IconButton(
                onClick = {
                    dissolvingText = query
                    dissolveSeed++
                    onQueryChange("")
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Clear",
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * #12 & #15. Organic Shimmer & Skeleton Loader Cards.
 */
fun Modifier.boooqdOrganicShimmer(
    baseColor: Color? = null,
    highlightColor: Color? = null,
): Modifier = composed {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val base = baseColor ?: glass.cardSubtleBg
    val highlight = highlightColor ?: primary.copy(alpha = if (glass.isDark) 0.16f else 0.11f)
    val transition = rememberInfiniteTransition(label = "organic_shimmer")
    val phase by transition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "organic_shimmer_phase",
    )
    val breath by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = BoooqdMotion.EaseInOutCurve),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "organic_shimmer_breath",
    )

    drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        val xStart = w * phase - w * 0.35f
        val xEnd = w * phase + w * 0.35f
        drawRect(color = base.copy(alpha = base.alpha * breath))
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, highlight, Color.Transparent),
                start = Offset(xStart, 0f),
                end = Offset(xEnd, h * 0.65f),
            ),
        )
    }
}

@Composable
fun BookGridSkeletonRows(
    rows: Int = 3,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(2) {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(16.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(glass.cardSubtleBg)
                                    .boooqdOrganicShimmer(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.84f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(glass.cardSubtleBg)
                                    .boooqdOrganicShimmer(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.54f)
                                    .height(11.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(glass.cardSubtleBg)
                                    .boooqdOrganicShimmer(),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * #13 & #14. Clipped Baseline Text Reveal + Specular Shimmer Text.
 */
@Composable
fun MaskedTextReveal(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    delayMs: Int = 0,
    maxLines: Int = Int.MAX_VALUE,
) {
    val progress = remember(text) { Animatable(0f) }
    LaunchedEffect(text) {
        progress.snapTo(0f)
        if (delayMs > 0) delay(delayMs.toLong())
        progress.animateTo(1f, BoooqdMotion.entranceTween(320))
    }
    Box(modifier = modifier.clipToBounds()) {
        Text(
            text = text,
            style = style,
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.graphicsLayer {
                val p = progress.value
                alpha = p
                translationY = (1f - p) * 28f
            },
        )
    }
}

@Composable
fun ShimmerSweepText(
    text: String,
    style: TextStyle,
    baseColor: Color,
    modifier: Modifier = Modifier,
    highlightColor: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "text_shimmer")
    val shift by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "text_shimmer_shift",
    )
    Text(
        text = text,
        style = style.copy(
            brush = Brush.linearGradient(
                0f to baseColor,
                (shift - 0.18f).coerceIn(0f, 1f) to baseColor,
                shift.coerceIn(0f, 1f) to highlightColor,
                (shift + 0.18f).coerceIn(0f, 1f) to baseColor,
                1f to baseColor,
            ),
        ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

/**
 * #8. Avatar Group Hover / Touch Fan Stack.
 */
@Composable
fun AvatarStackGroup(
    authors: List<AuthorSummary>,
    onAuthorClick: ((AuthorSummary) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val shown = remember(authors) { authors.take(5) }
    if (shown.isEmpty()) return

    val stepDp by animateDpAsState(
        targetValue = if (expanded) 24.dp else 14.dp,
        animationSpec = BoooqdMotion.playfulSpring(),
        label = "avatar_fan_step",
    )
    val totalWidth = 28.dp + stepDp * (shown.size - 1).coerceAtLeast(0)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        when (event.type) {
                            PointerEventType.Enter, PointerEventType.Press -> expanded = true
                            PointerEventType.Exit, PointerEventType.Release -> expanded = false
                        }
                    }
                }
            }
            .clickable { expanded = !expanded },
    ) {
        Box(
            modifier = Modifier
                .width(totalWidth)
                .height(32.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            shown.forEachIndexed { idx, author ->
                val targetScale by animateFloatAsState(
                    targetValue = if (expanded) 1.08f else 1f,
                    animationSpec = BoooqdMotion.entranceTween(180),
                    label = "avatar_scale_$idx",
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .offset(x = stepDp * idx)
                        .size(28.dp)
                        .zIndex((shown.size - idx).toFloat())
                        .graphicsLayer {
                            scaleX = targetScale
                            scaleY = targetScale
                        }
                        .then(
                            if (onAuthorClick != null) {
                                Modifier.clickable { onAuthorClick(author) }
                            } else {
                                Modifier
                            },
                        ),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!author.avatarUrl.isNullOrBlank()) {
                            SubcomposeAsyncImage(
                                model = author.avatarUrl,
                                contentDescription = author.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = author.name.take(1).uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * #18. Animated Like / Vote Pill with particle ring & rolling tabular count.
 */
@Composable
fun AnimatedLikePill(
    isActive: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    label: String,
    activeColor: Color = MaterialTheme.colorScheme.error,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val interaction = remember { MutableInteractionSource() }
    val ringProgress = remember { Animatable(1f) }
    var burstSeed by remember { mutableIntStateOf(0) }

    LaunchedEffect(isActive) {
        if (isActive && burstSeed > 0) {
            ringProgress.snapTo(0f)
            ringProgress.animateTo(1f, tween(380, easing = BoooqdMotion.EaseOutCurve))
        }
    }

    Box(contentAlignment = Alignment.Center) {
        if (ringProgress.value < 1f) {
            val p = ringProgress.value
            Canvas(modifier = Modifier.size(52.dp)) {
                val r = size.minDimension * (0.28f + p * 0.42f)
                drawCircle(
                    color = activeColor.copy(alpha = (1f - p) * 0.5f),
                    radius = r,
                    style = Stroke(width = 2.5f * (1f - p * 0.5f)),
                )
            }
        }

        Surface(
            onClick = {
                burstSeed++
                onClick()
            },
            interactionSource = interaction,
            shape = CircleShape,
            color = if (isActive) activeColor.copy(alpha = 0.16f) else glass.pillBg,
            modifier = modifier
                .boooqdPressScale(interaction)
                .minimumInteractiveComponentSize()
                .height(40.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BoooqdIconSwap(
                    icon = if (isActive) activeIcon else inactiveIcon,
                    contentDescription = null,
                    tint = if (isActive) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    size = 17.dp,
                )
                RollingNumberText(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) activeColor else MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * #20. Animated Checkbox Check (PathMeasure stroke-drawn check + tactile 0.97 press).
 */
@Composable
fun AnimatedCheckToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    val checkProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (checked) 220 else BoooqdMotion.exitDuration(220),
            easing = BoooqdMotion.EaseOutCurve,
        ),
        label = "checkbox_draw",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .boooqdPressScale(interaction)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null) {
                onCheckedChange(!checked)
            }
            .padding(vertical = 4.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) primary else glass.pillBg),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (!checked) {
                    drawRoundRect(
                        color = glass.border,
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                        style = Stroke(width = 1.25.dp.toPx()),
                    )
                }
                if (checkProgress > 0.01f) {
                    val path = Path().apply {
                        moveTo(size.width * 0.24f, size.height * 0.52f)
                        lineTo(size.width * 0.44f, size.height * 0.72f)
                        lineTo(size.width * 0.78f, size.height * 0.30f)
                    }
                    val trimmed = Path()
                    val pm = PathMeasure().apply { setPath(path, false) }
                    pm.getSegment(0f, pm.length * checkProgress, trimmed, true)
                    drawPath(
                        path = trimmed,
                        color = Color.White,
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

/**
 * Motion #5: Stretch moving knobs 12% during switch toggle transition.
 */
@Composable
fun AnimatedStretchSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val interaction = remember { MutableInteractionSource() }
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "stretch_switch_pos",
    )
    // Peak 1.12x horizontal stretch mid-travel (when thumbProgress is near 0.5)
    val midMotion = 1f - abs(thumbProgress * 2f - 1f)
    val stretchX = 1f + (BoooqdMotion.KnobMovingStretchX - 1f) * midMotion
    val squishY = 1f - (1f - BoooqdMotion.KnobMovingSquishY) * midMotion

    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .boooqdPressScale(interaction)
            .minimumInteractiveComponentSize()
            .width(50.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(if (checked) primary else glass.pillBg)
            .clickable(interactionSource = interaction, indication = null) {
                onCheckedChange(!checked)
            }
            .padding(3.dp),
    ) {
        Box(
            modifier = Modifier
                .offset(x = (22.dp) * thumbProgress)
                .size(22.dp)
                .graphicsLayer {
                    scaleX = stretchX
                    scaleY = squishY
                }
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

/**
 * #19. Learn More Interaction Card (smooth expand, rotating chevron, progressive reveal).
 */
@Composable
fun LearnMoreAccordionCard(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val chevronRot by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "learn_more_chevron",
    )

    BoooqdGlassSurface(
        onClick = onToggle,
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = modifier
            .boooqdPressScale(interaction)
            .fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Learn more",
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(chevronRot),
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(BoooqdMotion.entranceTween(220)) +
                    expandVertically(expandFrom = Alignment.Top, animationSpec = BoooqdMotion.entranceTween(220)),
                exit = fadeOut(BoooqdMotion.exitTween(220)) +
                    shrinkVertically(shrinkTowards = Alignment.Top, animationSpec = BoooqdMotion.exitTween(220)),
            ) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(Modifier.height(8.dp))
                    content()
                }
            }
        }
    }
}

/**
 * #16. Dropdown Menu Morph anchored to trigger TransformOrigin (150-250ms, start at 0.95, 20% shorter exit).
 */
@Composable
fun MorphingGlassDropdown(
    visible: Boolean,
    origin: TransformOrigin = TransformOrigin(1f, 0f),
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = BoooqdMotion.dropdownEnter(origin),
        exit = BoooqdMotion.dropdownExit(origin),
        modifier = modifier,
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(20.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 14.dp,
        ) {
            Column(
                modifier = Modifier.padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
        }
    }
}

/**
 * #17. Toast Open/Close — Floating Liquid-Glass Toast Banner with animated success/info badge.
 */
@Composable
fun BoooqdGlassToastHost(
    message: String?,
    isSuccess: Boolean = true,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(BoooqdMotion.entranceTween(200)) +
            slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = BoooqdMotion.entranceTween(200),
            ) +
            scaleIn(
                initialScale = BoooqdMotion.PopoverInitialScale,
                animationSpec = BoooqdMotion.entranceTween(200),
            ),
        exit = fadeOut(BoooqdMotion.exitTween(200)) +
            slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = BoooqdMotion.exitTween(200),
            ) +
            scaleOut(
                targetScale = BoooqdMotion.PopoverInitialScale,
                animationSpec = BoooqdMotion.exitTween(200),
            ),
        modifier = modifier,
    ) {
        BoooqdGlassSurface(
            onClick = onDismiss,
            shape = CircleShape,
            tone = BoooqdGlassTone.SHEET,
            borderColor = if (isSuccess) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else glass.border,
            shadowElevation = 12.dp,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                if (isSuccess) {
                    AnimatedSuccessCheck(
                        visible = true,
                        size = 20.dp,
                        accentColor = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = message.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * #5. Gooey Plus Reveal — Liquid-Glass "+" FAB whose metaball bridge stretches cleanly
 * as sub-actions expand upward.
 */
data class GooeySubAction(
    val label: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val tag: String,
)

@Composable
fun GooeyPlusActionCluster(
    actions: List<GooeySubAction>,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val expandFraction by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (expanded) BoooqdMotion.playfulSpring() else BoooqdMotion.exitTween(220),
        label = "gooey_expand",
    )
    val plusRot by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = BoooqdMotion.moveTween(200),
        label = "gooey_plus_rot",
    )

    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier,
    ) {
        // Liquid metaball tether bridge drawn behind stacked pills during expansion
        if (expandFraction > 0.05f && actions.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height((56 + actions.size * 52).dp)
                    .align(Alignment.BottomEnd),
            ) {
                val centerX = size.width - 28.dp.toPx()
                val bottomY = size.height - 28.dp.toPx()
                val topY = bottomY - (expandFraction * (actions.size * 48.dp.toPx()))
                val waist = 10.dp.toPx() * (1f - expandFraction * 0.45f)
                val bridgePath = Path().apply {
                    moveTo(centerX - 16.dp.toPx(), bottomY)
                    quadraticTo(centerX - waist, (bottomY + topY) * 0.5f, centerX - 10.dp.toPx(), topY)
                    lineTo(centerX + 10.dp.toPx(), topY)
                    quadraticTo(centerX + waist, (bottomY + topY) * 0.5f, centerX + 16.dp.toPx(), bottomY)
                    close()
                }
                drawPath(
                    path = bridgePath,
                    color = primary.copy(alpha = 0.24f * (1f - expandFraction * 0.35f)),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            actions.forEachIndexed { idx, act ->
                val itemDelay = (actions.lastIndex - idx) * 24
                AnimatedVisibility(
                    visible = expanded,
                    enter = fadeIn(tween(180, delayMillis = itemDelay, easing = BoooqdMotion.EaseOutCurve)) +
                        slideInVertically(
                            initialOffsetY = { it / 2 },
                            animationSpec = tween(200, delayMillis = itemDelay, easing = BoooqdMotion.EaseOutCurve),
                        ) +
                        scaleIn(
                            initialScale = 0.85f,
                            transformOrigin = TransformOrigin(1f, 1f),
                            animationSpec = tween(200, delayMillis = itemDelay, easing = BoooqdMotion.EaseOutCurve),
                        ),
                    exit = fadeOut(BoooqdMotion.exitTween(160)) +
                        scaleOut(
                            targetScale = 0.85f,
                            transformOrigin = TransformOrigin(1f, 1f),
                            animationSpec = BoooqdMotion.exitTween(160),
                        ),
                ) {
                    BoooqdGlassSurface(
                        onClick = {
                            onToggle()
                            act.onClick()
                        },
                        shape = CircleShape,
                        tone = BoooqdGlassTone.SHEET,
                        borderColor = glass.lensBorder,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag(act.tag),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = act.icon,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = act.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            Surface(
                onClick = onToggle,
                shape = CircleShape,
                color = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .size(54.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("gooey_plus_fab"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = if (expanded) "Close actions" else "Quick actions",
                        modifier = Modifier
                            .size(24.dp)
                            .rotate(plusRot),
                    )
                }
            }
        }
    }
}

/**
 * #9. Card Stack Interaction + Rubber-band past bounds + 3D Tilt + Zero tween while held.
 */
@Composable
fun InteractiveBookCardStack(
    books: List<Book>,
    activeIndex: Int,
    rankById: Map<String, Int>,
    useBnDigits: Boolean,
    onChangeIndex: (Int) -> Unit,
    onSelectBook: (Book) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (books.isEmpty()) return
    val glass = LocalBoooqdGlass.current
    val bgColor = MaterialTheme.colorScheme.background
    val density = LocalDensity.current.density

    var isHeld by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }

    val settledDragX by animateFloatAsState(
        targetValue = dragX,
        animationSpec = if (isHeld) tween(16) else BoooqdMotion.playfulSpring(),
        label = "card_stack_drag_x",
    )
    val effectiveDragX = if (isHeld) dragX else settledDragX

    val total = books.size
    val activeBook = books[activeIndex.coerceIn(0, books.lastIndex)]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(312.dp)
            .pointerInput(total, activeIndex) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        isHeld = true
                        dragX = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        val raw = dragX + dragAmount
                        dragX = BoooqdMotion.rubberBandOffset(
                            overscrollPx = raw,
                            maxPullPx = 220f,
                            resistance = 0.85f,
                        )
                    },
                    onDragEnd = {
                        isHeld = false
                        when {
                            dragX <= -54f && total > 1 -> onChangeIndex(activeIndex + 1)
                            dragX >= 54f && total > 1 -> onChangeIndex(activeIndex - 1)
                        }
                        dragX = 0f
                    },
                    onDragCancel = {
                        isHeld = false
                        dragX = 0f
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (!activeBook.coverUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = activeBook.coverUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(18.dp)
                    .graphicsLayer { alpha = if (glass.isDark) 0.18f else 0.12f },
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to bgColor.copy(alpha = 0.16f),
                        0.45f to Color.Transparent,
                        1f to bgColor.copy(alpha = 0.28f),
                    ),
                ),
        )

        val dragProgress = (abs(effectiveDragX) / 140f).coerceIn(0f, 1f)

        books.forEachIndexed { idx, posterBook ->
            var rel = idx - activeIndex
            if (total > 2) {
                if (rel > total / 2) rel -= total
                if (rel < -total / 2) rel += total
            }
            val absRel = abs(rel)
            if (absRel <= 2) {
                val isCenter = rel == 0
                val baseScale = when (absRel) {
                    0 -> 1.0f
                    1 -> 0.82f + dragProgress * 0.06f
                    else -> 0.66f + dragProgress * 0.04f
                }
                val baseAlpha = when (absRel) {
                    0 -> 1.0f
                    1 -> 0.86f
                    else -> 0.46f
                }
                val animScale by animateFloatAsState(
                    targetValue = baseScale,
                    animationSpec = if (isHeld) tween(16) else BoooqdMotion.moveTween(260),
                    label = "stack_scale_$idx",
                )
                val animAlpha by animateFloatAsState(
                    targetValue = baseAlpha,
                    animationSpec = BoooqdMotion.entranceTween(220),
                    label = "stack_alpha_$idx",
                )
                val animTx by animateFloatAsState(
                    targetValue = rel * 124f,
                    animationSpec = if (isHeld) tween(16) else BoooqdMotion.playfulSpring(),
                    label = "stack_tx_$idx",
                )

                val centerDragFollow = if (isCenter) effectiveDragX else effectiveDragX * 0.22f
                val cardTiltY = if (isCenter) (effectiveDragX / 16f).coerceIn(-14f, 14f) else rel * -8f
                val cardTiltZ = if (isCenter) (effectiveDragX / 34f).coerceIn(-6f, 6f) else rel * 4.5f

                Box(
                    modifier = Modifier
                        .zIndex(if (isCenter) 30f else if (absRel == 1) 20f else 10f)
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            translationX = animTx * density + centerDragFollow
                            translationY = if (isCenter) abs(effectiveDragX) * 0.06f else absRel * 10f
                            scaleX = animScale
                            scaleY = animScale
                            rotationY = cardTiltY
                            rotationZ = cardTiltZ
                            alpha = animAlpha
                        }
                        .width(184.dp)
                        .then(if (isCenter) Modifier.boooqd3DTilt(maxAngleDeg = 8f) else Modifier)
                        .clickable {
                            if (isCenter) onSelectBook(posterBook) else onChangeIndex(idx)
                        }
                        .testTag(if (isCenter) "hero_center_poster" else "hero_side_poster_$idx"),
                ) {
                    BookCoverVisual(
                        book = posterBook,
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 12.dp,
                        rankBadge = rankById[posterBook.id],
                        useBnDigits = useBnDigits,
                    )
                }
            }
        }
    }
}
