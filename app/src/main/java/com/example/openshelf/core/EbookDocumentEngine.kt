package com.example.openshelf.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.io.RandomAccessFile
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import kotlin.math.roundToInt

data class EbookTocEntry(
    val title: String,
    val chapterIndex: Int,
    val pageIndex: Int,
)

data class EbookChapter(
    val title: String,
    val paragraphs: List<String>,
)

data class EbookPage(
    val index: Int,
    val chapterIndex: Int,
    val chapterTitle: String,
    val paragraphs: List<String>,
)

data class ParsedEbookSource(
    val format: String,
    val title: String,
    val author: String,
    val chapters: List<EbookChapter>,
)

data class PaginatedEbookBook(
    val source: ParsedEbookSource,
    val pages: List<EbookPage>,
    val toc: List<EbookTocEntry>,
)

data class ParsedCbzDocument(
    val title: String,
    val entryNames: List<String>,
)

sealed class LoadedBookContent {
    data class Reflowable(val source: ParsedEbookSource) : LoadedBookContent()
    data class ComicCbz(val zipFile: File, val doc: ParsedCbzDocument) : LoadedBookContent()
    data class FallbackDownloadOnly(
        val format: String,
        val reasonEn: String,
        val reasonBn: String,
    ) : LoadedBookContent()
}

data class EbookAutoMetadata(
    val title: String? = null,
    val author: String? = null,
    val language: String? = null,
    val estimatedPages: Int = 0,
)

object EbookDocumentEngine {

    private val BLOCK_TAGS_REGEX = Regex(
        """(?i)</?(?:p|div|h[1-6]|li|blockquote|section|article|br|tr|hr)[^>]*>""",
    )
    private val STRIP_STYLE_SCRIPT_REGEX = Regex(
        """(?is)<(script|style|head)[^>]*>.*?</\1>""",
    )
    private val ALL_TAGS_REGEX = Regex("""<[^>]+>""")
    private val MULTI_NL_REGEX = Regex("""\n{3,}""")
    private val MULTI_SPACE_REGEX = Regex("""[ \t]{2,}""")
    private val NATURAL_TOKEN_REGEX = Regex("""(\d+|\D+)""")
    private val HTML_NUM_ENTITY_REGEX = Regex("""&#(x?[0-9a-fA-F]+);""")

    fun loadBookContent(file: File, formatRaw: String, fallbackTitle: String): LoadedBookContent {
        val fmt = BookFormatSupport.normalizeFormatToken(formatRaw).ifBlank { "pdf" }
        return when (fmt) {
            "epub" -> parseEpub(file, fallbackTitle)?.let { LoadedBookContent.Reflowable(it) }
                ?: LoadedBookContent.FallbackDownloadOnly(
                    format = fmt,
                    reasonEn = "This EPUB could not be parsed in-app. Download it to open externally.",
                    reasonBn = "এই EPUB ফাইলটি অ্যাপে রেন্ডার করা যায়নি। ডাউনলোড করে অন্য রিডারে খুলুন।",
                )
            "fb2" -> parseFb2(file, fallbackTitle)?.let { LoadedBookContent.Reflowable(it) }
                ?: LoadedBookContent.FallbackDownloadOnly(
                    format = fmt,
                    reasonEn = "This FB2 book could not be opened in-app. You can download it instead.",
                    reasonBn = "এই FB2 বইটি অ্যাপে খোলা যায়নি। চাইলে ডাউনলোড করতে পারেন।",
                )
            "mobi", "azw3" -> parseMobiOrAzw3(file, fmt, fallbackTitle)
            "cbz" -> parseCbz(file, fallbackTitle)?.let { LoadedBookContent.ComicCbz(file, it) }
                ?: LoadedBookContent.FallbackDownloadOnly(
                    format = fmt,
                    reasonEn = "No readable comic pages were found in this CBZ archive.",
                    reasonBn = "এই CBZ ফাইলে কোনো পাঠযোগ্য ছবি পাওয়া যায়নি।",
                )
            else -> LoadedBookContent.FallbackDownloadOnly(
                format = fmt,
                reasonEn = "${fmt.uppercase(Locale.US)} files are best viewed by downloading and opening externally.",
                reasonBn = "${fmt.uppercase(Locale.US)} ফরম্যাট সরাসরি রিডারে খোলে না — ডাউনলোড করে খুলুন।",
            )
        }
    }

