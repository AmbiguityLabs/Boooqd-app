package com.example.openshelf.ui.viewmodel

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.data.InstallProgressState
import com.example.openshelf.model.AdminStats
import com.example.openshelf.model.Announcement
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppNotification
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.BooklistSearchCandidate
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.Category
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageNote
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.TopUserSummary
import com.example.openshelf.model.UserProfile
import com.example.openshelf.model.UserQuota
import com.example.openshelf.model.UserSession
import java.io.File

enum class OpenShelfTab { HOME, BROWSE, UPLOAD, LIBRARY, HUB, PROFILE, SETTINGS, ADMIN }

enum class ExternalFileActionPref { ASK, VIEW, UPLOAD }

@Immutable
data class AppUpdateInfo(
    val versionCode: Int = 0,
    val versionName: String = "",
    val apkDownloadUrl: String = "",
    val releaseNotes: String? = null,
    val publishedAt: String? = null,
    val assetSizeBytes: Long = 0L,
    val releasePageUrl: String? = null,
    val isUpdateAvailable: Boolean = false,
) {
    val latestVersionName: String
        get() = versionName
}

@Immutable
data class ShelfPrefs(
    val themeSetting: AppThemeSetting = AppThemeSetting.LIGHT,
    val palette: BrandPalette = BrandPalette.EVERGREEN,
    val colorTone: ColorTone = ColorTone.NEUTRAL,
    val langSetting: AppLangSetting = AppLangSetting.EN,
    val lang: AppLang = AppLang.EN,
    val bengaliDigits: Boolean = true,
    val uploadCloudAnimationEnabled: Boolean = true,
    val feedPrefs: FeedPreferences = FeedPreferences(),
    val readerTheme: ReaderTheme = ReaderTheme.PAPER,
    val readerViewMode: PdfViewMode = PdfViewMode.CONTINUOUS,
    val readerFitMode: PdfFitMode = PdfFitMode.FIT_WIDTH,
    val readerInvertMode: PdfInvertMode = PdfInvertMode.OFF,
    val readerWarmth: Float = 0f,
    val readerDoubleTapZoom: Float = 2.0f,
    val readerTapZones: Boolean = true,
    val readerKeepScreenOn: Boolean = false,
    val notebookPrefs: NotebookWorkspacePrefs = NotebookWorkspacePrefs(),
    val openWithFilePref: ExternalFileActionPref = ExternalFileActionPref.ASK,
    val shareToFilePref: ExternalFileActionPref = ExternalFileActionPref.ASK,
    val session: UserSession? = null,
)

@Stable
data class ActiveReaderSession(
    val book: Book,
    val localPdfFile: File? = null,
    val streamTicket: PdfTicket? = null,
    val directStreamUrl: String? = null,
    val initialPage: Int = 0,
    val resolvedFormat: String = "pdf",
) {
    val sessionKey: String
        get() = "${book.id}:$resolvedFormat"
    val isStreaming: Boolean
        get() = localPdfFile == null
    val engineKind: ReaderEngineKind
        get() = BookFormatSupport.classifyReaderEngine(resolvedFormat)
}

@Stable
sealed class PendingUploadSource(val token: Long = 0L) {
    data class SharedUri(val uri: Uri, val displayName: String? = null) : PendingUploadSource()
    data class LocalFile(val file: File, val displayName: String) : PendingUploadSource()
}

