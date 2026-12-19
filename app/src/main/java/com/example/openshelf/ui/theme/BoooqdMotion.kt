package com.example.openshelf.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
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
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * boooqd Interaction & Motion Token System implementing all 20 animation principles:
 * 1. Ease-out for entrances (`EaseOutCurve`)
 * 2. Dropdowns at 150-250ms (`DropdownDurationMs = 200ms`)
 * 3. Stagger list rows by 30ms (`StaggerRowStepMs = 30ms`)
 * 4. Scale to 0.97 on press (`PressScaleFactor = 0.97f`)
 * 5. Stretch moving knobs 12% (`KnobMovingStretchX = 1.12f`)
 * 6. Stagger as details settle (`DetailSettleStepMs = 45ms`)
 * 7. Arcs for object movement (`quadraticArcOffset`)
 * 8. Pulse to confirm success (`SuccessPulseScale = 1.08f`)
 * 9. Ease-in-out for moves (`EaseInOutCurve`)
 * 10. Start popovers at 0.95 (`PopoverInitialScale = 0.95f`)
 * 11/12. Enter from & exit to trigger (`TransformOrigin`)
 * 13. No bounce on everyday UI (`DampingRatioNoBouncy` / ease curves; `playfulSpring` strictly for playful accents)
 * 14. Don't tween while held (direct 1:1 tracking helpers)
 * 15. Make exits 20% shorter (`exitDuration(enterMs)`)
 * 16. Overlap old & new states (0ms gap concurrent transitions)
 * 17/18. Masks for reveals & crossfade+blur helpers
 * 19. Rubber band past bounds (`rubberBandOffset`)
 * 20. Shared layoutId key namespace (`BoooqdSharedKeys`)
 */
