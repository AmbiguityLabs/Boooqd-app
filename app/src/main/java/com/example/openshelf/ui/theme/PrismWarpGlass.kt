package com.example.openshelf.ui.theme

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.intellij.lang.annotations.Language
import kotlin.math.PI

/**
 * Optical Liquid Glass rendering engine (Apple-style convex lens & twin-arc specular rim):
 * - API 33+ (`Build.VERSION_CODES.TIRAMISU`): Hardware AGSL `RuntimeShader` computing exact
 *   rounded-capsule SDF bevel distance, neutral crystal-clear optical interior, top & bottom
 *   curved specular catchlights, and subtle razor-edge micro-dispersion ONLY along the rim bevel.
 * - API 24–32 & JVM/Robolectric tests: Matching Compose optical glass gradient & rim stroke
 *   fallback guarded safely with `runCatching`.
 */
@Language("AGSL")
private const val PRISM_WARP_AGSL_SRC = """
    uniform float2 uResolution;
    uniform float uCornerRadius;
    uniform float uTime;
    uniform float2 uPointer;
    uniform float uEnergy;
    uniform float uPrismStrength;
    uniform float uIsDark;

    float sdCapsule(float2 p, float2 halfSize, float r) {
        float2 q = abs(p) - (halfSize - float2(r));
        return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
    }

    half4 main(float2 fragCoord) {
        float2 res = max(uResolution, float2(2.0, 2.0));
        float2 halfSize = res * 0.5;
        float radius = clamp(uCornerRadius, 1.0, min(halfSize.x, halfSize.y));
        float2 centered = fragCoord - halfSize;

        float sdf = sdCapsule(centered, halfSize, radius);
        if (sdf > 0.5) {
            return half4(0.0);
        }

        // Approximate inward surface normal from capsule SDF gradient
        float eps = 1.5;
        float2 normal = normalize(float2(
            sdCapsule(centered + float2(eps, 0.0), halfSize, radius) -
                sdCapsule(centered - float2(eps, 0.0), halfSize, radius),
            sdCapsule(centered + float2(0.0, eps), halfSize, radius) -
                sdCapsule(centered - float2(0.0, eps), halfSize, radius)
        ) + float2(0.0001));

        float2 uv = fragCoord / res;
        float distInside = max(-sdf, 0.0);

        // Outer glass bevel zone (~5px from curved rim)
        float bevel = 1.0 - smoothstep(0.0, 6.5, distInside);
        float razorEdge = 1.0 - smoothstep(0.0, 2.2, distInside);

        // Twin-arc specular catchlights peaking at top and bottom curved arcs (quiet at left/right walls)
        float topArc = pow(clamp(-normal.y, 0.0, 1.0), 1.65);
        float bottomArc = pow(clamp(normal.y, 0.0, 1.0), 1.85);
        float sideFade = pow(abs(normal.x), 2.0);
        float rimCatchlight = (topArc * 0.95 + bottomArc * 0.72) * (1.0 - sideFade * 0.78);

        // Subtle animated specular glint sliding gently along the top/bottom curve ONLY during active touch
        float sweepAngle = sin(uv.x * 3.14159 - uTime * 1.35) * 0.5 + 0.5;
        float activeGlint = sweepAngle * (0.20 + 0.45 * uEnergy);

        // Clean concave upper meniscus highlight (bright frosted crescent at top edge, crystal clear center)
        float topMeniscus = exp(-uv.y * 8.5) * smoothstep(0.0, 4.0, distInside) * (uIsDark > 0.5 ? 0.14 : 0.34);
        // Soft bottom inner bounce light
        float bottomBounce = exp(-(1.0 - uv.y) * 11.0) * smoothstep(0.0, 3.0, distInside) * (uIsDark > 0.5 ? 0.08 : 0.18);

        // Finger-following subtle optical lens glow (neutral crystal white, zero muddy green/purple haze)
        float2 aspectDelta = float2((uv.x - uPointer.x) * (res.x / max(res.y, 1.0)), uv.y - uPointer.y);
        float ptrDist = length(aspectDelta);
        float pointerGlow = exp(-ptrDist * 4.8) * uEnergy * (uIsDark > 0.5 ? 0.13 : 0.22);

        // Subtle micro-refraction dispersion ONLY inside the outer razor rim (cool ice vs warm silver split)
        float rimSpec = razorEdge * (0.38 + rimCatchlight * 0.62 + activeGlint * 0.35);
        float bevelBody = bevel * (0.12 + rimCatchlight * 0.36);

        half3 rimColor = mix(
            half3(0.94, 0.97, 1.0),
            half3(0.86, 0.94, 1.0),
            half(clamp(normal.x * 0.5 + 0.5, 0.0, 1.0))
        );
        // Hint of crystal edge warmth on opposite diagonal rim when actively squeezed
        rimColor = mix(rimColor, half3(1.0, 0.96, 0.99), half(clamp(-normal.x * 0.5 + 0.5, 0.0, 1.0) * 0.35 * uEnergy));

        float rimAlpha = (rimSpec * (uIsDark > 0.5 ? 0.62 : 0.80) + bevelBody * (uIsDark > 0.5 ? 0.24 : 0.36)) * uPrismStrength;
        float innerAlpha = (topMeniscus + bottomBounce + pointerGlow) * min(uPrismStrength, 1.15);

        float outAlpha = clamp(rimAlpha + innerAlpha, 0.0, 0.86);
        half3 lit = mix(half3(1.0), rimColor, half(clamp(bevel, 0.0, 1.0)));
        return half4(lit * half(outAlpha), half(outAlpha));
    }
"""

