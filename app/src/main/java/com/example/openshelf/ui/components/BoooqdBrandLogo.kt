package com.example.openshelf.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics

/**
 * Exact 1:1 native Jetpack Compose vector port of `src/components/ui/BrandLogo.tsx`
 * from AmbiguityLabs/BookvoidBd (`boooqd` electric cobalt-to-violet origami B mark).
 *
 * ViewBox: 0 0 1024 1024 — preserves all 7 origami paths, all 5 exact gradients,
 * and both negative-space facet cutouts via BlendMode.DstOut.
 */
@Composable
fun BoooqdBrandLogo(
    modifier: Modifier = Modifier,
    showBadge: Boolean = false,
    contentDescriptionText: String? = "boooqd",
) {
    Canvas(
        modifier = modifier
            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
            .semantics {
                if (contentDescriptionText != null) {
                    contentDescription = contentDescriptionText
                    role = Role.Image
                }
            },
    ) {
        val sx = size.width / 1024f
        val sy = size.height / 1024f
        val unit = minOf(sx, sy)
        val dx = (size.width - 1024f * unit) * 0.5f
        val dy = (size.height - 1024f * unit) * 0.5f

        withTransform({
            translate(dx, dy)
            scale(unit, unit, pivot = Offset.Zero)
        }) {
            if (showBadge) {
                val badgeBg = Brush.linearGradient(
                    colors = listOf(Color(0xFFF8FAFF), Color(0xFFEEF2FF)),
                    start = Offset(0f, 0f),
                    end = Offset(1024f, 1024f),
                )
                drawRoundRect(
                    brush = badgeBg,
                    topLeft = Offset(16f, 16f),
                    size = Size(992f, 992f),
                    cornerRadius = CornerRadius(236f, 236f),
                )
                drawRoundRect(
                    color = Color(0xFF123BFF).copy(alpha = 0.18f),
                    topLeft = Offset(16f, 16f),
                    size = Size(992f, 992f),
                    cornerRadius = CornerRadius(236f, 236f),
                    style = Stroke(width = 18f),
                )
            }

            val tx = if (showBadge) 46.2f else -36.13f
            val ty = if (showBadge) 38.6f else -52.44f
            val groupScale = if (showBadge) 0.76f else 0.906f

            withTransform({
                translate(tx, ty)
                scale(groupScale, groupScale, pivot = Offset.Zero)
            }) {
                // Exact gradients from BrandLogo.tsx
                val navyGrad = Brush.linearGradient(
                    0f to Color(0xFF1733AD),
                    0.55f to Color(0xFF0A1B70),
                    1f to Color(0xFF050F4D),
                    start = Offset(153f, 369f),
                    end = Offset(901f, 970f),
                )
                val topGrad = Brush.linearGradient(
                    0f to Color(0xFF0D68FF),
                    0.48f to Color(0xFF2245FF),
                    1f to Color(0xFF8A00FF),
                    start = Offset(500f, 274f),
                    end = Offset(1027f, 440f),
                )
                val bottomGrad = Brush.linearGradient(
                    0f to Color(0xFF0A239E),
                    0.50f to Color(0xFF2337F5),
                    1f to Color(0xFFB000FF),
                    start = Offset(493f, 665f),
                    end = Offset(1074f, 880f),
                )
                val sheenGrad = Brush.linearGradient(
                    0f to Color(0xFF7CC6FF).copy(alpha = 0.58f),
                    0.55f to Color(0xFF9A8CFF).copy(alpha = 0.22f),
                    1f to Color(0xFFE19EFF).copy(alpha = 0.06f),
                    start = Offset(503f, 274f),
                    end = Offset(1036f, 620f),
                )
                val creaseGrad = Brush.linearGradient(
                    0f to Color(0xFF020833).copy(alpha = 0.45f),
                    1f to Color(0xFF020833).copy(alpha = 0f),
                    start = Offset(484f, 369f),
                    end = Offset(657f, 564f),
                )

                // 1. Diagonal spine
                val spinePath = Path().apply {
                    moveTo(153f, 970f)
                    lineTo(500f, 369f)
                    lineTo(657f, 447f)
                    lineTo(525f, 685f)
                    lineTo(814f, 522f)
                    lineTo(901f, 623f)
                    lineTo(493f, 800f)
                    lineTo(303f, 899f)
                    lineTo(490f, 802f)
                    lineTo(562f, 932f)
                    close()
                }
                drawPath(spinePath, brush = navyGrad)

                // 2. Spine edge light catch
                val edgeLightPath = Path().apply {
                    moveTo(153f, 970f)
                    lineTo(500f, 369f)
                    lineTo(516f, 377f)
                    lineTo(186f, 953f)
                    close()
                }
                drawPath(edgeLightPath, color = Color(0xFF4A77FF).copy(alpha = 0.38f))

                // 3. Upper wing
                val upperWingPath = Path().apply {
                    moveTo(500f, 370f)
                    lineTo(544f, 287f)
                    quadraticTo(550f, 274f, 565f, 277f)
                    lineTo(868f, 343f)
                    quadraticTo(887f, 347f, 901f, 365f)
                    lineTo(1001f, 482f)
                    quadraticTo(1027f, 512f, 994f, 536f)
                    lineTo(814f, 598f)
                    lineTo(525f, 685f)
                    lineTo(657f, 447f)
                    close()
                }
                drawPath(upperWingPath, brush = topGrad)

                // 4. Upper bevel specular sheen
                val upperSheenPath = Path().apply {
                    moveTo(503f, 370f)
                    lineTo(544f, 287f)
                    quadraticTo(550f, 274f, 565f, 277f)
                    lineTo(868f, 343f)
                    quadraticTo(887f, 347f, 901f, 365f)
                    lineTo(996f, 476f)
                    quadraticTo(1009f, 492f, 994f, 504f)
                    lineTo(882f, 406f)
                    quadraticTo(868f, 392f, 848f, 387f)
                    lineTo(556f, 322f)
                    close()
                }
                drawPath(upperSheenPath, brush = sheenGrad)

                // 5. Internal origami overlap crease
                val creasePath = Path().apply {
                    moveTo(500f, 369f)
                    lineTo(657f, 447f)
                    lineTo(592f, 564f)
                    lineTo(484f, 480f)
                    close()
                }
                drawPath(creasePath, brush = creaseGrad)

                // 6. Lower wing
                val lowerWingPath = Path().apply {
                    moveTo(727f, 677f)
                    lineTo(885f, 624f)
                    quadraticTo(905f, 617f, 919f, 635f)
                    lineTo(1042f, 752f)
                    quadraticTo(1074f, 783f, 1038f, 811f)
                    lineTo(939f, 884f)
                    quadraticTo(923f, 896f, 897f, 900f)
                    lineTo(562f, 932f)
                    lineTo(493f, 800f)
                    lineTo(836f, 737f)
                    close()
                }
                drawPath(lowerWingPath, brush = bottomGrad)

                // 7. Lower bevel specular sheen
                val lowerSheenPath = Path().apply {
                    moveTo(727f, 677f)
                    lineTo(885f, 624f)
                    quadraticTo(905f, 617f, 919f, 635f)
                    lineTo(1033f, 744f)
                    quadraticTo(1046f, 757f, 1036f, 771f)
                    lineTo(910f, 668f)
                    quadraticTo(897f, 657f, 878f, 663f)
                    lineTo(735f, 708f)
                    close()
                }
                drawPath(lowerSheenPath, brush = sheenGrad)

                // Exact SVG <mask> negative-space facet cutouts
                val cutoutTop = Path().apply {
                    moveTo(525f, 685f)
                    lineTo(814f, 522f)
                    lineTo(657f, 447f)
                    close()
                }
                val cutoutBottom = Path().apply {
                    moveTo(303f, 899f)
                    lineTo(493f, 800f)
                    lineTo(836f, 737f)
                    lineTo(562f, 932f)
                    close()
                }
                drawPath(cutoutTop, color = Color.Black, blendMode = BlendMode.DstOut)
                drawPath(cutoutBottom, color = Color.Black, blendMode = BlendMode.DstOut)
            }
        }
    }
}
