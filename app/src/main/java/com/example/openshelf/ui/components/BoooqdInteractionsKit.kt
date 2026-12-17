package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.BoooqdMotionPolicy
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.MonoFontFamily
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * #1. 3D Tilt interaction on touch/pointer movement built on zero-allocation `Modifier.Node`.
 * Zero tween lag while finger is held (`Don't tween while held`), glides smoothly back on release,
 * and disables automatically under Reduced Motion / Low-RAM policy.
 */
fun Modifier.boooqd3DTilt(
    maxAngleDeg: Float = 10f,
    enabled: Boolean = true,
): Modifier = if (!enabled) {
    this
} else {
    this then Boooqd3DTiltElement(maxAngleDeg = maxAngleDeg, enabled = enabled)
}

private data class Boooqd3DTiltElement(
    val maxAngleDeg: Float,
    val enabled: Boolean,
) : ModifierNodeElement<Boooqd3DTiltNode>() {
    override fun create(): Boooqd3DTiltNode = Boooqd3DTiltNode(maxAngleDeg, enabled)

    override fun update(node: Boooqd3DTiltNode) {
        node.maxAngleDeg = maxAngleDeg
        node.enabled = enabled
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqd3DTilt"
        properties["maxAngleDeg"] = maxAngleDeg
        properties["enabled"] = enabled
    }
}