object BoooqdMotion {
    // 1 & 9. Primary Curves
    val EaseOutCurve = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val SilkyDecelCurve = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
    val EaseInOutCurve = CubicBezierEasing(0.45f, 0f, 0.55f, 1f)
    val EmphasizedDecelerateEasing = EaseOutCurve
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.32f, 0f, 0.67f, 0.25f)
    val StandardEasing = EaseInOutCurve

    // 2, 3, 4, 5, 6, 8, 10, 15. Numeric Constants
    const val DropdownEnterMs = 260
    const val PanelEnterMs = 280
    const val OverlayEnterMs = 380
    const val SheetEnterMs = 420
    const val DrawerEnterMs = 420
    const val FeedbackMs = 150
    const val StaggerRowStepMs = 30
    const val DetailSettleStepMs = 45

    const val PressScaleFactor = 0.97f
    const val PopoverInitialScale = 0.95f
    const val KnobMovingStretchX = 1.12f
    const val KnobMovingSquishY = 0.93f
    const val SuccessPulseScale = 1.08f

    // 15. Exits are always 20% shorter than corresponding entrances
    fun exitDuration(enterMs: Int): Int = (enterMs * 0.8f).toInt().coerceAtLeast(60)

    fun <T> entranceTween(
        durationMillis: Int = PanelEnterMs,
        delayMillis: Int = 0,
    ): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        delayMillis = delayMillis,
        easing = EaseOutCurve,
    )

    fun <T> silkyEnterTween(
        durationMillis: Int = SheetEnterMs,
        delayMillis: Int = 0,
    ): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        delayMillis = delayMillis,
        easing = SilkyDecelCurve,
    )

    fun <T> silkyExitTween(
        enterDurationMillis: Int = SheetEnterMs,
    ): TweenSpec<T> = tween(
        durationMillis = exitDuration(enterDurationMillis),
        easing = EaseInOutCurve,
    )

    fun <T> exitTween(
        enterDurationMillis: Int = PanelEnterMs,
    ): TweenSpec<T> = tween(
        durationMillis = exitDuration(enterDurationMillis),
        easing = EmphasizedAccelerateEasing,
    )

    fun <T> moveTween(
        durationMillis: Int = 240,
    ): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        easing = EaseInOutCurve,
    )

    // 13. Everyday UI uses zero-bounce settling; `playfulSpring` is reserved for card stack & celebration pops
    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> effectsSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun <T> playfulSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.68f,
        stiffness = Spring.StiffnessMediumLow,
    )

    // 16. Overlap old & new states seamlessly
    fun fadeThrough(): ContentTransform =
        (fadeIn(
            animationSpec = tween(
                durationMillis = 240,
                easing = SilkyDecelCurve,
            ),
        ) + scaleIn(
            initialScale = PopoverInitialScale,
            animationSpec = tween(
                durationMillis = 240,
                easing = SilkyDecelCurve,
            ),
        )).togetherWith(
            fadeOut(
                animationSpec = tween(
                    durationMillis = exitDuration(240),
                    easing = EmphasizedAccelerateEasing,
                ),
            ) + scaleOut(
                targetScale = 0.98f,
                animationSpec = tween(
                    durationMillis = exitDuration(240),
                    easing = EmphasizedAccelerateEasing,
                ),
            ),
        )

    /**
     * Pure one-way silky fade-out / fade-in dissolve for homepage hero books (no tilt, no scale, no shifting).
     */
    fun heroButterDissolve(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(
            animationSpec = tween(
                durationMillis = 520,
                easing = SilkyDecelCurve,
            ),
        ),
        initialContentExit = fadeOut(
            animationSpec = tween(
                durationMillis = 420,
                easing = EaseInOutCurve,
            ),
        ),
        sizeTransform = SizeTransform(clip = false),
    )

    // 2, 10, 11, 12, 15. Trigger-anchored popover/dropdown morph (slow silky glide, zero abrupt pop)
    fun dropdownEnter(origin: TransformOrigin = TransformOrigin(1f, 1f)): EnterTransition =
        fadeIn(tween(durationMillis = DropdownEnterMs, easing = SilkyDecelCurve)) +
            scaleIn(
                initialScale = 0.96f,
                transformOrigin = origin,
                animationSpec = tween(durationMillis = DropdownEnterMs, easing = SilkyDecelCurve),
            )

    fun dropdownExit(origin: TransformOrigin = TransformOrigin(1f, 1f)): ExitTransition {
        val outMs = exitDuration(DropdownEnterMs)
        return fadeOut(tween(durationMillis = outMs, easing = EaseInOutCurve)) +
            scaleOut(
                targetScale = 0.96f,
                transformOrigin = origin,
                animationSpec = tween(durationMillis = outMs, easing = EaseInOutCurve),
            )
    }

    fun expandPanelEnter(): EnterTransition =
        fadeIn(tween(durationMillis = PanelEnterMs, easing = SilkyDecelCurve)) +
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = tween(durationMillis = PanelEnterMs, easing = SilkyDecelCurve),
            )

    fun collapsePanelExit(): ExitTransition {
        val outMs = exitDuration(PanelEnterMs)
        return fadeOut(tween(durationMillis = outMs, easing = EaseInOutCurve)) +
            shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = tween(durationMillis = outMs, easing = EaseInOutCurve),
            )
    }

    fun overlayEnter(): EnterTransition =
        fadeIn(tween(durationMillis = OverlayEnterMs, easing = SilkyDecelCurve)) +
            slideInVertically(
                initialOffsetY = { (it * 0.08f).toInt() },
                animationSpec = tween(durationMillis = OverlayEnterMs, easing = SilkyDecelCurve),
            ) +
            scaleIn(
                initialScale = 0.975f,
                animationSpec = tween(durationMillis = OverlayEnterMs, easing = SilkyDecelCurve),
            )

    fun overlayExit(): ExitTransition {
        val outMs = exitDuration(OverlayEnterMs)
        return fadeOut(tween(durationMillis = outMs, easing = EaseInOutCurve)) +
            slideOutVertically(
                targetOffsetY = { (it * 0.06f).toInt() },
                animationSpec = tween(durationMillis = outMs, easing = EaseInOutCurve),
            )
    }

    fun fabEnter(): EnterTransition =
        fadeIn(tween(durationMillis = 180, easing = EaseOutCurve)) +
            scaleIn(
                initialScale = PopoverInitialScale,
                transformOrigin = TransformOrigin(0.5f, 1f),
                animationSpec = tween(durationMillis = 180, easing = EaseOutCurve),
            )

    fun fabExit(): ExitTransition {
        val outMs = exitDuration(180)
        return fadeOut(tween(durationMillis = outMs, easing = EmphasizedAccelerateEasing)) +
            scaleOut(
                targetScale = PopoverInitialScale,
                transformOrigin = TransformOrigin(0.5f, 1f),
                animationSpec = tween(durationMillis = outMs, easing = EmphasizedAccelerateEasing),
            )
    }

    // 7. Quadratic Bezier arc interpolation for moving objects along curved paths
    fun quadraticArcOffset(
        fraction: Float,
        start: Offset,
        end: Offset,
        arcLiftPx: Float,
    ): Offset {
        val t = fraction.coerceIn(0f, 1f)
        val u = 1f - t
        val control = Offset(
            x = (start.x + end.x) * 0.5f,
            y = minOf(start.y, end.y) - abs(arcLiftPx),
        )
        return Offset(
            x = u * u * start.x + 2f * u * t * control.x + t * t * end.x,
            y = u * u * start.y + 2f * u * t * control.y + t * t * end.y,
        )
    }

    // 19. Hyperbolic rubber-band resistance past bounds
    fun rubberBandOffset(
        overscrollPx: Float,
        maxPullPx: Float,
        resistance: Float = 0.55f,
    ): Float {
        if (overscrollPx == 0f || maxPullPx <= 0f) return 0f
        val d = abs(overscrollPx)
        val damped = (d * resistance * maxPullPx) / (maxPullPx + d * resistance)
        return if (overscrollPx >= 0f) damped else -damped
    }
}

