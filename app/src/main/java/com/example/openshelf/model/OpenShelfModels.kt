package com.example.openshelf.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.util.Locale

enum class AppLang { BN, EN }
enum class AppLangSetting { SYSTEM, EN, BN }

fun resolveAppLang(
    setting: AppLangSetting,
    systemLanguageCode: String = Locale.getDefault().language,
): AppLang = when (setting) {
    AppLangSetting.EN -> AppLang.EN
    AppLangSetting.BN -> AppLang.BN
    AppLangSetting.SYSTEM -> if (systemLanguageCode.trim().equals("bn", ignoreCase = true)) {
        AppLang.BN
    } else {
        AppLang.EN
    }
}

enum class AppThemeSetting { SYSTEM, LIGHT, DARK }
enum class BrandPalette { EVERGREEN, COBALT, INDIGO, PLUM, CRIMSON, AMBER, ROSE, EMERALD }
enum class ColorTone { NEUTRAL, TINTED, VIVID }
enum class ReaderTheme { PAPER, SEPIA, SLATE, DARK }
enum class LegalDocKind { PRIVACY, DMCA, TERMS }

enum class HeroFeedMode { MIXED, TRENDING, NEWEST }
enum class FeedLangFilter { ALL, BN, EN }
enum class HomeFeedSectionId { HERO_POSTER, TOP_TEN, CONTINUE_READING }
enum class ExploreFeedSectionId { NEWLY_ADDED, REQUESTS, TOPICS, BOOKLISTS, AUTHORS, TOP_USERS, BOOKSHELF_FEED }
enum class LibraryFeedId(val legacyIndex: Int) {
    BOOKLISTS(0),
    READING(1),
    BOOKMARKS(2),
    HISTORY(3),
    UPLOADS(4),
    DOWNLOADS(5),
}

enum class MenuShortcutId {
    HOME,
    BROWSE,
    UPLOAD,
    LIBRARY,
    SEARCH,
    EXPLORE_ALL,
    BOOKLISTS,
    REQUESTS,
    AUTHORS,
    PROFILE,
    SETTINGS,
    MOOD,
    NOTIFICATIONS,
    CONTINUE_READING,
    APPEARANCE_THEMES,
    TOGGLE_THEME,
}

@Immutable
data class FeedPreferences(
    val heroMode: HeroFeedMode = HeroFeedMode.MIXED,
    val showHomeAnnouncements: Boolean = true,
    val homeOrder: List<HomeFeedSectionId> = HomeFeedSectionId.entries,
    val homeHidden: Set<HomeFeedSectionId> = emptySet(),
    val exploreOrder: List<ExploreFeedSectionId> = ExploreFeedSectionId.entries,
    val exploreHidden: Set<ExploreFeedSectionId> = emptySet(),
    val libraryOrder: List<LibraryFeedId> = LibraryFeedId.entries,
    val libraryHidden: Set<LibraryFeedId> = emptySet(),
    val menuOrder: List<MenuShortcutId> = MenuShortcutId.entries,
    val menuHidden: Set<MenuShortcutId> = setOf(MenuShortcutId.CONTINUE_READING, MenuShortcutId.TOGGLE_THEME),
    val feedLangFilter: FeedLangFilter = FeedLangFilter.ALL,
    val defaultBrowseSort: BookSort = BookSort.POPULAR,
    val preferredCategories: Set<String> = emptySet(),
) {
    val visibleHomeSections: List<HomeFeedSectionId>
        get() = homeOrder.filterNot { it in homeHidden }.ifEmpty { listOf(homeOrder.firstOrNull() ?: HomeFeedSectionId.HERO_POSTER) }

    val visibleExploreSections: List<ExploreFeedSectionId>
        get() = exploreOrder.filterNot { it in exploreHidden }.ifEmpty { listOf(exploreOrder.firstOrNull() ?: ExploreFeedSectionId.BOOKSHELF_FEED) }

    val visibleLibraryFeeds: List<LibraryFeedId>
        get() = libraryOrder.filterNot { it in libraryHidden }.ifEmpty { listOf(libraryOrder.firstOrNull() ?: LibraryFeedId.BOOKLISTS) }

    val defaultLibraryFeed: LibraryFeedId
        get() = visibleLibraryFeeds.first()

    val visibleMenuShortcuts: List<MenuShortcutId>
        get() = menuOrder.filterNot { it in menuHidden }.ifEmpty { listOf(MenuShortcutId.SETTINGS) }

    companion object {
        fun <T : Enum<T>> normalizeOrder(raw: List<T>, all: List<T>): List<T> {
            val seen = LinkedHashSet<T>()
            raw.forEach { if (it in all) seen.add(it) }
            all.forEach { seen.add(it) }
            return seen.toList()
        }

        fun <T : Enum<T>> normalizeHidden(raw: Set<T>, order: List<T>): Set<T> {
            val filtered = raw.filter { it in order }.toMutableSet()
            if (filtered.size >= order.size && order.isNotEmpty()) {
                filtered.remove(order.first())
            }
            return filtered
        }
    }
}

