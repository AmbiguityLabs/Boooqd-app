package com.example.openshelf.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Normalized (0f..1f) corner coordinate on a source image or camera preview frame.
 */
data class ScanPoint(
    val x: Float,
    val y: Float,
) {
    fun clamped(): ScanPoint = ScanPoint(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
}

/**
 * Ordered quadrilateral representing document boundaries:
 * topLeft -> topRight -> bottomRight -> bottomLeft.
 */
data class ScanQuad(
    val topLeft: ScanPoint,
    val topRight: ScanPoint,
    val bottomRight: ScanPoint,
    val bottomLeft: ScanPoint,
) {
    fun clamped(): ScanQuad = ScanQuad(
        topLeft = topLeft.clamped(),
        topRight = topRight.clamped(),
        bottomRight = bottomRight.clamped(),
        bottomLeft = bottomLeft.clamped(),
    )

    fun asList(): List<ScanPoint> = listOf(topLeft, topRight, bottomRight, bottomLeft)

    fun isFullPage(tolerance: Float = 0.015f): Boolean {
        return topLeft.x <= tolerance && topLeft.y <= tolerance &&
            topRight.x >= 1f - tolerance && topRight.y <= tolerance &&
            bottomRight.x >= 1f - tolerance && bottomRight.y >= 1f - tolerance &&
            bottomLeft.x <= tolerance && bottomLeft.y >= 1f - tolerance
    }

    /**
     * Signed polygon area in normalized coordinates (0f..1f).
     */
    fun area(): Float {
        val pts = asList()
        var sum = 0f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            sum += (a.x * b.y) - (b.x * a.y)
        }
        return abs(sum) * 0.5f
    }

    /**
     * True if all four interior turns share the same winding sign (non-self-intersecting convex quad)
     * and the enclosed region covers a sensible fraction of the frame.
     */
    fun isValidConvex(minArea: Float = 0.08f): Boolean {
        val pts = asList()
        var sign = 0
        for (i in 0 until 4) {
            val a = pts[i]
            val b = pts[(i + 1) % 4]
            val c = pts[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            if (abs(cross) < 1e-5f) return false
            val cur = if (cross > 0f) 1 else -1
            if (sign == 0) sign = cur else if (sign != cur) return false
        }
        return area() >= minArea
    }

    /**
     * Ensures corners follow consistent TL -> TR -> BR -> BL ordering from any 4 arbitrary points.
     */
    fun ordered(): ScanQuad {
        val pts = asList()
        val sortedBySum = pts.sortedBy { it.x + it.y }
        val tl = sortedBySum.first()
        val br = sortedBySum.last()
        val middle = pts.filter { it !== tl && it !== br }
        val sortedByDiff = middle.sortedBy { it.y - it.x }
        val tr = sortedByDiff.first()
        val bl = sortedByDiff.last()
        return ScanQuad(tl, tr, br, bl).clamped()
    }

    /**
     * Average corner displacement relative to [other] in normalized coordinates.
     */
    fun averageCornerDistance(other: ScanQuad): Float {
        return (
            hypot(topLeft.x - other.topLeft.x, topLeft.y - other.topLeft.y) +
                hypot(topRight.x - other.topRight.x, topRight.y - other.topRight.y) +
                hypot(bottomRight.x - other.bottomRight.x, bottomRight.y - other.bottomRight.y) +
                hypot(bottomLeft.x - other.bottomLeft.x, bottomLeft.y - other.bottomLeft.y)
            ) * 0.25f
    }

    /**
     * Computes target output dimensions in pixels preserving real document aspect ratio
     * while capping the longest edge at [maxLongEdgePx].
     */
    fun computeOutputSize(srcWidth: Int, srcHeight: Int, maxLongEdgePx: Int): Pair<Int, Int> {
        val w = srcWidth.coerceAtLeast(1).toDouble()
        val h = srcHeight.coerceAtLeast(1).toDouble()
        val topW = hypot((topRight.x - topLeft.x) * w, (topRight.y - topLeft.y) * h)
        val botW = hypot((bottomRight.x - bottomLeft.x) * w, (bottomRight.y - bottomLeft.y) * h)
        val leftH = hypot((bottomLeft.x - topLeft.x) * w, (bottomLeft.y - topLeft.y) * h)
        val rightH = hypot((bottomRight.x - topRight.x) * w, (bottomRight.y - topRight.y) * h)

        val avgW = max(topW, botW).coerceAtLeast(64.0)
        val avgH = max(leftH, rightH).coerceAtLeast(64.0)
        val scale = (maxLongEdgePx.toDouble() / max(avgW, avgH)).coerceAtMost(1.0)
        val outW = (avgW * scale).roundToInt().coerceIn(64, maxLongEdgePx)
        val outH = (avgH * scale).roundToInt().coerceIn(64, maxLongEdgePx)
        return outW to outH
    }

    companion object {
        fun fullPage(): ScanQuad = ScanQuad(
            topLeft = ScanPoint(0f, 0f),
            topRight = ScanPoint(1f, 0f),
            bottomRight = ScanPoint(1f, 1f),
            bottomLeft = ScanPoint(0f, 1f),
        )

        fun inset(margin: Float = 0.04f): ScanQuad {
            val m = margin.coerceIn(0f, 0.2f)
            return ScanQuad(
                topLeft = ScanPoint(m, m),
                topRight = ScanPoint(1f - m, m),
                bottomRight = ScanPoint(1f - m, 1f - m),
                bottomLeft = ScanPoint(m, 1f - m),
            )
        }
    }
}

/**
 * Adaptive temporal EMA smoother & stability tracker for live CameraX quadrilateral overlays.
 * Uses small alpha (0.16) during hand tremor to eliminate jitter, and larger alpha (0.45) during
 * deliberate panning so the teal document lock frame stays snappy.
 */
class LiveQuadSmoother(
    private val steadyAlpha: Float = 0.16f,
    private val fastAlpha: Float = 0.45f,
    private val motionThreshold: Float = 0.035f,
    private val stabilityThreshold: Float = 0.018f,
    private val requiredStableFrames: Int = 8,
) {
    private var smoothedQuad: ScanQuad? = null
    private var missedFrames: Int = 0
    private var stableFrames: Int = 0

    data class Result(
        val quad: ScanQuad?,
        val stabilityProgress: Float,
        val isReadyForAutoCapture: Boolean,
    )

    fun update(detected: ScanQuad?): Result {
        if (detected == null || detected.isFullPage(0.015f) || !detected.isValidConvex(0.14f)) {
            missedFrames++
            stableFrames = 0
            if (missedFrames > 5) {
                smoothedQuad = null
            }
            return Result(smoothedQuad, 0f, false)
        }

        missedFrames = 0
        val prev = smoothedQuad
        if (prev == null) {
            smoothedQuad = detected
            stableFrames = 1
            return Result(detected, 1f / requiredStableFrames, false)
        }

        val delta = prev.averageCornerDistance(detected)
        val alpha = if (delta > motionThreshold) fastAlpha else steadyAlpha
        val next = ScanQuad(
            topLeft = lerp(prev.topLeft, detected.topLeft, alpha),
            topRight = lerp(prev.topRight, detected.topRight, alpha),
            bottomRight = lerp(prev.bottomRight, detected.bottomRight, alpha),
            bottomLeft = lerp(prev.bottomLeft, detected.bottomLeft, alpha),
        ).clamped()
        smoothedQuad = next

        if (delta <= stabilityThreshold) {
            stableFrames = (stableFrames + 1).coerceAtMost(requiredStableFrames)
        } else {
            stableFrames = (stableFrames - 2).coerceAtLeast(0)
        }
        val progress = stableFrames.toFloat() / requiredStableFrames.toFloat()
        return Result(next, progress, stableFrames >= requiredStableFrames)
    }

    fun reset() {
        smoothedQuad = null
        missedFrames = 0
        stableFrames = 0
    }

    private fun lerp(a: ScanPoint, b: ScanPoint, t: Float): ScanPoint =
        ScanPoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
}

enum class ScanCaptureMode(
    val labelEn: String,
    val labelBn: String,
) {
    SINGLE("Single", "সিঙ্গেল"),
    BATCH("Batch", "ব্যাচ (মাল্টি)"),
}

/**
 * Authentic CamScanner-inspired filter modes backed by researched algorithms:
 * - [ORIGINAL]: unaltered source crop
 * - [LIGHTEN]: gentle gamma lift (`t^0.78`) + soft white-balance
 * - [MAGIC_COLOR]: per-channel RGB white-balance + S-curve + 1.30x HSV saturation + unsharp mask
 * - [ENHANCE_CLAHE]: per-channel white-balance + pure-Kotlin 8x8 CLAHE local contrast equalization
 * - [GRAYSCALE]: normalized smooth gray ink
 * - [BLACK_AND_WHITE]: robust Wolf-Jolion / Sauvola dual-integral adaptive binarization
 * - [ECO]: high-contrast ink-saver mode optimized for ultra-compact PDF size & clear printouts
 */
enum class ScanFilterMode(
    val labelEn: String,
    val labelBn: String,
) {
    ORIGINAL("Original", "মূল ছবি"),
    LIGHTEN("Lighten", "হালকা"),
    MAGIC_COLOR("Magic Color", "ম্যাজিক কালার"),
    ENHANCE_CLAHE("Pro Enhance", "প্রো এনহ্যান্স"),
    GRAYSCALE("Grayscale", "গ্রেস্কেল"),
    BLACK_AND_WHITE("B&W", "সাদাকালো"),
    ECO("Eco", "ইকো সেভার"),
}

/**
 * DPI-aligned A4 output presets grounded in PDF compression benchmarks:
 * - [COMPACT]: ~150 DPI (`1754px` long edge, JPEG `68`) — smallest sharing PDF (~180–350 KB/page)
 * - [BALANCED]: ~200 DPI (`2150px` long edge, JPEG `78`) — OCR & reading sweet spot
 * - [SHARP]: ~250 DPI (`2600px` long edge, JPEG `88`) — archival crisp detail
 */
enum class ScanQualityPreset(
    val labelEn: String,
    val labelBn: String,
    val maxLongEdgePx: Int,
    val jpegQuality: Int,
    val dpiLabel: String,
) {
    COMPACT("Compact", "ছোট", 1754, 68, "150 DPI"),
    BALANCED("Balanced", "ব্যালেন্সড", 2150, 78, "200 DPI"),
    SHARP("Sharp", "শার্প", 2600, 88, "250 DPI"),
}

data class ScannedPageItem(
    val id: String = UUID.randomUUID().toString(),
    val sourcePath: String,
    val processedPath: String? = null,
    val quad: ScanQuad = ScanQuad.fullPage(),
    val filterMode: ScanFilterMode = ScanFilterMode.MAGIC_COLOR,
    val rotationDegrees: Int = 0,
    val shadowRemoval: Boolean = true,
    val processedBytes: Long = 0L,
    val outputWidth: Int = 0,
    val outputHeight: Int = 0,
)

/**
 * Pure JVM payload representing a compressed JPEG page stream to embed directly into PDF 1.4.
 */
data class PdfJpegPage(
    val jpegBytes: ByteArray,
    val widthPx: Int,
    val heightPx: Int,
    val isGrayscale: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is PdfJpegPage) return false
        return widthPx == other.widthPx &&
            heightPx == other.heightPx &&
            isGrayscale == other.isGrayscale &&
            jpegBytes.contentEquals(other.jpegBytes)
    }

    override fun hashCode(): Int {
        var result = jpegBytes.contentHashCode()
        result = 31 * result + widthPx
        result = 31 * result + heightPx
        result = 31 * result + isGrayscale.hashCode()
        return result
    }
}

