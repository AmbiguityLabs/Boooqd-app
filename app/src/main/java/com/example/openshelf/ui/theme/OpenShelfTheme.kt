package com.example.openshelf.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import kotlin.math.cos
import kotlin.math.sin
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.ui.theme.buildBoooqdTypography

/**
 * boooqd Native Android Glassmorphism & OLED White / Black Design System
 * supporting all 8 brand palettes and 3 atmosphere color-mix tones.
 */
object OpenShelfColors {
    // Pure OLED White Light Tokens
    val LightBg = Color(0xFFFAFBFD)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceSubtle = Color(0xFFF1F3F7)
    val LightInk = Color(0xFF09090B)
    val LightMuted = Color(0xFF52525B)
    val LightLine = Color(0xFFE2E5EC)
    val LightLineSubtle = Color(0xFFEDF0F5)

    // Pure OLED Black Dark Tokens
    val DarkBg = Color(0xFF000000)
    val DarkSurface = Color(0xFF08090D)
    val DarkSurfaceElevated = Color(0xFF101219)
    val DarkSurfaceSubtle = Color(0xFF0E1016)
    val DarkInk = Color(0xFFFFFFFF)
    val DarkMuted = Color(0xFFA8ABB8)
    val DarkLine = Color(0xFF1E212B)
    val DarkLineSubtle = Color(0xFF151820)

    // Vote & Status Accents
    val VoteRustLight = Color(0xFF9A3412)
    val VoteBgLight = Color(0xFFFAF1EC)
    val VoteAmberDark = Color(0xFFF59E0B)
    val VoteBgDark = Color(0xFF191004)
    val DangerLight = Color(0xFFB42318)
    val DangerDark = Color(0xFFF87171)
}

data class BoooqdGlassTokens(
    val isDark: Boolean,
    val barBg: Color,
    val orbBg: Color,
    val cardBg: Color,
    val cardSubtleBg: Color,
    val sheetBg: Color,
    val pillBg: Color,
    val border: Color,
    val borderSubtle: Color,
    val topHighlight: Color,
    val lensBg: Color,
    val lensBorder: Color,
    val auraPrimary: Color,
    val auraSecondary: Color,
    val prismCyan: Color,
    val prismViolet: Color,
    val prismAmber: Color,
)

enum class BoooqdGlassTone {
    CARD,
    SUBTLE,
    BAR,
    ORB,
    SHEET,
    PILL,
}

val LocalBoooqdGlass = staticCompositionLocalOf {
    BoooqdGlassTokens(
        isDark = false,
        barBg = Color(0xCCFFFFFF),
        orbBg = Color(0xDBFFFFFF),
        cardBg = Color(0xC2FFFFFF),
        cardSubtleBg = Color(0x99F3F5FA),
        sheetBg = Color(0xE8FFFFFF),
        pillBg = Color(0xB8F1F4F9),
        border = Color(0x1F09090B),
        borderSubtle = Color(0x1209090B),
        topHighlight = Color(0xFAFFFFFF),
        lensBg = Color(0x140F5E54),
        lensBorder = Color(0x330F5E54),
        auraPrimary = Color(0x180F5E54),
        auraSecondary = Color(0x12166534),
        prismCyan = Color(0xFF22D3EE),
        prismViolet = Color(0xFFA78BFA),
        prismAmber = Color(0xFFFBBF24),
    )
}

@Composable
fun boooqdGlassStroke(
    borderColor: Color = LocalBoooqdGlass.current.border,
    topHighlightColor: Color = LocalBoooqdGlass.current.topHighlight,
    width: Dp = 1.dp,
): BorderStroke = BorderStroke(
    width = width,
    brush = Brush.verticalGradient(
        colors = listOf(topHighlightColor, borderColor),
    ),
)

@Composable
fun BoooqdGlassTone.resolveColor(glass: BoooqdGlassTokens = LocalBoooqdGlass.current): Color = when (this) {
    BoooqdGlassTone.CARD -> glass.cardBg
    BoooqdGlassTone.SUBTLE -> glass.cardSubtleBg
    BoooqdGlassTone.BAR -> glass.barBg
    BoooqdGlassTone.ORB -> glass.orbBg
    BoooqdGlassTone.SHEET -> glass.sheetBg
    BoooqdGlassTone.PILL -> glass.pillBg
}

