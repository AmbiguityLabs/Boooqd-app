package com.example.openshelf.data

import android.content.Context
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

enum class CatalogDomainEvent {
    BOOKS_CHANGED,
    REQUESTS_CHANGED,
    COLLECTIONS_CHANGED,
    CATEGORIES_CHANGED,
    SITE_SETTINGS_CHANGED,
}

/**
 * Kotlin port of BookvoidBd `src/api/cache.ts`:
 * - L1 LRU in-memory cache (max 300 entries)
 * - In-flight deduplication (prevents duplicate concurrent network/RPC calls)
 * - SWR (Stale-While-Revalidate) with subscriber notifications
 * - L2 disk cache for non-sensitive public catalog/taxonomy payloads (strictly excludes u:, admin:, quota:)
 */
class BoooqdCache(context: Context) {
    private data class CacheEntry(
        val timestampMs: Long,
        val value: Any?,
        val serializedJson: String? = null,
    )

    interface Codec<T> {
        fun encode(value: T): String
        fun decode(raw: String): T
    }

    private val appContext = context.applicationContext
    private val l2Dir = File(appContext.cacheDir, L2_DIR_NAME).apply { mkdirs() }
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val l1Lock = Any()
    private val l1Store = object : LinkedHashMap<String, CacheEntry>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CacheEntry>?): Boolean {
            return size > MAX_L1_ENTRIES
        }
    }

    private val inflight = ConcurrentHashMap<String, CompletableDeferred<Any?>>()
    private val keySubscribers = ConcurrentHashMap<String, MutableSet<(Any?) -> Unit>>()

    private val _events = MutableSharedFlow<CatalogDomainEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<CatalogDomainEvent> = _events.asSharedFlow()

    @Volatile
    var activeAuthScope: String = "anon"
        private set

    fun setAuthCacheScope(userId: String?): Boolean {
        val next = userId?.trim().takeUnless { it.isNullOrEmpty() } ?: "anon"
        if (next == activeAuthScope) return false
        activeAuthScope = next
        return true
    }

    fun userCacheKey(userId: String, scope: String): String = "u:$userId:$scope"

    fun <T> subscribeKey(key: String, listener: (T) -> Unit): () -> Unit {
        val set = keySubscribers.getOrPut(key) { java.util.Collections.synchronizedSet(LinkedHashSet()) }
        @Suppress("UNCHECKED_CAST")
        val wrapped: (Any?) -> Unit = { value -> listener(value as T) }
        set.add(wrapped)
        return {
            keySubscribers[key]?.let { current ->
                current.remove(wrapped)
                if (current.isEmpty()) keySubscribers.remove(key)
            }
        }
    }

    private fun notifySubscribers(key: String, value: Any?) {
        val snapshot = keySubscribers[key]?.let { synchronized(it) { it.toList() } } ?: return
        for (cb in snapshot) {
            runCatching { cb(value) }
        }
    }

    @Suppress("UNCHECKED_CAST")
    suspend fun <T> cached(
        key: String,
        ttlMs: Long,
        staleWhileRevalidateMs: Long = 0L,
        codec: Codec<T>? = null,
        shouldCache: ((T) -> Boolean)? = null,
        fetcher: suspend () -> T,
    ): T {
        val now = System.currentTimeMillis()
        val l1Hit = synchronized(l1Lock) { l1Store[key] }
        if (l1Hit != null) {
            val age = now - l1Hit.timestampMs
            if (age < ttlMs) {
                return l1Hit.value as T
            }
            if (staleWhileRevalidateMs > 0L && age < ttlMs + staleWhileRevalidateMs) {
                triggerBackgroundRevalidate(key, codec, shouldCache, fetcher)
                return l1Hit.value as T
            }
        }

        if (codec != null && isL2Allowed(key)) {
            val l2Hit = readL2(key, codec)
            if (l2Hit != null) {
                val age = now - l2Hit.timestampMs
                if (age < ttlMs) {
                    synchronized(l1Lock) { l1Store[key] = l2Hit }
                    return l2Hit.value as T
                }
                if (staleWhileRevalidateMs > 0L && age < ttlMs + staleWhileRevalidateMs) {
                    synchronized(l1Lock) { l1Store[key] = l2Hit }
                    triggerBackgroundRevalidate(key, codec, shouldCache, fetcher)
                    return l2Hit.value as T
                }
            }
        }

        return fetchAndStore(key, codec, shouldCache, notifyOnResolve = false, fetcher = fetcher)
    }

    suspend fun <T> cachedSWR(
        key: String,
        freshTtlMs: Long,
        staleTtlMs: Long,
        codec: Codec<T>? = null,
        shouldCache: ((T) -> Boolean)? = null,
        fetcher: suspend () -> T,
    ): T = cached(
        key = key,
        ttlMs = freshTtlMs,
        staleWhileRevalidateMs = staleTtlMs,
        codec = codec,
        shouldCache = shouldCache,
        fetcher = fetcher,
    )

    @Suppress("UNCHECKED_CAST")
    fun <T> peekCached(key: String, maxAgeMs: Long = 30 * 60_000L, codec: Codec<T>? = null): T? {
        val now = System.currentTimeMillis()
        val l1Hit = synchronized(l1Lock) { l1Store[key] }
        if (l1Hit != null && now - l1Hit.timestampMs < maxAgeMs) {
            return l1Hit.value as T
        }
        if (codec != null && isL2Allowed(key)) {
            val l2Hit = readL2Sync(key, codec)
            if (l2Hit != null && now - l2Hit.timestampMs < maxAgeMs) {
                synchronized(l1Lock) { l1Store[key] = l2Hit }
                return l2Hit.value as T
            }
        }
        return null
    }

    fun <T> primeCache(key: String, value: T, codec: Codec<T>? = null) {
        val serialized = if (codec != null && isL2Allowed(key)) {
            runCatching { codec.encode(value) }.getOrNull()
        } else {
            null
        }
        val entry = CacheEntry(
            timestampMs = System.currentTimeMillis(),
            value = value,
            serializedJson = serialized,
        )
        synchronized(l1Lock) { l1Store[key] = entry }
        if (serialized != null) {
            bgScope.launch { writeL2Sync(key, entry.timestampMs, serialized) }
        }
        notifySubscribers(key, value)
    }

    private fun <T> triggerBackgroundRevalidate(
        key: String,
        codec: Codec<T>?,
        shouldCache: ((T) -> Boolean)?,
        fetcher: suspend () -> T,
    ) {
        if (inflight.containsKey(key)) return
        bgScope.launch {
            runCatching {
                fetchAndStore(key, codec, shouldCache, notifyOnResolve = true, fetcher = fetcher)
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private suspend fun <T> fetchAndStore(
        key: String,
        codec: Codec<T>?,
        shouldCache: ((T) -> Boolean)?,
        notifyOnResolve: Boolean,
        fetcher: suspend () -> T,
    ): T {
        val existing = inflight[key]
        if (existing != null) {
            return existing.await() as T
        }

        val deferred = CompletableDeferred<Any?>()
        val prev = inflight.putIfAbsent(key, deferred)
        if (prev != null) {
            return prev.await() as T
        }

        return try {
            val result = fetcher()
            if (shouldCache == null || shouldCache(result)) {
                val serialized = if (codec != null && isL2Allowed(key)) {
                    runCatching { codec.encode(result) }.getOrNull()
                } else {
                    null
                }
                val entry = CacheEntry(
                    timestampMs = System.currentTimeMillis(),
                    value = result,
                    serializedJson = serialized,
                )
                synchronized(l1Lock) { l1Store[key] = entry }
                if (serialized != null) {
                    writeL2(key, entry.timestampMs, serialized)
                }
                if (notifyOnResolve) {
                    notifySubscribers(key, result)
                }
            }
            deferred.complete(result)
            result
        } catch (t: Throwable) {
            deferred.completeExceptionally(t)
            throw t
        } finally {
            inflight.remove(key, deferred)
        }
    }

    fun invalidate(prefix: String = "") {
        synchronized(l1Lock) {
            if (prefix.isEmpty()) {
                l1Store.clear()
            } else {
                val it = l1Store.entries.iterator()
                while (it.hasNext()) {
                    if (it.next().key.startsWith(prefix)) it.remove()
                }
            }
        }
        bgScope.launch {
            deleteL2ByPrefix(prefix)
        }
    }

    fun invalidateUserCaches(userId: String? = null) {
        if (!userId.isNullOrBlank()) {
            invalidate("u:$userId:")
            invalidate("quota:$userId")
        } else {
            invalidate("u:")
            invalidate("quota:")
        }
        invalidate("admin:")
        invalidate("requests:")
        invalidate("home:requests")
        invalidate("collections:")
    }

    fun invalidateCatalogCaches() {
        for (prefix in CATALOG_INVALIDATE_PREFIXES) {
            invalidate(prefix)
        }
        synchronized(l1Lock) {
            val it = l1Store.entries.iterator()
            while (it.hasNext()) {
                if (USER_CATALOG_COUNTERS_RE.containsMatchIn(it.next().key)) it.remove()
            }
        }
    }

    fun emitBooksChanged() {
        invalidateCatalogCaches()
        _events.tryEmit(CatalogDomainEvent.BOOKS_CHANGED)
    }

    fun emitRequestsChanged() {
        invalidate("requests:")
        invalidate("home:requests")
        _events.tryEmit(CatalogDomainEvent.REQUESTS_CHANGED)
    }

    fun emitCollectionsChanged() {
        invalidate("collections:")
        _events.tryEmit(CatalogDomainEvent.COLLECTIONS_CHANGED)
    }

    fun emitCategoriesChanged() {
        invalidate("categories")
        invalidate("admin:categories")
        _events.tryEmit(CatalogDomainEvent.CATEGORIES_CHANGED)
    }

    fun emitSiteSettingsChanged() {
        invalidate("site_settings")
        _events.tryEmit(CatalogDomainEvent.SITE_SETTINGS_CHANGED)
    }

    fun clearAllClientCaches() {
        synchronized(l1Lock) { l1Store.clear() }
        inflight.clear()
        bgScope.launch {
            l2Dir.listFiles()?.forEach { runCatching { it.delete() } }
        }
    }

    fun pruneExpiredL2(maxAgeMs: Long = 45 * 60_000L) {
        bgScope.launch {
            val cutoff = System.currentTimeMillis() - maxAgeMs
            l2Dir.listFiles()?.forEach { file ->
                if (!file.name.endsWith(".json")) return@forEach
                val ts = runCatching { JSONObject(file.readText()).optLong("t", 0L) }.getOrDefault(0L)
                if (ts < cutoff) {
                    runCatching { file.delete() }
                }
            }
        }
    }

    private fun isL2Allowed(key: String): Boolean {
        return !key.startsWith("u:") && !key.startsWith("admin:") && !key.startsWith("quota:")
    }

    private suspend fun <T> readL2(key: String, codec: Codec<T>): CacheEntry? =
        withContext(Dispatchers.IO) { readL2Sync(key, codec) }

    private fun <T> readL2Sync(key: String, codec: Codec<T>): CacheEntry? {
        val file = l2FileForKey(key)
        if (!file.exists()) return null
        return runCatching {
            val wrapper = JSONObject(file.readText())
            val ts = wrapper.optLong("t", 0L)
            val payload = wrapper.optString("v", "")
            if (ts <= 0L || payload.isEmpty()) return null
            val decoded = codec.decode(payload)
            CacheEntry(timestampMs = ts, value = decoded, serializedJson = payload)
        }.getOrNull()
    }

    private suspend fun writeL2(key: String, timestampMs: Long, payload: String) =
        withContext(Dispatchers.IO) { writeL2Sync(key, timestampMs, payload) }

    private fun writeL2Sync(key: String, timestampMs: Long, payload: String) {
        if (!isL2Allowed(key) || payload.length > L2_MAX_ITEM_CHARS) return
        val file = l2FileForKey(key)
        val tmp = File(l2Dir, "${file.name}.tmp")
        runCatching {
            val obj = JSONObject()
                .put("k", key)
                .put("t", timestampMs)
                .put("v", payload)
            tmp.writeText(obj.toString())
            if (file.exists()) file.delete()
            tmp.renameTo(file)
        }.onFailure {
            runCatching { tmp.delete() }
        }
    }

    private fun deleteL2ByPrefix(prefix: String) {
        val files = l2Dir.listFiles() ?: return
        for (file in files) {
            if (!file.name.endsWith(".json")) continue
            if (prefix.isEmpty()) {
                runCatching { file.delete() }
                continue
            }
            val key = runCatching { JSONObject(file.readText()).optString("k", "") }.getOrDefault("")
            if (key.startsWith(prefix)) {
                runCatching { file.delete() }
            }
        }
    }

    private fun l2FileForKey(key: String): File {
        val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return File(l2Dir, "$hex.json")
    }

    companion object {
        private const val MAX_L1_ENTRIES = 300
        private const val L2_DIR_NAME = "boooqd_l2_v1"
        private const val L2_MAX_ITEM_CHARS = 180_000

        private val USER_CATALOG_COUNTERS_RE = Regex("^u:[^:]+:(uploads:|stats|libcounts)")

        private val CATALOG_INVALIDATE_PREFIXES = listOf(
            "search:",
            "home:",
            "book:",
            "related:",
            "trending:",
            "featured",
            "categories",
            "tags",
            "admin:pending:",
            "admin:stats",
            "uploader:",
            "collections:",
            "authors:",
            "editions:",
        )
    }
}