enum class PdfViewMode { CONTINUOUS, SINGLE, SPREAD }
enum class PdfFitMode { FIT_WIDTH, FIT_PAGE }
enum class PdfInvertMode { OFF, SMART, CLASSIC }

enum class PdfMarkupTool {
    SCROLL,
    PEN,
    FOUNTAIN,
    PENCIL,
    MARKER,
    CRAYON,
    HIGHLIGHT_BOX,
    ERASER,
    LASSO,
    LINE,
    ARROW,
    RECT,
    CIRCLE,
    TRIANGLE,
    TEXT_BOX,
    STICKY,
    SIGNATURE,
    LASER,
    SPOTLIGHT,
}

enum class NotebookPaperStyle { RULED, CORNELL, GRID, DOTS, BLANK }
enum class NotebookPaperTint { AUTO, WHITE, CREAM, PARCHMENT, SLATE, NIGHT }
enum class NotebookFontScale(val label: String, val scale: Float) {
    S("S", 0.86f),
    M("M", 1.0f),
    L("L", 1.18f),
    XL("XL", 1.38f),
}

enum class InkPenStyle { PEN, FOUNTAIN, MARKER, PENCIL, CRAYON }
enum class MarkShapeKind { LINE, ARROW, RECT, CIRCLE, TRIANGLE }
enum class PageMarkKind { INK, SHAPE, HIGHLIGHT_RECT, TEXT, STICKY, SIGNATURE }

@Immutable
data class PageMarkPoint(
    val x: Float,
    val y: Float,
)

@Immutable
data class PageMarkRect(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
)

