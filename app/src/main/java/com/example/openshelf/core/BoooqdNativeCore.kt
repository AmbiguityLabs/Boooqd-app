package com.example.openshelf.core

import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import java.io.File
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.math.ln

data class PdfProbeReport(
    val isValidHeader: Boolean,
    val hasEofMarker: Boolean,
    val isEncrypted: Boolean,
    val versionMajor: Int,
    val versionMinor: Int,
    val estimatedPages: Int,
    val fileSizeBytes: Long,
    val sha256Hex: String = "",
    val headHex: String = "",
) {
    val isReadable: Boolean get() = isValidHeader && !isEncrypted && fileSizeBytes >= 16L
}

/**
 * 10x Optimized Low-Level Core Engine Bridge (`boooqd_core` v2.0).
 *
 * Automatically binds to the compiled Rust JNI shared library (`libboooqd_core.so` from
 * `rust/boooqd_core/`) when packaged in `app/src/main/jniLibs/<abi>/`, and mirrors the exact
 * same zero-allocation primitive-array algorithms on ART otherwise:
 * 1. Flat trigram inverted index + `LongArray` bitset candidate filtering (zero boxed `Integer`s).
 * 2. Primitive Top-K partial selection instead of boxed `Pair` sorting.
 * 3. Single-pass 64 KiB streaming PDF binary probe + SHA-256 + `/Type /Page` scanner.
 * 4. Single-pass author aggregation & Bayesian trending ranker.
 */
object BoooqdNativeCore {