@Composable
fun BoooqdGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    tone: BoooqdGlassTone = BoooqdGlassTone.CARD,
    borderColor: Color = LocalBoooqdGlass.current.border,
    topHighlightColor: Color = LocalBoooqdGlass.current.topHighlight,
    borderWidth: Dp = 0.85.dp,
    shadowElevation: Dp = 0.dp,
    prismStrength: Float = when (tone) {
        BoooqdGlassTone.BAR, BoooqdGlassTone.ORB -> 1.15f
        BoooqdGlassTone.SHEET -> 0.95f
        BoooqdGlassTone.PILL -> 1.0f
        BoooqdGlassTone.CARD -> 0.82f
        BoooqdGlassTone.SUBTLE -> 0.60f
    },
    prismAnimated: Boolean = (
        tone == BoooqdGlassTone.BAR ||
            tone == BoooqdGlassTone.ORB ||
            tone == BoooqdGlassTone.SHEET
        ),
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val fillColor = tone.resolveColor(glass)
    val touchState = remember { PrismWarpTouchState() }
    val phase by rememberPrismWarpPhase(animated = prismAnimated)
    val shader = rememberPrismShaderHandle()

    val stroke = if (borderWidth > 0.dp) {
        BorderStroke(
            width = borderWidth,
            brush = Brush.linearGradient(
                colors = listOf(
                    topHighlightColor,
                    glass.prismCyan.copy(alpha = if (glass.isDark) 0.44f else 0.34f),
                    primary.copy(alpha = if (glass.isDark) 0.28f else 0.18f),
                    glass.prismViolet.copy(alpha = if (glass.isDark) 0.38f else 0.26f),
                    borderColor,
                ),
                start = Offset.Zero,
                end = Offset(820f, 440f),
            ),
        )
    } else {
        null
    }

    val glassContent: @Composable () -> Unit = {
        Box(
            propagateMinConstraints = true,
            modifier = Modifier
                .prismPointerWarp(touchState = touchState, enabled = enabled)
                .drawBehind {
                    drawPrismWarpGlassInterior(
                        glass = glass,
                        primaryColor = primary,
                        phaseRad = phase,
                        touchState = touchState,
                        prismStrength = prismStrength,
                        cachedShader = shader,
                    )
                },
        ) {
            content()
        }
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = shape,
            color = fillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = stroke,
            shadowElevation = shadowElevation,
            content = glassContent,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = fillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = stroke,
            shadowElevation = shadowElevation,
            content = glassContent,
        )
    }
}

@Composable
fun BoooqdAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val baseBg = MaterialTheme.colorScheme.background
    val primaryGlow = glass.auraPrimary
    val secondaryGlow = glass.auraSecondary
    val prismPhase by rememberPrismWarpPhase(animated = true)
    val specularWash = if (glass.isDark) Color(0x10FFFFFF) else Color(0x52FFFFFF)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas
            val maxDim = maxOf(w, h)
            val driftX = cos(prismPhase) * 0.045f
            val driftY = sin(prismPhase) * 0.045f

            // Top-right liquid prism caustic aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow,
                        glass.prismCyan.copy(alpha = if (glass.isDark) 0.09f else 0.06f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.86f + driftX), h * (0.09f + driftY)),
                    radius = maxDim * 0.66f,
                ),
                radius = maxDim * 0.66f,
                center = Offset(w * (0.86f + driftX), h * (0.09f + driftY)),
            )
            // Mid-left chromatic depth aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondaryGlow,
                        glass.prismViolet.copy(alpha = if (glass.isDark) 0.08f else 0.055f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.08f - driftX), h * (0.44f - driftY)),
                    radius = maxDim * 0.62f,
                ),
                radius = maxDim * 0.62f,
                center = Offset(w * (0.08f - driftX), h * (0.44f - driftY)),
            )
            // Bottom-right prism warm balance aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = primaryGlow.alpha * 0.78f),
                        glass.prismAmber.copy(alpha = if (glass.isDark) 0.055f else 0.04f),
                        Color.Transparent,
                    ),
                    center = Offset(w * (0.72f + driftY), h * (0.91f - driftX)),
                    radius = maxDim * 0.58f,
                ),
                radius = maxDim * 0.58f,
                center = Offset(w * (0.72f + driftY), h * (0.91f - driftX)),
            )
            // Gentle top ambient sheen for Light/Dark edge-to-edge clarity
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(specularWash, Color.Transparent),
                    startY = 0f,
                    endY = h * 0.30f,
                ),
            )
        }
        content()
    }
}

