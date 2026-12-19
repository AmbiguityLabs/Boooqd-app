package com.example.openshelf.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.minimumInteractiveComponentSize
import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.remember
import androidx.core.view.WindowInsetsControllerCompat
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.BottomNavGlassStyle
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.ui.components.boooqdCardBorderBeam
import com.example.ui.theme.buildBoooqdTypography

/**
 * boooqd Native Android Glassmorphism & OLED White / Black Design System
 * supporting all 8 brand palettes and 3 atmosphere color-mix tones.
 */
object OpenShelfColors {
    // Balanced Light Palette: calm cool gray canvas clearly separated from crisp pure white foreground
    val LightBg = Color(0xFFEAEAF0)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceSubtle = Color(0xFFDEDEE7)
    val LightInk = Color(0xFF09090B)
    val LightMuted = Color(0xFF56565C)
    val LightLine = Color(0x1C000000)
    val LightLineSubtle = Color(0x10000000)

    // True Solid Pitch Black Dark Palette (pure #000000 canvas, cards, bars, and sheets)
    val DarkBg = Color(0xFF000000)
    val DarkSurface = Color(0xFF000000)
    val DarkSurfaceElevated = Color(0xFF121214)
    val DarkSurfaceSubtle = Color(0xFF0D0D0F)
    val DarkInk = Color(0xFFFFFFFF)
    val DarkMuted = Color(0xFF9A9AA0)
    val DarkLine = Color(0x22FFFFFF)
    val DarkLineSubtle = Color(0x14FFFFFF)

    // Vote & Status Accents
    val VoteRustLight = Color(0xFF9A3412)
    val VoteBgLight = Color(0xFFFAF1EC)
    val VoteAmberDark = Color(0xFFF59E0B)
    val VoteBgDark = Color(0xFF191004)
    val DangerLight = Color(0xFFB42318)
    val DangerDark = Color(0xFFF87171)
}

val LocalBoooqdGlassStyle = staticCompositionLocalOf { BottomNavGlassStyle.BLUR }
val LocalBoooqdGlassFrost = staticCompositionLocalOf { 0.72f }

/** Single shared GPU-lightweight clock (0f..1f) read ONLY during draw phase for all card BorderBeams. */
val LocalBoooqdBorderBeamClock = staticCompositionLocalOf<(() -> Float)?> { null }

@Immutable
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
    width: Dp = 0.5.dp,
): BorderStroke = remember(borderColor, topHighlightColor, width) {
    BorderStroke(
        width = width,
        brush = Brush.verticalGradient(
            colors = listOf(topHighlightColor, borderColor),
        ),
    )
}

@Composable
fun boooqdChipBorder(
    selected: Boolean,
    enabled: Boolean = true,
): BorderStroke? {
    val primaryColor = MaterialTheme.colorScheme.primary
    return remember(selected, enabled, primaryColor) {
        if (selected && enabled) {
            BorderStroke(0.5.dp, primaryColor.copy(alpha = 0.35f))
        } else {
            null
        }
    }
}

/**
 * Shared edgeless iOS-style text field colors used uniformly across every form, sheet, and dialog.
 */
@Composable
fun boooqdTextFieldColors(
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    focusedContainerColor: Color = containerColor,
): TextFieldColors {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val error = MaterialTheme.colorScheme.error
    val isDark = LocalBoooqdGlass.current.isDark
    val restingBorder = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        primary.copy(alpha = 0.18f)
    }
    return OutlinedTextFieldDefaults.colors(
        focusedContainerColor = focusedContainerColor,
        unfocusedContainerColor = containerColor,
        disabledContainerColor = containerColor.copy(alpha = 0.5f),
        errorContainerColor = containerColor,
        focusedBorderColor = primary.copy(alpha = 0.85f),
        unfocusedBorderColor = restingBorder,
        disabledBorderColor = restingBorder.copy(alpha = 0.45f),
        errorBorderColor = error.copy(alpha = 0.82f),
        focusedTextColor = onSurface,
        unfocusedTextColor = onSurface,
        focusedLabelColor = primary,
        unfocusedLabelColor = muted,
        focusedPlaceholderColor = muted.copy(alpha = 0.75f),
        unfocusedPlaceholderColor = muted.copy(alpha = 0.75f),
        focusedLeadingIconColor = primary,
        unfocusedLeadingIconColor = muted,
        focusedTrailingIconColor = muted,
        unfocusedTrailingIconColor = muted,
        cursorColor = primary,
    )
}