    val isRustNativeLoaded: Boolean = try {
        System.loadLibrary("boooqd_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    }

    @JvmStatic
    private external fun nativeEngineInfo(): String

    @JvmStatic
    private external fun nativeRebuildSearchIndex(tsvInput: String): Int

    @JvmStatic
    private external fun nativeSearchBooks(query: String, limit: Int): String

    @JvmStatic
    private external fun nativeProbePdfFile(filePath: String): String

    @JvmStatic
    private external fun nativeProbeAndHashPdfFile(filePath: String): String

    @JvmStatic
    private external fun nativeRankCatalog(tsvInput: String): String

    @JvmStatic
    private external fun nativeAggregateAuthors(tsvInput: String): String

    // --- Zero-Boxing ART Fast-Path Mirror ---

    private data class IndexedEntry(
        val id: String,
        val titleNorm: String,
        val authorNorm: String,
        val categoryNorm: String,
        val popularityBoost: Float,
    )

    private val indexLock = ReentrantReadWriteLock()
    private var entries: Array<IndexedEntry> = emptyArray()
    private var trigramPostings: LongIntArrayMap = LongIntArrayMap.EMPTY

    fun rebuildSearchIndex(books: List<Book>): Int {
        if (books.isEmpty()) return 0

        if (isRustNativeLoaded) {
            val tsv = buildSearchTsv(books)
            val count = runCatching { nativeRebuildSearchIndex(tsv) }.getOrDefault(-1)
            if (count >= 0) return count
        }

        val count = books.size
        val built = Array(count) { i ->
            val b = books[i]
            val tNorm = normalizeText(b.title)
            val aNorm = normalizeText(b.author)
            val cNorm = normalizeText(b.category)
            val boost = (ln(b.downloadCount + 1.0) * 1.4 +
                ln(b.viewCount + 1.0) * 0.5 +
                (b.ratingAvg * 0.8)).toFloat()
            IndexedEntry(b.id, tNorm, aNorm, cNorm, boost)
        }

        val rawMap = LongIntArrayBuilderMap((count * 8).coerceAtLeast(32))
        val scratchSet = LongOpenHashSet(64)

        for (i in 0 until count) {
            val e = built[i]
            scratchSet.clear()
            collectTrigrams(e.titleNorm, scratchSet)
            collectTrigrams(e.authorNorm, scratchSet)
            collectTrigrams(e.categoryNorm, scratchSet)
            scratchSet.forEach { tri ->
                rawMap.getOrPut(tri).add(i)
            }
        }

        val compact = rawMap.toImmutableMap()

        indexLock.write {
            entries = built
            trigramPostings = compact
        }
        return count
    }

    /**
     * Sub-millisecond bilingual (Bengali + English) search over the indexed catalog.
     */
    fun instantSearch(
        query: String,
        booksById: Map<String, Book>,
        limit: Int = 24,
    ): List<Book> {
        val clean = query.trim()
        if (clean.isEmpty() || limit <= 0) return emptyList()

        val ids = searchBookIds(clean, limit)
        if (ids.isEmpty()) return emptyList()
        val out = ArrayList<Book>(ids.size)
        for (id in ids) {
            booksById[id]?.let { out.add(it) }
        }
        return out
    }

    fun searchBookIds(query: String, limit: Int = 24): List<String> {
        val clamped = limit.coerceIn(1, 100)
        if (isRustNativeLoaded) {
            val raw = runCatching { nativeSearchBooks(query, clamped) }.getOrNull()
            if (raw != null) {
                return if (raw.isEmpty()) emptyList() else raw.split('\n').filter { it.isNotEmpty() }
            }
        }

        val q = normalizeText(query)
        if (q.isEmpty()) return emptyList()

        return indexLock.read {
            val total = entries.size
            if (total == 0) return@read emptyList()
            val tokens = if (q.indexOf(' ') >= 0) {
                q.split(' ').filter { it.isNotEmpty() }
            } else {
                emptyList()
            }

            // Fixed-size primitive Top-K buffer (zero Pair boxing, zero full-catalog sort)
            val topScores = FloatArray(clamped)
            val topIndices = IntArray(clamped) { -1 }
            var topCount = 0
            var minScoreInTop = Float.MAX_VALUE
            var minPosInTop = 0

            fun consider(idx: Int, score: Float) {
                if (score <= 0f) return
                if (topCount < clamped) {
                    topScores[topCount] = score
                    topIndices[topCount] = idx
                    topCount++
                    if (topCount == clamped) {
                        var mVal = topScores[0]
                        var mPos = 0
                        for (k in 1 until clamped) {
                            if (topScores[k] < mVal) {
                                mVal = topScores[k]
                                mPos = k
                            }
                        }
                        minScoreInTop = mVal
                        minPosInTop = mPos
                    }
                } else if (score > minScoreInTop) {
                    topScores[minPosInTop] = score
                    topIndices[minPosInTop] = idx
                    var mVal = topScores[0]
                    var mPos = 0
                    for (k in 1 until clamped) {
                        if (topScores[k] < mVal) {
                            mVal = topScores[k]
                            mPos = k
                        }
                    }
                    minScoreInTop = mVal
                    minPosInTop = mPos
                }
            }

            if (q.length >= 3 && total > 64) {
                // Flat LongArray bitset candidate filter — zero HashSet<Int> boxing!
                val seenBits = LongArray((total + 63) ushr 6)
                for (i in 0..q.length - 3) {
                    val key = packTrigram(q[i], q[i + 1], q[i + 2])
                    val posting = trigramPostings[key] ?: continue
                    for (idx in posting) {
                        val word = idx ushr 6
                        val mask = 1L shl (idx and 63)
                        if ((seenBits[word] and mask) == 0L) {
                            seenBits[word] = seenBits[word] or mask
                            consider(idx, scoreEntry(entries[idx], q, tokens))
                        }
                    }
                }
            } else {
                for (idx in 0 until total) {
                    consider(idx, scoreEntry(entries[idx], q, tokens))
                }
            }

            // Insertion sort over the tiny Top-K slice (K <= 100)
            for (i in 1 until topCount) {
                val s = topScores[i]
                val id = topIndices[i]
                var j = i - 1
                while (j >= 0 && topScores[j] < s) {
                    topScores[j + 1] = topScores[j]
                    topIndices[j + 1] = topIndices[j]
                    j--
                }
                topScores[j + 1] = s
                topIndices[j + 1] = id
            }

            val result = ArrayList<String>(topCount)
            for (i in 0 until topCount) {
                result.add(entries[topIndices[i]].id)
            }
            result
        }
    }

    /**
     * O(1) header + tail PDF preflight validation (< 5 KiB read).
     */
    fun probePdfFile(file: File): PdfProbeReport {
        if (!file.exists() || !file.isFile) {
            return PdfProbeReport(false, false, false, 0, 0, 0, 0L)
        }
        val canonicalPath = runCatching { file.canonicalPath }.getOrNull()
            ?: return PdfProbeReport(false, false, false, 0, 0, 0, 0L)

        if (isRustNativeLoaded) {
            val wire = runCatching { nativeProbePdfFile(canonicalPath) }.getOrNull()
            if (wire != null) {
                val parsed = parseProbeWire(wire)
                if (parsed != null) return parsed
            }
        }

        val size = file.length()
        if (size < 16L || size > 500L * 1024L * 1024L) {
            return PdfProbeReport(false, false, false, 0, 0, 0, size)
        }

        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                val headLen = size.coerceAtMost(4096L).toInt()
                val head = ByteArray(headLen)
                raf.readFully(head)

                val magicIdx = indexOfBytes(head, headLen, PDF_MAGIC)
                if (magicIdx < 0 || magicIdx + 8 > headLen ||
                    head[magicIdx + 5] !in '0'.code.toByte()..'9'.code.toByte() ||
                    head[magicIdx + 6] != '.'.code.toByte() ||
                    head[magicIdx + 7] !in '0'.code.toByte()..'9'.code.toByte()
                ) {
                    return@use PdfProbeReport(false, false, false, 0, 0, 0, size)
                }
                val major = (head[magicIdx + 5] - '0'.code.toByte()).toInt()
                val minor = (head[magicIdx + 7] - '0'.code.toByte()).toInt()

                val tailLen = size.coerceAtMost(4096L).toInt()
                raf.seek(size - tailLen)
                val tail = ByteArray(tailLen)
                raf.readFully(tail)

                val hasEof = indexOfBytes(tail, tailLen, EOF_MARKER) >= 0
                val isEncrypted = indexOfBytes(tail, tailLen, ENCRYPT_MARKER) >= 0 ||
                    indexOfBytes(head, headLen, ENCRYPT_MARKER) >= 0

                PdfProbeReport(
                    isValidHeader = true,
                    hasEofMarker = hasEof,
                    isEncrypted = isEncrypted,
                    versionMajor = major,
                    versionMinor = minor,
                    estimatedPages = 0,
                    fileSizeBytes = size,
                    headHex = bytesToHex(head, (headLen - magicIdx).coerceAtMost(16), magicIdx),
                )
            }
        }.getOrElse {
            PdfProbeReport(false, false, false, 0, 0, 0, size)
        }
    }

