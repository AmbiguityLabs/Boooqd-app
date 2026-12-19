package com.example.openshelf.ui.components

import android.graphics.PathMeasure
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.openshelf.ui.theme.LocalBoooqdMotionPolicy
import com.example.ui.theme.MonoFontFamily

@Immutable
private data class NumberFlowParts(
    val prefix: String,
    val body: String,
    val suffix: String,
)

private fun splitNumberFlowText(raw: String, explicitPrefix: String?, explicitSuffix: String?): NumberFlowParts {
    if (explicitPrefix != null || explicitSuffix != null) {
        return NumberFlowParts(
            prefix = explicitPrefix.orEmpty(),
            body = raw,
            suffix = explicitSuffix.orEmpty(),
        )
    }
    // Auto-extract common trailing numeric suffixes (e.g., "120+" -> body "120", suffix "+")
    val trimmed = raw.trimEnd()
    val suffixStart = trimmed.indexOfLast { it.isDigit() || it in '০'..'৯' }
    return if (suffixStart in 0 until trimmed.lastIndex) {
        val tail = trimmed.substring(suffixStart + 1)
        if (tail.length <= 3 && tail.all { it in setOf('+', '%', '×', 'x', 'K', 'M', 'k', 'm') }) {
            NumberFlowParts(
                prefix = "",
                body = trimmed.substring(0, suffixStart + 1),
                suffix = tail,
            )
        } else {
            NumberFlowParts(prefix = "", body = raw, suffix = "")
        }
    } else {
        NumberFlowParts(prefix = "", body = raw, suffix = "")
    }
}

private fun parseComparableNumber(value: String): Double? {
    val normalized = buildString(value.length) {
        for (ch in value) {
            when (ch) {
                in '0'..'9' -> append(ch)
                in '০'..'৯' -> append(('0'.code + (ch.code - '০'.code)).toChar())
                '.', '-' -> append(ch)
            }
        }
    }
    return normalized.toDoubleOrNull()
}

private fun isDigitChar(ch: Char): Boolean = (ch in '0'..'9') || (ch in '০'..'৯')

/**
 * Native Jetpack Compose port of NumberFlow (https://number-flow.barvian.me/):
 * - Per-digit vertical odometer spin with directional awareness (rolls up on increase, down on decrease)
 * - Unchanged digits stay completely steady (zero distracting full-string flash)
 * - Tabular numerals (`tnum`) prevent horizontal layout jitter
 * - Styled `prefix` and `suffix` parts matching:
 *   `margin-left: .0625em; font-weight: normal; font-size: 0.75em; color: var(--muted);`
 */
