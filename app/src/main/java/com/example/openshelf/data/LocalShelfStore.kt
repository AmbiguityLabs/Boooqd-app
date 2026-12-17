package com.example.openshelf.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.InkPenStyle
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MarkShapeKind
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.NotebookFontScale
import com.example.openshelf.model.NotebookPaperStyle
import com.example.openshelf.model.NotebookPaperTint
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.ShowcaseSection
import com.example.openshelf.model.UserSession
import com.example.openshelf.model.resolveAppLang
import com.example.openshelf.ui.viewmodel.ExternalFileActionPref
import com.example.openshelf.ui.viewmodel.ShelfPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

private val Context.shelfDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "boooqd_shelf_prefs",
)

/**
 * Durable Jetpack DataStore + local file persistence for:
 * - Auth session (JWT, refresh token, expiry)
 * - Theme, palette, language, feed customization, reader & notebook settings
 * - Local collections, created/followed authors, author showcase prefs, reading progress fallback
 * - Per-book PDF & Teacher Notebook annotations
 */
class LocalShelfStore(context: Context) {
    private val appContext = context.applicationContext
    private val dataStore = appContext.shelfDataStore
    private val annotationsDir = File(appContext.filesDir, "boooqd_annotations").apply { mkdirs() }

    val prefsFlow: Flow<ShelfPrefs> = dataStore.data.map { p -> decodeShelfPrefs(p) }

    suspend fun getPrefs(): ShelfPrefs = prefsFlow.first()

    suspend fun saveSession(session: UserSession?) {
        dataStore.edit { p ->
            if (session == null) {
                p.remove(KEY_SESSION_JSON)
            } else {
                val obj = JSONObject()
                    .put("accessToken", session.accessToken)
                    .put("userId", session.userId)
                    .put("email", session.email)
                    .put("displayName", session.displayName)
                    .put("refreshToken", session.refreshToken)
                    .put("expiresAtEpochSec", session.expiresAtEpochSec)
                p[KEY_SESSION_JSON] = obj.toString()
            }
        }
    }

    suspend fun updateAppearance(
        themeSetting: AppThemeSetting? = null,
        palette: BrandPalette? = null,
        colorTone: ColorTone? = null,
        langSetting: AppLangSetting? = null,
        bengaliDigits: Boolean? = null,
        uploadCloudAnimationEnabled: Boolean? = null,
    ) {
        dataStore.edit { p ->
            themeSetting?.let { p[KEY_THEME] = it.name }
            palette?.let { p[KEY_PALETTE] = it.name }
            colorTone?.let { p[KEY_COLOR_TONE] = it.name }
            langSetting?.let { p[KEY_LANG_SETTING] = it.name }
            bengaliDigits?.let { p[KEY_BN_DIGITS] = it }
            uploadCloudAnimationEnabled?.let { p[KEY_UPLOAD_ANIM] = it }
        }
    }

    suspend fun saveFeedPrefs(feedPrefs: FeedPreferences) {
        dataStore.edit { p ->
            p[KEY_FEED_PREFS_JSON] = encodeFeedPrefs(feedPrefs)
        }
    }

    suspend fun saveReaderPrefs(
        readerTheme: ReaderTheme? = null,
        viewMode: PdfViewMode? = null,
        fitMode: PdfFitMode? = null,
        invertMode: PdfInvertMode? = null,
        warmth: Float? = null,
        doubleTapZoom: Float? = null,
        tapZones: Boolean? = null,
        keepScreenOn: Boolean? = null,
    ) {
        dataStore.edit { p ->
            readerTheme?.let { p[KEY_READER_THEME] = it.name }
            viewMode?.let { p[KEY_READER_VIEW_MODE] = it.name }
            fitMode?.let { p[KEY_READER_FIT_MODE] = it.name }
            invertMode?.let { p[KEY_READER_INVERT_MODE] = it.name }
            warmth?.let { p[KEY_READER_WARMTH] = it.coerceIn(0f, 1f) }
            doubleTapZoom?.let { p[KEY_READER_ZOOM] = it.coerceIn(1.25f, 4.0f) }
            tapZones?.let { p[KEY_READER_TAP_ZONES] = it }
            keepScreenOn?.let { p[KEY_READER_KEEP_SCREEN_ON] = it }
        }
    }

