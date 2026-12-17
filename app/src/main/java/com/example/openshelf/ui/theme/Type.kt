package com.example.openshelf.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

// Static single-weight Google Fonts in res/font/:
// Mapping ONLY FontWeight.Normal allows Android/Skia to synthesize Medium, SemiBold,
// Bold, and ExtraBold weights cleanly instead of flattening all weights to Regular.
val DisplayFontFamily = FontFamily(
    Font(R.font.literata, FontWeight.Normal),
)

val BengaliDisplayFontFamily = FontFamily(
    Font(R.font.noto_serif_bengali, FontWeight.Normal),
)

val GeometricDisplayFontFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
)

val BodyFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
)

val BengaliBodyFontFamily = FontFamily(
    Font(R.font.hind_siliguri, FontWeight.Normal),
)

val MonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
)

private val NativePlatformTextStyle = PlatformTextStyle(includeFontPadding = false)

fun buildBoooqdTypography(isBengali: Boolean): Typography {
    val display = if (isBengali) BengaliDisplayFontFamily else DisplayFontFamily
    val geometric = if (isBengali) BengaliBodyFontFamily else GeometricDisplayFontFamily
    val body = if (isBengali) BengaliBodyFontFamily else BodyFontFamily

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 54.sp,
            lineHeight = if (isBengali) 68.sp else 60.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.5).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 42.sp,
            lineHeight = if (isBengali) 54.sp else 48.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.35).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        displaySmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp,
            lineHeight = if (isBengali) 42.sp else 38.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.3).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        headlineLarge = TextStyle(
            fontFamily = geometric,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            lineHeight = if (isBengali) 36.sp else 33.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.25).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        headlineMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 23.sp,
            lineHeight = if (isBengali) 32.sp else 29.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.15).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = if (isBengali) 28.sp else 26.sp,
            letterSpacing = if (isBengali) 0.sp else (-0.1).sp,
            platformStyle = NativePlatformTextStyle,
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = if (isBengali) 26.sp else 24.sp,
            letterSpacing = 0.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            lineHeight = if (isBengali) 23.sp else 21.sp,
            letterSpacing = if (isBengali) 0.sp else 0.05.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        titleSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = if (isBengali) 20.sp else 19.sp,
            letterSpacing = if (isBengali) 0.sp else 0.05.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 15.5.sp,
            lineHeight = if (isBengali) 24.sp else 23.sp,
            letterSpacing = 0.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = if (isBengali) 22.sp else 20.sp,
            letterSpacing = if (isBengali) 0.sp else 0.1.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = if (isBengali) 18.5.sp else 17.sp,
            letterSpacing = if (isBengali) 0.sp else 0.15.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = if (isBengali) 20.sp else 19.sp,
            letterSpacing = if (isBengali) 0.sp else 0.1.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = if (isBengali) 17.sp else 16.sp,
            letterSpacing = if (isBengali) 0.sp else 0.2.sp,
            platformStyle = NativePlatformTextStyle,
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = if (isBengali) 15.5.sp else 14.sp,
            letterSpacing = if (isBengali) 0.sp else 0.25.sp,
            platformStyle = NativePlatformTextStyle,
        ),
    )
}

val AppTypography = buildBoooqdTypography(isBengali = false)