object BoooqdChipDefaults {
    val Height: Dp = 32.dp
    val MinWidth: Dp = 54.dp
    val Shape: Shape = CircleShape
    val HorizontalPadding: Dp = 12.dp
    val VerticalPadding: Dp = 4.dp
    val IconSpacing: Dp = 5.dp
    val IconSize: Dp = 14.dp
}

/**
 * Universal sleek edgeless pill chip shared across every screen.
 * Maintains 48.dp touch target accessibility on the outer container while rendering
 * a uniform, clean 32.dp pill with zero harsh borders.
 */
@Composable
fun BoooqdFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    fillWidth: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    val containerColor = when {
        !enabled -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val border = boooqdChipBorder(selected = selected, enabled = enabled)

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .semantics {
                this.selected = selected
                this.role = Role.Checkbox
            }
            .clip(BoooqdChipDefaults.Shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = BoooqdChipDefaults.Shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(
                    minWidth = BoooqdChipDefaults.MinWidth,
                    minHeight = BoooqdChipDefaults.Height,
                )
                .heightIn(min = BoooqdChipDefaults.Height),
        ) {
            Row(
                modifier = Modifier.padding(
                    horizontal = BoooqdChipDefaults.HorizontalPadding,
                    vertical = BoooqdChipDefaults.VerticalPadding,
                ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(
                    space = BoooqdChipDefaults.IconSpacing,
                    alignment = Alignment.CenterHorizontally,
                ),
            ) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        leadingIcon()
                    }
                }
                ProvideTextStyle(
                    value = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                ) {
                    label()
                }
                if (trailingIcon != null) {
                    CompositionLocalProvider(LocalContentColor provides contentColor) {
                        trailingIcon()
                    }
                }
            }
        }
    }
}

/**
 * Universal compact pill badge matching [BoooqdFilterChip] geometry for tags and metadata pills.
 */
@Composable
fun BoooqdPill(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    border: BorderStroke? = null,
    fontWeight: FontWeight = FontWeight.Medium,
    onClick: (() -> Unit)? = null,
) {
    val pillBody: @Composable () -> Unit = {
        Surface(
            shape = BoooqdChipDefaults.Shape,
            color = containerColor,
            contentColor = contentColor,
            border = border,
            modifier = Modifier
                .defaultMinSize(
                    minWidth = BoooqdChipDefaults.MinWidth,
                    minHeight = BoooqdChipDefaults.Height,
                )
                .heightIn(min = BoooqdChipDefaults.Height),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(
                    horizontal = BoooqdChipDefaults.HorizontalPadding,
                    vertical = BoooqdChipDefaults.VerticalPadding,
                ),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = fontWeight,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    if (onClick != null) {
        Box(
            modifier = modifier
                .minimumInteractiveComponentSize()
                .clip(BoooqdChipDefaults.Shape)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            pillBody()
        }
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            pillBody()
        }
    }
}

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
fun boooqdBottomNavClearance(extraBottom: Dp = 96.dp): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + extraBottom

@Composable
fun BoooqdGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tone: BoooqdGlassTone = BoooqdGlassTone.CARD,
    borderColor: Color = Color.Transparent,
    topHighlightColor: Color = LocalBoooqdGlass.current.topHighlight,
    borderWidth: Dp = 0.dp,
    shadowElevation: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") prismStrength: Float = 0f,
    @Suppress("UNUSED_PARAMETER") prismAnimated: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    enableBorderBeam: Boolean = (onClick != null && shape != CircleShape && (tone == BoooqdGlassTone.CARD || tone == BoooqdGlassTone.SUBTLE)),
    beamPhaseOffset: Float? = null,
    content: @Composable () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val fillColor = tone.resolveColor(glass)
    val safeShadowElevation = shadowElevation.coerceAtLeast(0.dp)

    // Unified crisp hairline border matching the focused card language across every screen.
    val isDefaultNeutralStroke = borderColor == Color.Transparent ||
        borderColor == glass.border ||
        borderColor == glass.borderSubtle
    val effectiveStroke = if (!isDefaultNeutralStroke && borderWidth > 0.dp) {
        remember(borderColor, borderWidth) {
            BorderStroke(borderWidth.coerceAtMost(1.25.dp), borderColor)
        }
    } else if (tone == BoooqdGlassTone.BAR || tone == BoooqdGlassTone.ORB || tone == BoooqdGlassTone.SHEET) {
        boooqdGlassStroke(
            borderColor = if (glass.isDark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.07f),
            topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.16f) else primary.copy(alpha = 0.14f),
            width = 0.55.dp,
        )
    } else if (enableBorderBeam) {
        boooqdGlassStroke(
            borderColor = if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f),
            topHighlightColor = primary.copy(alpha = if (glass.isDark) 0.22f else 0.18f),
            width = 0.6.dp,
        )
    } else if (tone == BoooqdGlassTone.CARD) {
        boooqdGlassStroke(
            borderColor = if (glass.isDark) Color.White.copy(alpha = 0.07f) else Color.Black.copy(alpha = 0.05f),
            topHighlightColor = if (glass.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.75f),
            width = 0.5.dp,
        )
    } else {
        null
    }

    val beamModifier = if (enableBorderBeam && enabled) {
        modifier.boooqdCardBorderBeam(
            shape = shape,
            enabled = true,
            colorFrom = primary,
            colorTo = MaterialTheme.colorScheme.tertiary.copy(alpha = if (glass.isDark) 0.40f else 0.28f),
            borderWidth = 0.85.dp,
            phaseOffset = beamPhaseOffset,
        )
    } else {
        modifier
    }

    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = beamModifier,
            shape = shape,
            color = fillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = effectiveStroke,
            shadowElevation = safeShadowElevation,
            content = content,
        )
    } else {
        Surface(
            modifier = beamModifier,
            shape = shape,
            color = fillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = effectiveStroke,
            shadowElevation = safeShadowElevation,
            content = content,
        )
    }
}

