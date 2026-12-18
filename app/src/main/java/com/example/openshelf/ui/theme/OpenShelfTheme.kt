package com.example.openshelf.ui.theme

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.core.view.WindowInsetsControllerCompat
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
    val LightLine = Color(0xFFC2C9D6)
    val LightLineSubtle = Color(0xFFD6DCE6)

    // Pure OLED Black Dark Tokens
    val DarkBg = Color(0xFF000000)
    val DarkSurface = Color(0xFF000000)
    val DarkSurfaceElevated = Color(0xFF0E1015)
    val DarkSurfaceSubtle = Color(0xFF0A0B0F)
    val DarkInk = Color(0xFFFFFFFF)
    val DarkMuted = Color(0xFFA8ABB8)
    val DarkLine = Color(0xFF343844)
    val DarkLineSubtle = Color(0xFF252833)

    // Vote & Status Accents
    val VoteRustLight = Color(0xFF9A3412)
    val VoteBgLight = Color(0xFFFAF1EC)
    val VoteAmberDark = Color(0xFFF59E0B)
    val VoteBgDark = Color(0xFF191004)
    val DangerLight = Color(0xFFB42318)
    val DangerDark = Color(0xFFF87171)
}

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
    width: Dp = 1.dp,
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
): BorderStroke {
    val glass = LocalBoooqdGlass.current
    val selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
    return remember(selected, enabled, glass.border, glass.borderSubtle, selectedBorderColor) {
        BorderStroke(
            width = if (selected && enabled) 1.dp else 0.75.dp,
            color = when {
                !enabled -> glass.borderSubtle
                selected -> selectedBorderColor
                else -> glass.border
            },
        )
    }
}

object BoooqdChipDefaults {
    val Height: Dp = 30.dp
    val MinWidth: Dp = 54.dp
    val Shape: Shape = CircleShape
    val HorizontalPadding: Dp = 9.dp
    val VerticalPadding: Dp = 3.dp
    val IconSpacing: Dp = 4.dp
    val IconSize: Dp = 14.dp
}

