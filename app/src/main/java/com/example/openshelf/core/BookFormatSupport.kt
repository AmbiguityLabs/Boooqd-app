package com.example.openshelf.core

import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import com.example.openshelf.model.Book
import com.example.openshelf.model.PdfTicket
import java.io.File
import java.util.Locale
import java.util.zip.ZipFile

enum class ReaderEngineKind {
    PDF,
    REFLOWABLE_EBOOK,
    COMIC_CBZ,
    DOWNLOAD_ONLY,
}

object BookFormatSupport {

    val SUPPORTED_UPLOAD_EXTENSIONS: Set<String> = linkedSetOf(
        "pdf",
        "epub",
        "djvu",
        "mobi",
        "azw3",
        "fb2",
        "cbz",
        "cbr",
        "xps",
        "oxps",
        "fdf",
        "xfdf",
    )

    val EBOOK_RENDERABLE_EXTENSIONS: Set<String> = setOf("epub", "mobi", "azw3", "fb2", "cbz")

    val DOWNLOAD_ONLY_EXTENSIONS: Set<String> = setOf("djvu", "cbr", "xps", "oxps", "fdf", "xfdf")

    val UPLOAD_ACCEPT_MIME_TYPES: Array<String> = arrayOf(
        "application/pdf",
        "application/epub+zip",
        "image/vnd.djvu",
        "image/x-djvu",
        "application/x-mobipocket-ebook",
        "application/vnd.amazon.ebook",
        "application/x-fictionbook+xml",
        "application/vnd.comicbook+zip",
        "application/x-cbz",
        "application/vnd.comicbook-rar",
        "application/x-cbr",
        "application/oxps",
        "application/vnd.ms-xpsdocument",
        "application/vnd.fdf",
        "application/vnd.adobe.xfdf",
        "application/octet-stream",
        "*/*",
    )

    private val PDF_MAGIC = "%PDF-".encodeToByteArray()
    private val FDF_MAGIC = "%FDF-".encodeToByteArray()
    private val DJVU_MAGIC = "AT&TFORM".encodeToByteArray()
    private val RAR_MAGIC = "Rar!".encodeToByteArray()
    private val MOBI_MAGIC = "BOOKMOBI".encodeToByteArray()
    private val PALMDOC_MAGIC = "TEXtREAd".encodeToByteArray()

    fun isAllowedUploadExtension(ext: String?): Boolean =
        normalizeFormatToken(ext) in SUPPORTED_UPLOAD_EXTENSIONS

    fun normalizeFormatToken(raw: String?): String {
        val clean = raw?.trim()?.lowercase(Locale.US).orEmpty()
        if (clean.isEmpty()) return ""
        val strippedDot = clean.removePrefix(".")
        return when (strippedDot) {
            "application/pdf" -> "pdf"
            "application/epub+zip", "application/epub" -> "epub"
            "image/vnd.djvu", "image/x-djvu", "application/djvu", "djv" -> "djvu"
            "application/x-mobipocket-ebook", "prc" -> "mobi"
            "application/vnd.amazon.ebook", "application/x-mobi8-ebook", "kf8" -> "azw3"
            "application/x-fictionbook+xml", "application/x-fictionbook", "fb2.zip" -> "fb2"
            "application/vnd.comicbook+zip", "application/x-cbz" -> "cbz"
            "application/vnd.comicbook-rar", "application/x-cbr" -> "cbr"
            "application/vnd.ms-xpsdocument" -> "xps"
            "application/oxps" -> "oxps"
            "application/vnd.fdf" -> "fdf"
            "application/vnd.adobe.xfdf", "application/xfdf" -> "xfdf"
            else -> strippedDot.substringBefore(';').trim()
        }
    }

    fun extractExtensionFromPathOrUrl(pathOrUrl: String?): String {
        if (pathOrUrl.isNullOrBlank()) return ""
        val noQuery = pathOrUrl.substringBefore('?').substringBefore('#')
        val lastSeg = noQuery.substringAfterLast('/')
        if (!lastSeg.contains('.')) return ""
        val ext = lastSeg.substringAfterLast('.').lowercase(Locale.US).trim()
        return if (ext in SUPPORTED_UPLOAD_EXTENSIONS) ext else ""
    }

