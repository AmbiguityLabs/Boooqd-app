package com.example.openshelf.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Prism Warp Liquid Glass rendering engine:
 * - API 33+ (`Build.VERSION_CODES.TIRAMISU`): Hardware AGSL `RuntimeShader` synthesizing organic
 *   liquid-caustic refraction waves, RGB spectral prism edge dispersion, and finger-reactive lens
 *   warping without distorting crisp foreground text or covers.
 * - API 24–32 & JVM/Robolectric tests: Graceful Compose gradient & multi-stop chromatic prism
 *   caustic fallback guarded safely with `runCatching`.
 */
@Language("AGSL")
private const val PRISM_WARP_AGSL_SRC = """
    uniform float2 uResolution;
    uniform float uTime;
    uniform float2 uPointer;
    uniform float uEnergy;
    uniform float uPrismStrength;
    uniform float uIsDark;
    uniform float4 uPrimary;
    uniform float4 uCyan;
    uniform float4 uViolet;
    uniform float4 uAmber;

    float waveField(float2 p, float t) {
        float w1 = sin(p.x * 4.4 + t * 1.1 + cos(p.y * 3.1 - t * 0.7));
        float w2 = cos(p.y * 5.2 - t * 0.9 + sin(p.x * 2.8 + t * 0.55));
        return (w1 + w2) * 0.5;
    }

    half4 main(float2 fragCoord) {
        float2 res = max(uResolution, float2(1.0, 1.0));
        float2 uv = fragCoord / res;
        float aspect = res.x / res.y;

        // Normalized aspect-corrected coordinates around touch focal point
        float2 p = float2((uv.x - 0.5) * aspect, uv.y - 0.5);
        float2 ptr = float2((uPointer.x - 0.5) * aspect, uPointer.y - 0.5);
        float2 dPtr = p - ptr;
        float dist = length(dPtr) + 0.0001;

        // Organic liquid warp displacement + touch lens bulge
        float ripple = sin(dist * 14.0 - uTime * 3.8) * exp(-dist * 3.2) * (0.04 + 0.14 * uEnergy);
        float2 warpOffset = float2(
            waveField(uv + float2(0.0, uTime * 0.04), uTime) * 0.032,
            waveField(uv.yx + float2(uTime * 0.03, 0.0), -uTime) * 0.032
        ) + (dPtr / dist) * ripple;

        float2 warpedUv = uv + warpOffset;

        // Chromatic RGB channel separation across the warped caustic field
        float causticR = waveField(warpedUv + float2(0.024, -0.012), uTime * 1.08);
        float causticG = waveField(warpedUv, uTime);
        float causticB = waveField(warpedUv - float2(0.024, 0.014), uTime * 0.94);

        float ribR = smoothstep(0.18, 0.95, causticR * 0.5 + 0.5);
        float ribG = smoothstep(0.22, 0.95, causticG * 0.5 + 0.5);
        float ribB = smoothstep(0.18, 0.95, causticB * 0.5 + 0.5);

        // Edge bevel factor for prism spectral refraction around glass rims
        float edgeDist = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
        float edgeFactor = smoothstep(0.32, 0.0, edgeDist);

        // Diagonal prism sweep along top-left -> bottom-right crystal bevel
        float sweep = smoothstep(0.25, 0.85, sin((warpedUv.x * 1.35 + warpedUv.y * 0.85) * 4.2 + uTime * 0.65) * 0.5 + 0.5);

        half3 spectral =
            uCyan.rgb * half(ribB * (0.48 + 0.45 * edgeFactor)) +
            uViolet.rgb * half(ribR * (0.38 + 0.48 * edgeFactor)) +
            uPrimary.rgb * half(ribG * 0.55) +
            uAmber.rgb * half(sweep * (0.28 + 0.42 * edgeFactor));

        // Crisp liquid top-edge specular meniscus + finger-tracking lens flare
        float topMeniscus = exp(-uv.y * 8.5) * (0.42 + 0.35 * sweep);
        float touchLensGlow = exp(-dist * 4.2) * (0.14 + 0.52 * uEnergy);

        float baseAlpha = (uIsDark > 0.5 ? 0.14 : 0.12) * uPrismStrength;
        float causticAlpha = (ribG * 0.08 + edgeFactor * 0.16 + sweep * 0.09) * uPrismStrength;
        float glowAlpha = (topMeniscus * 0.24 + touchLensGlow * 0.28) * uPrismStrength;

        half3 lit = spectral * half(0.75 + 0.35 * uIsDark) + half3(1.0) * half(topMeniscus * 0.72 + touchLensGlow * 0.58);
        float outAlpha = clamp(baseAlpha + causticAlpha + glowAlpha, 0.0, 0.58);
        return half4(lit * half(outAlpha), half(outAlpha));
    }
"""