// 20. Shared element layoutId keys
object BoooqdSharedKeys {
    fun bookCover(bookId: String): String = "shared_cover_$bookId"
    fun bookTitle(bookId: String): String = "shared_title_$bookId"
    const val THUMB_SEARCH_SHELL = "shared_thumb_search_shell"
}

/**
 * 4. Press-to-0.97 scale feedback modifier built on zero-allocation `Modifier.Node`.
 * Reads animated scale strictly inside `placeWithLayer` (zero recomposition and zero relayout per frame)
 * and honors `LocalBoooqdMotionPolicy`.
 */
fun Modifier.boooqdPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = BoooqdMotion.PressScaleFactor,
): Modifier = this then BoooqdPressScaleElement(
    interactionSource = interactionSource,
    pressedScale = pressedScale,
)

private data class BoooqdPressScaleElement(
    val interactionSource: InteractionSource,
    val pressedScale: Float,
) : ModifierNodeElement<BoooqdPressScaleNode>() {
    override fun create(): BoooqdPressScaleNode = BoooqdPressScaleNode(interactionSource, pressedScale)

    override fun update(node: BoooqdPressScaleNode) {
        node.updateParams(interactionSource, pressedScale)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdPressScale"
        properties["pressedScale"] = pressedScale
    }
}