    fun resolveBookFormat(
        ticket: PdfTicket? = null,
        book: Book? = null,
        fileName: String? = null,
        file: File? = null,
    ): String {
        val fromTicketFormat = normalizeFormatToken(ticket?.format).takeIf { it in SUPPORTED_UPLOAD_EXTENSIONS }
        if (fromTicketFormat != null) return fromTicketFormat

        val fromTicketExt = normalizeFormatToken(ticket?.extension).takeIf { it in SUPPORTED_UPLOAD_EXTENSIONS }
        if (fromTicketExt != null) return fromTicketExt

        val fromTicketMime = normalizeFormatToken(ticket?.mimeType).takeIf { it in SUPPORTED_UPLOAD_EXTENSIONS }
        if (fromTicketMime != null) return fromTicketMime

        val fromBook = normalizeFormatToken(book?.format).takeIf { it in SUPPORTED_UPLOAD_EXTENSIONS }
        if (fromBook != null) return fromBook

        val fromFileName = extractExtensionFromPathOrUrl(fileName)
        if (fromFileName.isNotEmpty()) return fromFileName

        val fromLocalPath = extractExtensionFromPathOrUrl(book?.localFilePath)
        if (fromLocalPath.isNotEmpty()) return fromLocalPath

        val fromFileUrl = extractExtensionFromPathOrUrl(book?.fileUrl)
        if (fromFileUrl.isNotEmpty()) return fromFileUrl

        if (file != null && file.exists()) {
            val fromFileExt = extractExtensionFromPathOrUrl(file.name)
            if (fromFileExt.isNotEmpty()) return fromFileExt
            val sniffed = sniffFormatFromFile(file)
            if (!sniffed.isNullOrBlank()) return sniffed
        }
        return "pdf"
    }

    fun classifyReaderEngine(formatRaw: String?): ReaderEngineKind {
        return when (normalizeFormatToken(formatRaw)) {
            "", "pdf" -> ReaderEngineKind.PDF
            "epub", "mobi", "azw3", "fb2" -> ReaderEngineKind.REFLOWABLE_EBOOK
            "cbz" -> ReaderEngineKind.COMIC_CBZ
            else -> ReaderEngineKind.DOWNLOAD_ONLY
        }
    }

    fun formatDisplayBadge(formatRaw: String?): String {
        val fmt = normalizeFormatToken(formatRaw).ifBlank { "pdf" }
        return fmt.uppercase(Locale.US)
    }

    fun mimeTypeForFormat(formatRaw: String?): String {
        return when (normalizeFormatToken(formatRaw)) {
            "epub" -> "application/epub+zip"
            "djvu" -> "image/vnd.djvu"
            "mobi" -> "application/x-mobipocket-ebook"
            "azw3" -> "application/vnd.amazon.ebook"
            "fb2" -> "application/x-fictionbook+xml"
            "cbz" -> "application/vnd.comicbook+zip"
            "cbr" -> "application/vnd.comicbook-rar"
            "xps" -> "application/vnd.ms-xpsdocument"
            "oxps" -> "application/oxps"
            "fdf" -> "application/vnd.fdf"
            "xfdf" -> "application/vnd.adobe.xfdf"
            else -> "application/pdf"
        }
    }

    /**
     * Reads up to [maxBytes] (default 4 KB = 4096 bytes) from the start of [file] for `/upload/init`
     * multi-format magic validation.
     */
    fun readFileHeadBytes(file: File, maxBytes: Int = 4096): ByteArray {
        if (!file.exists() || !file.isFile || maxBytes <= 0) return ByteArray(0)
        val probe = ByteArray(maxBytes)
        var filled = 0
        runCatching {
            file.inputStream().use { input ->
                while (filled < maxBytes) {
                    val n = input.read(probe, filled, maxBytes - filled)
                    if (n <= 0) break
                    filled += n
                }
            }
        }
        return if (filled == probe.size) probe else probe.copyOf(filled)
    }

    /**
     * Reads up to [maxBytes] (default 4 KB = 4096 bytes) from the end of [file] for `/upload/init`
     * pre-upload EOF/ZIP validation (`STRICT_EOF=on` in PDFGate v6.0.0).
     */
    fun readFileTailBytes(file: File, maxBytes: Int = 4096): ByteArray {
        if (!file.exists() || !file.isFile || maxBytes <= 0) return ByteArray(0)
        val length = file.length()
        if (length <= 0L) return ByteArray(0)
        val toRead = minOf(length, maxBytes.toLong()).toInt()
        val startOffset = (length - toRead).coerceAtLeast(0L)
        val probe = ByteArray(toRead)
        var filled = 0
        runCatching {
            java.io.RandomAccessFile(file, "r").use { raf ->
                raf.seek(startOffset)
                while (filled < toRead) {
                    val n = raf.read(probe, filled, toRead - filled)
                    if (n <= 0) break
                    filled += n
                }
            }
        }
        return if (filled == probe.size) probe else probe.copyOf(filled)
    }

