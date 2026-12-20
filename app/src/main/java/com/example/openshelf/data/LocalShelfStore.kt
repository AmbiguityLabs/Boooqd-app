package com.example.openshelf.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.runtime.Immutable
import androidx.core.util.AtomicFile
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.resolveAppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BottomNavGlassStyle
import com.example.openshelf.model.BottomNavPrefs
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.NavFontWeightMode
import com.example.openshelf.model.NavSelectedBorderStyle
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.Category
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
import com.example.openshelf.model.PageNote
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.ShowcaseSection
import com.example.openshelf.model.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

private val Context.openShelfDataStore by preferencesDataStore(name = "openshelf_prefs_v1")

enum class ExternalFileActionPref {
    ASK,
    VIEW,
    UPLOAD,
}

@Immutable
data class ShelfPrefs(
    val langSetting: AppLangSetting = AppLangSetting.SYSTEM,
    val lang: AppLang = resolveAppLang(langSetting),
    val themeSetting: AppThemeSetting = AppThemeSetting.LIGHT,
    val palette: BrandPalette = BrandPalette.EVERGREEN,
    val colorTone: ColorTone = ColorTone.NEUTRAL,
    val bottomNavGlassStyle: BottomNavGlassStyle = BottomNavGlassStyle.BLUR,
    val glassFrostLevel: Float = 0.72f,
    val bottomNavPrefs: BottomNavPrefs = BottomNavPrefs(),
    val bengaliDigits: Boolean = true,
    val uploadCloudAnimationEnabled: Boolean = true,
    val openWithFilePref: ExternalFileActionPref = ExternalFileActionPref.ASK,
    val shareToFilePref: ExternalFileActionPref = ExternalFileActionPref.ASK,
    val readerTheme: ReaderTheme = ReaderTheme.PAPER,
    val readerViewMode: PdfViewMode = PdfViewMode.CONTINUOUS,
    val readerFitMode: PdfFitMode = PdfFitMode.FIT_WIDTH,
    val readerInvertMode: PdfInvertMode = PdfInvertMode.OFF,
    val readerInvertDark: Boolean = readerInvertMode != PdfInvertMode.OFF,
    val readerKeepScreenOn: Boolean = true,
    val readerWarmth: Float = 0f,
    val readerDoubleTapZoom: Float = 2.0f,
    val readerTapZones: Boolean = true,
    val notebookPrefs: NotebookWorkspacePrefs = NotebookWorkspacePrefs(),
    val feedPrefs: FeedPreferences = FeedPreferences(),
    val session: UserSession? = null,
    val dismissedUpdateVersionCode: Int = 0,
)

class LocalShelfStore(private val context: Context) {

    private object Keys {
        val LANG = stringPreferencesKey("lang")
        val THEME = stringPreferencesKey("theme")
        val PALETTE = stringPreferencesKey("palette")
        val COLOR_TONE = stringPreferencesKey("color_tone")
        val BOTTOM_NAV_GLASS_STYLE = stringPreferencesKey("bottom_nav_glass_style")
        val GLASS_FROST_LEVEL = floatPreferencesKey("glass_frost_level")
        val BOTTOM_NAV_PREFS_JSON = stringPreferencesKey("bottom_nav_prefs_json")
        val BN_DIGITS = booleanPreferencesKey("bn_digits")
        val UPLOAD_CLOUD_ANIMATION = booleanPreferencesKey("upload_cloud_animation")
        val OPEN_WITH_FILE_PREF = stringPreferencesKey("open_with_file_pref")
        val SHARE_TO_FILE_PREF = stringPreferencesKey("share_to_file_pref")
        val READER_THEME = stringPreferencesKey("reader_theme")
        val READER_VIEW_MODE = stringPreferencesKey("reader_view_mode")
        val READER_FIT_MODE = stringPreferencesKey("reader_fit_mode")
        val READER_INVERT_DARK = booleanPreferencesKey("reader_invert_dark")
        val READER_INVERT_MODE = stringPreferencesKey("reader_invert_mode")
        val READER_KEEP_SCREEN_ON = booleanPreferencesKey("reader_keep_screen_on")
        val READER_WARMTH = floatPreferencesKey("reader_warmth")
        val READER_DOUBLE_TAP_ZOOM = floatPreferencesKey("reader_double_tap_zoom")
        val READER_TAP_ZONES = booleanPreferencesKey("reader_tap_zones")
        val NB_PAPER_STYLE = stringPreferencesKey("nb_paper_style")
        val NB_PAPER_TINT = stringPreferencesKey("nb_paper_tint")
        val NB_FONT_SCALE = stringPreferencesKey("nb_font_scale")
        val NB_HIGH_CONTRAST = booleanPreferencesKey("nb_high_contrast")
        val NB_STYLUS_ONLY = booleanPreferencesKey("nb_stylus_only")
        val NB_SMART_SHAPES = booleanPreferencesKey("nb_smart_shapes")
        val NB_SHEET_HEIGHT = floatPreferencesKey("nb_sheet_height")
        val NB_CUSTOM_COLORS = stringPreferencesKey("nb_custom_colors")
        val AUTH_TOKEN = stringPreferencesKey("auth_token")
        val AUTH_REFRESH_TOKEN = stringPreferencesKey("auth_refresh_token")
        val AUTH_UID = stringPreferencesKey("auth_uid")
        val AUTH_EMAIL = stringPreferencesKey("auth_email")
        val AUTH_NAME = stringPreferencesKey("auth_name")
        val FEED_HERO_MODE = stringPreferencesKey("feed_hero_mode")
        val FEED_SHOW_ANNOUNCEMENTS = booleanPreferencesKey("feed_show_announcements")
        val FEED_HOME_ORDER = stringPreferencesKey("feed_home_order")
        val FEED_HOME_HIDDEN = stringPreferencesKey("feed_home_hidden")
        val FEED_EXPLORE_ORDER = stringPreferencesKey("feed_explore_order")
        val FEED_EXPLORE_HIDDEN = stringPreferencesKey("feed_explore_hidden")
        val FEED_LIBRARY_ORDER = stringPreferencesKey("feed_library_order")
        val FEED_LIBRARY_HIDDEN = stringPreferencesKey("feed_library_hidden")
        val FEED_MENU_ORDER = stringPreferencesKey("feed_menu_order")
        val FEED_MENU_HIDDEN = stringPreferencesKey("feed_menu_hidden")
        val FEED_LANG_FILTER = stringPreferencesKey("feed_lang_filter")
        val FEED_DEFAULT_SORT = stringPreferencesKey("feed_default_sort")
        val FEED_PREFERRED_CATEGORIES = stringPreferencesKey("feed_preferred_categories")
        val DISMISSED_UPDATE_VC = intPreferencesKey("dismissed_update_vc")
    }

    val persistentDownloadsDir: File
        get() = File(context.filesDir, "openshelf_downloads").apply { mkdirs() }

    val pdfCacheDir: File
        get() = File(context.cacheDir, "openshelf_pdfs").apply { mkdirs() }

    val pdfStreamBlocksDir: File
        get() = File(context.cacheDir, "openshelf_pdf_blocks").apply { mkdirs() }

    private val stateDir: File
        get() = File(context.filesDir, "openshelf_state").apply { mkdirs() }

    private val marksDir: File
        get() = File(stateDir, "reader_marks").apply { mkdirs() }

    private val writeLock = Any()

    private fun writeUtf8Atomically(dest: File, payload: String) {
        synchronized(writeLock) {
            dest.parentFile?.mkdirs()
            val atomic = AtomicFile(dest)
            var fos: FileOutputStream? = null
            try {
                fos = atomic.startWrite()
                fos.write(payload.toByteArray(Charsets.UTF_8))
                atomic.finishWrite(fos)
            } catch (t: Throwable) {
                atomic.failWrite(fos)
                throw t
            }
        }
    }

    private fun safePathSegment(raw: String?, fallback: String): String =
        Companion.safePathSegment(raw, fallback)

    private fun confinedFile(baseDir: File, fileName: String): File {
        val candidate = File(baseDir, fileName)
        val baseCanonical = baseDir.canonicalPath
        val targetCanonical = candidate.canonicalPath
        require(targetCanonical == baseCanonical || targetCanonical.startsWith(baseCanonical + File.separator)) {
            "Resolved path escapes target directory"
        }
        return candidate
    }

    private fun userScopeDir(userId: String?): File {
        val safe = safePathSegment(userId, "guest")
        val usersRoot = File(stateDir, "users").apply { mkdirs() }
        return confinedFile(usersRoot, safe).apply { mkdirs() }
    }

    private fun scopedFile(userId: String?, name: String): File {
        val scoped = File(userScopeDir(userId), name)
        if (!scoped.exists()) {
            val legacy = File(stateDir, name)
            if (legacy.exists()) {
                runCatching { legacy.copyTo(scoped, overwrite = false) }
            }
        }
        return scoped
    }