private class Boooqd3DTiltNode(
    var maxAngleDeg: Float,
    var enabled: Boolean,
) : Modifier.Node(), LayoutModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private val rxAnim = Animatable(0f)
    private val ryAnim = Animatable(0f)
    private val scaleAnim = Animatable(1f)
    private var isHeld = false
    private var animJob: Job? = null

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
    }

    private fun readMotionPolicy(): BoooqdMotionPolicy =
        if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (!enabled || !isAttached || pass != PointerEventPass.Main) return
        val policy = readMotionPolicy()
        if (!policy.allowDecorativeEffects) return
        val change = pointerEvent.changes.firstOrNull() ?: return
        if (change.pressed && !change.changedToUpIgnoreConsumed()) {
            val w = bounds.width.toFloat().coerceAtLeast(1f)
            val h = bounds.height.toFloat().coerceAtLeast(1f)
            val nx = ((change.position.x / w) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
            val ny = ((change.position.y / h) - 0.5f).coerceIn(-0.5f, 0.5f) * 2f
            val targetRy = nx * maxAngleDeg
            val targetRx = -ny * maxAngleDeg
            val newlyHeld = !isHeld
            isHeld = true
            animJob?.cancel()
            animJob = coroutineScope.launch {
                try {
                    launch { rxAnim.snapTo(targetRx) }
                    launch { ryAnim.snapTo(targetRy) }
                    if (newlyHeld) {
                        launch { scaleAnim.animateTo(1.02f, BoooqdMotion.entranceTween(140)) }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        } else if (isHeld) {
            releaseTilt()
        }
    }

    override fun onCancelPointerInput() {
        if (isHeld) releaseTilt()
    }

    private fun releaseTilt() {
        isHeld = false
        animJob?.cancel()
        if (!isAttached) return
        animJob = coroutineScope.launch {
            try {
                launch { rxAnim.animateTo(0f, BoooqdMotion.playfulSpring()) }
                launch { ryAnim.animateTo(0f, BoooqdMotion.playfulSpring()) }
                launch { scaleAnim.animateTo(1f, BoooqdMotion.entranceTween(160)) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                runCatching {
                    rxAnim.snapTo(0f)
                    ryAnim.snapTo(0f)
                    scaleAnim.snapTo(1f)
                }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val rx = rxAnim.value
                val ry = ryAnim.value
                val s = scaleAnim.value
                if (rx != 0f || ry != 0f || s != 1f) {
                    cameraDistance = 12f * density
                    rotationX = rx
                    rotationY = ry
                    scaleX = s
                    scaleY = s
                }
            }
        }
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
 * #6. Icon Swap (smooth simultaneous crossfade + gentle scale).
 */
@Composable
fun BoooqdIconSwap(
    icon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "icon_swap_tint",
    )
    AnimatedContent(
        targetState = icon,
        transitionSpec = {
            (fadeIn(tween(durationMillis = 210, easing = FastOutSlowInEasing)) + scaleIn(
                initialScale = 0.86f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
            )).togetherWith(
                fadeOut(tween(durationMillis = 150, easing = FastOutSlowInEasing)) + scaleOut(
                    targetScale = 0.90f,
                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                ),
            )
        },
        label = "icon_swap",
        modifier = modifier,
    ) { targetIcon ->
        Icon(
            imageVector = targetIcon,
            contentDescription = contentDescription,
            tint = animatedTint,
            modifier = Modifier.size(size),
        )
    }
}

/**
 * Clean, softly animated Material 3 navigation icon with smooth tint transition
 * and gentle outlined-to-filled crossfade without any heavy filled pill or bloat.
 */
@Composable
fun SlickAnimatedNavIcon(
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    contentDescription: String?,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    @Suppress("UNUSED_PARAMETER") showActivePill: Boolean = false,
) {
    val animatedTint by animateColorAsState(
        targetValue = tint,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "slick_nav_icon_tint",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier,
    ) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                (fadeIn(tween(durationMillis = 210, easing = FastOutSlowInEasing)) + scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 420f),
                )).togetherWith(
                    fadeOut(tween(durationMillis = 150, easing = FastOutSlowInEasing)) + scaleOut(
                        targetScale = 0.94f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                    ),
                )
            },
            label = "slick_nav_icon_state",
        ) { isSelected ->
            Icon(
                imageVector = if (isSelected) selectedIcon else unselectedIcon,
                contentDescription = contentDescription,
                tint = animatedTint,
                modifier = Modifier.size(size),
            )
        }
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

    var isPlaying by remember(triggerKey) { mutableStateOf(true) }
    LaunchedEffect(triggerKey) {
        isPlaying = true
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1100, easing = BoooqdMotion.EaseOutCurve),
        )
        isPlaying = false
    }

    if (isPlaying) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            if (t >= 1f) return@Canvas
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
 * #7 & Motion #8. Animated Success Check with ring pulse (reused Path & PathMeasure, zero per-frame allocations).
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
    val fullCheck = remember { Path() }
    val trimmed = remember { Path() }
    val measure = remember { PathMeasure() }

    LaunchedEffect(visible) {
        if (visible) {
            drawProgress.snapTo(0f)
            pulseScale.snapTo(0.85f)
            pulseScale.animateTo(
                targetValue = BoooqdMotion.SuccessPulseScale,
                animationSpec = tween(160, easing = BoooqdMotion.EaseOutCurve),
            )
            drawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(250, easing = BoooqdMotion.EaseOutCurve),
            )
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = BoooqdMotion.entranceTween(160),
            )
        }
    }

    if (visible) {
        Canvas(
            modifier = modifier
                .size(size)
                .graphicsLayer {
                    val s = pulseScale.value
                    scaleX = s
                    scaleY = s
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
            fullCheck.reset()
            fullCheck.moveTo(this@Canvas.size.width * 0.28f, this@Canvas.size.height * 0.52f)
            fullCheck.lineTo(this@Canvas.size.width * 0.44f, this@Canvas.size.height * 0.68f)
            fullCheck.lineTo(this@Canvas.size.width * 0.74f, this@Canvas.size.height * 0.34f)
            trimmed.reset()
            measure.setPath(fullCheck, false)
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
 * #10. Error State Shake Modifier (horizontal damped oscillation) built on `Modifier.Node`.
 */
fun Modifier.boooqdErrorShake(shakeTrigger: Int): Modifier =
    this then BoooqdErrorShakeElement(shakeTrigger = shakeTrigger)

private data class BoooqdErrorShakeElement(
    val shakeTrigger: Int,
) : ModifierNodeElement<BoooqdErrorShakeNode>() {
    override fun create(): BoooqdErrorShakeNode = BoooqdErrorShakeNode(shakeTrigger)

    override fun update(node: BoooqdErrorShakeNode) {
        node.onTriggerChanged(shakeTrigger)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdErrorShake"
        properties["shakeTrigger"] = shakeTrigger
    }
}

private class BoooqdErrorShakeNode(
    private var lastTrigger: Int,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val offsetPx = Animatable(0f)
    private var shakeJob: Job? = null

    override fun onAttach() {
        if (lastTrigger > 0) runShake()
    }

    override fun onDetach() {
        shakeJob?.cancel()
        shakeJob = null
    }

    fun onTriggerChanged(newTrigger: Int) {
        if (newTrigger == lastTrigger) return
        lastTrigger = newTrigger
        if (newTrigger > 0 && isAttached) {
            runShake()
        }
    }

    private fun runShake() {
        val policy = if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }
        if (policy.reducedMotion) return
        shakeJob?.cancel()
        shakeJob = coroutineScope.launch {
            try {
                val stepMs = policy.scaleDuration(42)
                for (i in 0 until SHAKE_OFFSETS.size) {
                    offsetPx.animateTo(SHAKE_OFFSETS[i], tween(durationMillis = stepMs, easing = LinearEasing))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                runCatching { offsetPx.snapTo(0f) }
            }
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val tx = offsetPx.value
                if (tx != 0f) translationX = tx
            }
        }
    }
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
            if (dissolvingText.isNotEmpty()) {
                Text(
                    text = dissolvingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    modifier = Modifier.graphicsLayer {
                        val p = dissolveProgress.value
                        alpha = (1f - p).coerceIn(0f, 1f)
                        translationY = -p * 6f
                        scaleX = 1f + p * 0.04f
                    },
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
 * #12 & #15. Organic Shimmer & Skeleton Loader Cards built on zero-allocation `Modifier.Node`.
 * Automatically renders a calm static skeleton under Reduced Motion / Battery Saver mode.
 */
fun Modifier.boooqdOrganicShimmer(
    baseColor: Color? = null,
    highlightColor: Color? = null,
): Modifier = this then BoooqdOrganicShimmerElement(
    baseColor = baseColor,
    highlightColor = highlightColor,
)

private data class BoooqdOrganicShimmerElement(
    val baseColor: Color?,
    val highlightColor: Color?,
) : ModifierNodeElement<BoooqdOrganicShimmerNode>() {
    override fun create(): BoooqdOrganicShimmerNode = BoooqdOrganicShimmerNode(baseColor, highlightColor)

    override fun update(node: BoooqdOrganicShimmerNode) {
        node.baseColor = baseColor
        node.highlightColor = highlightColor
        if (node.isAttached) node.invalidateDraw()
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdOrganicShimmer"
        properties["baseColor"] = baseColor
        properties["highlightColor"] = highlightColor
    }
}

private class BoooqdOrganicShimmerNode(
    var baseColor: Color?,
    var highlightColor: Color?,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {

    private var elapsedMs: Float = 0f
    private var frameJob: Job? = null
    private var cachedBrush: Brush? = null
    private var cachedHighlightArgb: Color = Color.Unspecified
    private var cachedXStart: Float = Float.NaN
    private var cachedXEnd: Float = Float.NaN
    private var cachedH: Float = Float.NaN

    override fun onAttach() {
        val policy = if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }
        if (policy.reducedMotion) return
        frameJob?.cancel()
        frameJob = coroutineScope.launch {
            try {
                var lastNanos = 0L
                while (isActive) {
                    withFrameNanos { nanos ->
                        if (lastNanos != 0L) {
                            val dtMs = ((nanos - lastNanos) / 1_000_000f).coerceIn(0f, 50f)
                            elapsedMs = (elapsedMs + dtMs) % 16500f
                            if (isAttached) invalidateDraw()
                        }
                        lastNanos = nanos
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    override fun onDetach() {
        frameJob?.cancel()
        frameJob = null
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        if (!isAttached) return
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return

        val glass = runCatching { currentValueOf(LocalBoooqdGlass) }.getOrNull() ?: return
        val policy = runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        val base = baseColor ?: if (glass.isDark) SHIMMER_DARK_BASE else SHIMMER_LIGHT_BASE
        val highlight = highlightColor ?: if (glass.isDark) SHIMMER_DARK_HIGHLIGHT else SHIMMER_LIGHT_HIGHLIGHT

        if (policy.reducedMotion) {
            drawRect(color = base.copy(alpha = base.alpha * 0.90f))
            return
        }

        val rawPhase = (elapsedMs % 1650f) / 1650f
        val easedPhase = FastOutSlowInEasing.transform(rawPhase)
        val phase = -0.4f + easedPhase * 1.8f

        val breathCycle = (elapsedMs % 2600f) / 1300f
        val breathT = if (breathCycle <= 1f) breathCycle else (2f - breathCycle)
        val breath = 0.80f + 0.20f * BoooqdMotion.EaseInOutCurve.transform(breathT.coerceIn(0f, 1f))

        val xStart = w * phase - w * 0.35f
        val xEnd = w * phase + w * 0.35f
        drawRect(color = base.copy(alpha = base.alpha * breath))
        if (xEnd != xStart || h > 0f) {
            val brush = if (
                cachedBrush != null &&
                cachedHighlightArgb == highlight &&
                abs(xStart - cachedXStart) < 2f &&
                abs(xEnd - cachedXEnd) < 2f &&
                abs(h - cachedH) < 2f
            ) {
                cachedBrush!!
            } else {
                Brush.linearGradient(
                    colors = listOf(Color.Transparent, highlight, Color.Transparent),
                    start = Offset(xStart, 0f),
                    end = Offset(xEnd, h * 0.65f),
                ).also {
                    cachedBrush = it
                    cachedHighlightArgb = highlight
                    cachedXStart = xStart
                    cachedXEnd = xEnd
                    cachedH = h
                }
            }
            drawRect(brush = brush)
        }
    }
}

private val SHAKE_OFFSETS = floatArrayOf(-18f, 18f, -12f, 12f, -6f, 4f, 0f)
private val SHIMMER_DARK_BASE = Color(0xFF1F242E)
private val SHIMMER_LIGHT_BASE = Color(0xFFE5EAF2)
private val SHIMMER_DARK_HIGHLIGHT = Color.White.copy(alpha = 0.14f)
private val SHIMMER_LIGHT_HIGHLIGHT = Color.White.copy(alpha = 0.78f)

@Composable
private fun SkeletonBar(
    modifier: Modifier = Modifier,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(6.dp),
) {
    Box(
        modifier = modifier
            .clip(shape)
            .boooqdOrganicShimmer(),
    )
}

@Composable
fun BookGridSkeletonRows(
    rows: Int = 3,
    modifier: Modifier = Modifier,
) {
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
                            SkeletonBar(
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f),
                            )
                            SkeletonBar(
                                modifier = Modifier
                                    .fillMaxWidth(0.86f)
                                    .height(14.dp),
                            )
                            SkeletonBar(
                                modifier = Modifier
                                    .fillMaxWidth(0.56f)
                                    .height(11.dp),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                SkeletonBar(
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .width(46.dp)
                                        .height(16.dp),
                                )
                                SkeletonBar(
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookListSkeletonRows(
    count: Int = 5,
    showRankNumber: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(count) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(16.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                ) {
                    if (showRankNumber) {
                        SkeletonBar(
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .width(20.dp)
                                .height(14.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    SkeletonBar(
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .width(52.dp)
                            .height(74.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(15.dp),
                        )
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.52f)
                                .height(12.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            SkeletonBar(
                                shape = CircleShape,
                                modifier = Modifier
                                    .width(58.dp)
                                    .height(18.dp),
                            )
                            SkeletonBar(
                                shape = CircleShape,
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    SkeletonBar(
                        shape = CircleShape,
                        modifier = Modifier.size(34.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun HomeDiscoverSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Spotlight Hero Banner Skeleton matching Home's featured card
        BoooqdGlassSurface(
            shape = RoundedCornerShape(24.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
            ) {
                SkeletonBar(
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(102.dp)
                        .height(152.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SkeletonBar(
                        shape = CircleShape,
                        modifier = Modifier
                            .width(84.dp)
                            .height(20.dp),
                    )
                    SkeletonBar(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .height(18.dp),
                    )
                    SkeletonBar(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(16.dp),
                    )
                    SkeletonBar(
                        modifier = Modifier
                            .fillMaxWidth(0.50f)
                            .height(12.dp),
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBar(
                            shape = CircleShape,
                            modifier = Modifier
                                .width(104.dp)
                                .height(38.dp),
                        )
                        SkeletonBar(
                            shape = CircleShape,
                            modifier = Modifier.size(38.dp),
                        )
                    }
                }
            }
        }

        // Quick topic pills row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(68.dp, 86.dp, 74.dp, 64.dp).forEach { pillWidth ->
                SkeletonBar(
                    shape = CircleShape,
                    modifier = Modifier
                        .width(pillWidth)
                        .height(32.dp),
                )
            }
        }

        // Top 10 / Featured Horizontal Shelf Skeleton
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBar(
                    modifier = Modifier
                        .width(156.dp)
                        .height(18.dp),
                )
                SkeletonBar(
                    shape = CircleShape,
                    modifier = Modifier
                        .width(56.dp)
                        .height(16.dp),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                repeat(3) {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(14.dp),
                        tone = BoooqdGlassTone.CARD,
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(7.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            SkeletonBar(
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(2f / 3f),
                            )
                            SkeletonBar(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(12.dp),
                            )
                            SkeletonBar(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(10.dp),
                            )
                        }
                    }
                }
            }
        }

        // Bookshelf Feed Header + 2-column book grid
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SkeletonBar(
                modifier = Modifier
                    .width(138.dp)
                    .height(18.dp),
            )
            BookGridSkeletonRows(rows = 2)
        }
    }
}

@Composable
fun AuthorListSkeletonRows(
    count: Int = 5,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(count) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(18.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                ) {
                    SkeletonBar(
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.62f)
                                .height(15.dp),
                        )
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.38f)
                                .height(11.dp),
                        )
                    }
                    SkeletonBar(
                        shape = CircleShape,
                        modifier = Modifier
                            .width(56.dp)
                            .height(26.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun CollectionListSkeletonRows(
    count: Int = 3,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(20.dp),
                tone = BoooqdGlassTone.CARD,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                ) {
                    SkeletonBar(
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(74.dp)
                            .height(92.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SkeletonBar(
                            shape = CircleShape,
                            modifier = Modifier
                                .width(64.dp)
                                .height(18.dp),
                        )
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.84f)
                                .height(16.dp),
                        )
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.65f)
                                .height(12.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AuthorShowcaseSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkeletonBar(
                modifier = Modifier
                    .width(142.dp)
                    .height(18.dp),
            )
            SkeletonBar(
                shape = CircleShape,
                modifier = Modifier
                    .width(54.dp)
                    .height(16.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(3) {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(14.dp),
                    tone = BoooqdGlassTone.CARD,
                    modifier = Modifier.weight(1f),
                ) {
                    Column(
                        modifier = Modifier.padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        SkeletonBar(
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(2f / 3f),
                        )
                        SkeletonBar(
                            modifier = Modifier
                                .fillMaxWidth(0.82f)
                                .height(12.dp),
                        )
                    }
                }
            }
        }
        SkeletonBar(
            modifier = Modifier
                .width(128.dp)
                .height(18.dp),
        )
        BookListSkeletonRows(count = 3)
    }
}

@Composable
fun CreatorProfileSkeleton(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(24.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    SkeletonBar(
                        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp),
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .padding(start = 18.dp, top = 56.dp)
                            .size(84.dp),
                    ) {
                        Box(modifier = Modifier.padding(4.dp)) {
                            SkeletonBar(
                                shape = CircleShape,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SkeletonBar(
                        modifier = Modifier
                            .width(168.dp)
                            .height(22.dp),
                    )
                    SkeletonBar(
                        modifier = Modifier
                            .width(116.dp)
                            .height(14.dp),
                    )
                    SkeletonBar(
                        modifier = Modifier
                            .fillMaxWidth(0.88f)
                            .height(13.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        repeat(4) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                SkeletonBar(
                                    modifier = Modifier
                                        .width(34.dp)
                                        .height(16.dp),
                                )
                                SkeletonBar(
                                    modifier = Modifier
                                        .width(46.dp)
                                        .height(11.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        SkeletonBar(
            modifier = Modifier
                .width(136.dp)
                .height(18.dp),
        )
        BookGridSkeletonRows(rows = 2)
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
    val shiftState = transition.animateFloat(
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
        style = style,
        color = baseColor,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                val shift = shiftState.value
                val w = size.width.coerceAtLeast(1f)
                val band = w * 0.22f
                val center = w * shift
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(baseColor, highlightColor, baseColor),
                        startX = center - band,
                        endX = center + band,
                    ),
                    blendMode = BlendMode.SrcAtop,
                )
            },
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
                val targetScaleState = animateFloatAsState(
                    targetValue = if (expanded) 1.08f else 1f,
                    animationSpec = BoooqdMotion.entranceTween(180),
                    label = "avatar_scale_$idx",
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .offset { IntOffset((stepDp * idx).roundToPx(), 0) }
                        .size(28.dp)
                        .zIndex((shown.size - idx).toFloat())
                        .graphicsLayer {
                            val s = targetScaleState.value
                            scaleX = s
                            scaleY = s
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
                            val context = LocalContext.current
                            val avatarReq = remember(author.avatarUrl, context) {
                                ImageRequest.Builder(context)
                                    .data(author.avatarUrl)
                                    .size(84, 84)
                                    .precision(Precision.INEXACT)
                                    .crossfade(false)
                                    .build()
                            }
                            AsyncImage(
                                model = avatarReq,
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

    var ringActive by remember { mutableStateOf(false) }

    LaunchedEffect(isActive) {
        if (isActive && burstSeed > 0) {
            ringActive = true
            ringProgress.snapTo(0f)
            ringProgress.animateTo(1f, tween(340, easing = BoooqdMotion.EaseOutCurve))
            ringActive = false
        }
    }

    Box(contentAlignment = Alignment.Center) {
        if (ringActive) {
            Canvas(modifier = Modifier.size(52.dp)) {
                val p = ringProgress.value
                if (p >= 1f) return@Canvas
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
    val checkProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (checked) 200 else BoooqdMotion.exitDuration(200),
            easing = BoooqdMotion.EaseOutCurve,
        ),
        label = "checkbox_draw",
    )
    val checkPath = remember { Path() }
    val trimmedCheckPath = remember { Path() }
    val checkMeasure = remember { PathMeasure() }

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
                val checkProgress = checkProgressState.value
                if (checkProgress > 0.01f) {
                    checkPath.reset()
                    checkPath.moveTo(size.width * 0.24f, size.height * 0.52f)
                    checkPath.lineTo(size.width * 0.44f, size.height * 0.72f)
                    checkPath.lineTo(size.width * 0.78f, size.height * 0.30f)
                    trimmedCheckPath.reset()
                    checkMeasure.setPath(checkPath, false)
                    checkMeasure.getSegment(0f, checkMeasure.length * checkProgress, trimmedCheckPath, true)
                    drawPath(
                        path = trimmedCheckPath,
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
 * Motion #5: Stretch moving knobs 12% during switch toggle transition (zero per-frame recomposition).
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
    val thumbProgressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = BoooqdMotion.moveTween(190),
        label = "stretch_switch_pos",
    )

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
                .size(22.dp)
                .graphicsLayer {
                    val p = thumbProgressState.value
                    val midMotion = 1f - abs(p * 2f - 1f)
                    translationX = 22.dp.toPx() * p
                    scaleX = 1f + (BoooqdMotion.KnobMovingStretchX - 1f) * midMotion
                    scaleY = 1f - (1f - BoooqdMotion.KnobMovingSquishY) * midMotion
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
    val chevronRotState = animateFloatAsState(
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
                        .graphicsLayer { rotationZ = chevronRotState.value },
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
            borderColor = if (isSuccess) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            },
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
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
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
    val expandFractionState = animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = if (expanded) BoooqdMotion.playfulSpring() else BoooqdMotion.exitTween(200),
        label = "gooey_expand",
    )
    val plusRotState = animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = BoooqdMotion.moveTween(190),
        label = "gooey_plus_rot",
    )
    val showBridge by remember { derivedStateOf { expandFractionState.value > 0.05f } }
    val bridgePath = remember { Path() }

    Box(
        contentAlignment = Alignment.BottomEnd,
        modifier = modifier,
    ) {
        // Liquid metaball tether bridge drawn behind stacked pills during expansion
        if (showBridge && actions.isNotEmpty()) {
            Canvas(
                modifier = Modifier
                    .width(56.dp)
                    .height((56 + actions.size * 52).dp)
                    .align(Alignment.BottomEnd),
            ) {
                val expandFraction = expandFractionState.value
                val centerX = size.width - 28.dp.toPx()
                val bottomY = size.height - 28.dp.toPx()
                val topY = bottomY - (expandFraction * (actions.size * 48.dp.toPx()))
                val waist = 10.dp.toPx() * (1f - expandFraction * 0.45f)
                bridgePath.reset()
                bridgePath.moveTo(centerX - 16.dp.toPx(), bottomY)
                bridgePath.quadraticTo(centerX - waist, (bottomY + topY) * 0.5f, centerX - 10.dp.toPx(), topY)
                bridgePath.lineTo(centerX + 10.dp.toPx(), topY)
                bridgePath.quadraticTo(centerX + waist, (bottomY + topY) * 0.5f, centerX + 16.dp.toPx(), bottomY)
                bridgePath.close()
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
                            .graphicsLayer { rotationZ = plusRotState.value },
                    )
                }
            }
        }
    }
}

/**
 * Upright Hero Poster Deck with pure one-way buttery fade transition (no head/3D tilt).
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

    var swipeDeltaX by remember { mutableFloatStateOf(0f) }

    val total = books.size
    val safeActiveIndex = activeIndex.coerceIn(0, books.lastIndex)
    val activeBook = books[safeActiveIndex]

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(312.dp)
            .clipToBounds()
            .pointerInput(total, safeActiveIndex) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeDeltaX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        swipeDeltaX += dragAmount
                    },
                    onDragEnd = {
                        when {
                            swipeDeltaX <= -54f && total > 1 -> onChangeIndex(safeActiveIndex + 1)
                            swipeDeltaX >= 54f && total > 1 -> onChangeIndex(safeActiveIndex - 1)
                        }
                        swipeDeltaX = 0f
                    },
                    onDragCancel = { swipeDeltaX = 0f },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = activeBook.coverUrl,
            animationSpec = tween(durationMillis = 620, easing = BoooqdMotion.SilkyDecelCurve),
            label = "hero_ambient_crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { coverUrl ->
            if (!coverUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val ambientReq = remember(coverUrl, context) {
                    ImageRequest.Builder(context)
                        .data(coverUrl)
                        .size(160, 240)
                        .precision(Precision.INEXACT)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = ambientReq,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = if (glass.isDark) 0.14f else 0.08f },
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to bgColor,
                        0.18f to bgColor.copy(alpha = 0.24f),
                        0.50f to Color.Transparent,
                        0.84f to bgColor.copy(alpha = 0.30f),
                        1f to bgColor,
                    ),
                ),
        )

        AnimatedContent(
            targetState = safeActiveIndex,
            transitionSpec = { BoooqdMotion.heroButterDissolve() },
            contentAlignment = Alignment.Center,
            label = "hero_butter_fade_deck",
            modifier = Modifier.fillMaxSize(),
        ) { stateIdx ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                books.forEachIndexed { idx, posterBook ->
                    var rel = idx - stateIdx
                    if (total > 2) {
                        if (rel > total / 2) rel -= total
                        if (rel < -total / 2) rel += total
                    }
                    val absRel = abs(rel)
                    if (absRel <= 2) {
                        val isCenter = rel == 0
                        val isCurrentDeck = stateIdx == safeActiveIndex
                        val baseScale = when (absRel) {
                            0 -> 1.0f
                            1 -> 0.82f
                            else -> 0.66f
                        }
                        val baseAlpha = when (absRel) {
                            0 -> 1.0f
                            1 -> 0.84f
                            else -> 0.44f
                        }

                        Box(
                            modifier = Modifier
                                .zIndex(if (isCenter) 30f else if (absRel == 1) 20f else 10f)
                                .graphicsLayer {
                                    translationX = rel * 124f * density
                                    translationY = if (isCenter) 0f else absRel * 10f
                                    scaleX = baseScale
                                    scaleY = baseScale
                                    alpha = baseAlpha
                                }
                                .width(184.dp)
                                .clickable {
                                    if (isCenter) onSelectBook(posterBook) else onChangeIndex(idx)
                                }
                                .testTag(
                                    when {
                                        isCenter && isCurrentDeck -> "hero_center_poster"
                                        isCurrentDeck -> "hero_side_poster_$idx"
                                        else -> "hero_exiting_poster_${stateIdx}_$idx"
                                    },
                                ),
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
    }
}