    fun paginate(
        source: ParsedEbookSource,
        charsPerPageBudget: Int = 1350,
    ): PaginatedEbookBook {
        val safeBudget = charsPerPageBudget.coerceIn(550, 2600)
        val pages = ArrayList<EbookPage>(maxOf(16, source.chapters.size * 3))
        val toc = ArrayList<EbookTocEntry>(source.chapters.size)

        source.chapters.forEachIndexed { chIdx, chapter ->
            val firstPageForChapter = pages.size
            toc.add(
                EbookTocEntry(
                    title = chapter.title.ifBlank { "Chapter ${chIdx + 1}" },
                    chapterIndex = chIdx,
                    pageIndex = firstPageForChapter,
                ),
            )
            if (chapter.paragraphs.isEmpty()) {
                pages.add(
                    EbookPage(
                        index = pages.size,
                        chapterIndex = chIdx,
                        chapterTitle = chapter.title,
                        paragraphs = emptyList(),
                    ),
                )
                return@forEachIndexed
            }

            val expandedParagraphs = ArrayList<String>(chapter.paragraphs.size)
            for (para in chapter.paragraphs) {
                if (para.length <= safeBudget) {
                    expandedParagraphs.add(para)
                } else {
                    splitLongParagraph(para, safeBudget, expandedParagraphs)
                }
            }

            val currentBuf = ArrayList<String>()
            var currentChars = 0
            for (para in expandedParagraphs) {
                val cost = para.length + 40
                if (currentBuf.isNotEmpty() && currentChars + cost > safeBudget) {
                    pages.add(
                        EbookPage(
                            index = pages.size,
                            chapterIndex = chIdx,
                            chapterTitle = chapter.title,
                            paragraphs = currentBuf.toList(),
                        ),
                    )
                    currentBuf.clear()
                    currentChars = 0
                }
                currentBuf.add(para)
                currentChars += cost
            }
            if (currentBuf.isNotEmpty()) {
                pages.add(
                    EbookPage(
                        index = pages.size,
                        chapterIndex = chIdx,
                        chapterTitle = chapter.title,
                        paragraphs = currentBuf.toList(),
                    ),
                )
            }
        }

        if (pages.isEmpty()) {
            pages.add(
                EbookPage(
                    index = 0,
                    chapterIndex = 0,
                    chapterTitle = source.title,
                    paragraphs = listOf(""),
                ),
            )
        }
        return PaginatedEbookBook(source = source, pages = pages, toc = toc)
    }