@Stable
data class OpenShelfUiState(
    val prefs: ShelfPrefs = ShelfPrefs(),
    val activeTab: OpenShelfTab = OpenShelfTab.HOME,
    val activeHubSection: Int = 3,
    val isLoadingHome: Boolean = false,
    val isRefreshingHome: Boolean = false,
    val homeError: String? = null,
    val trendingBooks: List<Book> = emptyList(),
    val newestBooks: List<Book> = emptyList(),
    val homeFeedBooks: List<Book> = emptyList(),
    val homeFeedOffset: Int = 0,
    val isLoadingHomeFeed: Boolean = false,
    val hasMoreHomeFeed: Boolean = false,
    val homeFeedError: String? = null,
    val allCachedBooks: List<Book> = emptyList(),
    val categories: List<Category> = emptyList(),
    val availableTags: List<BookTag> = emptyList(),
    val publicCollections: List<BookCollection> = emptyList(),
    val localCollections: List<BookCollection> = emptyList(),
    val savedPublicCollections: List<BookCollection> = emptyList(),
    val authors: List<AuthorSummary> = emptyList(),
    val authorDirectory: List<AuthorSummary> = emptyList(),
    val createdAuthors: List<CreatedAuthorEntry> = emptyList(),
    val remoteAuthors: List<CreatedAuthorEntry> = emptyList(),
    val userCreatedAuthorGroups: List<CreatedAuthorWithBooks> = emptyList(),
    val followedAuthors: Set<String> = emptySet(),
    val notifiedAuthors: Set<String> = emptySet(),
    val topUsers: List<TopUserSummary> = emptyList(),
    val bookRequests: List<BookRequest> = emptyList(),
    val votedRequestIds: Set<String> = emptySet(),
    val browseQuery: String = "",
    val browseCategory: String? = null,
    val browseLanguage: String? = null,
    val browseAuthor: String? = null,
    val browseSort: BookSort = BookSort.POPULAR,
    val browseResults: List<Book> = emptyList(),
    val isLoadingBrowse: Boolean = false,
    val isRefreshingBrowse: Boolean = false,
    val hasMoreBrowse: Boolean = false,
    val preferBrowseCatalogToken: Int = 0,
    val showSpotlightSearch: Boolean = false,
    val spotlightQuery: String = "",
    val spotlightResults: List<Book> = emptyList(),
    val isSpotlightSearching: Boolean = false,
    val selectedBook: Book? = null,
    val relatedBooks: List<Book> = emptyList(),
    val bookReviews: List<BookReview> = emptyList(),
    val selectedBookEditions: List<Book> = emptyList(),
    val selectedBookPublicCollections: List<BookCollection> = emptyList(),
    val isLoadingDetail: Boolean = false,
    val bookmarks: List<Book> = emptyList(),
    val bookmarkedIds: Set<String> = emptySet(),
    val likedBookIds: Set<String> = emptySet(),
    val readingProgress: List<ReadingProgress> = emptyList(),
    val history: List<Book> = emptyList(),
    val pageNotes: List<PageNote> = emptyList(),
    val activeReader: ActiveReaderSession? = null,
    val activeBookAnnotations: BookReaderAnnotations? = null,
    val canUndoMark: Boolean = false,
    val canRedoMark: Boolean = false,
    val isPreparingPdf: Boolean = false,
    val preparingBook: Book? = null,
    val isPreparingForDownload: Boolean = false,
    val pdfDownloadProgress: Float = 0f,
    val isSavingReaderOffline: Boolean = false,
    val readerOfflineSaveProgress: Float = 0f,
    val selectedCollection: BookCollection? = null,
    val selectedCollectionBooks: List<Book> = emptyList(),
    val isLoadingCollectionBooks: Boolean = false,
    val isOffline: Boolean = false,
    val cachedPdfIds: Set<String> = emptySet(),
    val cachedPdfSizes: Map<String, Long> = emptyMap(),
    val cachedPdfCount: Int = 0,
    val cachedPdfBytes: Long = 0L,
    val offlineReadyCount: Int = 0,
    val streamCacheBookCount: Int = 0,
    val streamCacheBytes: Long = 0L,
    val downloadRecords: Map<String, BookDownloadRecord> = emptyMap(),
    val requestedLibraryFeed: LibraryFeedId? = null,
    val pendingExportBook: Book? = null,
    val showAuthDialog: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val snackbarMessage: String? = null,
    val snackbarIsError: Boolean = false,
    val snackbarToken: Long = 0L,
    val userProfile: UserProfile? = null,
    val userQuota: UserQuota? = null,
    val myUploads: List<Book> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val activeAnnouncement: Announcement? = null,
    val announcementDismissed: Boolean = false,
    val showMoodModal: Boolean = false,
    val showThemeDialog: Boolean = false,
    val showNotificationsDialog: Boolean = false,
    val activeLegalDoc: LegalDocKind? = null,
    val publicProfile: UserProfile? = null,
    val publicProfileBooks: List<Book> = emptyList(),
    val publicProfileCollections: List<BookCollection> = emptyList(),
    val publicProfileFollowerCount: Int = 0,
    val publicProfileIFollow: Boolean = false,
    val isLoadingPublicProfile: Boolean = false,
    val activeAuthorMiniApp: String? = null,
    val activeAuthorMiniAppBooks: List<Book> = emptyList(),
    val activeAuthorMiniAppCollections: List<BookCollection> = emptyList(),
    val activeAuthorMiniAppTab: Int = 0,
    val isLoadingAuthorMiniApp: Boolean = false,
    val showcasePrefsMap: Map<String, AuthorShowcasePrefs> = emptyMap(),
    val isRefreshingHub: Boolean = false,
    val booklistSearchQuery: String = "",
    val booklistSearchResults: List<BooklistSearchCandidate> = emptyList(),
    val isBooklistSearching: Boolean = false,
    val isUploadingBook: Boolean = false,
    val uploadError: String? = null,
    val existingDuplicateBook: Book? = null,
    val isCheckingDuplicatePdf: Boolean = false,
    val activeUploadTitle: String? = null,
    val activeUploadAuthor: String? = null,
    val activeUploadBytes: Long = 0L,
    val activeUploadPages: Int = 0,
    val uploadSuccessToken: Int = 0,
    val pendingUploadSource: PendingUploadSource? = null,
    val pendingEditionParentBook: Book? = null,
    val adminPendingBooks: List<Book> = emptyList(),
    val adminReports: List<BookReport> = emptyList(),
    val adminStats: AdminStats = AdminStats(),
    val adminCatalogBooks: List<Book> = emptyList(),
    val adminCatalogQuery: String = "",
    val adminRequests: List<BookRequest> = emptyList(),
    val adminCategories: List<Category> = emptyList(),
    val adminUsers: List<UserProfile> = emptyList(),
    val adminUsersQuery: String = "",
    val isLoadingAdmin: Boolean = false,
    val isRefreshingAdmin: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val appUpdateInfo: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateDownloadedBytes: Long = 0L,
    val updateTotalBytes: Long = 0L,
    val downloadedUpdateApkPath: String? = null,
    val updateDownloadError: String? = null,
    val needsInstallPermission: Boolean = false,
    val hasInstallPermission: Boolean = false,
    val updateInstallState: InstallProgressState = InstallProgressState(),
) {
    val useBnDigits: Boolean
        get() = prefs.lang == AppLang.BN && prefs.bengaliDigits
}