    /**
     * Verifies whether a PDF actually requires a user password to open by trying Android's
     * native `PdfRenderer`. PDFs with owner/permission `/Encrypt` dictionaries and an empty
     * user password open cleanly without throwing `SecurityException` and MUST be allowed.
     */
    fun isPdfPasswordProtectedToOpen(file: File): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 16L) return false
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use {
                    false
                }
            }
        } catch (_: SecurityException) {
            true
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Fast cached-file sanity check that supports both PDF and multi-format ebooks.
     * Avoids falsely deleting valid owner-encrypted PDFs or EPUB/MOBI/CBZ offline files.
     */
    fun isCachedFileReadable(file: File, formatHint: String? = null): Boolean {
        if (!file.exists() || !file.isFile || file.length() < 16L) return false
        val fmt = resolveBookFormat(fileName = file.name, file = file).ifBlank {
            normalizeFormatToken(formatHint).ifBlank { "pdf" }
        }
        return if (fmt == "pdf") {
            val probe = BoooqdNativeCore.probePdfFile(file)
            probe.isValidHeader && probe.fileSizeBytes >= 16L && !isPdfPasswordProtectedToOpen(file)
        } else {
            val sniffed = sniffFormatFromFile(file)
            sniffed != null || fmt in SUPPORTED_UPLOAD_EXTENSIONS
        }
    }

    fun sniffFormatFromFile(file: File, fileNameHint: String? = null): String? {
        if (!file.exists() || !file.isFile || file.length() < 8L) return null
        val effectiveName = fileNameHint?.takeIf { it.isNotBlank() } ?: file.name
        val head = readFileHeadBytes(file, 4096)
        val extHint = extractExtensionFromPathOrUrl(effectiveName).ifBlank {
            extractExtensionFromPathOrUrl(file.name).ifBlank { null }
        }
        val headMatch = sniffFormatFromHead(head, head.size, effectiveName)
        if (headMatch != null && headMatch != "zip") return headMatch

        // Disambiguate ZIP-based containers (EPUB, CBZ, XPS, OXPS) using ZipFile entries
        if (head.size >= 2 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
            val zipKind = runCatching {
                ZipFile(file).use { zip ->
                    val mimeEntry = zip.getEntry("mimetype")
                    if (mimeEntry != null) {
                        val mimeText = zip.getInputStream(mimeEntry).bufferedReader().use { it.readText() }.trim()
                        if (mimeText.contains("epub", ignoreCase = true)) return@use "epub"
                    }
                    if (zip.getEntry("META-INF/container.xml") != null) return@use "epub"
                    val entries = zip.entries()
                    var hasImages = false
                    var hasXpsParts = false
                    while (entries.hasMoreElements()) {
                        val n = entries.nextElement().name.lowercase(Locale.US)
                        if (n.endsWith(".fpage") || n.endsWith(".fdseq") || n.contains("fixeddocumentsequence")) {
                            hasXpsParts = true
                            break
                        }
                        if (n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png") || n.endsWith(".webp")) {
                            hasImages = true
                        }
                    }
                    when {
                        hasXpsParts -> if (extHint == "oxps") "oxps" else "xps"
                        hasImages -> "cbz"
                        else -> extHint
                    }
                }
            }.getOrNull()
            if (zipKind != null) return zipKind
        }
        return extHint
    }

    fun sniffFormatFromHead(head: ByteArray, length: Int, fileNameHint: String? = null): String? {
        if (length < 4) return null
        val extHint = extractExtensionFromPathOrUrl(fileNameHint).ifBlank { null }

        if (indexOfBytes(head, length, PDF_MAGIC) >= 0) return "pdf"
        if (indexOfBytes(head, length, FDF_MAGIC) >= 0) return "fdf"
        if (startsWithBytes(head, length, DJVU_MAGIC)) return "djvu"
        if (startsWithBytes(head, length, RAR_MAGIC)) return "cbr"

        // PalmDOC / MOBI / AZW3 magic sits at byte offset 60 in PalmDB header
        if (length >= 68) {
            val typeTag = ByteArray(8) { idx -> head[60 + idx] }
            if (typeTag.contentEquals(MOBI_MAGIC) || typeTag.contentEquals(PALMDOC_MAGIC)) {
                return if (extHint == "azw3") "azw3" else "mobi"
            }
        }

        // ZIP magic ('PK\x03\x04' or 'PK\x05\x06')
        if (head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte()) {
            val headStr = String(head, 0, length.coerceAtMost(512), Charsets.ISO_8859_1)
            return when {
                headStr.contains("application/epub+zip") -> "epub"
                extHint in setOf("epub", "cbz", "xps", "oxps", "azw3") -> extHint
                else -> "zip"
            }
        }

        // XML-based formats (FB2, XFDF)
        val textHead = String(head, 0, length.coerceAtMost(1024), Charsets.UTF_8).lowercase(Locale.US)
        if (textHead.contains("<fictionbook")) return "fb2"
        if (textHead.contains("<xfdf")) return "xfdf"
        if (textHead.trimStart().startsWith("<?xml") && extHint in setOf("fb2", "xfdf")) {
            return extHint
        }

        return null
    }

    fun supportsUploadFile(file: File, displayName: String? = null): Boolean {
        val ext = extractExtensionFromPathOrUrl(displayName).ifBlank {
            extractExtensionFromPathOrUrl(file.name)
        }
        val sniffed = sniffFormatFromFile(file)
        return when {
            sniffed == "pdf" -> true
            sniffed != null && sniffed in SUPPORTED_UPLOAD_EXTENSIONS -> true
            ext in SUPPORTED_UPLOAD_EXTENSIONS -> true
            else -> false
        }
    }

    private fun startsWithBytes(haystack: ByteArray, length: Int, prefix: ByteArray): Boolean {
        if (length < prefix.size) return false
        for (i in prefix.indices) {
            if (haystack[i] != prefix[i]) return false
        }
        return true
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
