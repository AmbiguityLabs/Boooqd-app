package com.example.openshelf.data

import com.example.openshelf.model.AdminStats
import com.example.openshelf.model.AuthorDirectoryPage
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveEmbeddedMeta
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.Category
import com.example.openshelf.model.CollectionBookItem
import com.example.openshelf.model.TopUserSummary
import com.example.openshelf.model.UserProfile
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.Instant
import java.util.Locale
import java.util.UUID

data class MyCollectionsResult(
    val owned: List<BookCollection> = emptyList(),
    val saved: List<BookCollection> = emptyList(),
)

data class CollectionDetailResult(
    val collection: BookCollection,
    val items: List<CollectionBookItem> = emptyList(),
    val books: List<Book> = emptyList(),
)

data class AuthorBooksResult(
    val books: List<Book> = emptyList(),
    val avatarUrl: String? = null,
    val bio: String? = null,
)

data class AuthorFollowSyncResult(
    val followed: Set<String> = emptySet(),
    val notified: Set<String> = emptySet(),
    val fromDb: Boolean = false,
)

/**
 * Step 4: Supabase Community, Collections, Requests, Authors, Top Users & Admin DB Layer
 * Mirrors BookvoidBd `src/api/collections.ts` + request/author/admin sections of `src/api/supabase.ts`.
 */