/**
 * Lightweight, zero-native-dependency document scanner & enhancement pipeline built from
 * peer-reviewed algorithms and proven open-source patterns:
 * 1. Otsu adaptive thresholding + Andrew's monotone chain Convex Hull + Ramer-Douglas-Peucker
 *    4-corner simplification (with Sobel gradient projection fallback)
 * 2. Live YUV_420_888 luma-plane analyzer for real-time CameraX edge tracking (zero RGB copy)
 * 3. 4-point projective perspective warp (`Matrix.setPolyToPoly`)
 * 4. Per-channel RGB white-balance + background illumination normalization (shadow & cast removal)
 * 5. Pure-Kotlin 8x8 tile CLAHE with bilinear interpolation
 * 6. Robust Wolf-Jolion / Sauvola dual-integral-image adaptive binarization (O(W*H))
 * 7. Spec-compliant PDF 1.4 writer with `/Info` metadata & direct `/DCTDecode` JPEG streams
 */
object DocumentScannerEngine {

    private const val DETECT_MAX_EDGE = 240
    private const val MAX_DECODE_EDGE = 2600
    private const val A4_SHORT_PT = 595.28f
    private const val A4_LONG_PT = 841.89f

    fun scannerCacheDir(context: Context): File =
        File(context.cacheDir, "scanner").apply { mkdirs() }

    fun createCameraCaptureFile(context: Context): File {
        val dir = scannerCacheDir(context)
        return File(dir, "capture_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
    }

    fun cleanupScannerCache(context: Context, preserveFile: File? = null) {
        val dir = File(context.cacheDir, "scanner")
        if (!dir.exists()) return
        val preservePath = preserveFile?.absolutePath
        dir.listFiles()?.forEach { child ->
            if (preservePath == null || child.absolutePath != preservePath) {
                runCatching { child.delete() }
            }
        }
    }

    /**
     * Copies an image picked via Android Photo Picker into `cacheDir/scanner/` normalized
     * for EXIF orientation and capped at [MAX_DECODE_EDGE] to prevent OOM on 50MP+ shots.
     */
    suspend fun importImageUriToSourceFile(
        context: Context,
        uri: android.net.Uri,
    ): File = withContext(Dispatchers.IO) {
        val dir = scannerCacheDir(context)
        val rawTmp = File(dir, "raw_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.tmp")
        val target = File(dir, "src_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(rawTmp).use { out -> input.copyTo(out, 65_536) }
            } ?: error("Cannot read selected image")
            normalizeCapturedFileInPlace(rawTmp, target)
            target
        } finally {
            runCatching { rawTmp.delete() }
        }
    }

    /**
     * Applies EXIF rotation & caps dimensions on a newly captured camera file.
     */
    suspend fun normalizeCapturedFile(rawFile: File): File = withContext(Dispatchers.IO) {
        val target = File(
            rawFile.parentFile ?: rawFile.absoluteFile.parentFile,
            "src_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg",
        )
        normalizeCapturedFileInPlace(rawFile, target)
        runCatching { rawFile.delete() }
        target
    }

