package com.example.openshelf.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Modern bold-rounded geometric vector icons inspired by SF Symbols / Lucide / Phosphor,
 * designed specifically for the floating Liquid Glass navigation capsule and orb.
 */
object BoooqdModernIcons {

    /** Bold rounded house with tiny doorway dash (matches modern fintech/glass nav style). */
    val HomeFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdHomeFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Outer smooth house silhouette
                moveTo(10.58f, 2.86f)
                curveTo(11.41f, 2.21f, 12.59f, 2.21f, 13.42f, 2.86f)
                lineTo(19.92f, 7.98f)
                curveTo(20.6f, 8.51f, 21f, 9.33f, 21f, 10.2f)
                lineTo(21f, 18.25f)
                curveTo(21f, 19.77f, 19.77f, 21f, 18.25f, 21f)
                lineTo(5.75f, 21f)
                curveTo(4.23f, 21f, 3f, 19.77f, 3f, 18.25f)
                lineTo(3f, 10.2f)
                curveTo(3f, 9.33f, 3.4f, 8.51f, 4.08f, 7.98f)
                close()
                // Clean pill cutout dash inside
                moveTo(9.75f, 15.8f)
                curveTo(9.34f, 15.8f, 9f, 16.14f, 9f, 16.55f)
                curveTo(9f, 16.96f, 9.34f, 17.3f, 9.75f, 17.3f)
                lineTo(14.25f, 17.3f)
                curveTo(14.66f, 17.3f, 15f, 16.96f, 15f, 16.55f)
                curveTo(15f, 16.14f, 14.66f, 15.8f, 14.25f, 15.8f)
                close()
            }
        }.build()
    }

    val HomeOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdHomeOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(3.75f, 10.2f)
                lineTo(10.8f, 3.65f)
                curveTo(11.48f, 3.02f, 12.52f, 3.02f, 13.2f, 3.65f)
                lineTo(20.25f, 10.2f)
                lineTo(20.25f, 18.1f)
                curveTo(20.25f, 19.37f, 19.22f, 20.4f, 17.95f, 20.4f)
                lineTo(6.05f, 20.4f)
                curveTo(4.78f, 20.4f, 3.75f, 19.37f, 3.75f, 18.1f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(9.8f, 16.4f)
                lineTo(14.2f, 16.4f)
            }
        }.build()
    }

    /** Bold rounded Compass icon for Explore. */
    val ExploreFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdExploreFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                // Circle center (12, 12) radius 9.5
                moveTo(12f, 2.5f)
                curveTo(17.25f, 2.5f, 21.5f, 6.75f, 21.5f, 12f)
                curveTo(21.5f, 17.25f, 17.25f, 21.5f, 12f, 21.5f)
                curveTo(6.75f, 21.5f, 2.5f, 17.25f, 2.5f, 12f)
                curveTo(2.5f, 6.75f, 6.75f, 2.5f, 12f, 2.5f)
                close()
                // Tilted diamond needle cutout
                moveTo(15.9f, 8.1f)
                lineTo(10.35f, 10.35f)
                lineTo(8.1f, 15.9f)
                lineTo(13.65f, 13.65f)
                close()
            }
        }.build()
    }

    val ExploreOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdExploreOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
            ) {
                moveTo(12f, 3.2f)
                curveTo(16.86f, 3.2f, 20.8f, 7.14f, 20.8f, 12f)
                curveTo(20.8f, 16.86f, 16.86f, 20.8f, 12f, 20.8f)
                curveTo(7.14f, 20.8f, 3.2f, 16.86f, 3.2f, 12f)
                curveTo(3.2f, 7.14f, 7.14f, 3.2f, 12f, 3.2f)
                close()
            }
            path(
                fill = SolidColor(Color.Black),
            ) {
                moveTo(15.7f, 8.3f)
                lineTo(10.55f, 10.55f)
                lineTo(8.3f, 15.7f)
                lineTo(13.45f, 13.45f)
                close()
            }
        }.build()
    }

    /** Crisp rounded squircle plus icon for Upload. */
    val UploadFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdUploadFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = SolidColor(Color.Black),
                pathFillType = PathFillType.EvenOdd,
            ) {
                moveTo(7.5f, 3f)
                lineTo(16.5f, 3f)
                curveTo(19.0f, 3f, 21f, 5.0f, 21f, 7.5f)
                lineTo(21f, 16.5f)
                curveTo(21f, 19.0f, 19.0f, 21f, 16.5f, 21f)
                lineTo(7.5f, 21f)
                curveTo(5.0f, 21f, 3f, 19.0f, 3f, 16.5f)
                lineTo(3f, 7.5f)
                curveTo(3f, 5.0f, 5.0f, 3f, 7.5f, 3f)
                close()
                // Clean centered plus cutout
                moveTo(11.1f, 7.75f)
                lineTo(12.9f, 7.75f)
                lineTo(12.9f, 11.1f)
                lineTo(16.25f, 11.1f)
                lineTo(16.25f, 12.9f)
                lineTo(12.9f, 12.9f)
                lineTo(12.9f, 16.25f)
                lineTo(11.1f, 16.25f)
                lineTo(11.1f, 12.9f)
                lineTo(7.75f, 12.9f)
                lineTo(7.75f, 11.1f)
                lineTo(11.1f, 11.1f)
                close()
            }
        }.build()
    }

    val UploadOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdUploadOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
            ) {
                moveTo(7.5f, 3.6f)
                lineTo(16.5f, 3.6f)
                curveTo(18.65f, 3.6f, 20.4f, 5.35f, 20.4f, 7.5f)
                lineTo(20.4f, 16.5f)
                curveTo(20.4f, 18.65f, 18.65f, 20.4f, 16.5f, 20.4f)
                lineTo(7.5f, 20.4f)
                curveTo(5.35f, 20.4f, 3.6f, 18.65f, 3.6f, 16.5f)
                lineTo(3.6f, 7.5f)
                curveTo(3.6f, 5.35f, 5.35f, 3.6f, 7.5f, 3.6f)
                close()
            }
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2.0f,
                strokeLineCap = StrokeCap.Round,
            ) {
                moveTo(12f, 8.2f)
                lineTo(12f, 15.8f)
                moveTo(8.2f, 12f)
                lineTo(15.8f, 12f)
            }
        }.build()
    }

    /** Bold stacked bookshelf / book icon for Library. */
    val LibraryFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdLibraryFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Spine 1
                moveTo(4f, 4.5f)
                curveTo(4f, 3.67f, 4.67f, 3f, 5.5f, 3f)
                lineTo(7.2f, 3f)
                curveTo(8.03f, 3f, 8.7f, 3.67f, 8.7f, 4.5f)
                lineTo(8.7f, 19.5f)
                curveTo(8.7f, 20.33f, 8.03f, 21f, 7.2f, 21f)
                lineTo(5.5f, 21f)
                curveTo(4.67f, 21f, 4f, 20.33f, 4f, 19.5f)
                close()
                // Spine 2
                moveTo(10.1f, 6.2f)
                curveTo(10.1f, 5.37f, 10.77f, 4.7f, 11.6f, 4.7f)
                lineTo(13.3f, 4.7f)
                curveTo(14.13f, 4.7f, 14.8f, 5.37f, 14.8f, 6.2f)
                lineTo(14.8f, 19.5f)
                curveTo(14.8f, 20.33f, 14.13f, 21f, 13.3f, 21f)
                lineTo(11.6f, 21f)
                curveTo(10.77f, 21f, 10.1f, 20.33f, 10.1f, 19.5f)
                close()
                // Tilted book 3
                moveTo(15.65f, 6.0f)
                lineTo(18.0f, 5.3f)
                curveTo(18.72f, 5.08f, 19.48f, 5.5f, 19.68f, 6.22f)
                lineTo(22.1f, 19.1f)
                curveTo(22.25f, 19.86f, 21.74f, 20.6f, 20.98f, 20.76f)
                lineTo(18.6f, 21.1f)
                curveTo(17.9f, 21.2f, 17.24f, 20.72f, 17.08f, 20.02f)
                lineTo(14.95f, 7.65f)
                curveTo(14.82f, 6.92f, 15.05f, 6.18f, 15.65f, 6.0f)
                close()
            }
        }.build()
    }

    val LibraryOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdLibraryOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(5f, 4.2f)
                lineTo(8.3f, 4.2f)
                lineTo(8.3f, 19.8f)
                lineTo(5f, 19.8f)
                close()
                moveTo(10.6f, 6.5f)
                lineTo(13.9f, 6.5f)
                lineTo(13.9f, 19.8f)
                lineTo(10.6f, 19.8f)
                close()
                moveTo(16.1f, 5.9f)
                lineTo(18.9f, 5.2f)
                lineTo(21.2f, 19.2f)
                lineTo(18.2f, 19.9f)
                close()
            }
        }.build()
    }

    /** Clean modern user profile icon. */
    val UserFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdUserFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Head circle
                moveTo(12f, 3.2f)
                curveTo(14.32f, 3.2f, 16.2f, 5.08f, 16.2f, 7.4f)
                curveTo(16.2f, 9.72f, 14.32f, 11.6f, 12f, 11.6f)
                curveTo(9.68f, 11.6f, 7.8f, 9.72f, 7.8f, 7.4f)
                curveTo(7.8f, 5.08f, 9.68f, 3.2f, 12f, 3.2f)
                close()
                // Smooth rounded shoulders
                moveTo(12f, 13.4f)
                curveTo(16.2f, 13.4f, 19.6f, 15.85f, 19.6f, 18.8f)
                curveTo(19.6f, 19.95f, 18.68f, 20.8f, 17.5f, 20.8f)
                lineTo(6.5f, 20.8f)
                curveTo(5.32f, 20.8f, 4.4f, 19.95f, 4.4f, 18.8f)
                curveTo(4.4f, 15.85f, 7.8f, 13.4f, 12f, 13.4f)
                close()
            }
        }.build()
    }

    val UserOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdUserOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ) {
                moveTo(12f, 3.8f)
                curveTo(14.15f, 3.8f, 15.9f, 5.55f, 15.9f, 7.7f)
                curveTo(15.9f, 9.85f, 14.15f, 11.6f, 12f, 11.6f)
                curveTo(9.85f, 11.6f, 8.1f, 9.85f, 8.1f, 7.7f)
                curveTo(8.1f, 5.55f, 9.85f, 3.8f, 12f, 3.8f)
                close()
                moveTo(5.0f, 19.5f)
                curveTo(5.4f, 15.95f, 8.3f, 13.8f, 12f, 13.8f)
                curveTo(15.7f, 13.8f, 18.6f, 15.95f, 19.0f, 19.5f)
            }
        }.build()
    }

    /** Bold rounded 2x2 Bento Grid icon for the detached More orb. */
    val BentoFilled: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdBentoFilled",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) {
                // Top-left
                moveTo(5.5f, 3.5f)
                lineTo(9.3f, 3.5f)
                curveTo(10.4f, 3.5f, 11.3f, 4.4f, 11.3f, 5.5f)
                lineTo(11.3f, 9.3f)
                curveTo(11.3f, 10.4f, 10.4f, 11.3f, 9.3f, 11.3f)
                lineTo(5.5f, 11.3f)
                curveTo(4.4f, 11.3f, 3.5f, 10.4f, 3.5f, 9.3f)
                lineTo(3.5f, 5.5f)
                curveTo(3.5f, 4.4f, 4.4f, 3.5f, 5.5f, 3.5f)
                close()
                // Top-right
                moveTo(14.7f, 3.5f)
                lineTo(18.5f, 3.5f)
                curveTo(19.6f, 3.5f, 20.5f, 4.4f, 20.5f, 5.5f)
                lineTo(20.5f, 9.3f)
                curveTo(20.5f, 10.4f, 19.6f, 11.3f, 18.5f, 11.3f)
                lineTo(14.7f, 11.3f)
                curveTo(13.6f, 11.3f, 12.7f, 10.4f, 12.7f, 9.3f)
                lineTo(12.7f, 5.5f)
                curveTo(12.7f, 4.4f, 13.6f, 3.5f, 14.7f, 3.5f)
                close()
                // Bottom-left
                moveTo(5.5f, 12.7f)
                lineTo(9.3f, 12.7f)
                curveTo(10.4f, 12.7f, 11.3f, 13.6f, 11.3f, 14.7f)
                lineTo(11.3f, 18.5f)
                curveTo(11.3f, 19.6f, 10.4f, 20.5f, 9.3f, 20.5f)
                lineTo(5.5f, 20.5f)
                curveTo(4.4f, 20.5f, 3.5f, 19.6f, 3.5f, 18.5f)
                lineTo(3.5f, 14.7f)
                curveTo(3.5f, 13.6f, 4.4f, 12.7f, 5.5f, 12.7f)
                close()
                // Bottom-right (circle dot for playful modern flair)
                moveTo(16.6f, 12.7f)
                curveTo(18.75f, 12.7f, 20.5f, 14.45f, 20.5f, 16.6f)
                curveTo(20.5f, 18.75f, 18.75f, 20.5f, 16.6f, 20.5f)
                curveTo(14.45f, 20.5f, 12.7f, 18.75f, 12.7f, 16.6f)
                curveTo(12.7f, 14.45f, 14.45f, 12.7f, 16.6f, 12.7f)
                close()
            }
        }.build()
    }

    val BentoOutline: ImageVector by lazy {
        ImageVector.Builder(
            name = "BoooqdBentoOutline",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(
                fill = null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.9f,
            ) {
                moveTo(5.7f, 4f)
                lineTo(9.1f, 4f)
                curveTo(10.04f, 4f, 10.8f, 4.76f, 10.8f, 5.7f)
                lineTo(10.8f, 9.1f)
                curveTo(10.8f, 10.04f, 10.04f, 10.8f, 9.1f, 10.8f)
                lineTo(5.7f, 10.8f)
                curveTo(4.76f, 10.8f, 4f, 10.04f, 4f, 9.1f)
                lineTo(4f, 5.7f)
                curveTo(4f, 4.76f, 4.76f, 4f, 5.7f, 4f)
                close()
                moveTo(14.9f, 4f)
                lineTo(18.3f, 4f)
                curveTo(19.24f, 4f, 20f, 4.76f, 20f, 5.7f)
                lineTo(20f, 9.1f)
                curveTo(20f, 10.04f, 19.24f, 10.8f, 18.3f, 10.8f)
                lineTo(14.9f, 10.8f)
                curveTo(13.96f, 10.8f, 13.2f, 10.04f, 13.2f, 9.1f)
                lineTo(13.2f, 5.7f)
                curveTo(13.2f, 4.76f, 13.96f, 4f, 14.9f, 4f)
                close()
                moveTo(5.7f, 13.2f)
                lineTo(9.1f, 13.2f)
                curveTo(10.04f, 13.2f, 10.8f, 13.96f, 10.8f, 14.9f)
                lineTo(10.8f, 18.3f)
                curveTo(10.8f, 19.24f, 10.04f, 20f, 9.1f, 20f)
                lineTo(5.7f, 20f)
                curveTo(4.76f, 20f, 4f, 19.24f, 4f, 18.3f)
                lineTo(4f, 14.9f)
                curveTo(4f, 13.96f, 4.76f, 13.2f, 5.7f, 13.2f)
                close()
                moveTo(16.6f, 13.2f)
                curveTo(18.48f, 13.2f, 20f, 14.72f, 20f, 16.6f)
                curveTo(20f, 18.48f, 18.48f, 20f, 16.6f, 20f)
                curveTo(14.72f, 20f, 13.2f, 18.48f, 13.2f, 16.6f)
                curveTo(13.2f, 14.72f, 14.72f, 13.2f, 16.6f, 13.2f)
                close()
            }
        }.build()
    }
}
