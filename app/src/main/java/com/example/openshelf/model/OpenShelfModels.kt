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
enum class BottomNavGlassStyle { TRANSPARENT, BLUR }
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
    val menuHidden: Set<MenuShortcutId> = setOf(
        MenuShortcutId.HOME,
        MenuShortcutId.BROWSE,
        MenuShortcutId.UPLOAD,
        MenuShortcutId.LIBRARY,
        MenuShortcutId.PROFILE,
        MenuShortcutId.SEARCH,
        MenuShortcutId.APPEARANCE_THEMES,
        MenuShortcutId.SETTINGS,
    ),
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
        get() = visibleLibraryFeeds.firstOrNull() ?: LibraryFeedId.BOOKLISTS

    val visibleMenuShortcuts: List<MenuShortcutId>
        get() = menuOrder.filterNot { it in menuHidden }.ifEmpty { listOf(MenuShortcutId.EXPLORE_ALL) }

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
    val publishedDate: String? = null,
    val editionNumber: Int? = null,
    val editionLabel: String? = null,
    val parentBookId: String? = null,
    val workGroupId: String? = null,
    val tags: List<String> = emptyList(),
    val authorAvatarUrl: String? = null,
    val createdAt: String = "",
    val uploaderId: String? = null,
    val status: String = "approved",
    val isPrivate: Boolean = false,
    val rejectionReason: String? = null,
    val localFilePath: String? = null,
    val format: String? = null,
)