/**
 * Universal compact, fully-rounded ("googly edge") pill chip shared across all screens.
 * Maintains 48.dp touch target accessibility on the outer hit container while rendering
 * a uniform, sleek 30.dp visual pill with tight text-to-border spacing.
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
    val glass = LocalBoooqdGlass.current
    val containerColor = when {
        !enabled -> glass.cardSubtleBg.copy(alpha = 0.45f)
        selected -> MaterialTheme.colorScheme.primaryContainer
        else -> glass.orbBg
    }
    val contentColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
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
    containerColor: Color = LocalBoooqdGlass.current.pillBg,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    border: BorderStroke? = BorderStroke(0.75.dp, LocalBoooqdGlass.current.border),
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
    shape: Shape = RoundedCornerShape(20.dp),
    tone: BoooqdGlassTone = BoooqdGlassTone.CARD,
    borderColor: Color = LocalBoooqdGlass.current.border,
    topHighlightColor: Color = LocalBoooqdGlass.current.topHighlight,
    borderWidth: Dp = 0.75.dp,
    shadowElevation: Dp = 0.dp,
    prismStrength: Float = 0f,
    prismAnimated: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val glass = LocalBoooqdGlass.current
    val primary = MaterialTheme.colorScheme.primary
    val fillColor = tone.resolveColor(glass)
    val usePrism = prismStrength > 0.01f

    val safeBorderWidth = borderWidth.coerceAtLeast(0.dp)
    val safeShadowElevation = shadowElevation.coerceAtLeast(0.dp)

    val stroke = if (safeBorderWidth > 0.dp) {
        if (usePrism) {
            remember(safeBorderWidth, topHighlightColor, borderColor, glass.isDark) {
                BorderStroke(
                    width = safeBorderWidth,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            topHighlightColor,
                            borderColor.copy(alpha = (borderColor.alpha * 0.72f).coerceAtLeast(0.06f)),
                            topHighlightColor.copy(alpha = if (glass.isDark) 0.24f else 0.58f),
                        ),
                    ),
                )
            }
        } else {
            boooqdGlassStroke(
                borderColor = borderColor,
                topHighlightColor = topHighlightColor,
                width = safeBorderWidth,
            )
        }
    } else {
        null
    }

    val glassContent: @Composable () -> Unit = if (usePrism) {
        @Composable {
            val touchState = remember { PrismWarpTouchState() }
            val phaseState = rememberPrismWarpPhase(animated = prismAnimated)
            val shader = rememberPrismShaderHandle()
            Box(
                propagateMinConstraints = true,
                modifier = Modifier
                    .prismPointerWarp(touchState = touchState, enabled = enabled && prismAnimated)
                    .drawBehind {
                        drawPrismWarpGlassInterior(
                            glass = glass,
                            cornerRadiusPx = (size.height * 0.5f).coerceAtLeast(1f),
                            phaseRad = phaseState.value,
                            touchState = touchState,
                            prismStrength = prismStrength,
                            cachedShader = shader,
                        )
                    },
            ) {
                content()
            }
        }
    } else {
        content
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
            shadowElevation = safeShadowElevation,
            content = glassContent,
        )
    } else {
        Surface(
            modifier = modifier,
            shape = shape,
            color = fillColor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = stroke,
            shadowElevation = safeShadowElevation,
            content = glassContent,
        )
    }
}

@Composable
fun BoooqdAtmosphericBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val solidBackgroundState = animateColorAsState(
        targetValue = MaterialTheme.colorScheme.background,
        animationSpec = BoooqdMotion.silkyEnterTween(240),
        label = "backdrop_solid_bg",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind { drawRect(solidBackgroundState.value) },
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
        val bg = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkBg
            ColorTone.TINTED -> Color(
                red = primary.red * 0.018f,
                green = primary.green * 0.018f,
                blue = primary.blue * 0.018f,
            )
            ColorTone.VIVID -> Color(
                red = primary.red * 0.038f,
                green = primary.green * 0.038f,
                blue = primary.blue * 0.038f,
            )
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurface
            ColorTone.TINTED -> Color(
                red = primary.red * 0.022f,
                green = primary.green * 0.022f,
                blue = primary.blue * 0.022f,
            )
            ColorTone.VIVID -> Color(
                red = primary.red * 0.044f,
                green = primary.green * 0.044f,
                blue = primary.blue * 0.044f,
            )
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceSubtle, primary, 0.020f)
            ColorTone.VIVID -> lerp(Color(0xFF07070A), primary, 0.045f)
        }
        val surfaceElevated = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.DarkSurfaceElevated
            ColorTone.TINTED -> lerp(OpenShelfColors.DarkSurfaceElevated, primary, 0.022f)
            ColorTone.VIVID -> lerp(Color(0xFF0A0B0F), primary, 0.050f)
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
            ColorTone.TINTED -> lerp(OpenShelfColors.LightBg, container, 0.56f)
            ColorTone.VIVID -> lerp(lerp(OpenShelfColors.LightBg, container, 0.88f), primary, 0.032f)
        }
        val surface = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurface
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurface, container, 0.30f)
            ColorTone.VIVID -> lerp(OpenShelfColors.LightSurface, container, 0.55f)
        }
        val surfaceSubtle = when (colorTone) {
            ColorTone.NEUTRAL -> OpenShelfColors.LightSurfaceSubtle
            ColorTone.TINTED -> lerp(OpenShelfColors.LightSurfaceSubtle, container, 0.68f)
            ColorTone.VIVID -> lerp(lerp(OpenShelfColors.LightSurfaceSubtle, container, 0.85f), primary, 0.045f)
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
            surfaceContainerLow = lerp(surface, surfaceSubtle, 0.55f),
            surfaceContainer = surfaceSubtle,
            surfaceContainerHigh = lerp(surfaceSubtle, lineSubtle, 0.40f),
            surfaceContainerHighest = lerp(surfaceSubtle, lineSubtle, 0.72f),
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
    val glassTintStrength = when (colorTone) {
        ColorTone.NEUTRAL -> 0.03f
        ColorTone.TINTED -> 0.055f
        ColorTone.VIVID -> 0.11f
    }
    val auraPrimaryAlpha = when (colorTone) {
        ColorTone.NEUTRAL -> if (isDark) 0.10f else 0.07f
        ColorTone.TINTED -> if (isDark) 0.14f else 0.09f
        ColorTone.VIVID -> if (isDark) 0.20f else 0.13f
    }
    val auraSecondaryAlpha = when (colorTone) {
        ColorTone.NEUTRAL -> if (isDark) 0.07f else 0.05f
        ColorTone.TINTED -> if (isDark) 0.10f else 0.07f
        ColorTone.VIVID -> if (isDark) 0.15f else 0.10f
    }

    return if (isDark) {
        val barBase = when (colorTone) {
            ColorTone.NEUTRAL -> Color.Black
            ColorTone.TINTED -> lerp(Color(0xFF020203), colorScheme.primary, 0.018f)
            ColorTone.VIVID -> lerp(Color(0xFF030305), colorScheme.primary, 0.040f)
        }
        val cardBase = when (colorTone) {
            ColorTone.NEUTRAL -> Color(0xFF020203)
            ColorTone.TINTED -> lerp(Color(0xFF030305), colorScheme.primary, 0.020f)
            ColorTone.VIVID -> lerp(Color(0xFF050508), colorScheme.primary, 0.045f)
        }
        val sheetBase = when (colorTone) {
            ColorTone.NEUTRAL -> Color(0xFF020204)
            ColorTone.TINTED -> lerp(Color(0xFF030306), colorScheme.primary, 0.020f)
            ColorTone.VIVID -> lerp(Color(0xFF05060A), colorScheme.primary, 0.040f)
        }
        val cardAlpha = if (colorTone == ColorTone.TINTED) 0.84f else 0.86f
        val subtleAlpha = if (colorTone == ColorTone.TINTED) 0.62f else 0.66f
        val pillAlpha = if (colorTone == ColorTone.TINTED) 0.74f else 0.78f
        val borderColor = when (colorTone) {
            ColorTone.NEUTRAL -> Color(0x2DFFFFFF)
            ColorTone.TINTED -> lerp(Color(0x28FFFFFF), colorScheme.primary.copy(alpha = 0.28f), 0.28f)
            ColorTone.VIVID -> lerp(Color(0x2DFFFFFF), colorScheme.primary.copy(alpha = 0.34f), 0.35f)
        }
        BoooqdGlassTokens(
            isDark = true,
            barBg = barBase.copy(alpha = 0.86f),
            orbBg = cardBase.copy(alpha = 0.88f),
            cardBg = cardBase.copy(alpha = cardAlpha),
            cardSubtleBg = cardBase.copy(alpha = subtleAlpha),
            sheetBg = sheetBase.copy(alpha = 0.97f),
            pillBg = cardBase.copy(alpha = pillAlpha),
            border = borderColor,
            borderSubtle = Color(0x18FFFFFF),
            topHighlight = if (colorTone == ColorTone.TINTED) Color(0x3EFFFFFF) else Color(0x4DFFFFFF),
            lensBg = colorScheme.primary.copy(alpha = if (colorTone == ColorTone.TINTED) 0.16f else 0.20f),
            lensBorder = colorScheme.primary.copy(alpha = if (colorTone == ColorTone.TINTED) 0.36f else 0.44f),
            auraPrimary = colorScheme.primary.copy(alpha = auraPrimaryAlpha),
            auraSecondary = colorScheme.tertiary.copy(alpha = auraSecondaryAlpha),
            prismCyan = Color(0xFF22D3EE),
            prismViolet = Color(0xFFA78BFA),
            prismAmber = Color(0xFFFBBF24),
        )
    } else {
        val barBase = when (colorTone) {
            ColorTone.NEUTRAL -> lerp(Color(0xFFFFFFFF), colorScheme.primary, glassTintStrength * 0.45f)
            ColorTone.TINTED -> lerp(Color.White, colorScheme.background, 0.42f)
            ColorTone.VIVID -> lerp(Color.White, colorScheme.primaryContainer, 0.55f)
        }
        val cardBase = when (colorTone) {
            ColorTone.NEUTRAL -> lerp(Color(0xFFFFFFFF), colorScheme.primary, glassTintStrength * 0.5f)
            ColorTone.TINTED -> lerp(Color.White, colorScheme.background, 0.48f)
            ColorTone.VIVID -> lerp(Color.White, colorScheme.primaryContainer, 0.62f)
        }
        val subtleBase = when (colorTone) {
            ColorTone.NEUTRAL -> lerp(Color(0xFFF3F6FB), colorScheme.primary, glassTintStrength * 0.6f)
            ColorTone.TINTED -> lerp(colorScheme.background, colorScheme.primaryContainer, 0.45f)
            ColorTone.VIVID -> lerp(colorScheme.background, colorScheme.primaryContainer, 0.72f)
        }
        BoooqdGlassTokens(
            isDark = false,
            barBg = barBase.copy(alpha = if (colorTone == ColorTone.TINTED) 0.78f else 0.80f),
            orbBg = cardBase.copy(alpha = if (colorTone == ColorTone.TINTED) 0.82f else 0.86f),
            cardBg = cardBase.copy(alpha = if (colorTone == ColorTone.TINTED) 0.70f else 0.76f),
            cardSubtleBg = subtleBase.copy(alpha = if (colorTone == ColorTone.TINTED) 0.56f else 0.66f),
            sheetBg = barBase.copy(alpha = 0.95f),
            pillBg = subtleBase.copy(alpha = if (colorTone == ColorTone.TINTED) 0.64f else 0.74f),
            border = colorScheme.primary.copy(alpha = if (colorTone == ColorTone.TINTED) 0.18f else 0.22f).let { tintBorder ->
                lerp(Color(0x2809090B), tintBorder, 0.35f)
            },
            borderSubtle = Color(0x1A09090B),
            topHighlight = if (colorTone == ColorTone.TINTED) Color(0xD8FFFFFF) else Color(0xFCFFFFFF),
            lensBg = colorScheme.primary.copy(alpha = 0.11f),
            lensBorder = colorScheme.primary.copy(alpha = 0.28f),
            auraPrimary = colorScheme.primary.copy(alpha = auraPrimaryAlpha),
            auraSecondary = colorScheme.tertiary.copy(alpha = auraSecondaryAlpha),
            prismCyan = Color(0xFF06B6D4),
            prismViolet = Color(0xFF7C3AED),
            prismAmber = Color(0xFFF59E0B),
        )
    }
}

val BoooqdShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun OpenShelfTheme(
    themeSetting: AppThemeSetting = AppThemeSetting.LIGHT,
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

    CompositionLocalProvider(LocalBoooqdGlass provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildBoooqdTypography(isBengali = lang == AppLang.BN),
            shapes = BoooqdShapes,
            content = content,
        )
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