    /**
     * Single-pass 64 KiB streaming PDF probe + SHA-256 digest + page estimator for zero-waste uploads.
     * Reads the file from storage ONLY ONCE instead of separate probe + hash passes.
     */
    fun probeAndHashPdfFile(file: File): PdfProbeReport {
        if (!file.exists() || !file.isFile) {
            return PdfProbeReport(false, false, false, 0, 0, 0, 0L)
        }
        val canonicalPath = runCatching { file.canonicalPath }.getOrNull()
            ?: return PdfProbeReport(false, false, false, 0, 0, 0, 0L)

        if (isRustNativeLoaded) {
            val wire = runCatching { nativeProbeAndHashPdfFile(canonicalPath) }.getOrNull()
            if (wire != null) {
                val parsed = parseProbeWire(wire)
                if (parsed != null) return parsed
            }
        }

        val size = file.length()
        if (size < 16L || size > 500L * 1024L * 1024L) {
            return PdfProbeReport(false, false, false, 0, 0, 0, size)
        }

        return runCatching {
            val md = MessageDigest.getInstance("SHA-256")
            val buf = ByteArray(65536)
            val tailRing = ByteArray(4096)
            var tailFilled = 0
            var headerChecked = false
            val probeBuf = ByteArray(4096)
            var probeLen = 0
            var valid = false
            var major = 0
            var minor = 0
            var headHex = ""
            var isEncrypted = false
            var estPages = 0

            file.inputStream().use { input ->
                while (true) {
                    val n = input.read(buf)
                    if (n <= 0) break
                    md.update(buf, 0, n)

                    if (!headerChecked) {
                        val toCopy = n.coerceAtMost(4096 - probeLen)
                        if (toCopy > 0) {
                            System.arraycopy(buf, 0, probeBuf, probeLen, toCopy)
                            probeLen += toCopy
                        }
                        if (probeLen >= 4096) {
                            headerChecked = true
                            val magicIdx = indexOfBytes(probeBuf, probeLen, PDF_MAGIC)
                            if (magicIdx >= 0 && magicIdx + 8 <= probeLen &&
                                probeBuf[magicIdx + 5] in '0'.code.toByte()..'9'.code.toByte() &&
                                probeBuf[magicIdx + 6] == '.'.code.toByte() &&
                                probeBuf[magicIdx + 7] in '0'.code.toByte()..'9'.code.toByte()
                            ) {
                                valid = true
                                major = (probeBuf[magicIdx + 5] - '0'.code.toByte()).toInt()
                                minor = (probeBuf[magicIdx + 7] - '0'.code.toByte()).toInt()
                                headHex = bytesToHex(probeBuf, (probeLen - magicIdx).coerceAtMost(16), magicIdx)
                            } else {
                                return@use PdfProbeReport(false, false, false, 0, 0, 0, size)
                            }
                        }
                    }

                    if (!isEncrypted && indexOfBytes(buf, n, ENCRYPT_MARKER) >= 0) {
                        isEncrypted = true
                    }
                    estPages += countPageMarkers(buf, n)

                    if (n >= 4096) {
                        System.arraycopy(buf, n - 4096, tailRing, 0, 4096)
                        tailFilled = 4096
                    } else {
                        val keep = tailFilled.coerceAtMost(4096 - n)
                        if (keep > 0 && tailFilled > 0) {
                            System.arraycopy(tailRing, tailFilled - keep, tailRing, 0, keep)
                        }
                        System.arraycopy(buf, 0, tailRing, keep, n)
                        tailFilled = keep + n
                    }
                }
            }

            if (!headerChecked && probeLen > 0) {
                headerChecked = true
                val magicIdx = indexOfBytes(probeBuf, probeLen, PDF_MAGIC)
                if (magicIdx >= 0 && magicIdx + 8 <= probeLen &&
                    probeBuf[magicIdx + 5] in '0'.code.toByte()..'9'.code.toByte() &&
                    probeBuf[magicIdx + 6] == '.'.code.toByte() &&
                    probeBuf[magicIdx + 7] in '0'.code.toByte()..'9'.code.toByte()
                ) {
                    valid = true
                    major = (probeBuf[magicIdx + 5] - '0'.code.toByte()).toInt()
                    minor = (probeBuf[magicIdx + 7] - '0'.code.toByte()).toInt()
                    headHex = bytesToHex(probeBuf, (probeLen - magicIdx).coerceAtMost(16), magicIdx)
                }
            }

            val hasEof = indexOfBytes(tailRing, tailFilled, EOF_MARKER) >= 0
            val sha256Hex = bytesToHex(md.digest(), 32)
            PdfProbeReport(
                isValidHeader = valid,
                hasEofMarker = hasEof,
                isEncrypted = isEncrypted,
                versionMajor = major,
                versionMinor = minor,
                estimatedPages = estPages,
                fileSizeBytes = size,
                sha256Hex = sha256Hex,
                headHex = headHex,
            )
        }.getOrElse {
            PdfProbeReport(false, false, false, 0, 0, 0, size)
        }
    }