internal class PrismShaderHandle(
    val shader: Any,
    val brush: ShaderBrush,
)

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

    fun createShaderOrNull(): PrismShaderHandle? {
        if (!supported || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return null
        return runCatching {
            val s = RuntimeShader(PRISM_WARP_AGSL_SRC)
            PrismShaderHandle(shader = s, brush = ShaderBrush(s))
        }.getOrNull()
    }
}

@Stable
class PrismWarpTouchState {
    var pointerNorm by mutableStateOf(Offset(0.5f, 0.32f))
    val pressEnergy = Animatable(0f)
}

@Composable
fun rememberPrismWarpPhase(animated: Boolean): State<Float> {
    val policy = LocalBoooqdMotionPolicy.current
    val effectiveAnimated = animated && policy.allowDecorativeEffects
    val phase = remember { mutableFloatStateOf(0.85f) }
    LaunchedEffect(effectiveAnimated) {
        if (!effectiveAnimated) return@LaunchedEffect
        var lastNs = 0L
        while (isActive) {
            withFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dtNs = frameNs - lastNs
                    if (dtNs >= 32_000_000L) {
                        val dtSec = dtNs.coerceIn(0L, 64_000_000L) / 1_000_000_000f
                        phase.floatValue = (phase.floatValue + dtSec * 2.0f) % (2.0 * PI).toFloat()
                        lastNs = frameNs
                    }
                } else {
                    lastNs = frameNs
                }
            }
        }
    }
    return phase
}

/**
 * Tracks touch contact without consuming gestures so clicking, holding, or sliding
 * shifts the optical glass catchlight gently toward the user's finger.
 * Implemented with zero-allocation `Modifier.Node` (`PointerInputModifierNode`).
 */
fun Modifier.prismPointerWarp(
    touchState: PrismWarpTouchState,
    enabled: Boolean = true,
): Modifier = if (!enabled) {
    this
} else {
    this then PrismPointerWarpElement(touchState = touchState, enabled = enabled)
}

private data class PrismPointerWarpElement(
    val touchState: PrismWarpTouchState,
    val enabled: Boolean,
) : ModifierNodeElement<PrismPointerWarpNode>() {
    override fun create(): PrismPointerWarpNode = PrismPointerWarpNode(touchState, enabled)

    override fun update(node: PrismPointerWarpNode) {
        node.touchState = touchState
        node.enabled = enabled
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "prismPointerWarp"
        properties["enabled"] = enabled
    }
}

