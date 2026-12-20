package com.example.openshelf.core

import android.os.Build
import com.example.openshelf.model.PdfOutlineEntry
import com.example.openshelf.model.PdfSearchHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.util.zip.Inflater
import kotlin.coroutines.coroutineContext

/**
 * Pure Kotlin PDF structural inspector that extracts clickable Table-of-Contents outlines (`/Outlines`)
 * and performs in-document text search on all Android API levels (API 24–36), upgrading seamlessly to
 * `PdfRenderer.Page.searchText` on Android 15 (API 35+).
 */
object PdfDocumentInspector {

    private val CONTENTS_SINGLE_REGEX = Regex("""/Contents\s+(\d+)\s+\d+\s+R""")
    private val CONTENTS_ARRAY_REGEX = Regex("""/Contents\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL))
    private val REF_REGEX = Regex("""(\d+)\s+\d+\s+R""")
    private val OUTLINES_REF_REGEX = Regex("""/Outlines\s+(\d+)\s+\d+\s+R""")
    private val DEST_REF_REGEX = Regex("""/Dest\s*\[\s*(\d+)\s+\d+\s+R""")
    private val ACTION_DEST_REF_REGEX = Regex("""/A\s*<<[^>]*/D\s*\[\s*(\d+)\s+\d+\s+R""")
    private val FIRST_REF_REGEX = Regex("""/First\s+(\d+)\s+\d+\s+R""")
    private val NEXT_REF_REGEX = Regex("""/Next\s+(\d+)\s+\d+\s+R""")
    private val TYPE_PAGE_REGEX = Regex("""/Type\s*/Page(?![sA-Za-z0-9])""")
    private val TYPE_CATALOG_REGEX = Regex("""/Type\s*/Catalog(?![A-Za-z0-9])""")
    private val TITLE_CONTROL_REGEX = Regex("""[\r\n\t]+""")

    private const val MAX_HEADER_BYTES = 16 * 1024
    private const val MAX_SEARCH_STREAM_BYTES = 1024 * 1024
    private const val MAX_SEARCH_TOTAL_TEXT_CHARS = 3_000_000
    private const val MAX_OUTLINE_OBJECTS = 4096

    /**
     * Searches for [query] across document pages. On API 35+ uses native `PdfRenderer.Page.searchText`,
     * and on API 24–34 scans PDF content streams & decompressed FlateDecode operators (`Tj` / `TJ`).
     */
    suspend fun searchDocument(
        pdfFile: File?,
        cacheEngine: PdfPageCacheEngine?,
        query: String,
        pageCount: Int,
        maxHits: Int = 80,
    ): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty() || pageCount <= 0) return@withContext emptyList()

        // 1. Android 15+ (API 35+) native PdfRenderer text search (works even while streaming!)
        if (Build.VERSION.SDK_INT >= 35 && cacheEngine != null) {
            val hits = ArrayList<PdfSearchHit>()
            var nativeWorked = false
            for (p in 0 until pageCount) {
                if (!coroutineContext.isActive) break
                val count = cacheEngine.searchPageTextNativeApi35(p, cleanQuery)
                if (count >= 0) nativeWorked = true
                if (count > 0) {
                    hits.add(
                        PdfSearchHit(
                            pageIndex = p,
                            matchCount = count,
                            snippet = cleanQuery,
                        )
                    )
                    if (hits.size >= maxHits) break
                }
            }
            if (nativeWorked) return@withContext hits
        }

        // 2. Fallback streaming scanner for API 24..34 when a local file is available
        if (pdfFile == null) return@withContext emptyList()
        searchPdfStreams(pdfFile, cleanQuery, pageCount, maxHits)
    }

    internal fun searchPdfStreams(
        pdfFile: File,
        query: String,
        pageCount: Int,
        maxHits: Int = 80,
    ): List<PdfSearchHit> {
        if (!pdfFile.exists() || pdfFile.length() > 500L * 1024L * 1024L) return emptyList()
        val cleanQ = query.trim()
        if (cleanQ.isEmpty() || pageCount <= 0) return emptyList()

        val pageObjNums = mutableListOf<Int>()
        val objStreams = HashMap<Int, String>()
        val pageStreamMap = LinkedHashMap<Int, List<Int>>() // 0-based page index -> stream obj nums
        var totalStoredChars = 0

        streamPdfObjects(
            pdfFile = pdfFile,
            shouldCaptureStream = { header ->
                !header.contains("/Subtype /Image") &&
                    !header.contains("/Subtype/Image") &&
                    !header.contains("/Type /Font") &&
                    !header.contains("/Type/Font") &&
                    !header.contains("/DCTDecode") &&
                    !header.contains("/JPXDecode") &&
                    !header.contains("/JBIG2Decode") &&
                    !header.contains("/CCITTFaxDecode") &&
                    !header.contains("/ObjStm") &&
                    !header.contains("/XRef")
            },
            maxStreamBytes = MAX_SEARCH_STREAM_BYTES,
        ) { objNum, header, streamBytes ->
            if (TYPE_PAGE_REGEX.containsMatchIn(header)) {
                val pageIdx = pageObjNums.size
                pageObjNums.add(objNum)
                val streamIds = mutableListOf<Int>()
                val arrMatch = CONTENTS_ARRAY_REGEX.find(header)
                if (arrMatch != null) {
                    for (r in REF_REGEX.findAll(arrMatch.groupValues[1])) {
                        r.groupValues[1].toIntOrNull()?.let { streamIds.add(it) }
                    }
                } else {
                    CONTENTS_SINGLE_REGEX.find(header)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                        streamIds.add(it)
                    }
                }
                if (streamIds.isNotEmpty()) {
                    pageStreamMap[pageIdx] = streamIds
                }
            }

            if (streamBytes != null && streamBytes.isNotEmpty() && totalStoredChars < MAX_SEARCH_TOTAL_TEXT_CHARS) {
                val decoded = if (header.contains("/FlateDecode")) {
                    inflateFlate(streamBytes)
                } else {
                    String(streamBytes, Charsets.UTF_8)
                }
                if (decoded.isNotEmpty()) {
                    val extracted = extractPdfTextOperators(decoded)
                    if (extracted.isNotEmpty()) {
                        objStreams[objNum] = extracted
                        totalStoredChars += extracted.length
                    }
                }
            }
            true
        }

        val hits = ArrayList<PdfSearchHit>()
        if (pageStreamMap.isNotEmpty()) {
            for ((idx, streamIds) in pageStreamMap) {
                if (idx >= pageCount) break
                val text = if (streamIds.size == 1) {
                    objStreams[streamIds[0]].orEmpty()
                } else {
                    streamIds.mapNotNull { objStreams[it] }.joinToString(" ")
                }
                if (text.isEmpty()) continue
                val hitCount = countOccurrencesIgnoreCase(text, cleanQ)
                if (hitCount > 0) {
                    hits.add(
                        PdfSearchHit(
                            pageIndex = idx,
                            matchCount = hitCount,
                            snippet = buildSnippet(text, cleanQ),
                        )
                    )
                    if (hits.size >= maxHits) break
                }
            }
        } else if (objStreams.isNotEmpty()) {
            // Fallback approximate mapping when pages use /Contents compressed object streams
            val combined = objStreams.values.joinToString("\n")
            val hitCount = countOccurrencesIgnoreCase(combined, cleanQ)
            if (hitCount > 0) {
                hits.add(PdfSearchHit(pageIndex = 0, matchCount = hitCount, snippet = buildSnippet(combined, cleanQ)))
            }
        }
        return hits
    }

    /**
     * Extracts `/Outlines` / Bookmark tree entries (`Title` + target page index) from a local PDF file
     * using zero-copy streaming so large PDFs (up to 500 MB) never spike heap memory.
     */
    suspend fun extractOutlines(pdfFile: File, pageCount: Int): List<PdfOutlineEntry> = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || pageCount <= 0 || pdfFile.length() > 500L * 1024L * 1024L) {
            return@withContext emptyList()
        }

        val pageObjIds = LinkedHashMap<Int, Int>() // objId -> 0-based pageIndex
        val objMap = HashMap<Int, String>()
        var outlineRootId: Int? = null

        streamPdfObjects(
            pdfFile = pdfFile,
            shouldCaptureStream = { false }, // Never buffer image/content stream payloads for outline inspection
            maxStreamBytes = 0,
            checkActive = { coroutineContext.ensureActive() },
        ) { id, header, _ ->
            if (TYPE_PAGE_REGEX.containsMatchIn(header)) {
                pageObjIds.putIfAbsent(id, pageObjIds.size)
            }
            if (outlineRootId == null && (TYPE_CATALOG_REGEX.containsMatchIn(header) || header.contains("/Outlines"))) {
                OUTLINES_REF_REGEX.find(header)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                    outlineRootId = it
                }
            }
            val isOutlineRelevant = header.contains("/Title") ||
                header.contains("/Outlines") ||
                header.contains("/First") ||
                header.contains("/Next") ||
                header.contains("/Dest")
            if (isOutlineRelevant && objMap.size < MAX_OUTLINE_OBJECTS) {
                objMap[id] = header
            }
            true
        }

        val rootId = outlineRootId ?: return@withContext emptyList()
        val result = ArrayList<PdfOutlineEntry>()
        val visited = HashSet<Int>()

        fun walkOutline(nodeId: Int, level: Int) {
            if (level > 20 || result.size >= 160 || !visited.add(nodeId)) return
            val body = objMap[nodeId] ?: return

            val title = extractPdfTitle(body)
            val destPageId = DEST_REF_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: ACTION_DEST_REF_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val pageIndex = destPageId?.let { pageObjIds[it] }?.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

            if (!title.isNullOrBlank() && pageIndex != null) {
                result.add(PdfOutlineEntry(title = title.trim(), pageIndex = pageIndex, level = level))
            }

            val firstId = FIRST_REF_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (firstId != null) {
                walkOutline(firstId, level + 1)
            }
            val nextId = NEXT_REF_REGEX.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (nextId != null) {
                walkOutline(nextId, level)
            }
        }

        val rootBody = objMap[rootId] ?: return@withContext emptyList()
        val firstChild = FIRST_REF_REGEX.find(rootBody)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (firstChild != null) {
            walkOutline(firstChild, 0)
        }
        result
    }

    private enum class ScanState { OUTSIDE, IN_HEADER, IN_STREAM }

    private class RawByteBuffer(initialCapacity: Int = 512) {
        var data = ByteArray(initialCapacity)
            private set
        var size = 0
            private set

        fun writeByte(b: Int) {
            if (size == data.size) {
                data = data.copyOf(data.size * 2)
            }
            data[size++] = b.toByte()
        }

        fun writeBytes(src: ByteArray, off: Int, len: Int) {
            if (len <= 0) return
            if (size + len > data.size) {
                data = data.copyOf(maxOf(data.size * 2, size + len))
            }
            System.arraycopy(src, off, data, size, len)
            size += len
        }

        fun reset() {
            size = 0
        }

        fun toLatin1String(trimTailBytes: Int = 0): String {
            val len = (size - trimTailBytes).coerceAtLeast(0)
            return String(data, 0, len, Charsets.ISO_8859_1)
        }

        fun trimmedCopy(trimTailBytes: Int): ByteArray {
            val len = (size - trimTailBytes).coerceAtLeast(0)
            return data.copyOf(len)
        }

        fun toUtf8String(): String = String(data, 0, size, Charsets.UTF_8)
    }

    /**
     * Single-pass buffered streaming parser for PDF indirect objects (`<id> <gen> obj ... endobj`).
     * Skips binary `stream ... endstream` payloads without heap allocation when [shouldCaptureStream] is false.
     */
    private fun streamPdfObjects(
        pdfFile: File,
        shouldCaptureStream: (header: String) -> Boolean,
        maxStreamBytes: Int,
        checkActive: (() -> Unit)? = null,
        onObject: (objId: Int, header: String, streamBytes: ByteArray?) -> Boolean,
    ) {
        runCatching {
            BufferedInputStream(pdfFile.inputStream(), 65536).use { input ->
                var state = ScanState.OUTSIDE
                var currentObjId = -1
                val headerBuf = RawByteBuffer(512)
                var streamBuf: RawByteBuffer? = null
                var currentHeader = ""

                // Token tracking for OUTSIDE state (<id> <gen> obj)
                val tokBuf = StringBuilder(32)
                var tok2: String? = null
                var tok1: String? = null

                // Keyword detection inside IN_HEADER (ignoring literal (...) strings)
                var parenDepth = 0
                var escapeNext = false
                val headerWord = StringBuilder(16)
                var pendingStreamCr = false

                // Keyword detection inside IN_STREAM (`endstream` / `endobj`)
                val streamTail = ByteArray(10)
                var streamTailLen = 0
                var seenEndStream = false

                var bytesReadCount = 0L
                val ioChunk = ByteArray(16384)

                fun isDelimiter(b: Int): Boolean {
                    return b <= 32 || b == '('.code || b == ')'.code || b == '<'.code || b == '>'.code ||
                        b == '['.code || b == ']'.code || b == '{'.code || b == '}'.code ||
                        b == '/'.code || b == '%'.code
                }

                fun resetOutside() {
                    state = ScanState.OUTSIDE
                    currentObjId = -1
                    headerBuf.reset()
                    streamBuf = null
                    currentHeader = ""
                    tokBuf.setLength(0)
                    tok2 = null
                    tok1 = null
                    parenDepth = 0
                    escapeNext = false
                    headerWord.setLength(0)
                    pendingStreamCr = false
                    streamTailLen = 0
                    seenEndStream = false
                }

                fun pushStreamTail(b: Byte) {
                    if (streamTailLen < streamTail.size) {
                        streamTail[streamTailLen++] = b
                    } else {
                        System.arraycopy(streamTail, 1, streamTail, 0, streamTail.size - 1)
                        streamTail[streamTail.size - 1] = b
                    }
                }

                fun tailMatches(ascii: String): Boolean {
                    val len = ascii.length
                    if (streamTailLen < len) return false
                    val offset = streamTailLen - len
                    for (i in 0 until len) {
                        if (streamTail[offset + i] != ascii[i].code.toByte()) return false
                    }
                    return true
                }

                fun finishObject(capturedBytes: ByteArray?) {
                    val hdr = if (currentHeader.isNotEmpty()) currentHeader else headerBuf.toLatin1String()
                    val keepGoing = onObject(currentObjId, hdr, capturedBytes)
                    resetOutside()
                    if (!keepGoing) throw StopScanException()
                }

                while (true) {
                    checkActive?.invoke()
                    val n = input.read(ioChunk)
                    if (n <= 0) break

                    for (idx in 0 until n) {
                        val rawByte = ioChunk[idx]
                        val b = rawByte.toInt() and 0xFF
                        bytesReadCount++
                        if ((bytesReadCount and 0xFFFFL) == 0L) {
                            checkActive?.invoke()
                        }

                        when (state) {
                            ScanState.OUTSIDE -> {
                                if (isDelimiter(b)) {
                                    if (tokBuf.isNotEmpty()) {
                                        val word = tokBuf.toString()
                                        tokBuf.setLength(0)
                                        if (word == "obj" && (b <= 32 || b == '<'.code || b == '['.code || b == '/'.code || b == '('.code || b == '%'.code)) {
                                            val id = tok2?.toIntOrNull()
                                            val gen = tok1?.toIntOrNull()
                                            if (id != null && gen != null && id > 0) {
                                                currentObjId = id
                                                headerBuf.reset()
                                                if (b == '<'.code || b == '['.code || b == '/'.code || b == '('.code) {
                                                    headerBuf.writeByte(b)
                                                    if (b == '('.code) parenDepth = 1
                                                }
                                                state = ScanState.IN_HEADER
                                                tok2 = null
                                                tok1 = null
                                                continue
                                            }
                                        }
                                        tok2 = tok1
                                        tok1 = word
                                    }
                                } else if (tokBuf.length < 24) {
                                    tokBuf.append(b.toChar())
                                } else {
                                    tokBuf.setLength(0)
                                    tok2 = null
                                    tok1 = null
                                }
                            }

                            ScanState.IN_HEADER -> {
                                if (pendingStreamCr) {
                                    pendingStreamCr = false
                                    // Per PDF spec, `stream` + CRLF or LF; ignore optional LF right after CR
                                    if (b == '\n'.code) {
                                        continue
                                    }
                                }

                                if (headerBuf.size < MAX_HEADER_BYTES) {
                                    headerBuf.writeByte(b)
                                }

                                if (parenDepth > 0) {
                                    if (escapeNext) {
                                        escapeNext = false
                                    } else if (b == '\\'.code) {
                                        escapeNext = true
                                    } else if (b == '('.code) {
                                        parenDepth++
                                    } else if (b == ')'.code) {
                                        parenDepth--
                                    }
                                    headerWord.setLength(0)
                                    continue
                                }

                                if (b == '('.code) {
                                    parenDepth = 1
                                    headerWord.setLength(0)
                                    continue
                                }

                                if (isDelimiter(b)) {
                                    if (headerWord.isNotEmpty()) {
                                        val w = headerWord.toString()
                                        headerWord.setLength(0)
                                        if (w == "endobj" && (b <= 32 || b == '%'.code)) {
                                            currentHeader = headerBuf.toLatin1String(trimTailBytes = 7)
                                            finishObject(null)
                                            continue
                                        }
                                        if (w == "stream" && (b == '\r'.code || b == '\n'.code)) {
                                            currentHeader = headerBuf.toLatin1String(trimTailBytes = 7)
                                            val capture = maxStreamBytes > 0 && shouldCaptureStream(currentHeader)
                                            streamBuf = if (capture) RawByteBuffer(1024) else null
                                            streamTailLen = 0
                                            seenEndStream = false
                                            state = ScanState.IN_STREAM
                                            if (b == '\r'.code) pendingStreamCr = true
                                            continue
                                        }
                                    }
                                } else if (headerWord.length < 16) {
                                    headerWord.append(b.toChar())
                                } else {
                                    headerWord.setLength(0)
                                }
                            }

                            ScanState.IN_STREAM -> {
                                if (pendingStreamCr) {
                                    pendingStreamCr = false
                                    if (b == '\n'.code) {
                                        continue
                                    }
                                }
                                if (!seenEndStream) {
                                    streamBuf?.let { sb ->
                                        if (sb.size < maxStreamBytes) {
                                            sb.writeByte(b)
                                        }
                                    }
                                    pushStreamTail(rawByte)
                                    if (tailMatches("endstream")) {
                                        seenEndStream = true
                                        streamTailLen = 0
                                    } else if (tailMatches("endobj")) {
                                        val bytes = streamBuf?.trimmedCopy(trimTailBytes = 6)
                                        finishObject(bytes)
                                    }
                                } else {
                                    pushStreamTail(rawByte)
                                    if (tailMatches("endobj")) {
                                        val bytes = streamBuf?.trimmedCopy(trimTailBytes = 9)
                                        finishObject(bytes)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }.onFailure { err ->
            if (err !is StopScanException && err is kotlinx.coroutines.CancellationException) throw err
        }
    }

    private class StopScanException : RuntimeException()

    private fun inflateFlate(data: ByteArray): String {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(data)
            val out = RawByteBuffer((data.size * 2).coerceIn(512, 2 * 1024 * 1024))
            val buf = ByteArray(4096)
            var guard = 0
            while (!inflater.finished() && guard < 512 && out.size < 2 * 1024 * 1024) {
                val n = inflater.inflate(buf)
                if (n <= 0) break
                out.writeBytes(buf, 0, n)
                guard++
            }
            inflater.end()
            out.toUtf8String()
        }.getOrDefault("")
    }

    internal fun extractPdfTextOperators(stream: String): String {
        val sb = StringBuilder(minOf(stream.length, 4096))
        var inParens = false
        var escape = false
        var lastWasSpace = true
        var i = 0

        fun appendSpaceIfNeeded() {
            if (sb.isNotEmpty() && !lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }

        fun appendDecodedText(text: String) {
            for (ch in text) {
                if (ch.code < 32 && !ch.isWhitespace()) continue
                if (ch.isWhitespace()) {
                    appendSpaceIfNeeded()
                } else {
                    sb.append(ch)
                    lastWasSpace = false
                }
            }
        }

        while (i < stream.length) {
            val ch = stream[i]
            if (inParens) {
                if (escape) {
                    when (ch) {
                        'n', 'r', 't' -> appendSpaceIfNeeded()
                        in '0'..'7' -> {
                            var octEnd = i + 1
                            while (octEnd < stream.length && octEnd < i + 3 && stream[octEnd] in '0'..'7') {
                                octEnd++
                            }
                            val code = stream.substring(i, octEnd).toIntOrNull(8)
                            if (code != null && code in 32..126) {
                                sb.append(code.toChar())
                                lastWasSpace = false
                            } else if (code != null && code in listOf(9, 10, 13, 32)) {
                                appendSpaceIfNeeded()
                            }
                            i = octEnd - 1
                        }
                        '\\', '(', ')' -> {
                            sb.append(ch)
                            lastWasSpace = false
                        }
                        else -> if (ch.isWhitespace()) {
                            appendSpaceIfNeeded()
                        } else {
                            sb.append(ch)
                            lastWasSpace = false
                        }
                    }
                    escape = false
                    i++
                    continue
                }
                if (ch == '\\') {
                    escape = true
                } else if (ch == ')') {
                    appendSpaceIfNeeded()
                    inParens = false
                } else if (ch.code >= 32) {
                    if (ch.isWhitespace()) {
                        appendSpaceIfNeeded()
                    } else {
                        sb.append(ch)
                        lastWasSpace = false
                    }
                }
                i++
                continue
            }

            if (ch == '(') {
                inParens = true
                i++
                continue
            }

            // Decode PDF hex strings `<...>` (skipping `<<` dictionary delimiters)
            if (ch == '<' && i + 1 < stream.length && stream[i + 1] != '<') {
                val closeIdx = stream.indexOf('>', i + 1)
                if (closeIdx > i + 1 && closeIdx - i <= 8192) {
                    val decoded = decodePdfHexString(stream.substring(i + 1, closeIdx))
                    if (decoded != null) {
                        appendDecodedText(decoded)
                        appendSpaceIfNeeded()
                    }
                    i = closeIdx + 1
                    continue
                }
            }
            i++
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    private fun decodePdfHexString(rawHex: String): String? {
        val clean = buildString(rawHex.length) {
            for (c in rawHex) {
                if (c in '0'..'9' || c in 'a'..'f' || c in 'A'..'F') append(c)
                else if (!c.isWhitespace()) return null
            }
        }
        if (clean.length < 2) return null
        val padded = if (clean.length % 2 == 1) clean + "0" else clean
        val bytes = ByteArray(padded.length / 2)
        for (idx in bytes.indices) {
            val pair = padded.substring(idx * 2, idx * 2 + 2).toIntOrNull(16) ?: return null
            bytes[idx] = pair.toByte()
        }
        return if (bytes.size >= 4 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        } else if (bytes.size >= 4 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        } else {
            String(bytes, Charsets.ISO_8859_1).takeIf { text ->
                text.all { it.code in 32..126 || it.isWhitespace() }
            }
        }
    }

    private fun extractPdfTitle(body: String): String? {
        val start = body.indexOf("/Title")
        if (start < 0) return null
        val paren = body.indexOf('(', start)
        if (paren < 0) return null
        val sb = StringBuilder()
        var i = paren + 1
        var depth = 1
        var escape = false
        while (i < body.length && depth > 0) {
            val ch = body[i++]
            if (escape) {
                sb.append(ch)
                escape = false
                continue
            }
            when (ch) {
                '\\' -> escape = true
                '(' -> {
                    depth++
                    sb.append(ch)
                }
                ')' -> {
                    depth--
                    if (depth > 0) sb.append(ch)
                }
                else -> sb.append(ch)
            }
        }
        return sb.toString().replace(TITLE_CONTROL_REGEX, " ").trim()
    }

    private fun countOccurrencesIgnoreCase(haystack: String, needle: String): Int {
        if (needle.isEmpty()) return 0
        var idx = 0
        var count = 0
        while (true) {
            val found = haystack.indexOf(needle, idx, ignoreCase = true)
            if (found < 0) break
            count++
            idx = found + needle.length
        }
        return count
    }

    private fun buildSnippet(text: String, needle: String): String {
        val idx = text.indexOf(needle, ignoreCase = true)
        if (idx < 0) return text.take(120)
        val from = (idx - 36).coerceAtLeast(0)
        val to = (idx + needle.length + 56).coerceAtMost(text.length)
        return buildString {
            if (from > 0) append("…")
            append(text.substring(from, to).trim())
            if (to < text.length) append("…")
        }
    }
}