    val prefsFlow: Flow<ShelfPrefs> = context.openShelfDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
        val rawToken = p[Keys.AUTH_TOKEN]
        val token = rawToken?.let { SecureTokenCipher.decrypt(it) }.orEmpty()
        val refreshToken = p[Keys.AUTH_REFRESH_TOKEN]?.let { SecureTokenCipher.decrypt(it) }.orEmpty()
        val session = if (token.isNotBlank()) {
            UserSession(
                accessToken = token,
                userId = p[Keys.AUTH_UID].orEmpty(),
                email = p[Keys.AUTH_EMAIL].orEmpty(),
                displayName = p[Keys.AUTH_NAME].orEmpty(),
                refreshToken = refreshToken,
            )
        } else null
        val customPalette = p[Keys.NB_CUSTOM_COLORS]
            ?.split(',')
            ?.mapNotNull { it.trim().toLongOrNull() }
            .orEmpty()
        val langSetting = runCatching {
            AppLangSetting.valueOf(p[Keys.LANG] ?: AppLangSetting.SYSTEM.name)
        }.getOrDefault(AppLangSetting.SYSTEM)
        ShelfPrefs(
            langSetting = langSetting,
            lang = resolveAppLang(langSetting),
            themeSetting = runCatching {
                AppThemeSetting.valueOf(p[Keys.THEME] ?: AppThemeSetting.LIGHT.name)
            }.getOrDefault(AppThemeSetting.LIGHT),
            palette = runCatching {
                BrandPalette.valueOf(p[Keys.PALETTE] ?: BrandPalette.EVERGREEN.name)
            }.getOrDefault(BrandPalette.EVERGREEN),
            colorTone = runCatching {
                ColorTone.valueOf(p[Keys.COLOR_TONE] ?: ColorTone.NEUTRAL.name)
            }.getOrDefault(ColorTone.NEUTRAL),
            bottomNavGlassStyle = runCatching {
                BottomNavGlassStyle.valueOf(p[Keys.BOTTOM_NAV_GLASS_STYLE] ?: BottomNavGlassStyle.BLUR.name)
            }.getOrDefault(BottomNavGlassStyle.BLUR),
            glassFrostLevel = (p[Keys.GLASS_FROST_LEVEL] ?: 0.72f).coerceIn(0.25f, 1.0f),
            bottomNavPrefs = decodeBottomNavPrefs(p[Keys.BOTTOM_NAV_PREFS_JSON]),
            bengaliDigits = p[Keys.BN_DIGITS] ?: true,
            uploadCloudAnimationEnabled = p[Keys.UPLOAD_CLOUD_ANIMATION] ?: true,
            openWithFilePref = runCatching {
                ExternalFileActionPref.valueOf(p[Keys.OPEN_WITH_FILE_PREF] ?: ExternalFileActionPref.ASK.name)
            }.getOrDefault(ExternalFileActionPref.ASK),
            shareToFilePref = runCatching {
                ExternalFileActionPref.valueOf(p[Keys.SHARE_TO_FILE_PREF] ?: ExternalFileActionPref.ASK.name)
            }.getOrDefault(ExternalFileActionPref.ASK),
            readerTheme = runCatching {
                ReaderTheme.valueOf(p[Keys.READER_THEME] ?: ReaderTheme.PAPER.name)
            }.getOrDefault(ReaderTheme.PAPER),
            readerViewMode = runCatching {
                PdfViewMode.valueOf(p[Keys.READER_VIEW_MODE] ?: PdfViewMode.CONTINUOUS.name)
            }.getOrDefault(PdfViewMode.CONTINUOUS),
            readerFitMode = runCatching {
                PdfFitMode.valueOf(p[Keys.READER_FIT_MODE] ?: PdfFitMode.FIT_WIDTH.name)
            }.getOrDefault(PdfFitMode.FIT_WIDTH),
            readerInvertMode = run {
                val rawMode = p[Keys.READER_INVERT_MODE]
                if (rawMode != null) {
                    runCatching { PdfInvertMode.valueOf(rawMode) }.getOrDefault(PdfInvertMode.OFF)
                } else if (p[Keys.READER_INVERT_DARK] == true) {
                    PdfInvertMode.SMART
                } else {
                    PdfInvertMode.OFF
                }
            },
            readerInvertDark = run {
                val rawMode = p[Keys.READER_INVERT_MODE]
                if (rawMode != null) {
                    runCatching { PdfInvertMode.valueOf(rawMode) }.getOrDefault(PdfInvertMode.OFF) != PdfInvertMode.OFF
                } else {
                    p[Keys.READER_INVERT_DARK] ?: false
                }
            },
            readerKeepScreenOn = p[Keys.READER_KEEP_SCREEN_ON] ?: true,
            readerWarmth = (p[Keys.READER_WARMTH] ?: 0f).coerceIn(0f, 0.45f),
            readerDoubleTapZoom = (p[Keys.READER_DOUBLE_TAP_ZOOM] ?: 2.0f).coerceIn(1.5f, 3.0f),
            readerTapZones = p[Keys.READER_TAP_ZONES] ?: true,
            notebookPrefs = NotebookWorkspacePrefs(
                paperStyle = runCatching {
                    NotebookPaperStyle.valueOf(p[Keys.NB_PAPER_STYLE] ?: NotebookPaperStyle.RULED.name)
                }.getOrDefault(NotebookPaperStyle.RULED),
                paperTint = runCatching {
                    NotebookPaperTint.valueOf(p[Keys.NB_PAPER_TINT] ?: NotebookPaperTint.AUTO.name)
                }.getOrDefault(NotebookPaperTint.AUTO),
                fontScale = runCatching {
                    NotebookFontScale.valueOf(p[Keys.NB_FONT_SCALE] ?: NotebookFontScale.M.name)
                }.getOrDefault(NotebookFontScale.M),
                highContrast = p[Keys.NB_HIGH_CONTRAST] ?: false,
                stylusOnly = p[Keys.NB_STYLUS_ONLY] ?: false,
                smartShapes = p[Keys.NB_SMART_SHAPES] ?: true,
                sheetHeightFraction = (p[Keys.NB_SHEET_HEIGHT] ?: 0.56f).coerceIn(0.32f, 0.9f),
                customPaletteArgb = customPalette,
            ),
            feedPrefs = run {
                val homeOrder = FeedPreferences.normalizeOrder(
                    raw = p[Keys.FEED_HOME_ORDER].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { HomeFeedSectionId.valueOf(token.trim()) }.getOrNull() },
                    all = HomeFeedSectionId.entries,
                )
                val homeHidden = FeedPreferences.normalizeHidden(
                    raw = p[Keys.FEED_HOME_HIDDEN].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { HomeFeedSectionId.valueOf(token.trim()) }.getOrNull() }
                        .toSet(),
                    order = homeOrder,
                )
                val exploreOrder = FeedPreferences.normalizeOrder(
                    raw = p[Keys.FEED_EXPLORE_ORDER].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { ExploreFeedSectionId.valueOf(token.trim()) }.getOrNull() },
                    all = ExploreFeedSectionId.entries,
                )
                val exploreHidden = FeedPreferences.normalizeHidden(
                    raw = p[Keys.FEED_EXPLORE_HIDDEN].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { ExploreFeedSectionId.valueOf(token.trim()) }.getOrNull() }
                        .toSet(),
                    order = exploreOrder,
                )
                val libraryOrder = FeedPreferences.normalizeOrder(
                    raw = p[Keys.FEED_LIBRARY_ORDER].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { LibraryFeedId.valueOf(token.trim()) }.getOrNull() },
                    all = LibraryFeedId.entries,
                )
                val libraryHidden = FeedPreferences.normalizeHidden(
                    raw = p[Keys.FEED_LIBRARY_HIDDEN].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { LibraryFeedId.valueOf(token.trim()) }.getOrNull() }
                        .toSet(),
                    order = libraryOrder,
                )
                val menuOrder = FeedPreferences.normalizeOrder(
                    raw = p[Keys.FEED_MENU_ORDER].orEmpty().split(',')
                        .mapNotNull { token -> runCatching { MenuShortcutId.valueOf(token.trim()) }.getOrNull() },
                    all = MenuShortcutId.entries,
                )
                val rawMenuHiddenStr = p[Keys.FEED_MENU_HIDDEN]
                val rawMenuHidden = if (rawMenuHiddenStr == null) {
                    setOf(MenuShortcutId.CONTINUE_READING, MenuShortcutId.TOGGLE_THEME)
                } else {
                    rawMenuHiddenStr.split(',')
                        .mapNotNull { token -> runCatching { MenuShortcutId.valueOf(token.trim()) }.getOrNull() }
                        .toSet()
                }
                val menuHidden = FeedPreferences.normalizeHidden(
                    raw = rawMenuHidden,
                    order = menuOrder,
                )
                val preferredCats = p[Keys.FEED_PREFERRED_CATEGORIES].orEmpty().split('|')
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toSet()
                FeedPreferences(
                    heroMode = runCatching {
                        HeroFeedMode.valueOf(p[Keys.FEED_HERO_MODE] ?: HeroFeedMode.MIXED.name)
                    }.getOrDefault(HeroFeedMode.MIXED),
                    showHomeAnnouncements = p[Keys.FEED_SHOW_ANNOUNCEMENTS] ?: true,
                    homeOrder = homeOrder,
                    homeHidden = homeHidden,
                    exploreOrder = exploreOrder,
                    exploreHidden = exploreHidden,
                    libraryOrder = libraryOrder,
                    libraryHidden = libraryHidden,
                    menuOrder = menuOrder,
                    menuHidden = menuHidden,
                    feedLangFilter = runCatching {
                        FeedLangFilter.valueOf(p[Keys.FEED_LANG_FILTER] ?: FeedLangFilter.ALL.name)
                    }.getOrDefault(FeedLangFilter.ALL),
                    defaultBrowseSort = runCatching {
                        BookSort.valueOf(p[Keys.FEED_DEFAULT_SORT] ?: BookSort.POPULAR.name)
                    }.getOrDefault(BookSort.POPULAR),
                    preferredCategories = preferredCats,
                )
            },
            session = session,
            dismissedUpdateVersionCode = p[Keys.DISMISSED_UPDATE_VC] ?: 0,
        )
    }.distinctUntilChanged()

    suspend fun setDismissedUpdateVersionCode(versionCode: Int) {
        context.openShelfDataStore.edit { it[Keys.DISMISSED_UPDATE_VC] = versionCode }
    }

    suspend fun setLangSetting(setting: AppLangSetting) {
        context.openShelfDataStore.edit { it[Keys.LANG] = setting.name }
    }

    suspend fun setLang(lang: AppLang) {
        setLangSetting(if (lang == AppLang.BN) AppLangSetting.BN else AppLangSetting.EN)
    }

    suspend fun setTheme(theme: AppThemeSetting) {
        context.openShelfDataStore.edit { it[Keys.THEME] = theme.name }
    }

    suspend fun setPalette(palette: BrandPalette) {
        context.openShelfDataStore.edit { it[Keys.PALETTE] = palette.name }
    }

    suspend fun setColorTone(tone: ColorTone) {
        context.openShelfDataStore.edit { it[Keys.COLOR_TONE] = tone.name }
    }

    suspend fun setBottomNavGlassStyle(style: BottomNavGlassStyle) {
        context.openShelfDataStore.edit { it[Keys.BOTTOM_NAV_GLASS_STYLE] = style.name }
    }

    suspend fun setGlassFrostLevel(level: Float) {
        context.openShelfDataStore.edit { it[Keys.GLASS_FROST_LEVEL] = level.coerceIn(0.25f, 1.0f) }
    }

    suspend fun setBottomNavPrefs(prefs: BottomNavPrefs) {
        val safe = prefs.clamped()
        context.openShelfDataStore.edit { it[Keys.BOTTOM_NAV_PREFS_JSON] = encodeBottomNavPrefs(safe) }
    }

    private fun Float.toSafeDouble(fallback: Float): Double =
        if (isFinite()) toDouble() else fallback.toDouble()

    private fun encodeBottomNavPrefs(prefs: BottomNavPrefs): String {
        val d = BottomNavPrefs()
        return JSONObject().apply {
            put("activePresetId", prefs.activePresetId)
            put("barHeightDp", prefs.barHeightDp.toSafeDouble(d.barHeightDp))
            put("barWidthFraction", prefs.barWidthFraction.toSafeDouble(d.barWidthFraction))
            put("barRoundnessDp", prefs.barRoundnessDp.toSafeDouble(d.barRoundnessDp))
            put("barBgOpacity", prefs.barBgOpacity.toSafeDouble(d.barBgOpacity))
            put("barBlurStrength", prefs.barBlurStrength.toSafeDouble(d.barBlurStrength))
            put("barBorderWidthDp", prefs.barBorderWidthDp.toSafeDouble(d.barBorderWidthDp))
            put("barBorderOpacity", prefs.barBorderOpacity.toSafeDouble(d.barBorderOpacity))
            put("iconSizeDp", prefs.iconSizeDp.toSafeDouble(d.iconSizeDp))
            put("labelSizeSp", prefs.labelSizeSp.toSafeDouble(d.labelSizeSp))
            put("fontWeight", prefs.fontWeight.name)
            put("showLabels", prefs.showLabels)
            put("activeLabelOnly", prefs.activeLabelOnly)
            put("showHubOrb", prefs.showHubOrb)
            put("hiddenTabs", JSONArray(prefs.hiddenTabs.toList()))
            put("selectedBorderStyle", prefs.selectedBorderStyle.name)
            put("selectedRoundnessDp", prefs.selectedRoundnessDp.toSafeDouble(d.selectedRoundnessDp))
            put("selectedBorderWidthDp", prefs.selectedBorderWidthDp.toSafeDouble(d.selectedBorderWidthDp))
            put("selectedBorderOpacity", prefs.selectedBorderOpacity.toSafeDouble(d.selectedBorderOpacity))
            put("indicatorAlwaysVisible", prefs.indicatorAlwaysVisible)
            put("deblurInsideLens", prefs.deblurInsideLens)
        }.toString()
    }

    private fun decodeBottomNavPrefs(raw: String?): BottomNavPrefs {
        if (raw.isNullOrBlank()) return BottomNavPrefs()
        return runCatching {
            val obj = JSONObject(raw)
            val d = BottomNavPrefs()
            val hiddenArr = obj.optJSONArray("hiddenTabs")
            val hidden = buildSet {
                if (hiddenArr != null) {
                    for (i in 0 until hiddenArr.length()) {
                        val key = hiddenArr.optString(i)
                        if (key in BottomNavPrefs.ALL_TAB_KEYS) add(key)
                    }
                }
            }
            // Safety: always keep at least 2 visible tabs on the capsule
            val safeHidden = if (BottomNavPrefs.ALL_TAB_KEYS.size - hidden.size < 2) emptySet() else hidden
            BottomNavPrefs(
                activePresetId = obj.optString("activePresetId", d.activePresetId),
                barHeightDp = obj.optDouble("barHeightDp", d.barHeightDp.toDouble()).toFloat(),
                barWidthFraction = obj.optDouble("barWidthFraction", d.barWidthFraction.toDouble()).toFloat(),
                barRoundnessDp = obj.optDouble("barRoundnessDp", d.barRoundnessDp.toDouble()).toFloat(),
                barBgOpacity = obj.optDouble("barBgOpacity", d.barBgOpacity.toDouble()).toFloat(),
                barBlurStrength = obj.optDouble("barBlurStrength", d.barBlurStrength.toDouble()).toFloat(),
                barBorderWidthDp = obj.optDouble("barBorderWidthDp", d.barBorderWidthDp.toDouble()).toFloat(),
                barBorderOpacity = obj.optDouble("barBorderOpacity", d.barBorderOpacity.toDouble()).toFloat(),
                iconSizeDp = obj.optDouble("iconSizeDp", d.iconSizeDp.toDouble()).toFloat(),
                labelSizeSp = obj.optDouble("labelSizeSp", d.labelSizeSp.toDouble()).toFloat(),
                fontWeight = runCatching {
                    NavFontWeightMode.valueOf(obj.optString("fontWeight", d.fontWeight.name))
                }.getOrDefault(d.fontWeight),
                showLabels = obj.optBoolean("showLabels", d.showLabels),
                activeLabelOnly = obj.optBoolean("activeLabelOnly", d.activeLabelOnly),
                showHubOrb = obj.optBoolean("showHubOrb", d.showHubOrb),
                hiddenTabs = safeHidden,
                selectedBorderStyle = runCatching {
                    NavSelectedBorderStyle.valueOf(obj.optString("selectedBorderStyle", d.selectedBorderStyle.name))
                }.getOrDefault(d.selectedBorderStyle),
                selectedRoundnessDp = obj.optDouble("selectedRoundnessDp", d.selectedRoundnessDp.toDouble()).toFloat(),
                selectedBorderWidthDp = obj.optDouble("selectedBorderWidthDp", d.selectedBorderWidthDp.toDouble()).toFloat(),
                selectedBorderOpacity = obj.optDouble("selectedBorderOpacity", d.selectedBorderOpacity.toDouble()).toFloat(),
                indicatorAlwaysVisible = obj.optBoolean("indicatorAlwaysVisible", d.indicatorAlwaysVisible),
                deblurInsideLens = obj.optBoolean("deblurInsideLens", d.deblurInsideLens),
            ).clamped()
        }.getOrDefault(BottomNavPrefs())
    }

    suspend fun setBengaliDigits(enabled: Boolean) {
        context.openShelfDataStore.edit { it[Keys.BN_DIGITS] = enabled }
    }

    suspend fun setUploadCloudAnimationEnabled(enabled: Boolean) {
        context.openShelfDataStore.edit { it[Keys.UPLOAD_CLOUD_ANIMATION] = enabled }
    }

    suspend fun setOpenWithFilePref(pref: ExternalFileActionPref) {
        context.openShelfDataStore.edit { it[Keys.OPEN_WITH_FILE_PREF] = pref.name }
    }

    suspend fun setShareToFilePref(pref: ExternalFileActionPref) {
        context.openShelfDataStore.edit { it[Keys.SHARE_TO_FILE_PREF] = pref.name }
    }

    suspend fun setReaderTheme(theme: ReaderTheme) {
        context.openShelfDataStore.edit { it[Keys.READER_THEME] = theme.name }
    }

    suspend fun setReaderViewMode(mode: PdfViewMode) {
        context.openShelfDataStore.edit { it[Keys.READER_VIEW_MODE] = mode.name }
    }

    suspend fun setReaderFitMode(fit: PdfFitMode) {
        context.openShelfDataStore.edit { it[Keys.READER_FIT_MODE] = fit.name }
    }

    suspend fun setReaderInvertDark(invert: Boolean) {
        context.openShelfDataStore.edit {
            it[Keys.READER_INVERT_DARK] = invert
            it[Keys.READER_INVERT_MODE] = if (invert) PdfInvertMode.SMART.name else PdfInvertMode.OFF.name
        }
    }

    suspend fun setReaderInvertMode(mode: PdfInvertMode) {
        context.openShelfDataStore.edit {
            it[Keys.READER_INVERT_MODE] = mode.name
            it[Keys.READER_INVERT_DARK] = mode != PdfInvertMode.OFF
        }
    }

    suspend fun setReaderKeepScreenOn(keepOn: Boolean) {
        context.openShelfDataStore.edit { it[Keys.READER_KEEP_SCREEN_ON] = keepOn }
    }

    suspend fun setReaderWarmth(warmth: Float) {
        context.openShelfDataStore.edit { it[Keys.READER_WARMTH] = warmth.coerceIn(0f, 0.45f) }
    }

    suspend fun setReaderDoubleTapZoom(zoom: Float) {
        context.openShelfDataStore.edit { it[Keys.READER_DOUBLE_TAP_ZOOM] = zoom.coerceIn(1.5f, 3.0f) }
    }

    suspend fun setReaderTapZones(enabled: Boolean) {
        context.openShelfDataStore.edit { it[Keys.READER_TAP_ZONES] = enabled }
    }

    suspend fun setNotebookPrefs(prefs: NotebookWorkspacePrefs) {
        context.openShelfDataStore.edit { p ->
            p[Keys.NB_PAPER_STYLE] = prefs.paperStyle.name
            p[Keys.NB_PAPER_TINT] = prefs.paperTint.name
            p[Keys.NB_FONT_SCALE] = prefs.fontScale.name
            p[Keys.NB_HIGH_CONTRAST] = prefs.highContrast
            p[Keys.NB_STYLUS_ONLY] = prefs.stylusOnly
            p[Keys.NB_SMART_SHAPES] = prefs.smartShapes
            p[Keys.NB_SHEET_HEIGHT] = prefs.sheetHeightFraction.coerceIn(0.32f, 0.9f)
            p[Keys.NB_CUSTOM_COLORS] = prefs.customPaletteArgb.take(12).joinToString(",")
        }
    }

    suspend fun setFeedPreferences(prefs: FeedPreferences) {
        context.openShelfDataStore.edit { p ->
            p[Keys.FEED_HERO_MODE] = prefs.heroMode.name
            p[Keys.FEED_SHOW_ANNOUNCEMENTS] = prefs.showHomeAnnouncements
            p[Keys.FEED_HOME_ORDER] = prefs.homeOrder.joinToString(",") { it.name }
            p[Keys.FEED_HOME_HIDDEN] = prefs.homeHidden.joinToString(",") { it.name }
            p[Keys.FEED_EXPLORE_ORDER] = prefs.exploreOrder.joinToString(",") { it.name }
            p[Keys.FEED_EXPLORE_HIDDEN] = prefs.exploreHidden.joinToString(",") { it.name }
            p[Keys.FEED_LIBRARY_ORDER] = prefs.libraryOrder.joinToString(",") { it.name }
            p[Keys.FEED_LIBRARY_HIDDEN] = prefs.libraryHidden.joinToString(",") { it.name }
            p[Keys.FEED_MENU_ORDER] = prefs.menuOrder.joinToString(",") { it.name }
            p[Keys.FEED_MENU_HIDDEN] = prefs.menuHidden.joinToString(",") { it.name }
            p[Keys.FEED_LANG_FILTER] = prefs.feedLangFilter.name
            p[Keys.FEED_DEFAULT_SORT] = prefs.defaultBrowseSort.name
            p[Keys.FEED_PREFERRED_CATEGORIES] = prefs.preferredCategories.joinToString("|")
        }
    }

    suspend fun saveSession(session: UserSession?) {
        context.openShelfDataStore.edit { p ->
            if (session == null) {
                p.remove(Keys.AUTH_TOKEN)
                p.remove(Keys.AUTH_REFRESH_TOKEN)
                p.remove(Keys.AUTH_UID)
                p.remove(Keys.AUTH_EMAIL)
                p.remove(Keys.AUTH_NAME)
            } else {
                p[Keys.AUTH_TOKEN] = SecureTokenCipher.encrypt(session.accessToken)
                p[Keys.AUTH_REFRESH_TOKEN] = SecureTokenCipher.encrypt(session.refreshToken)
                p[Keys.AUTH_UID] = session.userId
                p[Keys.AUTH_EMAIL] = session.email
                p[Keys.AUTH_NAME] = session.displayName
            }
        }
    }

    // --- Per-User Bookmarks, History, Progress, Likes, Notes, Custom Booklists ---

    suspend fun loadBookmarks(userId: String? = null): List<Book> = readBookListFile("bookmarks.json", userId)
    suspend fun saveBookmarks(books: List<Book>, userId: String? = null) = writeBookListFile("bookmarks.json", books, userId)

    suspend fun loadHistory(userId: String? = null): List<Book> = readBookListFile("history.json", userId)
    suspend fun saveHistory(books: List<Book>, userId: String? = null) = writeBookListFile("history.json", books.take(50), userId)

    suspend fun loadLikedIds(userId: String? = null): Set<String> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "likes.json")
        if (!file.exists()) return@withContext emptySet()
        runCatching {
            val arr = JSONArray(file.readText())
            buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(emptySet())
    }

    suspend fun saveLikedIds(ids: Set<String>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        writeUtf8Atomically(scopedFile(userId, "likes.json"), arr.toString())
    }

    suspend fun loadVotedRequestIds(userId: String? = null): Set<String> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "voted_requests.json")
        if (!file.exists()) return@withContext emptySet()
        runCatching {
            val arr = JSONArray(file.readText())
            buildSet { for (i in 0 until arr.length()) add(arr.getString(i)) }
        }.getOrDefault(emptySet())
    }

    suspend fun saveVotedRequestIds(ids: Set<String>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        ids.forEach { arr.put(it) }
        writeUtf8Atomically(scopedFile(userId, "voted_requests.json"), arr.toString())
    }

    suspend fun loadReadingProgress(userId: String? = null): List<ReadingProgress> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "reading_progress.json")
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val bookId = o.optString("bookId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                ReadingProgress(
                    bookId = bookId,
                    bookTitle = o.optString("bookTitle"),
                    bookAuthor = o.optString("bookAuthor"),
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    lastPage = o.optInt("lastPage", 0),
                    totalPages = o.optInt("totalPages", 1).coerceAtLeast(1),
                    updatedAtMillis = o.optLong("updatedAtMillis", 0L),
                    localFilePath = o.optString("localFilePath").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveReadingProgress(items: List<ReadingProgress>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (p in items.take(30)) {
            arr.put(
                JSONObject().apply {
                    put("bookId", p.bookId)
                    put("bookTitle", p.bookTitle)
                    put("bookAuthor", p.bookAuthor)
                    put("coverUrl", p.coverUrl ?: "")
                    put("lastPage", p.lastPage)
                    put("totalPages", p.totalPages)
                    put("updatedAtMillis", p.updatedAtMillis)
                    put("localFilePath", p.localFilePath ?: "")
                }
            )
        }
        writeUtf8Atomically(scopedFile(userId, "reading_progress.json"), arr.toString())
    }

    suspend fun loadPageNotes(userId: String? = null): List<PageNote> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "page_notes.json")
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val bookId = o.optString("bookId").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                PageNote(
                    id = id,
                    bookId = bookId,
                    pageIndex = o.optInt("pageIndex", 0),
                    note = o.optString("note"),
                    createdAtMillis = o.optLong("createdAtMillis", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun savePageNotes(notes: List<PageNote>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (n in notes) {
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("bookId", n.bookId)
                    put("pageIndex", n.pageIndex)
                    put("note", n.note)
                    put("createdAtMillis", n.createdAtMillis)
                }
            )
        }
        writeUtf8Atomically(scopedFile(userId, "page_notes.json"), arr.toString())
    }

    suspend fun loadBookAnnotations(bookId: String): BookReaderAnnotations = withContext(Dispatchers.IO) {
        val safeId = safePathSegment(bookId, "unknown")
        val file = confinedFile(marksDir, "marks_$safeId.json")
        if (!file.exists()) return@withContext BookReaderAnnotations(bookId = bookId)
        runCatching {
            decodeBookAnnotations(bookId, file.readText())
        }.getOrDefault(BookReaderAnnotations(bookId = bookId))
    }

    suspend fun saveBookAnnotations(annotations: BookReaderAnnotations) = withContext(Dispatchers.IO) {
        val safeId = safePathSegment(annotations.bookId, "unknown")
        val dest = confinedFile(marksDir, "marks_$safeId.json")
        writeUtf8Atomically(dest, encodeBookAnnotations(annotations))
    }

    companion object {
        private val SAFE_ID_REGEX = Regex("""[^A-Za-z0-9_\-]""")
        private val SAFE_FILENAME_REGEX = Regex("""[^A-Za-z0-9._\-]""")
        private val MULTI_DOT_REGEX = Regex("""\.{2,}""")
        private const val IO_COPY_BUFFER_BYTES = 131_072

        internal fun safePathSegment(raw: String?, fallback: String): String {
            val cleaned = raw?.trim().orEmpty()
                .replace(SAFE_ID_REGEX, "_")
                .replace("..", "_")
                .trim('_')
            return cleaned.ifBlank { fallback }.take(128)
        }

        private fun sumDirFileBytes(dir: File): Long {
            var total = 0L
            dir.listFiles()?.forEach { child ->
                total += if (child.isDirectory) sumDirFileBytes(child) else if (child.isFile) child.length() else 0L
            }
            return total
        }
        fun encodeBookAnnotations(annotations: BookReaderAnnotations): String {
            val marksArr = JSONArray()
            for (m in annotations.marks) {
                marksArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("pageIndex", m.pageIndex)
                        put("scope", m.scope)
                        put("kind", m.kind.name)
                        put("colorArgb", m.colorArgb)
                        put("opacity", m.opacity.toDouble())
                        put("strokeWidth", m.strokeWidth.toDouble())
                        put("penStyle", m.penStyle.name)
                        put(
                            "points",
                            JSONArray().apply {
                                for (pt in m.points) {
                                    put(JSONArray().apply { put(pt.x.toDouble()); put(pt.y.toDouble()) })
                                }
                            }
                        )
                        m.rect?.let { r ->
                            put(
                                "rect",
                                JSONObject().apply {
                                    put("x", r.x.toDouble())
                                    put("y", r.y.toDouble())
                                    put("width", r.width.toDouble())
                                    put("height", r.height.toDouble())
                                }
                            )
                        }
                        m.shapeKind?.let { put("shapeKind", it.name) }
                        put("filled", m.filled)
                        m.text?.let { put("text", it) }
                        put("bold", m.bold)
                        put("italic", m.italic)
                        put("keyCard", m.keyCard)
                        put("isChecklist", m.isChecklist)
                        put("fontSizeSp", m.fontSizeSp.toDouble())
                        put("createdAtMillis", m.createdAtMillis)
                    }
                )
            }
            val bookmarksArr = JSONArray().apply {
                annotations.bookmarkedPages.sorted().forEach { put(it) }
            }
            return JSONObject().apply {
                put("bookId", annotations.bookId)
                put("extraPages", annotations.extraPages)
                put("bookmarkedPages", bookmarksArr)
                put("marks", marksArr)
                put("updatedAtMillis", annotations.updatedAtMillis)
            }.toString()
        }

        fun decodeBookAnnotations(bookId: String, json: String): BookReaderAnnotations {
            val root = JSONObject(json)
            val marksArr = root.optJSONArray("marks") ?: JSONArray()
            val marks = (0 until marksArr.length()).mapNotNull { i ->
                val o = marksArr.optJSONObject(i) ?: return@mapNotNull null
                val ptsArr = o.optJSONArray("points")
                val points = if (ptsArr != null) {
                    (0 until ptsArr.length()).mapNotNull { j ->
                        val pair = ptsArr.optJSONArray(j) ?: return@mapNotNull null
                        if (pair.length() < 2) null else PageMarkPoint(
                            pair.optDouble(0, 0.0).toFloat(),
                            pair.optDouble(1, 0.0).toFloat(),
                        )
                    }
                } else emptyList()
                val rObj = o.optJSONObject("rect")
                val rect = if (rObj != null) {
                    PageMarkRect(
                        x = rObj.optDouble("x", 0.0).toFloat(),
                        y = rObj.optDouble("y", 0.0).toFloat(),
                        width = rObj.optDouble("width", 0.1).toFloat(),
                        height = rObj.optDouble("height", 0.06).toFloat(),
                    )
                } else null
                PageMark(
                    id = o.optString("id"),
                    pageIndex = o.optInt("pageIndex", 0),
                    scope = o.optString("scope", "reader"),
                    kind = runCatching { PageMarkKind.valueOf(o.optString("kind", PageMarkKind.INK.name)) }
                        .getOrDefault(PageMarkKind.INK),
                    colorArgb = o.optLong("colorArgb", 0xFF0F172A),
                    opacity = o.optDouble("opacity", 1.0).toFloat(),
                    strokeWidth = o.optDouble("strokeWidth", 0.004).toFloat(),
                    penStyle = runCatching { InkPenStyle.valueOf(o.optString("penStyle", InkPenStyle.PEN.name)) }
                        .getOrDefault(InkPenStyle.PEN),
                    points = points,
                    rect = rect,
                    shapeKind = o.optString("shapeKind").takeIf { it.isNotBlank() }?.let {
                        runCatching { MarkShapeKind.valueOf(it) }.getOrNull()
                    },
                    filled = o.optBoolean("filled", false),
                    text = if (o.has("text") && !o.isNull("text")) o.optString("text") else null,
                    bold = o.optBoolean("bold", false),
                    italic = o.optBoolean("italic", false),
                    keyCard = o.optBoolean("keyCard", false),
                    isChecklist = o.optBoolean("isChecklist", false),
                    fontSizeSp = o.optDouble("fontSizeSp", 14.0).toFloat(),
                    createdAtMillis = o.optLong("createdAtMillis", 0L),
                )
            }
            val bmArr = root.optJSONArray("bookmarkedPages") ?: JSONArray()
            val bookmarks = buildSet {
                for (i in 0 until bmArr.length()) add(bmArr.optInt(i, -1)).also { }
            }.filter { it >= 0 }.toSet()

            return BookReaderAnnotations(
                bookId = root.optString("bookId", bookId),
                marks = marks,
                extraPages = root.optInt("extraPages", 0).coerceAtLeast(0),
                bookmarkedPages = bookmarks,
                updatedAtMillis = root.optLong("updatedAtMillis", 0L),
            )
        }
    }

    suspend fun loadLocalCollections(userId: String? = null): List<BookCollection> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "local_collections.json")
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isEmpty() || name.isEmpty()) return@mapNotNull null
                val idsArr = o.optJSONArray("bookIds") ?: JSONArray()
                val ids = (0 until idsArr.length())
                    .mapNotNull { idx -> idsArr.optString(idx).takeIf { it.isNotBlank() } }
                val covArr = o.optJSONArray("previewCovers") ?: JSONArray()
                val covers = (0 until covArr.length())
                    .mapNotNull { j -> covArr.optString(j).takeIf { it.isNotBlank() } }
                val isLocal = if (id.startsWith("local_")) true else o.optBoolean("isLocal", true)
                BookCollection(
                    id = id,
                    name = name,
                    description = o.optString("description").takeIf { it.isNotBlank() },
                    kind = o.optString("kind", "personal").ifBlank { "personal" },
                    authorFocus = o.optString("authorFocus").takeIf { it.isNotBlank() },
                    accentTone = o.optString("accentTone", "evergreen").ifBlank { "evergreen" },
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    isPublic = o.optBoolean("isPublic", false),
                    isLocal = isLocal,
                    ownerId = o.optString("ownerId", ""),
                    saveCount = o.optInt("saveCount", 0),
                    iSaved = o.optBoolean("iSaved", false),
                    bookIds = ids,
                    previewCovers = covers,
                    bookCount = maxOf(ids.size, o.optInt("bookCount", ids.size)),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveLocalCollections(cols: List<BookCollection>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (c in cols.distinctBy { it.id }) {
            arr.put(
                JSONObject().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("description", c.description ?: "")
                    put("kind", c.kind)
                    put("authorFocus", c.authorFocus ?: "")
                    put("accentTone", c.accentTone)
                    put("coverUrl", c.coverUrl ?: "")
                    put("isPublic", c.isPublic)
                    put("isLocal", c.isLocal || c.id.startsWith("local_"))
                    put("ownerId", c.ownerId)
                    put("saveCount", c.saveCount)
                    put("iSaved", c.iSaved)
                    put("bookCount", maxOf(c.bookCount, c.bookIds.size))
                    put("bookIds", JSONArray(c.bookIds))
                    put("previewCovers", JSONArray(c.previewCovers.filterNotNull()))
                }
            )
        }
        writeUtf8Atomically(scopedFile(userId, "local_collections.json"), arr.toString())
    }

    suspend fun loadCreatedAuthors(userId: String? = null): List<CreatedAuthorEntry> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, "created_authors.json")
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val name = o.optString("name").trim()
                if (name.isBlank()) return@mapNotNull null
                CreatedAuthorEntry(
                    name = name,
                    avatarUrl = o.optString("avatarUrl").takeIf { it.isNotBlank() },
                    bookCount = o.optInt("bookCount", 0),
                    createdAtMillis = o.optLong("createdAtMillis", 0L),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveCreatedAuthors(authors: List<CreatedAuthorEntry>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (a in authors.distinctBy { it.name.trim().lowercase() }) {
            if (a.name.isBlank()) continue
            arr.put(
                JSONObject().apply {
                    put("name", a.name.trim())
                    put("avatarUrl", a.avatarUrl ?: "")
                    put("bookCount", a.bookCount)
                    put("createdAtMillis", a.createdAtMillis)
                },
            )
        }
        writeUtf8Atomically(scopedFile(userId, "created_authors.json"), arr.toString())
    }

    suspend fun loadAllShowcasePrefs(): Map<String, AuthorShowcasePrefs> = withContext(Dispatchers.IO) {
        val file = File(stateDir, "author_showcases.json")
        if (!file.exists()) return@withContext emptyMap()
        runCatching {
            val root = JSONObject(file.readText())
            val out = mutableMapOf<String, AuthorShowcasePrefs>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val obj = root.optJSONObject(key) ?: continue
                val orderArr = obj.optJSONArray("sectionOrder") ?: JSONArray()
                val parsedOrder = (0 until orderArr.length()).mapNotNull { idx ->
                    runCatching { ShowcaseSection.valueOf(orderArr.getString(idx)) }.getOrNull()
                }.ifEmpty {
                    listOf(ShowcaseSection.TOP_TEN, ShowcaseSection.BOOKS, ShowcaseSection.BOOKLISTS)
                }.distinct().let { existing ->
                    val missing = ShowcaseSection.entries.filterNot { it in existing }
                    existing + missing
                }
                val topArr = obj.optJSONArray("top10BookIds") ?: JSONArray()
                val topIds = (0 until topArr.length()).map { topArr.getString(it) }.take(10)
                out[key] = AuthorShowcasePrefs(
                    sectionOrder = parsedOrder,
                    top10BookIds = topIds,
                    customTagline = obj.optString("customTagline", ""),
                )
            }
            out
        }.getOrDefault(emptyMap())
    }

    suspend fun saveShowcasePrefsMap(map: Map<String, AuthorShowcasePrefs>) = withContext(Dispatchers.IO) {
        val root = JSONObject()
        for ((k, v) in map) {
            root.put(
                k,
                JSONObject().apply {
                    put("sectionOrder", JSONArray(v.sectionOrder.map { it.name }))
                    put("top10BookIds", JSONArray(v.top10BookIds.take(10)))
                    put("customTagline", v.customTagline)
                }
            )
        }
        writeUtf8Atomically(File(stateDir, "author_showcases.json"), root.toString())
    }

    fun getCachedPdfFile(bookId: String): File = getCachedBookFile(bookId, formatHint = null)

    fun getCachedBookFile(bookId: String, formatHint: String? = null): File {
        val safeId = safePathSegment(bookId, "unknown")
        val normalizedExt = BookFormatSupport.normalizeFormatToken(formatHint)
            .takeIf { it in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS }
        if (normalizedExt != null) {
            val persistentFile = confinedFile(persistentDownloadsDir, "book_$safeId.$normalizedExt")
            if (!persistentFile.exists()) {
                val legacyCacheFile = confinedFile(pdfCacheDir, "book_$safeId.$normalizedExt")
                if (legacyCacheFile.exists() && legacyCacheFile.length() > 100L) {
                    runCatching {
                        if (!legacyCacheFile.renameTo(persistentFile)) {
                            legacyCacheFile.copyTo(persistentFile, overwrite = true)
                            legacyCacheFile.delete()
                        }
                    }
                }
            }
            return persistentFile
        }

        // No format hint: find any existing cached extension (prefer non-pdf or existing file)
        for (ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
            val candidate = confinedFile(persistentDownloadsDir, "book_$safeId.$ext")
            if (candidate.exists() && candidate.length() > 100L) return candidate
        }
        for (ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
            val legacy = confinedFile(pdfCacheDir, "book_$safeId.$ext")
            if (legacy.exists() && legacy.length() > 100L) {
                val persistentFile = confinedFile(persistentDownloadsDir, "book_$safeId.$ext")
                runCatching {
                    if (!legacy.renameTo(persistentFile)) {
                        legacy.copyTo(persistentFile, overwrite = true)
                        legacy.delete()
                    }
                }
                return if (persistentFile.exists()) persistentFile else legacy
            }
        }
        return confinedFile(persistentDownloadsDir, "book_$safeId.pdf")
    }

    fun getDownloadPartFile(bookId: String, formatHint: String? = null): File {
        val safeId = safePathSegment(bookId, "unknown")
        val normalizedExt = BookFormatSupport.normalizeFormatToken(formatHint)
            .takeIf { it in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS }
        if (normalizedExt != null) {
            return confinedFile(persistentDownloadsDir, "book_$safeId.$normalizedExt.part")
        }
        for (ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
            val part = confinedFile(persistentDownloadsDir, "book_$safeId.$ext.part")
            if (part.exists() && part.length() > 0L) return part
        }
        return confinedFile(persistentDownloadsDir, "book_$safeId.pdf.part")
    }

    suspend fun deleteBookDownloadFiles(bookId: String) = withContext(Dispatchers.IO) {
        val safeId = safePathSegment(bookId, "unknown")
        for (ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
            confinedFile(persistentDownloadsDir, "book_$safeId.$ext").delete()
            confinedFile(persistentDownloadsDir, "book_$safeId.$ext.part").delete()
            confinedFile(pdfCacheDir, "book_$safeId.$ext").delete()
            confinedFile(pdfCacheDir, "book_$safeId.$ext.part").delete()
        }
    }

    suspend fun loadDownloadRecords(): List<BookDownloadRecord> = withContext(Dispatchers.IO) {
        val file = File(stateDir, "downloads_manifest.json")
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val bookObj = o.optJSONObject("book") ?: return@mapNotNull null
                val book = decodeSingleBook(bookObj)
                if (book.id.isBlank()) return@mapNotNull null
                val rawStatus = runCatching {
                    DownloadStatus.valueOf(o.optString("status", "PAUSED"))
                }.getOrDefault(DownloadStatus.PAUSED)
                val localPath = o.optString("localFilePath").takeIf { it.isNotBlank() }
                val partPath = o.optString("partFilePath").takeIf { it.isNotBlank() }
                val finalFile = localPath?.let(::File)?.takeIf { it.exists() && it.length() > 100L }
                    ?: getCachedBookFile(book.id, book.format).takeIf { it.exists() && it.length() > 100L }
                    ?: getCachedPdfFile(book.id).takeIf { it.exists() && it.length() > 100L }
                val partFile = partPath?.let(::File)?.takeIf { it.exists() && it.length() > 0L }
                    ?: getDownloadPartFile(book.id, book.format).takeIf { it.exists() && it.length() > 0L }
                val normalizedStatus = when {
                    finalFile != null -> DownloadStatus.COMPLETED
                    rawStatus == DownloadStatus.DOWNLOADING || rawStatus == DownloadStatus.QUEUED -> DownloadStatus.PAUSED
                    rawStatus == DownloadStatus.COMPLETED -> return@mapNotNull null
                    else -> rawStatus
                }
                BookDownloadRecord(
                    book = book,
                    status = normalizedStatus,
                    downloadedBytes = when {
                        normalizedStatus == DownloadStatus.COMPLETED && finalFile != null -> finalFile.length()
                        partFile != null && partFile.exists() -> partFile.length()
                        else -> o.optLong("downloadedBytes", 0L)
                    },
                    totalBytes = maxOf(
                        o.optLong("totalBytes", book.sizeBytes),
                        finalFile?.length() ?: 0L,
                        book.sizeBytes,
                    ),
                    localFilePath = finalFile?.takeIf { it.exists() }?.absolutePath,
                    partFilePath = partFile?.takeIf { it.exists() }?.absolutePath,
                    errorMessage = o.optString("errorMessage").takeIf { it.isNotBlank() },
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis()),
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun saveDownloadRecords(records: List<BookDownloadRecord>) = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONArray()
            for (rec in records) {
                arr.put(
                    JSONObject().apply {
                        put("book", encodeSingleBook(rec.book))
                        put("status", rec.status.name)
                        put("downloadedBytes", rec.downloadedBytes)
                        put("totalBytes", rec.totalBytes)
                        put("localFilePath", rec.localFilePath ?: "")
                        put("partFilePath", rec.partFilePath ?: "")
                        put("errorMessage", rec.errorMessage ?: "")
                        put("updatedAtMillis", rec.updatedAtMillis)
                    }
                )
            }
            writeUtf8Atomically(File(stateDir, "downloads_manifest.json"), arr.toString())
        }
    }

    data class StorageBreakdown(
        val savedBookCount: Int,
        val savedDownloadsBytes: Long,
        val streamBookCount: Int,
        val streamCacheBytes: Long,
    )

    suspend fun getStorageBreakdown(): StorageBreakdown = withContext(Dispatchers.IO) {
        val persistentNames = HashSet<String>()
        var persistentCompleted = 0
        var persistentBytes = 0L
        persistentDownloadsDir.listFiles()?.forEach { f ->
            if (!f.isFile) return@forEach
            val len = f.length()
            val name = f.name
            val ext = BookFormatSupport.extractExtensionFromPathOrUrl(name)
            val validBook = ext.isNotEmpty() && len > 100L
            val validPart = name.endsWith(".part") && len > 0L
            if (validBook || validPart) {
                persistentNames.add(name)
                if (validBook) persistentCompleted++
                persistentBytes += len
            }
        }
        var tempPdfCount = 0
        var tempPdfBytes = 0L
        pdfCacheDir.listFiles()?.forEach { f ->
            if (!f.isFile) return@forEach
            val name = f.name
            val ext = BookFormatSupport.extractExtensionFromPathOrUrl(name)
            if (ext.isNotEmpty() && name !in persistentNames) {
                val len = f.length()
                if (len > 100L) {
                    tempPdfCount++
                    tempPdfBytes += len
                }
            }
        }
        var streamBookDirs = 0
        var streamBlockBytes = 0L
        pdfStreamBlocksDir.listFiles()?.forEach { child ->
            if (child.isDirectory) {
                streamBookDirs++
                streamBlockBytes += sumDirFileBytes(child)
            } else if (child.isFile) {
                streamBlockBytes += child.length()
            }
        }
        StorageBreakdown(
            savedBookCount = persistentCompleted,
            savedDownloadsBytes = persistentBytes,
            streamBookCount = streamBookDirs + tempPdfCount,
            streamCacheBytes = streamBlockBytes + tempPdfBytes,
        )
    }

    suspend fun getPdfCacheStats(): Pair<Int, Long> {
        val stats = getStorageBreakdown()
        return (stats.savedBookCount + stats.streamBookCount) to
            (stats.savedDownloadsBytes + stats.streamCacheBytes)
    }

    /**
     * Evicts oldest stream block directories and temporary imported PDFs on disk using an LRU
     * size + age policy while keeping files touched within the last 5 minutes safe.
     */
    suspend fun trimStreamAndTempCache(
        maxStreamBytes: Long,
        maxTempBytes: Long,
        maxAgeMs: Long = 21L * 24L * 60L * 60L * 1000L,
    ): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val activeGraceMs = 5L * 60L * 1000L
        var removed = 0

        data class CacheEntry(val file: File, val bytes: Long, val lastActivityMs: Long)

        // 1. Trim per-book stream block directories (LRU by most recent block activity)
        val streamEntries = pdfStreamBlocksDir.listFiles().orEmpty().mapNotNull { child ->
            if (child.isFile) {
                CacheEntry(child, child.length(), child.lastModified())
            } else if (child.isDirectory) {
                var size = 0L
                var newest = child.lastModified()
                child.listFiles().orEmpty().forEach { f ->
                    if (f.isFile) {
                        size += f.length()
                        val lm = f.lastModified()
                        if (lm > newest) newest = lm
                    }
                }
                CacheEntry(child, size, newest)
            } else {
                null
            }
        }.sortedBy { it.lastActivityMs }

        var streamTotal = streamEntries.sumOf { it.bytes }
        for (entry in streamEntries) {
            val age = now - entry.lastActivityMs
            if (age < activeGraceMs) continue
            val expired = maxAgeMs > 0L && age > maxAgeMs
            val overBudget = streamTotal > maxStreamBytes
            if (!expired && !overBudget) break
            val deleted = if (entry.file.isDirectory) entry.file.deleteRecursively() else entry.file.delete()
            if (deleted) {
                streamTotal = (streamTotal - entry.bytes).coerceAtLeast(0L)
                removed++
            }
        }

        // 2. Trim temporary / imported PDFs in cacheDir
        val tempEntries = pdfCacheDir.listFiles().orEmpty()
            .filter { it.isFile }
            .map { CacheEntry(it, it.length(), it.lastModified()) }
            .sortedBy { it.lastActivityMs }

        var tempTotal = tempEntries.sumOf { it.bytes }
        for (entry in tempEntries) {
            val age = now - entry.lastActivityMs
            if (age < activeGraceMs) continue
            val expired = maxAgeMs > 0L && age > maxAgeMs
            val overBudget = tempTotal > maxTempBytes
            if (!expired && !overBudget) break
            if (entry.file.delete()) {
                tempTotal = (tempTotal - entry.bytes).coerceAtLeast(0L)
                removed++
            }
        }

        removed
    }

    suspend fun clearStreamCacheOnly(): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        pdfCacheDir.listFiles()?.filter { it.isFile }?.forEach { if (it.delete()) deleted++ }
        pdfStreamBlocksDir.listFiles().orEmpty().forEach { dir ->
            val ok = if (dir.isDirectory) dir.deleteRecursively() else dir.delete()
            if (ok) deleted++
        }
        deleted
    }

    suspend fun clearOfflineDownloadsOnly(): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        persistentDownloadsDir.listFiles()?.forEach { if (it.isFile && it.delete()) deleted++ }
        File(stateDir, "downloads_manifest.json").delete()
        deleted
    }

    suspend fun clearPdfCache(): Int = withContext(Dispatchers.IO) {
        clearOfflineDownloadsOnly() + clearStreamCacheOnly()
    }

    suspend fun exportFileToUri(sourceFile: File, targetUri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(targetUri)?.use { output ->
            sourceFile.inputStream().use { input -> input.copyTo(output, IO_COPY_BUFFER_BYTES) }
        } ?: throw IllegalStateException("Could not write PDF to selected location")
    }

    suspend fun importLocalPdfUri(uri: Uri): Pair<File, String> = withContext(Dispatchers.IO) {
        var displayName = "Document.pdf"
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) displayName = c.getString(idx) ?: displayName
            }
        }
        val safeName = displayName
            .replace(SAFE_FILENAME_REGEX, "_")
            .replace(MULTI_DOT_REGEX, "_")
            .trim('.', '_')
            .ifBlank { "Document.pdf" }
        val outFile = confinedFile(pdfCacheDir, "local_${System.currentTimeMillis()}_$safeName")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output, IO_COPY_BUFFER_BYTES) }
        } ?: throw IllegalStateException("Could not read selected PDF")
        outFile to displayName
    }

    private suspend fun readBookListFile(name: String, userId: String? = null): List<Book> = withContext(Dispatchers.IO) {
        val file = scopedFile(userId, name)
        if (!file.exists()) return@withContext emptyList()
        runCatching {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Book(
                    id = id,
                    title = o.optString("title"),
                    author = o.optString("author"),
                    category = o.optString("category"),
                    description = o.optString("description").takeIf { it.isNotBlank() },
                    language = o.optString("language", "bn"),
                    pages = o.optInt("pages", 0).takeIf { it > 0 },
                    sizeBytes = o.optLong("sizeBytes", 0L),
                    fileUrl = o.optString("fileUrl"),
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    viewCount = o.optInt("viewCount", 0),
                    downloadCount = o.optInt("downloadCount", 0),
                    ratingAvg = o.optDouble("ratingAvg", 0.0),
                    localFilePath = o.optString("localFilePath").takeIf { it.isNotBlank() },
                    format = o.optString("format").takeIf { it.isNotBlank() },
                )
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun writeBookListFile(name: String, books: List<Book>, userId: String? = null) = withContext(Dispatchers.IO) {
        val arr = JSONArray()
        for (b in books) {
            arr.put(
                JSONObject().apply {
                    put("id", b.id)
                    put("title", b.title)
                    put("author", b.author)
                    put("category", b.category)
                    put("description", b.description ?: "")
                    put("language", b.language)
                    put("pages", b.pages ?: 0)
                    put("sizeBytes", b.sizeBytes)
                    put("fileUrl", b.fileUrl)
                    put("coverUrl", b.coverUrl ?: "")
                    put("viewCount", b.viewCount)
                    put("downloadCount", b.downloadCount)
                    put("ratingAvg", b.ratingAvg)
                    put("localFilePath", b.localFilePath ?: "")
                    put("format", b.format ?: "")
                }
            )
        }
        writeUtf8Atomically(scopedFile(userId, name), arr.toString())
    }

    // --- Fast Stale-While-Revalidate Home Catalog Snapshot (< 15ms cold startup) ---

    data class HomeCatalogSnapshot(
        val trending: List<Book>,
        val newest: List<Book>,
        val categories: List<Category>,
        val collections: List<BookCollection>,
        val requests: List<BookRequest>,
    )

    suspend fun saveHomeSnapshot(snapshot: HomeCatalogSnapshot) = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject().apply {
                put("trending", encodeBooksArray(snapshot.trending))
                put("newest", encodeBooksArray(snapshot.newest))
                put(
                    "categories",
                    JSONArray().apply {
                        snapshot.categories.forEach { c ->
                            put(
                                JSONObject().apply {
                                    put("id", c.id)
                                    put("name", c.name)
                                    put("slug", c.slug)
                                    put("description", c.description ?: "")
                                    put("sortOrder", c.sortOrder)
                                }
                            )
                        }
                    }
                )
                put(
                    "collections",
                    JSONArray().apply {
                        snapshot.collections.forEach { col ->
                            put(
                                JSONObject().apply {
                                    put("id", col.id)
                                    put("name", col.name)
                                    put("description", col.description ?: "")
                                    put("kind", col.kind)
                                    put("authorFocus", col.authorFocus ?: "")
                                    put("accentTone", col.accentTone)
                                    put("coverUrl", col.coverUrl ?: "")
                                    put("bookIds", JSONArray(col.bookIds))
                                    put("previewCovers", JSONArray(col.previewCovers.filterNotNull()))
                                    put("bookCount", col.bookCount)
                                }
                            )
                        }
                    }
                )
                put(
                    "requests",
                    JSONArray().apply {
                        snapshot.requests.forEach { r ->
                            put(
                                JSONObject().apply {
                                    put("id", r.id)
                                    put("title", r.title)
                                    put("author", r.author)
                                    put("note", r.note ?: "")
                                    put("status", r.status)
                                    put("fulfilledBookId", r.fulfilledBookId ?: "")
                                    put("voteCount", r.voteCount)
                                    put("createdAt", r.createdAt)
                                }
                            )
                        }
                    }
                )
            }
            writeUtf8Atomically(File(stateDir, "home_snapshot.json"), root.toString())
        }
    }

    suspend fun loadHomeSnapshot(): HomeCatalogSnapshot? = withContext(Dispatchers.IO) {
        val file = File(stateDir, "home_snapshot.json")
        if (!file.exists()) return@withContext null
        runCatching {
            val root = JSONObject(file.readText())
            val trending = decodeBooksArray(root.optJSONArray("trending"))
            val newest = decodeBooksArray(root.optJSONArray("newest"))
            if (trending.isEmpty() && newest.isEmpty()) return@runCatching null

            val catsArr = root.optJSONArray("categories") ?: JSONArray()
            val cats = (0 until catsArr.length()).map { i ->
                val o = catsArr.getJSONObject(i)
                Category(
                    id = o.optInt("id"),
                    name = o.optString("name"),
                    slug = o.optString("slug"),
                    description = o.optString("description").takeIf { it.isNotBlank() },
                    sortOrder = o.optInt("sortOrder", 0),
                )
            }

            val colsArr = root.optJSONArray("collections") ?: JSONArray()
            val cols = (0 until colsArr.length()).map { i ->
                val o = colsArr.getJSONObject(i)
                val idsArr = o.optJSONArray("bookIds") ?: JSONArray()
                val covArr = o.optJSONArray("previewCovers") ?: JSONArray()
                BookCollection(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    description = o.optString("description").takeIf { it.isNotBlank() },
                    kind = o.optString("kind", "somogro"),
                    authorFocus = o.optString("authorFocus").takeIf { it.isNotBlank() },
                    accentTone = o.optString("accentTone", "evergreen"),
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    isPublic = true,
                    bookIds = (0 until idsArr.length()).map { idsArr.getString(it) },
                    previewCovers = (0 until covArr.length()).map { covArr.getString(it) },
                    bookCount = o.optInt("bookCount", idsArr.length()),
                )
            }

            val reqArr = root.optJSONArray("requests") ?: JSONArray()
            val reqs = (0 until reqArr.length()).map { i ->
                val o = reqArr.getJSONObject(i)
                BookRequest(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    author = o.optString("author"),
                    note = o.optString("note").takeIf { it.isNotBlank() },
                    status = o.optString("status", "open"),
                    fulfilledBookId = o.optString("fulfilledBookId").takeIf { it.isNotBlank() },
                    voteCount = o.optInt("voteCount", 0),
                    createdAt = o.optString("createdAt"),
                )
            }
            HomeCatalogSnapshot(trending, newest, cats, cols, reqs)
        }.getOrNull()
    }

    private fun encodeSingleBook(b: Book): JSONObject = JSONObject().apply {
        put("id", b.id)
        put("title", b.title)
        put("author", b.author)
        put("category", b.category)
        put("description", b.description ?: "")
        put("language", b.language)
        put("pages", b.pages ?: 0)
        put("sizeBytes", b.sizeBytes)
        put("fileUrl", b.fileUrl)
        put("coverUrl", b.coverUrl ?: "")
        put("isFeatured", b.isFeatured)
        put("viewCount", b.viewCount)
        put("downloadCount", b.downloadCount)
        put("likeCount", b.likeCount)
        put("ratingCount", b.ratingCount)
        put("ratingAvg", b.ratingAvg)
        put("publishedYear", b.publishedYear ?: 0)
        put("editionLabel", b.editionLabel ?: "")
        put("authorAvatarUrl", b.authorAvatarUrl ?: "")
        put("createdAt", b.createdAt)
        put("format", b.format ?: "")
    }

    private fun decodeSingleBook(o: JSONObject): Book = Book(
        id = o.optString("id"),
        title = o.optString("title"),
        author = o.optString("author"),
        category = o.optString("category"),
        description = o.optString("description").takeIf { it.isNotBlank() },
        language = o.optString("language", "bn"),
        pages = o.optInt("pages", 0).takeIf { it > 0 },
        sizeBytes = o.optLong("sizeBytes", 0L),
        fileUrl = o.optString("fileUrl"),
        coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
        isFeatured = o.optBoolean("isFeatured", false),
        viewCount = o.optInt("viewCount", 0),
        downloadCount = o.optInt("downloadCount", 0),
        likeCount = o.optInt("likeCount", 0),
        ratingCount = o.optInt("ratingCount", 0),
        ratingAvg = o.optDouble("ratingAvg", 0.0),
        publishedYear = o.optInt("publishedYear", 0).takeIf { it > 0 },
        editionLabel = o.optString("editionLabel").takeIf { it.isNotBlank() },
        authorAvatarUrl = o.optString("authorAvatarUrl").takeIf { it.isNotBlank() },
        createdAt = o.optString("createdAt"),
        format = o.optString("format").takeIf { it.isNotBlank() },
    )

    private fun encodeBooksArray(books: List<Book>): JSONArray = JSONArray().apply {
        for (b in books) {
            put(encodeSingleBook(b))
        }
    }

    private fun decodeBooksArray(arr: JSONArray?): List<Book> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val obj = arr.optJSONObject(i) ?: return@mapNotNull null
            val book = decodeSingleBook(obj)
            if (book.id.isBlank()) null else book
        }
    }
}
