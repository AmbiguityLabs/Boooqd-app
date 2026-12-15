package com.example.openshelf.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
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
import androidx.compose.ui.Alignment

/**
 * Standard Google Android Material You (Material 3) Motion System Tokens.
 * Uses official M3 easing curves, spatial/effects spring specs, and fade-through transitions.
 */
object BoooqdMotion {
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)
    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)

    fun <T> spatialSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )

    fun <T> effectsSpring(): SpringSpec<T> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )

    fun fadeThrough(): ContentTransform =
        (fadeIn(
            animationSpec = tween(
                durationMillis = 220,
                delayMillis = 70,
                easing = EmphasizedDecelerateEasing,
            ),
        ) + scaleIn(
            initialScale = 0.96f,
            animationSpec = tween(
                durationMillis = 220,
                delayMillis = 70,
                easing = EmphasizedDecelerateEasing,
            ),
        )).togetherWith(
            fadeOut(
                animationSpec = tween(
                    durationMillis = 90,
                    easing = EmphasizedAccelerateEasing,
                ),
            ),
        )

    fun expandPanelEnter(): EnterTransition =
        fadeIn(tween(durationMillis = 200, easing = EmphasizedDecelerateEasing)) +
            expandVertically(
                expandFrom = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )

    fun collapsePanelExit(): ExitTransition =
        fadeOut(tween(durationMillis = 150, easing = EmphasizedAccelerateEasing)) +
            shrinkVertically(
                shrinkTowards = Alignment.Top,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )

    fun overlayEnter(): EnterTransition =
        fadeIn(tween(durationMillis = 220, easing = EmphasizedDecelerateEasing)) +
            slideInVertically(
                initialOffsetY = { (it * 0.06f).toInt() },
                animationSpec = tween(durationMillis = 260, easing = EmphasizedDecelerateEasing),
            )

    fun overlayExit(): ExitTransition =
        fadeOut(tween(durationMillis = 160, easing = EmphasizedAccelerateEasing)) +
            slideOutVertically(
                targetOffsetY = { (it * 0.05f).toInt() },
                animationSpec = tween(durationMillis = 180, easing = EmphasizedAccelerateEasing),
            )

    fun fabEnter(): EnterTransition =
        fadeIn(tween(durationMillis = 180, easing = EmphasizedDecelerateEasing)) +
            scaleIn(
                initialScale = 0.8f,
                animationSpec = spatialSpring(),
            )

    fun fabExit(): ExitTransition =
        fadeOut(tween(durationMillis = 120, easing = EmphasizedAccelerateEasing)) +
            scaleOut(
                targetScale = 0.8f,
                animationSpec = effectsSpring(),
            )
}
