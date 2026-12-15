package com.example.openshelf.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.ui.theme.buildBoooqdTypography

/**
 * Exact boooqd / BookvoidBd OLED White & OLED Black Design System (`src/index.css`)
 * including all 8 brand palettes and 3 atmosphere color-mix tones.
 */
object OpenShelfColors {
    // Pure OLED White Light Tokens
    val LightBg = Color(0xFFFFFFFF)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceSubtle = Color(0xFFF4F4F5)
    val LightInk = Color(0xFF09090B)
    val LightMuted = Color(0xFF52525B)
    val LightLine = Color(0xFFE4E4E7)
    val LightLineSubtle = Color(0xFFF1F1F4)

    // Pure OLED Black Dark Tokens
    val DarkBg = Color(0xFF000000)
    val DarkSurface = Color(0xFF070709)
    val DarkSurfaceElevated = Color(0xFF0E0E12)
    val DarkSurfaceSubtle = Color(0xFF0C0C0F)
    val DarkInk = Color(0xFFFFFFFF)
    val DarkMuted = Color(0xFFA1A1AA)
    val DarkLine = Color(0xFF1C1C21)
    val DarkLineSubtle = Color(0xFF141418)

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
    val border: Color,
    val topHighlight: Color,
    val lensBg: Color,
    val lensBorder: Color,
)

val LocalBoooqdGlass = staticCompositionLocalOf {
    BoooqdGlassTokens(
        isDark = false,
        barBg = Color(0xEBFFFFFF),
        orbBg = Color(0xF0FFFFFF),
        border = Color(0x14000000),
        topHighlight = Color(0xE6FFFFFF),
        lensBg = Color(0x0F000000),
        lensBorder = Color(0x1C000000),
    )
}

@Composable
fun OpenShelfTheme(
    themeSetting: AppThemeSetting = AppThemeSetting.SYSTEM,
    palette: BrandPalette = BrandPalette.EVERGREEN,
    colorTone: ColorTone = ColorTone.NEUTRAL,
    lang: AppLang = AppLang.BN,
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
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkBg, primary, 0.11f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurface
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurface, primary, 0.04f)
            ColorTone.VIVID -> lerp(Color(0xFF08080A), primary, 0.08f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceSubtle, primary, 0.08f)
            ColorTone.VIVID -> lerp(Color(0xFF0D0D11), primary, 0.13f)
        }
        val surfaceElevated = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceElevated
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceElevated, primary, 0.06f)
            ColorTone.VIVID -> lerp(Color(0xFF101014), primary, 0.10f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLine
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLine, primary, 0.20f)
            ColorTone.VIVID -> lerp(Color(0xFF1F1F26), primary, 0.28f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLineSubtle, primary, 0.13f)
            ColorTone.VIVID -> lerp(Color(0xFF16161B), primary, 0.20f)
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
            ColorTone.TINTED -> lerp(OpenShelfColors.LightBg, primary, 0.05f)
            ColorTone.VIVID -> lerp(Color(0xFFFAFAFA), primary, 0.10f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurface
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurface, primary, 0.02f)
            ColorTone.VIVID -> lerp(OpenShelfColors.LightSurface, primary, 0.04f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurfaceSubtle, primary, 0.08f)
            ColorTone.VIVID -> lerp(Color(0xFFEFEFF2), primary, 0.14f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLine
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLine, primary, 0.16f)
            ColorTone.VIVID -> lerp(Color(0xFFDCDCE0), primary, 0.24f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLineSubtle, primary, 0.10f)
            ColorTone.VIVID -> lerp(Color(0xFFEBEBEF), primary, 0.16f)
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

    val glassTokens = if (isDark) {
        BoooqdGlassTokens(
            isDark = true,
            barBg = Color(0xEB050508),
            orbBg = Color(0xEB08080A),
            border = Color(0x26FFFFFF),
            topHighlight = Color(0x24FFFFFF),
            lensBg = Color(0x18FFFFFF),
            lensBorder = Color(0x3DFFFFFF),
        )
    } else {
        BoooqdGlassTokens(
            isDark = false,
            barBg = Color(0xEBFFFFFF),
            orbBg = Color(0xF2FFFFFF),
            border = Color(0x14000000),
            topHighlight = Color(0xE8FFFFFF),
            lensBg = Color(0x0F000000),
            lensBorder = Color(0x1C000000),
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