@Composable
fun BoooqdAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
        ) {
            content()
        }
    }
}

internal fun resolveBoooqdColorScheme(
    isDark: Boolean,
    palette: BrandPalette,
    colorTone: ColorTone,
): ColorScheme {
    return if (isDark) {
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
        // Solid pitch black canvas & cards across all tones so dark mode stays truly #000000
        val bg = OpenShelfColors.DarkBg
        val surface = OpenShelfColors.DarkSurface
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceSubtle, primary, 0.04f)
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkSurfaceSubtle, primary, 0.08f)
        }
        val surfaceElevated = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceElevated
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceElevated, primary, 0.04f)
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkSurfaceElevated, primary, 0.08f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLine
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLine, primary, 0.16f)
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkLine, primary, 0.26f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkLineSubtle, primary, 0.10f)
            ColorTone.VIVID -> lerp(OpenShelfColors.DarkLineSubtle, primary, 0.18f)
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
            surfaceContainerLowest = OpenShelfColors.DarkBg,
            surfaceContainerLow = surface,
            surfaceContainer = surfaceSubtle,
            surfaceContainerHigh = surfaceElevated,
            surfaceContainerHighest = surfaceElevated,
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
            ColorTone.TINTED -> lerp(OpenShelfColors.LightBg, container, 0.58f)
            ColorTone.VIVID -> lerp(lerp(OpenShelfColors.LightBg, container, 0.85f), primary, 0.055f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurface
            ColorTone.TINTED -> OpenShelfColors.LightSurface
            ColorTone.VIVID -> lerp(OpenShelfColors.LightSurface, container, 0.22f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurfaceSubtle, container, 0.50f)
            ColorTone.VIVID -> lerp(lerp(OpenShelfColors.LightSurfaceSubtle, container, 0.65f), primary, 0.065f)
        }
        val line = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLine
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLine, primary, 0.12f)
            ColorTone.VIVID -> lerp(OpenShelfColors.LightLine, primary, 0.22f)
        }
        val lineSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightLineSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightLineSubtle, primary, 0.08f)
            ColorTone.VIVID -> lerp(OpenShelfColors.LightLineSubtle, primary, 0.15f)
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
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = surface,
            surfaceContainer = surfaceSubtle,
            surfaceContainerHigh = lerp(surfaceSubtle, Color.Black, 0.03f),
            surfaceContainerHighest = lerp(surfaceSubtle, Color.Black, 0.06f),
            outline = line,
            outlineVariant = lineSubtle,
            error = OpenShelfColors.DangerLight,
        )
    }
}