private object PrismRuntimeShaderBridge {
    val supported: Boolean by lazy {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            false
        } else {
            runCatching {
                RuntimeShader(PRISM_WARP_AGSL_SRC)
                true
            }.getOrDefault(false)
        }
    }

    fun createShaderOrNull(): Any? {
        if (!supported || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching { RuntimeShader(PRISM_WARP_AGSL_SRC) }.getOrNull()
    }
}

@Stable
class PrismWarpTouchState {
    var pointerNorm by mutableStateOf(Offset(0.5f, 0.32f))
    val pressEnergy = Animatable(0f)
}

@Composable
fun rememberPrismWarpPhase(animated: Boolean): State<Float> {
    if (!animated) {
        return remember { mutableStateOf(0.85f) }
    }
    val transition = rememberInfiniteTransition(label = "prism_warp_ambient")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "prism_warp_phase",
    )
}

/**
 * Tracks touch contact without consuming gestures so clicking, swiping, or scrubbing
 * produces an immediate 1:1 optical liquid lens warp around the user's finger.
 */
fun Modifier.prismPointerWarp(
    touchState: PrismWarpTouchState,
    enabled: Boolean = true,
): Modifier = composed {
    if (!enabled) return@composed this
    val scope = rememberCoroutineScope()
    pointerInput(touchState, enabled) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val active = event.changes.firstOrNull { it.pressed }
                if (active != null) {
                    val w = size.width.toFloat().coerceAtLeast(1f)
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    touchState.pointerNorm = Offset(
                        x = (active.position.x / w).coerceIn(0f, 1f),
                        y = (active.position.y / h).coerceIn(0f, 1f),
                    )
                    scope.launch {
                        if (touchState.pressEnergy.value < 0.9f) {
                            touchState.pressEnergy.animateTo(1f, tween(110))
                        }
                    }
                } else if (touchState.pressEnergy.value > 0.01f) {
                    scope.launch {
                        touchState.pressEnergy.animateTo(0f, tween(340))
                    }
                }
            }
        }
    }
}

@Composable
fun boooqdPrismBorderStroke(
    glass: BoooqdGlassTokens = LocalBoooqdGlass.current,
    primaryAccent: Color,
    width: Dp = 1.dp,
): BorderStroke = BorderStroke(
    width = width,
    brush = Brush.linearGradient(
        colors = listOf(
            glass.topHighlight,
            glass.prismCyan.copy(alpha = if (glass.isDark) 0.56f else 0.42f),
            primaryAccent.copy(alpha = if (glass.isDark) 0.36f else 0.24f),
            glass.prismViolet.copy(alpha = if (glass.isDark) 0.52f else 0.36f),
            glass.border,
        ),
        start = Offset.Zero,
        end = Offset(900f, 420f),
    ),
)

