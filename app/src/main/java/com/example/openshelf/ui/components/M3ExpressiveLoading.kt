package com.example.openshelf.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * Precomputed lookup tables for M3ExpressiveLoadingIndicator (48 vertices x 4 silhouettes)
 * so per-frame drawing performs zero sin/cos/pow calls and zero allocations.
 */
private object M3MorphLut {
    const val STEPS = 48
    val cosTable = FloatArray(STEPS) { i -> cos((2.0 * PI * i) / STEPS).toFloat() }
    val sinTable = FloatArray(STEPS) { i -> sin((2.0 * PI * i) / STEPS).toFloat() }
    val shapeRadii: Array<FloatArray> = Array(4) { shapeIdx ->
        FloatArray(STEPS) { i ->
            val angle = (2.0 * PI * i) / STEPS
            when (shapeIdx) {
                0 -> (1.0 + 0.14 * cos(8.0 * angle)).toFloat()
                1 -> {
                    val c = abs(cos(angle)).pow(3.4)
                    val s = abs(sin(angle)).pow(3.4)
                    ((1.0 / (c + s).pow(1.0 / 3.4)) * 0.92).toFloat()
                }
                2 -> (0.96 + 0.17 * cos(6.0 * angle)).toFloat()
                else -> (0.94 + 0.19 * cos(4.0 * angle)).toFloat()
            }
        }
    }
}

/**
 * Material 3 Expressive morphing-polygon Loading Indicator.
 * All animation states are read strictly inside Canvas draw scope (zero recompositions per frame)
 * using precomputed silhouette LUTs.
 */
@Composable
fun M3ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contained: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "m3_expressive_loading")
    val morphCycleState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "m3_loading_morph",
    )
    val rotationDegState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "m3_loading_rotation",
    )
    val breathScaleState = transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "m3_loading_breath",
    )

    val path = remember { Path() }

    val drawMorphingShape: @Composable (Modifier, Color) -> Unit = { canvasMod, fillColor ->
        Canvas(modifier = canvasMod) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val morphCycle = morphCycleState.value
            val rotationDeg = rotationDegState.value
            val baseRadius = (minOf(w, h) * 0.45f) * breathScaleState.value

            val stage = morphCycle.toInt().coerceIn(0, 3)
            val nextStage = (stage + 1) % 4
            val rawT = (morphCycle - stage).coerceIn(0f, 1f)
            val easedT = (0.5f - 0.5f * cos(PI * rawT)).toFloat()

            val radii0 = M3MorphLut.shapeRadii[stage]
            val radii1 = M3MorphLut.shapeRadii[nextStage]
            val cosT = M3MorphLut.cosTable
            val sinT = M3MorphLut.sinTable

            path.reset()
            for (i in 0 until M3MorphLut.STEPS) {
                val r = baseRadius * (radii0[i] + (radii1[i] - radii0[i]) * easedT)
                val x = cx + r * cosT[i]
                val y = cy + r * sinT[i]
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()

            rotate(degrees = rotationDeg, pivot = Offset(cx, cy)) {
                drawPath(path = path, color = fillColor)
            }
        }
    }

    if (contained) {
        Surface(
            shape = CircleShape,
            color = containerColor,
            modifier = modifier.size(size),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            ) {
                drawMorphingShape(
                    Modifier.size(size * 0.64f),
                    color,
                )
            }
        }
    } else {
        drawMorphingShape(modifier.size(size), color)
    }
}

/**
 * Material 3 Expressive Linear Progress Indicator with gentle wavy active stroke,
 * rounded caps, M3 track gap, and terminal stop dot.
 * Runs the infinite wave transition ONLY when `wavy == true` and reads phase strictly in draw scope.
 */
@Composable
fun M3ExpressiveLinearProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f),
    wavy: Boolean = true,
) {
    val wavePhaseState = if (wavy) {
        val transition = rememberInfiniteTransition(label = "m3_wavy_progress")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1250, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "m3_wave_phase",
        )
    } else {
        null
    }
    val wavePath = remember { Path() }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp),
    ) {
        val p = progress().coerceIn(0f, 1f)
        val strokeW = (size.height * 0.44f).coerceIn(3.dp.toPx(), 5.5.dp.toPx())
        val halfStroke = strokeW * 0.5f
        val startX = halfStroke
        val endX = (size.width - halfStroke).coerceAtLeast(startX + 1f)
        val span = (endX - startX).coerceAtLeast(1f)
        val cy = size.height * 0.5f
        val activeEndX = startX + span * p
        val gapPx = 5.dp.toPx()

        // Remaining track with M3 stop indicator dot
        val trackStart = (activeEndX + gapPx).coerceAtMost(endX)
        if (p < 0.995f && trackStart < endX) {
            drawLine(
                color = trackColor,
                start = Offset(if (p <= 0.01f) startX else trackStart, cy),
                end = Offset(endX, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = color.copy(alpha = 0.72f),
                radius = strokeW * 0.46f,
                center = Offset(endX, cy),
            )
        }

        // Active wavy / rounded fill
        if (p > 0.005f) {
            val amplitude = if (wavy && p < 0.995f) (size.height * 0.22f) else 0f
            val wavelengthPx = 24.dp.toPx()
            if (amplitude <= 0.2f || wavePhaseState == null) {
                drawLine(
                    color = color,
                    start = Offset(startX, cy),
                    end = Offset(activeEndX, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            } else {
                val wavePhase = wavePhaseState.value
                wavePath.reset()
                val step = 4.dp.toPx().coerceAtLeast(3f)
                val edgeFadeSpan = 8.dp.toPx()
                val invWavelengthTwoPi = ((2.0 * PI) / wavelengthPx)
                var x = startX
                var first = true
                while (x <= activeEndX) {
                    val phaseAtX = (x - startX) * invWavelengthTwoPi - wavePhase
                    val edgeFade = minOf(
                        ((x - startX) / edgeFadeSpan).coerceIn(0f, 1f),
                        ((activeEndX - x) / edgeFadeSpan).coerceIn(0f, 1f),
                    )
                    val y = cy + (sin(phaseAtX) * amplitude * edgeFade).toFloat()
                    if (first) {
                        wavePath.moveTo(x, y)
                        first = false
                    } else {
                        wavePath.lineTo(x, y)
                    }
                    x += step
                }
                wavePath.lineTo(activeEndX, cy)
                drawPath(
                    path = wavePath,
                    color = color,
                    style = Stroke(
                        width = strokeW,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}
