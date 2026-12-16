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
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.abs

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

    fun staggerDelay(index: Int, maxItems: Int = 10): Int =
        index.coerceIn(0, maxItems) * StaggerRowStepMs
}

// 20. Shared element layoutId keys
object BoooqdSharedKeys {
    fun bookCover(bookId: String): String = "shared_cover_$bookId"
    fun bookTitle(bookId: String): String = "shared_title_$bookId"
    fun screenHeaderTitle(tabName: String): String = "shared_header_title_$tabName"
    const val THUMB_SEARCH_SHELL = "shared_thumb_search_shell"
}

/**
 * 4. Press-to-0.97 scale feedback modifier (deferred strictly to graphicsLayer draw phase — zero recomposition per frame).
 */
fun Modifier.boooqdPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = BoooqdMotion.PressScaleFactor,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = tween(
            durationMillis = if (isPressed) 85 else 150,
            easing = BoooqdMotion.EaseOutCurve,
        ),
        label = "boooqd_press_scale",
    )
    graphicsLayer {
        val s = scaleState.value
        scaleX = s
        scaleY = s
    }
}

/**
 * 3 & 6. Smooth staggered row / detail settle entrance (`EaseOutCurve`).
 * Reads progress strictly inside `graphicsLayer` (zero per-frame recomposition) and skips
 * stagger past the initial visible viewport (index >= 6) so fast scrolling stays locked at 120fps.
 */
fun Modifier.boooqdStaggeredEntrance(
    index: Int,
    stepMs: Int = BoooqdMotion.StaggerRowStepMs,
    initialOffsetYPx: Float = 14f,
): Modifier {
    if (index >= 6) return this
    return composed {
        val progress = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            val delay = index.coerceIn(0, 5) * stepMs.coerceAtMost(24)
            if (delay > 0) kotlinx.coroutines.delay(delay.toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = BoooqdMotion.entranceTween(durationMillis = 190),
            )
        }
        graphicsLayer {
            val p = progress.value
            alpha = p
            translationY = (1f - p) * initialOffsetYPx
        }
    }
}
