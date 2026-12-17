package com.example.openshelf.core

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.ReaderTheme

/**
 * Pure, unit-testable color-matrix math for the native PDF Reader.
 *
 * - [PdfInvertMode.SMART]: Soft OLED dark inversion followed by a 180° Rec.709 hue rotation
 *   (`H_180 * M_softInvert`). White pages become deep charcoal (`#0C0E12`), black text becomes
 *   crisp off-white (`#F0F2F5`), while photos, illustrations, and colored headings preserve their
 *   natural hues (reds stay red, blues stay blue, greens stay green).
 * - [PdfInvertMode.CLASSIC]: Pure high-contrast dark negative for crisp text-only / B&W scans.
 * - [PdfInvertMode.OFF]: Respects the chosen [ReaderTheme] tint without forcing inversion, so
 *   turning inversion off in Night/Dark mode genuinely shows un-inverted pages on a dark canvas.
 */
object PdfColorFilters {

    private val invertCount = PdfInvertMode.entries.size
    private val cachedMatrices: Array<FloatArray?> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(ReaderTheme.entries.size * invertCount) { idx ->
            val theme = ReaderTheme.entries[idx / invertCount]
            val mode = PdfInvertMode.entries[idx % invertCount]
            computeColorMatrixValues(theme, mode)
        }
    }
    private val cachedFilters: Array<ColorFilter?> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        Array(ReaderTheme.entries.size * invertCount) { idx ->
            cachedMatrices[idx]?.let { ColorFilter.colorMatrix(ColorMatrix(it)) }
        }
    }

    /**
     * Returns cached raw 4x5 [ColorMatrix] values for the requested [theme] and [invertMode],
     * or `null` when no filter is needed (native original Paper page).
     */
    fun buildColorMatrixValues(
        theme: ReaderTheme,
        invertMode: PdfInvertMode,
    ): FloatArray? = cachedMatrices[theme.ordinal * invertCount + invertMode.ordinal]

    private fun computeColorMatrixValues(
        theme: ReaderTheme,
        invertMode: PdfInvertMode,
    ): FloatArray? {
        return when (invertMode) {
            PdfInvertMode.SMART -> {
                // Step 1: Soft inversion (white 255 -> ~10 OLED charcoal, black 0 -> 244 crisp off-white)
                val softInvert = ColorMatrix(
                    floatArrayOf(
                        -0.92f, 0f, 0f, 0f, 244f,
                        0f, -0.92f, 0f, 0f, 244f,
                        0f, 0f, -0.92f, 0f, 244f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                // Step 2: 180° Rec.709 luminance-preserving hue rotation (cos=-1, sin=0)
                // Keeps neutral grays identical (row sum = 1.0) while restoring inverted color hues!
                val hueRotate180 = ColorMatrix(
                    floatArrayOf(
                        -0.574f, 1.430f, 0.144f, 0f, 0f,
                        0.426f, 0.430f, 0.144f, 0f, 0f,
                        0.426f, 1.430f, -0.856f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
                // Apply softInvert first, then hueRotate180: combined = hueRotate180 * softInvert
                hueRotate180.timesAssign(softInvert)

                // If paired with Sepia theme, add a subtle warm shift for late-night eye comfort
                if (theme == ReaderTheme.SEPIA) {
                    val warm = ColorMatrix(
                        floatArrayOf(
                            1.02f, 0f, 0f, 0f, 4f,
                            0f, 0.96f, 0f, 0f, 0f,
                            0f, 0f, 0.86f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f,
                        )
                    )
                    warm.timesAssign(hueRotate180)
                    warm.values
                } else {
                    hueRotate180.values
                }
            }

            PdfInvertMode.CLASSIC -> {
                floatArrayOf(
                    -0.94f, 0f, 0f, 0f, 246f,
                    0f, -0.94f, 0f, 0f, 246f,
                    0f, 0f, -0.94f, 0f, 246f,
                    0f, 0f, 0f, 1f, 0f,
                )
            }

            PdfInvertMode.OFF -> {
                when (theme) {
                    ReaderTheme.PAPER -> null
                    ReaderTheme.SEPIA -> floatArrayOf(
                        0.97f, 0f, 0f, 0f, 0f,
                        0f, 0.91f, 0f, 0f, 0f,
                        0f, 0f, 0.78f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                    ReaderTheme.SLATE -> floatArrayOf(
                        0.87f, 0f, 0f, 0f, 0f,
                        0f, 0.89f, 0f, 0f, 0f,
                        0f, 0f, 0.94f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                    // Night theme with inversion OFF: gentle dim without inverting colors
                    ReaderTheme.DARK -> floatArrayOf(
                        0.82f, 0f, 0f, 0f, 0f,
                        0f, 0.82f, 0f, 0f, 0f,
                        0f, 0f, 0.84f, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                }
            }
        }
    }

    fun buildColorFilter(theme: ReaderTheme, invertMode: PdfInvertMode): ColorFilter? =
        cachedFilters[theme.ordinal * invertCount + invertMode.ordinal]

    /**
     * Background color for the PDF page card surface & loading placeholder so inverted/dark pages
     * never show bright white edges or flashing white cards.
     */
    fun pageSurfaceColor(theme: ReaderTheme, invertMode: PdfInvertMode): Color {
        if (invertMode != PdfInvertMode.OFF) {
            return if (theme == ReaderTheme.SEPIA) Color(0xFF17130F) else Color(0xFF0E1014)
        }
        return when (theme) {
            ReaderTheme.PAPER -> Color.White
            ReaderTheme.SEPIA -> Color(0xFFF6ECDA)
            ReaderTheme.SLATE -> Color(0xFFDFE4EE)
            ReaderTheme.DARK -> Color(0xFFD2D4D8)
        }
    }

    /**
     * Reader canvas background behind PDF pages.
     * Automatically shifts to sleek OLED dark whenever inversion is enabled so dark inverted pages
     * never sit inside a glaring white background.
     */
    fun canvasBackgroundColor(theme: ReaderTheme, invertMode: PdfInvertMode): Color {
        if (invertMode != PdfInvertMode.OFF) {
            return when (theme) {
                ReaderTheme.SEPIA -> Color(0xFF110E0B)
                ReaderTheme.SLATE -> Color(0xFF0F141D)
                else -> Color(0xFF000000)
            }
        }
        return when (theme) {
            ReaderTheme.PAPER -> Color(0xFFEAECEF)
            ReaderTheme.SEPIA -> Color(0xFFEDE0C8)
            ReaderTheme.SLATE -> Color(0xFF1E2430)
            ReaderTheme.DARK -> Color(0xFF000000)
        }
    }

    fun isDarkChrome(theme: ReaderTheme, invertMode: PdfInvertMode): Boolean {
        return invertMode != PdfInvertMode.OFF || theme == ReaderTheme.DARK || theme == ReaderTheme.SLATE
    }

    /**
     * Helper for JVM unit tests: applies a 4x5 [matrix] to an 8-bit RGB triple `(r, g, b)`.
     */
    fun applyMatrixToRgb(matrix: FloatArray, r: Float, g: Float, b: Float): Triple<Float, Float, Float> {
        val outR = (matrix[0] * r + matrix[1] * g + matrix[2] * b + matrix[4]).coerceIn(0f, 255f)
        val outG = (matrix[5] * r + matrix[6] * g + matrix[7] * b + matrix[9]).coerceIn(0f, 255f)
        val outB = (matrix[10] * r + matrix[11] * g + matrix[12] * b + matrix[14]).coerceIn(0f, 255f)
        return Triple(outR, outG, outB)
    }
}