    fun decodeCbzPageBitmap(
        zipFile: File,
        entryName: String,
        targetWidthPx: Int = 1080,
    ): Bitmap? {
        return try {
            ZipFile(zipFile).use { zip ->
                val entry = zip.getEntry(entryName) ?: return@use null
                val bytes = readBoundedZipEntryBytes(zip, entry, MAX_ZIP_IMAGE_BYTES) ?: return@use null
                decodeScaledBitmapFromBytes(bytes, targetWidthPx)
            }
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun extractStagingMetadataAndCover(
        file: File,
        formatRaw: String,
        coverTargetFile: File,
    ): Pair<EbookAutoMetadata, Bitmap?> {
        val fmt = BookFormatSupport.normalizeFormatToken(formatRaw)
        return when (fmt) {
            "epub" -> extractEpubMetadataAndCover(file, coverTargetFile)
            "cbz" -> extractCbzMetadataAndCover(file, coverTargetFile)
            "fb2" -> {
                val parsed = parseFb2(file, file.nameWithoutExtension)
                val estPages = if (parsed != null) paginate(parsed).pages.size else 0
                EbookAutoMetadata(
                    title = parsed?.title,
                    author = parsed?.author?.takeIf { it.isNotBlank() },
                    estimatedPages = estPages,
                ) to null
            }
            "mobi", "azw3" -> {
                val loaded = parseMobiOrAzw3(file, fmt, file.nameWithoutExtension)
                val meta = when (loaded) {
                    is LoadedBookContent.Reflowable -> {
                        val estPages = paginate(loaded.source).pages.size
                        EbookAutoMetadata(
                            title = loaded.source.title,
                            author = loaded.source.author.takeIf { it.isNotBlank() },
                            estimatedPages = estPages,
                        )
                    }
                    else -> EbookAutoMetadata()
                }
                meta to null
            }
            else -> EbookAutoMetadata() to null
        }
    }

    // --- EPUB Parser ---

    private fun parseEpub(file: File, fallbackTitle: String): ParsedEbookSource? {
        return runCatching {
            ZipFile(file).use { zip ->
                val opfPath = findEpubOpfPath(zip) ?: return@use null
                val opfEntry = findZipEntryCaseInsensitive(zip, opfPath) ?: return@use null
                val opfDir = opfPath.substringBeforeLast('/', "")
                val opfXml = readBoundedZipEntryText(zip, opfEntry, MAX_ZIP_TEXT_BYTES) ?: return@use null
                val opf = parseOpfPackage(opfXml)

                val ncxTitles = parseEpubTocTitles(zip, opfDir, opf)
                val chapters = ArrayList<EbookChapter>(opf.spineIds.size.coerceAtLeast(1))
                for ((idx, idRef) in opf.spineIds.withIndex()) {
                    val href = opf.manifestHrefs[idRef] ?: continue
                    val resolved = resolveZipRelativePath(opfDir, href)
                    val chapterEntry = findZipEntryCaseInsensitive(zip, resolved) ?: continue
                    val html = readBoundedZipEntryText(zip, chapterEntry, MAX_ZIP_TEXT_BYTES) ?: continue
                    val (extractedTitle, paragraphs) = extractHtmlChapterText(html)
                    if (paragraphs.isEmpty()) continue
                    val cleanHref = resolved.substringBefore('#').lowercase(Locale.US)
                    val title = ncxTitles[cleanHref]
                        ?: ncxTitles[href.substringBefore('#').lowercase(Locale.US)]
                        ?: extractedTitle?.takeIf { it.isNotBlank() }
                        ?: if (chapters.isEmpty()) (opf.title ?: fallbackTitle) else "Chapter ${idx + 1}"
                    chapters.add(EbookChapter(title = title, paragraphs = paragraphs))
                }
                if (chapters.isEmpty()) return@use null
                ParsedEbookSource(
                    format = "epub",
                    title = opf.title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                    author = opf.author.orEmpty(),
                    chapters = chapters,
                )
            }
        }.getOrNull()
    }

    private fun extractEpubMetadataAndCover(
        file: File,
        coverTargetFile: File,
    ): Pair<EbookAutoMetadata, Bitmap?> {
        return runCatching {
            ZipFile(file).use { zip ->
                val opfPath = findEpubOpfPath(zip) ?: return@use EbookAutoMetadata() to null
                val opfEntry = findZipEntryCaseInsensitive(zip, opfPath) ?: return@use EbookAutoMetadata() to null
                val opfDir = opfPath.substringBeforeLast('/', "")
                val opfXml = readBoundedZipEntryText(zip, opfEntry, MAX_ZIP_TEXT_BYTES) ?: return@use EbookAutoMetadata() to null
                val opf = parseOpfPackage(opfXml)

                var coverBmp: Bitmap? = null
                val coverHref = opf.coverHref
                if (!coverHref.isNullOrBlank()) {
                    val resolvedCover = resolveZipRelativePath(opfDir, coverHref)
                    val coverEntry = findZipEntryCaseInsensitive(zip, resolvedCover)
                    if (coverEntry != null && coverEntry.size <= 16L * 1024L * 1024L) {
                        val bmp = decodeScaledBitmapFromZipEntry(zip, coverEntry, 480)
                        if (bmp != null) {
                            FileOutputStream(coverTargetFile).use { fos ->
                                bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                            }
                            coverBmp = bmp
                        }
                    }
                }
                val estPages = (opf.spineIds.size * 12).coerceAtLeast(if (opf.spineIds.isNotEmpty()) 8 else 0)
                EbookAutoMetadata(
                    title = opf.title,
                    author = opf.author,
                    language = opf.language,
                    estimatedPages = estPages,
                ) to coverBmp
            }
        }.getOrDefault(EbookAutoMetadata() to null)
    }

    private fun findEpubOpfPath(zip: ZipFile): String? {
        val container = findZipEntryCaseInsensitive(zip, "META-INF/container.xml")
        if (container != null) {
            val xml = readBoundedZipEntryText(zip, container, MAX_ZIP_TEXT_BYTES) ?: return null
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(InputStreamReader(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)), Charsets.UTF_8))
            }
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                if (event == XmlPullParser.START_TAG && parser.name.equals("rootfile", ignoreCase = true)) {
                    val fullPath = parser.getAttributeValue(null, "full-path")
                    if (!fullPath.isNullOrBlank()) return fullPath
                }
                event = parser.next()
            }
        }
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val name = entries.nextElement().name
            if (name.endsWith(".opf", ignoreCase = true)) return name
        }
        return null
    }

    private data class OpfPackageInfo(
        val title: String?,
        val author: String?,
        val language: String?,
        val manifestHrefs: Map<String, String>,
        val spineIds: List<String>,
        val ncxHref: String?,
        val navHref: String?,
        val coverHref: String?,
    )

    private fun parseOpfPackage(xml: String): OpfPackageInfo {
        var title: String? = null
        var author: String? = null
        var language: String? = null
        var coverIdMeta: String? = null
        var coverHrefByProperty: String? = null
        var coverFallbackHref: String? = null
        var ncxHref: String? = null
        var navHref: String? = null
        val manifest = LinkedHashMap<String, String>()
        val spine = ArrayList<String>()

        runCatching {
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(InputStreamReader(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)), Charsets.UTF_8))
            }
            var currentTag = ""
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                        currentTag = tag
                        when (tag) {
                            "meta" -> {
                                val metaName = parser.getAttributeValue(null, "name").orEmpty()
                                val metaContent = parser.getAttributeValue(null, "content")
                                if (metaName.equals("cover", ignoreCase = true) && !metaContent.isNullOrBlank()) {
                                    coverIdMeta = metaContent
                                }
                            }
                            "item" -> {
                                val id = parser.getAttributeValue(null, "id").orEmpty()
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                val mediaType = parser.getAttributeValue(null, "media-type").orEmpty()
                                val props = parser.getAttributeValue(null, "properties").orEmpty()
                                if (id.isNotBlank() && href.isNotBlank()) {
                                    manifest[id] = decodeUriPath(href)
                                }
                                if (mediaType.equals("application/x-dtbncx+xml", ignoreCase = true) && href.isNotBlank()) {
                                    ncxHref = decodeUriPath(href)
                                }
                                if (props.contains("nav", ignoreCase = true) && href.isNotBlank()) {
                                    navHref = decodeUriPath(href)
                                }
                                if (props.contains("cover-image", ignoreCase = true) && href.isNotBlank()) {
                                    coverHrefByProperty = decodeUriPath(href)
                                }
                                if (coverFallbackHref == null &&
                                    mediaType.startsWith("image/", ignoreCase = true) &&
                                    (id.contains("cover", ignoreCase = true) || href.contains("cover", ignoreCase = true))
                                ) {
                                    coverFallbackHref = decodeUriPath(href)
                                }
                            }
                            "itemref" -> {
                                val idref = parser.getAttributeValue(null, "idref").orEmpty()
                                if (idref.isNotBlank()) spine.add(idref)
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text?.trim().orEmpty()
                        if (text.isNotEmpty()) {
                            when (currentTag) {
                                "title" -> if (title == null) title = text
                                "creator" -> if (author == null) author = text
                                "language" -> if (language == null) language = text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> currentTag = ""
                }
                event = parser.next()
            }
        }

        val resolvedCoverHref = coverHrefByProperty
            ?: coverIdMeta?.let { manifest[it] }
            ?: coverFallbackHref
        return OpfPackageInfo(
            title = title,
            author = author,
            language = language,
            manifestHrefs = manifest,
            spineIds = spine,
            ncxHref = ncxHref,
            navHref = navHref,
            coverHref = resolvedCoverHref,
        )
    }

    private fun parseEpubTocTitles(zip: ZipFile, opfDir: String, opf: OpfPackageInfo): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        val ncxHref = opf.ncxHref ?: return out
        val resolved = resolveZipRelativePath(opfDir, ncxHref)
        val ncxEntry = findZipEntryCaseInsensitive(zip, resolved) ?: return out
        val ncxDir = resolved.substringBeforeLast('/', "")
        runCatching {
            val xml = readBoundedZipEntryText(zip, ncxEntry, MAX_ZIP_TEXT_BYTES) ?: return@runCatching
            val parser = Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(InputStreamReader(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)), Charsets.UTF_8))
            }
            var inNavLabel = false
            var inText = false
            var currentLabel: String? = null
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        when (parser.name.substringAfter(':').lowercase(Locale.US)) {
                            "navpoint" -> currentLabel = null
                            "navlabel" -> inNavLabel = true
                            "text" -> if (inNavLabel) inText = true
                            "content" -> {
                                val src = parser.getAttributeValue(null, "src")
                                if (!src.isNullOrBlank() && !currentLabel.isNullOrBlank()) {
                                    val target = resolveZipRelativePath(ncxDir, decodeUriPath(src))
                                        .substringBefore('#')
                                        .lowercase(Locale.US)
                                    out.putIfAbsent(target, currentLabel!!)
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inText) {
                            val t = parser.text?.trim().orEmpty()
                            if (t.isNotEmpty()) currentLabel = t
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        when (parser.name.substringAfter(':').lowercase(Locale.US)) {
                            "text" -> inText = false
                            "navlabel" -> inNavLabel = false
                        }
                    }
                }
                event = parser.next()
            }
        }
        return out
    }

    // --- FB2 Parser ---

    private fun parseFb2(file: File, fallbackTitle: String): ParsedEbookSource? {
        if (!file.exists() || file.length() <= 0L || file.length() > 24L * 1024L * 1024L) {
            return null
        }
        return runCatching {
            val headBytes = ByteArray(256)
            val headRead = FileInputStream(file).use { fis -> fis.read(headBytes) }.coerceAtLeast(0)
            val charset = detectXmlCharset(if (headRead == headBytes.size) headBytes else headBytes.copyOf(headRead))
            BufferedInputStream(FileInputStream(file), 32 * 1024).use { bis ->
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    setInput(InputStreamReader(bis, charset))
                }
            var bookTitle: String? = null
            var firstName = ""
            var lastName = ""
            var inTitleInfo = false
            var inAuthor = false
            var inBody = false
            var currentChapterTitle = StringBuilder()
            var inSectionTitle = false
            var currentParagraph = StringBuilder()
            var inParagraph = false
            var currentTag = ""

            val chapters = ArrayList<EbookChapter>()
            var currentParagraphs = ArrayList<String>()
            var activeTitle = ""

            fun flushChapter() {
                if (currentParagraphs.isNotEmpty()) {
                    chapters.add(
                        EbookChapter(
                            title = activeTitle.ifBlank { "Section ${chapters.size + 1}" },
                            paragraphs = currentParagraphs.toList(),
                        ),
                    )
                    currentParagraphs = ArrayList()
                    activeTitle = ""
                }
            }

            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT) {
                when (event) {
                    XmlPullParser.START_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                        currentTag = tag
                        when (tag) {
                            "title-info" -> inTitleInfo = true
                            "author" -> if (inTitleInfo) inAuthor = true
                            "body" -> inBody = true
                            "section" -> if (inBody && currentParagraphs.isNotEmpty()) flushChapter()
                            "title" -> if (inBody) {
                                inSectionTitle = true
                                currentChapterTitle.setLength(0)
                            }
                            "p", "subtitle", "v", "cite" -> if (inBody && !inSectionTitle) {
                                inParagraph = true
                                currentParagraph.setLength(0)
                            }
                            "empty-line" -> if (inBody) currentParagraphs.add("")
                        }
                    }
                    XmlPullParser.TEXT -> {
                        val text = parser.text.orEmpty()
                        if (inTitleInfo) {
                            val trimmed = text.trim()
                            if (trimmed.isNotEmpty()) {
                                when (currentTag) {
                                    "book-title" -> if (bookTitle == null) bookTitle = trimmed
                                    "first-name" -> if (inAuthor && firstName.isEmpty()) firstName = trimmed
                                    "last-name" -> if (inAuthor && lastName.isEmpty()) lastName = trimmed
                                }
                            }
                        }
                        if (inBody) {
                            if (inSectionTitle) {
                                currentChapterTitle.append(text)
                            } else if (inParagraph) {
                                currentParagraph.append(text)
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.substringAfter(':').lowercase(Locale.US)
                        when (tag) {
                            "title-info" -> inTitleInfo = false
                            "author" -> inAuthor = false
                            "title" -> if (inSectionTitle) {
                                inSectionTitle = false
                                val t = currentChapterTitle.toString().replace(MULTI_SPACE_REGEX, " ").trim()
                                if (t.isNotEmpty()) activeTitle = t
                            }
                            "p", "subtitle", "v", "cite" -> if (inParagraph) {
                                inParagraph = false
                                val p = currentParagraph.toString().replace(MULTI_SPACE_REGEX, " ").trim()
                                if (p.isNotEmpty()) currentParagraphs.add(p)
                            }
                            "section" -> if (inBody) flushChapter()
                            "body" -> {
                                flushChapter()
                                inBody = false
                            }
                        }
                        currentTag = ""
                    }
                }
                event = parser.next()
            }
            flushChapter()
                if (chapters.isEmpty()) return@use null
                val resolvedAuthor = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ")
                ParsedEbookSource(
                    format = "fb2",
                    title = bookTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                    author = resolvedAuthor,
                    chapters = chapters,
                )
            }
        }.getOrNull()
    }

    // --- MOBI / AZW3 (PalmDOC + LZ77) Parser ---

    private fun parseMobiOrAzw3(file: File, fmt: String, fallbackTitle: String): LoadedBookContent {
        return runCatching {
            RandomAccessFile(file, "r").use { raf ->
                if (raf.length() < 128L) {
                    return@use LoadedBookContent.FallbackDownloadOnly(
                        format = fmt,
                        reasonEn = "This ${fmt.uppercase(Locale.US)} file is empty or incomplete.",
                        reasonBn = "এই ${fmt.uppercase(Locale.US)} ফাইলটি অসম্পূর্ণ।",
                    )
                }
                val header = ByteArray(78)
                raf.readFully(header)
                val numRecords = readUInt16BE(header, 76)
                if (numRecords < 2 || numRecords > 25_000) {
                    return@use LoadedBookContent.FallbackDownloadOnly(
                        format = fmt,
                        reasonEn = "This ${fmt.uppercase(Locale.US)} archive cannot be opened directly in-app. Download to view externally.",
                        reasonBn = "এই ${fmt.uppercase(Locale.US)} ফাইলটি অ্যাপে খোলা যায়নি। ডাউনলোড করে অন্য রিডারে পড়ুন।",
                    )
                }
                val offsets = LongArray(numRecords)
                for (i in 0 until numRecords) {
                    val recEntry = ByteArray(8)
                    raf.readFully(recEntry)
                    offsets[i] = readUInt32BE(recEntry, 0)
                }

                val rec0End = offsets[1].coerceAtMost(raf.length())
                val rec0Len = (rec0End - offsets[0]).toInt().coerceAtLeast(16)
                val rec0 = ByteArray(rec0Len)
                raf.seek(offsets[0])
                raf.readFully(rec0)

                val compression = readUInt16BE(rec0, 0)
                val textRecordCount = readUInt16BE(rec0, 8).coerceAtMost(numRecords - 1)
                val encryptionType = if (rec0.size >= 14) readUInt16BE(rec0, 12) else 0
                if (encryptionType != 0) {
                    return@use LoadedBookContent.FallbackDownloadOnly(
                        format = fmt,
                        reasonEn = "DRM-protected ${fmt.uppercase(Locale.US)} files cannot be decrypted in-app. Use Download to save the file.",
                        reasonBn = "DRM-সুরক্ষিত ${fmt.uppercase(Locale.US)} ফাইল অ্যাপে খোলা যায় না। ডাউনলোড করে ব্যবহার করুন।",
                    )
                }
                if (compression != 1 && compression != 2) {
                    return@use LoadedBookContent.FallbackDownloadOnly(
                        format = fmt,
                        reasonEn = "This ${fmt.uppercase(Locale.US)} uses Huffman compression. Download to open in a dedicated reader.",
                        reasonBn = "এই ${fmt.uppercase(Locale.US)} ফাইলটি ডাউনলোড করে আলাদা রিডারে পড়তে হবে।",
                    )
                }

                val textEncoding = if (rec0.size >= 32) readUInt32BE(rec0, 28) else 65001L
                val charset = if (textEncoding == 1252L) Charset.forName("windows-1252") else Charsets.UTF_8

                val fullTitle = if (rec0.size >= 92) {
                    val fullNameOffset = readUInt32BE(rec0, 84).toInt()
                    val fullNameLen = readUInt32BE(rec0, 88).toInt()
                    if (fullNameOffset > 0 && fullNameLen > 0 && fullNameOffset + fullNameLen <= rec0.size) {
                        String(rec0, fullNameOffset, fullNameLen, charset).trim()
                    } else null
                } else null

                val sb = StringBuilder(textRecordCount * 4096)
                for (i in 1..textRecordCount) {
                    val start = offsets[i]
                    val end = if (i + 1 < numRecords) offsets[i + 1] else raf.length()
                    val len = (end - start).toInt()
                    if (len <= 0 || start >= raf.length()) continue
                    val rawRec = ByteArray(len)
                    raf.seek(start)
                    raf.readFully(rawRec)
                    val decodedBytes = if (compression == 2) decompressPalmDocLz77(rawRec) else rawRec
                    sb.append(String(decodedBytes, charset))
                    if (sb.length > 14_000_000) break
                }

                val html = sb.toString()
                val (_, paragraphs) = extractHtmlChapterText(html)
                if (paragraphs.isEmpty()) {
                    return@use LoadedBookContent.FallbackDownloadOnly(
                        format = fmt,
                        reasonEn = "No readable text found inside this ${fmt.uppercase(Locale.US)} file.",
                        reasonBn = "এই ${fmt.uppercase(Locale.US)} ফাইলে পাঠযোগ্য লেখা পাওয়া যায়নি।",
                    )
                }

                val chunkSize = 24
                val chapters = paragraphs.chunked(chunkSize).mapIndexed { idx, slice ->
                    EbookChapter(
                        title = if (idx == 0) (fullTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle) else "Part ${idx + 1}",
                        paragraphs = slice,
                    )
                }
                LoadedBookContent.Reflowable(
                    ParsedEbookSource(
                        format = fmt,
                        title = fullTitle?.takeIf { it.isNotBlank() } ?: fallbackTitle,
                        author = "",
                        chapters = chapters,
                    ),
                )
            }
        }.getOrElse {
            LoadedBookContent.FallbackDownloadOnly(
                format = fmt,
                reasonEn = "Couldn't open this ${fmt.uppercase(Locale.US)} directly. Try downloading it instead.",
                reasonBn = "এই ${fmt.uppercase(Locale.US)} ফাইলটি খোলা যায়নি। ডাউনলোড করে দেখুন।",
            )
        }
    }

    private fun decompressPalmDocLz77(src: ByteArray): ByteArray {
        val out = java.io.ByteArrayOutputStream(src.size * 2)
        var i = 0
        while (i < src.size) {
            val c = src[i].toInt() and 0xFF
            i++
            when {
                c == 0 -> out.write(0)
                c in 1..8 -> {
                    val count = c.coerceAtMost(src.size - i)
                    if (count > 0) {
                        out.write(src, i, count)
                        i += count
                    }
                }
                c <= 0x7F -> out.write(c)
                c >= 0xC0 -> {
                    out.write(' '.code)
                    out.write(c xor 0x80)
                }
                else -> {
                    if (i >= src.size) break
                    val next = src[i].toInt() and 0xFF
                    i++
                    val pair = (c shl 8) or next
                    val distance = (pair ushr 3) and 0x07FF
                    val length = (pair and 0x07) + 3
                    val current = out.toByteArray()
                    val base = current.size - distance
                    if (distance > 0 && base >= 0) {
                        for (k in 0 until length) {
                            val idx = base + (k % distance)
                            if (idx in current.indices) {
                                out.write(current[idx].toInt())
                            }
                        }
                    }
                }
            }
        }
        return out.toByteArray()
    }

    // --- CBZ Comic Parser ---

    private fun parseCbz(file: File, fallbackTitle: String): ParsedCbzDocument? {
        return runCatching {
            ZipFile(file).use { zip ->
                val names = ArrayList<String>()
                val entries = zip.entries()
                while (entries.hasMoreElements()) {
                    val e = entries.nextElement()
                    if (e.isDirectory) continue
                    val low = e.name.lowercase(Locale.US)
                    if (low.startsWith("__macosx/")) continue
                    if (low.endsWith(".jpg") || low.endsWith(".jpeg") ||
                        low.endsWith(".png") || low.endsWith(".webp") ||
                        low.endsWith(".gif") || low.endsWith(".bmp")
                    ) {
                        names.add(e.name)
                    }
                }
                if (names.isEmpty()) return@use null
                names.sortWith(::compareNaturalPaths)
                ParsedCbzDocument(title = fallbackTitle, entryNames = names)
            }
        }.getOrNull()
    }

    private fun extractCbzMetadataAndCover(
        file: File,
        coverTargetFile: File,
    ): Pair<EbookAutoMetadata, Bitmap?> {
        val parsed = parseCbz(file, file.nameWithoutExtension) ?: return EbookAutoMetadata() to null
        val firstEntry = parsed.entryNames.firstOrNull() ?: return EbookAutoMetadata(estimatedPages = parsed.entryNames.size) to null
        val bmp = decodeCbzPageBitmap(file, firstEntry, targetWidthPx = 480)
        if (bmp != null) {
            runCatching {
                FileOutputStream(coverTargetFile).use { fos ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                }
            }
        }
        return EbookAutoMetadata(estimatedPages = parsed.entryNames.size) to bmp
    }

    // --- Helpers ---

    private fun extractHtmlChapterText(rawHtml: String): Pair<String?, List<String>> {
        val titleMatch = Regex("""(?is)<(?:title|h1|h2)[^>]*>(.*?)</(?:title|h1|h2)>""").find(rawHtml)
        val extractedTitle = titleMatch?.groupValues?.getOrNull(1)
            ?.let { ALL_TAGS_REGEX.replace(it, "") }
            ?.let(::decodeHtmlEntities)
            ?.replace(MULTI_SPACE_REGEX, " ")
            ?.trim()
            ?.takeIf { it.isNotBlank() && it.length <= 140 }

        val cleaned = STRIP_STYLE_SCRIPT_REGEX.replace(rawHtml, "\n")
        val withNewlines = BLOCK_TAGS_REGEX.replace(cleaned, "\n")
        val stripped = ALL_TAGS_REGEX.replace(withNewlines, "")
        val decoded = decodeHtmlEntities(stripped)
        val normalized = MULTI_NL_REGEX.replace(decoded.replace("\r\n", "\n").replace('\r', '\n'), "\n\n")
        val paragraphs = normalized.lines()
            .map { MULTI_SPACE_REGEX.replace(it, " ").trim() }
            .filter { it.isNotEmpty() }
        return extractedTitle to paragraphs
    }

    private fun decodeHtmlEntities(input: String): String {
        val named = input
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&mdash;", "—")
            .replace("&ndash;", "–")
            .replace("&hellip;", "…")
            .replace("&lsquo;", "‘")
            .replace("&rsquo;", "’")
            .replace("&ldquo;", "“")
            .replace("&rdquo;", "”")
        return HTML_NUM_ENTITY_REGEX.replace(named) { m ->
            val raw = m.groupValues[1]
            val cp = if (raw.startsWith("x", ignoreCase = true)) {
                raw.drop(1).toIntOrNull(16)
            } else {
                raw.toIntOrNull(10)
            }
            if (cp != null && cp in 9..0x10FFFF) {
                String(Character.toChars(cp))
            } else {
                m.value
            }
        }
    }

    private fun splitLongParagraph(para: String, budget: Int, out: MutableList<String>) {
        var cursor = 0
        while (cursor < para.length) {
            val end = (cursor + budget).coerceAtMost(para.length)
            if (end == para.length) {
                out.add(para.substring(cursor).trim())
                break
            }
            val breakAt = para.lastIndexOf(' ', end).takeIf { it > cursor + (budget / 3) } ?: end
            out.add(para.substring(cursor, breakAt).trim())
            cursor = if (breakAt == end) end else breakAt + 1
        }
    }

    internal fun readBoundedZipEntryBytes(
        zip: ZipFile,
        entry: ZipEntry,
        maxBytes: Int,
    ): ByteArray? {
        if (entry.isDirectory || entry.size > maxBytes.toLong()) return null
        return runCatching {
            zip.getInputStream(entry).use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return@runCatching null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        }.getOrNull()
    }

    private fun readBoundedZipEntryText(
        zip: ZipFile,
        entry: ZipEntry,
        maxBytes: Int,
    ): String? {
        val bytes = readBoundedZipEntryBytes(zip, entry, maxBytes) ?: return null
        return String(bytes, Charsets.UTF_8)
    }

    private fun decodeScaledBitmapFromBytes(
        bytes: ByteArray,
        targetWidthPx: Int,
    ): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
            var sample = 1
            if (bounds.outWidth > targetWidthPx && targetWidthPx > 0) {
                while (bounds.outWidth / (sample * 2) >= targetWidthPx) {
                    sample *= 2
                }
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample.coerceAtLeast(1)
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        } catch (_: OutOfMemoryError) {
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeScaledBitmapFromZipEntry(
        zip: ZipFile,
        entry: ZipEntry,
        targetWidthPx: Int,
    ): Bitmap? {
        val bytes = readBoundedZipEntryBytes(zip, entry, MAX_ZIP_IMAGE_BYTES) ?: return null
        return decodeScaledBitmapFromBytes(bytes, targetWidthPx)
    }

    private const val MAX_ZIP_IMAGE_BYTES = 24 * 1024 * 1024
    private const val MAX_ZIP_TEXT_BYTES = 8 * 1024 * 1024

    private fun findZipEntryCaseInsensitive(zip: ZipFile, path: String): ZipEntry? {
        val normalized = path.trimStart('/')
        zip.getEntry(normalized)?.let { return it }
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val e = entries.nextElement()
            if (e.name.equals(normalized, ignoreCase = true)) return e
        }
        return null
    }

    private fun resolveZipRelativePath(baseDir: String, relativeHref: String): String {
        val cleanHref = relativeHref.substringBefore('#').substringBefore('?').trimStart('/')
        val combined = if (baseDir.isBlank()) cleanHref else "$baseDir/$cleanHref"
        val stack = ArrayList<String>()
        for (seg in combined.split('/')) {
            when (seg) {
                "", "." -> Unit
                ".." -> if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex)
                else -> stack.add(seg)
            }
        }
        return stack.joinToString("/")
    }

    private fun decodeUriPath(raw: String): String {
        return runCatching { java.net.URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    }

    private fun detectXmlCharset(bytes: ByteArray): Charset {
        val head = String(bytes, 0, minOf(bytes.size, 256), Charsets.ISO_8859_1).lowercase(Locale.US)
        val match = Regex("""encoding=["']([a-z0-9\-_]+)["']""").find(head)?.groupValues?.getOrNull(1)
        return match?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
    }

    private fun readUInt16BE(buf: ByteArray, offset: Int): Int =
        ((buf[offset].toInt() and 0xFF) shl 8) or (buf[offset + 1].toInt() and 0xFF)

    private fun readUInt32BE(buf: ByteArray, offset: Int): Long =
        ((buf[offset].toLong() and 0xFFL) shl 24) or
            ((buf[offset + 1].toLong() and 0xFFL) shl 16) or
            ((buf[offset + 2].toLong() and 0xFFL) shl 8) or
            (buf[offset + 3].toLong() and 0xFFL)

    private fun compareNaturalPaths(a: String, b: String): Int {
        val ta = NATURAL_TOKEN_REGEX.findAll(a.lowercase(Locale.US)).map { it.value }.toList()
        val tb = NATURAL_TOKEN_REGEX.findAll(b.lowercase(Locale.US)).map { it.value }.toList()
        val len = minOf(ta.size, tb.size)
        for (i in 0 until len) {
            val pa = ta[i]
            val pb = tb[i]
            if (pa == pb) continue
            val na = pa.toLongOrNull()
            val nb = pb.toLongOrNull()
            if (na != null && nb != null) {
                val cmp = na.compareTo(nb)
                if (cmp != 0) return cmp
            }
            return pa.compareTo(pb)
        }
        return ta.size.compareTo(tb.size)
    }

    fun budgetForFontSize(fontSizeSp: Float): Int {
        val scale = 17f / fontSizeSp.coerceIn(13f, 26f)
        return (1350f * scale * scale).roundToInt().coerceIn(580, 2400)
    }
}