@Immutable
data class Category(
    val id: Int,
    val name: String,
    val slug: String,
    val description: String? = null,
    val sortOrder: Int = 0,
    val kind: String = "general",
    val isActive: Boolean = true,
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
    val ownerId: String = "",
    val saveCount: Int = 0,
    val iSaved: Boolean = false,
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

    fun buildPreviewCoversFromBooks(
        bookIds: List<String>,
        booksById: Map<String, Book>,
        fallbackExistingCovers: List<String?> = emptyList(),
        removedUrls: Set<String> = emptySet(),
    ): List<String> {
        val ordered = LinkedHashSet<String>(MAX_PREVIEW_COVERS)
        for (id in bookIds) {
            val url = booksById[id]?.coverUrl?.trim()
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

    fun addBooksToCollection(
        collection: BookCollection,
        books: List<Book>,
        coverLookup: Map<String, String?> = emptyMap(),
    ): BookCollection {
        val distinctBooks = books.distinctBy { it.id }
        if (distinctBooks.isEmpty()) return collection
        val targetIds = distinctBooks.map { it.id }
        val mergedLookup = LinkedHashMap<String, String?>(coverLookup.size + distinctBooks.size)
        mergedLookup.putAll(coverLookup)
        for (b in distinctBooks) {
            if (!b.coverUrl.isNullOrBlank()) {
                mergedLookup[b.id] = b.coverUrl
            }
        }
        val newIds = (collection.bookIds + targetIds).distinct()
        val updatedCovers = buildPreviewCovers(
            bookIds = newIds,
            coverLookup = mergedLookup,
            fallbackExistingCovers = collection.previewCovers,
        )
        return collection.copy(
            bookIds = newIds,
            bookCount = newIds.size,
            previewCovers = updatedCovers,
        )
    }

    fun removeBooksFromCollection(
        collection: BookCollection,
        bookIdsToRemove: Set<String>,
        coverLookup: Map<String, String?> = emptyMap(),
    ): BookCollection {
        if (bookIdsToRemove.isEmpty()) return collection
        val newIds = collection.bookIds.filterNot { it in bookIdsToRemove }
        if (newIds.size == collection.bookIds.size) return collection
        val removedUrls = bookIdsToRemove
            .mapNotNull { coverLookup[it]?.trim()?.takeIf(String::isNotEmpty) }
            .filter { url -> newIds.none { remainingId -> coverLookup[remainingId]?.trim() == url } }
            .toSet()
        val updatedCovers = buildPreviewCovers(
            bookIds = newIds,
            coverLookup = coverLookup,
            fallbackExistingCovers = collection.previewCovers,
            removedUrls = removedUrls,
        )
        return collection.copy(
            bookIds = newIds,
            bookCount = newIds.size,
            previewCovers = updatedCovers,
        )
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

    fun filterAuthorCollections(
        publicCollections: List<BookCollection>,
        localCollections: List<BookCollection>,
        authorName: String,
        authorBookIds: Set<String>,
    ): List<BookCollection> {
        val norm = authorName.trim().lowercase(Locale.US)
        if (norm.isEmpty()) return emptyList()
        return (publicCollections + localCollections)
            .filter { col ->
                col.authorFocus?.trim()?.lowercase(Locale.US)?.let { it == norm || it.contains(norm) } == true ||
                    col.bookIds.any { it in authorBookIds }
            }
            .distinctBy { it.id }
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
    val bio: String? = null,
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
    val requesterId: String? = null,
    val categoryId: Int? = null,
    val note: String? = null,
    val coverUrl: String? = null,
    val status: String = "open",
    val fulfilledBookId: String? = null,
    val rejectReason: String? = null,
    val voteCount: Int = 0,
    val createdAt: String = "",
    val resourceLink: String? = null,
    val customNiche: String? = null,
    val referenceImageUrls: List<String> = emptyList(),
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
    val maxChunkBytes: Long = 1L * 1024L * 1024L,
    val deviceCacheSec: Long = 604_800L,
    val exp: Long = 0L,
    val token: String? = null,
    val format: String = "pdf",
    val mimeType: String? = null,
    val extension: String? = null,
    val allowFullRead: Boolean = false,
)

@Immutable
data class WorkerAppConfig(
    val version: String = "PDFGate v6.0.0",
    val maxUploadMb: Int = 250,
    val maxCoverMb: Int = 5,
    val proxyMaxMb: Int = 95,
    val allowAnon: Boolean = false,
    val edgeCache: Boolean = true,
    val deviceCacheSec: Long = 604_800L,
    val turnstileSitekey: String? = null,
    val turnstileDownload: Boolean = true,
    val turnstileRead: Boolean = false,
    val turnstileUpload: Boolean = false,
    val uploadTtlSec: Long = 21_600L,
    val downloadTtlSec: Long = 43_200L,
    val strictRange: Boolean = true,
    val epubAllowFullRead: Boolean = true,
    val epubFullReadMaxMb: Int = 50,
    val maxChunkMb: Int = 1,
    val ticketTtlSec: Long = 7_200L,
    val dlPerDay: Int? = 30,
    val viewPerDay: Int? = 100,
    val uploadsPerUserDay: Int = 20,
    val maxPending: Int = 5,
    val storageLimitMb: Long? = null,
    val supportedFormats: List<String> = emptyList(),
)

@Immutable
data class UserProfile(
    val id: String,
    val displayName: String,
    val username: String? = null,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val role: String = "reader",
    val banned: Boolean = false,
    val bannedReason: String? = null,
    val followerCount: Int = 0,
    val iFollow: Boolean = false,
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
    val pending: QuotaBucket = QuotaBucket(),
    val unlimited: Boolean = false,
    val role: String = "user",
    val banned: Boolean = false,
    val storageUsedBytes: Long = 0L,
    val storageLimitBytes: Long? = null,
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

@Immutable
data class AdminStats(
    val totalBooks: Int = 0,
    val approvedBooks: Int = 0,
    val pendingBooks: Int = 0,
    val totalUsers: Int = 0,
    val totalViews: Int = 0,
    val totalDownloads: Int = 0,
    val totalReports: Int = 0,
)

@Immutable
data class HfStorageAccount(
    val slot: Int = 0,
    val keyId: String = "",
    val envVar: String = "",
    val repo: String = "",
    val label: String = "",
    val source: String = "",
    val status: String = "ok",
    val active: Boolean = true,
    val error: String? = null,
    val bookCount: Int = 0,
    val usedBytes: Long = 0L,
    val capacityBytes: Long = 0L,
    val usedGb: Double = 0.0,
    val freeGb: Double = 0.0,
    val usableFreeGb: Double = 0.0,
    val usagePct: Double = 0.0,
    val createdAt: String? = null,
)

@Immutable
data class HfAccountsSummary(
    val reservePct: Int = 20,
    val secretSource: String = "none",
    val totalKeys: Int = 0,
    val activeKeys: Int = 0,
    val invalidKeys: Int = 0,
    val accounts: List<HfStorageAccount> = emptyList(),
)

@Immutable
data class WorkerHealthStatus(
    val ok: Boolean = false,
    val version: String = "",
    val domainLock: Boolean = false,
    val edgeCacheR2Only: Boolean = false,
    val fastRpc: Boolean = false,
    val tokenV2Encrypted: Boolean = false,
    val r2: Boolean = false,
    val r2Books: Boolean = false,
    val r2BudgetMb: Int = 0,
    val r2MaxMb: Int = 0,
    val r2PromoteHits: Int = 0,
    val r2IdleDays: Int = 0,
    val r2Evict: String = "",
    val hfReservePct: Int = 20,
    val hfTokenSource: String = "none",
    val hfKeysConfigured: Int = 0,
    val kv: Boolean = false,
    val rlIp: Boolean = false,
    val rlUser: Boolean = false,
    val turnstile: Boolean = false,
    val jwksCached: Int = 0,
    val timestamp: String = "",
)

@Immutable
data class CloudPageMark(
    val id: String,
    val bookId: String,
    val pageNumber: Int, // 1-based in cloud
    val markType: String, // "bookmark" | "highlight"
    val color: String = "amber",
    val note: String? = null,
    val rectJson: String? = null,
)

data class BookArchiveEmbeddedMeta(
    val slug: String? = null,
    val publishedYear: Int? = null,
    val publishedDate: String? = null,
    val editionNumber: Int? = null,
    val editionLabel: String? = null,
    val parentBookId: String? = null,
    val workGroupId: String? = null,
    val authorAvatarUrl: String? = null,
    val tags: List<String> = emptyList(),
)

data class StrippedBookDescription(
    val cleanDescription: String?,
    val embeddedMeta: BookArchiveEmbeddedMeta?,
)

data class StrippedRequestNote(
    val cleanNote: String?,
    val coverUrl: String?,
    val resourceLink: String? = null,
    val customNiche: String? = null,
    val referenceImageUrls: List<String> = emptyList(),
)

object BookArchiveMetaCodec {
    private val HEX_LOWER = "0123456789abcdef".toCharArray()
    private val ARCHIVE_META_RE = Regex("""\n?<!--ebookbd-meta:([\s\S]*?)-->\s*$""")
    private val REQUEST_META_RE = Regex("""\n?<!--req-meta:([\s\S]*?)-->\s*$""", RegexOption.IGNORE_CASE)
    private val REQUEST_COVER_TAG_RE = Regex("""\n?<!--req-cover:(https?://[^\s>]+|data:image/[^\s>]+)-->\s*$""", RegexOption.IGNORE_CASE)
    private val EDITION_SUFFIX_RE = Regex("""\s*\((?:[^)]*(?:সংস্করণ|edition|ed\.|ভলিউম|খণ্ড)[^)]*)\)\s*$""", RegexOption.IGNORE_CASE)
    private val MULTI_SPACE_RE = Regex("""\s+""")

    fun normalizeAuthorKey(name: String?): String =
        (name ?: "").trim().replace(MULTI_SPACE_RE, " ").lowercase(Locale.US)

    fun normalizeWorkTitleKey(title: String?): String =
        (title ?: "")
            .trim()
            .replace(MULTI_SPACE_RE, " ")
            .replace(EDITION_SUFFIX_RE, "")
            .trim()
            .lowercase(Locale.US)

    fun stripRequestCoverTag(rawNote: String?): StrippedRequestNote {
        if (rawNote.isNullOrBlank()) {
            return StrippedRequestNote(cleanNote = rawNote?.trim()?.ifBlank { null }, coverUrl = null)
        }
        var working = rawNote
        var metaLink: String? = null
        var metaNiche: String? = null
        var metaCover: String? = null
        var metaRefs: List<String> = emptyList()

        val metaMatch = REQUEST_META_RE.find(working)
        if (metaMatch != null) {
            val jsonText = metaMatch.groupValues.getOrNull(1)?.trim().orEmpty()
            runCatching {
                val map = parseFlatJsonObject(jsonText)
                metaLink = (map["l"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                metaNiche = (map["n"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                metaCover = (map["c"] as? String)?.trim()?.takeIf { it.isNotEmpty() }
                metaRefs = (map["r"] as? List<*>)
                    ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                    ?.distinct()
                    ?.take(4)
                    ?: emptyList()
            }
            working = working.replace(REQUEST_META_RE, "").trimEnd()
        }

        val coverMatch = REQUEST_COVER_TAG_RE.find(working)
        val legacyCover = coverMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
        if (coverMatch != null) {
            working = working.replace(REQUEST_COVER_TAG_RE, "").trimEnd()
        }

        return StrippedRequestNote(
            cleanNote = working.trim().ifBlank { null },
            coverUrl = metaCover ?: legacyCover,
            resourceLink = metaLink,
            customNiche = metaNiche,
            referenceImageUrls = metaRefs,
        )
    }

    fun encodeRequestNote(
        baseNote: String?,
        resourceLink: String? = null,
        customNiche: String? = null,
        coverUrl: String? = null,
        referenceImageUrls: List<String> = emptyList(),
    ): String? {
        val clean = stripRequestCoverTag(baseNote).cleanNote
        val entries = ArrayList<Pair<String, String>>()
        resourceLink?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "l" to encodeJsonString(it.take(500)) }
        customNiche?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "n" to encodeJsonString(it.take(80)) }
        coverUrl?.trim()?.takeIf { it.isNotEmpty() && !it.startsWith("data:") }?.let { entries += "c" to encodeJsonString(it.take(500)) }
        val cleanRefs = referenceImageUrls
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.length <= 500 }
            .distinct()
            .take(4)
        if (cleanRefs.isNotEmpty()) {
            entries += "r" to cleanRefs.joinToString(prefix = "[", postfix = "]", separator = ",") { encodeJsonString(it) }
        }
        if (entries.isEmpty()) return clean
        val tag = "<!--req-meta:{${entries.joinToString(",") { (k, v) -> "\"$k\":$v" }}}-->"
        val body = clean.orEmpty().take(1200).trimEnd()
        return if (body.isNotEmpty()) "$body\n$tag" else tag
    }

    fun stripBookArchiveMetaTag(description: String?): StrippedBookDescription {
        if (description == null) return StrippedBookDescription(null, null)
        val match = ARCHIVE_META_RE.find(description)
            ?: return StrippedBookDescription(description, null)
        val clean = description.replace(ARCHIVE_META_RE, "").trimEnd().ifBlank { null }
        val jsonText = match.groupValues.getOrNull(1)?.trim().orEmpty()
        val parsed = parseCompactMetaJson(jsonText)
        return StrippedBookDescription(cleanDescription = clean, embeddedMeta = parsed)
    }

    fun encodeBookArchiveDescription(
        baseDescription: String?,
        meta: BookArchiveEmbeddedMeta,
    ): String? {
        val clean = stripBookArchiveMetaTag(baseDescription).cleanDescription
        val entries = ArrayList<Pair<String, String>>()
        meta.slug?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "s" to encodeJsonString(it) }
        meta.publishedYear?.takeIf { it > 0 }?.let { entries += "y" to it.toString() }
        meta.publishedDate?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "d" to encodeJsonString(it) }
        meta.editionNumber?.takeIf { it > 1 }?.let { entries += "en" to it.toString() }
        meta.editionLabel?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "el" to encodeJsonString(it.take(60)) }
        meta.parentBookId?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "p" to encodeJsonString(it) }
        meta.workGroupId?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "w" to encodeJsonString(it) }
        meta.authorAvatarUrl?.trim()?.takeIf { it.isNotEmpty() }?.let { entries += "aa" to encodeJsonString(it) }
        val cleanTags = meta.tags.map { it.trim().removePrefix("#").take(32) }.filter { it.isNotEmpty() }.distinct().take(8)
        if (cleanTags.isNotEmpty()) {
            entries += "t" to cleanTags.joinToString(prefix = "[", postfix = "]", separator = ",") { encodeJsonString(it) }
        }
        if (entries.isEmpty()) return clean
        val tag = "<!--ebookbd-meta:{${entries.joinToString(",") { (k, v) -> "\"$k\":$v" }}}-->"
        val maxBodyLen = maxOf(0, 995 - tag.length - 1)
        val body = (clean ?: "").take(maxBodyLen).trimEnd()
        return if (body.isNotEmpty()) "$body\n$tag" else tag
    }

    private fun encodeJsonString(raw: String): String {
        val sb = StringBuilder(raw.length + 2)
        sb.append('"')
        for (ch in raw) {
            when (ch) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (ch.code < 0x20) {
                    val c = ch.code
                    sb.append("\\u00")
                    sb.append(HEX_LOWER[(c ushr 4) and 0xF])
                    sb.append(HEX_LOWER[c and 0xF])
                } else {
                    sb.append(ch)
                }
            }
        }
        sb.append('"')
        return sb.toString()
    }

    private fun parseCompactMetaJson(src: String): BookArchiveEmbeddedMeta? {
        if (src.isEmpty() || !src.startsWith("{")) return null
        return runCatching {
            val map = parseFlatJsonObject(src)
            val tags = (map["t"] as? List<*>)?.mapNotNull {
                it?.toString()?.trim()?.removePrefix("#")?.takeIf(String::isNotEmpty)?.take(32)
            }?.take(8) ?: emptyList()
            BookArchiveEmbeddedMeta(
                slug = (map["s"] as? String)?.takeIf { it.isNotBlank() },
                publishedYear = (map["y"] as? Number)?.toInt(),
                publishedDate = (map["d"] as? String)?.takeIf { it.isNotBlank() },
                editionNumber = (map["en"] as? Number)?.toInt(),
                editionLabel = (map["el"] as? String)?.takeIf { it.isNotBlank() },
                parentBookId = (map["p"] as? String)?.takeIf { it.isNotBlank() },
                workGroupId = (map["w"] as? String)?.takeIf { it.isNotBlank() },
                authorAvatarUrl = (map["aa"] as? String)?.takeIf { it.isNotBlank() },
                tags = tags,
            )
        }.getOrNull()
    }

    private fun parseFlatJsonObject(s: String): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        var idx = 0
        fun skipWs() {
            while (idx < s.length && s[idx].isWhitespace()) idx++
        }
        fun readString(): String {
            idx++ // skip opening quote
            val sb = StringBuilder()
            while (idx < s.length) {
                val c = s[idx++]
                if (c == '"') return sb.toString()
                if (c == '\\' && idx < s.length) {
                    when (val esc = s[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'u' -> if (idx + 4 <= s.length) {
                            val code = s.substring(idx, idx + 4).toIntOrNull(16)
                            if (code != null) sb.append(code.toChar())
                            idx += 4
                        }
                        else -> sb.append(esc)
                    }
                } else {
                    sb.append(c)
                }
            }
            return sb.toString()
        }
        fun readValue(): Any? {
            skipWs()
            if (idx >= s.length) return null
            return when (s[idx]) {
                '"' -> readString()
                '[' -> {
                    idx++
                    val list = ArrayList<Any?>()
                    while (idx < s.length) {
                        skipWs()
                        if (idx < s.length && s[idx] == ']') {
                            idx++
                            break
                        }
                        list.add(readValue())
                        skipWs()
                        if (idx < s.length && s[idx] == ',') idx++
                    }
                    list
                }
                'n' -> {
                    if (s.startsWith("null", idx)) idx += 4 else idx++
                    null
                }
                't' -> {
                    if (s.startsWith("true", idx)) idx += 4 else idx++
                    true
                }
                'f' -> {
                    if (s.startsWith("false", idx)) idx += 5 else idx++
                    false
                }
                else -> {
                    val start = idx
                    while (idx < s.length && (s[idx].isDigit() || s[idx] == '-' || s[idx] == '.')) idx++
                    val token = s.substring(start, idx)
                    if (token.contains('.')) token.toDoubleOrNull() else token.toLongOrNull()
                }
            }
        }
        skipWs()
        if (idx < s.length && s[idx] == '{') idx++
        while (idx < s.length) {
            skipWs()
            if (idx >= s.length || s[idx] == '}') break
            if (s[idx] != '"') break
            val key = readString()
            skipWs()
            if (idx < s.length && s[idx] == ':') idx++
            val valObj = readValue()
            out[key] = valObj
            skipWs()
            if (idx < s.length && s[idx] == ',') idx++
        }
        return out
    }
}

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
        val sb = StringBuilder(10)
        when {
            n >= 1_000_000 -> {
                val tenths = kotlin.math.round(n / 100_000.0).toLong()
                appendTenths(sb, tenths, useBengali)
                sb.append('M')
            }
            n >= 1_000 -> {
                val tenths = kotlin.math.round(n / 100.0).toLong()
                appendTenths(sb, tenths, useBengali)
                sb.append('K')
            }
            else -> appendPositiveOrZeroLong(sb, n.toLong(), useBengali)
        }
        return sb.toString()
    }

    fun fileSize(bytes: Long, useBengali: Boolean): String {
        if (bytes <= 0L) return ""
        val sb = StringBuilder(12)
        when {
            bytes >= 1024L * 1024L * 1024L -> {
                val tenths = kotlin.math.round(bytes / (1024.0 * 1024.0 * 1024.0 / 10.0)).toLong()
                appendTenths(sb, tenths, useBengali)
                sb.append(" GB")
            }
            bytes >= 1024L * 1024L -> {
                val tenths = kotlin.math.round(bytes / (1024.0 * 1024.0 / 10.0)).toLong()
                appendTenths(sb, tenths, useBengali)
                sb.append(" MB")
            }
            bytes >= 1024L -> {
                val kb = kotlin.math.round(bytes / 1024.0).toLong()
                appendPositiveOrZeroLong(sb, kb, useBengali)
                sb.append(" KB")
            }
            else -> {
                appendPositiveOrZeroLong(sb, bytes, useBengali)
                sb.append(" B")
            }
        }
        return sb.toString()
    }

    private fun appendTenths(sb: StringBuilder, tenths: Long, useBengali: Boolean) {
        appendPositiveOrZeroLong(sb, tenths / 10L, useBengali)
        sb.append('.')
        val frac = (tenths % 10L).toInt()
        sb.append(if (useBengali) bnDigits[frac] else ('0' + frac))
    }

    private fun appendPositiveOrZeroLong(sb: StringBuilder, value: Long, useBengali: Boolean) {
        if (value < 0L) {
            sb.append('-')
            if (value != Long.MIN_VALUE) {
                appendPositiveOrZeroLong(sb, -value, useBengali)
            } else {
                sb.append(digits(Long.MAX_VALUE.toString(), useBengali))
            }
            return
        }
        if (value < 10L) {
            val d = value.toInt()
            sb.append(if (useBengali) bnDigits[d] else ('0' + d))
            return
        }
        val buf = CharArray(20)
        var i = 20
        var v = value
        while (v > 0L) {
            val d = (v % 10L).toInt()
            buf[--i] = if (useBengali) bnDigits[d] else ('0' + d)
            v /= 10L
        }
        sb.append(buf, i, 20 - i)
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