@Composable
fun OpenShelfTheme(
    themeSetting: AppThemeSetting = AppThemeSetting.SYSTEM,
    palette: BrandPalette = BrandPalette.EVERGREEN,
    colorTone: ColorTone = ColorTone.NEUTRAL,
    lang: AppLang = AppLang.EN,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeSetting) {
        AppThemeSetting.DARK -> true
        AppThemeSetting.LIGHT -> false
        AppThemeSetting.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (isDark) {
        val (primary, onPrimary, container, onContainer) = when (palette) {
            BrandPalette.EVERGREEN -> Quad(Color(0xFF3CB3A3), Color(0xFF041916), Color(0xFF0C2E2A), Color(0xFFC2F3ED))
            BrandPalette.COBALT -> Quad(Color(0xFF38BDF8), Color(0xFF041D2E), Color(0xFF0C324C), Color(0xFFE0F2FE))
            BrandPalette.INDIGO -> Quad(Color(0xFF748FFC), Color(0xFF0B132B), Color(0xFF182352), Color(0xFFDEE4FE))
            BrandPalette.PLUM -> Quad(Color(0xFFA78BFA), Color(0xFF160A30), Color(0xFF2B195C), Color(0xFFEDE9FE))
            BrandPalette.CRIMSON -> Quad(Color(0xFFFB7185), Color(0xFF2B0715), Color(0xFF4A1028), Color(0xFFFFE4E6))
            BrandPalette.AMBER -> Quad(Color(0xFFF59E0B), Color(0xFF261601), Color(0xFF4D2D06), Color(0xFFFEF3C7))
            BrandPalette.ROSE -> Quad(Color(0xFFF472B6), Color(0xFF2B081B), Color(0xFF4A1233), Color(0xFFFCE7F3))
            BrandPalette.EMERALD -> Quad(Color(0xFF4ADE80), Color(0xFF04210F), Color(0xFF0A3D1F), Color(0xFFDCFCE7))
        }
        val bg = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkBg
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkBg, primary, 0.06f)
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkBg, primary, 0.12f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurface
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurface, primary, 0.05f)
            ColorTone.VIVID -> lerp(Color(0xFF090B10), primary, 0.10f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceSubtle, primary, 0.09f)
            ColorTone.VIVID -> lerp(Color(0xFF0E1018), primary, 0.15f)
        }
        val surfaceElevated = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceElevated
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceElevated, primary, 0.07f)
            ColorTone.VIVID -> lerp(Color(0xFF12151E), primary, 0.12f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLine
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLine, primary, 0.22f)
            ColorTone.VIVID -> lerp(Color(0xFF212430), primary, 0.30f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLineSubtle, primary, 0.14f)
            ColorTone.VIVID -> lerp(Color(0xFF171A22), primary, 0.22f)
        }
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = OpenShelfColors.VoteAmberDark,
            onSecondary = Color(0xFF1F1200),
            secondaryContainer = OpenShelfColors.VoteBgDark,
            onSecondaryContainer = Color(0xFFFDE68A),
            tertiary = Color(0xFF34D399),
            onTertiary = Color(0xFF022116),
            background = bg,
            onBackground = OpenShelfColors.DarkInk,
            surface = surface,
            onSurface = OpenShelfColors.DarkInk,
            surfaceVariant = surfaceSubtle,
            onSurfaceVariant = OpenShelfColors.DarkMuted,
            surfaceContainerHigh = surfaceElevated,
            outline = line,
            outlineVariant = lineSubtle,
            error = OpenShelfColors.DangerDark,
        )
    } else {
        val (primary, container, onContainer) = when (palette) {
            BrandPalette.EVERGREEN -> Triple(Color(0xFF0F5E54), Color(0xFFEFF6F5), Color(0xFF08342F))
            BrandPalette.COBALT -> Triple(Color(0xFF0369A1), Color(0xFFF0F9FF), Color(0xFF082F49))
            BrandPalette.INDIGO -> Triple(Color(0xFF364FC7), Color(0xFFEDF2FF), Color(0xFF10173B))
            BrandPalette.PLUM -> Triple(Color(0xFF6D28D9), Color(0xFFF5F3FF), Color(0xFF2E1065))
            BrandPalette.CRIMSON -> Triple(Color(0xFF9F1239), Color(0xFFFFF1F2), Color(0xFF330717))
            BrandPalette.AMBER -> Triple(Color(0xFFB45309), Color(0xFFFFFBEB), Color(0xFF361603))
            BrandPalette.ROSE -> Triple(Color(0xFFBE185D), Color(0xFFFDF2F8), Color(0xFF500724))
            BrandPalette.EMERALD -> Triple(Color(0xFF15803D), Color(0xFFF0FDF4), Color(0xFF052E16))
        }
        val bg = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightBg
            ColorTone.TINTED -> lerp(OpenShelfColors.LightBg, primary, 0.055f)
            ColorTone.VIVID -> lerp(Color(0xFFF6F7FB), primary, 0.11f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurface
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurface, primary, 0.03f)
            ColorTone.VIVID -> lerp(OpenShelfColors.LightSurface, primary, 0.06f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurfaceSubtle, primary, 0.09f)
            ColorTone.VIVID -> lerp(Color(0xFFECEFF6), primary, 0.15f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLine
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLine, primary, 0.18f)
            ColorTone.VIVID -> lerp(Color(0xFFD8DCE6), primary, 0.26f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLineSubtle, primary, 0.12f)
            ColorTone.VIVID -> lerp(Color(0xFFE7EAF2), primary, 0.18f)
        }
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = container,
            onPrimaryContainer = onContainer,
            secondary = OpenShelfColors.VoteRustLight,
            onSecondary = Color.White,
            secondaryContainer = OpenShelfColors.VoteBgLight,
            onSecondaryContainer = OpenShelfColors.VoteRustLight,
            tertiary = Color(0xFF166534),
            onTertiary = Color.White,
            background = bg,
            onBackground = OpenShelfColors.LightInk,
            surface = surface,
            onSurface = OpenShelfColors.LightInk,
            surfaceVariant = surfaceSubtle,
            onSurfaceVariant = OpenShelfColors.LightMuted,
            surfaceContainerHigh = surfaceSubtle,
            outline = line,
            outlineVariant = lineSubtle,
            error = OpenShelfColors.DangerLight,
        )
    }

    val glassTintStrength = when (colorTone) {
        ColorTone.NEUTRAL -> 0.04f
        ColorTone.TINTED -> 0.09f
        ColorTone.VIVID -> 0.15f
    }
    val auraPrimaryAlpha = when (colorTone) {
        ColorTone.NEUTRAL -> if (isDark) 0.13f else 0.09f
        ColorTone.TINTED -> if (isDark) 0.21f else 0.14f
        ColorTone.VIVID -> if (isDark) 0.30f else 0.20f
    }
    val auraSecondaryAlpha = when (colorTone) {
        ColorTone.NEUTRAL -> if (isDark) 0.09f else 0.07f
        ColorTone.TINTED -> if (isDark) 0.15f else 0.10f
        ColorTone.VIVID -> if (isDark) 0.22f else 0.14f
    }

    val glassTokens = if (isDark) {
        val barBase = lerp(Color(0xFF0A0C12), colorScheme.primary, glassTintStrength * 0.8f)
        val cardBase = lerp(Color(0xFF10131C), colorScheme.primary, glassTintStrength)
        val sheetBase = lerp(Color(0xFF0D1018), colorScheme.primary, glassTintStrength * 0.7f)
        BoooqdGlassTokens(
            isDark = true,
            barBg = barBase.copy(alpha = 0.78f),
            orbBg = cardBase.copy(alpha = 0.82f),
            cardBg = cardBase.copy(alpha = 0.66f),
            cardSubtleBg = cardBase.copy(alpha = 0.48f),
            sheetBg = sheetBase.copy(alpha = 0.90f),
            pillBg = cardBase.copy(alpha = 0.56f),
            border = Color(0x2BFFFFFF),
            borderSubtle = Color(0x16FFFFFF),
            topHighlight = Color(0x4DFFFFFF),
            lensBg = colorScheme.primary.copy(alpha = 0.20f),
            lensBorder = colorScheme.primary.copy(alpha = 0.42f),
            auraPrimary = colorScheme.primary.copy(alpha = auraPrimaryAlpha),
            auraSecondary = colorScheme.tertiary.copy(alpha = auraSecondaryAlpha),
            prismCyan = Color(0xFF22D3EE),
            prismViolet = Color(0xFFA78BFA),
            prismAmber = Color(0xFFFBBF24),
        )
    } else {
        val barBase = lerp(Color(0xFFFFFFFF), colorScheme.primary, glassTintStrength * 0.45f)
        val cardBase = lerp(Color(0xFFFFFFFF), colorScheme.primary, glassTintStrength * 0.5f)
        val subtleBase = lerp(Color(0xFFF3F6FB), colorScheme.primary, glassTintStrength * 0.6f)
        BoooqdGlassTokens(
            isDark = false,
            barBg = barBase.copy(alpha = 0.80f),
            orbBg = Color.White.copy(alpha = 0.86f),
            cardBg = cardBase.copy(alpha = 0.76f),
            cardSubtleBg = subtleBase.copy(alpha = 0.66f),
            sheetBg = barBase.copy(alpha = 0.92f),
            pillBg = subtleBase.copy(alpha = 0.74f),
            border = colorScheme.primary.copy(alpha = 0.14f).let { tintBorder ->
                lerp(Color(0x1D09090B), tintBorder, 0.45f)
            },
            borderSubtle = Color(0x1009090B),
            topHighlight = Color(0xFCFFFFFF),
            lensBg = colorScheme.primary.copy(alpha = 0.12f),
            lensBorder = colorScheme.primary.copy(alpha = 0.30f),
            auraPrimary = colorScheme.primary.copy(alpha = auraPrimaryAlpha),
            auraSecondary = colorScheme.tertiary.copy(alpha = auraSecondaryAlpha),
            prismCyan = Color(0xFF06B6D4),
            prismViolet = Color(0xFF7C3AED),
            prismAmber = Color(0xFFF59E0B),
        )
    }

    CompositionLocalProvider(LocalBoooqdGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildBoooqdTypography(isBengali = lang == AppLang.BN),
            content = content,
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