    suspend fun saveNotebookPrefs(notebookPrefs: NotebookWorkspacePrefs) {
        dataStore.edit { p ->
            p[KEY_NOTEBOOK_PREFS_JSON] = encodeNotebookPrefs(notebookPrefs)
        }
    }

    suspend fun saveExternalFilePrefs(
        openWithPref: ExternalFileActionPref? = null,
        shareToPref: ExternalFileActionPref? = null,
    ) {
        dataStore.edit { p ->
            openWithPref?.let { p[KEY_OPEN_WITH_PREF] = it.name }
            shareToPref?.let { p[KEY_SHARE_TO_PREF] = it.name }
        }
    }

    // ── Local Collections, Created/Followed Authors & Showcase ──

    suspend fun getLocalCollections(): List<BookCollection> {
        val raw = dataStore.data.first()[KEY_LOCAL_COLLECTIONS_JSON].orEmpty()
        if (raw.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                BookCollection(
                    id = obj.optCleanString("id"),
                    name = obj.optCleanString("name"),
                    description = obj.optNullableString("description"),
                    kind = obj.optCleanString("kind", "reading_list"),
                    authorFocus = obj.optNullableString("authorFocus"),
                    accentTone = obj.optCleanString("accentTone", "evergreen"),
                    coverUrl = obj.optNullableString("coverUrl"),
                    isPublic = false,
                    isLocal = true,
                    ownerId = obj.optCleanString("ownerId"),
                    bookIds = obj.optJSONArray("bookIds")?.toStringList().orEmpty(),
                    previewCovers = obj.optJSONArray("previewCovers")?.toStringList().orEmpty(),
                    bookCount = obj.optIntNullable("bookCount")
                        ?: obj.optJSONArray("bookIds")?.length() ?: 0,
                )
            }.filter { it.id.isNotEmpty() && it.name.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    suspend fun saveLocalCollections(collections: List<BookCollection>) {
        val arr = JSONArray()
        for (c in collections) {
            val obj = JSONObject()
                .put("id", c.id)
                .put("name", c.name)
                .put("description", c.description)
                .put("kind", c.kind)
                .put("authorFocus", c.authorFocus)
                .put("accentTone", c.accentTone)
                .put("coverUrl", c.coverUrl)
                .put("ownerId", c.ownerId)
                .put("bookCount", c.bookIds.size)
                .put("bookIds", JSONArray(c.bookIds))
                .put("previewCovers", JSONArray(c.previewCovers.filterNotNull()))
            arr.put(obj)
        }
        dataStore.edit { it[KEY_LOCAL_COLLECTIONS_JSON] = arr.toString() }
    }

    suspend fun getFollowedAuthors(): Set<String> {
        val raw = dataStore.data.first()[KEY_FOLLOWED_AUTHORS_JSON].orEmpty()
        return if (raw.isEmpty()) emptySet()
        else runCatching { JSONArray(raw).toStringList().toSet() }.getOrDefault(emptySet())
    }

    suspend fun saveFollowedAuthors(authors: Set<String>) {
        dataStore.edit { it[KEY_FOLLOWED_AUTHORS_JSON] = JSONArray(authors.toList()).toString() }
    }

    suspend fun getNotifiedAuthors(): Set<String> {
        val raw = dataStore.data.first()[KEY_NOTIFIED_AUTHORS_JSON].orEmpty()
        return if (raw.isEmpty()) emptySet()
        else runCatching { JSONArray(raw).toStringList().toSet() }.getOrDefault(emptySet())
    }

    suspend fun saveNotifiedAuthors(authors: Set<String>) {
        dataStore.edit { it[KEY_NOTIFIED_AUTHORS_JSON] = JSONArray(authors.toList()).toString() }
    }

    suspend fun getCreatedAuthors(): List<CreatedAuthorEntry> {
        val raw = dataStore.data.first()[KEY_CREATED_AUTHORS_JSON].orEmpty()
        if (raw.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = obj.optCleanString("name")
                if (name.isEmpty()) return@mapNotNull null
                CreatedAuthorEntry(
                    name = name,
                    avatarUrl = obj.optNullableString("avatarUrl"),
                    bio = obj.optNullableString("bio"),
                    bookCount = obj.optIntNullable("bookCount") ?: 0,
                    createdAtMillis = obj.optLongOrZero("createdAtMillis"),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCreatedAuthors(entries: List<CreatedAuthorEntry>) {
        val arr = JSONArray()
        for (entry in entries) {
            arr.put(
                JSONObject()
                    .put("name", entry.name)
                    .put("avatarUrl", entry.avatarUrl)
                    .put("bio", entry.bio)
                    .put("bookCount", entry.bookCount)
                    .put("createdAtMillis", entry.createdAtMillis),
            )
        }
        dataStore.edit { it[KEY_CREATED_AUTHORS_JSON] = arr.toString() }
    }

    suspend fun getShowcasePrefsMap(): Map<String, AuthorShowcasePrefs> {
        val raw = dataStore.data.first()[KEY_SHOWCASE_PREFS_JSON].orEmpty()
        if (raw.isEmpty()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val map = LinkedHashMap<String, AuthorShowcasePrefs>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val order = obj.optJSONArray("sectionOrder")?.toStringList()
                    ?.mapNotNull { name -> ShowcaseSection.entries.firstOrNull { it.name == name } }
                    ?.takeIf { it.isNotEmpty() }
                    ?: listOf(ShowcaseSection.TOP_TEN, ShowcaseSection.BOOKS, ShowcaseSection.BOOKLISTS)
                val top10 = obj.optJSONArray("top10BookIds")?.toStringList().orEmpty()
                val tagline = obj.optCleanString("customTagline")
                map[key] = AuthorShowcasePrefs(
                    sectionOrder = order,
                    top10BookIds = top10,
                    customTagline = tagline,
                )
            }
            map
        }.getOrDefault(emptyMap())
    }

    suspend fun saveShowcasePrefsMap(map: Map<String, AuthorShowcasePrefs>) {
        val root = JSONObject()
        for ((k, v) in map) {
            root.put(
                k,
                JSONObject()
                    .put("sectionOrder", JSONArray(v.sectionOrder.map { it.name }))
                    .put("top10BookIds", JSONArray(v.top10BookIds))
                    .put("customTagline", v.customTagline),
            )
        }
        dataStore.edit { it[KEY_SHOWCASE_PREFS_JSON] = root.toString() }
    }

    // ── Local Reading Progress Fallback ──

    suspend fun getLocalReadingProgress(): List<ReadingProgress> {
        val raw = dataStore.data.first()[KEY_LOCAL_PROGRESS_JSON].orEmpty()
        if (raw.isEmpty()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val bookId = obj.optCleanString("bookId")
                if (bookId.isEmpty()) return@mapNotNull null
                ReadingProgress(
                    bookId = bookId,
                    bookTitle = obj.optCleanString("bookTitle"),
                    bookAuthor = obj.optCleanString("bookAuthor"),
                    coverUrl = obj.optNullableString("coverUrl"),
                    lastPage = obj.optIntNullable("lastPage") ?: 0,
                    totalPages = obj.optIntNullable("totalPages") ?: 0,
                    updatedAtMillis = obj.optLongOrZero("updatedAtMillis"),
                    localFilePath = obj.optNullableString("localFilePath"),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun upsertLocalReadingProgress(item: ReadingProgress) {
        val current = getLocalReadingProgress().toMutableList()
        current.removeAll { it.bookId == item.bookId }
        current.add(0, item)
        val trimmed = current.take(40)
        val arr = JSONArray()
        for (p in trimmed) {
            arr.put(
                JSONObject()
                    .put("bookId", p.bookId)
                    .put("bookTitle", p.bookTitle)
                    .put("bookAuthor", p.bookAuthor)
                    .put("coverUrl", p.coverUrl)
                    .put("lastPage", p.lastPage)
                    .put("totalPages", p.totalPages)
                    .put("updatedAtMillis", p.updatedAtMillis)
                    .put("localFilePath", p.localFilePath),
            )
        }
        dataStore.edit { it[KEY_LOCAL_PROGRESS_JSON] = arr.toString() }
    }

    suspend fun getDismissedAnnouncementId(): String? =
        dataStore.data.first()[KEY_DISMISSED_ANNOUNCEMENT_ID]

    suspend fun setDismissedAnnouncementId(id: String) {
        dataStore.edit { it[KEY_DISMISSED_ANNOUNCEMENT_ID] = id }
    }

    // ── Per-Book PDF & Notebook Annotations (File-backed JSON) ──

    suspend fun loadBookAnnotations(bookId: String): BookReaderAnnotations =
        withContext(Dispatchers.IO) {
            val file = annotationFile(bookId)
            if (!file.exists()) return@withContext BookReaderAnnotations(bookId = bookId)
            runCatching {
                val root = JSONObject(file.readText())
                val marksArr = root.optJSONArray("marks") ?: JSONArray()
                val marks = ArrayList<PageMark>(marksArr.length())
                for (i in 0 until marksArr.length()) {
                    val m = marksArr.optJSONObject(i) ?: continue
                    val kind = runCatching { PageMarkKind.valueOf(m.optCleanString("kind", "INK")) }
                        .getOrDefault(PageMarkKind.INK)
                    val penStyle = runCatching { InkPenStyle.valueOf(m.optCleanString("penStyle", "PEN")) }
                        .getOrDefault(InkPenStyle.PEN)
                    val shapeKind = m.optNullableString("shapeKind")?.let { s ->
                        runCatching { MarkShapeKind.valueOf(s) }.getOrNull()
                    }
                    val ptsArr = m.optJSONArray("points")
                    val points = if (ptsArr != null) {
                        (0 until ptsArr.length()).mapNotNull { j ->
                            val pt = ptsArr.optJSONObject(j) ?: return@mapNotNull null
                            PageMarkPoint(
                                x = pt.optDoubleOrZero("x").toFloat(),
                                y = pt.optDoubleOrZero("y").toFloat(),
                            )
                        }
                    } else {
                        emptyList()
                    }
                    val rectObj = m.optJSONObject("rect")
                    val rect = rectObj?.let {
                        PageMarkRect(
                            x = it.optDoubleOrZero("x").toFloat(),
                            y = it.optDoubleOrZero("y").toFloat(),
                            width = it.optDoubleOrZero("width").toFloat(),
                            height = it.optDoubleOrZero("height").toFloat(),
                        )
                    }
                    marks += PageMark(
                        id = m.optCleanString("id"),
                        pageIndex = m.optIntNullable("pageIndex") ?: 0,
                        scope = m.optCleanString("scope", "reader"),
                        kind = kind,
                        colorArgb = m.optLongOrZero("colorArgb").takeIf { it != 0L } ?: 0xFF0F172A,
                        opacity = m.optDoubleOrZero("opacity").toFloat().takeIf { it > 0f } ?: 1f,
                        strokeWidth = m.optDoubleOrZero("strokeWidth").toFloat().takeIf { it > 0f } ?: 0.004f,
                        penStyle = penStyle,
                        points = points,
                        rect = rect,
                        shapeKind = shapeKind,
                        filled = m.optBooleanOrFalse("filled"),
                        text = m.optNullableString("text"),
                        bold = m.optBooleanOrFalse("bold"),
                        italic = m.optBooleanOrFalse("italic"),
                        keyCard = m.optBooleanOrFalse("keyCard"),
                        isChecklist = m.optBooleanOrFalse("isChecklist"),
                        fontSizeSp = m.optDoubleOrZero("fontSizeSp").toFloat().takeIf { it > 0f } ?: 14f,
                        createdAtMillis = m.optLongOrZero("createdAtMillis"),
                    )
                }
                val bmArr = root.optJSONArray("bookmarkedPages") ?: JSONArray()
                val bmPages = LinkedHashSet<Int>()
                for (i in 0 until bmArr.length()) {
                    bmPages.add(bmArr.optInt(i))
                }
                BookReaderAnnotations(
                    bookId = bookId,
                    marks = marks,
                    extraPages = root.optIntNullable("extraPages") ?: 0,
                    bookmarkedPages = bmPages,
                    updatedAtMillis = root.optLongOrZero("updatedAtMillis"),
                )
            }.getOrDefault(BookReaderAnnotations(bookId = bookId))
        }

    suspend fun saveBookAnnotations(annotations: BookReaderAnnotations) =
        withContext(Dispatchers.IO) {
            val file = annotationFile(annotations.bookId)
            val tmp = File(annotationsDir, "${file.name}.tmp")
            val marksArr = JSONArray()
            for (m in annotations.marks) {
                val obj = JSONObject()
                    .put("id", m.id)
                    .put("pageIndex", m.pageIndex)
                    .put("scope", m.scope)
                    .put("kind", m.kind.name)
                    .put("colorArgb", m.colorArgb)
                    .put("opacity", m.opacity.toDouble())
                    .put("strokeWidth", m.strokeWidth.toDouble())
                    .put("penStyle", m.penStyle.name)
                    .put("filled", m.filled)
                    .put("text", m.text)
                    .put("bold", m.bold)
                    .put("italic", m.italic)
                    .put("keyCard", m.keyCard)
                    .put("isChecklist", m.isChecklist)
                    .put("fontSizeSp", m.fontSizeSp.toDouble())
                    .put("createdAtMillis", m.createdAtMillis)
                if (m.shapeKind != null) obj.put("shapeKind", m.shapeKind.name)
                if (m.points.isNotEmpty()) {
                    val pts = JSONArray()
                    for (pt in m.points) {
                        pts.put(JSONObject().put("x", pt.x.toDouble()).put("y", pt.y.toDouble()))
                    }
                    obj.put("points", pts)
                }
                if (m.rect != null) {
                    obj.put(
                        "rect",
                        JSONObject()
                            .put("x", m.rect.x.toDouble())
                            .put("y", m.rect.y.toDouble())
                            .put("width", m.rect.width.toDouble())
                            .put("height", m.rect.height.toDouble()),
                    )
                }
                marksArr.put(obj)
            }
            val root = JSONObject()
                .put("bookId", annotations.bookId)
                .put("extraPages", annotations.extraPages)
                .put("updatedAtMillis", annotations.updatedAtMillis)
                .put("bookmarkedPages", JSONArray(annotations.bookmarkedPages.toList()))
                .put("marks", marksArr)
            runCatching {
                tmp.writeText(root.toString())
                if (file.exists()) file.delete()
                tmp.renameTo(file)
            }.onFailure {
                runCatching { tmp.delete() }
            }
        }

    private fun annotationFile(bookId: String): File {
        val safe = bookId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(annotationsDir, "$safe.json")
    }

    private fun decodeShelfPrefs(p: Preferences): ShelfPrefs {
        val themeSetting = p[KEY_THEME]?.let { name ->
            AppThemeSetting.entries.firstOrNull { it.name == name }
        } ?: AppThemeSetting.LIGHT
        val palette = p[KEY_PALETTE]?.let { name ->
            BrandPalette.entries.firstOrNull { it.name == name }
        } ?: BrandPalette.EVERGREEN
        val colorTone = p[KEY_COLOR_TONE]?.let { name ->
            ColorTone.entries.firstOrNull { it.name == name }
        } ?: ColorTone.NEUTRAL
        val langSetting = p[KEY_LANG_SETTING]?.let { name ->
            AppLangSetting.entries.firstOrNull { it.name == name }
        } ?: AppLangSetting.EN
        val resolvedLang = resolveAppLang(langSetting)

        val readerTheme = p[KEY_READER_THEME]?.let { name ->
            ReaderTheme.entries.firstOrNull { it.name == name }
        } ?: ReaderTheme.PAPER
        val viewMode = p[KEY_READER_VIEW_MODE]?.let { name ->
            PdfViewMode.entries.firstOrNull { it.name == name }
        } ?: PdfViewMode.CONTINUOUS
        val fitMode = p[KEY_READER_FIT_MODE]?.let { name ->
            PdfFitMode.entries.firstOrNull { it.name == name }
        } ?: PdfFitMode.FIT_WIDTH
        val invertMode = p[KEY_READER_INVERT_MODE]?.let { name ->
            PdfInvertMode.entries.firstOrNull { it.name == name }
        } ?: PdfInvertMode.OFF

        val session = p[KEY_SESSION_JSON]?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                val access = obj.optCleanString("accessToken")
                val uid = obj.optCleanString("userId")
                if (access.isEmpty() || uid.isEmpty()) null
                else UserSession(
                    accessToken = access,
                    userId = uid,
                    email = obj.optCleanString("email"),
                    displayName = obj.optCleanString("displayName"),
                    refreshToken = obj.optCleanString("refreshToken"),
                    expiresAtEpochSec = obj.optLongOrZero("expiresAtEpochSec"),
                )
            }.getOrNull()
        }

        val feedPrefs = p[KEY_FEED_PREFS_JSON]?.let(::decodeFeedPrefs) ?: FeedPreferences()
        val notebookPrefs = p[KEY_NOTEBOOK_PREFS_JSON]?.let(::decodeNotebookPrefs) ?: NotebookWorkspacePrefs()

        return ShelfPrefs(
            themeSetting = themeSetting,
            palette = palette,
            colorTone = colorTone,
            langSetting = langSetting,
            lang = resolvedLang,
            bengaliDigits = p[KEY_BN_DIGITS] ?: true,
            uploadCloudAnimationEnabled = p[KEY_UPLOAD_ANIM] ?: true,
            feedPrefs = feedPrefs,
            readerTheme = readerTheme,
            readerViewMode = viewMode,
            readerFitMode = fitMode,
            readerInvertMode = invertMode,
            readerWarmth = p[KEY_READER_WARMTH] ?: 0f,
            readerDoubleTapZoom = p[KEY_READER_ZOOM] ?: 2.0f,
            readerTapZones = p[KEY_READER_TAP_ZONES] ?: true,
            readerKeepScreenOn = p[KEY_READER_KEEP_SCREEN_ON] ?: false,
            notebookPrefs = notebookPrefs,
            openWithFilePref = p[KEY_OPEN_WITH_PREF]?.let { n ->
                ExternalFileActionPref.entries.firstOrNull { it.name == n }
            } ?: ExternalFileActionPref.ASK,
            shareToFilePref = p[KEY_SHARE_TO_PREF]?.let { n ->
                ExternalFileActionPref.entries.firstOrNull { it.name == n }
            } ?: ExternalFileActionPref.ASK,
            session = session,
        )
    }

    private fun encodeFeedPrefs(f: FeedPreferences): String = JSONObject()
        .put("heroMode", f.heroMode.name)
        .put("showHomeAnnouncements", f.showHomeAnnouncements)
        .put("homeOrder", JSONArray(f.homeOrder.map { it.name }))
        .put("homeHidden", JSONArray(f.homeHidden.map { it.name }))
        .put("exploreOrder", JSONArray(f.exploreOrder.map { it.name }))
        .put("exploreHidden", JSONArray(f.exploreHidden.map { it.name }))
        .put("libraryOrder", JSONArray(f.libraryOrder.map { it.name }))
        .put("libraryHidden", JSONArray(f.libraryHidden.map { it.name }))
        .put("menuOrder", JSONArray(f.menuOrder.map { it.name }))
        .put("menuHidden", JSONArray(f.menuHidden.map { it.name }))
        .put("feedLangFilter", f.feedLangFilter.name)
        .put("defaultBrowseSort", f.defaultBrowseSort.name)
        .put("preferredCategories", JSONArray(f.preferredCategories.toList()))
        .toString()

    private fun decodeFeedPrefs(raw: String): FeedPreferences = runCatching {
        val o = JSONObject(raw)
        val homeOrder = FeedPreferences.normalizeOrder(
            o.optJSONArray("homeOrder")?.toStringList().orEmpty()
                .mapNotNull { n -> HomeFeedSectionId.entries.firstOrNull { it.name == n } },
            HomeFeedSectionId.entries,
        )
        val exploreOrder = FeedPreferences.normalizeOrder(
            o.optJSONArray("exploreOrder")?.toStringList().orEmpty()
                .mapNotNull { n -> ExploreFeedSectionId.entries.firstOrNull { it.name == n } },
            ExploreFeedSectionId.entries,
        )
        val libraryOrder = FeedPreferences.normalizeOrder(
            o.optJSONArray("libraryOrder")?.toStringList().orEmpty()
                .mapNotNull { n -> LibraryFeedId.entries.firstOrNull { it.name == n } },
            LibraryFeedId.entries,
        )
        val menuOrder = FeedPreferences.normalizeOrder(
            o.optJSONArray("menuOrder")?.toStringList().orEmpty()
                .mapNotNull { n -> MenuShortcutId.entries.firstOrNull { it.name == n } },
            MenuShortcutId.entries,
        )
        FeedPreferences(
            heroMode = HeroFeedMode.entries.firstOrNull { it.name == o.optCleanString("heroMode") }
                ?: HeroFeedMode.MIXED,
            showHomeAnnouncements = o.optBooleanOrFalse("showHomeAnnouncements", default = true),
            homeOrder = homeOrder,
            homeHidden = FeedPreferences.normalizeHidden(
                o.optJSONArray("homeHidden")?.toStringList().orEmpty()
                    .mapNotNull { n -> HomeFeedSectionId.entries.firstOrNull { it.name == n } }.toSet(),
                homeOrder,
            ),
            exploreOrder = exploreOrder,
            exploreHidden = FeedPreferences.normalizeHidden(
                o.optJSONArray("exploreHidden")?.toStringList().orEmpty()
                    .mapNotNull { n -> ExploreFeedSectionId.entries.firstOrNull { it.name == n } }.toSet(),
                exploreOrder,
            ),
            libraryOrder = libraryOrder,
            libraryHidden = FeedPreferences.normalizeHidden(
                o.optJSONArray("libraryHidden")?.toStringList().orEmpty()
                    .mapNotNull { n -> LibraryFeedId.entries.firstOrNull { it.name == n } }.toSet(),
                libraryOrder,
            ),
            menuOrder = menuOrder,
            menuHidden = FeedPreferences.normalizeHidden(
                o.optJSONArray("menuHidden")?.toStringList().orEmpty()
                    .mapNotNull { n -> MenuShortcutId.entries.firstOrNull { it.name == n } }.toSet(),
                menuOrder,
            ),
            feedLangFilter = FeedLangFilter.entries.firstOrNull { it.name == o.optCleanString("feedLangFilter") }
                ?: FeedLangFilter.ALL,
            defaultBrowseSort = BookSort.entries.firstOrNull { it.name == o.optCleanString("defaultBrowseSort") }
                ?: BookSort.POPULAR,
            preferredCategories = o.optJSONArray("preferredCategories")?.toStringList().orEmpty().toSet(),
        )
    }.getOrDefault(FeedPreferences())

    private fun encodeNotebookPrefs(n: NotebookWorkspacePrefs): String = JSONObject()
        .put("paperStyle", n.paperStyle.name)
        .put("paperTint", n.paperTint.name)
        .put("fontScale", n.fontScale.name)
        .put("highContrast", n.highContrast)
        .put("stylusOnly", n.stylusOnly)
        .put("smartShapes", n.smartShapes)
        .put("sheetHeightFraction", n.sheetHeightFraction.toDouble())
        .put("customPaletteArgb", JSONArray(n.customPaletteArgb))
        .toString()

    private fun decodeNotebookPrefs(raw: String): NotebookWorkspacePrefs = runCatching {
        val o = JSONObject(raw)
        val colorsArr = o.optJSONArray("customPaletteArgb")
        val palette = if (colorsArr != null) {
            (0 until colorsArr.length()).map { colorsArr.optLong(it) }.filter { it != 0L }
        } else {
            emptyList()
        }
        NotebookWorkspacePrefs(
            paperStyle = NotebookPaperStyle.entries.firstOrNull { it.name == o.optCleanString("paperStyle") }
                ?: NotebookPaperStyle.RULED,
            paperTint = NotebookPaperTint.entries.firstOrNull { it.name == o.optCleanString("paperTint") }
                ?: NotebookPaperTint.AUTO,
            fontScale = NotebookFontScale.entries.firstOrNull { it.name == o.optCleanString("fontScale") }
                ?: NotebookFontScale.M,
            highContrast = o.optBooleanOrFalse("highContrast"),
            stylusOnly = o.optBooleanOrFalse("stylusOnly"),
            smartShapes = o.optBooleanOrFalse("smartShapes", default = true),
            sheetHeightFraction = o.optDoubleOrZero("sheetHeightFraction").toFloat().takeIf { it in 0.25f..0.9f } ?: 0.56f,
            customPaletteArgb = palette,
        )
    }.getOrDefault(NotebookWorkspacePrefs())

    companion object {
        private val KEY_SESSION_JSON = stringPreferencesKey("session_json")
        private val KEY_THEME = stringPreferencesKey("theme_setting")
        private val KEY_PALETTE = stringPreferencesKey("brand_palette")
        private val KEY_COLOR_TONE = stringPreferencesKey("color_tone")
        private val KEY_LANG_SETTING = stringPreferencesKey("lang_setting")
        private val KEY_BN_DIGITS = booleanPreferencesKey("bengali_digits")
        private val KEY_UPLOAD_ANIM = booleanPreferencesKey("upload_cloud_anim")
        private val KEY_FEED_PREFS_JSON = stringPreferencesKey("feed_prefs_json")
        private val KEY_READER_THEME = stringPreferencesKey("reader_theme")
        private val KEY_READER_VIEW_MODE = stringPreferencesKey("reader_view_mode")
        private val KEY_READER_FIT_MODE = stringPreferencesKey("reader_fit_mode")
        private val KEY_READER_INVERT_MODE = stringPreferencesKey("reader_invert_mode")
        private val KEY_READER_WARMTH = floatPreferencesKey("reader_warmth")
        private val KEY_READER_ZOOM = floatPreferencesKey("reader_double_tap_zoom")
        private val KEY_READER_TAP_ZONES = booleanPreferencesKey("reader_tap_zones")
        private val KEY_READER_KEEP_SCREEN_ON = booleanPreferencesKey("reader_keep_screen_on")
        private val KEY_NOTEBOOK_PREFS_JSON = stringPreferencesKey("notebook_prefs_json")
        private val KEY_OPEN_WITH_PREF = stringPreferencesKey("open_with_file_pref")
        private val KEY_SHARE_TO_PREF = stringPreferencesKey("share_to_file_pref")
        private val KEY_LOCAL_COLLECTIONS_JSON = stringPreferencesKey("local_collections_json")
        private val KEY_FOLLOWED_AUTHORS_JSON = stringPreferencesKey("followed_authors_json")
        private val KEY_NOTIFIED_AUTHORS_JSON = stringPreferencesKey("notified_authors_json")
        private val KEY_CREATED_AUTHORS_JSON = stringPreferencesKey("created_authors_json")
        private val KEY_SHOWCASE_PREFS_JSON = stringPreferencesKey("showcase_prefs_json")
        private val KEY_LOCAL_PROGRESS_JSON = stringPreferencesKey("local_progress_json")
        private val KEY_DISMISSED_ANNOUNCEMENT_ID = stringPreferencesKey("dismissed_announcement_id")
    }
}
