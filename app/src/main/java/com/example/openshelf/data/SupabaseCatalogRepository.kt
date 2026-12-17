package com.example.openshelf.data

import com.example.openshelf.model.Announcement
import com.example.openshelf.model.AppNotification
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.Category
import com.example.openshelf.model.CloudPageMark
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.SiteSettings
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale

data class UserLibraryCounts(
    val bookmarks: Int = 0,
    val uploads: Int = 0,
    val history: Int = 0,
)

/**
 * Core Supabase PostgREST + RPC Data Layer matching BookvoidBd `src/api/supabase.ts`:
 * - Books search/trending/newest/related/editions/detail
 * - Dynamic Topics (`get_top_topics`) & Tags (`get_top_tags`)
 * - Bookmarks, Likes, Reading Progress (`my_continue_reading`), History
 * - Cloud Page Marks (`page_marks`), Reviews (`review_feed` / `book_reviews`)
 * - Notifications, Announcements, SiteSettings, Reports
 */
class SupabaseCatalogRepository(
    private val http: BoooqdHttpClient,
    private val cache: BoooqdCache,
    private val authRepo: SupabaseAuthRepository,
) {
    @Volatile
    private var relatedRpcSupported: Boolean? = null

    @Volatile
    private var continueViewSupported: Boolean? = null

    @Volatile
    private var reviewFeedSupported: Boolean? = null

    private suspend fun bearer(explicitToken: String? = null): String =
        explicitToken ?: authRepo.getValidAccessToken() ?: OpenShelfConfig.SUPABASE_ANON_KEY

    // ── Books Search, Trending, Newest, Related, Detail ──

    suspend fun searchBooks(
        query: String = "",
        category: String? = null,
        categoryId: Int? = null,
        language: String? = null,
        tag: String? = null,
        sort: BookSort = BookSort.NEWEST,
        limit: Int = 20,
        offset: Int = 0,
    ): List<Book> {
        val cleanQ = query.trim()
        val cleanCat = category?.trim()?.takeIf { it.isNotEmpty() }
        val cleanLang = language?.trim()?.takeIf { it.isNotEmpty() && !it.equals("all", ignoreCase = true) }
        val cleanTag = tag?.trim()?.takeIf { it.isNotEmpty() }
        val rpcSort = when (sort) {
            BookSort.NEWEST -> "newest"
            BookSort.POPULAR -> "popular"
            BookSort.TOP_RATED -> "rating"
            BookSort.MOST_VIEWED -> "popular"
        }
        val cacheKey = "search:${cleanQ}:${cleanCat.orEmpty()}:${categoryId ?: ""}:${cleanLang.orEmpty()}:${cleanTag.orEmpty()}:$rpcSort:$limit:$offset"

        return cache.cachedSWR(
            key = cacheKey,
            freshTtlMs = 60_000L,
            staleTtlMs = 240_000L,
        ) {
            val rpcBody = JSONObject()
                .put("p_q", cleanQ.ifEmpty { JSONObject.NULL })
                .put("p_category", cleanCat ?: JSONObject.NULL)
                .put("p_language", cleanLang ?: JSONObject.NULL)
                .put("p_tag", cleanTag ?: JSONObject.NULL)
                .put("p_sort", rpcSort)
                .put("p_limit", limit)
                .put("p_offset", offset)
            if (categoryId != null) {
                rpcBody.put("p_category_id", categoryId)
            }

            val rpcReq = postRpcRequest("search_books", rpcBody, bearer())
            val rpcRes = http.executeText(rpcReq)
            if (rpcRes.statusCode in 200..299) {
                val rows = BookHydration.parseBookList(rpcRes.body).filter { !it.isPrivate }
                if (cleanTag == null || rows.isNotEmpty()) {
                    return@cachedSWR rows
                }
            }

            // Lean direct REST fallback (never exposes file_url)
            val params = ArrayList<String>()
            params += "select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}"
            params += "status=eq.approved"
            params += "is_private=eq.false"
            if (categoryId != null) {
                params += "category_id=eq.$categoryId"
            } else if (cleanCat != null) {
                params += "category=ilike.${urlEncode(cleanCat)}"
            }
            if (cleanLang != null) {
                params += "language=eq.${urlEncode(cleanLang)}"
            }
            val safeQ = BookHydration.sanitizeFilterQuery(cleanQ)
            if (safeQ.isNotEmpty()) {
                val pattern = "*$safeQ*"
                params += "or=${urlEncode("(title.ilike.$pattern,author.ilike.$pattern,category.ilike.$pattern)")}"
            }
            val orderExpr = when (sort) {
                BookSort.POPULAR -> "download_count.desc,view_count.desc"
                BookSort.MOST_VIEWED -> "view_count.desc"
                BookSort.TOP_RATED -> "rating_avg.desc,rating_count.desc"
                BookSort.NEWEST -> "created_at.desc"
            }
            params += "order=$orderExpr"
            params += "limit=$limit"
            params += "offset=$offset"

            val req = getRestRequest("books?${params.joinToString("&")}", bearer())
            val res = http.executeJsonChecked(req)
            val rows = BookHydration.parseBookList(res.body)
            if (cleanTag != null) {
                val tagSlug = BookHydration.toTagSlug(cleanTag)
                val tagKey = BookHydration.normalizeTagName(cleanTag).lowercase(Locale.US)
                rows.filter { b ->
                    b.tags.any { t ->
                        BookHydration.normalizeTagName(t).lowercase(Locale.US) == tagKey ||
                            BookHydration.toTagSlug(t) == tagSlug
                    }
                }
            } else {
                rows
            }
        }
    }

    suspend fun getRecentlyAddedBooks(limit: Int = 10): List<Book> {
        return cache.cachedSWR(
            key = "home:newest:$limit",
            freshTtlMs = 60_000L,
            staleTtlMs = 300_000L,
        ) {
            val body = JSONObject()
                .put("p_sort", "newest")
                .put("p_limit", limit)
            val res = http.executeText(postRpcRequest("search_books", body, bearer()))
            if (res.statusCode in 200..299) {
                return@cachedSWR BookHydration.parseBookList(res.body).filter { !it.isPrivate }
            }
            searchBooks(sort = BookSort.NEWEST, limit = limit, offset = 0)
        }
    }

    suspend fun getTopDownloadedBooks(limit: Int = 10): List<Book> {
        return cache.cachedSWR(
            key = "home:trending:downloads:$limit",
            freshTtlMs = 60_000L,
            staleTtlMs = 300_000L,
        ) {
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}" +
                "&status=eq.approved&is_private=eq.false" +
                "&order=download_count.desc,view_count.desc&limit=$limit"
            val res = http.executeText(getRestRequest(q, bearer()))
            if (res.statusCode in 200..299) {
                return@cachedSWR BookHydration.parseBookList(res.body)
            }
            searchBooks(sort = BookSort.POPULAR, limit = limit, offset = 0)
        }
    }

    suspend fun getBookById(bookId: String): Book? {
        val cleanId = bookId.trim()
        if (cleanId.isEmpty()) return null
        return cache.cachedSWR(
            key = "book:$cleanId",
            freshTtlMs = 60_000L,
            staleTtlMs = 180_000L,
        ) {
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_DETAIL_COLUMNS)}&id=eq.${urlEncode(cleanId)}&limit=1"
            val res = http.executeText(getRestRequest(q, bearer()))
            if (res.statusCode !in 200..299) return@cachedSWR null
            BookHydration.parseBookList(res.body).firstOrNull()
        }
    }

    suspend fun getRelatedBooks(bookId: String, limit: Int = 8): List<Book> {
        return cache.cachedSWR(
            key = "related:$bookId:$limit",
            freshTtlMs = 120_000L,
            staleTtlMs = 360_000L,
        ) {
            if (relatedRpcSupported != false) {
                val rpcBody = JSONObject()
                    .put("p_book", bookId)
                    .put("p_limit", limit)
                val rpcRes = http.executeText(postRpcRequest("related_books", rpcBody, bearer()))
                if (rpcRes.statusCode in 200..299) {
                    relatedRpcSupported = true
                    return@cachedSWR BookHydration.parseBookList(rpcRes.body).filter { !it.isPrivate }
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    relatedRpcSupported = false
                }
            }
            val current = getBookById(bookId) ?: return@cachedSWR emptyList()
            if (current.category.isBlank()) return@cachedSWR emptyList()
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}" +
                "&status=eq.approved&is_private=eq.false" +
                "&id=neq.${urlEncode(bookId)}&category=eq.${urlEncode(current.category)}&limit=$limit"
            val res = http.executeText(getRestRequest(q, bearer()))
            if (res.statusCode in 200..299) BookHydration.parseBookList(res.body) else emptyList()
        }
    }

    suspend fun getBookEditions(book: Book): List<Book> {
        return cache.cachedSWR(
            key = "editions:${book.id}",
            freshTtlMs = 120_000L,
            staleTtlMs = 300_000L,
        ) {
            val workTitle = BookArchiveMetaCodec.normalizeWorkTitleKey(book.title)
            val authorKey = BookArchiveMetaCodec.normalizeAuthorKey(book.author)
            val candidates = searchBooks(query = book.author, limit = 30, offset = 0)
            candidates.filter { candidate ->
                candidate.id != book.id && (
                    (!book.workGroupId.isNullOrBlank() && candidate.workGroupId == book.workGroupId) ||
                        candidate.parentBookId == book.id ||
                        book.parentBookId == candidate.id ||
                        (
                            BookArchiveMetaCodec.normalizeAuthorKey(candidate.author) == authorKey &&
                                BookArchiveMetaCodec.normalizeWorkTitleKey(candidate.title) == workTitle
                            )
                    )
            }
        }
    }

    // ── Topics / Categories & Tags ──

    suspend fun getCategories(): List<Category> {
        return cache.cachedSWR(
            key = "categories",
            freshTtlMs = 5 * 60_000L,
            staleTtlMs = 20 * 60_000L,
        ) {
            val token = bearer()
            val rpcRes = http.executeText(
                postRpcRequest("get_top_topics", JSONObject().put("p_limit", 120), token),
            )
            if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                val arr = JSONArray(rpcRes.body)
                val out = ArrayList<Category>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optCleanString("name")
                    if (name.isEmpty() || BookHydration.isLegacyLocalCategoryName(name)) continue
                    val count = o.optIntNullable("book_count") ?: 0
                    out += Category(
                        id = o.optIntNullable("id") ?: (i + 1),
                        name = name,
                        slug = o.optCleanString("slug", BookHydration.toTagSlug(name)),
                        description = null,
                        sortOrder = o.optIntNullable("sort_order") ?: 200,
                        kind = "topic",
                        isActive = true,
                        bookCount = count,
                        totalBookCount = count,
                    )
                }
                if (out.isNotEmpty()) return@cachedSWR out
            }

            val tableRes = http.executeText(
                getRestRequest("categories?select=*&is_active=eq.true&order=sort_order.asc&limit=200", token),
            )
            if (tableRes.statusCode !in 200..299) return@cachedSWR emptyList()
            val arr = JSONArray(tableRes.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val cat = Category(
                    id = o.optIntNullable("id") ?: 0,
                    name = o.optCleanString("name"),
                    slug = o.optCleanString("slug"),
                    description = o.optNullableString("description"),
                    sortOrder = o.optIntNullable("sort_order") ?: 0,
                    kind = o.optCleanString("kind", "general"),
                    isActive = o.optBooleanOrFalse("is_active", default = true),
                    parentId = o.optIntNullable("parent_id"),
                )
                if (cat.name.isEmpty() || BookHydration.isLegacyLocalCategory(cat)) null else cat
            }
        }
    }

    suspend fun ensureCategoryExists(rawName: String): Pair<String, Int?> {
        val cleanName = rawName.trim()
        if (cleanName.isEmpty()) return "" to null
        val session = authRepo.getValidSession() ?: return cleanName to null
        val token = session.accessToken

        val lookupRes = http.executeText(
            getRestRequest("categories?select=id,name&name=ilike.${urlEncode(cleanName)}&limit=1", token),
        )
        if (lookupRes.statusCode in 200..299) {
            val hit = JSONArray(lookupRes.body.ifBlank { "[]" }).optJSONObject(0)
            if (hit != null) {
                return hit.optCleanString("name", cleanName) to hit.optIntNullable("id")
            }
        }

        val payload = JSONObject()
            .put("name", cleanName)
            .put("slug", BookHydration.toTagSlug(cleanName))
            .put("kind", "topic")
            .put("is_active", true)
        val createReq = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "return=representation")
            .build()
        val createRes = http.executeText(createReq)
        if (createRes.statusCode in 200..299) {
            val created = JSONArray(createRes.body.ifBlank { "[]" }).optJSONObject(0)
            cache.emitCategoriesChanged()
            return (created?.optCleanString("name", cleanName) ?: cleanName) to created?.optIntNullable("id")
        }
        return cleanName to null
    }

    suspend fun getTags(): List<BookTag> {
        return cache.cachedSWR(
            key = "tags",
            freshTtlMs = 10 * 60_000L,
            staleTtlMs = 30 * 60_000L,
        ) {
            val res = http.executeText(
                postRpcRequest("get_top_tags", JSONObject().put("p_limit", 50), bearer()),
            )
            if (res.statusCode in 200..299 && res.body.trim().startsWith("[")) {
                val arr = JSONArray(res.body)
                return@cachedSWR (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val count = o.optIntNullable("book_count") ?: 0
                    val name = o.optCleanString("name")
                    val slug = o.optCleanString("slug", BookHydration.toTagSlug(name))
                    if (name.isEmpty() || count <= 0 || BookHydration.isLegacyLocalTagSlug(slug)) {
                        null
                    } else {
                        BookTag(
                            id = o.optLongOrZero("id"),
                            slug = slug,
                            name = name,
                            kind = o.optCleanString("kind", "topic"),
                        )
                    }
                }
            }
            emptyList()
        }
    }

    suspend fun resolveOrCreateTagIds(rawTags: List<String>): List<Int> {
        val cleanNames = rawTags
            .map { it.trim().removePrefix("#").replace(Regex("\\s+"), "_").take(32) }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase(Locale.US) }
            .take(15)
        if (cleanNames.isEmpty()) return emptyList()
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        val resolvedIds = ArrayList<Int>(cleanNames.size)
        for (name in cleanNames) {
            val slug = BookHydration.toTagSlug(name).ifBlank { name.lowercase(Locale.US) }
            val lookupRes = runCatching {
                http.executeText(
                    getRestRequest("tags?select=id&slug=eq.${urlEncode(slug)}&limit=1", token),
                )
            }.getOrNull()
            val existingId = if (lookupRes != null && lookupRes.statusCode in 200..299) {
                JSONArray(lookupRes.body.ifBlank { "[]" }).optJSONObject(0)?.optIntNullable("id")
            } else null
            if (existingId != null && existingId > 0) {
                resolvedIds += existingId
                continue
            }

            val payload = JSONObject()
                .put("name", name)
                .put("slug", slug)
                .put("kind", "topic")
            val createReq = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/tags")
                .post(BoooqdHttpClient.jsonBody(payload))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "return=representation")
                .build()
            val createRes = runCatching { http.executeText(createReq) }.getOrNull()
            val createdId = if (createRes != null && createRes.statusCode in 200..299) {
                JSONArray(createRes.body.ifBlank { "[]" }).optJSONObject(0)?.optIntNullable("id")
            } else null
            if (createdId != null && createdId > 0) {
                resolvedIds += createdId
            }
        }
        if (resolvedIds.isNotEmpty()) {
            cache.invalidate("tags")
        }
        return resolvedIds.distinct()
    }

    suspend fun findDuplicateBook(
        sha256: String?,
        titleGuess: String?,
        authorGuess: String?,
    ): Book? {
        val token = bearer()
        val cleanSha = sha256?.trim()?.lowercase(Locale.US)?.takeIf { it.length == 64 }
        if (cleanSha != null) {
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}" +
                "&sha256=eq.${urlEncode(cleanSha)}&limit=1"
            val res = runCatching { http.executeText(getRestRequest(q, token)) }.getOrNull()
            if (res != null && res.statusCode in 200..299) {
                val parsed = BookHydration.parseBookList(res.body).firstOrNull()
                if (parsed != null) return parsed
            }
        }

        val cleanTitle = titleGuess?.trim()?.takeIf { it.length >= 3 } ?: return null
        val cleanAuthor = authorGuess?.trim()?.takeIf { it.length >= 2 }
        val q = buildString {
            append("books?select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}")
            append("&title=ilike.${urlEncode(cleanTitle)}")
            if (cleanAuthor != null) {
                append("&author=ilike.${urlEncode("*$cleanAuthor*")}")
            }
            append("&limit=1")
        }
        val res = runCatching { http.executeText(getRestRequest(q, token)) }.getOrNull()
        if (res != null && res.statusCode in 200..299) {
            return BookHydration.parseBookList(res.body).firstOrNull()
        }
        return null
    }

    // ── Library: Continue Reading, Bookmarks, Likes, History, My Uploads ──

    suspend fun getContinueReading(userId: String, limit: Int = 20, offset: Int = 0): List<ReadingProgress> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "continue:$limit:$offset"),
            ttlMs = 30_000L,
        ) {
            if (continueViewSupported != false) {
                val res = http.executeText(
                    getRestRequest("my_continue_reading?select=*&order=updated_at.desc&limit=$limit&offset=$offset", token),
                )
                if (res.statusCode in 200..299) {
                    continueViewSupported = true
                    val arr = JSONArray(res.body.ifBlank { "[]" })
                    return@cached (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        val bookId = o.optCleanString("book_id")
                        if (bookId.isEmpty()) return@mapNotNull null
                        val oneBased = (o.optIntNullable("last_page") ?: 1).coerceAtLeast(1)
                        ReadingProgress(
                            bookId = bookId,
                            bookTitle = o.optCleanString("title", "Untitled"),
                            bookAuthor = o.optCleanString("author"),
                            coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url")),
                            lastPage = (oneBased - 1).coerceAtLeast(0),
                            totalPages = o.optIntNullable("pages") ?: 0,
                            updatedAtMillis = parseIsoMillis(o.optNullableString("updated_at")),
                        )
                    }
                }
                if (isMissingCapability(res.statusCode, res.body)) {
                    continueViewSupported = false
                }
            }

            val q = "reading_progress?select=${urlEncode("book_id,last_page,updated_at,book:books(id,title,author,pages,cover_url,category)")}" +
                "&user_id=eq.${urlEncode(userId)}&order=updated_at.desc&limit=$limit&offset=$offset"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val bookId = o.optCleanString("book_id")
                if (bookId.isEmpty()) return@mapNotNull null
                val b = o.optJSONObject("book")
                val oneBased = (o.optIntNullable("last_page") ?: 1).coerceAtLeast(1)
                ReadingProgress(
                    bookId = bookId,
                    bookTitle = b?.optCleanString("title", "Untitled") ?: "Untitled",
                    bookAuthor = b?.optCleanString("author").orEmpty(),
                    coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(b?.optNullableString("cover_url")),
                    lastPage = (oneBased - 1).coerceAtLeast(0),
                    totalPages = b?.optIntNullable("pages") ?: 0,
                    updatedAtMillis = parseIsoMillis(o.optNullableString("updated_at")),
                )
            }
        }
    }

    suspend fun upsertReadingProgress(userId: String, bookId: String, zeroBasedPage: Int) {
        val token = authRepo.getValidAccessToken() ?: return
        val oneBased = (zeroBasedPage + 1).coerceAtLeast(1)
        val payload = JSONObject()
            .put("user_id", userId)
            .put("book_id", bookId)
            .put("last_page", oneBased)
            .put("updated_at", Instant.now().toString())
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/reading_progress?on_conflict=user_id,book_id")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=merge-duplicates")
            .build()
        runCatching { http.executeText(req) }
        cache.invalidate(cache.userCacheKey(userId, "continue:"))
    }

    suspend fun getBookmarks(userId: String, limit: Int = 24, offset: Int = 0): List<Book> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "bookmarks:$limit:$offset"),
            ttlMs = 30_000L,
        ) {
            val select = "user_id,book_id,note,created_at,book:books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS})"
            val q = "bookmarks?select=${urlEncode(select)}&user_id=eq.${urlEncode(userId)}&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeJsonChecked(getRestRequest(q, token))
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val bookObj = o.optJSONObject("book") ?: return@mapNotNull null
                BookHydration.parseAndHydrateBook(bookObj)
            }
        }
    }

    suspend fun getBookmarkedIds(userId: String): Set<String> {
        val token = authRepo.getValidAccessToken() ?: return emptySet()
        return cache.cached(
            key = cache.userCacheKey(userId, "bm_ids"),
            ttlMs = 30_000L,
        ) {
            val q = "bookmarks?select=book_id&user_id=eq.${urlEncode(userId)}&limit=500"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptySet()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optNullableString("book_id") }.toSet()
        }
    }

    suspend fun setBookmark(userId: String, bookId: String, on: Boolean) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (on) {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/bookmarks")
                .post(
                    BoooqdHttpClient.jsonBody(
                        JSONObject().put("user_id", userId).put("book_id", bookId),
                    ),
                )
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates")
                .build()
            val res = http.executeText(req)
            if (res.statusCode !in 200..299 && res.statusCode != 409) {
                throw http.parseApiException(res.statusCode, res.body)
            }
        } else {
            val req = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/bookmarks" +
                        "?user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}",
                )
                .delete()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .build()
            http.executeJsonChecked(req)
        }
        cache.primeCache(cache.userCacheKey(userId, "bm:$bookId"), on)
        cache.invalidate(cache.userCacheKey(userId, "bm_ids"))
        cache.invalidate(cache.userCacheKey(userId, "bookmarks:"))
        cache.invalidate(cache.userCacheKey(userId, "libcounts"))
        cache.invalidate(cache.userCacheKey(userId, "stats"))
    }

    suspend fun getLikedBookIds(userId: String): Set<String> {
        val token = authRepo.getValidAccessToken() ?: return emptySet()
        return cache.cached(
            key = cache.userCacheKey(userId, "lk_ids"),
            ttlMs = 30_000L,
        ) {
            val q = "book_likes?select=book_id&user_id=eq.${urlEncode(userId)}&limit=500"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptySet()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optNullableString("book_id") }.toSet()
        }
    }

    suspend fun isBookLiked(userId: String, bookId: String): Boolean {
        val token = authRepo.getValidAccessToken() ?: return false
        return cache.cached(cache.userCacheKey(userId, "lk:$bookId"), 60_000L) {
            val q = "book_likes?select=book_id&user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}&limit=1"
            val res = http.executeText(getRestRequest(q, token))
            res.statusCode in 200..299 && JSONArray(res.body.ifBlank { "[]" }).length() > 0
        }
    }

    suspend fun setLike(userId: String, bookId: String, on: Boolean) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (on) {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_likes")
                .post(BoooqdHttpClient.jsonBody(JSONObject().put("user_id", userId).put("book_id", bookId)))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=ignore-duplicates")
                .build()
            val res = http.executeText(req)
            if (res.statusCode !in 200..299 && res.statusCode != 409) {
                throw http.parseApiException(res.statusCode, res.body)
            }
        } else {
            val req = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_likes" +
                        "?user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}",
                )
                .delete()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .build()
            http.executeJsonChecked(req)
        }
        cache.primeCache(cache.userCacheKey(userId, "lk:$bookId"), on)
        cache.invalidate(cache.userCacheKey(userId, "lk_ids"))
        cache.invalidate("book:$bookId")
    }

    suspend fun getMyUploads(
        userId: String,
        status: String = "all",
        limit: Int = 40,
        offset: Int = 0,
    ): List<Book> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "uploads:$status:$limit:$offset"),
            ttlMs = 30_000L,
        ) {
            val statusPart = if (status != "all") "&status=eq.${urlEncode(status)}" else ""
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_DETAIL_COLUMNS)}" +
                "&uploader_id=eq.${urlEncode(userId)}$statusPart&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeJsonChecked(getRestRequest(q, token))
            BookHydration.parseBookList(res.body)
        }
    }

    suspend fun getUserHistory(userId: String, limit: Int = 24, offset: Int = 0): List<Book> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "history:$limit:$offset"),
            ttlMs = 20_000L,
        ) {
            val select = "id,user_id,book_id,action,created_at,book:books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS})"
            val q = "history?select=${urlEncode(select)}" +
                "&user_id=eq.${urlEncode(userId)}" +
                "&action=in.(download,view,read)" +
                "&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            val seen = HashSet<String>()
            val out = ArrayList<Book>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val bookObj = o.optJSONObject("book") ?: continue
                val book = BookHydration.parseAndHydrateBook(bookObj)
                if (book.id.isNotEmpty() && seen.add(book.id)) {
                    out += book
                }
            }
            out
        }
    }

    suspend fun clearUserHistory(userId: String) {
        val token = authRepo.getValidAccessToken() ?: return
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/history?user_id=eq.${urlEncode(userId)}")
            .delete()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(userId, "history:"))
        cache.invalidate(cache.userCacheKey(userId, "libcounts"))
    }

    suspend fun getUserLibraryCounts(userId: String): UserLibraryCounts {
        val token = authRepo.getValidAccessToken() ?: return UserLibraryCounts()
        return cache.cached(
            key = cache.userCacheKey(userId, "libcounts"),
            ttlMs = 30_000L,
        ) {
            val bmCount = fetchExactCount("bookmarks?select=book_id&user_id=eq.${urlEncode(userId)}", token)
            val upCount = fetchExactCount("books?select=id&uploader_id=eq.${urlEncode(userId)}", token)
            val histCount = fetchExactCount(
                "history?select=id&user_id=eq.${urlEncode(userId)}&action=in.(download,view)",
                token,
            )
            UserLibraryCounts(bookmarks = bmCount, uploads = upCount, history = histCount)
        }
    }

    // ── Reviews ──

    suspend fun getReviews(bookId: String, limit: Int = 20, offset: Int = 0): List<BookReview> {
        val token = bearer()
        return cache.cached(
            key = "reviews:$bookId:$limit:$offset",
            ttlMs = 30_000L,
        ) {
            if (reviewFeedSupported != false) {
                val q = "review_feed?select=*&book_id=eq.${urlEncode(bookId)}&order=created_at.desc&limit=$limit&offset=$offset"
                val res = http.executeText(getRestRequest(q, token))
                if (res.statusCode in 200..299) {
                    reviewFeedSupported = true
                    val arr = JSONArray(res.body.ifBlank { "[]" })
                    return@cached (0 until arr.length()).mapNotNull { i ->
                        val o = arr.optJSONObject(i) ?: return@mapNotNull null
                        BookReview(
                            id = o.optCleanString("id"),
                            bookId = o.optCleanString("book_id", bookId),
                            authorName = o.optNullableString("reviewer_name")
                                ?: o.optNullableString("display_name")
                                ?: "Reader",
                            rating = (o.optIntNullable("rating") ?: 5).coerceIn(1, 5),
                            body = o.optCleanString("body"),
                            createdAt = o.optCleanString("created_at"),
                        )
                    }
                }
                if (isMissingCapability(res.statusCode, res.body)) {
                    reviewFeedSupported = false
                }
            }

            val q = "book_reviews?select=${urlEncode("id,book_id,user_id,rating,body,status,created_at,profiles(display_name)")}" +
                "&book_id=eq.${urlEncode(bookId)}&status=eq.visible&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val prof = o.optJSONObject("profiles")
                BookReview(
                    id = o.optCleanString("id"),
                    bookId = o.optCleanString("book_id", bookId),
                    authorName = prof?.optNullableString("display_name") ?: "Reader",
                    rating = (o.optIntNullable("rating") ?: 5).coerceIn(1, 5),
                    body = o.optCleanString("body"),
                    createdAt = o.optCleanString("created_at"),
                )
            }
        }
    }

    suspend fun addReview(
        bookId: String,
        userId: String,
        authorName: String,
        rating: Int,
        body: String,
    ): BookReview {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val payload = JSONObject()
            .put("book_id", bookId)
            .put("user_id", userId)
            .put("rating", rating.coerceIn(1, 5))
            .put("body", body.trim())
            .put("status", "visible")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_reviews?on_conflict=book_id,user_id")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=merge-duplicates,return=representation")
            .build()
        val res = http.executeJsonChecked(req)
        cache.invalidate("reviews:$bookId")
        cache.invalidate("book:$bookId")
        val o = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
        return BookReview(
            id = o?.optCleanString("id").orEmpty(),
            bookId = bookId,
            authorName = authorName.ifBlank { "Reader" },
            rating = rating.coerceIn(1, 5),
            body = body.trim(),
            createdAt = o?.optCleanString("created_at").orEmpty(),
        )
    }

    // ── Cloud Page Marks (`page_marks`) ──

    suspend fun getBookPageMarks(userId: String, bookId: String): List<CloudPageMark> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "pagemarks:$bookId"),
            ttlMs = 60_000L,
        ) {
            val q = "page_marks?select=*&user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}" +
                "&order=page_number.asc,created_at.asc"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                CloudPageMark(
                    id = o.optCleanString("id"),
                    bookId = o.optCleanString("book_id", bookId),
                    pageNumber = (o.optIntNullable("page_number") ?: 1).coerceAtLeast(1),
                    markType = o.optCleanString("mark_type", "bookmark"),
                    color = o.optCleanString("color", "amber"),
                    note = o.optNullableString("note"),
                    rectJson = o.opt("rect")?.takeIf { it != JSONObject.NULL }?.toString(),
                )
            }
        }
    }

    suspend fun upsertPageBookmark(
        userId: String,
        bookId: String,
        oneBasedPage: Int,
        color: String = "amber",
        note: String? = null,
    ) {
        val token = authRepo.getValidAccessToken() ?: return
        val page = oneBasedPage.coerceAtLeast(1)
        val cleanNote = note?.trim()?.take(500)?.ifEmpty { null }
        val existingQ = "page_marks?select=id&user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}" +
            "&page_number=eq.$page&mark_type=eq.bookmark&limit=1"
        val existingRes = http.executeText(getRestRequest(existingQ, token))
        val existingId = if (existingRes.statusCode in 200..299) {
            JSONArray(existingRes.body.ifBlank { "[]" }).optJSONObject(0)?.optNullableString("id")
        } else null

        if (existingId != null) {
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks?id=eq.${urlEncode(existingId)}&user_id=eq.${urlEncode(userId)}")
                .patch(BoooqdHttpClient.jsonBody(JSONObject().put("color", color).put("note", cleanNote ?: JSONObject.NULL)))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .build()
            http.executeJsonChecked(req)
        } else {
            val payload = JSONObject()
                .put("user_id", userId)
                .put("book_id", bookId)
                .put("page_number", page)
                .put("mark_type", "bookmark")
                .put("color", color)
                .put("note", cleanNote ?: JSONObject.NULL)
                .put("rect", JSONObject.NULL)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks")
                .post(BoooqdHttpClient.jsonBody(payload))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .build()
            http.executeJsonChecked(req)
        }
        cache.invalidate(cache.userCacheKey(userId, "pagemarks:$bookId"))
    }

    suspend fun deletePageBookmark(userId: String, bookId: String, oneBasedPage: Int) {
        val token = authRepo.getValidAccessToken() ?: return
        val page = oneBasedPage.coerceAtLeast(1)
        val req = Request.Builder()
            .url(
                "${OpenShelfConfig.SUPABASE_URL}/rest/v1/page_marks" +
                    "?user_id=eq.${urlEncode(userId)}&book_id=eq.${urlEncode(bookId)}" +
                    "&page_number=eq.$page&mark_type=eq.bookmark",
            )
            .delete()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(userId, "pagemarks:$bookId"))
    }

    // ── Notifications, Announcements, SiteSettings, Reports ──

    suspend fun getUserNotifications(userId: String, limit: Int = 30, offset: Int = 0): List<AppNotification> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(
            key = cache.userCacheKey(userId, "notifs:$limit:$offset"),
            ttlMs = 20_000L,
        ) {
            val q = "notifications?select=${urlEncode("id,kind,title,body,link,is_read,created_at")}" +
                "&user_id=eq.${urlEncode(userId)}&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                AppNotification(
                    id = o.opt("id")?.toString().orEmpty(),
                    title = o.optCleanString("title"),
                    body = o.optCleanString("body"),
                    isRead = o.optBooleanOrFalse("is_read"),
                    createdAt = o.optCleanString("created_at"),
                )
            }
        }
    }

    suspend fun markAllNotificationsRead(userId: String) {
        val token = authRepo.getValidAccessToken() ?: return
        val req = Request.Builder()
            .url(
                "${OpenShelfConfig.SUPABASE_URL}/rest/v1/notifications" +
                    "?user_id=eq.${urlEncode(userId)}&is_read=eq.false",
            )
            .patch(BoooqdHttpClient.jsonBody(JSONObject().put("is_read", true)))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(userId, "notifs:"))
        cache.invalidate(cache.userCacheKey(userId, "stats"))
    }

    suspend fun getActiveAnnouncement(): Announcement? {
        return cache.cachedSWR(
            key = "announcement",
            freshTtlMs = 5 * 60_000L,
            staleTtlMs = 15 * 60_000L,
        ) {
            val nowIso = Instant.now().toString()
            val orClause = urlEncode("(ends_at.is.null,ends_at.gte.$nowIso)")
            val q = "announcements?select=*&starts_at=lte.${urlEncode(nowIso)}&or=$orClause&limit=1"
            val res = http.executeText(getRestRequest(q, bearer()))
            if (res.statusCode !in 200..299) return@cachedSWR null
            val o = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0) ?: return@cachedSWR null
            Announcement(
                id = o.optCleanString("id"),
                title = o.optCleanString("title"),
                message = o.optNullableString("body") ?: o.optCleanString("message"),
                kind = o.optCleanString("level", "info"),
            )
        }
    }

    suspend fun getSiteSettings(): SiteSettings {
        return cache.cachedSWR(
            key = "site_settings",
            freshTtlMs = 5 * 60_000L,
            staleTtlMs = 15 * 60_000L,
        ) {
            val res = http.executeText(getRestRequest("site_settings?select=*", bearer()))
            if (res.statusCode !in 200..299) return@cachedSWR SiteSettings()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            val map = HashMap<String, Any?>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optCleanString("key")
                if (key.isNotEmpty()) map[key] = o.opt("value")
            }
            val rawSiteName = (map["site_name"] as? String)?.trim().orEmpty()
            val cleanSiteName = if (rawSiteName.isEmpty() || LEGACY_SITE_NAMES.containsMatchIn(rawSiteName)) {
                "boooqd"
            } else {
                rawSiteName
            }
            SiteSettings(
                siteName = cleanSiteName,
                siteLogoUrl = (map["site_logo_url"] as? String)?.trim()?.ifEmpty { null },
                siteTagline = (map["site_tagline"] as? String)?.trim(),
                siteHideTitle = (map["site_hide_title"] as? Boolean) ?: false,
                googleClientId = (map["google_client_id"] as? String)?.trim()?.ifEmpty { null },
                maintenanceMode = (map["maintenance_mode"] as? Boolean) ?: false,
                registrationOpen = (map["registration_open"] as? Boolean) ?: true,
                uploadsEnabled = (map["uploads_enabled"] as? Boolean) ?: true,
                reviewsEnabled = (map["reviews_enabled"] as? Boolean) ?: true,
                maxUploadMb = (map["max_upload_mb"] as? Number)?.toInt() ?: 500,
                dailyJobsPerUser = (map["daily_jobs_per_user"] as? Number)?.toInt() ?: 20,
            )
        }
    }

    suspend fun submitReport(
        reporterId: String,
        targetType: String = "book",
        targetId: String,
        reason: String,
        details: String,
    ) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val payload = JSONObject()
            .put("reporter_id", reporterId)
            .put("target_type", targetType)
            .put("target_id", targetId)
            .put("reason", reason)
            .put("details", details.trim().ifEmpty { JSONObject.NULL })
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate("admin:reports:")
        cache.invalidate("admin:stats")
    }

    suspend fun fetchExactCount(pathWithFilter: String, bearerToken: String): Int {
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/$pathWithFilter")
            .head()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .header("Prefer", "count=exact")
            .build()
        val res = runCatching { http.executeText(req) }.getOrNull() ?: return 0
        val contentRange = res.headers["content-range"].orEmpty()
        val totalStr = contentRange.substringAfter("/", "").trim()
        return totalStr.toIntOrNull() ?: 0
    }

    private fun getRestRequest(pathAndQuery: String, bearerToken: String): Request =
        Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/$pathAndQuery")
            .get()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .build()

    private fun postRpcRequest(fnName: String, body: JSONObject, bearerToken: String): Request =
        Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/rpc/$fnName")
            .post(BoooqdHttpClient.jsonBody(body))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .header("Content-Type", "application/json")
            .build()

    private fun isMissingCapability(statusCode: Int, body: String): Boolean {
        if (statusCode == 404) return true
        val lower = body.lowercase(Locale.US)
        return lower.contains("pgrst202") ||
            lower.contains("42883") ||
            lower.contains("42p01") ||
            lower.contains("does not exist") ||
            lower.contains("schema cache")
    }

    private fun parseIsoMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(0L)
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private val LEGACY_SITE_NAMES = Regex("^(open\\s*shelf|ওপেন\\s*শেল্ফ|e-?book\\s*bd|ই-?বুক\\s*বিডি)$", RegexOption.IGNORE_CASE)
    }
}
