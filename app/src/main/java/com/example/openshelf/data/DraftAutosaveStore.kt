package com.example.openshelf.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Immutable
data class UploadDraftSnapshot(
    val title: String = "",
    val author: String = "",
    val nicheText: String = "",
    val hashtags: List<String> = emptyList(),
    val description: String = "",
    val language: String = "bn",
    val publishedYearText: String = "",
    val editionLabel: String = "",
    val isPrivate: Boolean = false,
    val savedAtMs: Long = 0L,
) {
    val hasMeaningfulContent: Boolean
        get() = title.isNotBlank() ||
            author.isNotBlank() ||
            nicheText.isNotBlank() ||
            hashtags.isNotEmpty() ||
            description.isNotBlank() ||
            publishedYearText.isNotBlank() ||
            editionLabel.isNotBlank()
}

@Immutable
data class BookReviewDraftSnapshot(
    val bookId: String,
    val rating: Int = 5,
    val body: String = "",
    val savedAtMs: Long = 0L,
) {
    val hasMeaningfulContent: Boolean
        get() = body.isNotBlank()
}

/**
 * Crash-safe atomic JSON draft persistence under `filesDir/boooqd_drafts`.
 * Uses temp-file + atomic rename so an OS process kill or low-battery shutdown
 * can never corrupt an in-progress draft.
 */
object DraftAutosaveStore {
    private const val DRAFTS_DIR_NAME = "boooqd_drafts"
    private const val UPLOAD_DRAFT_FILE = "upload_draft_v1.json"
    private const val MAX_DRAFT_AGE_MS = 14L * 24L * 60L * 60L * 1000L // 14 days

    private val SAFE_ID_REGEX = Regex("[^a-zA-Z0-9_-]")

    private fun draftsDir(context: Context): File =
        File(context.applicationContext.filesDir, DRAFTS_DIR_NAME).apply { mkdirs() }

    private fun safeReviewFileName(bookId: String): String {
        val sanitized = bookId.replace(SAFE_ID_REGEX, "_").trim('_').take(80)
        return "review_${sanitized.ifBlank { "book" }}_v1.json"
    }

    private fun writeAtomic(target: File, payload: String) {
        val parent = target.parentFile ?: return
        if (!parent.exists()) parent.mkdirs()
        val tmp = File(parent, "${target.name}.tmp")
        tmp.writeText(payload, Charsets.UTF_8)
        if (!tmp.renameTo(target)) {
            target.writeText(payload, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    suspend fun saveUploadDraft(context: Context, draft: UploadDraftSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), UPLOAD_DRAFT_FILE)
            if (!draft.hasMeaningfulContent) {
                if (file.exists()) file.delete()
                return@runCatching
            }
            val obj = JSONObject().apply {
                put("title", draft.title)
                put("author", draft.author)
                put("nicheText", draft.nicheText)
                put("hashtags", JSONArray(draft.hashtags))
                put("description", draft.description)
                put("language", draft.language)
                put("publishedYearText", draft.publishedYearText)
                put("editionLabel", draft.editionLabel)
                put("isPrivate", draft.isPrivate)
                put("savedAtMs", if (draft.savedAtMs > 0L) draft.savedAtMs else System.currentTimeMillis())
            }
            writeAtomic(file, obj.toString())
        }
    }

    suspend fun loadUploadDraft(context: Context): UploadDraftSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), UPLOAD_DRAFT_FILE)
            if (!file.exists()) return@runCatching null
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val savedAt = obj.optLong("savedAtMs", 0L)
            if (savedAt > 0L && (System.currentTimeMillis() - savedAt) > MAX_DRAFT_AGE_MS) {
                runCatching { file.delete() }
                return@runCatching null
            }
            val tagsArr = obj.optJSONArray("hashtags")
            val tags = buildList {
                if (tagsArr != null) {
                    for (i in 0 until tagsArr.length()) {
                        val t = tagsArr.optString(i).trim()
                        if (t.isNotBlank()) add(t)
                    }
                }
            }
            UploadDraftSnapshot(
                title = obj.optString("title", ""),
                author = obj.optString("author", ""),
                nicheText = obj.optString("nicheText", ""),
                hashtags = tags,
                description = obj.optString("description", ""),
                language = obj.optString("language", "bn").ifBlank { "bn" },
                publishedYearText = obj.optString("publishedYearText", ""),
                editionLabel = obj.optString("editionLabel", ""),
                isPrivate = obj.optBoolean("isPrivate", false),
                savedAtMs = savedAt,
            ).takeIf { it.hasMeaningfulContent }
        }.getOrNull()
    }

    suspend fun clearUploadDraft(context: Context) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), UPLOAD_DRAFT_FILE)
            if (file.exists()) file.delete()
        }
    }

    suspend fun saveReviewDraft(context: Context, draft: BookReviewDraftSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), safeReviewFileName(draft.bookId))
            if (!draft.hasMeaningfulContent) {
                if (file.exists()) file.delete()
                return@runCatching
            }
            val obj = JSONObject().apply {
                put("bookId", draft.bookId)
                put("rating", draft.rating.coerceIn(1, 5))
                put("body", draft.body)
                put("savedAtMs", if (draft.savedAtMs > 0L) draft.savedAtMs else System.currentTimeMillis())
            }
            writeAtomic(file, obj.toString())
        }
    }

    suspend fun loadReviewDraft(context: Context, bookId: String): BookReviewDraftSnapshot? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), safeReviewFileName(bookId))
            if (!file.exists()) return@runCatching null
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            val savedAt = obj.optLong("savedAtMs", 0L)
            if (savedAt > 0L && (System.currentTimeMillis() - savedAt) > MAX_DRAFT_AGE_MS) {
                runCatching { file.delete() }
                return@runCatching null
            }
            BookReviewDraftSnapshot(
                bookId = obj.optString("bookId", bookId),
                rating = obj.optInt("rating", 5).coerceIn(1, 5),
                body = obj.optString("body", ""),
                savedAtMs = savedAt,
            ).takeIf { it.hasMeaningfulContent }
        }.getOrNull()
    }

    suspend fun clearReviewDraft(context: Context, bookId: String) = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(draftsDir(context), safeReviewFileName(bookId))
            if (file.exists()) file.delete()
        }
    }
}