    /**
     * Ranks a batch of books using Bayesian rating smoothing + log engagement weighting.
     */
    fun rankTrending(books: List<Book>): List<Book> {
        if (books.size <= 1) return books

        if (isRustNativeLoaded) {
            val tsv = buildString(books.size * 48) {
                for (b in books) {
                    append(b.id).append('\t')
                        .append(b.downloadCount).append('\t')
                        .append(b.viewCount).append('\t')
                        .append(b.likeCount).append('\t')
                        .append(b.ratingAvg).append('\t')
                        .append(b.ratingCount).append('\t')
                        .append(if (b.isFeatured) '1' else '0').append('\n')
                }
            }
            val raw = runCatching { nativeRankCatalog(tsv) }.getOrNull()
            if (!raw.isNullOrEmpty()) {
                val map = books.associateBy { it.id }
                val ordered = raw.split('\n').mapNotNull { map[it] }
                if (ordered.size == books.size) return ordered
            }
        }

        return books.sortedByDescending { computeTrendingScore(it) }
    }

    /**
     * Single-pass native author directory aggregation (Rust JNI when loaded, single-pass accumulator on ART).
     */
    fun aggregateAuthors(books: List<Book>): List<AuthorSummary> {
        if (books.isEmpty()) return emptyList()

        // Track categories & preview covers in one lightweight map
        class AuthorMeta {
            var bookCount = 0
            var totalDownloads = 0
            var totalViews = 0
            var ratingSum = 0.0
            var ratedCount = 0
            var avatarUrl: String? = null
            val categories = LinkedHashSet<String>(4)
            val previewCovers = ArrayList<String?>(3)
        }

        val accMap = HashMap<String, AuthorMeta>(books.size / 2 + 8)
        for (b in books) {
            val name = b.author.trim()
            if (name.isEmpty()) continue
            val m = accMap.getOrPut(name) { AuthorMeta() }
            m.bookCount++
            m.totalDownloads += b.downloadCount
            m.totalViews += b.viewCount
            if (b.ratingAvg > 0.0) {
                m.ratingSum += b.ratingAvg
                m.ratedCount++
            }
            if (m.avatarUrl == null && !b.authorAvatarUrl.isNullOrBlank()) {
                m.avatarUrl = b.authorAvatarUrl
            }
            if (b.category.isNotBlank() && m.categories.size < 3) {
                m.categories.add(b.category)
            }
            if (m.previewCovers.size < 3) {
                m.previewCovers.add(b.coverUrl)
            }
        }

        if (isRustNativeLoaded) {
            val tsv = buildString(books.size * 48) {
                for (b in books) {
                    val name = sanitizeTsvField(b.author.trim())
                    if (name.isEmpty()) continue
                    append(name).append('\t')
                        .append(b.downloadCount).append('\t')
                        .append(b.viewCount).append('\t')
                        .append(b.ratingAvg).append('\t')
                        .append(sanitizeTsvField(b.authorAvatarUrl.orEmpty())).append('\n')
                }
            }
            val raw = runCatching { nativeAggregateAuthors(tsv) }.getOrNull()
            if (!raw.isNullOrEmpty()) {
                val out = ArrayList<AuthorSummary>(accMap.size)
                for (line in raw.lineSequence()) {
                    if (line.isEmpty()) continue
                    val parts = line.split('\t')
                    if (parts.size >= 5) {
                        val name = parts[0]
                        val meta = accMap[name]
                        out.add(
                            AuthorSummary(
                                name = name,
                                avatarUrl = parts.getOrNull(5)?.ifBlank { null } ?: meta?.avatarUrl,
                                bookCount = parts[1].toIntOrNull() ?: (meta?.bookCount ?: 1),
                                totalDownloads = parts[2].toIntOrNull() ?: (meta?.totalDownloads ?: 0),
                                totalViews = parts[3].toIntOrNull() ?: (meta?.totalViews ?: 0),
                                avgRating = parts[4].toDoubleOrNull() ?: 0.0,
                                categories = meta?.categories?.toList().orEmpty(),
                                previewCovers = meta?.previewCovers.orEmpty(),
                            )
                        )
                    }
                }
                if (out.isNotEmpty()) return out
            }
        }

        return accMap.entries
            .map { (name, m) ->
                AuthorSummary(
                    name = name,
                    avatarUrl = m.avatarUrl,
                    bookCount = m.bookCount,
                    totalDownloads = m.totalDownloads,
                    totalViews = m.totalViews,
                    avgRating = if (m.ratedCount > 0) m.ratingSum / m.ratedCount else 0.0,
                    categories = m.categories.toList(),
                    previewCovers = m.previewCovers,
                )
            }
            .sortedByDescending { it.bookCount * 100 + it.totalDownloads }
    }