@Immutable
data class PageMark(
    val id: String,
    val pageIndex: Int, // 0-based
    val scope: String = "reader", // "reader" | "notebook"
    val kind: PageMarkKind,
    val colorArgb: Long = 0xFF0F172A,
    val opacity: Float = 1f,
    val strokeWidth: Float = 0.004f, // normalized width on PDF (or ~3f..16f ratio * 0.001f)
    val penStyle: InkPenStyle = InkPenStyle.PEN,
    val points: List<PageMarkPoint> = emptyList(),
    val rect: PageMarkRect? = null,
    val shapeKind: MarkShapeKind? = null,
    val filled: Boolean = false,
    val text: String? = null,
    val bold: Boolean = false,
    val italic: Boolean = false,
    val keyCard: Boolean = false,
    val isChecklist: Boolean = false,
    val fontSizeSp: Float = 14f,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class PdfOutlineEntry(
    val title: String,
    val pageIndex: Int,
    val level: Int = 0,
)

@Immutable
data class PdfSearchHit(
    val pageIndex: Int,
    val matchCount: Int,
    val snippet: String,
)

@Immutable
data class NotebookWorkspacePrefs(
    val paperStyle: NotebookPaperStyle = NotebookPaperStyle.RULED,
    val paperTint: NotebookPaperTint = NotebookPaperTint.AUTO,
    val fontScale: NotebookFontScale = NotebookFontScale.M,
    val highContrast: Boolean = false,
    val stylusOnly: Boolean = false,
    val smartShapes: Boolean = true,
    val sheetHeightFraction: Float = 0.56f,
    val customPaletteArgb: List<Long> = emptyList(),
)

@Immutable
data class BookReaderAnnotations(
    val bookId: String,
    val marks: List<PageMark> = emptyList(),
    val extraPages: Int = 0,
    val bookmarkedPages: Set<Int> = emptySet(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class MoodPreset(
    val id: String,
    val palette: BrandPalette,
    val recommendedTone: ColorTone,
    val lightSwatch: Color,
    val darkSwatch: Color,
    val labelEn: String,
    val labelBn: String,
)

// Exact 8 Mood Presets from BookvoidBd `src/context/ThemeContext.tsx`
val BOOOQD_MOOD_PRESETS: List<MoodPreset> = listOf(
    MoodPreset("calm", BrandPalette.EVERGREEN, ColorTone.TINTED, Color(0xFF0F5E54), Color(0xFF3CB3A3), "Calm", "শান্ত"),
    MoodPreset("focused", BrandPalette.COBALT, ColorTone.TINTED, Color(0xFF0369A1), Color(0xFF38BDF8), "Focused", "মনোযোগী"),
    MoodPreset("curious", BrandPalette.INDIGO, ColorTone.TINTED, Color(0xFF364FC7), Color(0xFF748FFC), "Curious", "কৌতূহলী"),
    MoodPreset("inspired", BrandPalette.PLUM, ColorTone.TINTED, Color(0xFF6D28D9), Color(0xFFA78BFA), "Inspired", "সৃজনশীল"),
    MoodPreset("warm", BrandPalette.AMBER, ColorTone.TINTED, Color(0xFFB45309), Color(0xFFF59E0B), "Warm & Cozy", "উষ্ণ ও আনন্দিত"),
    MoodPreset("energetic", BrandPalette.CRIMSON, ColorTone.VIVID, Color(0xFF9F1239), Color(0xFFFB7185), "Energetic", "উজ্জীবিত"),
    MoodPreset("nostalgic", BrandPalette.ROSE, ColorTone.TINTED, Color(0xFFBE185D), Color(0xFFF472B6), "Nostalgic", "স্মৃতিকাতর"),
    MoodPreset("grounded", BrandPalette.EMERALD, ColorTone.TINTED, Color(0xFF15803D), Color(0xFF4ADE80), "Grounded", "স্থির ও সতেজ"),
)

enum class BookSort(val apiOrder: String) {
    POPULAR("download_count.desc,view_count.desc"),
    NEWEST("created_at.desc"),
    TOP_RATED("rating_avg.desc,rating_count.desc"),
    MOST_VIEWED("view_count.desc"),
}

@Immutable
data class Book(
    val id: String,
    val title: String,
    val author: String,
    val category: String,
    val description: String? = null,
    val language: String = "bn",
    val pages: Int? = null,
    val sizeBytes: Long = 0L,
    val fileUrl: String = "",
    val coverUrl: String? = null,
    val isFeatured: Boolean = false,
    val viewCount: Int = 0,
    val downloadCount: Int = 0,
    val likeCount: Int = 0,
    val bookmarkCount: Int = 0,
    val ratingCount: Int = 0,
    val ratingAvg: Double = 0.0,
    val publishedYear: Int? = null,
    val editionLabel: String? = null,
    val authorAvatarUrl: String? = null,
    val createdAt: String = "",
    val uploaderId: String? = null,
    val status: String = "approved",
    val isPrivate: Boolean = false,
    val rejectionReason: String? = null,
    val localFilePath: String? = null,
)

@Immutable
data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val description: String? = null,
    val sortOrder: Int = 0,
)

@Immutable
data class BookTag(
    val id: Long = 0L,
    val slug: String,
    val name: String,
    val kind: String = "general",
)

@Immutable
data class BookCollection(
    val id: String,
    val name: String,
    val description: String? = null,
    val kind: String = "somogro",
    val authorFocus: String? = null,
    val accentTone: String = "evergreen",
    val coverUrl: String? = null,
    val isPublic: Boolean = true,
    val isLocal: Boolean = false,
    val bookIds: List<String> = emptyList(),
    val previewCovers: List<String?> = emptyList(),
    val bookCount: Int = 0,
)

object BooklistAssignmentLogic {
    const val MAX_PREVIEW_COVERS = 8

    fun booksInAnyListIds(collections: List<BookCollection>): Set<String> {
        if (collections.isEmpty()) return emptySet()
        val ids = HashSet<String>()
        for (col in collections) {
            ids.addAll(col.bookIds)
        }
        return ids
    }

    fun isBookNewToLists(bookId: String, collections: List<BookCollection>): Boolean {
        val cleanId = bookId.trim()
        if (cleanId.isEmpty()) return false
        return collections.none { col -> col.bookIds.contains(cleanId) }
    }

    fun buildPreviewCovers(
        bookIds: List<String>,
        coverLookup: Map<String, String?> = emptyMap(),
        fallbackExistingCovers: List<String?> = emptyList(),
        removedUrls: Set<String> = emptySet(),
    ): List<String> {
        val ordered = LinkedHashSet<String>()
        for (id in bookIds) {
            val url = coverLookup[id]?.trim()
            if (!url.isNullOrEmpty() && !removedUrls.contains(url)) {
                ordered.add(url)
                if (ordered.size >= MAX_PREVIEW_COVERS) return ordered.toList()
            }
        }
        for (raw in fallbackExistingCovers) {
            val url = raw?.trim()
            if (!url.isNullOrEmpty() && !removedUrls.contains(url)) {
                ordered.add(url)
                if (ordered.size >= MAX_PREVIEW_COVERS) return ordered.toList()
            }
        }
        return ordered.toList()
    }

    fun toggleBooksInCollection(
        collection: BookCollection,
        books: List<Book>,
        coverLookup: Map<String, String?> = emptyMap(),
    ): Pair<BookCollection, Boolean> {
        val distinctBooks = books.distinctBy { it.id }
        if (distinctBooks.isEmpty()) return collection to false

        val targetIds = distinctBooks.map { it.id }
        val targetIdSet = targetIds.toSet()
        val allPresent = targetIds.all { collection.bookIds.contains(it) }

        val mergedLookup = LinkedHashMap<String, String?>(coverLookup.size + distinctBooks.size)
        mergedLookup.putAll(coverLookup)
        for (b in distinctBooks) {
            if (!b.coverUrl.isNullOrBlank()) {
                mergedLookup[b.id] = b.coverUrl
            }
        }

        return if (allPresent) {
            val newIds = collection.bookIds.filterNot { it in targetIdSet }
            val removedUrls = distinctBooks
                .mapNotNull { it.coverUrl?.trim()?.takeIf(String::isNotEmpty) }
                .filter { url -> newIds.none { remainingId -> mergedLookup[remainingId]?.trim() == url } }
                .toSet()
            val updatedCovers = buildPreviewCovers(
                bookIds = newIds,
                coverLookup = mergedLookup,
                fallbackExistingCovers = collection.previewCovers,
                removedUrls = removedUrls,
            )
            collection.copy(
                bookIds = newIds,
                bookCount = newIds.size,
                previewCovers = updatedCovers,
            ) to false
        } else {
            val newIds = (collection.bookIds + targetIds).distinct()
            val updatedCovers = buildPreviewCovers(
                bookIds = newIds,
                coverLookup = mergedLookup,
                fallbackExistingCovers = collection.previewCovers,
            )
            collection.copy(
                bookIds = newIds,
                bookCount = newIds.size,
                previewCovers = updatedCovers,
            ) to true
        }
    }

    fun assignBooksToMultipleCollections(
        collections: List<BookCollection>,
        books: List<Book>,
        selectedCollectionIds: Set<String>,
        coverLookup: Map<String, String?> = emptyMap(),
    ): List<BookCollection> {
        val distinctBooks = books.distinctBy { it.id }
        if (distinctBooks.isEmpty() || selectedCollectionIds.isEmpty()) return collections
        val targetIds = distinctBooks.map { it.id }
        val mergedLookup = LinkedHashMap<String, String?>(coverLookup.size + distinctBooks.size)
        mergedLookup.putAll(coverLookup)
        for (b in distinctBooks) {
            if (!b.coverUrl.isNullOrBlank()) {
                mergedLookup[b.id] = b.coverUrl
            }
        }
        return collections.map { col ->
            if (col.id in selectedCollectionIds) {
                val newIds = (col.bookIds + targetIds).distinct()
                val updatedCovers = buildPreviewCovers(
                    bookIds = newIds,
                    coverLookup = mergedLookup,
                    fallbackExistingCovers = col.previewCovers,
                )
                col.copy(
                    bookIds = newIds,
                    bookCount = newIds.size,
                    previewCovers = updatedCovers,
                )
            } else {
                col
            }
        }
    }

    data class PagedItems<T>(
        val items: List<T>,
        val page: Int,
        val totalPages: Int,
        val totalCount: Int,
    )

    fun <T> paginate(
        items: List<T>,
        page: Int,
        pageSize: Int,
    ): PagedItems<T> {
        val safePageSize = pageSize.coerceAtLeast(1)
        if (items.isEmpty()) {
            return PagedItems(
                items = emptyList(),
                page = 0,
                totalPages = 1,
                totalCount = 0,
            )
        }
        val totalPages = ((items.size + safePageSize - 1) / safePageSize).coerceAtLeast(1)
        val clampedPage = page.coerceIn(0, totalPages - 1)
        val from = clampedPage * safePageSize
        val to = minOf(from + safePageSize, items.size)
        return PagedItems(
            items = items.subList(from, to),
            page = clampedPage,
            totalPages = totalPages,
            totalCount = items.size,
        )
    }

    fun resolveTopBookPreviews(
        collection: BookCollection,
        booksById: Map<String, Book>,
        limit: Int = 3,
    ): List<Book> {
        val safeLimit = limit.coerceAtLeast(1)
        if (collection.bookIds.isNotEmpty()) {
            return collection.bookIds
                .distinct()
                .take(safeLimit)
                .mapIndexed { idx, bookId ->
                    booksById[bookId] ?: Book(
                        id = bookId,
                        title = "",
                        author = "",
                        category = "",
                        coverUrl = collection.previewCovers.getOrNull(idx),
                    )
                }
        }
        return collection.previewCovers
            .filterNotNull()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(safeLimit)
            .mapIndexed { idx, cover ->
                Book(
                    id = "preview_${collection.id}_$idx",
                    title = "",
                    author = "",
                    category = "",
                    coverUrl = cover,
                )
            }
    }

    fun reorderBookIds(
        bookIds: List<String>,
        fromIndex: Int,
        toIndex: Int,
    ): List<String> {
        if (bookIds.size <= 1) return bookIds
        if (fromIndex !in bookIds.indices || toIndex !in bookIds.indices || fromIndex == toIndex) {
            return bookIds
        }
        val mutable = bookIds.toMutableList()
        val moved = mutable.removeAt(fromIndex)
        mutable.add(toIndex, moved)
        return mutable
    }
}

@Immutable
data class AuthorSummary(
    val name: String,
    val avatarUrl: String?,
    val bookCount: Int,
    val totalDownloads: Int,
    val totalViews: Int,
    val avgRating: Double,
    val categories: List<String>,
    val previewCovers: List<String?>,
)

@Immutable
data class CreatedAuthorEntry(
    val name: String,
    val avatarUrl: String? = null,
    val bookCount: Int = 0,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class CreatedAuthorWithBooks(
    val name: String,
    val avatarUrl: String?,
    val books: List<Book>,
)

@Immutable
data class TopUserSummary(
    val id: String,
    val displayName: String,
    val username: String? = null,
    val avatarUrl: String? = null,
    val bio: String? = null,
    val role: String = "reader",
    val bookCount: Int = 0,
    val totalDownloads: Int = 0,
    val totalViews: Int = 0,
    val totalLikes: Int = 0,
    val avgRating: Double = 0.0,
) {
    val impactScore: Int
        get() = (bookCount * 120) + (totalDownloads * 2) + (totalViews / 4) + (totalLikes * 5)
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    COMPLETED,
    FAILED,
}

@Immutable
data class BookDownloadRecord(
    val book: Book,
    val status: DownloadStatus = DownloadStatus.QUEUED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val localFilePath: String? = null,
    val partFilePath: String? = null,
    val errorMessage: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
) {
    val progressFraction: Float
        get() = when {
            status == DownloadStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

enum class ShowcaseSection {
    TOP_TEN,
    BOOKS,
    BOOKLISTS,
}

@Immutable
data class AuthorShowcasePrefs(
    val sectionOrder: List<ShowcaseSection> = listOf(
        ShowcaseSection.TOP_TEN,
        ShowcaseSection.BOOKS,
        ShowcaseSection.BOOKLISTS,
    ),
    val top10BookIds: List<String> = emptyList(),
    val customTagline: String = "",
)

enum class BooklistCandidateSource {
    HISTORY,
    ACTIVITY,
    CATALOG,
}

@Immutable
data class BooklistSearchCandidate(
    val book: Book,
    val sources: Set<BooklistCandidateSource>,
)

@Immutable
data class BookRequest(
    val id: String,
    val title: String,
    val author: String,
    val categoryId: Int? = null,
    val note: String? = null,
    val status: String = "open",
    val fulfilledBookId: String? = null,
    val voteCount: Int = 0,
    val createdAt: String = "",
)

@Immutable
data class BookReview(
    val id: String,
    val bookId: String,
    val authorName: String,
    val rating: Int,
    val body: String,
    val createdAt: String = "",
)

@Immutable
data class ReadingProgress(
    val bookId: String,
    val bookTitle: String,
    val bookAuthor: String,
    val coverUrl: String?,
    val lastPage: Int,
    val totalPages: Int,
    val updatedAtMillis: Long,
    val localFilePath: String? = null,
) {
    val fraction: Float
        get() = if (totalPages > 0) ((lastPage + 1).toFloat() / totalPages.toFloat()).coerceIn(0f, 1f) else 0f
}

@Immutable
data class PageNote(
    val id: String,
    val bookId: String,
    val pageIndex: Int,
    val note: String,
    val createdAtMillis: Long,
)

@Immutable
data class UserSession(
    val accessToken: String,
    val userId: String,
    val email: String,
    val displayName: String,
    val refreshToken: String = "",
)

@Immutable
data class PdfTicket(
    val url: String,
    val scope: String,
    val bookId: String,
    val sizeBytes: Long? = null,
    val sha256: String? = null,
    val lastPage: Int = 1,
    val readStrict: Boolean = false,
    val maxChunkBytes: Long = 1024L * 1024L,
    val exp: Long = 0L,
    val token: String? = null,
)

@Immutable
data class UserProfile(
    val id: String,
    val displayName: String,
    val username: String? = null,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val role: String = "reader",
    val createdAt: String = "",
) {
    val isAdminOrMod: Boolean
        get() = role.equals("admin", ignoreCase = true) || role.equals("moderator", ignoreCase = true)
}

@Immutable
data class QuotaBucket(
    val used: Int = 0,
    val limit: Int = 0,
)

@Immutable
data class UserQuota(
    val downloads: QuotaBucket = QuotaBucket(),
    val views: QuotaBucket = QuotaBucket(),
    val uploads: QuotaBucket = QuotaBucket(),
    val unlimited: Boolean = false,
)

@Immutable
data class Announcement(
    val id: String,
    val title: String,
    val message: String,
    val kind: String = "info",
)

@Immutable
data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val isRead: Boolean = false,
    val createdAt: String = "",
)

@Immutable
data class BookReport(
    val id: String,
    val bookId: String,
    val reason: String,
    val details: String? = null,
    val status: String = "open",
    val createdAt: String = "",
)

object Formatters {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun digits(value: String, useBengali: Boolean): String {
        if (!useBengali) return value
        val sb = StringBuilder(value.length)
        for (c in value) {
            if (c in '0'..'9') sb.append(bnDigits[c - '0']) else sb.append(c)
        }
        return sb.toString()
    }

    fun number(n: Int, useBengali: Boolean): String {
        val raw = when {
            n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
            n >= 1_000 -> String.format(Locale.US, "%.1fK", n / 1_000.0)
            else -> n.toString()
        }
        return digits(raw, useBengali)
    }

    fun fileSize(bytes: Long, useBengali: Boolean): String {
        if (bytes <= 0L) return ""
        val raw = when {
            bytes >= 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024.0)
            else -> "$bytes B"
        }
        return digits(raw, useBengali)
    }

    fun langLabel(code: String, uiLang: AppLang): String = when (code.trim().lowercase(Locale.US)) {
        "bn" -> if (uiLang == AppLang.BN) "বাংলা" else "Bengali"
        "en" -> if (uiLang == AppLang.BN) "ইংরেজি" else "English"
        "ar" -> if (uiLang == AppLang.BN) "আরবি" else "Arabic"
        "hi" -> if (uiLang == AppLang.BN) "হিন্দি" else "Hindi"
        "ur" -> if (uiLang == AppLang.BN) "উর্দু" else "Urdu"
        else -> code.uppercase(Locale.US)
    }
}
