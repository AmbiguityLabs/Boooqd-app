package com.example.openshelf.data

import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.Category
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Exact Kotlin port of `hydrateBookRecord`, `normalizeTagName`, `toTagSlug`,
 * and legacy category filters from BookvoidBd `src/api/supabase.ts`.
 */
object BookHydration {
    private val LEGACY_LOCAL_CATEGORY_SLUGS = setOf(
        "literature", "novel", "poetry", "religion", "history", "science", "education",
        "biography", "general-knowledge", "others", "class-books", "class-primary",
        "class-6-8", "class-9-10", "class-11-12", "university", "admission",
        "admission-medical", "admission-engineering", "admission-university",
        "admission-guccho", "job-prep", "bcs", "bank-job", "primary-teacher",
    )

    private val LEGACY_LOCAL_CATEGORY_NAMES = setOf(
        "সাহিত্য", "উপন্যাস", "কবিতা", "ধর্ম", "ইতিহাস", "বিজ্ঞান", "শিক্ষা",
        "জীবনী", "সাধারণ জ্ঞান", "অন্যান্য", "শ্রেণিভিত্তিক বই",
        "প্রাথমিক (১ম–৫ম)", "৬ষ্ঠ–৮ম শ্রেণি", "নবম–দশম (এসএসসি)",
        "একাদশ–দ্বাদশ (এইচএসসি)", "অনার্স / বিশ্ববিদ্যালয়", "মেডিকেল ভর্তি",
        "ইঞ্জিনিয়ারিং ভর্তি", "বিশ্ববিদ্যালয় ভর্তি", "গুচ্ছ ভর্তি",
        "ভর্তি প্রস্তুতি", "চাকরি ও প্রতিযোগিতা", "বিসিএস", "ব্যাংক চাকরি",
        "প্রাথমিক শিক্ষক নিয়োগ",
    )

    private val LEGACY_LOCAL_TAG_SLUGS = setOf(
        "bangla", "english", "math", "physics", "chemistry", "biology", "ict",
        "history", "geography", "general-knowledge", "higher-math", "question-bank",
        "textbook", "guide", "suggestion", "model-test", "previous-questions",
    )

    fun isLegacyLocalCategoryName(name: String?): Boolean {
        val clean = name?.trim().orEmpty()
        return clean.isNotEmpty() && LEGACY_LOCAL_CATEGORY_NAMES.contains(clean)
    }

    fun isLegacyLocalCategory(cat: Category): Boolean {
        val slug = cat.slug.trim().lowercase(Locale.US)
        val kind = cat.kind.trim().lowercase(Locale.US)
        if (kind == "level" || kind == "admission" || kind == "exam") return true
        if (slug.isNotEmpty() && LEGACY_LOCAL_CATEGORY_SLUGS.contains(slug)) return true
        return isLegacyLocalCategoryName(cat.name)
    }

    fun isLegacyLocalTagSlug(slug: String): Boolean =
        LEGACY_LOCAL_TAG_SLUGS.contains(slug.trim().lowercase(Locale.US))

    fun normalizeTagName(raw: String): String =
        raw.trim().removePrefix("#").replace(Regex("\\s+"), " ").take(32)

    fun toTagSlug(raw: String): String {
        val clean = normalizeTagName(raw).lowercase(Locale.US)
        val ascii = clean
            .replace(Regex("[^a-z0-9\\s-]"), "")
            .trim()
            .replace(Regex("\\s+"), "-")
            .replace(Regex("-+"), "-")
            .take(40)
        if (ascii.isNotEmpty()) return ascii
        var hash = 0
        for (ch in clean) {
            hash = ((hash shl 5) - hash + ch.code)
        }
        return "tag-${kotlin.math.abs(hash).toString(36)}"
    }

    fun sanitizeFilterQuery(q: String): String =
        q.trim().replace(Regex("[%,()\\\\*'\"`]"), " ").replace(Regex("\\s+"), " ").trim()

    fun parseAndHydrateBook(obj: JSONObject): Book {
        val id = obj.optCleanString("id")
        val rawDesc = obj.optNullableString("description")
        val stripped = BookArchiveMetaCodec.stripBookArchiveMetaTag(rawDesc)
        val meta = stripped.embeddedMeta

        val rawCategory = obj.optCleanString("category")
        val cleanCategory = if (rawCategory.isNotEmpty() && !isLegacyLocalCategoryName(rawCategory)) {
            rawCategory
        } else {
            ""
        }

        val rawTags = obj.optJSONArray("tags")?.toStringList().orEmpty()
            .map(::normalizeTagName)
            .filter { it.isNotEmpty() }
            .distinct()
            .take(8)
        val mergedTags = rawTags.ifEmpty { meta?.tags ?: emptyList() }

        val pubDate = obj.optNullableString("published_date") ?: meta?.publishedDate
        val pubYear = obj.optIntNullable("published_year")
            ?: meta?.publishedYear
            ?: pubDate?.takeIf { it.length >= 4 && it.take(4).all(Char::isDigit) }?.take(4)?.toIntOrNull()

        return Book(
            id = id,
            title = obj.optCleanString("title", "Untitled"),
            author = obj.optCleanString("author", "Unknown"),
            category = cleanCategory,
            description = stripped.cleanDescription,
            language = obj.optCleanString("language", "bn"),
            pages = obj.optIntNullable("pages"),
            sizeBytes = obj.optLongOrZero("size_bytes"),
            fileUrl = obj.optCleanString("file_url"),
            coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(obj.optNullableString("cover_url")),
            isFeatured = obj.optBooleanOrFalse("is_featured"),
            viewCount = obj.optIntNullable("view_count") ?: 0,
            downloadCount = obj.optIntNullable("download_count") ?: 0,
            likeCount = obj.optIntNullable("like_count") ?: 0,
            bookmarkCount = obj.optIntNullable("bookmark_count") ?: 0,
            ratingCount = obj.optIntNullable("rating_count") ?: 0,
            ratingAvg = obj.optDoubleOrZero("rating_avg"),
            publishedYear = pubYear,
            publishedDate = pubDate,
            editionNumber = obj.optIntNullable("edition_number") ?: meta?.editionNumber,
            editionLabel = obj.optNullableString("edition_label") ?: meta?.editionLabel,
            parentBookId = obj.optNullableString("parent_book_id") ?: meta?.parentBookId,
            workGroupId = obj.optNullableString("work_group_id") ?: meta?.workGroupId,
            tags = mergedTags,
            authorAvatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(
                obj.optNullableString("author_avatar_url") ?: meta?.authorAvatarUrl,
            ),
            createdAt = obj.optCleanString("created_at"),
            uploaderId = obj.optNullableString("uploader_id"),
            status = obj.optCleanString("status", "approved"),
            isPrivate = obj.optBooleanOrFalse("is_private"),
            rejectionReason = obj.optNullableString("reject_reason"),
            slug = obj.optNullableString("slug") ?: meta?.slug ?: id,
            categoryId = obj.optIntNullable("category_id"),
            sha256 = obj.optNullableString("sha256"),
            approvedAt = obj.optNullableString("approved_at"),
        )
    }

    fun parseBookList(rawJson: String): List<Book> {
        if (rawJson.isBlank()) return emptyList()
        val arr = JSONArray(rawJson)
        val out = ArrayList<Book>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val book = parseAndHydrateBook(obj)
            if (book.id.isNotEmpty()) out.add(book)
        }
        return out
    }
}