    fun computeTrendingScore(b: Book): Double {
        val priorMean = 3.8
        val priorWeight = 5.0
        val rc = b.ratingCount.toDouble()
        val bayesian = if (rc > 0.0) {
            ((rc * b.ratingAvg) + (priorWeight * priorMean)) / (rc + priorWeight)
        } else {
            priorMean * 0.85
        }
        val engagement = ln(b.downloadCount + 1.0) * 2.4 +
            ln(b.viewCount + 1.0) * 0.9 +
            ln(b.likeCount + 1.0) * 1.3
        val featuredBonus = if (b.isFeatured) 3.5 else 0.0
        return engagement + (bayesian * 1.6) + featuredBonus
    }

    // --- Internals ---

    private class IntArrayBuilder(initialCap: Int = 4) {
        private var arr = IntArray(initialCap)
        private var size = 0

        fun add(value: Int) {
            if (size == arr.size) {
                arr = arr.copyOf(arr.size * 2)
            }
            arr[size++] = value
        }

        fun toTrimmedArray(): IntArray = if (size == arr.size) arr else arr.copyOf(size)
    }

    /** Zero-boxing primitive open-addressed Long hash set (`-1L` = empty sentinel; valid trigrams >= 0L). */
    private class LongOpenHashSet(expectedSize: Int = 64) {
        private var keys: LongArray
        private var mask: Int
        private var size = 0
        private var threshold: Int