internal fun DrawScope.drawPrismWarpGlassInterior(
    glass: BoooqdGlassTokens,
    primaryColor: Color,
    phaseRad: Float,
    touchState: PrismWarpTouchState,
    prismStrength: Float,
    cachedShader: Any?,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f || prismStrength <= 0.01f) return

    val energy = touchState.pressEnergy.value
    val pointer = touchState.pointerNorm

    val drewAgsl = if (
        cachedShader != null &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    ) {
        runCatching {
            val shader = cachedShader as RuntimeShader
            shader.setFloatUniform("uResolution", w, h)
            shader.setFloatUniform("uTime", phaseRad + energy * 1.4f)
            shader.setFloatUniform("uPointer", pointer.x, pointer.y)
            shader.setFloatUniform("uEnergy", energy)
            shader.setFloatUniform("uPrismStrength", prismStrength)
            shader.setFloatUniform("uIsDark", if (glass.isDark) 1f else 0f)
            shader.setFloatUniform(
                "uPrimary",
                primaryColor.red,
                primaryColor.green,
                primaryColor.blue,
                1f,
            )
            shader.setFloatUniform(
                "uCyan",
                glass.prismCyan.red,
                glass.prismCyan.green,
                glass.prismCyan.blue,
                1f,
            )
            shader.setFloatUniform(
                "uViolet",
                glass.prismViolet.red,
                glass.prismViolet.green,
                glass.prismViolet.blue,
                1f,
            )
            shader.setFloatUniform(
                "uAmber",
                glass.prismAmber.red,
                glass.prismAmber.green,
                glass.prismAmber.blue,
                1f,
            )
            drawRect(brush = ShaderBrush(shader))
            true
        }.getOrDefault(false)
    } else {
        false
    }

    if (!drewAgsl) {
        // Multi-stop optical prism & caustic fallback for API 24–32 and JVM Robolectric
        val driftX = cos(phaseRad) * 0.14f
        val driftY = sin(phaseRad) * 0.12f
        val focusX = ((pointer.x + driftX).coerceIn(0.08f, 0.92f)) * w
        val focusY = ((pointer.y + driftY).coerceIn(0.08f, 0.92f)) * h
        val prismGain = (0.14f + energy * 0.14f) * prismStrength

        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    glass.prismCyan.copy(alpha = prismGain * 0.85f),
                    primaryColor.copy(alpha = prismGain * 0.55f),
                    glass.prismViolet.copy(alpha = prismGain * 0.80f),
                    glass.prismAmber.copy(alpha = prismGain * 0.42f),
                ),
                start = Offset(w * (0.1f + driftX * 0.4f), 0f),
                end = Offset(w * (0.9f - driftX * 0.4f), h),
            ),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (glass.isDark) 0.16f else 0.34f) * (0.6f + energy * 0.7f) * prismStrength),
                    glass.prismCyan.copy(alpha = 0.08f * prismStrength),
                    Color.Transparent,
                ),
                center = Offset(focusX, focusY),
                radius = maxOf(w, h) * (0.55f + energy * 0.25f),
            ),
            center = Offset(focusX, focusY),
            radius = maxOf(w, h) * (0.55f + energy * 0.25f),
        )
    }

    // Top crystal meniscus highlight catching ambient light
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                glass.topHighlight.copy(alpha = (if (glass.isDark) 0.20f else 0.42f) * prismStrength),
                Color.Transparent,
            ),
            startY = 0f,
            endY = h * 0.36f,
        ),
    )
}

/**
 * Standalone Prism Warp Liquid Glass modifier usable directly on capsule lenses,
 * chips, and custom Canvas shapes.
 */
fun Modifier.boooqdPrismLensEffect(
    cornerRadiusDp: Float = 24f,
    animated: Boolean = true,
    prismStrength: Float = 1.15f,
    borderWidthDp: Float = 1.1f,
): Modifier = composed {
    val glass = LocalBoooqdGlass.current
    val primary = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val phase by rememberPrismWarpPhase(animated = animated)
    val touchState = remember { PrismWarpTouchState() }
    val shader = remember { PrismRuntimeShaderBridge.createShaderOrNull() }

    this
        .prismPointerWarp(touchState = touchState, enabled = animated)
        .drawBehind {
            drawPrismWarpGlassInterior(
                glass = glass,
                primaryColor = primary,
                phaseRad = phase,
                touchState = touchState,
                prismStrength = prismStrength,
                cachedShader = shader,
            )
            if (borderWidthDp > 0f) {
                val strokePx = borderWidthDp * density
                val rPx = cornerRadiusDp * density
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            glass.topHighlight,
                            glass.prismCyan.copy(alpha = if (glass.isDark) 0.72f else 0.56f),
                            primary.copy(alpha = 0.55f),
                            glass.prismViolet.copy(alpha = if (glass.isDark) 0.66f else 0.48f),
                            glass.prismAmber.copy(alpha = if (glass.isDark) 0.42f else 0.30f),
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(width = strokePx),
                )
            }
        }
}

@Composable
internal fun rememberPrismShaderHandle(): Any? = remember {
    PrismRuntimeShaderBridge.createShaderOrNull()
}
