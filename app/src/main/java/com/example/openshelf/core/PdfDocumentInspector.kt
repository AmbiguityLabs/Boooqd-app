package com.example.openshelf.core

import android.os.Build
import com.example.openshelf.model.PdfOutlineEntry
import com.example.openshelf.model.PdfSearchHit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.Inflater
import kotlin.coroutines.coroutineContext

/**
 * Pure Kotlin PDF structural inspector that extracts clickable Table-of-Contents outlines (`/Outlines`)
 * and performs in-document text search on all Android API levels (API 24–36), upgrading seamlessly to
 * `PdfRenderer.Page.searchText` on Android 15 (API 35+).
 */
object PdfDocumentInspector {

    /**
     * Searches for [query] across document pages. On API 35+ uses native `PdfRenderer.Page.searchText`,
     * and on API 24–34 scans PDF content streams & decompressed FlateDecode operators (`Tj` / `TJ`).
     */
    suspend fun searchDocument(
        pdfFile: File,
        cacheEngine: PdfPageCacheEngine?,
        query: String,
        pageCount: Int,
        maxHits: Int = 80,
    ): List<PdfSearchHit> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.isEmpty() || pageCount <= 0) return@withContext emptyList()

        // 1. Android 15+ (API 35+) native PdfRenderer text search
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

        // 2. Fallback stream scanner for API 24..34 (handles uncompressed & FlateDecode streams)
        searchPdfStreams(pdfFile, cleanQuery, pageCount, maxHits)
    }

    internal fun searchPdfStreams(
        pdfFile: File,
        query: String,
        pageCount: Int,
        maxHits: Int = 80,
    ): List<PdfSearchHit> {
        if (!pdfFile.exists() || pdfFile.length() > 80L * 1024L * 1024L) return emptyList()
        val raw = runCatching { pdfFile.readBytes() }.getOrNull() ?: return emptyList()
        val lowerQ = query.lowercase()
        val rawStr = String(raw, Charsets.ISO_8859_1)

        // Map object number -> decompressed stream text chunks & detect /Page objects in order
        val pageObjNums = mutableListOf<Int>()
        val pageRegex = Regex("""(\d+)\s+\d+\s+obj\b(.*?)endobj""", setOf(RegexOption.DOT_MATCHES_ALL))
        val contentsSingleRegex = Regex("""/Contents\s+(\d+)\s+\d+\s+R""")
        val contentsArrayRegex = Regex("""/Contents\s*\[(.*?)]""", setOf(RegexOption.DOT_MATCHES_ALL))
        val refRegex = Regex("""(\d+)\s+\d+\s+R""")

        val objStreams = HashMap<Int, String>()
        val pageStreamMap = LinkedHashMap<Int, List<Int>>() // 0-based page index -> stream obj nums

        for (m in pageRegex.findAll(rawStr)) {
            val objNum = m.groupValues[1].toIntOrNull() ?: continue
            val body = m.groupValues[2]

            val isPage = body.contains("/Type /Page") && !body.contains("/Type /Pages")
            if (isPage) {
                val pageIdx = pageObjNums.size
                pageObjNums.add(objNum)
                val streamIds = mutableListOf<Int>()
                val arrMatch = contentsArrayRegex.find(body)
                if (arrMatch != null) {
                    for (r in refRegex.findAll(arrMatch.groupValues[1])) {
                        r.groupValues[1].toIntOrNull()?.let { streamIds.add(it) }
                    }
                } else {
                    contentsSingleRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()?.let {
                        streamIds.add(it)
                    }
                }
                if (streamIds.isNotEmpty()) {
                    pageStreamMap[pageIdx] = streamIds
                }
            }

            val streamIdx = body.indexOf("stream")
            if (streamIdx >= 0) {
                val endStreamIdx = body.lastIndexOf("endstream")
                if (endStreamIdx > streamIdx + 6) {
                    var start = streamIdx + 6
                    if (start < endStreamIdx && body[start] == '\r') start++
                    if (start < endStreamIdx && body[start] == '\n') start++
                    val streamSlice = body.substring(start, endStreamIdx).toByteArray(Charsets.ISO_8859_1)
                    val decoded = if (body.substring(0, streamIdx).contains("/FlateDecode")) {
                        inflateFlate(streamSlice)
                    } else {
                        String(streamSlice, Charsets.UTF_8)
                    }
                    if (decoded.isNotEmpty()) {
                        objStreams[objNum] = extractPdfTextOperators(decoded)
                    }
                }
            }
        }

        val hits = ArrayList<PdfSearchHit>()
        if (pageStreamMap.isNotEmpty()) {
            for ((idx, streamIds) in pageStreamMap) {
                if (idx >= pageCount) break
                val text = streamIds.mapNotNull { objStreams[it] }.joinToString(" ")
                val hitCount = countOccurrences(text.lowercase(), lowerQ)
                if (hitCount > 0) {
                    hits.add(
                        PdfSearchHit(
                            pageIndex = idx,
                            matchCount = hitCount,
                            snippet = buildSnippet(text, lowerQ),
                        )
                    )
                    if (hits.size >= maxHits) break
                }
            }
        } else if (objStreams.isNotEmpty()) {
            // Fallback approximate mapping when pages use /Contents compressed object streams
            val combined = objStreams.values.joinToString("\n")
            val hitCount = countOccurrences(combined.lowercase(), lowerQ)
            if (hitCount > 0) {
                hits.add(PdfSearchHit(pageIndex = 0, matchCount = hitCount, snippet = buildSnippet(combined, lowerQ)))
            }
        }
        return hits
    }

    /**
     * Extracts `/Outlines` / Bookmark tree entries (`Title` + target page index) from a local PDF file.
     */
    suspend fun extractOutlines(pdfFile: File, pageCount: Int): List<PdfOutlineEntry> = withContext(Dispatchers.IO) {
        if (!pdfFile.exists() || pdfFile.length() > 48L * 1024L * 1024L) return@withContext emptyList()
        val raw = runCatching { pdfFile.readBytes() }.getOrNull() ?: return@withContext emptyList()
        val rawStr = String(raw, Charsets.ISO_8859_1)

        // Collect ordered /Page object IDs
        val pageObjIds = LinkedHashMap<Int, Int>() // objId -> 0-based pageIndex
        val objRegex = Regex("""(\d+)\s+\d+\s+obj\b(.*?)endobj""", setOf(RegexOption.DOT_MATCHES_ALL))
        val objMap = HashMap<Int, String>()

        for (m in objRegex.findAll(rawStr)) {
            val id = m.groupValues[1].toIntOrNull() ?: continue
            val body = m.groupValues[2]
            objMap[id] = body
            if (body.contains("/Type /Page") && !body.contains("/Type /Pages")) {
                pageObjIds[id] = pageObjIds.size
            }
        }

        // Locate /Outlines root
        var outlineRootId: Int? = null
        val outlinesRefRegex = Regex("""/Outlines\s+(\d+)\s+\d+\s+R""")
        for (body in objMap.values) {
            if (body.contains("/Type /Catalog") || body.contains("/Outlines")) {
                val found = outlinesRefRegex.find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                if (found != null) {
                    outlineRootId = found
                    break
                }
            }
        }
        if (outlineRootId == null) return@withContext emptyList()

        val result = ArrayList<PdfOutlineEntry>()
        val visited = HashSet<Int>()

        fun walkOutline(nodeId: Int, level: Int) {
            if (result.size >= 160 || !visited.add(nodeId)) return
            val body = objMap[nodeId] ?: return

            val title = extractPdfTitle(body)
            val destPageId = Regex("""/Dest\s*\[\s*(\d+)\s+\d+\s+R""").find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
                ?: Regex("""/A\s*<<[^>]*/D\s*\[\s*(\d+)\s+\d+\s+R""").find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            val pageIndex = destPageId?.let { pageObjIds[it] }?.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

            if (!title.isNullOrBlank() && pageIndex != null) {
                result.add(PdfOutlineEntry(title = title.trim(), pageIndex = pageIndex, level = level))
            }

            val firstId = Regex("""/First\s+(\d+)\s+\d+\s+R""").find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (firstId != null) {
                walkOutline(firstId, level + 1)
            }
            val nextId = Regex("""/Next\s+(\d+)\s+\d+\s+R""").find(body)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (nextId != null) {
                walkOutline(nextId, level)
            }
        }

        val rootBody = objMap[outlineRootId] ?: return@withContext emptyList()
        val firstChild = Regex("""/First\s+(\d+)\s+\d+\s+R""").find(rootBody)?.groupValues?.getOrNull(1)?.toIntOrNull()
        if (firstChild != null) {
            walkOutline(firstChild, 0)
        }
        result
    }

    private fun inflateFlate(data: ByteArray): String {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(data)
            val out = ByteArrayOutputStream(data.size * 2)
            val buf = ByteArray(4096)
            var guard = 0
            while (!inflater.finished() && guard < 256) {
                val n = inflater.inflate(buf)
                if (n <= 0) break
                out.write(buf, 0, n)
                guard++
            }
            inflater.end()
            out.toString("UTF-8")
        }.getOrDefault("")
    }

    private fun extractPdfTextOperators(stream: String): String {
        val sb = StringBuilder()
        var inParens = false
        var escape = false
        for (ch in stream) {
            if (escape) {
                if (inParens) sb.append(ch)
                escape = false
                continue
            }
            if (ch == '\\') {
                escape = true
                continue
            }
            if (ch == '(') {
                inParens = true
                continue
            }
            if (ch == ')') {
                if (inParens) sb.append(' ')
                inParens = false
                continue
            }
            if (inParens && ch.code >= 32) {
                sb.append(ch)
            }
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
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
        return sb.toString().replace(Regex("[\\r\\n\\t]+"), " ").trim()
    }

    private fun countOccurrences(haystack: String, needle: String): Int {
        if (needle.isEmpty()) return 0
        var idx = 0
        var count = 0
        while (true) {
            val found = haystack.indexOf(needle, idx)
            if (found < 0) break
            count++
            idx = found + needle.length
        }
        return count
    }

    private fun buildSnippet(text: String, lowerNeedle: String): String {
        val lower = text.lowercase()
        val idx = lower.indexOf(lowerNeedle)
        if (idx < 0) return text.take(120)
        val from = (idx - 36).coerceAtLeast(0)
        val to = (idx + lowerNeedle.length + 56).coerceAtMost(text.length)
        return buildString {
            if (from > 0) append("…")
            append(text.substring(from, to).trim())
            if (to < text.length) append("…")
        }
    }
}