private class PrismPointerWarpNode(
    var touchState: PrismWarpTouchState,
    var enabled: Boolean,
) : Modifier.Node(), PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private var wasPressed = false
    private var energyJob: Job? = null

    override fun onDetach() {
        energyJob?.cancel()
        energyJob = null
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (!enabled || !isAttached || pass != PointerEventPass.Initial) return
        val policy = runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        if (!policy.allowDecorativeEffects) return
        val active = pointerEvent.changes.firstOrNull { it.pressed }
        if (active != null) {
            val w = bounds.width.toFloat().coerceAtLeast(1f)
            val h = bounds.height.toFloat().coerceAtLeast(1f)
            touchState.pointerNorm = Offset(
                x = (active.position.x / w).coerceIn(0f, 1f),
                y = (active.position.y / h).coerceIn(0f, 1f),
            )
            if (!wasPressed) {
                wasPressed = true
                energyJob?.cancel()
                energyJob = coroutineScope.launch {
                    try {
                        touchState.pressEnergy.animateTo(1f, tween(110))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            }
        } else if (wasPressed) {
            wasPressed = false
            energyJob?.cancel()
            energyJob = coroutineScope.launch {
                try {
                    touchState.pressEnergy.animateTo(0f, tween(280))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        if (wasPressed) {
            wasPressed = false
            energyJob?.cancel()
            if (isAttached) {
                energyJob = coroutineScope.launch {
                    try {
                        touchState.pressEnergy.animateTo(0f, tween(220))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }
}

internal fun DrawScope.drawPrismWarpGlassInterior(
    glass: BoooqdGlassTokens,
    cornerRadiusPx: Float,
    phaseRad: Float,
    touchState: PrismWarpTouchState,
    prismStrength: Float,
    cachedShader: PrismShaderHandle?,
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
            val shader = cachedShader.shader as RuntimeShader
            shader.setFloatUniform("uResolution", w, h)
            shader.setFloatUniform("uCornerRadius", cornerRadiusPx)
            shader.setFloatUniform("uTime", phaseRad + energy * 0.9f)
            shader.setFloatUniform("uPointer", pointer.x, pointer.y)
            shader.setFloatUniform("uEnergy", energy)
            shader.setFloatUniform("uPrismStrength", prismStrength)
            shader.setFloatUniform("uIsDark", if (glass.isDark) 1f else 0f)
            drawRect(brush = cachedShader.brush)
            true
        }.getOrDefault(false)
    } else {
        false
    }

    if (!drewAgsl) {
        // Clean optical glass sheen & top/bottom inner meniscus for API 24–32 and Robolectric
        val strength = prismStrength.coerceIn(0f, 1.35f)
        drawRect(brush = FallbackPrismSheenCache.get(isDark = glass.isDark, strength = strength))
        if (energy > 0.02f) {
            val focus = Offset(pointer.x * w, pointer.y * h)
            val rad = maxOf(w, h) * 0.55f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (if (glass.isDark) 0.12f else 0.24f) * energy),
                        Color.Transparent,
                    ),
                    center = focus,
                    radius = rad,
                ),
                center = focus,
                radius = rad,
            )
        }
    }
}

private object FallbackPrismSheenCache {
    private val cache = java.util.Collections.synchronizedMap(
        object : LinkedHashMap<Int, Brush>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, Brush>?): Boolean = size > 12
        },
    )

    fun get(isDark: Boolean, strength: Float): Brush {
        val bucket = ((strength * 20f).toInt().coerceIn(0, 27) shl 1) or (if (isDark) 1 else 0)
        return cache.getOrPut(bucket) {
            val s = (bucket shr 1) / 20f
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = (if (isDark) 0.13f else 0.36f) * s),
                    Color.Transparent,
                    Color.Transparent,
                    Color.White.copy(alpha = (if (isDark) 0.07f else 0.20f) * s),
                ),
            )
        }
    }
}

/**
 * Clean Apple-style Liquid Glass loupe modifier built on `Modifier.Node`: crystal-clear optical
 * interior with luminous top & bottom specular arcs and zero `Modifier.composed` allocation.
 */
fun Modifier.boooqdPrismLensEffect(
    cornerRadiusDp: Float = 32f,
    animated: Boolean = false,
    prismStrength: Float = 1.0f,
    borderWidthDp: Float = 1.25f,
): Modifier = this then BoooqdPrismLensElement(
    cornerRadiusDp = cornerRadiusDp,
    animated = animated,
    prismStrength = prismStrength,
    borderWidthDp = borderWidthDp,
)

private data class BoooqdPrismLensElement(
    val cornerRadiusDp: Float,
    val animated: Boolean,
    val prismStrength: Float,
    val borderWidthDp: Float,
) : ModifierNodeElement<BoooqdPrismLensNode>() {
    override fun create(): BoooqdPrismLensNode = BoooqdPrismLensNode(
        cornerRadiusDp = cornerRadiusDp,
        animated = animated,
        prismStrength = prismStrength,
        borderWidthDp = borderWidthDp,
    )

    override fun update(node: BoooqdPrismLensNode) {
        node.updateParams(cornerRadiusDp, animated, prismStrength, borderWidthDp)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "boooqdPrismLensEffect"
        properties["cornerRadiusDp"] = cornerRadiusDp
        properties["animated"] = animated
        properties["prismStrength"] = prismStrength
        properties["borderWidthDp"] = borderWidthDp
    }
}

