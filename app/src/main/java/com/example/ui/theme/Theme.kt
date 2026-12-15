package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PdfForgeDarkColorScheme = darkColorScheme(
    primary = CopperPrimary,
    onPrimary = CopperOnPrimary,
    primaryContainer = CopperContainer,
    onPrimaryContainer = CopperOnContainer,
    secondary = EmeraldSecondary,
    onSecondary = EmeraldOnSecondary,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldOnContainer,
    tertiary = CyanTertiary,
    onTertiary = CyanOnTertiary,
    tertiaryContainer = CyanContainer,
    onTertiaryContainer = CyanOnContainer,
    background = ObsidianBg,
    onBackground = InkWhite,
    surface = SlateSurface,
    onSurface = InkWhite,
    surfaceVariant = GraphiteSurfaceVariant,
    onSurfaceVariant = InkMuted,
    surfaceContainerHigh = SteelSurfaceHigh,
    outline = HairlineOutline,
    outlineVariant = HairlineOutlineVariant,
    error = ErrorCrimson,
    errorContainer = ErrorCrimsonContainer,
)

private val PdfForgeLightColorScheme = lightColorScheme(
    primary = CopperPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = CopperContainerLight,
    onPrimaryContainer = CopperOnContainerLight,
    secondary = EmeraldSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = EmeraldContainerLight,
    onSecondaryContainer = EmeraldOnContainerLight,
    tertiary = CyanTertiaryLight,
    onTertiary = Color.White,
    tertiaryContainer = CyanContainerLight,
    onTertiaryContainer = CyanOnContainerLight,
    background = PaperBgLight,
    onBackground = InkDarkLight,
    surface = CardWhiteLight,
    onSurface = InkDarkLight,
    surfaceVariant = SoftStoneVariantLight,
    onSurfaceVariant = InkMutedLight,
    outline = BorderLight,
    outlineVariant = SoftStoneVariantLight,
)

@Composable
fun PdfForgeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PdfForgeDarkColorScheme else PdfForgeLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content,
    )
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    PdfForgeTheme(darkTheme = darkTheme, content = content)
}
