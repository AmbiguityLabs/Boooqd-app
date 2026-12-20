package com.example.openshelf.ui.screens

import androidx.compose.ui.graphics.Color

/**
 * Research-backed CamScanner dark viewfinder palette:
 * - Pure black viewfinder (`#000000`) & dark chrome (`#121212`, `#1E1E1E`) maximize paper edge contrast
 * - Signature deep teal (`#019C82`) for primary actions & active pills
 * - Vibrant mint-teal (`#19BCAA` / `#21B6A8`) for active lens/mode/filter highlights & lock frame
 * - High-contrast coral badge (`#FF5252`) for the multi-page PDF slot counter
 * - Muted gray (`#9E9E9E`) for inactive mode labels so active mode stands out immediately
 */
internal object ScannerPalette {
    val ViewfinderBlack = Color(0xFF000000)
    val ChromeDark = Color(0xFF121212)
    val ChromeElevated = Color(0xFF1E1E1E)
    val ChromeBorder = Color(0xFF2E3336)

    val TealDeep = Color(0xFF019C82)
    val TealMint = Color(0xFF19BCAA)
    val TealAqua = Color(0xFF21B6A8)
    val TealTint = Color(0x2E19BCAA)

    val BadgeRed = Color(0xFFFF5252)
    val ActiveWhite = Color(0xFFFFFFFF)
    val InactiveGray = Color(0xFF9E9E9E)
    val GridWhite = Color(0x47FFFFFF)
    val GuideWhite = Color(0x80FFFFFF)
}
