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
 * Material 3 Expressive morphing-polygon Loading Indicator.
 * Smoothly transitions across scalloped, squircle, clover, and bloom silhouettes
 * with continuous orbital rotation and Material 3 color tokens.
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
    val morphCycle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "m3_loading_morph",
    )
    val rotationDeg by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "m3_loading_rotation",
    )
    val breathScale by transition.animateFloat(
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
            val baseRadius = (minOf(w, h) * 0.45f) * breathScale

            val stage = morphCycle.toInt().coerceIn(0, 3)
            val nextStage = (stage + 1) % 4
            val rawT = (morphCycle - stage).coerceIn(0f, 1f)
            // Smooth emphasized settle on each M3 expressive silhouette
            val easedT = (0.5f - 0.5f * cos(PI * rawT)).toFloat()

            fun sampleRadius(angle: Double, shapeIdx: Int): Float {
                return when (shapeIdx) {
                    // 0: 8-lobe scalloped flower
                    0 -> (1.0 + 0.14 * cos(8.0 * angle)).toFloat()
                    // 1: soft rounded squircle (superellipse n=3.4)
                    1 -> {
                        val c = abs(cos(angle)).pow(3.4)
                        val s = abs(sin(angle)).pow(3.4)
                        val r = 1.0 / (c + s).pow(1.0 / 3.4)
                        (r * 0.92).toFloat()
                    }
                    // 2: 6-petal bloom
                    2 -> (0.96 + 0.17 * cos(6.0 * angle)).toFloat()
                    // 3: 4-lobe clover
                    else -> (0.94 + 0.19 * cos(4.0 * angle)).toFloat()
                }
            }

            path.reset()
            val steps = 72
            for (i in 0 until steps) {
                val theta = (2.0 * PI * i) / steps
                val r0 = sampleRadius(theta, stage)
                val r1 = sampleRadius(theta, nextStage)
                val r = baseRadius * (r0 + (r1 - r0) * easedT)
                val x = cx + (r * cos(theta)).toFloat()
                val y = cy + (r * sin(theta)).toFloat()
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
 */
@Composable
fun M3ExpressiveLinearProgress(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f),
    wavy: Boolean = true,
) {
    val transition = rememberInfiniteTransition(label = "m3_wavy_progress")
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "m3_wave_phase",
    )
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
            if (amplitude <= 0.2f) {
                drawLine(
                    color = color,
                    start = Offset(startX, cy),
                    end = Offset(activeEndX, cy),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round,
                )
            } else {
                wavePath.reset()
                val step = 3.dp.toPx().coerceAtLeast(2f)
                var x = startX
                var first = true
                while (x <= activeEndX) {
                    val phaseAtX = ((x - startX) / wavelengthPx) * (2.0 * PI) - wavePhase
                    // Smooth taper near the start & end caps
                    val edgeFade = minOf(
                        ((x - startX) / 8.dp.toPx()).coerceIn(0f, 1f),
                        ((activeEndX - x) / 8.dp.toPx()).coerceIn(0f, 1f),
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