private class BoooqdPrismLensNode(
    private var cornerRadiusDp: Float,
    private var animated: Boolean,
    private var prismStrength: Float,
    private var borderWidthDp: Float,
) : Modifier.Node(), DrawModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {

    private val touchState = PrismWarpTouchState()
    private val shaderHandle: PrismShaderHandle? by lazy { PrismRuntimeShaderBridge.createShaderOrNull() }
    private var phaseRad: Float = 0.65f
    private var phaseJob: Job? = null
    private var energyJob: Job? = null
    private var wasPressed = false

    private val lightBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.96f),
            Color(0xFFE0EEFF).copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.72f),
        ),
    )
    private val darkBorderBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.72f),
            Color(0xFFE0EEFF).copy(alpha = 0.14f),
            Color.White.copy(alpha = 0.52f),
        ),
    )

    override fun onAttach() {
        syncPhaseLoop()
    }

    override fun onDetach() {
        phaseJob?.cancel()
        phaseJob = null
        energyJob?.cancel()
        energyJob = null
    }

    fun updateParams(
        newCornerRadiusDp: Float,
        newAnimated: Boolean,
        newPrismStrength: Float,
        newBorderWidthDp: Float,
    ) {
        val animChanged = animated != newAnimated
        cornerRadiusDp = newCornerRadiusDp
        animated = newAnimated
        prismStrength = newPrismStrength
        borderWidthDp = newBorderWidthDp
        if (animChanged && isAttached) {
            syncPhaseLoop()
        }
        if (isAttached) invalidateDraw()
    }

    private fun syncPhaseLoop() {
        phaseJob?.cancel()
        phaseJob = null
        val policy = if (isAttached) {
            runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        } else {
            BoooqdMotionPolicy()
        }
        if (!animated || !policy.allowDecorativeEffects) {
            phaseRad = 0.65f
            return
        }
        phaseJob = coroutineScope.launch {
            try {
                var lastNanos = 0L
                while (isActive) {
                    withFrameNanos { frameNanos ->
                        if (lastNanos != 0L) {
                            val dtNs = frameNanos - lastNanos
                            val activeInteraction = wasPressed || touchState.pressEnergy.value > 0.01f
                            val minIntervalNs = if (activeInteraction) 0L else 33_000_000L
                            if (dtNs >= minIntervalNs) {
                                val dtSec = (dtNs / 1_000_000_000f).coerceIn(0f, 0.05f)
                                phaseRad = (phaseRad + dtSec * 0.85f) % (PI.toFloat() * 2f)
                                if (isAttached) invalidateDraw()
                                lastNanos = frameNanos
                            }
                        } else {
                            lastNanos = frameNanos
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
            }
        }
    }

    override fun onPointerEvent(
        pointerEvent: PointerEvent,
        pass: PointerEventPass,
        bounds: IntSize,
    ) {
        if (!animated || !isAttached || pass != PointerEventPass.Initial) return
        val policy = runCatching { currentValueOf(LocalBoooqdMotionPolicy) }.getOrDefault(BoooqdMotionPolicy())
        if (!policy.allowDecorativeEffects) return
        val active = pointerEvent.changes.firstOrNull { it.pressed }
        if (active != null) {
            val w = bounds.width.toFloat().coerceAtLeast(1f)
            val h = bounds.height.toFloat().coerceAtLeast(1f)
            touchState.pointerNorm = Offset(
                x = (active.position.x / w).coerceIn(0f, 1f),
                y = (active.position.y / h).coerceIn(0f, 1f),
            )
            if (!wasPressed) {
                wasPressed = true
                energyJob?.cancel()
                energyJob = coroutineScope.launch {
                    try {
                        touchState.pressEnergy.animateTo(1f, tween(110))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            }
            if (isAttached) invalidateDraw()
        } else if (wasPressed) {
            wasPressed = false
            energyJob?.cancel()
            energyJob = coroutineScope.launch {
                try {
                    touchState.pressEnergy.animateTo(0f, tween(280))
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Throwable) {
                }
            }
        }
    }

    override fun onCancelPointerInput() {
        if (wasPressed) {
            wasPressed = false
            energyJob?.cancel()
            if (isAttached) {
                energyJob = coroutineScope.launch {
                    try {
                        touchState.pressEnergy.animateTo(0f, tween(220))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        if (!isAttached || size.width <= 0f || size.height <= 0f) {
            drawContent()
            return
        }
        val glass = runCatching { currentValueOf(LocalBoooqdGlass) }.getOrNull()
        if (glass != null) {
            val rPx = cornerRadiusDp * density
            drawPrismWarpGlassInterior(
                glass = glass,
                cornerRadiusPx = rPx,
                phaseRad = phaseRad,
                touchState = touchState,
                prismStrength = prismStrength,
                cachedShader = shaderHandle,
            )
            if (borderWidthDp > 0f && prismStrength > 0.01f) {
                val strokePx = borderWidthDp * density
                drawRoundRect(
                    brush = if (glass.isDark) darkBorderBrush else lightBorderBrush,
                    cornerRadius = CornerRadius(rPx, rPx),
                    style = Stroke(width = strokePx),
                )
            }
        }
        drawContent()
    }
}

@Composable
internal fun rememberPrismShaderHandle(): PrismShaderHandle? = remember {
    PrismRuntimeShaderBridge.createShaderOrNull()
}