class SupabaseCommunityRepository(
    private val http: BoooqdHttpClient,
    private val cache: BoooqdCache,
    private val store: LocalShelfStore,
    private val authRepo: SupabaseAuthRepository,
    private val catalogRepo: SupabaseCatalogRepository,
) {
    @Volatile
    private var getPublicCollectionsRpcAvailable: Boolean? = null

    @Volatile
    private var getPublicCollectionsByOwnerRpcAvailable: Boolean? = null

    @Volatile
    private var getCollectionDetailRpcAvailable: Boolean? = null

    @Volatile
    private var reorderCollectionBooksRpcAvailable: Boolean? = null

    @Volatile
    private var toggleCollectionSaveRpcAvailable: Boolean? = null

    @Volatile
    private var topRequestsRpcAvailable: Boolean? = null

    @Volatile
    private var bookRequestsCoverColAvailable: Boolean? = null

    @Volatile
    private var fulfillRequestRpcAvailable: Boolean? = null

    @Volatile
    private var rejectRequestRpcAvailable: Boolean? = null

    @Volatile
    private var authorsTableAvailable: Boolean? = null

    @Volatile
    private var authorFollowsTableAvailable: Boolean? = null

    @Volatile
    private var adminStatsRpcAvailable: Boolean? = null

    @Volatile
    private var banUserRpcAvailable: Boolean? = null

    @Volatile
    private var unbanUserRpcAvailable: Boolean? = null

    @Volatile
    private var booksSlugColAvailable: Boolean? = null

    private suspend fun bearer(): String =
        authRepo.getValidAccessToken() ?: OpenShelfConfig.SUPABASE_ANON_KEY

    // ════════════════════════════════════════════════════════════════════════
    // Collections & Somogro
    // ════════════════════════════════════════════════════════════════════════

    suspend fun getPublicCollections(
        kind: String = "all",
        query: String = "",
        featuredOnly: Boolean = false,
        sort: String = "popular",
        limit: Int = 18,
        offset: Int = 0,
    ): List<BookCollection> {
        val cleanQ = query.trim()
        val cacheKey = "collections:pub:${cache.activeAuthScope}:$kind:$cleanQ:${if (featuredOnly) 1 else 0}:$sort:$limit:$offset"
        return cache.cachedSWR(
            key = cacheKey,
            freshTtlMs = 60_000L,
            staleTtlMs = 300_000L,
        ) {
            val token = bearer()
            if (getPublicCollectionsRpcAvailable != false) {
                val rpcBody = JSONObject()
                    .put("p_kind", if (kind == "all") JSONObject.NULL else kind)
                    .put("p_q", cleanQ.ifEmpty { JSONObject.NULL })
                    .put("p_featured", if (featuredOnly) true else JSONObject.NULL)
                    .put("p_sort", sort)
                    .put("p_limit", limit)
                    .put("p_offset", offset)
                val rpcRes = http.executeText(postRpcRequest("get_public_collections", rpcBody, token))
                if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                    getPublicCollectionsRpcAvailable = true
                    val normalized = parseCollectionArray(rpcRes.body, publicOnly = true)
                    return@cachedSWR hydrateMissingPreviewCovers(normalized, token)
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    getPublicCollectionsRpcAvailable = false
                }
            }

            val selectExpr = "*,profiles(display_name,username,avatar_url),collection_books(collection_id,book_id,position,added_at,books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS}))"
            val params = ArrayList<String>()
            params += "select=${urlEncode(selectExpr)}"
            params += "is_public=eq.true"
            val safeQ = BookHydration.sanitizeFilterQuery(cleanQ)
            if (safeQ.isNotEmpty()) {
                params += "name=ilike.${urlEncode("*$safeQ*")}"
            }
            params += "order=created_at.desc"
            params += "limit=$limit"
            params += "offset=$offset"

            val res = http.executeText(getRestRequest("collections?${params.joinToString("&")}", token))
            if (res.statusCode !in 200..299) {
                if (isMissingCapability(res.statusCode, res.body)) return@cachedSWR emptyList()
                throw http.parseApiException(res.statusCode, res.body)
            }
            var rows = parseCollectionArray(res.body, publicOnly = true)
            if (kind != "all") rows = rows.filter { it.kind == kind }
            if (featuredOnly) rows = rows.filter { it.isFeatured }
            rows = when (sort) {
                "books" -> rows.sortedByDescending { it.bookCount }
                "popular" -> rows.sortedWith(compareByDescending<BookCollection> { it.saveCount }.thenByDescending { it.bookCount })
                else -> rows
            }
            hydrateMissingPreviewCovers(rows, token)
        }
    }

    suspend fun getPublicCollectionsByOwner(ownerId: String, limit: Int = 24): List<BookCollection> {
        if (ownerId.isBlank()) return emptyList()
        val cacheKey = "collections:owner:${cache.activeAuthScope}:$ownerId:$limit"
        return cache.cached(key = cacheKey, ttlMs = 35_000L) {
            val token = bearer()
            if (getPublicCollectionsByOwnerRpcAvailable != false) {
                val rpcBody = JSONObject()
                    .put("p_owner_id", ownerId)
                    .put("p_limit", limit)
                val rpcRes = http.executeText(postRpcRequest("get_public_collections_by_owner", rpcBody, token))
                if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                    getPublicCollectionsByOwnerRpcAvailable = true
                    return@cached hydrateMissingPreviewCovers(parseCollectionArray(rpcRes.body, publicOnly = true), token)
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    getPublicCollectionsByOwnerRpcAvailable = false
                }
            }

            val selectExpr = "*,collection_books(collection_id,book_id,position,added_at,books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS}))"
            val q = "collections?select=${urlEncode(selectExpr)}&owner_id=eq.${urlEncode(ownerId)}&is_public=eq.true&order=updated_at.desc&limit=$limit"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val sorted = parseCollectionArray(res.body, publicOnly = true)
                .sortedWith(compareByDescending<BookCollection> { it.profilePinned }.thenByDescending { it.saveCount })
            hydrateMissingPreviewCovers(sorted, token)
        }
    }

    suspend fun getMyCollections(userId: String): MyCollectionsResult {
        val token = authRepo.getValidAccessToken() ?: return MyCollectionsResult()
        return cache.cached(key = cache.userCacheKey(userId, "collections:mine"), ttlMs = 25_000L) {
            val ownedSelect = "*,collection_books(collection_id,book_id,position,added_at,books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS}))"
            val ownedUrl = "collections?select=${urlEncode(ownedSelect)}&owner_id=eq.${urlEncode(userId)}&order=updated_at.desc"
            val ownedRes = http.executeText(getRestRequest(ownedUrl, token))
            val owned = if (ownedRes.statusCode in 200..299) {
                parseCollectionArray(ownedRes.body, publicOnly = false)
                    .sortedWith(compareByDescending<BookCollection> { it.profilePinned })
            } else {
                emptyList()
            }

            val savedSelect = "collection_id,collections(*,profiles(display_name,username,avatar_url),collection_books(collection_id,book_id,position,added_at,books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS})))"
            val savedUrl = "collection_saves?select=${urlEncode(savedSelect)}&user_id=eq.${urlEncode(userId)}&order=created_at.desc"
            val savedRes = http.executeText(getRestRequest(savedUrl, token))
            val saved = if (savedRes.statusCode in 200..299) {
                val arr = JSONArray(savedRes.body.ifBlank { "[]" })
                (0 until arr.length()).mapNotNull { i ->
                    val colObj = arr.optJSONObject(i)?.optJSONObject("collections") ?: return@mapNotNull null
                    parseCollectionDetail(colObj, publicOnly = true).collection.copy(iSaved = true)
                }
            } else {
                emptyList()
            }
            MyCollectionsResult(owned = owned, saved = saved)
        }
    }

    suspend fun getCollectionDetail(idOrSlug: String): CollectionDetailResult? {
        val cleanKey = idOrSlug.trim()
        if (cleanKey.isEmpty()) return null
        return cache.cached(key = "collections:detail:${cache.activeAuthScope}:$cleanKey", ttlMs = 20_000L) {
            val token = bearer()
            if (getCollectionDetailRpcAvailable != false) {
                val rpcRes = http.executeText(
                    postRpcRequest("get_collection_detail", JSONObject().put("p_id_or_slug", cleanKey), token),
                )
                if (rpcRes.statusCode in 200..299) {
                    val trimmed = rpcRes.body.trim()
                    if (trimmed.startsWith("{")) {
                        getCollectionDetailRpcAvailable = true
                        return@cached parseCollectionDetail(JSONObject(trimmed), publicOnly = false)
                    } else if (trimmed.startsWith("[")) {
                        val first = JSONArray(trimmed).optJSONObject(0)
                        if (first != null) {
                            getCollectionDetailRpcAvailable = true
                            return@cached parseCollectionDetail(first, publicOnly = false)
                        }
                    }
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    getCollectionDetailRpcAvailable = false
                }
            }

            val isUuid = UUID_RE.matches(cleanKey)
            val filter = if (isUuid) "id=eq.${urlEncode(cleanKey)}" else "slug=eq.${urlEncode(cleanKey)}"
            val selectExpr = "*,profiles(display_name,username,avatar_url),collection_books(collection_id,book_id,position,added_at,books(${OpenShelfConfig.BOOK_PUBLIC_COLUMNS}))"
            val res = http.executeText(getRestRequest("collections?$filter&select=${urlEncode(selectExpr)}&limit=1", token))
            if (res.statusCode !in 200..299) return@cached null
            val obj = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0) ?: return@cached null
            parseCollectionDetail(obj, publicOnly = false)
        }
    }

    suspend fun getBookPublicCollections(bookId: String): List<BookCollection> {
        if (bookId.isBlank()) return emptyList()
        return cache.cached(key = "collections:for_book:${cache.activeAuthScope}:$bookId", ttlMs = 30_000L) {
            val token = bearer()
            val selectExpr = "collection_id,collections!inner(id,owner_id,slug,name,description,kind,author_focus,cover_url,accent_tone,is_public,book_count,save_count,created_at,updated_at,profiles(display_name,username,avatar_url))"
            val q = "collection_books?select=${urlEncode(selectExpr)}&book_id=eq.${urlEncode(bookId)}&collections.is_public=eq.true&limit=8"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            val seen = HashSet<String>()
            val out = ArrayList<BookCollection>()
            for (i in 0 until arr.length()) {
                val colObj = arr.optJSONObject(i)?.optJSONObject("collections") ?: continue
                val col = parseCollectionDetail(colObj, publicOnly = true).collection
                if (col.id.isNotEmpty() && seen.add(col.id)) {
                    out += col
                }
            }
            out
        }
    }

    suspend fun createCollection(
        ownerId: String,
        name: String,
        description: String? = null,
        kind: String = "somogro",
        authorFocus: String? = null,
        accentTone: String = "evergreen",
        isPublic: Boolean = true,
        profilePinned: Boolean = false,
    ): BookCollection {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val basePayload = JSONObject()
            .put("owner_id", ownerId)
            .put("name", name.trim())
            .put("description", description?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            .put("is_public", isPublic)
        val extPayload = JSONObject(basePayload.toString())
            .put("kind", kind)
            .put("author_focus", authorFocus?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            .put("accent_tone", accentTone)
            .put("profile_pinned", profilePinned)

        var res = http.executeText(postRestInsert("collections", extPayload, token))
        if (res.statusCode !in 200..299 && isMissingCapability(res.statusCode, res.body)) {
            res = http.executeText(postRestInsert("collections", basePayload, token))
        }
        if (res.statusCode !in 200..299) {
            throw http.parseApiException(res.statusCode, res.body)
        }
        val row = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
            ?: throw AppApiException(500, "collection_create", "Empty response")

        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:owner:")
        cache.emitCollectionsChanged()
        return parseCollectionDetail(row, publicOnly = false).collection
    }

    suspend fun updateCollection(
        collectionId: String,
        ownerId: String,
        name: String? = null,
        description: String? = null,
        kind: String? = null,
        authorFocus: String? = null,
        accentTone: String? = null,
        isPublic: Boolean? = null,
        profilePinned: Boolean? = null,
    ): BookCollection {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val baseUpdates = JSONObject()
        name?.let { baseUpdates.put("name", it.trim()) }
        if (description != null) baseUpdates.put("description", description.trim().ifEmpty { null } ?: JSONObject.NULL)
        isPublic?.let { baseUpdates.put("is_public", it) }

        val extUpdates = JSONObject(baseUpdates.toString())
        kind?.let { extUpdates.put("kind", it) }
        if (authorFocus != null) extUpdates.put("author_focus", authorFocus.trim().ifEmpty { null } ?: JSONObject.NULL)
        accentTone?.let { extUpdates.put("accent_tone", it) }
        profilePinned?.let { extUpdates.put("profile_pinned", it) }

        val targetUrl = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections?id=eq.${urlEncode(collectionId)}"
        var res = http.executeText(patchRestRequest(targetUrl, extUpdates, token, returnRep = true))
        if (res.statusCode !in 200..299 && isMissingCapability(res.statusCode, res.body) && baseUpdates.length() > 0) {
            res = http.executeText(patchRestRequest(targetUrl, baseUpdates, token, returnRep = true))
        }
        if (res.statusCode !in 200..299) {
            throw http.parseApiException(res.statusCode, res.body)
        }
        val row = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
            ?: throw AppApiException(500, "collection_update", "Empty response")

        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:owner:")
        cache.invalidate("collections:detail:")
        cache.emitCollectionsChanged()
        return parseCollectionDetail(row, publicOnly = false).collection
    }

    suspend fun deleteCollection(collectionId: String, ownerId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections?id=eq.${urlEncode(collectionId)}")
            .delete()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:owner:")
        cache.invalidate("collections:detail:")
        cache.emitCollectionsChanged()
    }

    suspend fun addBookToCollection(
        collectionId: String,
        bookId: String,
        ownerId: String,
        volumeLabel: String? = null,
        curatorNote: String? = null,
        position: Int = 0,
    ) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val baseRow = JSONObject()
            .put("collection_id", collectionId)
            .put("book_id", bookId)
            .put("position", position)
        val extRow = JSONObject(baseRow.toString())
            .put("volume_label", volumeLabel?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            .put("curator_note", curatorNote?.trim()?.ifEmpty { null } ?: JSONObject.NULL)

        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books?on_conflict=collection_id,book_id"
        var res = http.executeText(
            Request.Builder()
                .url(url)
                .post(BoooqdHttpClient.jsonBody(extRow))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates")
                .build(),
        )
        if (res.statusCode !in 200..299 && isMissingCapability(res.statusCode, res.body)) {
            res = http.executeText(
                Request.Builder()
                    .url(url)
                    .post(BoooqdHttpClient.jsonBody(baseRow))
                    .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                    .header("Authorization", "Bearer $token")
                    .header("Content-Type", "application/json")
                    .header("Prefer", "resolution=merge-duplicates")
                    .build(),
            )
        }
        if (res.statusCode !in 200..299) throw http.parseApiException(res.statusCode, res.body)

        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:detail:")
        cache.emitCollectionsChanged()
    }

    suspend fun removeBookFromCollection(collectionId: String, bookId: String, ownerId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val req = Request.Builder()
            .url(
                "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books" +
                    "?collection_id=eq.${urlEncode(collectionId)}&book_id=eq.${urlEncode(bookId)}",
            )
            .delete()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:detail:")
        cache.emitCollectionsChanged()
    }

    suspend fun reorderCollectionBooks(collectionId: String, bookIds: List<String>, ownerId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        var fellBack = reorderCollectionBooksRpcAvailable == false
        if (reorderCollectionBooksRpcAvailable != false) {
            val rpcBody = JSONObject()
                .put("p_collection_id", collectionId)
                .put("p_book_ids", JSONArray(bookIds))
            val res = http.executeText(postRpcRequest("reorder_collection_books", rpcBody, token))
            if (res.statusCode in 200..299) {
                reorderCollectionBooksRpcAvailable = true
            } else if (isMissingCapability(res.statusCode, res.body)) {
                reorderCollectionBooksRpcAvailable = false
                fellBack = true
            } else {
                throw http.parseApiException(res.statusCode, res.body)
            }
        }
        if (fellBack) {
            bookIds.forEachIndexed { idx, bid ->
                val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_books" +
                    "?collection_id=eq.${urlEncode(collectionId)}&book_id=eq.${urlEncode(bid)}"
                runCatching {
                    http.executeText(patchRestRequest(url, JSONObject().put("position", idx + 1), token))
                }
            }
        }
        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:detail:")
        cache.emitCollectionsChanged()
    }

    suspend fun reorderProfileCollections(ownerId: String, orderedIds: List<String>) {
        val token = authRepo.getValidAccessToken() ?: return
        orderedIds.forEachIndexed { idx, id ->
            val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collections" +
                "?id=eq.${urlEncode(id)}&owner_id=eq.${urlEncode(ownerId)}"
            runCatching {
                http.executeText(patchRestRequest(url, JSONObject().put("profile_order", idx + 1), token))
            }
        }
        cache.invalidate(cache.userCacheKey(ownerId, "collections:"))
        cache.invalidate("collections:owner:")
        cache.emitCollectionsChanged()
    }

    suspend fun toggleCollectionSave(collectionId: String, userId: String): Pair<Boolean, Int> {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (toggleCollectionSaveRpcAvailable != false) {
            val res = http.executeText(
                postRpcRequest("toggle_collection_save", JSONObject().put("p_collection_id", collectionId), token),
            )
            if (res.statusCode in 200..299 && res.body.trim().startsWith("{")) {
                toggleCollectionSaveRpcAvailable = true
                val o = JSONObject(res.body)
                cache.invalidate(cache.userCacheKey(userId, "collections:"))
                cache.emitCollectionsChanged()
                return o.optBooleanOrFalse("saved") to (o.optIntNullable("save_count") ?: 0)
            }
            if (isMissingCapability(res.statusCode, res.body)) {
                toggleCollectionSaveRpcAvailable = false
            }
        }

        val checkUrl = "collection_saves?select=collection_id&user_id=eq.${urlEncode(userId)}&collection_id=eq.${urlEncode(collectionId)}&limit=1"
        val checkRes = http.executeText(getRestRequest(checkUrl, token))
        val exists = checkRes.statusCode in 200..299 && JSONArray(checkRes.body.ifBlank { "[]" }).length() > 0
        val out = if (exists) {
            val delReq = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_saves" +
                        "?user_id=eq.${urlEncode(userId)}&collection_id=eq.${urlEncode(collectionId)}",
                )
                .delete()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .build()
            http.executeJsonChecked(delReq)
            false to 0
        } else {
            val insReq = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/collection_saves")
                .post(
                    BoooqdHttpClient.jsonBody(
                        JSONObject().put("user_id", userId).put("collection_id", collectionId),
                    ),
                )
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .build()
            http.executeJsonChecked(insReq)
            true to 1
        }
        cache.invalidate(cache.userCacheKey(userId, "collections:"))
        cache.emitCollectionsChanged()
        return out
    }

    suspend fun buildCatalogPreviewCollections(): List<BookCollection> {
        return cache.cached(
            key = "collections:catalog_preview",
            ttlMs = 120_000L,
            shouldCache = { it.isNotEmpty() },
        ) {
            val books = catalogRepo.searchBooks(sort = BookSort.POPULAR, limit = 24)
            if (books.isEmpty()) return@cached emptyList()
            val groups = LinkedHashMap<String, MutableList<Book>>()
            for (b in books) {
                val key = b.category.trim().ifEmpty { "Featured Reads" }
                groups.getOrPut(key) { ArrayList() }.add(b)
            }
            val tones = listOf("evergreen", "rust", "indigo", "amber", "crimson")
            val kinds = listOf("series", "somogro", "curated")
            groups.entries.take(6).mapIndexed { idx, (cat, list) ->
                BookCollection(
                    id = "preview-${idx + 1}",
                    name = "$cat — Booklist",
                    description = "Curated reading list of ${list.size} books in $cat.",
                    kind = kinds[idx % kinds.size],
                    authorFocus = list.firstOrNull()?.author ?: cat,
                    accentTone = tones[idx % tones.size],
                    isPublic = true,
                    isFeatured = idx == 0,
                    bookIds = list.map { it.id },
                    previewCovers = list.map { it.coverUrl },
                    bookCount = list.size,
                    slug = "preview-${idx + 1}",
                    ownerName = "boooqd",
                )
            }
        }
    }

    private suspend fun hydrateMissingPreviewCovers(
        collections: List<BookCollection>,
        token: String,
    ): List<BookCollection> {
        val targetIds = collections
            .filter { c -> c.bookCount > 0 && c.previewCovers.filterNotNull().isEmpty() }
            .map { it.id }
        if (targetIds.isEmpty()) return collections

        val inFilter = targetIds.joinToString(",") { it }
        val selectExpr = "collection_id,book_id,position,books(id,title,author,category,cover_url,status,is_private)"
        val q = "collection_books?select=${urlEncode(selectExpr)}&collection_id=in.($inFilter)&order=position.asc&limit=${minOf(targetIds.size * 40, 400)}"
        val res = runCatching { http.executeText(getRestRequest(q, token)) }.getOrNull() ?: return collections
        if (res.statusCode !in 200..299) return collections

        val byCollIds = HashMap<String, MutableList<String>>()
        val byCollCovers = HashMap<String, MutableList<String?>>()
        val arr = JSONArray(res.body.ifBlank { "[]" })
        for (i in 0 until arr.length()) {
            val row = arr.optJSONObject(i) ?: continue
            val cid = row.optCleanString("collection_id")
            val b = row.optJSONObject("books") ?: continue
            val status = b.optCleanString("status", "approved")
            if (status != "approved" || b.optBooleanOrFalse("is_private")) continue
            val bid = b.optCleanString("id")
            val cov = OpenShelfConfig.normalizeWorkerCoverUrl(b.optNullableString("cover_url"))
            if (cid.isNotEmpty() && bid.isNotEmpty()) {
                byCollIds.getOrPut(cid) { ArrayList() }.add(bid)
                byCollCovers.getOrPut(cid) { ArrayList() }.add(cov)
            }
        }
        return collections.map { c ->
            val covers = byCollCovers[c.id]
            val ids = byCollIds[c.id]
            if (covers.isNullOrEmpty() && ids.isNullOrEmpty()) c
            else c.copy(
                bookIds = ids ?: c.bookIds,
                previewCovers = covers ?: c.previewCovers,
            )
        }
    }

    private fun parseCollectionArray(rawJson: String, publicOnly: Boolean): List<BookCollection> {
        val arr = JSONArray(rawJson.ifBlank { "[]" })
        val out = ArrayList<BookCollection>(arr.length())
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            out += parseCollectionDetail(obj, publicOnly).collection
        }
        return out
    }

    private fun parseCollectionDetail(raw: JSONObject, publicOnly: Boolean): CollectionDetailResult {
        val id = raw.optCleanString("id")
        val itemsArr = raw.optJSONArray("collection_books") ?: raw.optJSONArray("items") ?: JSONArray()
        val items = ArrayList<CollectionBookItem>(itemsArr.length())
        for (i in 0 until itemsArr.length()) {
            val it = itemsArr.optJSONObject(i) ?: continue
            val bookObj = it.optJSONObject("book") ?: it.optJSONObject("books") ?: continue
            val status = bookObj.optCleanString("status", "approved")
            val priv = bookObj.optBooleanOrFalse("is_private")
            if (publicOnly && (status != "approved" || priv)) continue
            val book = BookHydration.parseAndHydrateBook(bookObj)
            items += CollectionBookItem(
                collectionId = it.optCleanString("collection_id", id),
                bookId = it.optCleanString("book_id", book.id),
                position = it.optIntNullable("position") ?: (i + 1),
                volumeLabel = it.optNullableString("volume_label"),
                curatorNote = it.optNullableString("curator_note"),
                addedAt = it.optCleanString("added_at", raw.optCleanString("created_at")),
                book = book,
            )
        }
        items.sortBy { it.position }

        val previewCovers: List<String?> = if (items.isNotEmpty()) {
            items.map { it.book.coverUrl }
        } else {
            val pcArr = raw.optJSONArray("preview_covers")
            if (pcArr != null) {
                (0 until pcArr.length()).map { idx ->
                    val el = pcArr.opt(idx)
                    when (el) {
                        is JSONObject -> OpenShelfConfig.normalizeWorkerCoverUrl(el.optNullableString("cover_url"))
                        is String -> OpenShelfConfig.normalizeWorkerCoverUrl(el.takeIf { it.isNotBlank() && it != "null" })
                        else -> null
                    }
                }
            } else {
                emptyList()
            }
        }

        val profObj = raw.optJSONObject("profiles")
        val ownerName = raw.optNullableString("owner_name") ?: profObj?.optNullableString("display_name")
        val ownerUsername = raw.optNullableString("owner_username") ?: profObj?.optNullableString("username")
        val ownerAvatar = OpenShelfConfig.normalizeWorkerCoverUrl(
            raw.optNullableString("owner_avatar") ?: profObj?.optNullableString("avatar_url"),
        )

        val col = BookCollection(
            id = id,
            name = raw.optCleanString("name", "Booklist"),
            description = raw.optNullableString("description"),
            kind = raw.optCleanString("kind", "somogro"),
            authorFocus = raw.optNullableString("author_focus"),
            accentTone = raw.optCleanString("accent_tone", "evergreen"),
            coverUrl = OpenShelfConfig.normalizeWorkerCoverUrl(raw.optNullableString("cover_url")),
            isPublic = raw.optBooleanOrFalse("is_public", default = true),
            isLocal = false,
            ownerId = raw.optCleanString("owner_id"),
            saveCount = raw.optIntNullable("save_count") ?: 0,
            iSaved = raw.optBooleanOrFalse("i_saved"),
            bookIds = items.map { it.book.id },
            previewCovers = previewCovers,
            bookCount = raw.optIntNullable("book_count") ?: items.size,
            slug = raw.optNullableString("slug"),
            ownerName = ownerName,
            ownerUsername = ownerUsername,
            ownerAvatar = ownerAvatar,
            isFeatured = raw.optBooleanOrFalse("is_featured"),
            profilePinned = raw.optBooleanOrFalse("profile_pinned"),
        )
        return CollectionDetailResult(
            collection = col,
            items = items,
            books = items.map { it.book },
        )
    }

    // ════════════════════════════════════════════════════════════════════════
    // Book Requests & Voting
    // ════════════════════════════════════════════════════════════════════════

    suspend fun getTopRequests(
        status: String? = "open",
        sort: String = "votes",
        categoryId: Int? = null,
        limit: Int = 30,
        offset: Int = 0,
    ): List<BookRequest> {
        val cacheKey = "requests:${cache.activeAuthScope}:${status ?: "all"}:$sort:${categoryId ?: "all"}:$limit:$offset"
        return cache.cachedSWR(key = cacheKey, freshTtlMs = 35_000L, staleTtlMs = 120_000L) {
            val token = bearer()
            if (status != null && topRequestsRpcAvailable != false) {
                val rpcBody = JSONObject()
                    .put("p_status", status)
                    .put("p_sort", sort)
                    .put("p_limit", limit)
                    .put("p_offset", offset)
                if (categoryId != null) rpcBody.put("p_category_id", categoryId)
                val rpcRes = http.executeText(postRpcRequest("top_requests", rpcBody, token))
                if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                    topRequestsRpcAvailable = true
                    return@cachedSWR parseBookRequestArray(rpcRes.body)
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    topRequestsRpcAvailable = false
                }
            }

            fun buildUrl(includeCover: Boolean): String {
                val cols = if (includeCover) {
                    "id,requester_id,title,author,category_id,note,cover_url,status,fulfilled_book_id,reject_reason,vote_count,created_at,categories(name)"
                } else {
                    "id,requester_id,title,author,category_id,note,status,fulfilled_book_id,reject_reason,vote_count,created_at,categories(name)"
                }
                val parts = ArrayList<String>()
                parts += "select=${urlEncode(cols)}"
                if (!status.isNullOrBlank()) parts += "status=eq.${urlEncode(status)}"
                if (categoryId != null) parts += "category_id=eq.$categoryId"
                parts += if (sort == "votes") "order=vote_count.desc,created_at.desc" else "order=created_at.desc"
                parts += "limit=$limit"
                parts += "offset=$offset"
                return "book_requests?${parts.joinToString("&")}"
            }

            var res = if (bookRequestsCoverColAvailable != false) {
                http.executeText(getRestRequest(buildUrl(true), token))
            } else {
                http.executeText(getRestRequest(buildUrl(false), token))
            }
            if (res.statusCode !in 200..299 && isMissingCapability(res.statusCode, res.body)) {
                bookRequestsCoverColAvailable = false
                res = http.executeText(getRestRequest(buildUrl(false), token))
            }
            if (res.statusCode !in 200..299) return@cachedSWR emptyList()

            val rows = parseBookRequestArray(res.body)
            val session = authRepo.getValidSession()
            if (session != null && rows.isNotEmpty()) {
                val myVoted = getVotedRequestIds(session.userId)
                rows.map { r -> if (r.id in myVoted) r.copy(iVoted = true) else r }
            } else {
                rows
            }
        }
    }

    suspend fun getVotedRequestIds(userId: String): Set<String> {
        val token = authRepo.getValidAccessToken() ?: return emptySet()
        return cache.cached(key = cache.userCacheKey(userId, "req_votes"), ttlMs = 30_000L) {
            val res = http.executeText(
                getRestRequest("request_votes?select=request_id&user_id=eq.${urlEncode(userId)}&limit=500", token),
            )
            if (res.statusCode !in 200..299) return@cached emptySet()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optNullableString("request_id") }.toSet()
        }
    }

    suspend fun createBookRequest(
        title: String,
        author: String,
        categoryId: Int? = null,
        note: String? = null,
        coverUrl: String? = null,
    ): BookRequest {
        val session = authRepo.getValidSession()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val cleanCover = coverUrl?.trim()?.ifEmpty { null }
        val cleanNote = note?.trim()?.ifEmpty { null }
        val basePayload = JSONObject()
            .put("requester_id", session.userId)
            .put("title", title.trim())
            .put("author", author.trim())
            .put("category_id", categoryId ?: JSONObject.NULL)

        if (cleanCover != null && bookRequestsCoverColAvailable != false) {
            val withCover = JSONObject(basePayload.toString())
                .put("note", cleanNote ?: JSONObject.NULL)
                .put("cover_url", cleanCover)
            val res = http.executeText(postRestInsert("book_requests", withCover, session.accessToken))
            if (res.statusCode in 200..299) {
                bookRequestsCoverColAvailable = true
                cache.emitRequestsChanged()
                val obj = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
                if (obj != null) return parseBookRequest(obj)
            } else if (isMissingCapability(res.statusCode, res.body)) {
                bookRequestsCoverColAvailable = false
            } else {
                throw http.parseApiException(res.statusCode, res.body)
            }
        }

        val finalNote = if (cleanCover != null) {
            val tag = "<!--req-cover:$cleanCover-->"
            if (cleanNote != null) "$cleanNote\n$tag" else tag
        } else {
            cleanNote
        }
        val fallbackPayload = JSONObject(basePayload.toString())
            .put("note", finalNote ?: JSONObject.NULL)
        val res = http.executeJsonChecked(postRestInsert("book_requests", fallbackPayload, session.accessToken))
        cache.emitRequestsChanged()
        val obj = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
            ?: throw AppApiException(500, "request_create", "Empty response")
        return parseBookRequest(obj)
    }

    suspend fun voteRequest(requestId: String, userId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/request_votes")
            .post(BoooqdHttpClient.jsonBody(JSONObject().put("request_id", requestId).put("user_id", userId)))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=ignore-duplicates")
            .build()
        val res = http.executeText(req)
        if (res.statusCode !in 200..299 && res.statusCode != 409) {
            throw http.parseApiException(res.statusCode, res.body)
        }
        cache.invalidate(cache.userCacheKey(userId, "req_votes"))
        cache.emitRequestsChanged()
    }

    suspend fun unvoteRequest(requestId: String, userId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val req = Request.Builder()
            .url(
                "${OpenShelfConfig.SUPABASE_URL}/rest/v1/request_votes" +
                    "?request_id=eq.${urlEncode(requestId)}&user_id=eq.${urlEncode(userId)}",
            )
            .delete()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .build()
        http.executeJsonChecked(req)
        cache.invalidate(cache.userCacheKey(userId, "req_votes"))
        cache.emitRequestsChanged()
    }

    suspend fun fulfillBookRequest(requestId: String, bookId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (fulfillRequestRpcAvailable != false) {
            val rpcRes = http.executeText(
                postRpcRequest("fulfill_request", JSONObject().put("p_request", requestId).put("p_book", bookId), token),
            )
            if (rpcRes.statusCode in 200..299) {
                fulfillRequestRpcAvailable = true
                cache.emitRequestsChanged()
                return
            }
            if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                fulfillRequestRpcAvailable = false
            }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests?id=eq.${urlEncode(requestId)}"
        http.executeJsonChecked(
            patchRestRequest(
                url,
                JSONObject().put("status", "fulfilled").put("fulfilled_book_id", bookId),
                token,
            ),
        )
        cache.emitRequestsChanged()
    }

    suspend fun rejectBookRequest(requestId: String, reason: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (rejectRequestRpcAvailable != false) {
            val rpcRes = http.executeText(
                postRpcRequest("reject_request", JSONObject().put("p_request", requestId).put("p_reason", reason), token),
            )
            if (rpcRes.statusCode in 200..299) {
                rejectRequestRpcAvailable = true
                cache.emitRequestsChanged()
                return
            }
            if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                rejectRequestRpcAvailable = false
            }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/book_requests?id=eq.${urlEncode(requestId)}"
        http.executeJsonChecked(
            patchRestRequest(
                url,
                JSONObject().put("status", "rejected").put("reject_reason", reason),
                token,
            ),
        )
        cache.emitRequestsChanged()
    }

    private fun parseBookRequestArray(rawJson: String): List<BookRequest> {
        val arr = JSONArray(rawJson.ifBlank { "[]" })
        val out = ArrayList<BookRequest>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val r = parseBookRequest(o)
            if (r.id.isNotEmpty()) out += r
        }
        return out
    }

    private fun parseBookRequest(o: JSONObject): BookRequest {
        val stripped = BookArchiveMetaCodec.stripRequestCoverTag(o.optNullableString("note"))
        val cover = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("cover_url") ?: stripped.coverUrl)
        val catName = o.optNullableString("category_name")
            ?: o.optJSONObject("categories")?.optNullableString("name")
            ?: o.optNullableString("category")
        return BookRequest(
            id = o.optCleanString("id"),
            title = o.optCleanString("title"),
            author = o.optCleanString("author"),
            categoryId = o.optIntNullable("category_id"),
            note = stripped.cleanNote,
            coverUrl = cover,
            status = o.optCleanString("status", "open"),
            fulfilledBookId = o.optNullableString("fulfilled_book_id"),
            rejectReason = o.optNullableString("reject_reason"),
            voteCount = o.optIntNullable("vote_count") ?: 0,
            createdAt = o.optCleanString("created_at"),
            userId = o.optNullableString("requester_id") ?: o.optNullableString("user_id"),
            categoryName = catName,
            iVoted = o.optBooleanOrFalse("i_voted"),
            requesterName = o.optNullableString("requester_name"),
        )
    }

    // ════════════════════════════════════════════════════════════════════════
    // Authors Directory, Autocomplete & Follow
    // ════════════════════════════════════════════════════════════════════════

    suspend fun searchAuthorsDirectoryPage(
        query: String = "",
        sort: String = "books",
        limit: Int = 24,
        offset: Int = 0,
    ): AuthorDirectoryPage {
        val clean = query.trim().replace(Regex("\\s+"), " ")
        val norm = BookArchiveMetaCodec.normalizeAuthorKey(clean)
        val safeLimit = limit.coerceIn(1, 48)
        val safeOffset = offset.coerceAtLeast(0)

        return cache.cachedSWR(
            key = "authors:page:$norm:$sort:$safeLimit:$safeOffset",
            freshTtlMs = 45_000L,
            staleTtlMs = 180_000L,
        ) {
            val token = bearer()
            val localAvatarMap = store.getCreatedAuthors().associateBy { BookArchiveMetaCodec.normalizeAuthorKey(it.name) }
            val rpcBody = JSONObject()
                .put("p_query", clean.ifEmpty { JSONObject.NULL })
                .put("p_sort", sort)
                .put("p_limit", safeLimit + 1)
                .put("p_offset", safeOffset)
            val rpcRes = http.executeText(postRpcRequest("search_authors_directory", rpcBody, token))
            if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                val arr = JSONArray(rpcRes.body)
                val hasMore = arr.length() > safeLimit
                val takeCount = minOf(arr.length(), safeLimit)
                val items = (0 until takeCount).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    parseAuthorSummary(o, localAvatarMap)
                }
                return@cachedSWR AuthorDirectoryPage(items = items, total = safeOffset + items.size, hasMore = hasMore)
            }

            // Fallback aggregation from public books
            val books = catalogRepo.searchBooks(query = clean, sort = BookSort.POPULAR, limit = 120, offset = 0)
            val grouped = LinkedHashMap<String, MutableList<Book>>()
            for (b in books) {
                val disp = b.author.trim().replace(Regex("\\s+"), " ")
                if (disp.isEmpty()) continue
                val key = BookArchiveMetaCodec.normalizeAuthorKey(disp)
                grouped.getOrPut(key) { ArrayList() }.add(b)
            }
            val summaries = grouped.entries.map { (key, list) ->
                val rep = list.first()
                AuthorSummary(
                    name = rep.author.trim(),
                    avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(
                        localAvatarMap[key]?.avatarUrl ?: list.firstNotNullOfOrNull { it.authorAvatarUrl },
                    ),
                    bookCount = list.size,
                    totalDownloads = list.sumOf { it.downloadCount },
                    totalViews = list.sumOf { it.viewCount },
                    avgRating = list.filter { it.ratingCount > 0 }.let { rated ->
                        if (rated.isEmpty()) 0.0 else rated.sumOf { it.ratingAvg } / rated.size
                    },
                    categories = list.mapNotNull { it.category.takeIf(String::isNotBlank) }.distinct(),
                    previewCovers = list.take(6).map { it.coverUrl },
                )
            }
            val sorted = when (sort) {
                "downloads" -> summaries.sortedByDescending { it.totalDownloads }
                "name" -> summaries.sortedBy { it.name.lowercase(Locale.US) }
                else -> summaries.sortedWith(compareByDescending<AuthorSummary> { it.bookCount }.thenByDescending { it.totalDownloads })
            }
            val slice = sorted.drop(safeOffset).take(safeLimit)
            AuthorDirectoryPage(
                items = slice,
                total = sorted.size,
                hasMore = safeOffset + safeLimit < sorted.size,
            )
        }
    }

    suspend fun getHomeAuthorsSummary(limit: Int = 12): List<AuthorSummary> =
        searchAuthorsDirectoryPage(sort = "downloads", limit = limit, offset = 0).items

    suspend fun searchAuthorsAutocomplete(query: String, limit: Int = 8): List<AuthorSummary> {
        val clean = query.trim().replace(Regex("\\s+"), " ")
        val norm = BookArchiveMetaCodec.normalizeAuthorKey(clean)
        val safeLim = limit.coerceIn(1, 24)
        return cache.cachedSWR(
            key = "authors:ac:${norm.ifEmpty { "__top__" }}:$safeLim",
            freshTtlMs = 60_000L,
            staleTtlMs = 240_000L,
        ) {
            val token = bearer()
            val localAvatarMap = store.getCreatedAuthors().associateBy { BookArchiveMetaCodec.normalizeAuthorKey(it.name) }
            val rpcRes = http.executeText(
                postRpcRequest("autocomplete_authors", JSONObject().put("p_query", clean).put("p_limit", safeLim), token),
            )
            if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("[")) {
                val arr = JSONArray(rpcRes.body)
                return@cachedSWR (0 until arr.length()).mapNotNull { i ->
                    arr.optJSONObject(i)?.let { parseAuthorSummary(it, localAvatarMap) }
                }
            }
            searchAuthorsDirectoryPage(query = clean, sort = "books", limit = safeLim, offset = 0).items
        }
    }

    suspend fun getBooksByAuthor(authorName: String): AuthorBooksResult {
        val cleanName = authorName.trim().replace(Regex("\\s+"), " ")
        val targetKey = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
        if (targetKey.isEmpty()) return AuthorBooksResult()
        return cache.cachedSWR(
            key = "authors:books:$targetKey",
            freshTtlMs = 45_000L,
            staleTtlMs = 180_000L,
        ) {
            val token = bearer()
            val safe = BookHydration.sanitizeFilterQuery(cleanName)
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}" +
                "&status=eq.approved&is_private=eq.false" +
                "&author=ilike.${urlEncode(safe)}&order=created_at.desc&limit=120"
            val res = http.executeText(getRestRequest(q, token))
            val books = if (res.statusCode in 200..299) {
                BookHydration.parseBookList(res.body)
                    .filter { BookArchiveMetaCodec.normalizeAuthorKey(it.author) == targetKey }
            } else {
                emptyList()
            }

            val localAuthor = store.getCreatedAuthors()
                .firstOrNull { BookArchiveMetaCodec.normalizeAuthorKey(it.name) == targetKey }
            var avatarUrl: String? = localAuthor?.avatarUrl
            var bio: String? = localAuthor?.bio

            if (authorsTableAvailable != false) {
                val aRes = http.executeText(
                    getRestRequest("authors?select=avatar_url,bio&normalized_name=eq.${urlEncode(targetKey)}&limit=1", token),
                )
                if (aRes.statusCode in 200..299) {
                    authorsTableAvailable = true
                    val aObj = JSONArray(aRes.body.ifBlank { "[]" }).optJSONObject(0)
                    if (aObj != null) {
                        avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(aObj.optNullableString("avatar_url")) ?: avatarUrl
                        bio = aObj.optNullableString("bio") ?: bio
                    }
                } else if (isMissingCapability(aRes.statusCode, aRes.body)) {
                    authorsTableAvailable = false
                }
            }
            if (avatarUrl == null) {
                avatarUrl = books.firstNotNullOfOrNull { it.authorAvatarUrl }
            }
            AuthorBooksResult(books = books, avatarUrl = avatarUrl, bio = bio)
        }
    }

    suspend fun saveAuthorPhoto(authorName: String, avatarUrl: String?, bio: String? = null) {
        val cleanName = authorName.trim().replace(Regex("\\s+"), " ")
        val key = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
        if (key.isEmpty()) return
        val token = authRepo.getValidAccessToken() ?: return
        if (authorsTableAvailable != false) {
            val payload = JSONObject()
                .put("name", cleanName)
                .put("updated_at", Instant.now().toString())
            if (avatarUrl != null) payload.put("avatar_url", avatarUrl)
            if (bio != null) payload.put("bio", bio)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/authors?on_conflict=normalized_name")
                .post(BoooqdHttpClient.jsonBody(payload))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates")
                .build()
            val res = runCatching { http.executeText(req) }.getOrNull()
            if (res != null && res.statusCode in 200..299) {
                authorsTableAvailable = true
            } else if (res != null && isMissingCapability(res.statusCode, res.body)) {
                authorsTableAvailable = false
            }
        }
        cache.invalidate("authors:")
    }

    suspend fun getUserAuthorFollows(userId: String): AuthorFollowSyncResult {
        val token = authRepo.getValidAccessToken()
        if (userId.isBlank() || token == null || authorFollowsTableAvailable == false) {
            return AuthorFollowSyncResult(fromDb = false)
        }
        val res = runCatching {
            http.executeText(
                getRestRequest(
                    "author_follows?select=normalized_author_name,notify_new_books&user_id=eq.${urlEncode(userId)}",
                    token,
                ),
            )
        }.getOrNull() ?: return AuthorFollowSyncResult(fromDb = false)

        if (res.statusCode !in 200..299) {
            if (isMissingCapability(res.statusCode, res.body)) authorFollowsTableAvailable = false
            return AuthorFollowSyncResult(fromDb = false)
        }
        authorFollowsTableAvailable = true
        val arr = JSONArray(res.body.ifBlank { "[]" })
        val followed = LinkedHashSet<String>()
        val notified = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val k = BookArchiveMetaCodec.normalizeAuthorKey(o.optNullableString("normalized_author_name"))
            if (k.isEmpty()) continue
            followed.add(k)
            if (o.optBooleanOrFalse("notify_new_books")) notified.add(k)
        }
        return AuthorFollowSyncResult(followed = followed, notified = notified, fromDb = true)
    }

    suspend fun toggleAuthorFollow(userId: String, authorName: String, shouldFollow: Boolean): Boolean {
        val cleanName = authorName.trim().replace(Regex("\\s+"), " ")
        val key = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
        val token = authRepo.getValidAccessToken() ?: return false
        if (userId.isBlank() || key.isEmpty() || authorFollowsTableAvailable == false) return false
        return if (shouldFollow) {
            val payload = JSONObject()
                .put("user_id", userId)
                .put("normalized_author_name", key)
                .put("author_name", cleanName)
            val req = Request.Builder()
                .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows?on_conflict=user_id,normalized_author_name")
                .post(BoooqdHttpClient.jsonBody(payload))
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .header("Content-Type", "application/json")
                .header("Prefer", "resolution=merge-duplicates")
                .build()
            val res = runCatching { http.executeText(req) }.getOrNull()
            res != null && res.statusCode in 200..299
        } else {
            val req = Request.Builder()
                .url(
                    "${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows" +
                        "?user_id=eq.${urlEncode(userId)}&normalized_author_name=eq.${urlEncode(key)}",
                )
                .delete()
                .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer $token")
                .build()
            val res = runCatching { http.executeText(req) }.getOrNull()
            res != null && res.statusCode in 200..299
        }
    }

    suspend fun toggleAuthorNotify(userId: String, authorName: String, shouldNotify: Boolean): Boolean {
        val cleanName = authorName.trim().replace(Regex("\\s+"), " ")
        val key = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
        val token = authRepo.getValidAccessToken() ?: return false
        if (userId.isBlank() || key.isEmpty() || authorFollowsTableAvailable == false) return false
        val payload = JSONObject()
            .put("user_id", userId)
            .put("normalized_author_name", key)
            .put("author_name", cleanName)
            .put("notify_new_books", shouldNotify)
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/author_follows?on_conflict=user_id,normalized_author_name")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=merge-duplicates")
            .build()
        val res = runCatching { http.executeText(req) }.getOrNull()
        return res != null && res.statusCode in 200..299
    }

    private fun parseAuthorSummary(
        o: JSONObject,
        localMap: Map<String, com.example.openshelf.model.CreatedAuthorEntry>,
    ): AuthorSummary {
        val name = o.optCleanString("name")
        val key = BookArchiveMetaCodec.normalizeAuthorKey(name)
        val loc = localMap[key]
        val pcArr = o.optJSONArray("preview_covers")
        val covers = if (pcArr != null) {
            (0 until pcArr.length()).mapNotNull { idx ->
                when (val el = pcArr.opt(idx)) {
                    is JSONObject -> OpenShelfConfig.normalizeWorkerCoverUrl(el.optNullableString("cover_url"))
                    is String -> OpenShelfConfig.normalizeWorkerCoverUrl(el.takeIf { it.isNotBlank() && it != "null" })
                    else -> null
                }
            }
        } else {
            emptyList()
        }
        return AuthorSummary(
            name = name,
            avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(o.optNullableString("avatar_url") ?: loc?.avatarUrl),
            bookCount = o.optIntNullable("book_count") ?: 0,
            totalDownloads = o.optIntNullable("total_downloads") ?: 0,
            totalViews = o.optIntNullable("total_views") ?: 0,
            avgRating = o.optDoubleOrZero("avg_rating"),
            categories = o.optJSONArray("categories")?.toStringList().orEmpty(),
            previewCovers = covers,
        )
    }

    // ════════════════════════════════════════════════════════════════════════
    // Top Users & Public Contributor Shelf
    // ════════════════════════════════════════════════════════════════════════

    suspend fun getTopUsers(limit: Int = 20): List<TopUserSummary> {
        return cache.cachedSWR(
            key = "top_users:$limit",
            freshTtlMs = 90_000L,
            staleTtlMs = 300_000L,
        ) {
            val token = bearer()
            val q = "books?select=${urlEncode("uploader_id,download_count,view_count,like_count,rating_avg,rating_count")}" +
                "&status=eq.approved&is_private=eq.false&uploader_id=not.is.null&limit=400"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode !in 200..299) return@cachedSWR emptyList()

            val arr = JSONArray(res.body.ifBlank { "[]" })
            data class Agg(
                var books: Int = 0,
                var dl: Int = 0,
                var views: Int = 0,
                var likes: Int = 0,
                var rSum: Double = 0.0,
                var rWeight: Int = 0,
            )

            val aggMap = LinkedHashMap<String, Agg>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uid = o.optCleanString("uploader_id")
                if (uid.isEmpty()) continue
                val a = aggMap.getOrPut(uid) { Agg() }
                a.books += 1
                a.dl += o.optIntNullable("download_count") ?: 0
                a.views += o.optIntNullable("view_count") ?: 0
                a.likes += o.optIntNullable("like_count") ?: 0
                val rc = o.optIntNullable("rating_count") ?: 0
                val ra = o.optDoubleOrZero("rating_avg")
                if (rc > 0 && ra > 0.0) {
                    a.rSum += ra * rc
                    a.rWeight += rc
                }
            }
            if (aggMap.isEmpty()) return@cachedSWR emptyList()

            val rankedIds = aggMap.entries
                .sortedByDescending { (_, a) -> (a.books * 120) + (a.dl * 2) + (a.views / 4) + (a.likes * 5) }
                .take(limit)
                .map { it.key }

            val inFilter = rankedIds.joinToString(",")
            val profilesMap = HashMap<String, UserProfile>()
            val pubRes = runCatching {
                http.executeText(
                    getRestRequest("public_profiles?select=id,display_name,username,avatar_url,bio,role&id=in.($inFilter)", token),
                )
            }.getOrNull()
            if (pubRes != null && pubRes.statusCode in 200..299) {
                val pArr = JSONArray(pubRes.body.ifBlank { "[]" })
                for (i in 0 until pArr.length()) {
                    val po = pArr.optJSONObject(i) ?: continue
                    val p = parseProfileRow(po)
                    profilesMap[p.id] = p
                }
            } else {
                val pRes = runCatching {
                    http.executeText(
                        getRestRequest("profiles?select=id,display_name,username,avatar_url,bio,role&id=in.($inFilter)", token),
                    )
                }.getOrNull()
                if (pRes != null && pRes.statusCode in 200..299) {
                    val pArr = JSONArray(pRes.body.ifBlank { "[]" })
                    for (i in 0 until pArr.length()) {
                        val po = pArr.optJSONObject(i) ?: continue
                        val p = parseProfileRow(po)
                        profilesMap[p.id] = p
                    }
                }
            }

            rankedIds.map { uid ->
                val a = aggMap.getValue(uid)
                val p = profilesMap[uid]
                TopUserSummary(
                    id = uid,
                    displayName = p?.displayName ?: "Contributor",
                    username = p?.username,
                    avatarUrl = p?.avatarUrl,
                    bio = p?.bio,
                    role = p?.role ?: "reader",
                    bookCount = a.books,
                    totalDownloads = a.dl,
                    totalViews = a.views,
                    totalLikes = a.likes,
                    avgRating = if (a.rWeight > 0) a.rSum / a.rWeight else 0.0,
                )
            }
        }
    }

    suspend fun getPublicUploaderBooks(
        userId: String,
        query: String = "",
        limit: Int = 24,
        offset: Int = 0,
    ): List<Book> {
        if (userId.isBlank()) return emptyList()
        val safeQ = BookHydration.sanitizeFilterQuery(query)
        return cache.cachedSWR(
            key = "uploader:$userId:books:$safeQ:$limit:$offset",
            freshTtlMs = 120_000L,
            staleTtlMs = 360_000L,
        ) {
            val params = ArrayList<String>()
            params += "select=${urlEncode(OpenShelfConfig.BOOK_PUBLIC_COLUMNS)}"
            params += "uploader_id=eq.${urlEncode(userId)}"
            params += "status=eq.approved"
            params += "is_private=eq.false"
            if (safeQ.isNotEmpty()) {
                val p = "*$safeQ*"
                params += "or=${urlEncode("(title.ilike.$p,category.ilike.$p)")}"
            }
            params += "order=created_at.desc"
            params += "limit=$limit"
            params += "offset=$offset"
            val res = http.executeText(getRestRequest("books?${params.joinToString("&")}", bearer()))
            if (res.statusCode in 200..299) BookHydration.parseBookList(res.body) else emptyList()
        }
    }

    suspend fun getPublicUploaderStats(userId: String): Pair<Int, Int> {
        if (userId.isBlank()) return 0 to 0
        return cache.cachedSWR(
            key = "uploader:$userId:stats",
            freshTtlMs = 120_000L,
            staleTtlMs = 360_000L,
        ) {
            val q = "books?select=download_count&uploader_id=eq.${urlEncode(userId)}&status=eq.approved&is_private=eq.false"
            val res = http.executeText(getRestRequest(q, bearer()))
            if (res.statusCode !in 200..299) return@cachedSWR 0 to 0
            val arr = JSONArray(res.body.ifBlank { "[]" })
            var dl = 0
            for (i in 0 until arr.length()) {
                dl += arr.optJSONObject(i)?.optIntNullable("download_count") ?: 0
            }
            arr.length() to dl
        }
    }

    // ════════════════════════════════════════════════════════════════════════
    // Admin DB Moderation, Categories, Users & Archive Meta
    // ════════════════════════════════════════════════════════════════════════

    suspend fun getAdminStats(): AdminStats {
        val token = authRepo.getValidAccessToken() ?: return AdminStats()
        return cache.cached(key = "admin:stats", ttlMs = 30_000L) {
            if (adminStatsRpcAvailable != false) {
                val rpcRes = http.executeText(postRpcRequest("admin_stats", JSONObject(), token))
                if (rpcRes.statusCode in 200..299 && rpcRes.body.trim().startsWith("{")) {
                    adminStatsRpcAvailable = true
                    val o = JSONObject(rpcRes.body)
                    return@cached AdminStats(
                        totalBooks = o.optIntNullable("total_books") ?: 0,
                        approvedBooks = o.optIntNullable("approved_books") ?: 0,
                        pendingBooks = o.optIntNullable("pending_books") ?: 0,
                        totalUsers = o.optIntNullable("total_users") ?: 0,
                        totalViews = o.optIntNullable("total_views") ?: 0,
                        totalDownloads = o.optIntNullable("total_downloads") ?: 0,
                        totalReports = o.optIntNullable("total_reports") ?: 0,
                    )
                }
                if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                    adminStatsRpcAvailable = false
                }
            }
            val totalBooks = catalogRepo.fetchExactCount("books?select=id", token)
            val approvedBooks = catalogRepo.fetchExactCount("books?select=id&status=eq.approved", token)
            val pendingBooks = catalogRepo.fetchExactCount("books?select=id&status=eq.pending", token)
            val totalReports = catalogRepo.fetchExactCount("reports?select=id", token)
            val totalUsers = catalogRepo.fetchExactCount("profiles?select=id", token)
            AdminStats(
                totalBooks = totalBooks,
                approvedBooks = approvedBooks,
                pendingBooks = pendingBooks,
                totalUsers = totalUsers,
                totalViews = 0,
                totalDownloads = 0,
                totalReports = totalReports,
            )
        }
    }

    suspend fun getPendingBooks(limit: Int = 30, offset: Int = 0): List<Book> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(key = "admin:pending:$limit:$offset", ttlMs = 20_000L) {
            val q = "books?select=${urlEncode(OpenShelfConfig.BOOK_DETAIL_COLUMNS)}" +
                "&status=eq.pending&order=created_at.desc&limit=$limit&offset=$offset"
            val res = http.executeText(getRestRequest(q, token))
            if (res.statusCode in 200..299) BookHydration.parseBookList(res.body) else emptyList()
        }
    }

    suspend fun getAdminCatalogBooks(query: String = "", limit: Int = 40, offset: Int = 0): List<Book> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        val safeQ = BookHydration.sanitizeFilterQuery(query)
        return cache.cached(key = "admin:catalog:$safeQ:$limit:$offset", ttlMs = 15_000L) {
            val params = ArrayList<String>()
            params += "select=${urlEncode(OpenShelfConfig.BOOK_DETAIL_COLUMNS)}"
            if (safeQ.isNotEmpty()) {
                val p = "*$safeQ*"
                params += "or=${urlEncode("(title.ilike.$p,author.ilike.$p,category.ilike.$p)")}"
            }
            params += "order=created_at.desc"
            params += "limit=$limit"
            params += "offset=$offset"
            val res = http.executeText(getRestRequest("books?${params.joinToString("&")}", token))
            if (res.statusCode in 200..299) BookHydration.parseBookList(res.body) else emptyList()
        }
    }

    suspend fun getReports(limit: Int = 30, offset: Int = 0): List<BookReport> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(key = "admin:reports:$limit:$offset", ttlMs = 30_000L) {
            val res = http.executeText(
                getRestRequest("reports?select=*&order=created_at.desc&limit=$limit&offset=$offset", token),
            )
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                BookReport(
                    id = o.optCleanString("id"),
                    bookId = o.optNullableString("target_id") ?: o.optCleanString("book_id"),
                    reason = o.optCleanString("reason"),
                    details = o.optNullableString("details"),
                    status = o.optCleanString("status", "open"),
                    createdAt = o.optCleanString("created_at"),
                )
            }
        }
    }

    suspend fun adminResolveReport(reportId: String, status: String = "resolved") {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/reports?id=eq.${urlEncode(reportId)}"
        http.executeJsonChecked(patchRestRequest(url, JSONObject().put("status", status), token))
        cache.invalidate("admin:reports:")
        cache.invalidate("admin:stats")
    }

    suspend fun adminGetAllCategories(): List<Category> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        return cache.cached(key = "admin:categories", ttlMs = 60_000L) {
            val res = http.executeText(getRestRequest("categories?select=*&order=sort_order.asc&limit=250", token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Category(
                    id = o.optIntNullable("id") ?: 0,
                    name = o.optCleanString("name"),
                    slug = o.optCleanString("slug"),
                    description = o.optNullableString("description"),
                    sortOrder = o.optIntNullable("sort_order") ?: 0,
                    kind = o.optCleanString("kind", "general"),
                    isActive = o.optBooleanOrFalse("is_active", default = true),
                    parentId = o.optIntNullable("parent_id"),
                )
            }
        }
    }

    suspend fun adminCreateCategory(
        name: String,
        slug: String = "",
        parentId: Int? = null,
        kind: String = "general",
        description: String? = null,
        sortOrder: Int = 0,
    ): Category {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val cleanSlug = slug.trim().ifEmpty { BookHydration.toTagSlug(name) }
        val payload = JSONObject()
            .put("name", name.trim())
            .put("slug", cleanSlug)
            .put("parent_id", parentId ?: JSONObject.NULL)
            .put("kind", kind)
            .put("description", description?.trim()?.ifEmpty { null } ?: JSONObject.NULL)
            .put("sort_order", sortOrder)
            .put("is_active", true)
        val res = http.executeJsonChecked(postRestInsert("categories", payload, token))
        cache.emitCategoriesChanged()
        val o = JSONArray(res.body.ifBlank { "[]" }).optJSONObject(0)
        return Category(
            id = o?.optIntNullable("id") ?: 0,
            name = o?.optCleanString("name", name.trim()) ?: name.trim(),
            slug = o?.optCleanString("slug", cleanSlug) ?: cleanSlug,
            description = o?.optNullableString("description"),
            sortOrder = o?.optIntNullable("sort_order") ?: sortOrder,
            kind = o?.optCleanString("kind", kind) ?: kind,
            isActive = o?.optBooleanOrFalse("is_active", default = true) ?: true,
            parentId = o?.optIntNullable("parent_id"),
        )
    }

    suspend fun adminUpdateCategory(
        id: Int,
        name: String? = null,
        isActive: Boolean? = null,
        sortOrder: Int? = null,
    ) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val updates = JSONObject()
        name?.let { updates.put("name", it.trim()) }
        isActive?.let { updates.put("is_active", it) }
        sortOrder?.let { updates.put("sort_order", it) }
        if (updates.length() == 0) return
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/categories?id=eq.$id"
        http.executeJsonChecked(patchRestRequest(url, updates, token))
        cache.emitCategoriesChanged()
    }

    suspend fun adminGetAllUsers(query: String = "", limit: Int = 30, offset: Int = 0): List<UserProfile> {
        val token = authRepo.getValidAccessToken() ?: return emptyList()
        val safeQ = BookHydration.sanitizeFilterQuery(query)
        return cache.cached(key = "admin:users:$safeQ:$limit:$offset", ttlMs = 30_000L) {
            val params = ArrayList<String>()
            params += "select=${urlEncode("id,username,display_name,avatar_url,role,banned,banned_reason,created_at")}"
            if (safeQ.isNotEmpty()) {
                val p = "*$safeQ*"
                params += "or=${urlEncode("(display_name.ilike.$p,username.ilike.$p)")}"
            }
            params += "order=created_at.desc"
            params += "limit=$limit"
            params += "offset=$offset"
            val res = http.executeText(getRestRequest("profiles?${params.joinToString("&")}", token))
            if (res.statusCode !in 200..299) return@cached emptyList()
            val arr = JSONArray(res.body.ifBlank { "[]" })
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let(::parseProfileRow)
            }
        }
    }

    suspend fun adminBanUser(targetUserId: String, reason: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (banUserRpcAvailable != false) {
            val rpcRes = http.executeText(
                postRpcRequest("ban_user", JSONObject().put("target", targetUserId).put("reason", reason), token),
            )
            if (rpcRes.statusCode in 200..299) {
                banUserRpcAvailable = true
                cache.invalidate("admin:users:")
                cache.invalidate("profile:")
                return
            }
            if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                banUserRpcAvailable = false
            }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.${urlEncode(targetUserId)}"
        http.executeJsonChecked(
            patchRestRequest(
                url,
                JSONObject()
                    .put("banned", true)
                    .put("banned_reason", reason)
                    .put("banned_at", Instant.now().toString()),
                token,
            ),
        )
        cache.invalidate("admin:users:")
        cache.invalidate("profile:")
    }

    suspend fun adminUnbanUser(targetUserId: String) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        if (unbanUserRpcAvailable != false) {
            val rpcRes = http.executeText(
                postRpcRequest("unban_user", JSONObject().put("target", targetUserId), token),
            )
            if (rpcRes.statusCode in 200..299) {
                unbanUserRpcAvailable = true
                cache.invalidate("admin:users:")
                cache.invalidate("profile:")
                return
            }
            if (isMissingCapability(rpcRes.statusCode, rpcRes.body)) {
                unbanUserRpcAvailable = false
            }
        }
        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/profiles?id=eq.${urlEncode(targetUserId)}"
        http.executeJsonChecked(
            patchRestRequest(
                url,
                JSONObject()
                    .put("banned", false)
                    .put("banned_reason", JSONObject.NULL)
                    .put("banned_at", JSONObject.NULL),
                token,
            ),
        )
        cache.invalidate("admin:users:")
        cache.invalidate("profile:")
    }

    suspend fun adminUpdateSiteSetting(key: String, value: Any, isPublic: Boolean = true) {
        val token = authRepo.getValidAccessToken()
            ?: throw AppApiException(401, "not_authenticated", "Not authenticated")
        val payload = JSONObject()
            .put("key", key)
            .put("value", value)
            .put("is_public", isPublic)
        val req = Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/site_settings?on_conflict=key")
            .post(BoooqdHttpClient.jsonBody(payload))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $token")
            .header("Content-Type", "application/json")
            .header("Prefer", "resolution=merge-duplicates")
            .build()
        http.executeJsonChecked(req)
        cache.emitSiteSettingsChanged()
    }

    suspend fun saveBookArchiveMeta(
        bookId: String,
        meta: BookArchiveEmbeddedMeta,
        baseDescription: String? = null,
        authorName: String? = null,
        coverUrl: String? = null,
        language: String? = null,
    ) {
        if (bookId.isBlank()) return
        val token = authRepo.getValidAccessToken() ?: return
        if (!authorName.isNullOrBlank() && !meta.authorAvatarUrl.isNullOrBlank()) {
            runCatching { saveAuthorPhoto(authorName, meta.authorAvatarUrl) }
        }

        val nativePayload = JSONObject()
        if (!meta.slug.isNullOrBlank() && booksSlugColAvailable != false) {
            nativePayload.put("slug", BookHydration.toTagSlug(meta.slug))
        }
        coverUrl?.let { nativePayload.put("cover_url", it) }
        language?.takeIf { it.isNotBlank() }?.let { nativePayload.put("language", it) }
        meta.publishedYear?.let { nativePayload.put("published_year", it) }
        meta.publishedDate?.let { nativePayload.put("published_date", it) }
        meta.editionNumber?.let { nativePayload.put("edition_number", it) }
        meta.editionLabel?.let { nativePayload.put("edition_label", it) }
        meta.parentBookId?.let { nativePayload.put("parent_book_id", it) }
        meta.workGroupId?.let { nativePayload.put("work_group_id", it) }
        meta.authorAvatarUrl?.let { nativePayload.put("author_avatar_url", it) }

        val encodedDesc = BookArchiveMetaCodec.encodeBookArchiveDescription(baseDescription, meta)
        if (encodedDesc != null) {
            nativePayload.put("description", encodedDesc)
        }
        if (nativePayload.length() == 0) return

        val url = "${OpenShelfConfig.SUPABASE_URL}/rest/v1/books?id=eq.${urlEncode(bookId)}"
        val res = runCatching { http.executeText(patchRestRequest(url, nativePayload, token)) }.getOrNull()
        if (res != null && res.statusCode !in 200..299 && isMissingCapability(res.statusCode, res.body)) {
            if (nativePayload.has("slug")) booksSlugColAvailable = false
            val fallbackPayload = JSONObject()
            if (encodedDesc != null) fallbackPayload.put("description", encodedDesc)
            coverUrl?.let { fallbackPayload.put("cover_url", it) }
            language?.takeIf { it.isNotBlank() }?.let { fallbackPayload.put("language", it) }
            if (fallbackPayload.length() > 0) {
                runCatching { http.executeText(patchRestRequest(url, fallbackPayload, token)) }
            }
        }
        cache.emitBooksChanged()
    }

    // ── Helpers ──

    private fun parseProfileRow(obj: JSONObject): UserProfile {
        return UserProfile(
            id = obj.optCleanString("id", UUID.randomUUID().toString()),
            displayName = obj.optCleanString("display_name", obj.optCleanString("username", "Reader")),
            username = obj.optNullableString("username"),
            bio = obj.optNullableString("bio"),
            avatarUrl = OpenShelfConfig.normalizeWorkerCoverUrl(obj.optNullableString("avatar_url")),
            role = obj.optCleanString("role", "reader"),
            banned = obj.optBooleanOrFalse("banned"),
            bannedReason = obj.optNullableString("banned_reason"),
            createdAt = obj.optCleanString("created_at"),
        )
    }

    private fun getRestRequest(pathAndQuery: String, bearerToken: String): Request =
        Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/$pathAndQuery")
            .get()
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .build()

    private fun postRestInsert(table: String, body: JSONObject, bearerToken: String): Request =
        Request.Builder()
            .url("${OpenShelfConfig.SUPABASE_URL}/rest/v1/$table")
            .post(BoooqdHttpClient.jsonBody(body))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .header("Content-Type", "application/json")
            .header("Prefer", "return=representation")
            .build()

    private fun patchRestRequest(
        fullUrl: String,
        body: JSONObject,
        bearerToken: String,
        returnRep: Boolean = false,
    ): Request =
        Request.Builder()
            .url(fullUrl)
            .patch(BoooqdHttpClient.jsonBody(body))
            .header("apikey", OpenShelfConfig.SUPABASE_ANON_KEY)
            .header("Authorization", "Bearer $bearerToken")
            .header("Content-Type", "application/json")
            .apply {
                if (returnRep) header("Prefer", "return=representation")
            }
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
            lower.contains("pgrst204") ||
            lower.contains("pgrst205") ||
            lower.contains("42703") ||
            lower.contains("42883") ||
            lower.contains("42p01") ||
            lower.contains("could not find") ||
            lower.contains("does not exist") ||
            lower.contains("schema cache")
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, "UTF-8")

    companion object {
        private val UUID_RE = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    }
}
