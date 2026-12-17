package com.example.openshelf.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import kotlin.math.roundToInt

data class PdfProbeResult(
    val isValidHeader: Boolean = false,
    val hasEofMarker: Boolean = false,
    val pageCount: Int = 0,
    val fileSizeBytes: Long = 0L,
    val isPasswordProtected: Boolean = false,
    val canRenderPages: Boolean = false,
)

object BoooqdNativeCore {
    private val PDF_MAGIC = "%PDF-".encodeToByteArray()
    private val PDF_EOF = "%%EOF".encodeToByteArray()

    fun probePdfFile(file: File): PdfProbeResult {
        if (!file.exists() || !file.isFile) return PdfProbeResult()
        val size = file.length()
        if (size < 16L) return PdfProbeResult(fileSizeBytes = size)

        val head = BookFormatSupport.readFileHeadBytes(file, 1024)
        val hasHeader = indexOfBytes(head, head.size, PDF_MAGIC) >= 0

        val hasEof = runCatching {
            val tailLen = minOf(size, 4096L).toInt()
            val tail = ByteArray(tailLen)
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(size - tailLen)
                raf.readFully(tail)
            }
            indexOfBytes(tail, tail.size, PDF_EOF) >= 0
        }.getOrDefault(false)

        if (!hasHeader) {
            return PdfProbeResult(
                isValidHeader = false,
                hasEofMarker = hasEof,
                fileSizeBytes = size,
            )
        }

        var pageCount = 0
        var passwordProtected = false
        var canRender = false

        try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    pageCount = renderer.pageCount.coerceAtLeast(0)
                    canRender = pageCount > 0
                }
            }
        } catch (_: SecurityException) {
            passwordProtected = true
        } catch (_: Throwable) {
            canRender = false
        }

        return PdfProbeResult(
            isValidHeader = true,
            hasEofMarker = hasEof,
            pageCount = pageCount,
            fileSizeBytes = size,
            isPasswordProtected = passwordProtected,
            canRenderPages = canRender,
        )
    }

    suspend fun sha256Hex(file: File): String = withContext(Dispatchers.IO) {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        digest.digest().joinToString("") { "%02x".format(it) }
    }

    suspend fun readHeadHexAndBase64(file: File, maxBytes: Int = 4096): Pair<String, String> =
        withContext(Dispatchers.IO) {
            val bytes = BookFormatSupport.readFileHeadBytes(file, maxBytes)
            val hex = bytes.joinToString("") { "%02x".format(it) }
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            hex to b64
        }

    suspend fun extractFirstPageCoverJpeg(
        pdfFile: File,
        outFile: File,
        targetWidthPx: Int = 560,
        quality: Int = 84,
    ): File? = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || !pdfFile.isFile) return@withContext null
        runCatching {
            ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@use null
                    renderer.openPage(0).use { page ->
                        val rawW = page.width.coerceAtLeast(1)
                        val rawH = page.height.coerceAtLeast(1)
                        val bmpW = targetWidthPx.coerceIn(240, 960)
                        val bmpH = (bmpW.toFloat() * rawH.toFloat() / rawW.toFloat())
                            .roundToInt()
                            .coerceIn(280, 1440)
                        val bmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(60, 95), fos)
                            fos.flush()
                        }
                        bmp.recycle()
                        outFile.takeIf { it.exists() && it.length() > 0L }
                    }
                }
            }
        }.getOrNull()
    }

    fun resolveDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        }.getOrNull()?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
    }

    suspend fun copyUriToTempFile(
        context: Context,
        uri: Uri,
        destDir: File,
        fileNameHint: String? = null,
        maxBytes: Long = 500L * 1024L * 1024L,
    ): File = withContext(Dispatchers.IO) {
        destDir.mkdirs()
        val rawName = (fileNameHint ?: resolveDisplayName(context, uri) ?: "book_${System.currentTimeMillis()}.pdf")
            .replace(Regex("[^a-zA-Z0-9._\\- ]"), "_")
            .trim()
            .ifBlank { "book_${System.currentTimeMillis()}.pdf" }
        val target = File(destDir, "${System.currentTimeMillis()}_$rawName")
        val resolver = context.contentResolver
        var total = 0L
        resolver.openInputStream(uri)?.use { input ->
            FileOutputStream(target).use { output ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) {
                        throw IllegalStateException("File exceeds maximum allowed size (${maxBytes / (1024L * 1024L)} MB).")
                    }
                    output.write(buf, 0, read)
                }
                output.flush()
            }
        } ?: throw IllegalStateException("Unable to read selected file.")
        target
    }

    private fun indexOfBytes(haystack: ByteArray, length: Int, needle: ByteArray): Int {
        if (needle.isEmpty() || needle.size > length) return -1
        val first = needle[0]
        val last = needle[needle.size - 1]
        val limit = length - needle.size
        outer@ for (i in 0..limit) {
            if (haystack[i] != first || haystack[i + needle.size - 1] != last) continue
            for (j in 1 until needle.size - 1) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }
}
