package com.example.openshelf.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.example.engine.rust.NativeRustPdfBridge
import com.example.engine.rust.RustPdfTriageReport
import com.example.openshelf.data.OpenShelfConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.Locale

data class UriFileMeta(
    val displayName: String,
    val sizeBytes: Long,
)

data class PdfAutoFillGuess(
    val title: String,
    val author: String,
    val language: String,
)

data class StagedUploadPdf(
    val file: File,
    val displayName: String,
    val probe: PdfProbeReport,
    val rustTriage: RustPdfTriageReport?,
    val autoCoverFile: File?,
    val autoCoverBitmap: Bitmap?,
    val autoFill: PdfAutoFillGuess,
    val ownedByStaging: Boolean = true,
    val detectedFormat: String = "pdf",
)

object PdfUploadStaging {

    private val PDF_MAGIC = "%PDF-".encodeToByteArray()
    private val EOF_MARKER = "%%EOF".encodeToByteArray()
    private val PAGE_MARKER = "/Type /Page".encodeToByteArray()
    private val HEX_CHARS = "0123456789abcdef".toCharArray()
    private val CTRL_CHARS_REGEX = Regex("""[\u0000-\u001F]+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val BOOK_EXT_REGEX = Regex("""(?i)\.(pdf|epub|djvu|mobi|azw3|fb2|cbz|cbr|xps|oxps|fdf|xfdf)$""")
    private val DUP_PAREN_NUM_REGEX = Regex("""(?i)\s*\(\d+\)$""")
    private val TAG_BRACKET_REGEX = Regex("""(?i)\[[^\]]*(?:telegram|boooqd|pdf|epub|mobi|drive|ebook|z-lib|zlib|anna)[^\]]*]""")
    private val BY_AUTHOR_REGEX = Regex("""^(.{2,}?)\s+(?:by|লিখেছেন|লেখক[:：]?)\s+(.{2,})$""", RegexOption.IGNORE_CASE)
    private val DASH_SPLIT_REGEX = Regex("""\s+[-–—|]\s+""")
    private val PAREN_AUTHOR_REGEX = Regex("""^(.{2,}?)\s*\(([^()]{3,50})\)$""")
    private val EDITION_HINT_REGEX = Regex("""(?i)\b(19\d\d|20\d\d|ed|edition|vol|part|pdf|epub|mobi|scan|hq|copy|version|v\d)\b""")
    private const val STORAGE_BUFFER_BYTES = 32L * 1024L * 1024L

    fun queryUriMetadata(context: Context, uri: Uri, fallbackName: String? = null): UriFileMeta {
        var displayName = fallbackName?.takeIf { it.isNotBlank() }
        var sizeBytes = -1L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                }
            }
        }
        if (displayName.isNullOrBlank()) {
            val mimeExt = runCatching {
                BookFormatSupport.normalizeFormatToken(context.contentResolver.getType(uri))
                    .takeIf { it in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS }
            }.getOrNull() ?: "pdf"
            displayName = uri.lastPathSegment
                ?.substringAfterLast('/')
                ?.substringAfterLast(':')
                ?.takeIf { it.isNotBlank() }
                ?: "book_${System.currentTimeMillis()}.$mimeExt"
        }
        return UriFileMeta(
            displayName = displayName!!,
            sizeBytes = sizeBytes,
        )
    }

    /**
     * Single-pass 128 KiB streaming copy from any Android ContentProvider URI (including Telegram)
     * into `cacheDir/upload_staging/`, supporting PDF, EPUB, DJVU, MOBI, AZW3, FB2, CBZ, CBR, XPS,
     * OXPS, FDF, and XFDF while preserving the file's real extension and verifying true PDF password
     * locks via [BookFormatSupport.isPdfPasswordProtectedToOpen] instead of raw `/Encrypt` markers.
     */
    suspend fun stagePdfFromUri(
        context: Context,
        uri: Uri,
        isBn: Boolean,
        fallbackDisplayName: String? = null,
        onCopyProgress: (copiedBytes: Long, totalBytes: Long) -> Unit = { _, _ -> },
    ): StagedUploadPdf = withContext(Dispatchers.IO) {
        val meta = queryUriMetadata(context, uri, fallbackDisplayName)
        val maxBytes = OpenShelfConfig.MAX_UPLOAD_PDF_BYTES

        if (meta.sizeBytes > maxBytes) {
            error(
                if (isBn) "ফাইলের সাইজ সর্বোচ্চ ৫০০ এমবি সীমা অতিক্রম করেছে"
                else "File exceeds the 500 MB upload limit",
            )
        }

        val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
        cleanupOldStagingFiles(stagingDir)

        if (meta.sizeBytes > 0L) {
            val usable = stagingDir.usableSpace
            if (usable in 1L until (meta.sizeBytes + STORAGE_BUFFER_BYTES)) {
                error(
                    if (isBn) "ফোনে পর্যাপ্ত খালি স্টোরেজ নেই। কিছু জায়গা খালি করে আবার চেষ্টা করুন।"
                    else "Not enough free storage on this device to prepare this book.",
                )
            }
        }

        val tempRaw = File(stagingDir, "staged_raw_${System.currentTimeMillis()}.tmp")
        var finalTarget: File? = null
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(131072)
        val tailRing = ByteArray(4096)
        var tailFilled = 0
        var copied = 0L
        val probeBuf = ByteArray(4096)
        var probeLen = 0
        var estPages = 0
        var lastNotify = 0L

        fun updateTailRing(data: ByteArray, offset: Int, len: Int) {
            if (len <= 0) return
            if (len >= 4096) {
                System.arraycopy(data, offset + len - 4096, tailRing, 0, 4096)
                tailFilled = 4096
            } else {
                val keep = tailFilled.coerceAtMost(4096 - len)
                if (keep > 0 && tailFilled > 0) {
                    System.arraycopy(tailRing, tailFilled - keep, tailRing, 0, keep)
                }
                System.arraycopy(data, offset, tailRing, keep, len)
                tailFilled = keep + len
            }
        }

        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempRaw).use { out ->
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n < 0) break
                        if (n == 0) continue

                        copied += n
                        if (copied > maxBytes) {
                            out.close()
                            tempRaw.delete()
                            error(
                                if (isBn) "ফাইলের সাইজ সর্বোচ্চ ৫০০ এমবি সীমা অতিক্রম করেছে"
                                else "File exceeds the 500 MB upload limit",
                            )
                        }

                        if (probeLen < 4096) {
                            val toCopy = n.coerceAtMost(4096 - probeLen)
                            if (toCopy > 0) {
                                System.arraycopy(buf, 0, probeBuf, probeLen, toCopy)
                                probeLen += toCopy
                            }
                        }

                        out.write(buf, 0, n)
                        md.update(buf, 0, n)
                        estPages += countPageMarkers(buf, n)
                        updateTailRing(buf, 0, n)

                        val now = System.currentTimeMillis()
                        if (now - lastNotify >= 75L) {
                            lastNotify = now
                            onCopyProgress(copied, meta.sizeBytes.coerceAtLeast(copied))
                        }
                    }
                }
            } ?: error(
                if (isBn) "ফাইলটি পড়া যাচ্ছে না। আগে Telegram বা ফাইল ম্যানেজারে পুরো ডাউনলোড হয়েছে কিনা দেখুন।"
                else "Cannot read this file. Make sure it finished downloading in Telegram or your file manager.",
            )

            if (copied < 16L) {
                tempRaw.delete()
                error(
                    if (isBn) "ফাইলটি খালি বা অসম্পূর্ণ। আগে পুরো ডাউনলোড করে আবার চেষ্টা করুন।"
                    else "File is empty or incomplete. Let it finish downloading first.",
                )
            }

            val extHint = BookFormatSupport.extractExtensionFromPathOrUrl(meta.displayName).ifBlank { null }
            val sniffedHead = BookFormatSupport.sniffFormatFromHead(probeBuf, probeLen, meta.displayName)
            val sniffedFile = if (sniffedHead == null || sniffedHead == "zip") {
                BookFormatSupport.sniffFormatFromFile(tempRaw, meta.displayName)
            } else {
                sniffedHead
            }
            val detectedFormat = (sniffedFile ?: extHint ?: "")
                .let { BookFormatSupport.normalizeFormatToken(it) }

            if (detectedFormat !in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
                tempRaw.delete()
                error(
                    if (isBn) {
                        "এই ফাইল ফরম্যাটটি সাপোর্টেড নয়। সাপোর্টেড ফরম্যাট: PDF, EPUB, DJVU, MOBI, AZW3, FB2, CBZ, CBR, XPS, OXPS, FDF, XFDF"
                    } else {
                        "Unsupported file format. Supported formats: PDF, EPUB, DJVU, MOBI, AZW3, FB2, CBZ, CBR, XPS, OXPS, FDF, XFDF"
                    },
                )
            }

            val ts = System.currentTimeMillis()
            val stagedFile = File(stagingDir, "staged_${ts}.$detectedFormat")
            finalTarget = stagedFile

            val sha256Hex: String
            val stagedBytes: Long
            var major = 0
            var minor = 0
            var headHex = bytesToHex(probeBuf, probeLen.coerceAtMost(16))

            if (detectedFormat == "pdf") {
                val magicIdx = indexOfBytes(probeBuf, probeLen, PDF_MAGIC)
                if (magicIdx < 0 || magicIdx + 8 > probeLen ||
                    probeBuf[magicIdx + 5] !in '0'.code.toByte()..'9'.code.toByte() ||
                    probeBuf[magicIdx + 6] != '.'.code.toByte() ||
                    probeBuf[magicIdx + 7] !in '0'.code.toByte()..'9'.code.toByte()
                ) {
                    tempRaw.delete()
                    error(
                        if (isBn) "এটি বৈধ PDF ফাইল নয় (%PDF- হেডার পাওয়া যায়নি)"
                        else "Selected file is not a valid PDF document (%PDF- header missing)",
                    )
                }
                major = (probeBuf[magicIdx + 5] - '0'.code.toByte()).toInt()
                minor = (probeBuf[magicIdx + 7] - '0'.code.toByte()).toInt()

                if (magicIdx > 0) {
                    headHex = bytesToHex(probeBuf, (probeLen - magicIdx).coerceAtMost(16), offset = magicIdx)
                    // Strip stray prefix bytes before %PDF-
                    val trimMd = MessageDigest.getInstance("SHA-256")
                    tempRaw.inputStream().use { input ->
                        var skipped = 0L
                        while (skipped < magicIdx.toLong()) {
                            val s = input.skip(magicIdx.toLong() - skipped)
                            if (s <= 0L) {
                                if (input.read() < 0) break
                                skipped++
                            } else {
                                skipped += s
                            }
                        }
                        FileOutputStream(stagedFile).use { fos ->
                            while (true) {
                                val r = input.read(buf)
                                if (r <= 0) break
                                fos.write(buf, 0, r)
                                trimMd.update(buf, 0, r)
                            }
                        }
                    }
                    tempRaw.delete()
                    sha256Hex = bytesToHex(trimMd.digest(), 32)
                    stagedBytes = stagedFile.length()
                } else {
                    if (!tempRaw.renameTo(stagedFile)) {
                        tempRaw.copyTo(stagedFile, overwrite = true)
                        tempRaw.delete()
                    }
                    sha256Hex = bytesToHex(md.digest(), 32)
                    stagedBytes = copied
                }

                if (BookFormatSupport.isPdfPasswordProtectedToOpen(stagedFile)) {
                    stagedFile.delete()
                    error(
                        if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF আপলোড করা যাবে না"
                        else "Password-protected PDFs cannot be uploaded",
                    )
                }
            } else {
                if (!tempRaw.renameTo(stagedFile)) {
                    tempRaw.copyTo(stagedFile, overwrite = true)
                    tempRaw.delete()
                }
                sha256Hex = bytesToHex(md.digest(), 32)
                stagedBytes = copied
                estPages = 0
            }

            onCopyProgress(copied, copied)

            val hasEof = if (detectedFormat == "pdf") indexOfBytes(tailRing, tailFilled, EOF_MARKER) >= 0 else true
            val probe = PdfProbeReport(
                isValidHeader = true,
                hasEofMarker = hasEof,
                isEncrypted = false,
                versionMajor = major,
                versionMinor = minor,
                estimatedPages = estPages,
                fileSizeBytes = stagedBytes,
                sha256Hex = sha256Hex,
                headHex = headHex,
            )

            finalizeStagedPdf(
                stagingDir = stagingDir,
                file = stagedFile,
                displayName = meta.displayName,
                probe = probe,
                ownedByStaging = true,
                detectedFormat = detectedFormat,
            )
        } catch (t: Throwable) {
            runCatching { tempRaw.delete() }
            runCatching { finalTarget?.delete() }
            throw t
        }
    }

    /**
     * Zero-copy staging for a book file that already exists on disk (e.g. opened in the local reader).
     */
    suspend fun stageExistingLocalPdf(
        context: Context,
        file: File,
        displayName: String,
        isBn: Boolean,
    ): StagedUploadPdf = withContext(Dispatchers.IO) {
        if (!file.exists() || !file.isFile || file.length() < 16L) {
            error(if (isBn) "ফাইলটি পাওয়া যায়নি বা খালি" else "Book file is missing or empty")
        }
        if (file.length() > OpenShelfConfig.MAX_UPLOAD_PDF_BYTES) {
            error(
                if (isBn) "ফাইলের সাইজ সর্বোচ্চ ৫০০ এমবি সীমা অতিক্রম করেছে"
                else "File exceeds the 500 MB upload limit",
            )
        }
        val effectiveName = displayName.ifBlank { file.name }
        val detectedFormat = BookFormatSupport.resolveBookFormat(fileName = effectiveName, file = file)
        val probe = if (detectedFormat == "pdf") {
            val pdfProbe = BoooqdNativeCore.probeAndHashPdfFile(file)
            if (!pdfProbe.isValidHeader) {
                error(
                    if (isBn) "এটি বৈধ PDF ফাইল নয় (%PDF- হেডার পাওয়া যায়নি)"
                    else "Selected file is not a valid PDF document (%PDF- header missing)",
                )
            }
            if (BookFormatSupport.isPdfPasswordProtectedToOpen(file)) {
                error(
                    if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF আপলোড করা যাবে না"
                    else "Password-protected PDFs cannot be uploaded",
                )
            }
            pdfProbe.copy(isEncrypted = false)
        } else {
            if (!BookFormatSupport.supportsUploadFile(file, effectiveName)) {
                error(
                    if (isBn) "এই ফাইল ফরম্যাটটি সাপোর্টেড নয়"
                    else "Unsupported book format",
                )
            }
            val head = BookFormatSupport.readFileHeadBytes(file, 4096)
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(65536)
            file.inputStream().use { input ->
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)
                }
            }
            PdfProbeReport(
                isValidHeader = true,
                hasEofMarker = true,
                isEncrypted = false,
                versionMajor = 0,
                versionMinor = 0,
                estimatedPages = 0,
                fileSizeBytes = file.length(),
                sha256Hex = bytesToHex(md.digest(), 32),
                headHex = bytesToHex(head, head.size.coerceAtMost(16)),
            )
        }

        val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
        finalizeStagedPdf(
            stagingDir = stagingDir,
            file = file,
            displayName = effectiveName,
            probe = probe,
            ownedByStaging = false,
            detectedFormat = detectedFormat,
        )
    }

    private fun finalizeStagedPdf(
        stagingDir: File,
        file: File,
        displayName: String,
        probe: PdfProbeReport,
        ownedByStaging: Boolean,
        detectedFormat: String = "pdf",
    ): StagedUploadPdf {
        val isPdf = detectedFormat == "pdf"
        val triage = if (!isPdf) {
            null
        } else if (probe.fileSizeBytes > 36L * 1024L * 1024L && !NativeRustPdfBridge.isRustLoaded) {
            val pages = probe.estimatedPages.coerceAtLeast(1)
            RustPdfTriageReport(
                fileName = displayName,
                fileSizeBytes = probe.fileSizeBytes,
                pdfVersion = "${probe.versionMajor}.${probe.versionMinor}",
                pageCount = pages,
                objectCount = pages * 6,
                vectorPages = pages,
                bwScanPages = 0,
                colorScanPages = 0,
                hybridPages = 0,
                totalImages = 0,
                jpegImages = 0,
                flateOrRawImages = 0,
                ccittOrJbig2Images = 0,
                duplicateStreamsFound = 0,
                metadataBloatBytes = 0L,
                isEncrypted = false,
                analysisTimeMs = 1L,
            )
        } else {
            runCatching { NativeRustPdfBridge.analyzePdf(file, displayName).getOrNull() }.getOrNull()
        }

        var coverFile: File? = null
        var coverBitmap: Bitmap? = null
        var exactPageCount = triage?.pageCount ?: probe.estimatedPages
        var ebookMeta = EbookAutoMetadata()

        if (isPdf) {
            runCatching {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (renderer.pageCount > 0) {
                            exactPageCount = renderer.pageCount
                            renderer.openPage(0).use { page ->
                                val w = 480
                                val h = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * w)
                                    .toInt().coerceIn(320, 800)
                                val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                                Canvas(bmp).drawColor(AndroidColor.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val outCover = File(stagingDir, "auto_cover_${System.currentTimeMillis()}.jpg")
                                FileOutputStream(outCover).use { fos ->
                                    bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                                }
                                coverFile = outCover
                                coverBitmap = bmp
                            }
                        }
                    }
                }
            }
        } else {
            val outCover = File(stagingDir, "auto_cover_${System.currentTimeMillis()}.jpg")
            val (meta, bmp) = EbookDocumentEngine.extractStagingMetadataAndCover(
                file = file,
                formatRaw = detectedFormat,
                coverTargetFile = outCover,
            )
            ebookMeta = meta
            if (bmp != null && outCover.exists() && outCover.length() > 0L) {
                coverFile = outCover
                coverBitmap = bmp
            } else {
                runCatching { outCover.delete() }
            }
            if (meta.estimatedPages > 0) {
                exactPageCount = meta.estimatedPages
            }
        }

        val refinedProbe = if (exactPageCount > 0 && exactPageCount != probe.estimatedPages) {
            probe.copy(estimatedPages = exactPageCount)
        } else {
            probe
        }
        val refinedTriage = triage?.let {
            if (exactPageCount > 0 && exactPageCount != it.pageCount) it.copy(pageCount = exactPageCount) else it
        }

        val baseGuess = extractTitleAndAuthor(file, displayName, isPdf = isPdf)
        val mergedTitle = ebookMeta.title?.takeIf { isUsefulMetadataText(it) } ?: baseGuess.title
        val mergedAuthor = ebookMeta.author?.takeIf { isUsefulAuthorText(it) } ?: baseGuess.author
        val mergedLang = ebookMeta.language?.takeIf { it in setOf("bn", "en", "ar", "hi") }
            ?: detectLanguageCode("$mergedTitle $mergedAuthor $displayName")

        return StagedUploadPdf(
            file = file,
            displayName = displayName,
            probe = refinedProbe,
            rustTriage = refinedTriage,
            autoCoverFile = coverFile,
            autoCoverBitmap = coverBitmap,
            autoFill = PdfAutoFillGuess(
                title = mergedTitle.take(240),
                author = mergedAuthor.take(160),
                language = mergedLang,
            ),
            ownedByStaging = ownedByStaging,
            detectedFormat = detectedFormat,
        )
    }

    /**
     * Extracts clean Title & optional Author from embedded PDF `/Info` metadata (head/tail O(1) scan)
     * and falls back to smart filename parsing (`Title - Author.pdf`, `Title by Author.epub`, `Title (Author).mobi`).
     */
    fun extractTitleAndAuthor(
        pdfFile: File,
        displayName: String,
        isPdf: Boolean = true,
    ): PdfAutoFillGuess {
        val (metaTitle, metaAuthor) = if (isPdf) readPdfInfoTitleAuthor(pdfFile) else (null to null)
        val (fileTitle, fileAuthor) = parseFilenameTitleAuthor(displayName)

        val chosenTitle = metaTitle
            ?.takeIf { isUsefulMetadataText(it) }
            ?: fileTitle
            ?: BOOK_EXT_REGEX.replace(displayName, "").replace('_', ' ').trim()

        val chosenAuthor = metaAuthor
            ?.takeIf { isUsefulAuthorText(it) }
            ?: fileAuthor.orEmpty()

        val lang = detectLanguageCode("$chosenTitle $chosenAuthor $displayName")
        return PdfAutoFillGuess(
            title = chosenTitle.take(240),
            author = chosenAuthor.take(160),
            language = lang,
        )
    }

    private fun readPdfInfoTitleAuthor(pdfFile: File): Pair<String?, String?> {
        if (!pdfFile.exists() || pdfFile.length() < 32L) return null to null
        return runCatching {
            val size = pdfFile.length()
            val window = 48 * 1024
            val chunks = mutableListOf<String>()
            RandomAccessFile(pdfFile, "r").use { raf ->
                val headLen = size.coerceAtMost(window.toLong()).toInt()
                val head = ByteArray(headLen)
                raf.readFully(head)
                chunks.add(String(head, Charsets.ISO_8859_1))

                if (size > headLen) {
                    val tailLen = (size - headLen).coerceAtMost(window.toLong()).toInt()
                    raf.seek(size - tailLen)
                    val tail = ByteArray(tailLen)
                    raf.readFully(tail)
                    chunks.add(String(tail, Charsets.ISO_8859_1))
                }
            }
            var foundTitle: String? = null
            var foundAuthor: String? = null
            for (chunk in chunks) {
                if (foundTitle == null) foundTitle = extractPdfDictString(chunk, "/Title")
                if (foundAuthor == null) foundAuthor = extractPdfDictString(chunk, "/Author")
                if (foundTitle != null && foundAuthor != null) break
            }
            foundTitle to foundAuthor
        }.getOrDefault(null to null)
    }

    private fun extractPdfDictString(text: String, key: String): String? {
        var searchFrom = 0
        while (searchFrom < text.length) {
            val idx = text.indexOf(key, searchFrom)
            if (idx < 0) return null
            var i = idx + key.length
            // Ensure key boundary
            if (i < text.length && text[i].isLetterOrDigit()) {
                searchFrom = i
                continue
            }
            while (i < text.length && text[i].isWhitespace()) i++
            if (i >= text.length) return null
            when (text[i]) {
                '(' -> {
                    val raw = readBalancedLiteral(text, i)
                    val decoded = decodePdfLiteralString(raw)?.trim()
                    if (!decoded.isNullOrBlank()) return decoded
                }
                '<' -> {
                    if (i + 1 < text.length && text[i + 1] != '<') {
                        val end = text.indexOf('>', i + 1)
                        if (end > i + 1) {
                            val decoded = decodePdfHexString(text.substring(i + 1, end))?.trim()
                            if (!decoded.isNullOrBlank()) return decoded
                        }
                    }
                }
            }
            searchFrom = i + 1
        }
        return null
    }

    private fun readBalancedLiteral(text: String, openParenIdx: Int): String {
        val sb = StringBuilder()
        var depth = 0
        var i = openParenIdx
        val maxEnd = minOf(text.length, openParenIdx + 1024)
        while (i < maxEnd) {
            val c = text[i]
            if (c == '\\' && i + 1 < maxEnd) {
                sb.append(c).append(text[i + 1])
                i += 2
                continue
            }
            if (c == '(') {
                if (depth > 0) sb.append(c)
                depth++
            } else if (c == ')') {
                depth--
                if (depth <= 0) break
                sb.append(c)
            } else {
                sb.append(c)
            }
            i++
        }
        return sb.toString()
    }

    private fun decodePdfLiteralString(raw: String): String? {
        if (raw.isEmpty()) return null
        val bytes = ByteArray(raw.length)
        var outLen = 0
        var i = 0
        while (i < raw.length) {
            val c = raw[i]
            if (c == '\\' && i + 1 < raw.length) {
                when (val next = raw[i + 1]) {
                    'n' -> { bytes[outLen++] = '\n'.code.toByte(); i += 2 }
                    'r' -> { bytes[outLen++] = '\r'.code.toByte(); i += 2 }
                    't' -> { bytes[outLen++] = '\t'.code.toByte(); i += 2 }
                    '(', ')', '\\' -> { bytes[outLen++] = next.code.toByte(); i += 2 }
                    in '0'..'7' -> {
                        var oct = 0
                        var count = 0
                        var k = i + 1
                        while (k < raw.length && count < 3 && raw[k] in '0'..'7') {
                            oct = (oct shl 3) or (raw[k] - '0')
                            k++
                            count++
                        }
                        bytes[outLen++] = (oct and 0xFF).toByte()
                        i = k
                    }
                    else -> { bytes[outLen++] = next.code.toByte(); i += 2 }
                }
            } else {
                bytes[outLen++] = (c.code and 0xFF).toByte()
                i++
            }
        }
        return decodePdfBytes(bytes, outLen)
    }

    private fun decodePdfHexString(hexRaw: String): String? {
        val hex = hexRaw.filter { !it.isWhitespace() }
        if (hex.length < 2) return null
        val padded = if (hex.length % 2 == 1) "${hex}0" else hex
        val bytes = ByteArray(padded.length / 2)
        for (i in bytes.indices) {
            val hi = Character.digit(padded[i * 2], 16)
            val lo = Character.digit(padded[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            bytes[i] = ((hi shl 4) or lo).toByte()
        }
        return decodePdfBytes(bytes, bytes.size)
    }

    private fun decodePdfBytes(bytes: ByteArray, len: Int): String? {
        if (len <= 0) return null
        val str = if (len >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            String(bytes, 2, len - 2, Charsets.UTF_16BE)
        } else if (len >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            String(bytes, 3, len - 3, Charsets.UTF_8)
        } else {
            String(bytes, 0, len, Charsets.UTF_8)
        }
        val cleaned = str.replace(CTRL_CHARS_REGEX, " ").replace(WHITESPACE_REGEX, " ").trim()
        return cleaned.takeIf { it.isNotBlank() && !it.contains('\uFFFD') }
    }

    private fun parseFilenameTitleAuthor(displayName: String): Pair<String?, String?> {
        var base = displayName.trim()
        base = base.replace(BOOK_EXT_REGEX, "")
        base = base.replace(DUP_PAREN_NUM_REGEX, "")
        base = base.replace(TAG_BRACKET_REGEX, "")
        base = base.replace('_', ' ').replace(WHITESPACE_REGEX, " ").trim()
        if (base.isBlank()) return null to null

        // Pattern 1: "Title by Author"
        val byMatch = BY_AUTHOR_REGEX.find(base)
        if (byMatch != null) {
            val t = byMatch.groupValues[1].trim(' ', '-', '–', '—')
            val a = byMatch.groupValues[2].trim(' ', '-', '–', '—')
            if (t.length >= 2 && isUsefulAuthorText(a)) return t to a
        }

        // Pattern 2: "Title - Author" or "Title — Author"
        val dashParts = base.split(DASH_SPLIT_REGEX).map { it.trim() }.filter { it.isNotBlank() }
        if (dashParts.size == 2) {
            val left = dashParts[0]
            val right = dashParts[1]
            if (left.length >= 2 && right.length in 2..60 && isUsefulAuthorText(right) && !right.all(Char::isDigit)) {
                return left to right
            }
        }

        // Pattern 3: "Title (Author)" when parenthesis looks like a person's name (not a year/edition)
        val parenMatch = PAREN_AUTHOR_REGEX.find(base)
        if (parenMatch != null) {
            val t = parenMatch.groupValues[1].trim()
            val inside = parenMatch.groupValues[2].trim()
            val looksLikeEdition = EDITION_HINT_REGEX.containsMatchIn(inside)
            if (!looksLikeEdition && isUsefulAuthorText(inside) && inside.any { it.isLetter() }) {
                return t to inside
            }
        }

        return base to null
    }

    private fun isUsefulMetadataText(raw: String): Boolean {
        val t = raw.trim()
        if (t.length < 2 || t.length > 220) return false
        val low = t.lowercase(Locale.US)
        val junkPrefixes = listOf(
            "microsoft word", "untitled", "document", "camscanner", "scan", "img_", "dsc_",
            "adobe", "powerpoint", "excel", "slide", "print", "file://", "http://", "https://",
        )
        if (junkPrefixes.any { low.startsWith(it) }) return false
        if (low.endsWith(".doc") || low.endsWith(".docx") || low.endsWith(".pdf") || low.endsWith(".ppt")) return false
        return true
    }

    private fun isUsefulAuthorText(raw: String): Boolean {
        val a = raw.trim()
        if (a.length < 2 || a.length > 90) return false
        val low = a.lowercase(Locale.US)
        val junk = setOf(
            "unknown", "admin", "administrator", "user", "owner", "pc", "windows", "hp", "dell",
            "lenovo", "acer", "asus", "samsung", "xiaomi", "redmi", "camscanner", "wps", "adobe",
            "microsoft", "pdf", "telegram", "bot", "scanner", "default",
        )
        if (low in junk) return false
        if (low.startsWith("user") && low.drop(4).all(Char::isDigit)) return false
        if (a.all { it.isDigit() || it == '-' || it == '_' || it == '.' }) return false
        return true
    }

    fun detectLanguageCode(text: String): String {
        val hasBangla = text.any { it in '\u0980'..'\u09FF' }
        if (hasBangla) return "bn"
        val hasArabic = text.any { it in '\u0600'..'\u06FF' }
        if (hasArabic) return "ar"
        val hasDevanagari = text.any { it in '\u0900'..'\u097F' }
        if (hasDevanagari) return "hi"
        return "en"
    }

    private fun cleanupOldStagingFiles(stagingDir: File) {
        val cutoff = System.currentTimeMillis() - 6L * 60L * 60L * 1000L
        stagingDir.listFiles()?.forEach { old ->
            val isTemp = old.name.startsWith("staged_") || old.name.startsWith("opt_") || old.name.startsWith("auto_cover_")
            if (isTemp && old.lastModified() < cutoff) {
                runCatching { old.delete() }
            }
        }
    }

    private fun bytesToHex(bytes: ByteArray, len: Int, offset: Int = 0): String {
        val safeOffset = offset.coerceIn(0, bytes.size)
        val clamped = len.coerceAtMost(bytes.size - safeOffset).coerceAtLeast(0)
        val out = CharArray(clamped * 2)
        for (i in 0 until clamped) {
            val v = bytes[safeOffset + i].toInt() and 0xFF
            out[i * 2] = HEX_CHARS[v ushr 4]
            out[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(out)
    }

    private fun indexOfBytes(haystack: ByteArray, length: Int, needle: ByteArray, offset: Int = 0): Int {
        if (needle.isEmpty() || offset < 0 || length <= 0 || needle.size > length) return -1
        val end = minOf(haystack.size, offset + length)
        if (end - offset < needle.size) return -1
        val first = needle[0]
        val nLen = needle.size
        val last = needle[nLen - 1]
        val limit = end - nLen
        outer@ for (i in offset..limit) {
            if (haystack[i] != first || haystack[i + nLen - 1] != last) continue
            for (j in 1 until nLen - 1) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i - offset
        }
        return -1
    }

    private fun countPageMarkers(chunk: ByteArray, length: Int, offset: Int = 0): Int {
        val nLen = PAGE_MARKER.size
        if (offset < 0 || length <= nLen) return 0
        val end = minOf(chunk.size, offset + length)
        var count = 0
        var i = offset
        val limit = end - nLen
        while (i < limit) {
            if (chunk[i] == '/'.code.toByte()) {
                var match = true
                for (j in 1 until nLen) {
                    if (chunk[i + j] != PAGE_MARKER[j]) {
                        match = false
                        break
                    }
                }
                if (match) {
                    val next = chunk[i + nLen]
                    if (next != 's'.code.toByte() && next != 'S'.code.toByte()) {
                        count++
                    }
                    i += nLen
                    continue
                }
            }
            i++
        }
        return count
    }
}

/**
 * Shared helpers for user-defined niches/categories and `#hashtags` that strictly satisfy
 * Postgres constraints (`tags.slug ~ '^[a-z0-9\-]{1,50}$'`) and work cleanly with or without
 * extra backend endpoints.
 */
object HashtagUtils {

    private val HASHTAG_TOKEN_REGEX = Regex("""#([\p{L}\p{M}\p{N}_\-]{1,48})""")
    private val NON_ASCII_SLUG_REGEX = Regex("""[^a-z0-9]+""")
    private val WHITESPACE_REGEX = Regex("""\s+""")
    private val INVALID_TAG_CHARS_REGEX = Regex("""[^\p{L}\p{M}\p{N}_\-]""")
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun normalizeTagName(raw: String): String {
        return raw.trim()
            .removePrefix("#")
            .replace(WHITESPACE_REGEX, "_")
            .replace(INVALID_TAG_CHARS_REGEX, "")
            .trim('_', '-')
            .take(48)
    }

    fun normalizeNicheName(raw: String): String {
        return raw.trim()
            .replace(WHITESPACE_REGEX, " ")
            .take(80)
    }

    /**
     * Produces a deterministic ASCII slug matching `^[a-z0-9\-]{1,50}$` for `public.tags.slug`
     * and `public.categories.slug` (handles Bengali/Unicode safely via short SHA-256 hash suffix).
     */
    fun toSafeAsciiSlug(name: String, prefix: String = "tag"): String {
        val clean = name.trim().lowercase(Locale.US)
        val asciiPart = NON_ASCII_SLUG_REGEX.replace(clean, "-").trim('-')
        val isPureAscii = clean.all { it.code < 128 }
        if (isPureAscii && asciiPart.isNotEmpty()) {
            return asciiPart.take(50).trimEnd('-').ifEmpty { "$prefix-item" }
        }
        val hash = sha256Short(name.trim().lowercase(Locale.ROOT), 10)
        val safePrefix = if (asciiPart.isNotEmpty()) asciiPart.take(28).trimEnd('-') else prefix
        return "$safePrefix-$hash".take(50).trimEnd('-')
    }

    fun composeDescriptionWithHashtags(rawDescription: String, hashtags: List<String>): String {
        val cleanDesc = rawDescription.trim()
        val normalized = hashtags.map(::normalizeTagName).filter { it.isNotEmpty() }.distinctBy { it.lowercase(Locale.ROOT) }
        if (normalized.isEmpty()) return cleanDesc

        val existingLower = extractHashtags(cleanDesc).map { it.lowercase(Locale.ROOT) }.toSet()
        val missing = normalized.filterNot { it.lowercase(Locale.ROOT) in existingLower }
        if (missing.isEmpty()) return cleanDesc

        val tagLine = missing.joinToString(" ") { "#$it" }
        return if (cleanDesc.isEmpty()) tagLine else "$cleanDesc\n\n$tagLine"
    }

    fun extractHashtags(description: String?): List<String> {
        if (description.isNullOrBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        for (m in HASHTAG_TOKEN_REGEX.findAll(description)) {
            val clean = normalizeTagName(m.groupValues[1])
            if (clean.isNotEmpty()) seen.add(clean)
        }
        return seen.toList()
    }

    /**
     * Strips a trailing pure-hashtag line from description for cleaner prose display when
     * hashtags are already rendered as chips.
     */
    fun stripTrailingHashtagBlock(description: String?): String {
        if (description.isNullOrBlank()) return ""
        val lines = description.trimEnd().lines().toMutableList()
        while (lines.isNotEmpty()) {
            val last = lines.last().trim()
            if (last.isEmpty()) {
                lines.removeAt(lines.lastIndex)
                continue
            }
            val tokens = last.split(WHITESPACE_REGEX).filter { it.isNotBlank() }
            if (tokens.isNotEmpty() && tokens.all { HASHTAG_TOKEN_REGEX.matches(it) }) {
                lines.removeAt(lines.lastIndex)
            } else {
                break
            }
        }
        return lines.joinToString("\n").trim()
    }

    private fun sha256Short(input: String, hexChars: Int): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val clamped = hexChars.coerceAtMost(bytes.size * 2).coerceAtLeast(0)
        val out = CharArray(clamped)
        var pos = 0
        for (b in bytes) {
            val v = b.toInt() and 0xFF
            if (pos < clamped) out[pos++] = HEX_CHARS[v ushr 4]
            if (pos < clamped) out[pos++] = HEX_CHARS[v and 0x0F]
            if (pos >= clamped) break
        }
        return String(out)
    }
}