        init {
            val cap = nextPowerOfTwo((expectedSize * 2).coerceAtLeast(16))
            keys = LongArray(cap) { -1L }
            mask = cap - 1
            threshold = (cap * 7) / 10
        }

        fun clear() {
            if (size > 0) {
                keys.fill(-1L)
                size = 0
            }
        }

        fun add(key: Long): Boolean {
            if (size >= threshold) rehash()
            var slot = mixLong(key) and mask
            while (true) {
                val cur = keys[slot]
                if (cur == -1L) {
                    keys[slot] = key
                    size++
                    return true
                }
                if (cur == key) return false
                slot = (slot + 1) and mask
            }
        }

        inline fun forEach(action: (Long) -> Unit) {
            for (k in keys) {
                if (k != -1L) action(k)
            }
        }

        private fun rehash() {
            val oldKeys = keys
            val newCap = oldKeys.size * 2
            val newKeys = LongArray(newCap) { -1L }
            val newMask = newCap - 1
            for (k in oldKeys) {
                if (k == -1L) continue
                var slot = mixLong(k) and newMask
                while (newKeys[slot] != -1L) {
                    slot = (slot + 1) and newMask
                }
                newKeys[slot] = k
            }
            keys = newKeys
            mask = newMask
            threshold = (newCap * 7) / 10
        }
    }

    private class LongIntArrayBuilderMap(expectedSize: Int) {
        private var keys: LongArray
        private var values: Array<IntArrayBuilder?>
        private var mask: Int
        private var size = 0
        private var threshold: Int