private class BoooqdPressScaleNode(
    private var interactionSource: InteractionSource,
    private var pressedScale: Float,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val scaleAnim = Animatable(1f)
    private var collectJob: Job? = null
    private var animJob: Job? = null

    override fun onAttach() {
        startCollecting()
    }

    override fun onDetach() {
        collectJob?.cancel()
        collectJob = null
        animJob?.cancel()
        animJob = null
    }

    fun updateParams(newSource: InteractionSource, newPressedScale: Float) {
        val sourceChanged = interactionSource !== newSource
        interactionSource = newSource
        pressedScale = newPressedScale
        if (sourceChanged && isAttached) {
            startCollecting()
        }
    }

    private fun readMotionPolicy(): BoooqdMotionPolicy =
        if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }

    private fun startCollecting() {
        collectJob?.cancel()
        collectJob = coroutineScope.launch {
            var pressedCount = 0
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> pressedCount++
                    is PressInteraction.Release,
                    is PressInteraction.Cancel,
                    -> pressedCount = (pressedCount - 1).coerceAtLeast(0)
                }
                val pressed = pressedCount > 0
                val target = if (pressed) pressedScale else 1f
                val policy = readMotionPolicy()
                animJob?.cancel()
                animJob = coroutineScope.launch {
                    try {
                        if (policy.reducedMotion) {
                            scaleAnim.snapTo(target)
                        } else {
                            val ms = policy.scaleDuration(if (pressed) 85 else 150)
                            scaleAnim.animateTo(
                                targetValue = target,
                                animationSpec = tween(durationMillis = ms, easing = BoooqdMotion.EaseOutCurve),
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        runCatching { scaleAnim.snapTo(target) }
                    }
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
                val s = scaleAnim.value
                if (s != 1f) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

/**
 * 3 & 6. Smooth staggered row / detail settle entrance (`EaseOutCurve`) using `Modifier.Node`.
 * Reads progress strictly inside `placeWithLayer` (zero per-frame recomposition), skips stagger past
 * the initial visible viewport (index >= 6), and honors `LocalBoooqdMotionPolicy`.
 */
fun Modifier.boooqdStaggeredEntrance(
    index: Int,
    stepMs: Int = BoooqdMotion.StaggerRowStepMs,
    initialOffsetYPx: Float = 14f,
): Modifier {
    if (index >= 6) return this
    return this then BoooqdStaggeredEntranceElement(
        index = index,
        stepMs = stepMs,
        initialOffsetYPx = initialOffsetYPx,
    )
}

private data class BoooqdStaggeredEntranceElement(
    val index: Int,
    val stepMs: Int,
    val initialOffsetYPx: Float,
) : ModifierNodeElement<BoooqdStaggeredEntranceNode>() {
    override fun create(): BoooqdStaggeredEntranceNode = BoooqdStaggeredEntranceNode(
        index = index,
        stepMs = stepMs,
        initialOffsetYPx = initialOffsetYPx,
    )

    override fun update(node: BoooqdStaggeredEntranceNode) {
        node.index = index
        node.stepMs = stepMs
        node.initialOffsetYPx = initialOffsetYPx
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdStaggeredEntrance"
        properties["index"] = index
        properties["stepMs"] = stepMs
        properties["initialOffsetYPx"] = initialOffsetYPx
    }
}

private class BoooqdStaggeredEntranceNode(
    var index: Int,
    var stepMs: Int,
    var initialOffsetYPx: Float,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private val progress = Animatable(0f)
    private var hasAnimated = false
    private var enterJob: Job? = null

    override fun onAttach() {
        if (hasAnimated) return
        hasAnimated = true
        val policy = if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }
        enterJob?.cancel()
        enterJob = coroutineScope.launch {
            try {
                if (policy.reducedMotion) {
                    progress.snapTo(1f)
                } else {
                    val delayMs = index.coerceIn(0, 5) * stepMs.coerceAtMost(24)
                    if (delayMs > 0) delay(delayMs.toLong())
                    progress.animateTo(
                        targetValue = 1f,
                        animationSpec = BoooqdMotion.entranceTween(durationMillis = policy.scaleDuration(190)),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                runCatching { progress.snapTo(1f) }
            }
        }
    }

    override fun onDetach() {
        enterJob?.cancel()
        enterJob = null
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val p = progress.value
                if (p < 0.999f) {
                    alpha = p
                    translationY = (1f - p) * initialOffsetYPx
                }
            }
        }
    }
}

/**
 * Exact After Effects damped bounce expression physics:
 * `amp = .04; freq = 1.8; decay = 3; time_max = 3;`
 * `easeFactor = easeOut(t, 0, time_max, 1, 0);`
 * `value + v * amp * sin(freq * t * 2 * PI) / exp(decay * t) * easeFactor`
 */
object BoooqdBouncePhysics {
    const val AMP: Float = 0.012f
    const val FREQ: Float = 1.15f
    const val DECAY: Float = 4.8f
    const val TIME_MAX: Float = 0.85f
    private const val RISE_TIME_SEC: Float = 0.11f

    fun easeOutFactor(t: Float, timeMax: Float = TIME_MAX): Float {
        if (t <= 0f) return 1f
        if (t >= timeMax) return 0f
        val u = (t / timeMax).coerceIn(0f, 1f)
        // Smooth cubic easeOut from 1 down to 0
        val inv = 1f - u
        return inv * inv * (1f + 2f * u)
    }

    fun oscillation(t: Float, velocityImpulse: Float): Float {
        if (t <= 0f || t >= TIME_MAX) return 0f
        val easeFactor = easeOutFactor(t, TIME_MAX)
        return velocityImpulse *
            AMP *
            sin(FREQ * t * 2f * PI.toFloat()) /
            exp(DECAY * t) *
            easeFactor
    }

    fun evaluatePopScale(
        fromScale: Float,
        targetScale: Float,
        elapsedSec: Float,
        velocityBoost: Float = 0.65f,
    ): Float {
        if (elapsedSec <= 0f) return fromScale
        if (elapsedSec <= RISE_TIME_SEC) {
            val u = (elapsedSec / RISE_TIME_SEC).coerceIn(0f, 1f)
            val smooth = u * u * (3f - 2f * u)
            return fromScale + (targetScale - fromScale) * smooth
        }
        val t = elapsedSec - RISE_TIME_SEC
        val delta = targetScale - fromScale
        val rawVelocity = (if (abs(delta) > 0.001f) delta / RISE_TIME_SEC else 0.25f) * velocityBoost
        return targetScale + oscillation(t = t, velocityImpulse = rawVelocity)
    }
}

/**
 * Smooth iPhone-level frosted glass pop modifier driven by [BoooqdBouncePhysics].
 * Pops cleanly on hover/press/selection (`active = true` or `popTrigger` increment) with
 * zero recompositions (`Modifier.Node` writing scale strictly inside `placeWithLayer`).
 */
fun Modifier.boooqdGlassHoverPop(
    active: Boolean,
    popScale: Float = 1.022f,
    velocityBoost: Float = 0.6f,
    popTrigger: Int = 0,
): Modifier = this then BoooqdGlassHoverPopElement(
    active = active,
    popScale = popScale,
    velocityBoost = velocityBoost,
    popTrigger = popTrigger,
)

private data class BoooqdGlassHoverPopElement(
    val active: Boolean,
    val popScale: Float,
    val velocityBoost: Float,
    val popTrigger: Int,
) : ModifierNodeElement<BoooqdGlassHoverPopNode>() {
    override fun create(): BoooqdGlassHoverPopNode = BoooqdGlassHoverPopNode(
        active = active,
        popScale = popScale,
        velocityBoost = velocityBoost,
        popTrigger = popTrigger,
    )

    override fun update(node: BoooqdGlassHoverPopNode) {
        node.updateState(
            newActive = active,
            newPopScale = popScale,
            newVelocityBoost = velocityBoost,
            newTrigger = popTrigger,
        )
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdGlassHoverPop"
        properties["active"] = active
        properties["popScale"] = popScale
        properties["popTrigger"] = popTrigger
    }
}

private class BoooqdGlassHoverPopNode(
    private var active: Boolean,
    private var popScale: Float,
    private var velocityBoost: Float,
    private var popTrigger: Int,
) : Modifier.Node(), LayoutModifierNode, CompositionLocalConsumerModifierNode {

    private var currentScale: Float = if (active) popScale else 1f
    private val releaseAnim = Animatable(1f)
    private var animJob: Job? = null

    override fun onAttach() {
        if (active) {
            runBounceToTarget(from = 1f, target = popScale)
        }
    }

    override fun onDetach() {
        animJob?.cancel()
        animJob = null
    }

    fun updateState(
        newActive: Boolean,
        newPopScale: Float,
        newVelocityBoost: Float,
        newTrigger: Int,
    ) {
        val activeChanged = newActive != active
        val triggerChanged = newTrigger != popTrigger
        active = newActive
        popScale = newPopScale
        velocityBoost = newVelocityBoost
        popTrigger = newTrigger
        if (!isAttached) return

        when {
            activeChanged && newActive -> runBounceToTarget(from = currentScale, target = popScale)
            activeChanged && !newActive -> runSmoothSettle(from = currentScale, target = 1f)
            triggerChanged -> {
                if (newActive) {
                    runBounceToTarget(from = (currentScale * 0.96f).coerceAtLeast(0.95f), target = popScale)
                } else {
                    runPulsePop()
                }
            }
        }
    }

    private fun readPolicy(): BoooqdMotionPolicy =
        if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }

    private fun runBounceToTarget(from: Float, target: Float) {
        val policy = readPolicy()
        animJob?.cancel()
        if (policy.reducedMotion) {
            currentScale = target
            return
        }
        animJob = coroutineScope.launch {
            try {
                val startNanos = withFrameNanos { it }
                while (isActive) {
                    val now = withFrameNanos { it }
                    val elapsedSec = ((now - startNanos) / 1_000_000_000f).coerceAtLeast(0f)
                    val s = BoooqdBouncePhysics.evaluatePopScale(
                        fromScale = from,
                        targetScale = target,
                        elapsedSec = elapsedSec,
                        velocityBoost = velocityBoost,
                    )
                    currentScale = s
                    if (elapsedSec > 1.35f && abs(s - target) < 0.0004f) {
                        currentScale = target
                        break
                    }
                    if (elapsedSec >= BoooqdBouncePhysics.TIME_MAX + 0.09f) {
                        currentScale = target
                        break
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                currentScale = target
            }
        }
    }

    private fun runPulsePop() {
        val policy = readPolicy()
        animJob?.cancel()
        if (policy.reducedMotion) {
            currentScale = 1f
            return
        }
        animJob = coroutineScope.launch {
            try {
                val peak = popScale
                val pulseStart = withFrameNanos { it }
                while (isActive) {
                    val now = withFrameNanos { it }
                    val elapsedSec = ((now - pulseStart) / 1_000_000_000f).coerceAtLeast(0f)
                    if (elapsedSec < 0.14f) {
                        currentScale = BoooqdBouncePhysics.evaluatePopScale(
                            fromScale = 1f,
                            targetScale = peak,
                            elapsedSec = elapsedSec,
                            velocityBoost = velocityBoost,
                        )
                    } else {
                        // Bounce smoothly down around rest scale 1.0f with AE decay curve
                        val releaseT = elapsedSec - 0.14f
                        val set = BoooqdBouncePhysics.evaluatePopScale(
                            fromScale = currentScale,
                            targetScale = 1f,
                            elapsedSec = releaseT,
                            velocityBoost = velocityBoost * 0.9f,
                        )
                        currentScale = set
                        if (releaseT > 1.25f && abs(set - 1f) < 0.0004f) {
                            currentScale = 1f
                            break
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                currentScale = 1f
            }
        }
    }

    private fun runSmoothSettle(from: Float, target: Float) {
        val policy = readPolicy()
        animJob?.cancel()
        if (policy.reducedMotion) {
            currentScale = target
            return
        }
        animJob = coroutineScope.launch {
            try {
                releaseAnim.snapTo(from)
                val settleMs = policy.scaleDuration(220)
                releaseAnim.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = settleMs, easing = BoooqdMotion.SilkyDecelCurve),
                ) {
                    currentScale = value
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                currentScale = target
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
                val s = currentScale
                if (abs(s - 1f) > 0.0002f) {
                    scaleX = s
                    scaleY = s
                }
            }
        }
    }
}