    private fun normalizeCapturedFileInPlace(inputFile: File, outputFile: File) {
        val orientation = readExifRotationDegrees(inputFile.absolutePath)
        val bitmap = decodeSampledBitmap(inputFile.absolutePath, MAX_DECODE_EDGE)
            ?: error("Unable to decode image file")
        val rotated = rotateBitmapIfNeeded(bitmap, orientation)
        try {
            FileOutputStream(outputFile).use { fos ->
                rotated.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
        } finally {
            if (rotated !== bitmap) bitmap.recycle()
            rotated.recycle()
        }
    }

    private fun readExifRotationDegrees(path: String): Int {
        return runCatching {
            when (
                ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }.getOrDefault(0)
    }

    fun decodeSampledBitmap(path: String, maxLongEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var inSampleSize = 1
        val longEdge = max(bounds.outWidth, bounds.outHeight)
        while ((longEdge / inSampleSize) > maxLongEdge * 1.4f) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeFile(path, decodeOpts) ?: return null
        val curLong = max(decoded.width, decoded.height)
        if (curLong <= maxLongEdge) return decoded

        val scale = maxLongEdge.toFloat() / curLong.toFloat()
        val dstW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
        val dstH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(decoded, dstW, dstH, true)
        if (scaled !== decoded) decoded.recycle()
        return scaled
    }

    private fun rotateBitmapIfNeeded(source: Bitmap, degrees: Int): Bitmap {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return source
        val matrix = Matrix().apply { postRotate(norm.toFloat()) }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    /**
     * Real-time zero-RGB-conversion document quad detector directly from a CameraX `YUV_420_888`
     * Y (luminance) plane buffer. Rotates normalized output coordinates by [rotationDegrees].
     */
    fun detectDocumentQuadFromYPlane(
        yBuffer: ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        rotationDegrees: Int,
    ): ScanQuad? {
        if (width < 48 || height < 48) return null
        val targetMax = 160
        val step = max(1, (max(width, height).toFloat() / targetMax).roundToInt())
        val dw = width / step
        val dh = height / step
        if (dw < 24 || dh < 24) return null

        val luma = IntArray(dw * dh)
        val buf = yBuffer.duplicate()
        val limit = buf.limit()
        for (y in 0 until dh) {
            val srcRow = y * step * rowStride
            val dstRow = y * dw
            for (x in 0 until dw) {
                val idx = srcRow + x * step * pixelStride
                luma[dstRow + x] = if (idx in 0 until limit) buf.get(idx).toInt() and 0xFF else 0
            }
        }

        val rawQuad = detectDocumentQuadFromLuma(luma, dw, dh) ?: return null
        if (rawQuad.isFullPage(0.015f)) return null
        return rotateQuadNormalized(rawQuad, rotationDegrees)
    }

    /**
     * Rotates normalized sensor coordinates clockwise by [degrees] (0, 90, 180, 270)
     * so live CameraX analysis coordinates align cleanly with upright portrait preview.
     */
    fun rotateQuadNormalized(quad: ScanQuad, degrees: Int): ScanQuad {
        val norm = ((degrees % 360) + 360) % 360
        if (norm == 0) return quad
        fun rot(p: ScanPoint): ScanPoint = when (norm) {
            90 -> ScanPoint(1f - p.y, p.x)
            180 -> ScanPoint(1f - p.x, 1f - p.y)
            270 -> ScanPoint(p.y, 1f - p.x)
            else -> p
        }
        return ScanQuad(
            topLeft = rot(quad.topLeft),
            topRight = rot(quad.topRight),
            bottomRight = rot(quad.bottomRight),
            bottomLeft = rot(quad.bottomLeft),
        ).ordered()
    }

    /**
     * Detects document corners on a saved source image file.
     */
    suspend fun detectDocumentQuad(sourcePath: String): ScanQuad = withContext(Dispatchers.Default) {
        val bmp = decodeSampledBitmap(sourcePath, DETECT_MAX_EDGE) ?: return@withContext ScanQuad.fullPage()
        try {
            val w = bmp.width
            val h = bmp.height
            val pixels = IntArray(w * h)
            bmp.getPixels(pixels, 0, w, 0, 0, w, h)
            detectDocumentQuadFromPixels(pixels, w, h)
        } finally {
            bmp.recycle()
        }
    }

    /**
     * Pure-Kotlin document quad detector combining:
     * 1. Otsu adaptive thresholding (between-class variance maximization)
     * 2. Foreground boundary extraction + Andrew's Monotone Chain Convex Hull
     * 3. Iterative Ramer-Douglas-Peucker simplification to 4 dominant corners
     * 4. Sobel edge-energy projection fallback when contrast against desk is subtle
     */
    fun detectDocumentQuadFromPixels(pixels: IntArray, width: Int, height: Int): ScanQuad {
        if (width < 24 || height < 24 || pixels.size < width * height) {
            return ScanQuad.fullPage()
        }
        val luma = IntArray(width * height)
        for (i in 0 until width * height) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            luma[i] = (r * 77 + g * 150 + b * 29) shr 8
        }
        return detectDocumentQuadFromLuma(luma, width, height) ?: ScanQuad.fullPage()
    }

    /**
     * Core luma-only detector shared between live CameraX `ImageAnalysis` and still-image cropping.
     */
    fun detectDocumentQuadFromLuma(luma: IntArray, width: Int, height: Int): ScanQuad? {
        if (width < 24 || height < 24 || luma.size < width * height) return null

        // Check center vs outer border luminance to decide whether Otsu bright-paper segmentation applies
        val centerLuma = sampleRegionMean(luma, width, height, 0.28f, 0.28f, 0.72f, 0.72f)
        val borderLuma = (
            sampleRegionMean(luma, width, height, 0.0f, 0.0f, 1.0f, 0.06f) +
                sampleRegionMean(luma, width, height, 0.0f, 0.94f, 1.0f, 1.0f) +
                sampleRegionMean(luma, width, height, 0.0f, 0.06f, 0.06f, 0.94f) +
                sampleRegionMean(luma, width, height, 0.94f, 0.06f, 1.0f, 0.94f)
            ) * 0.25f

        if (centerLuma > borderLuma + 14f) {
            val otsuThresh = computeOtsuThreshold(luma, width * height)
            // Collect denoised foreground boundary points (3x3 majority + edge pixel check)
            val boundaryPts = ArrayList<ScanPoint>(512)
            var fgCount = 0
            for (y in 2 until height - 2) {
                val row = y * width
                for (x in 2 until width - 2) {
                    if (luma[row + x] < otsuThresh) continue
                    val nL = luma[row + x - 1] >= otsuThresh
                    val nR = luma[row + x + 1] >= otsuThresh
                    val nU = luma[row - width + x] >= otsuThresh
                    val nD = luma[row + width + x] >= otsuThresh
                    val nCount = (if (nL) 1 else 0) + (if (nR) 1 else 0) + (if (nU) 1 else 0) + (if (nD) 1 else 0)
                    if (nCount < 2) continue
                    fgCount++
                    if (nCount < 4) {
                        boundaryPts.add(ScanPoint(x.toFloat(), y.toFloat()))
                    }
                }
            }

            val coverage = fgCount.toFloat() / (width * height).toFloat()
            if (coverage in 0.14f..0.95f && boundaryPts.size >= 16) {
                val hull = convexHull(boundaryPts)
                val quadPts = simplifyHullToQuad(hull)
                if (quadPts != null) {
                    val fw = (width - 1).coerceAtLeast(1).toFloat()
                    val fh = (height - 1).coerceAtLeast(1).toFloat()
                    val candidate = ScanQuad(
                        topLeft = ScanPoint(quadPts[0].x / fw, quadPts[0].y / fh),
                        topRight = ScanPoint(quadPts[1].x / fw, quadPts[1].y / fh),
                        bottomRight = ScanPoint(quadPts[2].x / fw, quadPts[2].y / fh),
                        bottomLeft = ScanPoint(quadPts[3].x / fw, quadPts[3].y / fh),
                    ).ordered()
                    if (candidate.isValidConvex(minArea = 0.15f)) {
                        return candidate
                    }
                }
            }
        }

        // Fallback: Sobel directional edge projection (works on light desks / low luminance delta)
        return findEdgeProjectedQuad(luma, width, height)
    }

    /**
     * Otsu's optimal global threshold maximizing between-class variance:
     *   σ²_B(t) = w_B(t) * w_F(t) * (m_B(t) - m_F(t))²
     */
    fun computeOtsuThreshold(luma: IntArray, count: Int): Int {
        val hist = IntArray(256)
        for (i in 0 until count) {
            hist[luma[i].coerceIn(0, 255)]++
        }
        var sumTotal = 0.0
        for (i in 0..255) sumTotal += i.toDouble() * hist[i]

        var sumB = 0.0
        var wB = 0L
        var maxVar = -1.0
        var bestThresh = 128
        val total = count.toDouble()

        for (t in 0..255) {
            wB += hist[t]
            if (wB == 0L) continue
            val wF = count - wB
            if (wF == 0L) break

            sumB += t.toDouble() * hist[t]
            val mB = sumB / wB
            val mF = (sumTotal - sumB) / wF
            val diff = mB - mF
            val varBetween = (wB / total) * (wF / total) * diff * diff
            if (varBetween > maxVar) {
                maxVar = varBetween
                bestThresh = t
            }
        }
        return bestThresh
    }

    /**
     * Andrew's Monotone Chain convex hull — O(N log N), pure Kotlin.
     */
    fun convexHull(rawPoints: List<ScanPoint>): List<ScanPoint> {
        if (rawPoints.size <= 3) return rawPoints
        val pts = rawPoints.sortedWith(compareBy({ it.x }, { it.y }))
        val lower = ArrayList<ScanPoint>(pts.size / 2)
        for (p in pts) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower[lower.size - 1], p) <= 0f) {
                lower.removeAt(lower.lastIndex)
            }
            lower.add(p)
        }
        val upper = ArrayList<ScanPoint>(pts.size / 2)
        for (i in pts.indices.reversed()) {
            val p = pts[i]
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper[upper.size - 1], p) <= 0f) {
                upper.removeAt(upper.lastIndex)
            }
            upper.add(p)
        }
        if (lower.isNotEmpty()) lower.removeAt(lower.lastIndex)
        if (upper.isNotEmpty()) upper.removeAt(upper.lastIndex)
        return lower + upper
    }

    private fun cross(o: ScanPoint, a: ScanPoint, b: ScanPoint): Float =
        (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x)

    /**
     * Simplifies a closed convex hull polygon down to 4 dominant document corners via
     * iterative Ramer-Douglas-Peucker (RDP) polygon simplification, falling back to extreme
     * `(x+y)` / `(y-x)` hull vertices if RDP doesn't land exactly on 4 points.
     */
    private fun simplifyHullToQuad(hull: List<ScanPoint>): List<ScanPoint>? {
        if (hull.size < 4) return null
        if (hull.size == 4) return hull

        var perimeter = 0f
        for (i in hull.indices) {
            val a = hull[i]
            val b = hull[(i + 1) % hull.size]
            perimeter += hypot(b.x - a.x, b.y - a.y)
        }
        if (perimeter < 20f) return null

        // Close loop for RDP by appending first point
        val closed = hull + hull.first()
        var epsFactor = 0.015f
        while (epsFactor <= 0.14f) {
            val simplified = rdpSimplify(closed, perimeter * epsFactor)
            val open = if (simplified.size > 1) simplified.dropLast(1) else simplified
            if (open.size == 4) return open
            epsFactor += 0.012f
        }

        // Reliable extreme-corner fallback directly on hull vertices
        val tl = hull.minByOrNull { it.x + it.y } ?: return null
        val br = hull.maxByOrNull { it.x + it.y } ?: return null
        val tr = hull.minByOrNull { it.y - it.x } ?: return null
        val bl = hull.maxByOrNull { it.y - it.x } ?: return null
        val distinct = listOf(tl, tr, br, bl).distinct()
        return if (distinct.size == 4) distinct else null
    }

    private fun rdpSimplify(points: List<ScanPoint>, epsilon: Float): List<ScanPoint> {
        if (points.size <= 2) return points
        var maxDist = 0f
        var maxIdx = 0
        val first = points.first()
        val last = points.last()
        for (i in 1 until points.lastIndex) {
            val d = perpendicularDistance(points[i], first, last)
            if (d > maxDist) {
                maxDist = d
                maxIdx = i
            }
        }
        return if (maxDist > epsilon) {
            val left = rdpSimplify(points.subList(0, maxIdx + 1), epsilon)
            val right = rdpSimplify(points.subList(maxIdx, points.size), epsilon)
            left.dropLast(1) + right
        } else {
            listOf(first, last)
        }
    }

    private fun perpendicularDistance(p: ScanPoint, a: ScanPoint, b: ScanPoint): Float {
        val len = hypot(b.x - a.x, b.y - a.y)
        if (len < 1e-4f) return hypot(p.x - a.x, p.y - a.y)
        return abs((b.y - a.y) * p.x - (b.x - a.x) * p.y + b.x * a.y - b.y * a.x) / len
    }

    private fun findEdgeProjectedQuad(luma: IntArray, width: Int, height: Int): ScanQuad? {
        val gradX = FloatArray(width * height)
        val gradY = FloatArray(width * height)
        var sumGrad = 0.0
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val gx = abs(luma[row + x + 1] - luma[row + x - 1]).toFloat()
                val gy = abs(luma[(y + 1) * width + x] - luma[(y - 1) * width + x]).toFloat()
                gradX[row + x] = gx
                gradY[row + x] = gy
                sumGrad += gx + gy
            }
        }
        val avgGrad = (sumGrad / ((width - 2) * (height - 2) * 2.0)).toFloat().coerceAtLeast(1f)
        val edgeThresh = (avgGrad * 2.5f).coerceAtLeast(20f)
        val xStart = (width * 0.16f).toInt()
        val xEnd = (width * 0.84f).toInt()
        val yStart = (height * 0.16f).toInt()
        val yEnd = (height * 0.84f).toInt()

        var topY = 0; var bestTop = edgeThresh
        for (y in 2 until (height * 0.35f).toInt()) {
            var sum = 0f; val row = y * width
            for (x in xStart until xEnd) sum += gradY[row + x]
            val mean = sum / max(1, xEnd - xStart)
            if (mean > bestTop) { bestTop = mean; topY = y }
        }
        var botY = height - 1; var bestBot = edgeThresh
        for (y in height - 3 downTo (height * 0.65f).toInt()) {
            var sum = 0f; val row = y * width
            for (x in xStart until xEnd) sum += gradY[row + x]
            val mean = sum / max(1, xEnd - xStart)
            if (mean > bestBot) { bestBot = mean; botY = y }
        }
        var leftX = 0; var bestLeft = edgeThresh
        for (x in 2 until (width * 0.35f).toInt()) {
            var sum = 0f
            for (y in yStart until yEnd) sum += gradX[y * width + x]
            val mean = sum / max(1, yEnd - yStart)
            if (mean > bestLeft) { bestLeft = mean; leftX = x }
        }
        var rightX = width - 1; var bestRight = edgeThresh
        for (x in width - 3 downTo (width * 0.65f).toInt()) {
            var sum = 0f
            for (y in yStart until yEnd) sum += gradX[y * width + x]
            val mean = sum / max(1, yEnd - yStart)
            if (mean > bestRight) { bestRight = mean; rightX = x }
        }

        val fw = (width - 1).coerceAtLeast(1).toFloat()
        val fh = (height - 1).coerceAtLeast(1).toFloat()
        val candidate = ScanQuad(
            topLeft = ScanPoint(leftX / fw, topY / fh),
            topRight = ScanPoint(rightX / fw, topY / fh),
            bottomRight = ScanPoint(rightX / fw, botY / fh),
            bottomLeft = ScanPoint(leftX / fw, botY / fh),
        ).clamped()
        return if (candidate.isValidConvex(minArea = 0.24f) && !candidate.isFullPage(0.015f)) candidate else null
    }

    private fun sampleRegionMean(
        luma: IntArray,
        width: Int,
        height: Int,
        x0f: Float,
        y0f: Float,
        x1f: Float,
        y1f: Float,
    ): Float {
        val x0 = (x0f * width).toInt().coerceIn(0, width - 1)
        val y0 = (y0f * height).toInt().coerceIn(0, height - 1)
        val x1 = (x1f * width).toInt().coerceIn(x0 + 1, width)
        val y1 = (y1f * height).toInt().coerceIn(y0 + 1, height)
        var sum = 0L
        var count = 0L
        for (y in y0 until y1) {
            val row = y * width
            for (x in x0 until x1) {
                sum += luma[row + x]
                count++
            }
        }
        return if (count == 0L) 128f else sum.toFloat() / count.toFloat()
    }

    /**
     * Full processing pipeline for a single scanned page:
     * Decode -> 4-point Perspective Warp -> Rotate -> Per-channel White-Balance -> Filter -> Save JPEG.
     */
    suspend fun processPage(
        context: Context,
        item: ScannedPageItem,
        qualityPreset: ScanQualityPreset,
    ): ScannedPageItem = withContext(Dispatchers.Default) {
        val srcBitmap = decodeSampledBitmap(item.sourcePath, MAX_DECODE_EDGE)
            ?: error("Could not read scanned page image")
        var warped: Bitmap? = null
        var rotated: Bitmap? = null
        try {
            val safeQuad = if (item.quad.isValidConvex(0.05f)) item.quad else ScanQuad.fullPage()
            warped = warpBitmapPerspective(srcBitmap, safeQuad, qualityPreset.maxLongEdgePx)
            rotated = rotateBitmapIfNeeded(warped, item.rotationDegrees)

            val w = rotated.width
            val h = rotated.height
            val needsPixelPass = item.filterMode != ScanFilterMode.ORIGINAL || item.shadowRemoval
            val finalBmp = if (needsPixelPass) {
                val pixels = IntArray(w * h)
                rotated.getPixels(pixels, 0, w, 0, 0, w, h)
                enhancePagePixels(
                    argb = pixels,
                    width = w,
                    height = h,
                    mode = item.filterMode,
                    shadowRemoval = item.shadowRemoval,
                )
                Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
            } else {
                rotated
            }

            val dir = scannerCacheDir(context)
            val oldPath = item.processedPath
            val outFile = File(dir, "proc_${item.id.take(8)}_${System.currentTimeMillis()}.jpg")
            val jpegQuality = when (item.filterMode) {
                ScanFilterMode.ECO -> (qualityPreset.jpegQuality - 10).coerceIn(52, 76)
                ScanFilterMode.BLACK_AND_WHITE -> (qualityPreset.jpegQuality - 6).coerceIn(58, 84)
                else -> qualityPreset.jpegQuality
            }
            FileOutputStream(outFile).use { fos ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
            }
            if (finalBmp !== rotated) finalBmp.recycle()

            if (!oldPath.isNullOrBlank() && oldPath != outFile.absolutePath) {
                runCatching { File(oldPath).delete() }
            }

            item.copy(
                processedPath = outFile.absolutePath,
                processedBytes = outFile.length(),
                outputWidth = w,
                outputHeight = h,
            )
        } finally {
            if (rotated != null && rotated !== warped) rotated.recycle()
            if (warped != null && warped !== srcBitmap) warped.recycle()
            srcBitmap.recycle()
        }
    }

    private fun warpBitmapPerspective(
        source: Bitmap,
        quad: ScanQuad,
        maxLongEdgePx: Int,
    ): Bitmap {
        val sw = source.width.toFloat()
        val sh = source.height.toFloat()
        val (outW, outH) = quad.computeOutputSize(source.width, source.height, maxLongEdgePx)

        if (quad.isFullPage() && outW == source.width && outH == source.height) {
            return source
        }

        val srcPts = floatArrayOf(
            quad.topLeft.x * sw, quad.topLeft.y * sh,
            quad.topRight.x * sw, quad.topRight.y * sh,
            quad.bottomRight.x * sw, quad.bottomRight.y * sh,
            quad.bottomLeft.x * sw, quad.bottomLeft.y * sh,
        )
        val dstPts = floatArrayOf(
            0f, 0f,
            outW.toFloat(), 0f,
            outW.toFloat(), outH.toFloat(),
            0f, outH.toFloat(),
        )

        val matrix = Matrix()
        val ok = matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(AndroidColor.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
        if (ok) {
            canvas.drawBitmap(source, matrix, paint)
        } else {
            canvas.drawBitmap(source, null, RectF(0f, 0f, outW.toFloat(), outH.toFloat()), paint)
        }
        return out
    }

    /**
     * Masterclass pure-Kotlin document enhancement pipeline mutating [argb] in place.
     */
    fun enhancePagePixels(
        argb: IntArray,
        width: Int,
        height: Int,
        mode: ScanFilterMode,
        shadowRemoval: Boolean,
    ) {
        if (width <= 0 || height <= 0 || argb.size < width * height) return

        // 1. Per-channel RGB white-balance + illumination normalization (shadow & color-cast removal)
        if (shadowRemoval) {
            val strength = when (mode) {
                ScanFilterMode.ORIGINAL -> 0.42f
                ScanFilterMode.LIGHTEN -> 0.78f
                ScanFilterMode.MAGIC_COLOR -> 0.94f
                ScanFilterMode.ENHANCE_CLAHE -> 0.92f
                ScanFilterMode.GRAYSCALE -> 0.94f
                ScanFilterMode.BLACK_AND_WHITE -> 0.96f
                ScanFilterMode.ECO -> 0.98f
            }
            normalizeIlluminationPixels(argb, width, height, strength)
        }

        // 2. Research-backed filter pass
        when (mode) {
            ScanFilterMode.ORIGINAL -> Unit
            ScanFilterMode.LIGHTEN -> applyLighten(argb, width, height)
            ScanFilterMode.MAGIC_COLOR -> applyMagicColor(argb, width, height)
            ScanFilterMode.ENHANCE_CLAHE -> applyClaheEnhance(argb, width, height)
            ScanFilterMode.GRAYSCALE -> applyCrispGrayscale(argb, width, height)
            ScanFilterMode.BLACK_AND_WHITE -> applyRobustWolfSauvolaThreshold(argb, width, height)
            ScanFilterMode.ECO -> applyEcoSaver(argb, width, height)
        }
    }

    /**
     * Per-channel RGB white-balance + illumination normalization (derived from FairScan / noteshrink).
     * Samples the top-20% brightest pixels per tile separately for R, G, and B so dark ink never
     * corrupts background illumination, smooths via 2-pass separable box blur, and divides each
     * channel independently so yellow bulb casts & book shadows vanish into neutral white paper.
     */
    fun normalizeIlluminationPixels(
        argb: IntArray,
        width: Int,
        height: Int,
        strength: Float,
    ) {
        if (width <= 0 || height <= 0 || argb.size < width * height) return
        val gridStep = (max(width, height) / 48).coerceIn(4, 36)
        val gw = ((width + gridStep - 1) / gridStep).coerceAtLeast(2)
        val gh = ((height + gridStep - 1) / gridStep).coerceAtLeast(2)
        val bgR = FloatArray(gw * gh)
        val bgG = FloatArray(gw * gh)
        val bgB = FloatArray(gw * gh)

        val maxSamples = gridStep * gridStep
        val lumBuf = IntArray(maxSamples)
        val rBuf = IntArray(maxSamples)
        val gBuf = IntArray(maxSamples)
        val bBuf = IntArray(maxSamples)

        for (gy in 0 until gh) {
            val y0 = gy * gridStep
            val y1 = min(height, y0 + gridStep)
            for (gx in 0 until gw) {
                val x0 = gx * gridStep
                val x1 = min(width, x0 + gridStep)
                var sCount = 0
                var maxLum = 0
                for (y in y0 until y1) {
                    val row = y * width
                    for (x in x0 until x1) {
                        val p = argb[row + x]
                        val r = (p shr 16) and 0xFF
                        val g = (p shr 8) and 0xFF
                        val b = p and 0xFF
                        val lum = (r * 77 + g * 150 + b * 29) shr 8
                        lumBuf[sCount] = lum
                        rBuf[sCount] = r
                        gBuf[sCount] = g
                        bBuf[sCount] = b
                        if (lum > maxLum) maxLum = lum
                        sCount++
                    }
                }
                val cell = gy * gw + gx
                if (sCount > 0) {
                    val keepThresh = (maxLum * 0.84f).toInt()
                    var sumR = 0L; var sumG = 0L; var sumB = 0L; var kept = 0
                    for (i in 0 until sCount) {
                        if (lumBuf[i] >= keepThresh) {
                            sumR += rBuf[i]; sumG += gBuf[i]; sumB += bBuf[i]; kept++
                        }
                    }
                    if (kept > 0) {
                        bgR[cell] = (sumR.toFloat() / kept).coerceAtLeast(42f)
                        bgG[cell] = (sumG.toFloat() / kept).coerceAtLeast(42f)
                        bgB[cell] = (sumB.toFloat() / kept).coerceAtLeast(42f)
                    } else {
                        bgR[cell] = 220f; bgG[cell] = 220f; bgB[cell] = 220f
                    }
                } else {
                    bgR[cell] = 220f; bgG[cell] = 220f; bgB[cell] = 220f
                }
            }
        }

        val tmp = FloatArray(gw * gh)
        val radius = 2
        fun smoothChannel(grid: FloatArray) {
            repeat(2) {
                for (y in 0 until gh) {
                    val row = y * gw
                    for (x in 0 until gw) {
                        var sum = 0f; var c = 0
                        val xs = max(0, x - radius); val xe = min(gw - 1, x + radius)
                        for (xx in xs..xe) { sum += grid[row + xx]; c++ }
                        tmp[row + x] = sum / c
                    }
                }
                for (x in 0 until gw) {
                    for (y in 0 until gh) {
                        var sum = 0f; var c = 0
                        val ys = max(0, y - radius); val ye = min(gh - 1, y + radius)
                        for (yy in ys..ye) { sum += tmp[yy * gw + x]; c++ }
                        grid[y * gw + x] = sum / c
                    }
                }
            }
        }
        smoothChannel(bgR); smoothChannel(bgG); smoothChannel(bgB)

        val targetPaper = 248f
        val s = strength.coerceIn(0f, 1f)
        for (y in 0 until height) {
            val fy = (y.toFloat() / gridStep.toFloat()).coerceIn(0f, (gh - 1).toFloat())
            val y0 = fy.toInt().coerceAtMost(gh - 2)
            val wy = (fy - y0).coerceIn(0f, 1f)
            val row = y * width
            val gRow0 = y0 * gw
            val gRow1 = (y0 + 1) * gw
            for (x in 0 until width) {
                val fx = (x.toFloat() / gridStep.toFloat()).coerceIn(0f, (gw - 1).toFloat())
                val x0 = fx.toInt().coerceAtMost(gw - 2)
                val wx = (fx - x0).coerceIn(0f, 1f)

                val w00 = (1f - wx) * (1f - wy)
                val w10 = wx * (1f - wy)
                val w01 = (1f - wx) * wy
                val w11 = wx * wy

                val localR = (bgR[gRow0 + x0] * w00 + bgR[gRow0 + x0 + 1] * w10 + bgR[gRow1 + x0] * w01 + bgR[gRow1 + x0 + 1] * w11).coerceAtLeast(48f)
                val localG = (bgG[gRow0 + x0] * w00 + bgG[gRow0 + x0 + 1] * w10 + bgG[gRow1 + x0] * w01 + bgG[gRow1 + x0 + 1] * w11).coerceAtLeast(48f)
                val localB = (bgB[gRow0 + x0] * w00 + bgB[gRow0 + x0 + 1] * w10 + bgB[gRow1 + x0] * w01 + bgB[gRow1 + x0 + 1] * w11).coerceAtLeast(48f)

                val gainR = 1f + ((targetPaper / localR).coerceIn(0.85f, 3.2f) - 1f) * s
                val gainG = 1f + ((targetPaper / localG).coerceIn(0.85f, 3.2f) - 1f) * s
                val gainB = 1f + ((targetPaper / localB).coerceIn(0.85f, 3.2f) - 1f) * s

                val p = argb[row + x]
                val r = (((p shr 16) and 0xFF) * gainR).roundToInt().coerceIn(0, 255)
                val g = (((p shr 8) and 0xFF) * gainG).roundToInt().coerceIn(0, 255)
                val b = ((p and 0xFF) * gainB).roundToInt().coerceIn(0, 255)
                argb[row + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    private fun applyLighten(argb: IntArray, width: Int, height: Int) {
        val n = width * height
        val lut = IntArray(256)
        for (i in 0..255) {
            val t = i / 255f
            val lifted = t.toDouble().pow(0.78).toFloat()
            val stretched = ((lifted - 0.04f) / 0.90f).coerceIn(0f, 1f)
            lut[i] = (stretched * 255f).roundToInt().coerceIn(0, 255)
        }
        for (i in 0 until n) {
            val p = argb[i]
            val r = lut[(p shr 16) and 0xFF]
            val g = lut[(p shr 8) and 0xFF]
            val b = lut[p and 0xFF]
            argb[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
    }

    private fun applyMagicColor(argb: IntArray, width: Int, height: Int) {
        val n = width * height
        val lut = IntArray(256)
        for (i in 0..255) {
            val t = i / 255f
            val stretched = ((t - 0.11f) / 0.76f).coerceIn(0f, 1f)
            val curved = stretched * stretched * (3f - 2f * stretched)
            val blended = stretched * 0.58f + curved * 0.42f
            lut[i] = (blended * 255f).roundToInt().coerceIn(0, 255)
        }
        val satBoost = 1.30f
        for (i in 0 until n) {
            val p = argb[i]
            val r0 = lut[(p shr 16) and 0xFF].toFloat()
            val g0 = lut[(p shr 8) and 0xFF].toFloat()
            val b0 = lut[p and 0xFF].toFloat()
            val lum = 0.299f * r0 + 0.587f * g0 + 0.114f * b0
            val r = (lum + (r0 - lum) * satBoost).roundToInt().coerceIn(0, 255)
            val g = (lum + (g0 - lum) * satBoost).roundToInt().coerceIn(0, 255)
            val b = (lum + (b0 - lum) * satBoost).roundToInt().coerceIn(0, 255)
            argb[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        }
        applyLumaUnsharpMask(argb, width, height, amount = 0.52f)
    }

    /**
     * Pure-Kotlin 8x8 tile **CLAHE** (Contrast Limited Adaptive Histogram Equalization)
     * with bilinear CDF interpolation across adjacent tiles (zero OpenCV dependency).
     * Applied on luminance ratio only so document ink hues stay completely natural!
     */
    fun applyClaheEnhance(
        argb: IntArray,
        width: Int,
        height: Int,
        tilesX: Int = 8,
        tilesY: Int = 8,
        clipLimit: Float = 2.4f,
    ) {
        if (width < 16 || height < 16) return
        val n = width * height
        val luma = IntArray(n)
        for (i in 0 until n) {
            val p = argb[i]
            luma[i] = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }

        val gx = tilesX.coerceIn(2, min(12, width / 4))
        val gy = tilesY.coerceIn(2, min(12, height / 4))
        val tileW = (width + gx - 1) / gx
        val tileH = (height + gy - 1) / gy

        val cdfMaps = Array(gy) { ty ->
            Array(gx) { tx ->
                val sx = tx * tileW
                val sy = ty * tileH
                val ex = min(width, sx + tileW)
                val ey = min(height, sy + tileH)
                val area = max(1, (ex - sx) * (ey - sy))
                val hist = IntArray(256)
                for (y in sy until ey) {
                    val row = y * width
                    for (x in sx until ex) hist[luma[row + x]]++
                }
                val absClip = max(1, (clipLimit * area / 256f).toInt())
                var clipped = 0
                for (i in 0..255) {
                    if (hist[i] > absClip) {
                        clipped += hist[i] - absClip
                        hist[i] = absClip
                    }
                }
                val redist = clipped / 256
                val rem = clipped % 256
                for (i in 0..255) hist[i] += redist
                if (rem > 0) {
                    val step = 256 / rem.coerceAtMost(256)
                    var idx = 0
                    var left = rem
                    while (left > 0 && idx < 256) {
                        hist[idx]++; idx += max(1, step); left--
                    }
                }
                val cdf = IntArray(256)
                var cum = 0
                var minNonZero = -1
                for (i in 0..255) {
                    cum += hist[i]
                    cdf[i] = cum
                    if (hist[i] > 0 && minNonZero < 0) minNonZero = cum
                }
                val denom = max(1, cum - minNonZero).toFloat()
                IntArray(256) { i ->
                    if (minNonZero < 0 || cum == minNonZero) i
                    else (((cdf[i] - minNonZero).coerceAtLeast(0) / denom) * 255f).roundToInt().coerceIn(0, 255)
                }
            }
        }

        // Bilinear CDF mapping blended cleanly (65% CLAHE + 35% original) to protect clean white paper
        for (y in 0 until height) {
            val tyCoord = ((y + 0.5f) / tileH) - 0.5f
            val ty0 = floor(tyCoord).toInt()
            val ty1 = ty0 + 1
            val dy = (tyCoord - ty0).coerceIn(0f, 1f)
            val cy0 = ty0.coerceIn(0, gy - 1)
            val cy1 = ty1.coerceIn(0, gy - 1)
            val row = y * width
            for (x in 0 until width) {
                val txCoord = ((x + 0.5f) / tileW) - 0.5f
                val tx0 = floor(txCoord).toInt()
                val tx1 = tx0 + 1
                val dx = (txCoord - tx0).coerceIn(0f, 1f)
                val cx0 = tx0.coerceIn(0, gx - 1)
                val cx1 = tx1.coerceIn(0, gx - 1)

                val idx = row + x
                val v = luma[idx]
                val top = cdfMaps[cy0][cx0][v] * (1f - dx) + cdfMaps[cy0][cx1][v] * dx
                val bot = cdfMaps[cy1][cx0][v] * (1f - dx) + cdfMaps[cy1][cx1][v] * dx
                val claheVal = top * (1f - dy) + bot * dy
                val targetLum = if (v >= 232) 252f else (v * 0.35f + claheVal * 0.65f)
                val scale = if (v > 6) (targetLum / v.toFloat()).coerceIn(0.35f, 2.2f) else 1f

                val p = argb[idx]
                val r = (((p shr 16) and 0xFF) * scale).roundToInt().coerceIn(0, 255)
                val g = (((p shr 8) and 0xFF) * scale).roundToInt().coerceIn(0, 255)
                val b = ((p and 0xFF) * scale).roundToInt().coerceIn(0, 255)
                argb[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
        applyLumaUnsharpMask(argb, width, height, amount = 0.40f)
    }

    private fun applyLumaUnsharpMask(argb: IntArray, width: Int, height: Int, amount: Float) {
        if (width < 4 || height < 4) return
        val n = width * height
        val origLuma = IntArray(n)
        for (i in 0 until n) {
            val p = argb[i]
            origLuma[i] = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
        }
        for (y in 1 until height - 1) {
            val row = y * width
            for (x in 1 until width - 1) {
                val idx = row + x
                val center = origLuma[idx]
                val avg = (
                    origLuma[idx - 1] + origLuma[idx + 1] +
                        origLuma[idx - width] + origLuma[idx + width]
                    ) * 0.25f
                val delta = ((center - avg) * amount).roundToInt()
                if (abs(delta) < 3) continue
                val p = argb[idx]
                val r = (((p shr 16) and 0xFF) + delta).coerceIn(0, 255)
                val g = (((p shr 8) and 0xFF) + delta).coerceIn(0, 255)
                val b = ((p and 0xFF) + delta).coerceIn(0, 255)
                argb[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }
    }

    private fun applyCrispGrayscale(argb: IntArray, width: Int, height: Int) {
        val n = width * height
        val lut = IntArray(256)
        for (i in 0..255) {
            val t = i / 255f
            val s = ((t - 0.14f) / 0.72f).coerceIn(0f, 1f)
            val c = s * s * (3f - 2f * s)
            lut[i] = ((s * 0.55f + c * 0.45f) * 255f).roundToInt().coerceIn(0, 255)
        }
        for (i in 0 until n) {
            val p = argb[i]
            val lum = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
            val g = lut[lum]
            argb[i] = (0xFF shl 24) or (g shl 16) or (g shl 8) or g
        }
    }

    /**
     * CamScanner "Eco" ink-saver mode: aggressively pushes background noise cleanly to pure
     * white (`255`) while keeping ink legible soft charcoal (~42) — drastically reduces JPEG
     * entropy and printer toner consumption!
     */
    private fun applyEcoSaver(argb: IntArray, width: Int, height: Int) {
        applyRobustWolfSauvolaThreshold(argb, width, height, inkFloor = 46, kFactor = 0.26)
    }

    /**
     * Robust **Wolf-Jolion (2003) / Sauvola (2000)** hybrid adaptive binarization using two O(1)
     * integral images (`sum` and `sumSq`):
     *   T(x, y) = m(x, y) - k * (1 - s(x, y) / R) * (m(x, y) - M)
     * where `M` is the **1st-percentile** minimum luma (resistant to single black specks!) and
     * `R` is bounded by the true max local stdDev (`>= 64.0`). Keeps faint text in shadowed book
     * gutters crisp while wiping clean white backgrounds to pure `255`.
     */
    private fun applyRobustWolfSauvolaThreshold(
        argb: IntArray,
        width: Int,
        height: Int,
        inkFloor: Int = 10,
        kFactor: Double = 0.24,
    ) {
        val n = width * height
        val luma = IntArray(n)
        val hist = IntArray(256)
        for (i in 0 until n) {
            val p = argb[i]
            val v = (((p shr 16) and 0xFF) * 77 + ((p shr 8) and 0xFF) * 150 + (p and 0xFF) * 29) shr 8
            luma[i] = v
            hist[v]++
        }

        // Robust 0.5%–1% global minimum M (ignores single dark dust pixels)
        val p1Target = max(1, (n * 0.01).toInt())
        var acc = 0
        var robustMin = 0.0
        for (i in 0..255) {
            acc += hist[i]
            if (acc >= p1Target) {
                robustMin = i.toDouble()
                break
            }
        }

        val iw = width + 1
        val integral = LongArray(iw * (height + 1))
        val integralSq = LongArray(iw * (height + 1))
        for (y in 0 until height) {
            var rowSum = 0L
            var rowSqSum = 0L
            val lRow = y * width
            val iRow = (y + 1) * iw
            val prevRow = y * iw
            for (x in 0 until width) {
                val v = luma[lRow + x].toLong()
                rowSum += v
                rowSqSum += v * v
                integral[iRow + x + 1] = integral[prevRow + x + 1] + rowSum
                integralSq[iRow + x + 1] = integralSq[prevRow + x + 1] + rowSqSum
            }
        }

        val halfWin = (min(width, height) / 28).coerceIn(9, 26)
        // Quick pass sampling grid to determine robust max local stdDev R (Wolf-Jolion denominator)
        var maxStd = 64.0
        val sampleStep = max(2, halfWin / 2)
        for (y in 0 until height step sampleStep) {
            val y0 = max(0, y - halfWin); val y1 = min(height - 1, y + halfWin)
            val r0 = y0 * iw; val r1 = (y1 + 1) * iw
            for (x in 0 until width step sampleStep) {
                val x0 = max(0, x - halfWin); val x1 = min(width - 1, x + halfWin)
                val area = ((x1 - x0 + 1) * (y1 - y0 + 1)).toDouble()
                val sum = (integral[r1 + x1 + 1] - integral[r0 + x1 + 1] - integral[r1 + x0] + integral[r0 + x0]).toDouble()
                val sqSum = (integralSq[r1 + x1 + 1] - integralSq[r0 + x1 + 1] - integralSq[r1 + x0] + integralSq[r0 + x0]).toDouble()
                val mean = sum / area
                val std = sqrt((sqSum / area - mean * mean).coerceAtLeast(0.0))
                if (std > maxStd) maxStd = std
            }
        }
        val invR = 1.0 / maxStd.coerceIn(64.0, 128.0)

        for (y in 0 until height) {
            val y0 = max(0, y - halfWin); val y1 = min(height - 1, y + halfWin)
            val r0 = y0 * iw; val r1 = (y1 + 1) * iw
            val lRow = y * width
            for (x in 0 until width) {
                val x0 = max(0, x - halfWin); val x1 = min(width - 1, x + halfWin)
                val area = ((x1 - x0 + 1) * (y1 - y0 + 1)).toDouble()
                val sum = (integral[r1 + x1 + 1] - integral[r0 + x1 + 1] - integral[r1 + x0] + integral[r0 + x0]).toDouble()
                val sqSum = (integralSq[r1 + x1 + 1] - integralSq[r0 + x1 + 1] - integralSq[r1 + x0] + integralSq[r0 + x0]).toDouble()
                val mean = sum / area
                val stdDev = sqrt((sqSum / area - mean * mean).coerceAtLeast(0.0))

                // Wolf-Jolion adaptive threshold (with robust 1st-percentile global min M)
                val threshold = mean - kFactor * (1.0 - (stdDev * invR)) * (mean - robustMin).coerceAtLeast(0.0)
                val cur = luma[lRow + x].toDouble()
                val outVal = when {
                    cur < threshold - 14.0 -> inkFloor
                    cur > threshold + 14.0 -> 255
                    else -> {
                        val t = (cur - (threshold - 14.0)) / 28.0
                        (inkFloor + t * (255 - inkFloor)).roundToInt().coerceIn(inkFloor, 255)
                    }
                }
                argb[lRow + x] = (0xFF shl 24) or (outVal shl 16) or (outVal shl 8) or outVal
            }
        }
    }

    /**
     * Compiles enhanced scanned pages into a compact, standard PDF 1.4 file with direct JPEG streams.
     */
    suspend fun compilePagesToPdf(
        pages: List<ScannedPageItem>,
        outputFile: File,
        documentTitle: String? = null,
    ): File = withContext(Dispatchers.IO) {
        require(pages.isNotEmpty()) { "At least one scanned page is required" }
        val jpegPages = pages.map { page ->
            val path = page.processedPath?.takeIf { File(it).exists() } ?: page.sourcePath
            val f = File(path)
            val bytes = if (f.exists() && f.length() > 0L) {
                f.readBytes()
            } else {
                error("Missing scanned page file")
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val w = if (bounds.outWidth > 0) bounds.outWidth else page.outputWidth.coerceAtLeast(100)
            val h = if (bounds.outHeight > 0) bounds.outHeight else page.outputHeight.coerceAtLeast(100)
            PdfJpegPage(
                jpegBytes = bytes,
                widthPx = w,
                heightPx = h,
                isGrayscale = page.filterMode == ScanFilterMode.GRAYSCALE ||
                    page.filterMode == ScanFilterMode.BLACK_AND_WHITE ||
                    page.filterMode == ScanFilterMode.ECO,
            )
        }
        outputFile.parentFile?.mkdirs()
        writeCompactPdf(jpegPages, outputFile, documentTitle)
        outputFile
    }

    /**
     * Pure-JVM PDF 1.4 writer embedding JPEG image streams directly via `/DCTDecode`
     * with clean `/Info` metadata, accurate byte-offset `xref` table, and `%%EOF`.
     */
    fun writeCompactPdf(
        pages: List<PdfJpegPage>,
        outputFile: File,
        documentTitle: String? = null,
    ) {
        require(pages.isNotEmpty()) { "Cannot write empty PDF" }
        FileOutputStream(outputFile).use { fos ->
            BufferedOutputStream(fos, 65_536).use { out ->
                writeCompactPdfToStream(pages, out, documentTitle)
            }
        }
    }

    fun writeCompactPdfToStream(
        pages: List<PdfJpegPage>,
        output: OutputStream,
        documentTitle: String? = null,
    ) {
        require(pages.isNotEmpty()) { "Cannot write empty PDF" }
        var pos = 0L
        fun writeAscii(text: String) {
            val bytes = text.toByteArray(Charsets.US_ASCII)
            output.write(bytes)
            pos += bytes.size
        }
        fun writeBytes(data: ByteArray) {
            output.write(data)
            pos += data.size
        }

        // Objects:
        // 1: Catalog
        // 2: Pages
        // 3: Info metadata
        // For each page i in 0..N-1:
        //   pageObj = 4 + i * 3
        //   imgObj  = 5 + i * 3
        //   cntObj  = 6 + i * 3
        val totalObjects = 3 + pages.size * 3
        val offsets = LongArray(totalObjects + 1)

        writeAscii("%PDF-1.4\n")
        writeBytes(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        offsets[1] = pos
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        val kids = (pages.indices).joinToString(" ") { "${4 + it * 3} 0 R" }
        offsets[2] = pos
        writeAscii("2 0 obj\n<< /Type /Pages /Count ${pages.size} /Kids [ $kids ] >>\nendobj\n")

        val safeTitle = (documentTitle ?: "Scanned Document")
            .replace("\\", "\\\\")
            .replace("(", "\\(")
            .replace(")", "\\)")
            .filter { it.code in 32..126 }
            .take(120)
            .ifBlank { "Scanned Document" }
        offsets[3] = pos
        writeAscii("3 0 obj\n<< /Title ($safeTitle) /Creator (boooqd Scanner) /Producer (boooqd PDF 1.4 Engine) >>\nendobj\n")

        pages.forEachIndexed { idx, page ->
            val pageObj = 4 + idx * 3
            val imgObj = 5 + idx * 3
            val cntObj = 6 + idx * 3
            val isLandscape = page.widthPx > page.heightPx
            val pageW = if (isLandscape) A4_LONG_PT else A4_SHORT_PT
            val pageH = if (isLandscape) A4_SHORT_PT else A4_LONG_PT

            val imgAspect = page.widthPx.coerceAtLeast(1).toFloat() / page.heightPx.coerceAtLeast(1).toFloat()
            val pageAspect = pageW / pageH
            val drawW: Float
            val drawH: Float
            if (imgAspect > pageAspect) {
                drawW = pageW
                drawH = pageW / imgAspect
            } else {
                drawH = pageH
                drawW = pageH * imgAspect
            }
            val offX = (pageW - drawW) * 0.5f
            val offY = (pageH - drawH) * 0.5f

            val pageWStr = String.format(Locale.US, "%.2f", pageW)
            val pageHStr = String.format(Locale.US, "%.2f", pageH)
            val drawWStr = String.format(Locale.US, "%.2f", drawW)
            val drawHStr = String.format(Locale.US, "%.2f", drawH)
            val offXStr = String.format(Locale.US, "%.2f", offX)
            val offYStr = String.format(Locale.US, "%.2f", offY)

            val contentStream = "q\n$drawWStr 0 0 $drawHStr $offXStr $offYStr cm\n/Im$idx Do\nQ\n"
            val contentBytes = contentStream.toByteArray(Charsets.US_ASCII)

            offsets[pageObj] = pos
            writeAscii(
                "$pageObj 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R " +
                    "/MediaBox [ 0 0 $pageWStr $pageHStr ] " +
                    "/Resources << /XObject << /Im$idx $imgObj 0 R >> >> " +
                    "/Contents $cntObj 0 R >>\n" +
                    "endobj\n",
            )

            offsets[imgObj] = pos
            writeAscii(
                "$imgObj 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image " +
                    "/Width ${page.widthPx.coerceAtLeast(1)} " +
                    "/Height ${page.heightPx.coerceAtLeast(1)} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 " +
                    "/Filter /DCTDecode /Length ${page.jpegBytes.size} >>\n" +
                    "stream\n",
            )
            writeBytes(page.jpegBytes)
            writeAscii("\nendstream\nendobj\n")

            offsets[cntObj] = pos
            writeAscii(
                "$cntObj 0 obj\n" +
                    "<< /Length ${contentBytes.size} >>\n" +
                    "stream\n",
            )
            writeBytes(contentBytes)
            writeAscii("endstream\nendobj\n")
        }

        val xrefPos = pos
        writeAscii("xref\n0 ${totalObjects + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjects) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[objId]))
        }
        writeAscii(
            "trailer\n" +
                "<< /Size ${totalObjects + 1} /Root 1 0 R /Info 3 0 R >>\n" +
                "startxref\n" +
                "$xrefPos\n" +
                "%%EOF\n",
        )
        output.flush()
    }

    suspend fun createThumbnailBytes(path: String, maxLongEdge: Int = 220): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bmp = decodeSampledBitmap(path, maxLongEdge) ?: return@runCatching null
            try {
                ByteArrayOutputStream().use { bos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 76, bos)
                    bos.toByteArray()
                }
            } finally {
                bmp.recycle()
            }
        }.getOrNull()
    }
}