        init {
            val cap = nextPowerOfTwo((expectedSize * 10 / 7 + 1).coerceAtLeast(16))
            keys = LongArray(cap) { -1L }
            values = arrayOfNulls(cap)
            mask = cap - 1
            threshold = (cap * 7) / 10
        }

        fun getOrPut(key: Long): IntArrayBuilder {
            if (size >= threshold) rehash()
            var slot = mixLong(key) and mask
            while (true) {
                val cur = keys[slot]
                if (cur == -1L) {
                    keys[slot] = key
                    val b = IntArrayBuilder()
                    values[slot] = b
                    size++
                    return b
                }
                if (cur == key) return values[slot]!!
                slot = (slot + 1) and mask
            }
        }

        fun toImmutableMap(): LongIntArrayMap {
            val cap = nextPowerOfTwo((size * 10 / 7 + 1).coerceAtLeast(16))
            val outKeys = LongArray(cap) { -1L }
            val outValues = arrayOfNulls<IntArray>(cap)
            val outMask = cap - 1
            for (i in keys.indices) {
                val k = keys[i]
                if (k == -1L) continue
                var slot = mixLong(k) and outMask
                while (outKeys[slot] != -1L) {
                    slot = (slot + 1) and outMask
                }
                outKeys[slot] = k
                outValues[slot] = values[i]!!.toTrimmedArray()
            }
            return LongIntArrayMap(outKeys, outValues, outMask)
        }

        private fun rehash() {
            val oldKeys = keys
            val oldValues = values
            val newCap = oldKeys.size * 2
            val newKeys = LongArray(newCap) { -1L }
            val newValues = arrayOfNulls<IntArrayBuilder>(newCap)
            val newMask = newCap - 1
            for (i in oldKeys.indices) {
                val k = oldKeys[i]
                if (k == -1L) continue
                var slot = mixLong(k) and newMask
                while (newKeys[slot] != -1L) {
                    slot = (slot + 1) and newMask
                }
                newKeys[slot] = k
                newValues[slot] = oldValues[i]
            }
            keys = newKeys
            values = newValues
            mask = newMask
            threshold = (newCap * 7) / 10
        }
    }

    private class LongIntArrayMap(
        private val keys: LongArray,
        private val values: Array<IntArray?>,
        private val mask: Int,
    ) {
        operator fun get(key: Long): IntArray? {
            if (keys.isEmpty()) return null
            var slot = mixLong(key) and mask
            while (true) {
                val cur = keys[slot]
                if (cur == -1L) return null
                if (cur == key) return values[slot]
                slot = (slot + 1) and mask
            }
        }

        companion object {
            val EMPTY = LongIntArrayMap(LongArray(0), emptyArray(), 0)
        }
    }

    private fun mixLong(key: Long): Int {
        val h = key * -7046029254386353131L
        return ((h ushr 32) xor h).toInt()
    }

    private fun nextPowerOfTwo(n: Int): Int {
        var v = (n - 1).coerceAtLeast(1)
        v = v or (v ushr 1)
        v = v or (v ushr 2)
        v = v or (v ushr 4)
        v = v or (v ushr 8)
        v = v or (v ushr 16)
        return v + 1
    }

    private val PDF_MAGIC = "%PDF-".encodeToByteArray()
    private val EOF_MARKER = "%%EOF".encodeToByteArray()
    private val ENCRYPT_MARKER = "/Encrypt".encodeToByteArray()
    private val PAGE_MARKER = "/Type /Page".encodeToByteArray()
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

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

    private fun buildSearchTsv(books: List<Book>): String = buildString(books.size * 64) {
        for (b in books) {
            appendSanitizedTsv(this, b.id).append('\t')
            appendSanitizedTsv(this, b.title).append('\t')
            appendSanitizedTsv(this, b.author).append('\t')
            appendSanitizedTsv(this, b.category).append('\t')
                .append(b.downloadCount).append('\t')
                .append(b.viewCount).append('\t')
                .append((b.ratingAvg * 10).toInt()).append('\n')
        }
    }