internal fun resolveBoooqdGlassTokens(
    isDark: Boolean,
    colorScheme: ColorScheme,
    colorTone: ColorTone,
): BoooqdGlassTokens {
    val isTinted = colorTone != ColorTone.NEUTRAL
    val tintAmount = when (colorTone) {
        ColorTone.NEUTRAL -> 0f
        ColorTone.TINTED -> 0.025f
        ColorTone.VIVID -> 0.055f
    }

    return if (isDark) {
        val subtleBase = if (isTinted) lerp(Color(0xFF0D0D0F), colorScheme.primary, tintAmount * 1.4f) else Color(0xFF0D0D0F)
        BoooqdGlassTokens(
            isDark = true,
            barBg = Color(0xFF000000),
            orbBg = Color(0xFF0A0A0C),
            cardBg = Color(0xFF000000),
            cardSubtleBg = subtleBase,
            sheetBg = Color(0xFF000000),
            pillBg = subtleBase,
            border = Color(0x1EFFFFFF),
            borderSubtle = Color(0x14FFFFFF),
            topHighlight = Color(0x28FFFFFF),
            lensBg = colorScheme.primary.copy(alpha = 0.18f),
            lensBorder = colorScheme.primary.copy(alpha = 0.36f),
            auraPrimary = colorScheme.primary.copy(alpha = 0.08f),
            auraSecondary = colorScheme.tertiary.copy(alpha = 0.05f),
            prismCyan = Color(0xFF22D3EE),
            prismViolet = Color(0xFFA78BFA),
            prismAmber = Color(0xFFFBBF24),
        )
    } else {
        val cardBase = if (colorTone == ColorTone.VIVID) {
            lerp(Color(0xFFFFFFFF), colorScheme.primaryContainer, 0.20f)
        } else {
            Color(0xFFFFFFFF)
        }
        val subtleBase = if (isTinted) {
            lerp(OpenShelfColors.LightSurfaceSubtle, colorScheme.primaryContainer, 0.48f)
        } else {
            OpenShelfColors.LightSurfaceSubtle
        }
        BoooqdGlassTokens(
            isDark = false,
            barBg = cardBase.copy(alpha = 0.88f),
            orbBg = cardBase.copy(alpha = 0.94f),
            cardBg = cardBase,
            cardSubtleBg = subtleBase,
            sheetBg = cardBase.copy(alpha = 0.95f),
            pillBg = subtleBase,
            border = Color(0x18000000),
            borderSubtle = Color(0x0E000000),
            topHighlight = Color(0xC8FFFFFF),
            lensBg = colorScheme.primary.copy(alpha = 0.11f),
            lensBorder = colorScheme.primary.copy(alpha = 0.26f),
            auraPrimary = colorScheme.primary.copy(alpha = 0.05f),
            auraSecondary = colorScheme.tertiary.copy(alpha = 0.03f),
            prismCyan = Color(0xFF06B6D4),
            prismViolet = Color(0xFF7C3AED),
            prismAmber = Color(0xFFF59E0B),
        )
    }
}

val BoooqdShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun OpenShelfTheme(
    themeSetting: AppThemeSetting = AppThemeSetting.LIGHT,
    palette: BrandPalette = BrandPalette.EVERGREEN,
    colorTone: ColorTone = ColorTone.NEUTRAL,
    lang: AppLang = AppLang.EN,
    glassStyle: BottomNavGlassStyle = BottomNavGlassStyle.BLUR,
    glassFrostLevel: Float = 0.72f,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeSetting) {
        AppThemeSetting.DARK -> true
        AppThemeSetting.LIGHT -> false
        AppThemeSetting.SYSTEM -> isSystemInDarkTheme()
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                runCatching {
                    val controller = WindowInsetsControllerCompat(window, view)
                    controller.isAppearanceLightStatusBars = !isDark
                    controller.isAppearanceLightNavigationBars = !isDark
                }
            }
        }
    }

    val colorScheme = remember(isDark, palette, colorTone) {
        resolveBoooqdColorScheme(isDark = isDark, palette = palette, colorTone = colorTone)
    }
    val glassTokens = remember(isDark, colorScheme, colorTone) {
        resolveBoooqdGlassTokens(isDark = isDark, colorScheme = colorScheme, colorTone = colorTone)
    }

    val motionPolicy = LocalBoooqdMotionPolicy.current
    val beamClock: (() -> Float)? = if (!motionPolicy.reducedMotion && motionPolicy.allowDecorativeEffects) {
        val beamTransition = rememberInfiniteTransition(label = "boooqd_global_beam")
        val beamProgress = beamTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 6800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "boooqd_global_beam_progress",
        )
        remember(beamProgress) { { beamProgress.value } }
    } else {
        null
    }

    CompositionLocalProvider(
        LocalBoooqdGlass provides glassTokens,
        LocalBoooqdGlassStyle provides glassStyle,
        LocalBoooqdGlassFrost provides glassFrostLevel.coerceIn(0.25f, 1.0f),
        LocalBoooqdBorderBeamClock provides beamClock,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildBoooqdTypography(isBengali = lang == AppLang.BN),
            shapes = BoooqdShapes,
            content = content,
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