@Composable
fun NumberFlowText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.labelMedium,
    color: Color = LocalContentColor.current,
    prefix: String? = null,
    suffix: String? = null,
    suffixColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    useMonoTabular: Boolean = true,
) {
    val motionPolicy = LocalBoooqdMotionPolicy.current
    val parts = remember(text, prefix, suffix) {
        splitNumberFlowText(raw = text, explicitPrefix = prefix, explicitSuffix = suffix)
    }

    val numericValue = remember(parts.body) { parseComparableNumber(parts.body) }
    var lastNumeric by remember { mutableDoubleStateOf(numericValue ?: 0.0) }
    var rollingUp by remember { mutableStateOf(true) }

    if (numericValue != null && numericValue != lastNumeric) {
        rollingUp = numericValue > lastNumeric
    }
    LaunchedEffect(numericValue) {
        if (numericValue != null) {
            lastNumeric = numericValue
        }
    }

    val baseStyle = remember(style, useMonoTabular) {
        if (useMonoTabular) {
            style.copy(
                fontFamily = style.fontFamily ?: MonoFontFamily,
                fontFeatureSettings = "tnum",
            )
        } else {
            style.copy(fontFeatureSettings = "tnum")
        }
    }

    val baseFontSizeSp = if (baseStyle.fontSize.value.isFinite() && baseStyle.fontSize.value > 0f) {
        baseStyle.fontSize.value
    } else {
        14f
    }
    val density = LocalDensity.current
    val suffixStartPadding = with(density) { (baseFontSizeSp * 0.0625f).sp.toDp() }
    val suffixStyle = remember(baseStyle, baseFontSizeSp) {
        baseStyle.copy(
            fontSize = (baseFontSizeSp * 0.75f).sp,
            fontWeight = FontWeight.Normal,
        )
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        if (parts.prefix.isNotEmpty()) {
            Text(
                text = parts.prefix,
                style = suffixStyle,
                color = suffixColor,
                maxLines = 1,
                softWrap = false,
            )
        }

        // Right-align digit slots so place values match accurately as length grows (e.g., 9 -> 10)
        val body = parts.body
        for (idx in body.indices) {
            val ch = body[idx]
            val slotKey = body.length - 1 - idx
            if (isDigitChar(ch) && !motionPolicy.reducedMotion) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.clipToBounds(),
                ) {
                    AnimatedContent(
                        targetState = ch,
                        transitionSpec = {
                            val dir = if (rollingUp) 1 else -1
                            (slideInVertically(
                                initialOffsetY = { h -> dir * h },
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                            ) + fadeIn(tween(150))).togetherWith(
                                slideOutVertically(
                                    targetOffsetY = { h -> -dir * h },
                                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f),
                                ) + fadeOut(tween(120)),
                            )
                        },
                        label = "number_flow_digit_$slotKey",
                    ) { digit ->
                        Text(
                            text = digit.toString(),
                            style = baseStyle,
                            color = color,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else {
                Text(
                    text = ch.toString(),
                    style = baseStyle,
                    color = color,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        if (parts.suffix.isNotEmpty()) {
            Text(
                text = parts.suffix,
                style = suffixStyle,
                color = suffixColor,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = suffixStartPadding),
            )
        }
    }
}

/**
 * Native Jetpack Compose port of Magic UI Border Beam:
 * Draws a sleek animated beam of light traveling smoothly along the exact rounded border
 * perimeter using a lightweight PathMeasure segment stroke (no heavy offscreen compositing).
 * Automatically hides when reduced motion is enabled (`motion-reduce:hidden`).
 */
@Composable
fun BorderBeam(
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    durationMillis: Int = 6000,
    delayMillis: Int = 0,
    colorFrom: Color = Color(0xFFFFAA40),
    colorTo: Color = Color(0xFF9C40FF),
    reverse: Boolean = false,
    initialOffset: Float = 0f,
    borderWidth: Dp = 1.dp,
    cornerRadius: Dp = 22.dp,
) {
    val motionPolicy = LocalBoooqdMotionPolicy.current
    if (motionPolicy.reducedMotion || !motionPolicy.allowDecorativeEffects) {
        return
    }

    val safeStart = initialOffset.coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "border_beam")
    val progress by transition.animateFloat(
        initialValue = if (reverse) 1f - safeStart else safeStart,
        targetValue = if (reverse) -safeStart else 1f + safeStart,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = durationMillis.coerceAtLeast(1000),
                delayMillis = delayMillis.coerceAtLeast(0),
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "border_beam_progress",
    )

    val outlinePath = remember { Path() }
    val segmentPath = remember { android.graphics.Path() }
    val pathMeasure = remember { PathMeasure() }

    Box(
        modifier = modifier.drawWithContent {
            drawContent()
            val strokePx = borderWidth.toPx().coerceAtLeast(0.5f)
            val inset = strokePx / 2f
            val rPx = cornerRadius.toPx().coerceIn(0f, minOf(size.toPx(), this.size.width / 2f, this.size.height / 2f))
            val w = this.size.width
            val h = this.size.height
            if (w <= strokePx * 2f || h <= strokePx * 2f) return@drawWithContent

            outlinePath.reset()
            outlinePath.asAndroidPath().addRoundRect(
                inset,
                inset,
                w - inset,
                h - inset,
                rPx,
                rPx,
                android.graphics.Path.Direction.CW,
            )

            pathMeasure.setPath(outlinePath.asAndroidPath(), true)
            val totalLen = pathMeasure.length
            if (totalLen <= 0f) return@drawWithContent

            // Beam length scales proportionally to `size` while never exceeding 45% of perimeter
            val beamLen = minOf(size.toPx() * 2.4f, totalLen * 0.42f).coerceAtLeast(strokePx * 4f)
            val normalized = ((progress % 1f) + 1f) % 1f
            val headDist = normalized * totalLen

            // Multi-stop smooth fading comet trail using 10 lightweight sub-segments
            val steps = 10
            val stepLen = beamLen / steps
            val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
            for (i in 0 until steps) {
                val frac = (i + 1).toFloat() / steps.toFloat() // 0 -> tail, 1 -> bright head
                val segEndDist = if (reverse) {
                    headDist + (steps - i) * stepLen
                } else {
                    headDist - (steps - 1 - i) * stepLen
                }
                val segStartDist = segEndDist - stepLen
                val wrappedStart = ((segStartDist % totalLen) + totalLen) % totalLen
                val wrappedEnd = ((segEndDist % totalLen) + totalLen) % totalLen

                val segColor = lerp(colorTo, colorFrom, frac).copy(alpha = frac * frac * 0.95f)

                if (wrappedStart <= wrappedEnd) {
                    segmentPath.reset()
                    if (pathMeasure.getSegment(wrappedStart, wrappedEnd, segmentPath, true)) {
                        drawPath(segmentPath.asComposePath(), color = segColor, style = stroke)
                    }
                } else {
                    segmentPath.reset()
                    if (pathMeasure.getSegment(wrappedStart, totalLen, segmentPath, true)) {
                        drawPath(segmentPath.asComposePath(), color = segColor, style = stroke)
                    }
                    segmentPath.reset()
                    if (pathMeasure.getSegment(0f, wrappedEnd, segmentPath, true)) {
                        drawPath(segmentPath.asComposePath(), color = segColor, style = stroke)
                    }
                }
            }
        },
    )
}