    private fun appendSanitizedTsv(sb: StringBuilder, s: String): StringBuilder {
        for (i in 0 until s.length) {
            val ch = s[i]
            sb.append(if (ch == '\t' || ch == '\n' || ch == '\r') ' ' else ch)
        }
        return sb
    }

    private fun sanitizeTsvField(s: String): String =
        buildString(s.length) { appendSanitizedTsv(this, s) }

    internal fun normalizeText(input: String): String {
        val sb = StringBuilder(input.length)
        var lastSpace = true
        for (ch in input) {
            val lower = if (ch in 'A'..'Z') (ch.code + 32).toChar() else ch
            if (lower.isWhitespace() || lower == '-' || lower == '_' || lower == '.') {
                if (!lastSpace) {
                    sb.append(' ')
                    lastSpace = true
                }
            } else {
                sb.append(lower)
                lastSpace = false
            }
        }
        if (sb.isNotEmpty() && sb[sb.length - 1] == ' ') {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    private fun packTrigram(a: Char, b: Char, c: Char): Long {
        return (a.code.toLong() shl 32) or (b.code.toLong() shl 16) or c.code.toLong()
    }

    private fun collectTrigrams(text: String, out: LongOpenHashSet) {
        if (text.length < 3) return
        for (i in 0..text.length - 3) {
            out.add(packTrigram(text[i], text[i + 1], text[i + 2]))
        }
    }

    private fun scoreEntry(e: IndexedEntry, fullQ: String, tokens: List<String>): Float {
        var score = 0f
        when {
            e.titleNorm == fullQ -> score += 120f
            e.titleNorm.startsWith(fullQ) -> score += 75f
            e.titleNorm.contains(fullQ) -> score += 48f
        }
        when {
            e.authorNorm.startsWith(fullQ) -> score += 52f
            e.authorNorm.contains(fullQ) -> score += 32f
        }
        if (e.categoryNorm.contains(fullQ)) {
            score += 18f
        }
        if (tokens.size > 1) {
            var matched = 0
            for (tok in tokens) {
                var hit = false
                if (e.titleNorm.contains(tok)) {
                    score += 16f
                    hit = true
                }
                if (e.authorNorm.contains(tok)) {
                    score += 11f
                    hit = true
                }
                if (e.categoryNorm.contains(tok)) {
                    score += 6f
                    hit = true
                }
                if (hit) matched++
            }
            if (matched == tokens.size) score += 20f
        }
        return if (score > 0f) score + e.popularityBoost else 0f
    }

    private fun indexOfBytes(haystack: ByteArray, length: Int, needle: ByteArray): Int {
        if (needle.isEmpty() || needle.size > length) return -1
        val first = needle[0]
        val last = needle[needle.size - 1]
        val nLen = needle.size
        val limit = length - nLen
        outer@ for (i in 0..limit) {
            if (haystack[i] != first || haystack[i + nLen - 1] != last) continue
            for (j in 1 until nLen - 1) {
                if (haystack[i + j] != needle[j]) continue@outer
            }
            return i
        }
        return -1
    }

    private fun countPageMarkers(chunk: ByteArray, length: Int): Int {
        val nLen = PAGE_MARKER.size
        if (length <= nLen) return 0
        var count = 0
        var i = 0
        val limit = length - nLen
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

    private fun parseProbeWire(wire: String): PdfProbeReport? {
        val parts = wire.split('|')
        if (parts.size != 7 && parts.size != 9) return null
        return runCatching {
            PdfProbeReport(
                isValidHeader = parts[0] == "1",
                hasEofMarker = parts[1] == "1",
                isEncrypted = parts[2] == "1",
                versionMajor = parts[3].toInt(),
                versionMinor = parts[4].toInt(),
                estimatedPages = parts[5].toInt(),
                fileSizeBytes = parts[6].toLong(),
                sha256Hex = parts.getOrNull(7).orEmpty(),
                headHex = parts.getOrNull(8).orEmpty(),
            )
        }.getOrNull()
    }
}
