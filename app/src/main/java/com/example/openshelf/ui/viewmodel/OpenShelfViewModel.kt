package com.example.openshelf.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import androidx.compose.runtime.Stable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.PdfIntentBus
import com.example.PdfLaunchAction
import com.example.WebLinkIntentBus
import com.example.openshelf.auth.GoogleSignInCancelledException
import com.example.openshelf.auth.NativeGoogleAuthManager
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.core.NotebookGeometry
import com.example.openshelf.core.PdfGateRangeStreamSource
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.data.AppUpdateInfo
import com.example.openshelf.data.AuthRefreshResult
import com.example.openshelf.data.BatteryAwarePolicy
import com.example.openshelf.data.BookUploadWorker
import com.example.openshelf.data.BoooqdApkInstaller
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.ExternalFileActionPref
import com.example.openshelf.data.HumanMessages
import com.example.openshelf.data.InstallProgressState
import com.example.openshelf.data.InstallStage
import com.example.openshelf.data.LocalShelfStore
import com.example.openshelf.data.OpenShelfApiClient
import com.example.openshelf.data.OpenShelfApiException
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.data.ShelfPrefs
import com.example.openshelf.model.AdminStats
import com.example.openshelf.model.Announcement
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppNotification
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.resolveAppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.BookReview
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BooklistCandidateSource
import com.example.openshelf.model.BooklistSearchCandidate
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.Category
import com.example.openshelf.model.CloudPageMark
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HfAccountsSummary
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LegalDocKind
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.MoodPreset
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkKind
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PageMarkRect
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
import com.example.openshelf.model.WorkerAppConfig
import com.example.openshelf.model.WorkerHealthStatus
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.Closeable
import java.io.File
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

enum class OpenShelfTab { HOME, BROWSE, UPLOAD, LIBRARY, HUB, PROFILE, SETTINGS, ADMIN }

@Stable
data class OpenedPdfDescriptor(
    val pfd: ParcelFileDescriptor,
    val streamCloser: Closeable? = null,
)

@Stable
data class ActiveReaderSession(
    val book: Book,
    val localPdfFile: File? = null,
    val streamTicket: PdfTicket? = null,
    val directStreamUrl: String? = null,
    val initialPage: Int = 0,
    val resolvedFormat: String = BookFormatSupport.resolveBookFormat(
        ticket = streamTicket,
        book = book,
        file = localPdfFile,
    ),
) {
    val sessionKey: String
        get() = "${book.id}:$resolvedFormat:${localPdfFile?.absolutePath ?: streamTicket?.url ?: directStreamUrl ?: ""}"
    val isStreaming: Boolean
        get() = localPdfFile == null
    val engineKind: ReaderEngineKind
        get() = BookFormatSupport.classifyReaderEngine(resolvedFormat)
}

@Stable
sealed class PendingUploadSource(val token: Long = System.nanoTime()) {
    data class SharedUri(val uri: Uri, val displayName: String? = null) : PendingUploadSource()
    data class LocalFile(val file: File, val displayName: String) : PendingUploadSource()
}

@Stable
data class OpenShelfUiState(
    val prefs: ShelfPrefs = ShelfPrefs(),
    val activeTab: OpenShelfTab = OpenShelfTab.HOME,
    val activeHubSection: Int = 3, // 0 = Demand, 1 = Collections, 2 = Authors, 3 = Explore All
    val isLoadingHome: Boolean = true,
    val homeError: String? = null,
    val trendingBooks: List<Book> = emptyList(),
    val newestBooks: List<Book> = emptyList(),
    val homeFeedBooks: List<Book> = emptyList(),
    val homeFeedOffset: Int = 0,
    val isLoadingHomeFeed: Boolean = false,
    val hasMoreHomeFeed: Boolean = true,
    val homeFeedError: String? = null,
    val allCachedBooks: List<Book> = emptyList(),
    val categories: List<Category> = emptyList(),
    val availableTags: List<BookTag> = emptyList(),
    val publicCollections: List<BookCollection> = emptyList(),
    val localCollections: List<BookCollection> = emptyList(),
    val savedPublicCollections: List<BookCollection> = emptyList(),
    val authors: List<AuthorSummary> = emptyList(),
    val createdAuthors: List<CreatedAuthorEntry> = emptyList(),
    val remoteAuthors: List<CreatedAuthorEntry> = emptyList(),
    val followedAuthors: Set<String> = emptySet(),
    val notifiedAuthors: Set<String> = emptySet(),
    val topUsers: List<TopUserSummary> = emptyList(),
    val bookRequests: List<BookRequest> = emptyList(),
    val votedRequestIds: Set<String> = emptySet(),
    // Browse filters & results
    val browseQuery: String = "",
    val browseCategory: String? = null,
    val browseLanguage: String? = null,
    val browseAuthor: String? = null,
    val browseSort: BookSort = BookSort.POPULAR,
    val browseResults: List<Book> = emptyList(),
    val isLoadingBrowse: Boolean = false,
    val hasMoreBrowse: Boolean = true,
    val preferBrowseCatalogToken: Int = 0,
    // Spotlight instant search & dedicated Requests screen
    val showSpotlightSearch: Boolean = false,
    val spotlightQuery: String = "",
    val spotlightResults: List<Book> = emptyList(),
    val isSpotlightSearching: Boolean = false,
    val showRequestsScreen: Boolean = false,
    val isSubmittingRequest: Boolean = false,
    // Detail screen
    val selectedBook: Book? = null,
    val relatedBooks: List<Book> = emptyList(),
    val bookReviews: List<BookReview> = emptyList(),
    val selectedBookEditions: List<Book> = emptyList(),
    val selectedBookPublicCollections: List<BookCollection> = emptyList(),
    val isLoadingDetail: Boolean = false,
    // Personal shelf
    val bookmarks: List<Book> = emptyList(),
    val likedBookIds: Set<String> = emptySet(),
    val readingProgress: List<ReadingProgress> = emptyList(),
    val history: List<Book> = emptyList(),
    val pageNotes: List<PageNote> = emptyList(),
    // Reader & PDF download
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
    // Collection detail modal
    val selectedCollection: BookCollection? = null,
    val selectedCollectionBooks: List<Book> = emptyList(),
    val isLoadingCollectionBooks: Boolean = false,
    // Offline PDF cache, connectivity & resumable downloads
    val isOffline: Boolean = false,
    val cachedPdfIds: Set<String> = emptySet(),
    val cachedPdfSizes: Map<String, Long> = emptyMap(),
    val cachedPdfCount: Int = 0,
    val cachedPdfBytes: Long = 0L,
    val streamCacheBookCount: Int = 0,
    val streamCacheBytes: Long = 0L,
    val downloadRecords: Map<String, BookDownloadRecord> = emptyMap(),
    val requestedLibraryFeed: LibraryFeedId? = null,
    val pendingExportBook: Book? = null,
    // Auth modal & feedback
    val showAuthDialog: Boolean = false,
    val authLoading: Boolean = false,
    val authError: String? = null,
    val snackbarMessage: String? = null,
    // Account, quotas, uploads, notifications, announcements, modals & admin
    val userProfile: UserProfile? = null,
    val userQuota: UserQuota? = null,
    val myUploads: List<Book> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val activeAnnouncement: Announcement? = null,
    val announcementDismissed: Boolean = false,
    val showMoodModal: Boolean = false,
    val showNotificationsDialog: Boolean = false,
    val activeLegalDoc: LegalDocKind? = null,
    val publicProfile: UserProfile? = null,
    val publicProfileBooks: List<Book> = emptyList(),
    val publicProfileCollections: List<BookCollection> = emptyList(),
    val publicProfileFollowerCount: Int = 0,
    val publicProfileIFollow: Boolean = false,
    val isLoadingPublicProfile: Boolean = false,
    val isUploadingBook: Boolean = false,
    val uploadProgress: Float = 0f,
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
    val pendingFulfillRequest: BookRequest? = null,
    val adminStats: AdminStats? = null,
    val adminPendingBooks: List<Book> = emptyList(),
    val adminCatalogBooks: List<Book> = emptyList(),
    val adminCatalogQuery: String = "",
    val adminReports: List<BookReport> = emptyList(),
    val adminRequests: List<BookRequest> = emptyList(),
    val adminCategories: List<Category> = emptyList(),
    val adminUsers: List<UserProfile> = emptyList(),
    val adminUsersQuery: String = "",
    val isLoadingAdmin: Boolean = false,
    val isRefreshingHome: Boolean = false,
    val isRefreshingBrowse: Boolean = false,
    val isRefreshingHub: Boolean = false,
    val isRefreshingAdmin: Boolean = false,
    val workerAppConfig: WorkerAppConfig? = null,
    val isUpdatingBookCover: Boolean = false,
    val adminHfAccounts: HfAccountsSummary? = null,
    val isLoadingHfAccounts: Boolean = false,
    val isSavingHfAccount: Boolean = false,
    val workerHealth: WorkerHealthStatus? = null,
    val isCheckingHealth: Boolean = false,
    // Booklist Search Studio
    val booklistSearchQuery: String = "",
    val booklistSearchResults: List<BooklistSearchCandidate> = emptyList(),
    val isBooklistSearching: Boolean = false,
    // Customizable Author Profile Mini-App
    val activeAuthorMiniApp: String? = null,
    val activeAuthorMiniAppBooks: List<Book> = emptyList(),
    val activeAuthorMiniAppCollections: List<BookCollection> = emptyList(),
    val activeAuthorMiniAppTab: Int = 0,
    val isLoadingAuthorMiniApp: Boolean = false,
    val showcasePrefsMap: Map<String, AuthorShowcasePrefs> = emptyMap(),
    // In-place release update checker & in-app APK downloader
    val appUpdateInfo: AppUpdateInfo? = null,
    val isCheckingUpdate: Boolean = false,
    val showUpdateDialog: Boolean = false,
    val isDownloadingUpdate: Boolean = false,
    val updateDownloadProgress: Float = 0f,
    val updateDownloadedBytes: Long = 0L,
    val updateTotalBytes: Long = 0L,
    val downloadedUpdateApkPath: String? = null,
    val updateDownloadError: String? = null,
    val needsInstallPermission: Boolean = false,
    val hasInstallPermission: Boolean = true,
    val updateInstallState: InstallProgressState = InstallProgressState(),
) {
    val bookmarkedIds: Set<String> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (bookmarks.isEmpty()) emptySet() else bookmarks.mapTo(HashSet(bookmarks.size)) { it.id }
    }
    val useBnDigits: Boolean get() = prefs.lang == AppLang.BN && prefs.bengaliDigits
    val offlineReadyCount: Int by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (downloadRecords.isEmpty()) {
            cachedPdfIds.size
        } else {
            val combined = HashSet<String>(cachedPdfIds.size + downloadRecords.size)
            combined.addAll(cachedPdfIds)
            for (record in downloadRecords.values) {
                if (record.status == DownloadStatus.COMPLETED) {
                    combined.add(record.book.id)
                }
            }
            combined.size
        }
    }

    val authorDirectory: List<AuthorSummary> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        val byKey = LinkedHashMap<String, AuthorSummary>(authors.size + remoteAuthors.size + createdAuthors.size + 4)
        for (a in authors) {
            val clean = a.name.trim()
            if (clean.isNotEmpty() && !clean.equals("Unknown", ignoreCase = true)) {
                byKey[clean.lowercase(Locale.US)] = a
            }
        }
        fun mergeEntry(nameRaw: String, avatarRaw: String?, extraBooks: Int) {
            val clean = nameRaw.trim()
            if (clean.isEmpty() || clean.equals("Unknown", ignoreCase = true)) return
            val key = clean.lowercase(Locale.US)
            val avatar = OpenShelfConfig.normalizeWorkerCoverUrl(avatarRaw)
            val existing = byKey[key]
            if (existing == null) {
                byKey[key] = AuthorSummary(
                    name = clean,
                    avatarUrl = avatar,
                    bookCount = extraBooks.coerceAtLeast(0),
                    totalDownloads = 0,
                    totalViews = 0,
                    avgRating = 0.0,
                    categories = emptyList(),
                    previewCovers = if (avatar != null) listOf(avatar) else emptyList(),
                )
            } else if (existing.avatarUrl.isNullOrBlank() && !avatar.isNullOrBlank()) {
                byKey[key] = existing.copy(avatarUrl = avatar)
            }
        }
        for (a in remoteAuthors) mergeEntry(a.name, a.avatarUrl, a.bookCount)
        for (a in createdAuthors) mergeEntry(a.name, a.avatarUrl, a.bookCount)
        for (b in myUploads) mergeEntry(b.author, b.authorAvatarUrl, 1)
        byKey.values.toList()
    }

    val userCreatedAuthorGroups: List<CreatedAuthorWithBooks> by lazy(LazyThreadSafetyMode.PUBLICATION) {
        if (prefs.session == null) return@lazy emptyList()
        val seenBookIds = HashSet<String>(myUploads.size + allCachedBooks.size + 32)
        val booksByAuthorKey = LinkedHashMap<String, MutableList<Book>>()
        fun addBookSource(list: List<Book>) {
            for (book in list) {
                if (seenBookIds.add(book.id)) {
                    val cleanAuthor = book.author.trim()
                    if (cleanAuthor.isNotEmpty() && !cleanAuthor.equals("Unknown", ignoreCase = true)) {
                        val key = cleanAuthor.lowercase(Locale.US)
                        booksByAuthorKey.getOrPut(key) { ArrayList(2) }.add(book)
                    }
                }
            }
        }
        addBookSource(myUploads)
        addBookSource(allCachedBooks)
        addBookSource(newestBooks)
        addBookSource(trendingBooks)
        addBookSource(bookmarks)
        addBookSource(browseResults)

        val dirByKey = HashMap<String, AuthorSummary>(authorDirectory.size * 2)
        for (a in authorDirectory) {
            dirByKey[a.name.trim().lowercase(Locale.US)] = a
        }

        val groupOrder = LinkedHashMap<String, String>() // lower -> display name
        val avatarByKey = LinkedHashMap<String, String?>()
        val explicitlyCreatedKeys = HashSet<String>(createdAuthors.size * 2)

        for (entry in createdAuthors) {
            val clean = entry.name.trim()
            if (clean.isNotEmpty() && !clean.equals("Unknown", ignoreCase = true)) {
                val key = clean.lowercase(Locale.US)
                explicitlyCreatedKeys.add(key)
                groupOrder.putIfAbsent(key, clean)
                if (!entry.avatarUrl.isNullOrBlank()) {
                    avatarByKey[key] = entry.avatarUrl
                }
            }
        }
        for (book in myUploads) {
            val clean = book.author.trim()
            if (clean.isNotEmpty() && !clean.equals("Unknown", ignoreCase = true)) {
                val key = clean.lowercase(Locale.US)
                groupOrder.putIfAbsent(key, clean)
                if (avatarByKey[key].isNullOrBlank() && !book.authorAvatarUrl.isNullOrBlank()) {
                    avatarByKey[key] = book.authorAvatarUrl
                }
            }
        }

        val out = ArrayList<CreatedAuthorWithBooks>(groupOrder.size)
        for ((key, displayName) in groupOrder) {
            val books = booksByAuthorKey[key].orEmpty()
            if (books.isEmpty() && key !in explicitlyCreatedKeys) continue
            val avatar = avatarByKey[key]
                ?: dirByKey[key]?.avatarUrl
                ?: books.firstNotNullOfOrNull { it.authorAvatarUrl ?: it.coverUrl }
            out.add(
                CreatedAuthorWithBooks(
                    name = displayName,
                    avatarUrl = avatar,
                    books = books,
                ),
            )
        }
        out
    }
}

class OpenShelfViewModel(application: Application) : AndroidViewModel(application) {

    private val api = OpenShelfApiClient(application.cacheDir)
    private val store = LocalShelfStore(application)

    private val _uiState = MutableStateFlow(OpenShelfUiState())
    val uiState: StateFlow<OpenShelfUiState> = _uiState.asStateFlow()

    // Dedicated high-frequency progress slices so streaming byte/upload ticks never force
    // root OpenShelfApp or sibling tabs to recompose.
    private val _pdfPrepareProgressFlow = MutableStateFlow(0f)
    val pdfPrepareProgressFlow: StateFlow<Float> = _pdfPrepareProgressFlow.asStateFlow()

    private val _readerOfflineSaveProgressFlow = MutableStateFlow(0f)
    val readerOfflineSaveProgressFlow: StateFlow<Float> = _readerOfflineSaveProgressFlow.asStateFlow()

    private val _uploadProgressFlow = MutableStateFlow(0f)
    val uploadProgressFlow: StateFlow<Float> = _uploadProgressFlow.asStateFlow()

    private var spotlightJob: Job? = null
    private var booklistSearchJob: Job? = null
    private var browseJob: Job? = null
    private var homeFeedJob: Job? = null
    private var refreshHomeJob: Job? = null
    private var lastHomeRefreshAtMs: Long = 0L
    private var updateDownloadJob: Job? = null
    private var lastLoadedAccountUserId: String? = null
    private var hasInitializedUserScope: Boolean = false
    private var hasSyncedDefaultBrowsePrefs: Boolean = false
    private var hasUserChangedBrowseSort: Boolean = false
    private var lastScopedStorageId: String? = null
    private var saveMarksJob: Job? = null
    private var readingEventJob: Job? = null
    private var pendingReadingEvent: Pair<String, Int>? = null
    private var lastReportedReadingEvent: Pair<String, Int>? = null
    private val sessionRefreshMutex = Mutex()
    private val systemLanguageFlow = MutableStateFlow(Locale.getDefault().language)
    private val markUndoStack = ArrayDeque<List<PageMark>>()
    private val markRedoStack = ArrayDeque<List<PageMark>>()
    private var activeUploadWorkId: UUID? = null
    private var handledUploadWorkId: UUID? = null
    private var pendingUploadSuccessCallback: (() -> Unit)? = null
    private var duplicateCheckJob: Job? = null
    private var lastCheckedUploadSha256: String? = null
    @Volatile
    private var hasTrimmedStreamCacheOnce: Boolean = false
    private val userScopeEpoch = AtomicLong(0L)
    private val syncingLocalCollectionIds = ConcurrentHashMap.newKeySet<String>()

    private fun currentUserId(): String? = _uiState.value.prefs.session?.userId?.takeIf { it.isNotBlank() }

    private fun logCloudSyncFailure(sourceTag: String, error: Throwable) {
        if (error is CancellationException) return
        runCatching {
            CrashLogStore.recordNonFatalError(
                context = getApplication(),
                sourceTag = sourceTag,
                throwable = error,
                markUnread = false,
            )
        }
    }

    private suspend fun persistCollectionsToDisk(cols: List<BookCollection>, userId: String?) {
        withContext(NonCancellable) {
            store.saveLocalCollections(cols, userId)
        }
    }

    private data class CachedPdfTicket(
        val ticket: PdfTicket,
        val cachedAtEpochSec: Long,
    )

    private data class CachedAuthorMiniApp(
        val books: List<Book>,
        val cachedAtMs: Long,
    )

    private val cachedPdfTickets = ConcurrentHashMap<String, CachedPdfTicket>()
    private val authorMiniAppCache = ConcurrentHashMap<String, CachedAuthorMiniApp>()
    private val activeDownloadJobs = ConcurrentHashMap<String, Job>()
    private val newlyUploadedBookTimes = ConcurrentHashMap<String, Long>()
    private val markCloudIdMap = ConcurrentHashMap<String, String>()
    private var connectivityManager: ConnectivityManager? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    private fun mergeCatalogBooks(
        existing: List<Book>,
        incoming: List<Book>,
        prioritizeIncoming: Boolean = false,
        cap: Int = MAX_CACHED_CATALOG_BOOKS,
    ): List<Book> {
        if (incoming.isEmpty()) return if (existing.size <= cap) existing else existing.take(cap)
        if (existing.isEmpty()) return incoming.distinctBy { it.id }.take(cap)
        val map = LinkedHashMap<String, Book>(minOf(cap, existing.size + incoming.size))
        if (prioritizeIncoming) {
            for (b in incoming) {
                map.putIfAbsent(b.id, b)
                if (map.size >= cap) break
            }
            if (map.size < cap) {
                for (b in existing) {
                    map.putIfAbsent(b.id, b)
                    if (map.size >= cap) break
                }
            }
        } else {
            for (b in existing) {
                map.putIfAbsent(b.id, b)
                if (map.size >= cap) break
            }
            if (map.size < cap) {
                for (b in incoming) {
                    map.putIfAbsent(b.id, b)
                    if (map.size >= cap) break
                }
            }
        }
        return map.values.toList()
    }

    private fun isBookNewlyUploadedStandby(book: Book, statusCode: Int): Boolean {
        if (statusCode != 404 && statusCode != 409 && statusCode != 425 && statusCode != 503) return false
        val trackedAt = newlyUploadedBookTimes[book.id]
        if (trackedAt != null && System.currentTimeMillis() - trackedAt <= 12L * 60_000L) {
            return true
        }
        val raw = book.createdAt.trim()
        if (raw.length < 19) return false
        return runCatching {
            val clean = raw.substring(0, 19)
            val parsed = UTC_ISO_SECONDS_FORMAT.get()?.parse(clean)?.time ?: return false
            val age = System.currentTimeMillis() - parsed
            age in 0L..(10L * 60_000L)
        }.getOrDefault(false)
    }

    private fun standbyErrorMessage(isBn: Boolean): String =
        if (isBn) {
            "বইটি মাত্রই অনুমোদিত বা আপলোড হয়েছে — পড়ার জন্য ফাইলটি প্রস্তুত হতে ১–২ মিনিট সময় লাগতে পারে। একটু পর আবার চেষ্টা করুন।"
        } else {
            "This book was just uploaded or approved and is finishing processing — please wait 1–2 minutes and try again."
        }

    private fun computeCurrentOfflineState(): Boolean = runCatching {
        val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return@runCatching false
        val activeNetwork = cm.activeNetwork ?: return@runCatching true
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching true
        !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)

    private fun updateConnectivityState(offline: Boolean) {
        val wasOffline = _uiState.value.isOffline
        if (wasOffline != offline) {
            _uiState.update { it.copy(isOffline = offline) }
            if (wasOffline && !offline && (_uiState.value.homeError != null || _uiState.value.trendingBooks.isEmpty())) {
                refreshHome()
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching {
            val cb = networkCallback
            if (cb != null) {
                connectivityManager?.unregisterNetworkCallback(cb)
            }
        }
        networkCallback = null
    }

    private fun persistDownloadRecordsAsync(records: Map<String, BookDownloadRecord>) {
        val snapshot = records.values.sortedByDescending { it.updatedAtMillis }
        viewModelScope.launch {
            store.saveDownloadRecords(snapshot)
        }
    }

    private class SessionExpiredException(message: String) : Exception(message)

    private fun expiredSessionMessage(): String {
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        return if (isBn) {
            "আপনার সেশনের মেয়াদ শেষ হয়েছে। অনুগ্রহ করে আবার সাইন ইন করুন।"
        } else {
            "Your session expired. Please sign in again."
        }
    }

    private suspend fun ensureFreshSession(forceRefresh: Boolean = false): UserSession? {
        val current = _uiState.value.prefs.session ?: return null
        val needsRefresh = forceRefresh || OpenShelfApiClient.isJwtExpiringSoon(current.accessToken)
        if (!needsRefresh) return current

        return sessionRefreshMutex.withLock {
            val latest = _uiState.value.prefs.session ?: return@withLock null
            if (!forceRefresh && !OpenShelfApiClient.isJwtExpiringSoon(latest.accessToken)) {
                return@withLock latest
            }
            if (latest.refreshToken.isBlank()) {
                if (forceRefresh || OpenShelfApiClient.isJwtExpiringSoon(latest.accessToken)) {
                    store.saveSession(null)
                    cachedPdfTickets.clear()
                    _uiState.update { state -> state.copy(prefs = state.prefs.copy(session = null)) }
                    throw SessionExpiredException(expiredSessionMessage())
                }
                return@withLock latest
            }
            when (val res = api.refreshAuthSessionDetailed(latest.refreshToken)) {
                is AuthRefreshResult.Success -> {
                    val merged = res.session.copy(
                        userId = res.session.userId.ifBlank { latest.userId },
                        email = res.session.email.ifBlank { latest.email },
                        displayName = res.session.displayName.ifBlank { latest.displayName },
                        refreshToken = res.session.refreshToken.ifBlank { latest.refreshToken },
                    )
                    store.saveSession(merged)
                    _uiState.update { state -> state.copy(prefs = state.prefs.copy(session = merged)) }
                    merged
                }
                is AuthRefreshResult.InvalidToken -> {
                    store.saveSession(null)
                    cachedPdfTickets.clear()
                    _uiState.update { state -> state.copy(prefs = state.prefs.copy(session = null)) }
                    throw SessionExpiredException(expiredSessionMessage())
                }
                is AuthRefreshResult.TransientError -> {
                    if (forceRefresh) throw OpenShelfApiException(503, res.message)
                    latest
                }
            }
        }
    }

    private suspend fun <T> withFreshAuth(block: suspend (UserSession) -> T): T {
        val session = ensureFreshSession(forceRefresh = false)
            ?: throw SessionExpiredException(expiredSessionMessage())
        return try {
            block(session)
        } catch (e: OpenShelfApiException) {
            if (e.statusCode != 401) throw e
            val refreshed = ensureFreshSession(forceRefresh = true) ?: throw e
            block(refreshed)
        }
    }

    /**
     * Verifies whether a 401 error actually means the user's Supabase login is missing/expired.
     * Avoids falsely popping up the Sign-In modal when the user is already validly signed in
     * and an upstream file stream returned 401.
     */
    private suspend fun shouldPromptSignInOn401(): Boolean {
        if (_uiState.value.prefs.session == null) return true
        return try {
            ensureFreshSession(forceRefresh = true) == null
        } catch (_: SessionExpiredException) {
            true
        } catch (_: Exception) {
            false
        }
    }

    private suspend fun getOrRequestPdfTicket(bookId: String, scope: String): PdfTicket {
        val session = ensureFreshSession(forceRefresh = false)
            ?: throw SessionExpiredException(expiredSessionMessage())
        val key = "${session.userId}:$bookId:$scope"
        val nowSec = System.currentTimeMillis() / 1000L
        val cached = cachedPdfTickets[key]
        if (cached != null && OpenShelfApiClient.isTicketStillValid(cached.ticket, cached.cachedAtEpochSec, nowSec)) {
            return cached.ticket
        }
        val freshTicket = withFreshAuth { fresh ->
            api.requestPdfTicket(bookId, scope, fresh.accessToken)
        }
        cachedPdfTickets["${session.userId}:$bookId:$scope"] = CachedPdfTicket(freshTicket, System.currentTimeMillis() / 1000L)
        return freshTicket
    }

    private suspend fun downloadWithTicketRetry(
        bookId: String,
        initialTicket: PdfTicket,
        targetFile: File,
        resumeFromBytes: Long = 0L,
        onByteProgress: ((downloadedBytes: Long, totalBytes: Long) -> Unit)? = null,
        onProgress: (Float) -> Unit = { prog ->
            _pdfPrepareProgressFlow.value = prog
        },
    ): PdfTicket {
        var activeTicket = initialTicket
        val currentToken = _uiState.value.prefs.session?.accessToken
        try {
            api.downloadPdfWithTicket(
                ticket = activeTicket,
                targetFile = targetFile,
                accessToken = currentToken,
                resumeFromBytes = resumeFromBytes,
                onByteProgress = onByteProgress,
                onProgress = onProgress,
            )
        } catch (e: OpenShelfApiException) {
            if (e.statusCode == 401 || e.statusCode == 403 || e.statusCode == 410) {
                val uid = _uiState.value.prefs.session?.userId.orEmpty()
                cachedPdfTickets.remove("$uid:$bookId:${activeTicket.scope}")
                var refreshedToken = currentToken
                activeTicket = withFreshAuth { fresh ->
                    refreshedToken = fresh.accessToken
                    api.requestPdfTicket(bookId, activeTicket.scope, fresh.accessToken)
                }
                if (uid.isNotBlank()) {
                    cachedPdfTickets["$uid:$bookId:${activeTicket.scope}"] =
                        CachedPdfTicket(activeTicket, System.currentTimeMillis() / 1000L)
                }
                val latestResumeBytes = withContext(Dispatchers.IO) {
                    File(targetFile.parentFile, "${targetFile.name}.part")
                        .takeIf { it.exists() }
                        ?.length()
                        ?: store.getDownloadPartFile(bookId, activeTicket.format)
                            .takeIf { it.exists() }
                            ?.length()
                        ?: resumeFromBytes
                }
                api.downloadPdfWithTicket(
                    ticket = activeTicket,
                    targetFile = targetFile,
                    accessToken = refreshedToken,
                    resumeFromBytes = latestResumeBytes,
                    onByteProgress = onByteProgress,
                    onProgress = onProgress,
                )
            } else {
                throw e
            }
        }
        return activeTicket
    }

    init {
        _uiState.update {
            it.copy(
                isOffline = computeCurrentOfflineState(),
                hasInstallPermission = AppUpdateChecker.canRequestPackageInstalls(getApplication()),
            )
        }
        viewModelScope.launch {
            runCatching { api.fetchWorkerAppConfig() }.getOrNull()?.let { cfg ->
                _uiState.update { it.copy(workerAppConfig = cfg) }
            }
        }
        viewModelScope.launch {
            BoooqdApkInstaller.state.collect { instState ->
                _uiState.update { cur ->
                    cur.copy(
                        updateInstallState = instState,
                        needsInstallPermission = if (instState.stage == InstallStage.INSTALLING ||
                            instState.stage == InstallStage.SUCCEEDED
                        ) {
                            false
                        } else {
                            cur.needsInstallPermission
                        },
                    )
                }
            }
        }
        runCatching {
            val cm = getApplication<Application>().getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm != null) {
                connectivityManager = cm
                val cb = object : ConnectivityManager.NetworkCallback() {
                    override fun onAvailable(network: Network) {
                        updateConnectivityState(computeCurrentOfflineState())
                    }

                    override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                        val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                        updateConnectivityState(!hasInternet)
                    }

                    override fun onLost(network: Network) {
                        updateConnectivityState(computeCurrentOfflineState())
                    }

                    override fun onUnavailable() {
                        updateConnectivityState(true)
                    }
                }
                networkCallback = cb
                cm.registerDefaultNetworkCallback(cb)
            }
        }
        viewModelScope.launch {
            combine(store.prefsFlow, systemLanguageFlow) { prefs, sysLang ->
                prefs.copy(lang = resolveAppLang(prefs.langSetting, sysLang))
            }.collect { prefs ->
                _uiState.update { state ->
                    val shouldApplyDefaults = !hasSyncedDefaultBrowsePrefs
                    if (shouldApplyDefaults) {
                        hasSyncedDefaultBrowsePrefs = true
                    }
                    state.copy(
                        prefs = prefs,
                        browseSort = if (shouldApplyDefaults && !hasUserChangedBrowseSort) {
                            prefs.feedPrefs.defaultBrowseSort
                        } else {
                            state.browseSort
                        },
                        browseLanguage = if (shouldApplyDefaults && state.browseLanguage == null) {
                            when (prefs.feedPrefs.feedLangFilter) {
                                FeedLangFilter.ALL -> null
                                FeedLangFilter.BN -> "bn"
                                FeedLangFilter.EN -> "en"
                            }
                        } else {
                            state.browseLanguage
                        },
                    )
                }
                val sess = prefs.session
                OpenShelfApiClient.activeAccessToken = sess?.accessToken
                val nextScopedId = sess?.userId?.takeIf { it.isNotBlank() }
                if (!hasInitializedUserScope || nextScopedId != lastScopedStorageId) {
                    hasInitializedUserScope = true
                    lastScopedStorageId = nextScopedId
                    reloadUserScopedShelf(nextScopedId)
                }
                if (sess != null && sess.userId != lastLoadedAccountUserId) {
                    lastLoadedAccountUserId = sess.userId
                    cachedPdfTickets.clear()
                    loadAccountData(sess)
                } else if (sess == null && lastLoadedAccountUserId != null) {
                    lastLoadedAccountUserId = null
                    cachedPdfTickets.clear()
                    _uiState.update {
                        it.copy(
                            userProfile = null,
                            userQuota = null,
                            myUploads = emptyList(),
                            notifications = emptyList(),
                            savedPublicCollections = emptyList(),
                            followedAuthors = emptySet(),
                            notifiedAuthors = emptySet(),
                            publicProfileIFollow = false,
                            adminStats = null,
                            adminPendingBooks = emptyList(),
                            adminCatalogBooks = emptyList(),
                            adminReports = emptyList(),
                            adminRequests = emptyList(),
                            adminCategories = emptyList(),
                            adminUsers = emptyList(),
                            adminHfAccounts = null,
                            workerHealth = null,
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            PdfIntentBus.pendingRequest.collect { req ->
                if (req != null) {
                    PdfIntentBus.clear()
                    when (req.action) {
                        PdfLaunchAction.VIEW -> openLocalPdfFromUri(req.uri)
                        PdfLaunchAction.UPLOAD -> receiveSharedPdfForUpload(req.uri, req.displayName)
                    }
                }
            }
        }
        viewModelScope.launch {
            WebLinkIntentBus.pendingUri.collect { uri ->
                if (uri != null) {
                    WebLinkIntentBus.clear()
                    handleWebsiteAppLink(uri)
                }
            }
        }
        viewModelScope.launch {
            runCatching {
                val wm = withContext(Dispatchers.IO) {
                    WorkManager.getInstance(getApplication())
                }
                wm.getWorkInfosForUniqueWorkFlow(BookUploadWorker.UNIQUE_WORK_NAME)
                    .collect { infos ->
                        val info = infos.firstOrNull() ?: return@collect
                        handleUploadWorkInfo(info)
                    }
            }
        }
        viewModelScope.launch {
            runCatching {
                val initScopeId = currentUserId()
                val initScopeEpoch = userScopeEpoch.get()
                supervisorScope {
                    // 1. Instant Stale-While-Revalidate disk snapshot hydration (< 15ms cold start)
                    val snapshotDef = async { runCatching { store.loadHomeSnapshot() }.getOrNull() }
                    val showcaseDef = async { runCatching { store.loadAllShowcasePrefs() }.getOrDefault(emptyMap()) }
                    val uid = initScopeId
                    val bookmarksDef = async { runCatching { store.loadBookmarks(uid) }.getOrDefault(emptyList()) }
                    val historyDef = async { runCatching { store.loadHistory(uid) }.getOrDefault(emptyList()) }
                    val likesDef = async { runCatching { store.loadLikedIds(uid) }.getOrDefault(emptySet()) }
                    val votedDef = async { runCatching { store.loadVotedRequestIds(uid) }.getOrDefault(emptySet()) }
                    val progressDef = async { runCatching { store.loadReadingProgress(uid) }.getOrDefault(emptyList()) }
                    val notesDef = async { runCatching { store.loadPageNotes(uid) }.getOrDefault(emptyList()) }
                    val localColsDef = async { runCatching { store.loadLocalCollections(uid) }.getOrDefault(emptyList()) }
                    val createdAuthorsDef = async { runCatching { store.loadCreatedAuthors(uid) }.getOrDefault(emptyList()) }
                    val dlRecordsDef = async { runCatching { store.loadDownloadRecords() }.getOrDefault(emptyList()) }

                    val snapshot = snapshotDef.await()
                    val showcases = showcaseDef.await()
                    val bookmarks = bookmarksDef.await()
                    val history = historyDef.await()
                    val likes = likesDef.await()
                    val voted = votedDef.await()
                    val progress = progressDef.await()
                    val notes = notesDef.await()
                    val localCols = localColsDef.await()
                    val createdAuthors = createdAuthorsDef.await()
                    val rawDlRecords = dlRecordsDef.await()
                    val dlMap = withContext(Dispatchers.IO) {
                        rawDlRecords.mapNotNull { rec ->
                            if (rec.status == DownloadStatus.COMPLETED) {
                                val existing = rec.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 100L }
                                    ?: store.getCachedBookFile(rec.book.id, rec.book.format).takeIf { it.exists() && it.length() > 100L }
                                if (existing != null) {
                                    val len = existing.length()
                                    rec.book.id to rec.copy(
                                        localFilePath = existing.absolutePath,
                                        downloadedBytes = len,
                                        totalBytes = maxOf(rec.totalBytes, len),
                                    )
                                } else {
                                    null
                                }
                            } else {
                                rec.book.id to rec
                            }
                        }.toMap()
                    }

                    val canHydrateUserScopeFromInit =
                        !hasInitializedUserScope &&
                            lastScopedStorageId == uid &&
                            userScopeEpoch.get() == initScopeEpoch

                    if (snapshot != null) {
                        val (mergedList, authors) = withContext(Dispatchers.Default) {
                            val mergedMap = LinkedHashMap<String, Book>(
                                snapshot.trending.size + snapshot.newest.size + bookmarks.size,
                            )
                            for (b in snapshot.trending) mergedMap[b.id] = b
                            for (b in snapshot.newest) mergedMap[b.id] = b
                            for (b in bookmarks) mergedMap[b.id] = b
                            val list = mergedMap.values.toList()
                            BoooqdNativeCore.rebuildSearchIndex(list)
                            list to BoooqdNativeCore.aggregateAuthors(list)
                        }
                        _uiState.update { state ->
                            val resolvedLocalCols = if (canHydrateUserScopeFromInit && state.localCollections.isEmpty()) {
                                localCols
                            } else {
                                state.localCollections
                            }
                            state.copy(
                                isLoadingHome = false,
                                trendingBooks = snapshot.trending,
                                newestBooks = snapshot.newest,
                                homeFeedBooks = snapshot.newest.take(HOME_FEED_PAGE_SIZE),
                                homeFeedOffset = snapshot.newest.take(HOME_FEED_PAGE_SIZE).size,
                                hasMoreHomeFeed = snapshot.newest.isNotEmpty(),
                                allCachedBooks = mergedList,
                                categories = snapshot.categories,
                                publicCollections = snapshot.collections,
                                authors = authors,
                                createdAuthors = if (canHydrateUserScopeFromInit) createdAuthors else state.createdAuthors,
                                bookRequests = emptyList(),
                                browseResults = if (state.browseResults.isEmpty()) snapshot.trending else state.browseResults,
                                bookmarks = if (canHydrateUserScopeFromInit) bookmarks else state.bookmarks,
                                history = if (canHydrateUserScopeFromInit) history else state.history,
                                likedBookIds = if (canHydrateUserScopeFromInit) likes else state.likedBookIds,
                                votedRequestIds = if (canHydrateUserScopeFromInit) voted else state.votedRequestIds,
                                readingProgress = if (canHydrateUserScopeFromInit) progress else state.readingProgress,
                                pageNotes = if (canHydrateUserScopeFromInit) notes else state.pageNotes,
                                localCollections = resolvedLocalCols,
                                showcasePrefsMap = showcases,
                                downloadRecords = dlMap,
                            )
                        }
                    } else if (canHydrateUserScopeFromInit) {
                        _uiState.update { state ->
                            val resolvedLocalCols = if (state.localCollections.isEmpty()) {
                                localCols
                            } else {
                                state.localCollections
                            }
                            state.copy(
                                bookmarks = bookmarks,
                                history = history,
                                likedBookIds = likes,
                                votedRequestIds = voted,
                                readingProgress = progress,
                                pageNotes = notes,
                                localCollections = resolvedLocalCols,
                                createdAuthors = createdAuthors,
                                showcasePrefsMap = showcases,
                                downloadRecords = dlMap,
                            )
                        }
                    }
                }
            }
            refreshCacheStats()
            refreshHome()
            if (AppUpdateChecker.isConfigured() && BatteryAwarePolicy.shouldRunStartupPrefetch(getApplication())) {
                delay(1800L)
                checkForAppUpdate(manual = false)
            }
        }
    }

    private fun reloadUserScopedShelf(userId: String?) {
        val myEpoch = userScopeEpoch.incrementAndGet()
        viewModelScope.launch {
            runCatching {
                supervisorScope {
                    val bookmarksDef = async { runCatching { store.loadBookmarks(userId) }.getOrDefault(emptyList()) }
                    val historyDef = async { runCatching { store.loadHistory(userId) }.getOrDefault(emptyList()) }
                    val likesDef = async { runCatching { store.loadLikedIds(userId) }.getOrDefault(emptySet()) }
                    val votedDef = async { runCatching { store.loadVotedRequestIds(userId) }.getOrDefault(emptySet()) }
                    val progressDef = async { runCatching { store.loadReadingProgress(userId) }.getOrDefault(emptyList()) }
                    val notesDef = async { runCatching { store.loadPageNotes(userId) }.getOrDefault(emptyList()) }
                    val localColsDef = async { runCatching { store.loadLocalCollections(userId) }.getOrDefault(emptyList()) }
                    val createdAuthorsDef = async { runCatching { store.loadCreatedAuthors(userId) }.getOrDefault(emptyList()) }

                    val bookmarks = bookmarksDef.await()
                    val history = historyDef.await()
                    val likes = likesDef.await()
                    val voted = votedDef.await()
                    val progress = progressDef.await()
                    val notes = notesDef.await()
                    val localCols = localColsDef.await()
                    val createdAuthors = createdAuthorsDef.await()

                    _uiState.update { state ->
                        if (userScopeEpoch.get() != myEpoch || currentUserId() != userId) {
                            return@update state
                        }
                        val preservedCloud = if (!userId.isNullOrBlank()) {
                            state.localCollections.filter {
                                !it.isLocal && !it.id.startsWith("local_") && (it.ownerId.isBlank() || it.ownerId == userId)
                            }
                        } else {
                            emptyList()
                        }
                        val mergedCols = when {
                            preservedCloud.isNotEmpty() ->
                                (preservedCloud + localCols.filter { it.isLocal || it.id.startsWith("local_") }).distinctBy { it.id }
                            userId.isNullOrBlank() ->
                                localCols.filter { it.isLocal || it.id.startsWith("local_") }
                            else -> localCols
                        }
                        state.copy(
                            bookmarks = bookmarks,
                            history = history,
                            likedBookIds = likes,
                            votedRequestIds = voted,
                            readingProgress = progress,
                            pageNotes = notes,
                            localCollections = mergedCols,
                            savedPublicCollections = emptyList(),
                            followedAuthors = emptySet(),
                            notifiedAuthors = emptySet(),
                            createdAuthors = createdAuthors,
                            booklistSearchQuery = "",
                            booklistSearchResults = emptyList(),
                        )
                    }
                }
            }
        }
    }

    fun openOfflineDownloads() {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.LIBRARY,
                requestedLibraryFeed = LibraryFeedId.DOWNLOADS,
                selectedBook = null,
                selectedCollection = null,
                activeAuthorMiniApp = null,
                showSpotlightSearch = false,
            )
        }
        refreshCacheStats()
    }

    fun consumeRequestedLibraryFeed() {
        _uiState.update { it.copy(requestedLibraryFeed = null) }
    }

    fun refreshCacheStats() {
        viewModelScope.launch {
            if (!hasTrimmedStreamCacheOnce) {
                hasTrimmedStreamCacheOnce = true
                val hw = com.example.openshelf.core.HardwareProfile.snapshot(getApplication())
                runCatching {
                    store.trimStreamAndTempCache(
                        maxStreamBytes = hw.streamDiskCacheMaxBytes,
                        maxTempBytes = hw.tempPdfCacheMaxBytes,
                    )
                }
            }
            val breakdown = store.getStorageBreakdown()
            val fileById = LinkedHashMap<String, File>()
            val sizeById = LinkedHashMap<String, Long>()
            val partById = LinkedHashMap<String, File>()
            withContext(Dispatchers.IO) {
                val dirs = arrayOf(store.persistentDownloadsDir, store.pdfCacheDir)
                for (dir in dirs) {
                    val files = dir.listFiles() ?: continue
                    for (file in files) {
                        if (!file.isFile) continue
                        val name = file.name
                        if (name.startsWith("book_")) {
                            if (name.endsWith(".part")) {
                                val stem = name.removePrefix("book_").removeSuffix(".part")
                                val dotIdx = stem.lastIndexOf('.')
                                val ext = if (dotIdx > 0) stem.substring(dotIdx + 1).lowercase(Locale.US) else ""
                                val bookId = if (dotIdx > 0 && ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
                                    stem.substring(0, dotIdx)
                                } else {
                                    ""
                                }
                                val len = file.length()
                                if (bookId.isNotBlank() && len > 0L) {
                                    val existing = partById[bookId]
                                    if (existing == null || len >= existing.length()) {
                                        partById[bookId] = file
                                    }
                                }
                            } else {
                                val stem = name.removePrefix("book_")
                                val dotIdx = stem.lastIndexOf('.')
                                val ext = if (dotIdx > 0) stem.substring(dotIdx + 1).lowercase(Locale.US) else ""
                                val bookId = if (dotIdx > 0 && ext in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
                                    stem.substring(0, dotIdx)
                                } else {
                                    ""
                                }
                                val len = file.length()
                                if (bookId.isNotBlank() && len > 100L) {
                                    val existingSize = sizeById[bookId]
                                    if (existingSize == null || len >= existingSize) {
                                        fileById[bookId] = file
                                        sizeById[bookId] = len
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val cachedIds = fileById.keys.toSet()
            var manifestChanged = false
            var latestRecords: Map<String, BookDownloadRecord> = emptyMap()
            _uiState.update { cur ->
                val lookupPool = LinkedHashMap<String, Book>().apply {
                    (cur.allCachedBooks + cur.myUploads + cur.trendingBooks + cur.newestBooks +
                        cur.homeFeedBooks + cur.bookmarks + cur.history + cur.browseResults).forEach { b ->
                        put(b.id, b)
                    }
                    cur.readingProgress.forEach { prog ->
                        if (!containsKey(prog.bookId)) {
                            put(
                                prog.bookId,
                                Book(
                                    id = prog.bookId,
                                    title = prog.bookTitle,
                                    author = prog.bookAuthor,
                                    category = "",
                                    coverUrl = prog.coverUrl,
                                    pages = prog.totalPages,
                                ),
                            )
                        }
                    }
                }
                val mutableRecords = LinkedHashMap<String, BookDownloadRecord>(cur.downloadRecords)
                // Enrich placeholder book records with resolved metadata if available
                mutableRecords.entries.toList().forEach { (id, rec) ->
                    val resolvedBook = lookupPool[id]
                    if (resolvedBook != null && (rec.book.title.startsWith("Book #") || rec.book.author.isBlank())) {
                        mutableRecords[id] = rec.copy(book = resolvedBook)
                        manifestChanged = true
                    }
                }
                // Ensure every valid cached PDF on disk has a COMPLETED record in downloadRecords
                fileById.forEach { (bookId, file) ->
                    val existing = mutableRecords[bookId]
                    val fileSize = sizeById[bookId] ?: 0L
                    if (existing == null) {
                        val book = lookupPool[bookId] ?: Book(
                            id = bookId,
                            title = "Book #$bookId",
                            author = "",
                            category = "",
                            sizeBytes = fileSize,
                            localFilePath = file.absolutePath,
                        )
                        mutableRecords[bookId] = BookDownloadRecord(
                            book = book,
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = fileSize,
                            totalBytes = maxOf(fileSize, book.sizeBytes),
                            localFilePath = file.absolutePath,
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        manifestChanged = true
                    } else if (existing.status != DownloadStatus.COMPLETED || existing.localFilePath != file.absolutePath) {
                        mutableRecords[bookId] = existing.copy(
                            status = DownloadStatus.COMPLETED,
                            downloadedBytes = fileSize,
                            totalBytes = maxOf(existing.totalBytes, fileSize),
                            localFilePath = file.absolutePath,
                            partFilePath = null,
                            errorMessage = null,
                        )
                        manifestChanged = true
                    }
                }
                // Recover orphaned .pdf.part files as PAUSED if not actively downloading
                partById.forEach { (bookId, partFile) ->
                    if (!fileById.containsKey(bookId) && !mutableRecords.containsKey(bookId)) {
                        val book = lookupPool[bookId] ?: Book(
                            id = bookId,
                            title = "Book #$bookId",
                            author = "",
                            category = "",
                        )
                        val existingPartLen = existingPartSizeSafe(partFile)
                        mutableRecords[bookId] = BookDownloadRecord(
                            book = book,
                            status = DownloadStatus.PAUSED,
                            downloadedBytes = existingPartLen,
                            totalBytes = maxOf(book.sizeBytes, existingPartLen),
                            partFilePath = partFile.absolutePath,
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        manifestChanged = true
                    }
                }
                latestRecords = mutableRecords
                cur.copy(
                    cachedPdfIds = cachedIds,
                    cachedPdfSizes = sizeById,
                    cachedPdfCount = maxOf(breakdown.savedBookCount, cachedIds.size),
                    cachedPdfBytes = maxOf(breakdown.savedDownloadsBytes, sizeById.values.sum()),
                    streamCacheBookCount = breakdown.streamBookCount,
                    streamCacheBytes = breakdown.streamCacheBytes,
                    downloadRecords = mutableRecords,
                )
            }
            if (manifestChanged && latestRecords.isNotEmpty()) {
                persistDownloadRecordsAsync(latestRecords)
            }
        }
    }

    fun clearStreamCacheOnly() {
        viewModelScope.launch {
            store.clearStreamCacheOnly()
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    snackbarMessage = if (isBn) {
                        "স্ট্রিম ক্যাশ পরিষ্কার হয়েছে (অফলাইন বই অক্ষত আছে)"
                    } else {
                        "Stream cache cleared (saved offline books preserved)"
                    },
                )
            }
            refreshCacheStats()
        }
    }

    fun clearOfflineDownloadsOnly() {
        viewModelScope.launch {
            activeDownloadJobs.values.forEach { it.cancel() }
            activeDownloadJobs.clear()
            store.clearOfflineDownloadsOnly()
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    downloadRecords = emptyMap(),
                    snackbarMessage = if (isBn) "অফলাইনে সংরক্ষিত বই মুছে ফেলা হয়েছে" else "Offline downloads cleared",
                )
            }
            refreshCacheStats()
        }
    }

    fun clearPdfCache() {
        viewModelScope.launch {
            activeDownloadJobs.values.forEach { it.cancel() }
            activeDownloadJobs.clear()
            store.clearPdfCache()
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    downloadRecords = emptyMap(),
                    snackbarMessage = if (isBn) "সব পিডিএফ ক্যাশ ও ডাউনলোড পরিষ্কার হয়েছে" else "All PDF cache & downloads cleared",
                )
            }
            refreshCacheStats()
        }
    }

    fun refreshHome(isUserPull: Boolean = false, fromHub: Boolean = false) {
        val now = System.currentTimeMillis()
        val hasCachedContent = _uiState.value.trendingBooks.isNotEmpty()
        if (refreshHomeJob?.isActive == true) {
            if (fromHub) {
                _uiState.update { it.copy(isRefreshingHub = true) }
            }
            return
        }
        if (!isUserPull && hasCachedContent && (now - lastHomeRefreshAtMs) < 30_000L) {
            if (fromHub) {
                _uiState.update { it.copy(isRefreshingHub = false) }
            }
            return
        }
        refreshHomeJob = viewModelScope.launch {
            if (isUserPull) {
                authorMiniAppCache.clear()
            }
            _uiState.update {
                it.copy(
                    isLoadingHome = !hasCachedContent,
                    isRefreshingHome = isUserPull && !fromHub,
                    isRefreshingHub = fromHub || it.isRefreshingHub,
                    homeError = null,
                )
            }
            try {
                supervisorScope {
                    val trendingDef = async { api.fetchBooks(sort = BookSort.POPULAR, limit = 10) }
                    val newestDef = async { runCatching { api.fetchBooks(sort = BookSort.NEWEST, limit = HOME_FEED_PAGE_SIZE) }.getOrDefault(emptyList()) }
                    val catsDef = async { runCatching { api.fetchCategories(forceRefresh = isUserPull) }.getOrDefault(emptyList()) }
                    val tagsDef = async { runCatching { api.fetchTags(80, forceRefresh = isUserPull) }.getOrDefault(emptyList()) }
                    val reqsDef = async { runCatching { api.fetchBookRequests(40, forceRefresh = isUserPull) }.getOrDefault(emptyList()) }
                    val announcementDef = async { runCatching { api.fetchActiveAnnouncement(forceRefresh = isUserPull) }.getOrNull() }
                    val topUsersDef = async { runCatching { api.fetchTopUsers(20, forceRefresh = isUserPull) }.getOrDefault(_uiState.value.topUsers) }
                    val remoteAuthorsDef = async { runCatching { api.fetchPublicAuthors(forceRefresh = isUserPull) }.getOrDefault(_uiState.value.remoteAuthors) }

                    val trending = trendingDef.await()
                    val newest = newestDef.await()
                    val cats = catsDef.await()
                    val fetchedTags = tagsDef.await()
                    val reqs = reqsDef.await()
                    val announcement = announcementDef.await()
                    val topUsers = topUsersDef.await()
                    val remoteAuthors = remoteAuthorsDef.await()

                    val snapshotState = _uiState.value
                    val (mergedMap, mergedList, mergedCategories, mergedTags, authors) = withContext(Dispatchers.Default) {
                        val mMap = LinkedHashMap<String, Book>(
                            trending.size + newest.size + snapshotState.bookmarks.size + snapshotState.myUploads.size,
                        )
                        for (b in trending) mMap[b.id] = b
                        for (b in newest) mMap[b.id] = b
                        for (b in snapshotState.bookmarks) mMap[b.id] = b
                        for (b in snapshotState.myUploads) mMap[b.id] = b
                        val mList = mMap.values.toList()
                        val mCats = mergeDynamicCategories(cats, mList, snapshotState.categories)
                        val mTags = mergeDynamicTags(fetchedTags, mList, snapshotState.availableTags)
                        BoooqdNativeCore.rebuildSearchIndex(mList)
                        val aggrAuthors = BoooqdNativeCore.aggregateAuthors(mList)
                        Tuple5(mMap, mList, mCats, mTags, aggrAuthors)
                    }

                    val cols = runCatching { api.fetchPublicCollections(mergedMap, forceRefresh = isUserPull) }.getOrDefault(emptyList())

                    runCatching {
                        store.saveHomeSnapshot(
                            LocalShelfStore.HomeCatalogSnapshot(
                                trending = trending,
                                newest = newest,
                                categories = mergedCategories,
                                collections = cols,
                                requests = reqs,
                            )
                        )
                    }

                    val initialFeedChunk = newest.take(HOME_FEED_PAGE_SIZE)
                    homeFeedJob?.cancel()
                    lastHomeRefreshAtMs = System.currentTimeMillis()
                    _uiState.update { state ->
                        state.copy(
                            isLoadingHome = false,
                            isRefreshingHome = false,
                            isRefreshingHub = false,
                            homeError = null,
                            trendingBooks = trending,
                            newestBooks = newest,
                            homeFeedBooks = initialFeedChunk,
                            homeFeedOffset = HOME_FEED_PAGE_SIZE,
                            isLoadingHomeFeed = false,
                            hasMoreHomeFeed = initialFeedChunk.size >= 8,
                            homeFeedError = null,
                            allCachedBooks = mergedList,
                            categories = mergedCategories,
                            availableTags = mergedTags,
                            publicCollections = cols,
                            authors = authors,
                            remoteAuthors = remoteAuthors,
                            topUsers = topUsers,
                            bookRequests = reqs,
                            activeAnnouncement = announcement,
                            browseResults = if (state.browseResults.isEmpty()) trending else state.browseResults,
                        )
                    }
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        isLoadingHome = false,
                        isRefreshingHome = false,
                        isRefreshingHub = false,
                        homeError = if (it.trendingBooks.isEmpty()) {
                            HumanMessages.fromThrowable(
                                throwable = e,
                                lang = lang,
                                fallbackEn = "We couldn't load the library right now. Pull down to try again.",
                                fallbackBn = "এই মুহূর্তে লাইব্রেরি লোড করা যায়নি। আবার চেষ্টা করুন।",
                            )
                        } else null,
                    )
                }
            }
        }
    }

    /**
     * Reuses the single-flight refreshHome pipeline so Explore Hub pull-to-refresh
     * never fires duplicate book_requests/top_users/collections calls or index rebuilds.
     */
    fun refreshHub() {
        refreshHome(isUserPull = true, fromHub = true)
    }

    fun loadMoreHomeFeed() {
        val s = _uiState.value
        if (s.isLoadingHome || s.isLoadingHomeFeed || !s.hasMoreHomeFeed) return
        homeFeedJob?.cancel()
        homeFeedJob = viewModelScope.launch {
            val offset = s.homeFeedOffset.coerceAtLeast(s.homeFeedBooks.size)
            _uiState.update { it.copy(isLoadingHomeFeed = true, homeFeedError = null) }
            try {
                val nextChunk = api.fetchBooks(
                    sort = BookSort.NEWEST,
                    limit = HOME_FEED_PAGE_SIZE,
                    offset = offset,
                )
                _uiState.update { cur ->
                    val combinedFeed = (cur.homeFeedBooks + nextChunk).distinctBy { it.id }
                    val combinedCache = mergeCatalogBooks(cur.allCachedBooks, nextChunk)
                    cur.copy(
                        homeFeedBooks = combinedFeed,
                        allCachedBooks = combinedCache,
                        homeFeedOffset = offset + HOME_FEED_PAGE_SIZE,
                        isLoadingHomeFeed = false,
                        hasMoreHomeFeed = nextChunk.size >= 8,
                        homeFeedError = null,
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        isLoadingHomeFeed = false,
                        homeFeedError = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't load more books right now.",
                            fallbackBn = "আরও বই লোড করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun retryHomeFeed() {
        _uiState.update { it.copy(homeFeedError = null) }
        loadMoreHomeFeed()
    }

    fun selectTab(tab: OpenShelfTab) {
        _uiState.update { it.copy(activeTab = tab, selectedBook = null, selectedCollection = null) }
        if (tab == OpenShelfTab.BROWSE && _uiState.value.browseResults.isEmpty()) {
            reloadBrowse()
        }
    }

    fun openCatalogBrowse() {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.BROWSE,
                selectedBook = null,
                selectedCollection = null,
                preferBrowseCatalogToken = it.preferBrowseCatalogToken + 1,
            )
        }
        if (_uiState.value.browseResults.isEmpty()) {
            reloadBrowse()
        }
    }

    fun openRequestsScreen() {
        _uiState.update {
            it.copy(
                showRequestsScreen = true,
                showSpotlightSearch = false,
            )
        }
    }

    fun closeRequestsScreen() {
        _uiState.update { it.copy(showRequestsScreen = false) }
    }

    fun selectHubSection(sectionIndex: Int) {
        if (sectionIndex == 0) {
            openRequestsScreen()
            return
        }
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.HUB,
                activeHubSection = sectionIndex.coerceIn(1, 3),
                selectedBook = null,
                selectedCollection = null,
            )
        }
    }

    fun navigateToCategory(categoryName: String) {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.BROWSE,
                selectedBook = null,
                selectedCollection = null,
                browseCategory = categoryName,
                browseAuthor = null,
                preferBrowseCatalogToken = it.preferBrowseCatalogToken + 1,
            )
        }
        reloadBrowse()
    }

    fun openBrowseWithQuery(query: String) {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.BROWSE,
                selectedBook = null,
                selectedCollection = null,
                showSpotlightSearch = false,
                browseQuery = query,
                browseCategory = null,
                browseAuthor = null,
                preferBrowseCatalogToken = it.preferBrowseCatalogToken + 1,
            )
        }
        reloadBrowse()
    }

    fun updateBrowseFilters(
        query: String = _uiState.value.browseQuery,
        category: String? = _uiState.value.browseCategory,
        language: String? = _uiState.value.browseLanguage,
        author: String? = _uiState.value.browseAuthor,
        sort: BookSort = _uiState.value.browseSort,
    ) {
        if (sort != _uiState.value.browseSort) {
            hasUserChangedBrowseSort = true
        }
        _uiState.update {
            it.copy(
                browseQuery = query,
                browseCategory = category,
                browseLanguage = language,
                browseAuthor = author,
                browseSort = sort,
            )
        }
        reloadBrowse()
    }

    fun refreshBrowse() {
        reloadBrowse(loadMore = false, isUserPull = true)
    }

    fun reloadBrowse(loadMore: Boolean = false, isUserPull: Boolean = false) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            val s = _uiState.value
            val offset = if (loadMore) s.browseResults.size else 0
            _uiState.update {
                it.copy(
                    isLoadingBrowse = !isUserPull,
                    isRefreshingBrowse = isUserPull,
                )
            }
            try {
                val fetched = api.fetchBooks(
                    query = s.browseQuery,
                    category = s.browseCategory,
                    language = s.browseLanguage,
                    author = s.browseAuthor,
                    sort = s.browseSort,
                    limit = 24,
                    offset = offset,
                )
                _uiState.update { state ->
                    val combined = (if (loadMore) (state.browseResults + fetched) else fetched).distinctBy { it.id }
                    state.copy(
                        browseResults = combined,
                        isLoadingBrowse = false,
                        isRefreshingBrowse = false,
                        hasMoreBrowse = fetched.size >= 24,
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        isLoadingBrowse = false,
                        isRefreshingBrowse = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't search right now. Please try again.",
                            fallbackBn = "এই মুহূর্তে খোঁজা যায়নি। আবার চেষ্টা করুন।",
                        ),
                    )
                }
            }
        }
    }

    // --- Spotlight Search ---

    fun setSpotlightOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                showSpotlightSearch = open,
                spotlightQuery = if (!open) "" else it.spotlightQuery,
                spotlightResults = if (!open) emptyList() else it.spotlightResults,
            )
        }
    }

    fun onSpotlightQueryChanged(query: String) {
        _uiState.update { it.copy(spotlightQuery = query) }
        spotlightJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(spotlightResults = emptyList(), isSpotlightSearching = false) }
            return
        }

        val stateSnap = _uiState.value
        _uiState.update { it.copy(isSpotlightSearching = true) }
        spotlightJob = viewModelScope.launch {
            val instantHits = withContext(Dispatchers.Default) {
                val localMap = buildLocalBookPoolMap(stateSnap)
                BoooqdNativeCore.instantSearch(trimmed, localMap, limit = 12)
            }
            _uiState.update { it.copy(spotlightResults = instantHits, isSpotlightSearching = true) }

            // Background live Supabase database sync to merge remote books not yet cached locally
            delay(160)
            val remote = runCatching {
                api.fetchBooks(query = trimmed, sort = _uiState.value.browseSort, limit = 16)
            }.getOrDefault(emptyList())
            val merged = (instantHits + remote).distinctBy { it.id }.take(16)
            _uiState.update { it.copy(spotlightResults = merged, isSpotlightSearching = false) }
        }
    }

    /**
     * Immediate database query when user clicks Search (in Top Search or Settings parallel search).
     */
    fun submitDatabaseSearch(query: String) {
        val trimmed = query.trim()
        spotlightJob?.cancel()
        val stateSnap = _uiState.value
        _uiState.update {
            it.copy(
                spotlightQuery = query,
                isSpotlightSearching = true,
            )
        }
        spotlightJob = viewModelScope.launch {
            val instantHits = withContext(Dispatchers.Default) {
                if (trimmed.isEmpty()) {
                    (stateSnap.trendingBooks + stateSnap.newestBooks + stateSnap.allCachedBooks)
                        .distinctBy { it.id }
                        .take(16)
                } else {
                    val localMap = buildLocalBookPoolMap(stateSnap)
                    BoooqdNativeCore.instantSearch(trimmed, localMap, limit = 12)
                }
            }
            _uiState.update { it.copy(spotlightResults = instantHits, isSpotlightSearching = true) }
            val remote = runCatching {
                api.fetchBooks(
                    query = trimmed,
                    sort = _uiState.value.browseSort,
                    limit = 20,
                )
            }.getOrDefault(emptyList())
            val merged = (remote + instantHits).distinctBy { it.id }.take(20)
            _uiState.update { it.copy(spotlightResults = merged, isSpotlightSearching = false) }
        }
    }

    private fun buildLocalBookPoolMap(state: OpenShelfUiState): Map<String, Book> {
        val cap = state.allCachedBooks.size + state.browseResults.size + state.bookmarks.size +
            state.trendingBooks.size + state.newestBooks.size
        return LinkedHashMap<String, Book>(cap.coerceAtLeast(16)).apply {
            for (b in state.allCachedBooks) put(b.id, b)
            for (b in state.browseResults) put(b.id, b)
            for (b in state.bookmarks) put(b.id, b)
            for (b in state.trendingBooks) put(b.id, b)
            for (b in state.newestBooks) put(b.id, b)
        }
    }

    // --- Book Detail & Interactions ---

    fun openBookDetail(book: Book) {
        val offlineNow = computeCurrentOfflineState()
        val localRelated = if (offlineNow) {
            (_uiState.value.allCachedBooks + _uiState.value.bookmarks + _uiState.value.history)
                .distinctBy { it.id }
                .filter { it.id != book.id && (it.category.equals(book.category, true) || it.author.equals(book.author, true)) }
                .take(8)
        } else {
            emptyList()
        }
        _uiState.update {
            it.copy(
                isOffline = offlineNow,
                selectedBook = book,
                showSpotlightSearch = false,
                selectedCollection = null,
                isLoadingDetail = !offlineNow,
                relatedBooks = localRelated,
                bookReviews = emptyList(),
                selectedBookEditions = listOf(book),
                selectedBookPublicCollections = emptyList(),
            )
        }
        recordHistory(book)
        if (offlineNow) return
        val needsFullDetail = book.description == null || book.fileUrl.isBlank()
        viewModelScope.launch {
            supervisorScope {
                val tok = _uiState.value.prefs.session?.accessToken
                if (!tok.isNullOrBlank()) {
                    launch { api.reportBookEvent(bookId = book.id, action = "view", accessToken = tok) }
                }
                val detailDeferred = if (needsFullDetail) {
                    async { runCatching { api.fetchBookById(book.id, tok) }.getOrNull() }
                } else null
                val relatedDeferred = async {
                    runCatching { api.fetchRelatedBooks(book) }.getOrDefault(emptyList())
                }
                val reviewsDeferred = async {
                    runCatching { api.fetchReviews(book.id) }.getOrDefault(emptyList())
                }
                val editionsDeferred = async {
                    runCatching { api.fetchBookEditions(book, tok) }.getOrDefault(listOf(book))
                }
                val publicColsDeferred = async {
                    runCatching { api.fetchBookPublicCollections(book.id, tok) }.getOrDefault(emptyList())
                }
                val fetchedDetail = detailDeferred?.await()
                val related = relatedDeferred.await()
                val reviews = reviewsDeferred.await()
                val editions = editionsDeferred.await()
                val bookPublicCols = publicColsDeferred.await()
                val resolvedBook = fetchedDetail?.copy(
                    localFilePath = fetchedDetail.localFilePath ?: book.localFilePath,
                )
                _uiState.update { cur ->
                    val updatedCatalog = if (resolvedBook != null) {
                        val replaced = cur.allCachedBooks.map {
                            if (it.id == resolvedBook.id) resolvedBook.copy(localFilePath = resolvedBook.localFilePath ?: it.localFilePath) else it
                        }
                        if (replaced.any { it.id == resolvedBook.id }) replaced else listOf(resolvedBook) + replaced
                    } else cur.allCachedBooks
                    val updatedBookmarks = if (resolvedBook != null) {
                        cur.bookmarks.map {
                            if (it.id == resolvedBook.id) resolvedBook.copy(localFilePath = resolvedBook.localFilePath ?: it.localFilePath) else it
                        }
                    } else cur.bookmarks
                    cur.copy(
                        selectedBook = if (cur.selectedBook?.id == book.id && resolvedBook != null) resolvedBook else cur.selectedBook,
                        allCachedBooks = updatedCatalog,
                        bookmarks = updatedBookmarks,
                        relatedBooks = related,
                        bookReviews = reviews,
                        selectedBookEditions = if (cur.selectedBook?.id == book.id) editions else cur.selectedBookEditions,
                        selectedBookPublicCollections = if (cur.selectedBook?.id == book.id) bookPublicCols else cur.selectedBookPublicCollections,
                        isLoadingDetail = false,
                    )
                }
            }
        }
    }

    fun closeBookDetail() {
        _uiState.update { it.copy(selectedBook = null) }
    }

    fun openCollection(collection: BookCollection) {
        val state = _uiState.value
        val pool = (state.allCachedBooks + state.bookmarks + state.history + state.browseResults + state.myUploads + state.trendingBooks + state.newestBooks)
            .associateBy { it.id }
        val localMatches = collection.bookIds.mapNotNull { pool[it] }
        val missingIds = collection.bookIds.filterNot { pool.containsKey(it) }
        val hydratedInitialCovers = BooklistAssignmentLogic.buildPreviewCoversFromBooks(
            bookIds = collection.bookIds,
            booksById = pool,
            fallbackExistingCovers = collection.previewCovers,
        )
        val initialCollection = if (hydratedInitialCovers.size > collection.previewCovers.filterNotNull().size) {
            collection.copy(previewCovers = hydratedInitialCovers)
        } else {
            collection
        }

        _uiState.update {
            it.copy(
                selectedCollection = initialCollection,
                selectedCollectionBooks = localMatches,
                isLoadingCollectionBooks = missingIds.isNotEmpty(),
            )
        }

        if (missingIds.isNotEmpty()) {
            viewModelScope.launch {
                val tok = _uiState.value.prefs.session?.accessToken
                val fetchedMissing = runCatching { api.fetchBooksByIds(missingIds, accessToken = tok) }
                    .getOrDefault(emptyList())
                _uiState.update { cur ->
                    if (cur.selectedCollection?.id == collection.id) {
                        val combinedPool = LinkedHashMap<String, Book>(localMatches.size + fetchedMissing.size).apply {
                            localMatches.forEach { put(it.id, it) }
                            fetchedMissing.forEach { put(it.id, it) }
                        }
                        val orderedBooks = collection.bookIds.mapNotNull { combinedPool[it] }
                        val mergedCatalog = mergeCatalogBooks(cur.allCachedBooks, fetchedMissing)
                        val updatedCovers = BooklistAssignmentLogic.buildPreviewCoversFromBooks(
                            bookIds = collection.bookIds,
                            booksById = combinedPool,
                            fallbackExistingCovers = collection.previewCovers,
                        )
                        val refreshedCol = cur.selectedCollection.copy(previewCovers = updatedCovers)
                        cur.copy(
                            allCachedBooks = mergedCatalog,
                            selectedCollection = refreshedCol,
                            selectedCollectionBooks = orderedBooks,
                            isLoadingCollectionBooks = false,
                        )
                    } else cur
                }
            }
        }
    }

    suspend fun loadBooksByIdsCached(bookIds: List<String>): List<Book> =
        runCatching {
            api.fetchBooksByIds(bookIds, accessToken = _uiState.value.prefs.session?.accessToken)
        }.getOrDefault(emptyList())

    fun closeCollection() {
        _uiState.update {
            it.copy(
                selectedCollection = null,
                selectedCollectionBooks = emptyList(),
                isLoadingCollectionBooks = false,
            )
        }
    }

    fun openFulfilledBook(bookId: String) {
        val pool = (_uiState.value.allCachedBooks + _uiState.value.bookmarks + _uiState.value.browseResults)
            .associateBy { it.id }
        val cached = pool[bookId]
        if (cached != null) {
            openBookDetail(cached)
            return
        }
        viewModelScope.launch {
            val fetched = runCatching { api.fetchBookById(bookId) }.getOrNull()
            if (fetched != null) {
                openBookDetail(fetched)
            } else {
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (isBn) "বইটি লোড করা যায়নি" else "Could not load book",
                    )
                }
            }
        }
    }

    fun handleWebsiteAppLink(uri: Uri) {
        val segs = uri.pathSegments.orEmpty().map { it.trim() }.filter { it.isNotEmpty() }
        val first = segs.firstOrNull()?.lowercase(Locale.ROOT).orEmpty()
        val second = segs.getOrNull(1).orEmpty()
        val qParam = runCatching { uri.getQueryParameter("q")?.trim() }.getOrNull()
        val bookQuery = runCatching { uri.getQueryParameter("book")?.trim() }.getOrNull()

        _uiState.update {
            it.copy(
                activeReader = null,
                showSpotlightSearch = false,
                selectedBook = null,
                selectedCollection = null,
            )
        }

        when {
            first in setOf("book", "books", "b") && second.isNotBlank() -> {
                openFulfilledBook(second)
            }
            first == "read" && second.isNotBlank() -> {
                val pool = (_uiState.value.allCachedBooks + _uiState.value.bookmarks + _uiState.value.browseResults)
                    .associateBy { it.id }
                val cached = pool[second]
                if (cached != null) {
                    openBookInReader(cached)
                } else {
                    viewModelScope.launch {
                        val fetched = runCatching { api.fetchBookById(second, _uiState.value.prefs.session?.accessToken) }.getOrNull()
                        if (fetched != null) {
                            openBookInReader(fetched)
                        } else {
                            val isBn = _uiState.value.prefs.lang == AppLang.BN
                            _uiState.update {
                                it.copy(snackbarMessage = if (isBn) "বইটি পাওয়া যায়নি" else "Book not found")
                            }
                        }
                    }
                }
            }
            !bookQuery.isNullOrBlank() -> {
                openFulfilledBook(bookQuery)
            }
            first in setOf("u", "user", "profile") && second.isNotBlank() -> {
                openPublicProfile(Uri.decode(second))
            }
            first in setOf("author", "authors") && second.isNotBlank() -> {
                openAuthorMiniApp(Uri.decode(second))
            }
            first in setOf("category", "categories", "niche") && second.isNotBlank() -> {
                navigateToCategory(Uri.decode(second))
            }
            first in setOf("explore", "browse", "search") -> {
                if (!qParam.isNullOrBlank()) {
                    selectTab(OpenShelfTab.BROWSE)
                    submitDatabaseSearch(qParam)
                    _uiState.update { it.copy(showSpotlightSearch = true) }
                } else {
                    openCatalogBrowse()
                }
            }
            first == "library" -> selectTab(OpenShelfTab.LIBRARY)
            first == "upload" -> selectTab(OpenShelfTab.UPLOAD)
            first in setOf("hub", "requests", "booklists") -> selectTab(OpenShelfTab.HUB)
            else -> selectTab(OpenShelfTab.HOME)
        }
    }

    fun toggleBookmark(book: Book) {
        viewModelScope.launch {
            val current = _uiState.value.bookmarks
            val exists = current.any { it.id == book.id }
            val updated = if (exists) current.filterNot { it.id == book.id } else listOf(book) + current
            store.saveBookmarks(updated, currentUserId())
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    bookmarks = updated,
                    snackbarMessage = if (exists) {
                        if (isBn) "বুকমার্ক থেকে সরানো হয়েছে" else "Removed from bookmarks"
                    } else {
                        if (isBn) "বুকমার্কে সংরক্ষিত হয়েছে" else "Saved to bookmarks"
                    },
                )
            }
            if (_uiState.value.prefs.session != null && !book.id.startsWith("local_")) {
                runCatching {
                    val sess = ensureFreshSession(forceRefresh = false)
                    if (sess != null) api.syncBookmarkToCloud(sess.userId, book.id, !exists, sess.accessToken)
                }
            }
        }
    }

    fun toggleLike(book: Book) {
        viewModelScope.launch {
            val current = _uiState.value.likedBookIds
            val willLike = !current.contains(book.id)
            val updated = if (willLike) current + book.id else current - book.id
            store.saveLikedIds(updated, currentUserId())
            _uiState.update { it.copy(likedBookIds = updated) }
            if (_uiState.value.prefs.session != null && !book.id.startsWith("local_")) {
                runCatching {
                    val sess = ensureFreshSession(forceRefresh = false)
                    if (sess != null) api.syncLikeToCloud(sess.userId, book.id, willLike, sess.accessToken)
                }
            }
        }
    }

    private suspend fun syncPendingLocalCollectionToCloud(
        tempCollection: BookCollection,
        userId: String,
        notifyOnError: Boolean = true,
    ) {
        if (!tempCollection.isLocal && !tempCollection.id.startsWith("local_")) return
        if (!syncingLocalCollectionIds.add(tempCollection.id)) return
        try {
            val createdCloud = withFreshAuth { fresh ->
                val created = api.createCloudCollection(
                    userId = fresh.userId,
                    name = tempCollection.name,
                    description = tempCollection.description,
                    kind = tempCollection.kind,
                    isPublic = tempCollection.isPublic,
                    accessToken = fresh.accessToken,
                    accentTone = tempCollection.accentTone,
                )
                val cloudBookIds = tempCollection.bookIds.filterNot { it.startsWith("local_") }.distinct()
                if (cloudBookIds.isNotEmpty()) {
                    api.replaceCloudCollectionBooks(created.id, cloudBookIds, fresh.accessToken).getOrThrow()
                }
                created.copy(
                    ownerId = fresh.userId,
                    bookIds = tempCollection.bookIds,
                    previewCovers = tempCollection.previewCovers,
                    bookCount = tempCollection.bookIds.size,
                    isLocal = false,
                )
            }

            var updatedListSnapshot: List<BookCollection> = emptyList()
            var needsExtraMetadataUpdate: BookCollection? = null
            var needsExtraBooksSync: BookCollection? = null
            var wasDeletedWhileUploading = false

            _uiState.update { state ->
                val liveTemp = state.localCollections.firstOrNull { it.id == tempCollection.id }
                if (liveTemp == null) {
                    wasDeletedWhileUploading = true
                    return@update state
                }
                val finalCol = createdCloud.copy(
                    name = liveTemp.name,
                    description = liveTemp.description,
                    accentTone = liveTemp.accentTone,
                    bookIds = liveTemp.bookIds,
                    previewCovers = liveTemp.previewCovers,
                    bookCount = liveTemp.bookIds.size,
                    isLocal = false,
                    ownerId = createdCloud.ownerId.ifBlank { userId },
                )
                if (liveTemp.name != tempCollection.name ||
                    liveTemp.description != tempCollection.description ||
                    liveTemp.accentTone != tempCollection.accentTone
                ) {
                    needsExtraMetadataUpdate = finalCol
                }
                if (liveTemp.bookIds != tempCollection.bookIds) {
                    needsExtraBooksSync = finalCol
                }
                val nextCols = state.localCollections.map { col ->
                    if (col.id == tempCollection.id) finalCol else col
                }.distinctBy { it.id }
                updatedListSnapshot = nextCols
                state.copy(
                    localCollections = nextCols,
                    selectedCollection = if (state.selectedCollection?.id == tempCollection.id) finalCol else state.selectedCollection,
                )
            }

            if (wasDeletedWhileUploading) {
                runCatching {
                    withFreshAuth { fresh -> api.deleteCloudCollection(createdCloud.id, fresh.accessToken) }
                }
                return
            }

            if (updatedListSnapshot.isNotEmpty() && currentUserId() == userId) {
                persistCollectionsToDisk(updatedListSnapshot, userId)
            }

            needsExtraMetadataUpdate?.let { modCol ->
                runCatching {
                    withFreshAuth { fresh ->
                        api.updateCloudCollection(
                            collectionId = modCol.id,
                            name = modCol.name,
                            description = modCol.description,
                            accentTone = modCol.accentTone,
                            isPublic = modCol.isPublic,
                            accessToken = fresh.accessToken,
                        ).getOrThrow()
                    }
                }.onFailure { logCloudSyncFailure("BooklistCloudUpdateAfterCreate", it) }
            }
            needsExtraBooksSync?.let { modCol ->
                val cleanIds = modCol.bookIds.filterNot { it.startsWith("local_") }.distinct()
                runCatching {
                    withFreshAuth { fresh ->
                        api.replaceCloudCollectionBooks(modCol.id, cleanIds, fresh.accessToken).getOrThrow()
                    }
                }.onFailure { logCloudSyncFailure("BooklistCloudBooksAfterCreate", it) }
            }
        } catch (e: SessionExpiredException) {
            logCloudSyncFailure("BooklistCloudCreate", e)
            if (notifyOnError) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            }
        } catch (e: Exception) {
            logCloudSyncFailure("BooklistCloudCreate", e)
            if (notifyOnError) {
                val lang = _uiState.value.prefs.lang
                val detail = HumanMessages.fromThrowable(
                    e,
                    lang,
                    "Saved locally, but cloud sync failed.",
                    "ফোনে সেভ হয়েছে, তবে ক্লাউডে সিঙ্ক করা যায়নি।",
                )
                _uiState.update { it.copy(snackbarMessage = detail) }
            }
        } finally {
            syncingLocalCollectionIds.remove(tempCollection.id)
        }
    }

    fun saveOrUpdateLocalCollection(
        existingId: String?,
        name: String,
        description: String,
        accentTone: String,
        orderedBooks: List<Book>,
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val cleanDesc = description.trim().ifBlank { null }
            val distinctBooks = orderedBooks.distinctBy { it.id }
            val bookIds = distinctBooks.map { it.id }
            val previewCovers = distinctBooks
                .mapNotNull { it.coverUrl?.takeIf(String::isNotBlank) }
                .distinct()
                .take(BooklistAssignmentLogic.MAX_PREVIEW_COVERS)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val uid = currentUserId()

            val current = _uiState.value.localCollections
            val existing = existingId?.let { id ->
                current.firstOrNull { it.id == id } ?: findEditableCloudCollection(_uiState.value, id)
            }

            if (existing != null && !existing.isLocal && !existing.id.startsWith("local_")) {
                val nextCol = existing.copy(
                    name = clean,
                    description = cleanDesc,
                    accentTone = accentTone,
                    bookIds = bookIds,
                    previewCovers = previewCovers,
                    bookCount = bookIds.size,
                )
                applyCloudCollectionUpdateToState(
                    updatedCol = nextCol,
                    orderedBooks = distinctBooks,
                    snackbar = if (isBn) "বুকলিস্ট আপডেট হয়েছে" else "Booklist updated",
                )
                try {
                    withFreshAuth { fresh ->
                        api.updateCloudCollection(
                            collectionId = existing.id,
                            name = clean,
                            description = cleanDesc,
                            accentTone = accentTone,
                            accessToken = fresh.accessToken,
                        ).getOrThrow()
                        api.replaceCloudCollectionBooks(
                            collectionId = existing.id,
                            orderedBookIds = bookIds.filterNot { it.startsWith("local_") },
                            accessToken = fresh.accessToken,
                        ).getOrThrow()
                    }
                } catch (e: SessionExpiredException) {
                    logCloudSyncFailure("BooklistCloudEdit", e)
                    applyCloudCollectionUpdateToState(existing)
                    _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
                } catch (e: Exception) {
                    logCloudSyncFailure("BooklistCloudEdit", e)
                    applyCloudCollectionUpdateToState(existing)
                    val lang = _uiState.value.prefs.lang
                    _uiState.update {
                        it.copy(
                            snackbarMessage = HumanMessages.fromThrowable(
                                e,
                                lang,
                                "Could not update booklist.",
                                "বুকলিস্ট আপডেট করা যায়নি।",
                            ),
                        )
                    }
                }
                return@launch
            }

            val targetCollection: BookCollection
            val updated = if (existing != null) {
                targetCollection = existing.copy(
                    name = clean,
                    description = cleanDesc,
                    accentTone = accentTone,
                    bookIds = bookIds,
                    previewCovers = previewCovers,
                    bookCount = bookIds.size,
                )
                current.map { col ->
                    if (col.id == existing.id) targetCollection else col
                }
            } else {
                targetCollection = BookCollection(
                    id = "local_${UUID.randomUUID()}",
                    name = clean,
                    description = cleanDesc,
                    kind = "reading_list",
                    accentTone = accentTone,
                    isPublic = false,
                    isLocal = true,
                    ownerId = uid.orEmpty(),
                    bookIds = bookIds,
                    previewCovers = previewCovers,
                    bookCount = bookIds.size,
                )
                listOf(targetCollection) + current
            }
            persistCollectionsToDisk(updated, uid)
            _uiState.update { state ->
                val activeCol = state.selectedCollection
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (activeCol?.id == existingId) {
                        updated.firstOrNull { it.id == existingId }
                    } else activeCol,
                    selectedCollectionBooks = if (activeCol?.id == existingId) distinctBooks else state.selectedCollectionBooks,
                    snackbarMessage = if (existing != null) {
                        if (isBn) "বুকলিস্ট আপডেট হয়েছে" else "Booklist updated"
                    } else {
                        if (isBn) "বুকলিস্ট তৈরি হয়েছে" else "Booklist created"
                    },
                )
            }
            if (uid != null && (targetCollection.isLocal || targetCollection.id.startsWith("local_"))) {
                syncPendingLocalCollectionToCloud(targetCollection, uid, notifyOnError = true)
            }
        }
    }

    fun onBooklistSearchQueryChanged(query: String) {
        _uiState.update { it.copy(booklistSearchQuery = query) }
        booklistSearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(booklistSearchResults = emptyList(), isBooklistSearching = false) }
            return
        }

        val stateSnap = _uiState.value
        _uiState.update { it.copy(isBooklistSearching = true) }
        booklistSearchJob = viewModelScope.launch {
            val immediate = withContext(Dispatchers.Default) {
                computeBooklistCandidatesFromState(stateSnap, trimmed, remoteCatalog = emptyList())
            }
            _uiState.update { it.copy(booklistSearchResults = immediate, isBooklistSearching = trimmed.length >= 2) }

            if (trimmed.length < 2) return@launch
            delay(180)
            val remote = runCatching {
                api.fetchBooks(query = trimmed, sort = BookSort.POPULAR, limit = 30)
            }.getOrDefault(emptyList())
            val latestSnap = _uiState.value
            val merged = withContext(Dispatchers.Default) {
                computeBooklistCandidatesFromState(latestSnap, trimmed, remote)
            }
            _uiState.update { cur ->
                cur.copy(
                    booklistSearchResults = merged,
                    isBooklistSearching = false,
                    allCachedBooks = mergeCatalogBooks(cur.allCachedBooks, remote),
                )
            }
        }
    }

    private fun computeBooklistCandidatesFromState(
        state: OpenShelfUiState,
        query: String,
        remoteCatalog: List<Book>,
    ): List<BooklistSearchCandidate> {
        val q = query.lowercase(Locale.US)
        fun Book.matchesQuery(): Boolean =
            title.lowercase(Locale.US).contains(q) ||
                author.lowercase(Locale.US).contains(q) ||
                category.lowercase(Locale.US).contains(q)

        val candidateSources = LinkedHashMap<String, MutableSet<BooklistCandidateSource>>()
        val booksById = LinkedHashMap<String, Book>()

        fun addBook(book: Book, source: BooklistCandidateSource) {
            if (!book.matchesQuery()) return
            booksById.putIfAbsent(book.id, book)
            candidateSources.getOrPut(book.id) { linkedSetOf() }.add(source)
        }

        // 1. User Reading History (highest priority)
        state.history.forEach { addBook(it, BooklistCandidateSource.HISTORY) }

        // 2. User Activities (bookmarks, likes, active progress, own uploads)
        val poolById = (
            state.allCachedBooks +
                state.trendingBooks +
                state.newestBooks +
                state.homeFeedBooks +
                state.bookmarks +
                state.history +
                state.myUploads +
                state.browseResults
            ).associateBy { it.id }
        state.bookmarks.forEach { addBook(it, BooklistCandidateSource.ACTIVITY) }
        state.myUploads.forEach { addBook(it, BooklistCandidateSource.ACTIVITY) }
        state.readingProgress.forEach { prog ->
            val match = poolById[prog.bookId] ?: Book(
                id = prog.bookId,
                title = prog.bookTitle,
                author = prog.bookAuthor,
                category = "",
                coverUrl = prog.coverUrl,
                localFilePath = prog.localFilePath,
            )
            addBook(match, BooklistCandidateSource.ACTIVITY)
        }
        state.likedBookIds.forEach { likedId ->
            poolById[likedId]?.let { addBook(it, BooklistCandidateSource.ACTIVITY) }
        }

        // 3. Full Catalog Database (cached + live query)
        (remoteCatalog + state.allCachedBooks + state.browseResults + state.trendingBooks + state.newestBooks + state.homeFeedBooks).forEach {
            addBook(it, BooklistCandidateSource.CATALOG)
        }

        return booksById.values.map { book ->
            BooklistSearchCandidate(
                book = book,
                sources = candidateSources[book.id] ?: setOf(BooklistCandidateSource.CATALOG),
            )
        }.take(40)
    }

    private fun coverLookupFromState(state: OpenShelfUiState): Map<String, String?> {
        val map = LinkedHashMap<String, String?>()
        (
            state.allCachedBooks +
                state.homeFeedBooks +
                state.bookmarks +
                state.history +
                state.myUploads +
                state.browseResults +
                state.trendingBooks +
                state.newestBooks
            ).forEach { b ->
                if (!b.coverUrl.isNullOrBlank()) {
                    map[b.id] = b.coverUrl
                }
            }
        return map
    }

    fun addBookToLocalCollection(collectionId: String, book: Book) {
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            addBookToManagedCollection(collectionId, book)
            return
        }
        viewModelScope.launch {
            val stateSnap = _uiState.value
            val lookup = coverLookupFromState(stateSnap) + (book.id to book.coverUrl)
            val updated = stateSnap.localCollections.map { col ->
                if (col.id == collectionId && !col.bookIds.contains(book.id)) {
                    BooklistAssignmentLogic.toggleBooksInCollection(col, listOf(book), lookup).first
                } else col
            }
            persistCollectionsToDisk(updated, currentUserId())
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    localCollections = updated,
                    snackbarMessage = if (isBn) "বুকলিস্টে যোগ করা হয়েছে" else "Added to booklist",
                )
            }
        }
    }

    fun toggleBookInLocalCollection(collectionId: String, book: Book) {
        toggleBooksInLocalCollection(collectionId, listOf(book))
    }

    fun toggleBooksInLocalCollection(collectionId: String, books: List<Book>) {
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            toggleBooksInManagedCollection(collectionId, books)
            return
        }
        val distinctBooks = books.distinctBy { it.id }
        if (distinctBooks.isEmpty()) return
        viewModelScope.launch {
            val stateSnap = _uiState.value
            val lookup = coverLookupFromState(stateSnap)
            var wasAdded = false
            var targetName = ""
            val updated = stateSnap.localCollections.map { col ->
                if (col.id == collectionId) {
                    targetName = col.name
                    val (nextCol, added) = BooklistAssignmentLogic.toggleBooksInCollection(col, distinctBooks, lookup)
                    wasAdded = added
                    nextCol
                } else col
            }
            persistCollectionsToDisk(updated, currentUserId())
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val removedIds = distinctBooks.map { it.id }.toSet()
            val count = distinctBooks.size
            _uiState.update { state ->
                val activeCol = state.selectedCollection
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (activeCol?.id == collectionId) {
                        updated.firstOrNull { it.id == collectionId }
                    } else activeCol,
                    selectedCollectionBooks = if (activeCol?.id == collectionId && !wasAdded) {
                        state.selectedCollectionBooks.filterNot { it.id in removedIds }
                    } else if (activeCol?.id == collectionId && wasAdded) {
                        (state.selectedCollectionBooks + distinctBooks).distinctBy { it.id }
                    } else state.selectedCollectionBooks,
                    snackbarMessage = if (wasAdded) {
                        if (count == 1) {
                            if (isBn) "\"$targetName\" বুকলিস্টে যোগ হয়েছে" else "Added to \"$targetName\""
                        } else {
                            if (isBn) "${Formatters.number(count, state.useBnDigits)}টি বই \"$targetName\"-এ যোগ হয়েছে" else "Added $count books to \"$targetName\""
                        }
                    } else {
                        if (count == 1) {
                            if (isBn) "\"$targetName\" থেকে সরানো হয়েছে" else "Removed from \"$targetName\""
                        } else {
                            if (isBn) "${Formatters.number(count, state.useBnDigits)}টি বই \"$targetName\" থেকে সরানো হয়েছে" else "Removed $count books from \"$targetName\""
                        }
                    },
                )
            }
        }
    }

    fun createBooklistAndAddBook(name: String, book: Book) {
        createBooklistAndAddBooks(name, listOf(book))
    }

    fun createBooklistAndAddBooks(name: String, books: List<Book>) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val distinctBooks = books.distinctBy { it.id }
            val existing = _uiState.value.localCollections
            val uid = currentUserId()
            val created = BookCollection(
                id = "local_${UUID.randomUUID()}",
                name = clean,
                description = null,
                kind = "reading_list",
                accentTone = "evergreen",
                isPublic = false,
                isLocal = true,
                ownerId = uid.orEmpty(),
                bookIds = distinctBooks.map { it.id },
                previewCovers = distinctBooks
                    .mapNotNull { it.coverUrl?.takeIf(String::isNotBlank) }
                    .distinct()
                    .take(BooklistAssignmentLogic.MAX_PREVIEW_COVERS),
                bookCount = distinctBooks.size,
            )
            val updated = listOf(created) + existing
            persistCollectionsToDisk(updated, uid)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val count = distinctBooks.size
            _uiState.update { state ->
                state.copy(
                    localCollections = updated,
                    snackbarMessage = when {
                        count == 0 -> if (isBn) "\"$clean\" বুকলিস্ট তৈরি হয়েছে" else "Created \"$clean\""
                        count == 1 -> if (isBn) "\"$clean\" তৈরি হয়ে বইটি যোগ হয়েছে" else "Created \"$clean\" & added book"
                        else -> if (isBn) "\"$clean\" তৈরি হয়ে ${Formatters.number(count, state.useBnDigits)}টি বই যোগ হয়েছে" else "Created \"$clean\" & added $count books"
                    },
                )
            }
            if (uid != null) {
                syncPendingLocalCollectionToCloud(created, uid, notifyOnError = true)
            }
        }
    }

    fun removeBookFromLocalCollection(collectionId: String, bookId: String) {
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            removeBookFromManagedCollection(collectionId, bookId)
            return
        }
        viewModelScope.launch {
            val stateSnap = _uiState.value
            val lookup = coverLookupFromState(stateSnap)
            val updated = stateSnap.localCollections.map { col ->
                if (col.id == collectionId) {
                    val newIds = col.bookIds.filterNot { it == bookId }
                    val updatedCovers = BooklistAssignmentLogic.buildPreviewCovers(
                        bookIds = newIds,
                        coverLookup = lookup,
                        fallbackExistingCovers = col.previewCovers,
                    )
                    col.copy(
                        bookIds = newIds,
                        bookCount = newIds.size,
                        previewCovers = updatedCovers,
                    )
                } else col
            }
            persistCollectionsToDisk(updated, currentUserId())
            _uiState.update { state ->
                val activeCol = state.selectedCollection
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (activeCol?.id == collectionId) {
                        updated.firstOrNull { it.id == collectionId }
                    } else activeCol,
                    selectedCollectionBooks = if (activeCol?.id == collectionId) {
                        state.selectedCollectionBooks.filterNot { it.id == bookId }
                    } else state.selectedCollectionBooks,
                )
            }
        }
    }

    fun deleteLocalCollection(collectionId: String) {
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            deleteManagedCollection(collectionId)
            return
        }
        viewModelScope.launch {
            val updated = _uiState.value.localCollections.filterNot { it.id == collectionId }
            persistCollectionsToDisk(updated, currentUserId())
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update { state ->
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (state.selectedCollection?.id == collectionId) null else state.selectedCollection,
                    selectedCollectionBooks = if (state.selectedCollection?.id == collectionId) emptyList() else state.selectedCollectionBooks,
                    snackbarMessage = if (isBn) "বুকলিস্ট মুছে ফেলা হয়েছে" else "Booklist deleted",
                )
            }
        }
    }

    fun reorderBooksInLocalCollection(collectionId: String, orderedBookIds: List<String>) {
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            reorderBooksInManagedCollection(collectionId, orderedBookIds)
            return
        }
        val cleanIds = orderedBookIds.distinct()
        viewModelScope.launch {
            val stateSnap = _uiState.value
            val lookup = coverLookupFromState(stateSnap)
            val updated = stateSnap.localCollections.map { col ->
                if (col.id == collectionId) {
                    val preserved = cleanIds.filter { it in col.bookIds } +
                        col.bookIds.filterNot { it in cleanIds }
                    val updatedCovers = BooklistAssignmentLogic.buildPreviewCovers(
                        bookIds = preserved,
                        coverLookup = lookup,
                        fallbackExistingCovers = col.previewCovers,
                    )
                    col.copy(
                        bookIds = preserved,
                        bookCount = preserved.size,
                        previewCovers = updatedCovers,
                    )
                } else col
            }
            persistCollectionsToDisk(updated, currentUserId())
            _uiState.update { state ->
                val activeCol = state.selectedCollection
                val updatedCol = updated.firstOrNull { it.id == collectionId }
                val reorderedSelectedBooks = if (activeCol?.id == collectionId && updatedCol != null) {
                    val byId = state.selectedCollectionBooks.associateBy { it.id }
                    updatedCol.bookIds.mapNotNull { byId[it] }
                } else {
                    state.selectedCollectionBooks
                }
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (activeCol?.id == collectionId) updatedCol else activeCol,
                    selectedCollectionBooks = reorderedSelectedBooks,
                )
            }
        }
    }

    fun renameLocalCollection(collectionId: String, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(_uiState.value, collectionId)
        if (target != null && !target.isLocal && !target.id.startsWith("local_")) {
            updateManagedCollectionMetadata(collectionId, clean)
            return
        }
        viewModelScope.launch {
            val updated = _uiState.value.localCollections.map { col ->
                if (col.id == collectionId) col.copy(name = clean) else col
            }
            persistCollectionsToDisk(updated, currentUserId())
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update { state ->
                val activeCol = state.selectedCollection
                state.copy(
                    localCollections = updated,
                    selectedCollection = if (activeCol?.id == collectionId) {
                        updated.firstOrNull { it.id == collectionId }
                    } else activeCol,
                    snackbarMessage = if (isBn) "বুকলিস্টের নাম আপডেট হয়েছে" else "Booklist renamed",
                )
            }
        }
    }

    fun isCollectionEditableByUser(collection: BookCollection): Boolean {
        if (collection.isLocal || collection.id.startsWith("local_")) return true
        if (collection.id.startsWith("col_author_")) return false
        val uid = currentUserId() ?: return false
        val isAdmin = _uiState.value.userProfile?.isAdminOrMod == true
        return isAdmin || (!collection.ownerId.isNullOrBlank() && collection.ownerId == uid)
    }

    private fun isLocalOnlyCollection(state: OpenShelfUiState, collectionId: String): Boolean {
        if (collectionId.startsWith("local_")) return true
        val matched = state.localCollections.firstOrNull { it.id == collectionId } ?: return false
        return matched.isLocal
    }

    private fun findEditableCloudCollection(state: OpenShelfUiState, collectionId: String): BookCollection? {
        val candidate = state.selectedCollection?.takeIf { it.id == collectionId && !it.isLocal && !it.id.startsWith("local_") }
            ?: state.localCollections.firstOrNull { it.id == collectionId && !it.isLocal && !it.id.startsWith("local_") }
            ?: state.publicCollections.firstOrNull { it.id == collectionId }
            ?: state.savedPublicCollections.firstOrNull { it.id == collectionId }
            ?: state.publicProfileCollections.firstOrNull { it.id == collectionId }
            ?: return null
        return candidate.takeIf { isCollectionEditableByUser(it) }
    }

    private fun applyCloudCollectionUpdateToState(
        updatedCol: BookCollection,
        orderedBooks: List<Book>? = null,
        snackbar: String? = null,
    ) {
        var persistedLocalCols: List<BookCollection>? = null
        _uiState.update { state ->
            fun List<BookCollection>.replaceMatch() = map { if (it.id == updatedCol.id) updatedCol else it }
            val nextLocalCollections = state.localCollections.replaceMatch()
            if (nextLocalCollections != state.localCollections) {
                persistedLocalCols = nextLocalCollections
            }
            val nextSelected = if (state.selectedCollection?.id == updatedCol.id) updatedCol else state.selectedCollection
            val nextSelectedBooks = if (state.selectedCollection?.id == updatedCol.id) {
                orderedBooks ?: run {
                    val byId = (state.selectedCollectionBooks + state.myUploads + state.allCachedBooks + state.bookmarks)
                        .associateBy { it.id }
                    updatedCol.bookIds.mapNotNull { byId[it] }
                }
            } else {
                state.selectedCollectionBooks
            }
            state.copy(
                localCollections = nextLocalCollections,
                publicCollections = state.publicCollections.replaceMatch(),
                savedPublicCollections = state.savedPublicCollections.replaceMatch(),
                publicProfileCollections = state.publicProfileCollections.replaceMatch(),
                activeAuthorMiniAppCollections = state.activeAuthorMiniAppCollections.replaceMatch(),
                selectedCollection = nextSelected,
                selectedCollectionBooks = nextSelectedBooks,
                snackbarMessage = snackbar ?: state.snackbarMessage,
            )
        }
        persistedLocalCols?.let { colsToSave ->
            val uid = currentUserId()
            viewModelScope.launch { persistCollectionsToDisk(colsToSave, uid) }
        }
    }

    fun addBookToManagedCollection(collectionId: String, book: Book) {
        val stateSnap = _uiState.value
        val existing = stateSnap.localCollections.firstOrNull { it.id == collectionId }
            ?: findEditableCloudCollection(stateSnap, collectionId)
        if (existing != null && existing.bookIds.contains(book.id)) {
            val isBn = stateSnap.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    snackbarMessage = if (isBn) "\"${existing.name}\"-এ বইটি ইতিমধ্যেই আছে" else "Already in \"${existing.name}\"",
                )
            }
            return
        }
        toggleBooksInManagedCollection(collectionId, listOf(book))
    }

    fun toggleBooksInManagedCollection(collectionId: String, books: List<Book>) {
        val stateSnap = _uiState.value
        if (isLocalOnlyCollection(stateSnap, collectionId)) {
            toggleBooksInLocalCollection(collectionId, books)
            return
        }
        val targetCol = findEditableCloudCollection(stateSnap, collectionId) ?: return
        val distinctBooks = books.distinctBy { it.id }
        if (distinctBooks.isEmpty()) return

        viewModelScope.launch {
            val lookup = coverLookupFromState(stateSnap)
            val (nextCol, wasAdded) = BooklistAssignmentLogic.toggleBooksInCollection(targetCol, distinctBooks, lookup)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val count = distinctBooks.size
            val removedIds = distinctBooks.map { it.id }.toSet()
            val optimisticBooks = if (stateSnap.selectedCollection?.id == collectionId) {
                if (wasAdded) (stateSnap.selectedCollectionBooks + distinctBooks).distinctBy { it.id }
                else stateSnap.selectedCollectionBooks.filterNot { it.id in removedIds }
            } else null

            applyCloudCollectionUpdateToState(nextCol, optimisticBooks)
            try {
                withFreshAuth { fresh ->
                    if (wasAdded) {
                        distinctBooks.forEach { b ->
                            api.addBookToCloudCollection(collectionId, b.id, fresh.accessToken)
                        }
                    } else {
                        distinctBooks.forEach { b ->
                            api.removeBookFromCloudCollection(collectionId, b.id, fresh.accessToken)
                        }
                    }
                }
                val msg = if (wasAdded) {
                    if (count == 1) {
                        if (isBn) "\"${targetCol.name}\" বুকলিস্টে যোগ হয়েছে" else "Added to \"${targetCol.name}\""
                    } else {
                        if (isBn) "${Formatters.number(count, _uiState.value.useBnDigits)}টি বই যোগ হয়েছে" else "Added $count books"
                    }
                } else {
                    if (count == 1) {
                        if (isBn) "\"${targetCol.name}\" থেকে সরানো হয়েছে" else "Removed from \"${targetCol.name}\""
                    } else {
                        if (isBn) "${Formatters.number(count, _uiState.value.useBnDigits)}টি বই সরানো হয়েছে" else "Removed $count books"
                    }
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
            } catch (e: SessionExpiredException) {
                logCloudSyncFailure("BooklistCloudToggleBooks", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                logCloudSyncFailure("BooklistCloudToggleBooks", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not update booklist.", "বুকলিস্ট আপডেট করা যায়নি।"))
                }
            }
        }
    }

    fun addBooksToManagedCollections(collectionIds: Set<String>, books: List<Book>) {
        val distinctBooks = books.distinctBy { it.id }
        if (collectionIds.isEmpty() || distinctBooks.isEmpty()) return
        viewModelScope.launch {
            val stateSnap = _uiState.value
            val lookup = coverLookupFromState(stateSnap) + distinctBooks.associate { it.id to it.coverUrl }
            val isBn = stateSnap.prefs.lang == AppLang.BN
            val uid = currentUserId()

            val localTargetIds = mutableSetOf<String>()
            val cloudUpdates = mutableListOf<Triple<BookCollection, BookCollection, List<String>>>()

            for (colId in collectionIds) {
                if (isLocalOnlyCollection(stateSnap, colId)) {
                    localTargetIds.add(colId)
                } else {
                    val existing = findEditableCloudCollection(stateSnap, colId) ?: continue
                    val nextCol = BooklistAssignmentLogic.addBooksToCollection(existing, distinctBooks, lookup)
                    val newIds = distinctBooks.map { it.id }.filterNot { it in existing.bookIds }
                    cloudUpdates.add(Triple(existing, nextCol, newIds))
                }
            }

            if (localTargetIds.isNotEmpty()) {
                val updatedLocals = _uiState.value.localCollections.map { col ->
                    if (col.id in localTargetIds) {
                        BooklistAssignmentLogic.addBooksToCollection(col, distinctBooks, lookup)
                    } else col
                }
                persistCollectionsToDisk(updatedLocals, uid)
                _uiState.update { cur ->
                    val activeCol = cur.selectedCollection
                    val updatedActive = activeCol?.takeIf { it.id in localTargetIds }?.let { ac ->
                        updatedLocals.firstOrNull { it.id == ac.id }
                    } ?: activeCol
                    val updatedActiveBooks = if (activeCol != null && activeCol.id in localTargetIds) {
                        (cur.selectedCollectionBooks + distinctBooks).distinctBy { it.id }
                    } else cur.selectedCollectionBooks
                    cur.copy(
                        localCollections = updatedLocals,
                        selectedCollection = updatedActive,
                        selectedCollectionBooks = updatedActiveBooks,
                        allCachedBooks = mergeCatalogBooks(cur.allCachedBooks, distinctBooks),
                    )
                }
            }

            if (cloudUpdates.isNotEmpty()) {
                cloudUpdates.forEach { (_, nextCol, _) ->
                    val curSnap = _uiState.value
                    val optimisticBooks = if (curSnap.selectedCollection?.id == nextCol.id) {
                        (curSnap.selectedCollectionBooks + distinctBooks).distinctBy { it.id }
                    } else null
                    applyCloudCollectionUpdateToState(nextCol, optimisticBooks)
                }
                try {
                    withFreshAuth { fresh ->
                        coroutineScope {
                            cloudUpdates.flatMap { (existing, _, newIds) ->
                                newIds.map { bookId ->
                                    async {
                                        api.addBookToCloudCollection(existing.id, bookId, fresh.accessToken)
                                    }
                                }
                            }.awaitAll()
                        }
                    }
                } catch (e: SessionExpiredException) {
                    logCloudSyncFailure("BooklistCloudBatchAdd", e)
                    cloudUpdates.forEach { (existing, _, _) ->
                        applyCloudCollectionUpdateToState(existing)
                    }
                    _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
                    return@launch
                } catch (e: Exception) {
                    logCloudSyncFailure("BooklistCloudBatchAdd", e)
                    cloudUpdates.forEach { (existing, _, _) ->
                        applyCloudCollectionUpdateToState(existing)
                    }
                    val lang = _uiState.value.prefs.lang
                    _uiState.update {
                        it.copy(
                            snackbarMessage = HumanMessages.fromThrowable(
                                e,
                                lang,
                                "Could not add books to booklist.",
                                "বুকলিস্টে বই যোগ করা যায়নি।",
                            ),
                        )
                    }
                    return@launch
                }
            }

            val totalLists = localTargetIds.size + cloudUpdates.size
            if (totalLists > 0) {
                val count = distinctBooks.size
                val singleName = if (totalLists == 1) {
                    val onlyId = localTargetIds.firstOrNull() ?: cloudUpdates.first().first.name
                    val resolvedName = _uiState.value.localCollections.firstOrNull { it.id == onlyId }?.name
                        ?: cloudUpdates.firstOrNull()?.first?.name
                        ?: ""
                    resolvedName
                } else ""
                val msg = if (totalLists == 1 && singleName.isNotEmpty()) {
                    if (count == 1) {
                        if (isBn) "\"$singleName\" বুকলিস্টে যোগ হয়েছে" else "Added to \"$singleName\""
                    } else {
                        if (isBn) "${Formatters.number(count, _uiState.value.useBnDigits)}টি বই \"$singleName\"-এ যোগ হয়েছে" else "Added $count books to \"$singleName\""
                    }
                } else {
                    if (isBn) {
                        "${Formatters.number(count, _uiState.value.useBnDigits)}টি বই ${Formatters.number(totalLists, _uiState.value.useBnDigits)}টি বুকলিস্টে যোগ হয়েছে"
                    } else {
                        "Added $count book${if (count == 1) "" else "s"} to $totalLists booklists"
                    }
                }
                _uiState.update {
                    it.copy(
                        allCachedBooks = mergeCatalogBooks(it.allCachedBooks, distinctBooks),
                        snackbarMessage = msg,
                    )
                }
            }
        }
    }

    fun removeBooksFromManagedCollection(collectionId: String, bookIds: Set<String>) {
        if (bookIds.isEmpty()) return
        val stateSnap = _uiState.value
        val lookup = coverLookupFromState(stateSnap)
        val isBn = stateSnap.prefs.lang == AppLang.BN
        val count = bookIds.size

        if (isLocalOnlyCollection(stateSnap, collectionId)) {
            viewModelScope.launch {
                var targetName = ""
                val updated = _uiState.value.localCollections.map { col ->
                    if (col.id == collectionId) {
                        targetName = col.name
                        BooklistAssignmentLogic.removeBooksFromCollection(col, bookIds, lookup)
                    } else col
                }
                persistCollectionsToDisk(updated, currentUserId())
                _uiState.update { state ->
                    val activeCol = state.selectedCollection
                    val msg = if (count == 1) {
                        if (isBn) "\"$targetName\" থেকে সরানো হয়েছে" else "Removed from \"$targetName\""
                    } else {
                        if (isBn) "${Formatters.number(count, state.useBnDigits)}টি বই \"$targetName\" থেকে সরানো হয়েছে" else "Removed $count books from \"$targetName\""
                    }
                    state.copy(
                        localCollections = updated,
                        selectedCollection = if (activeCol?.id == collectionId) {
                            updated.firstOrNull { it.id == collectionId }
                        } else activeCol,
                        selectedCollectionBooks = if (activeCol?.id == collectionId) {
                            state.selectedCollectionBooks.filterNot { it.id in bookIds }
                        } else state.selectedCollectionBooks,
                        snackbarMessage = msg,
                    )
                }
            }
            return
        }

        val targetCol = findEditableCloudCollection(stateSnap, collectionId) ?: return
        viewModelScope.launch {
            val nextCol = BooklistAssignmentLogic.removeBooksFromCollection(targetCol, bookIds, lookup)
            val optimisticBooks = if (stateSnap.selectedCollection?.id == collectionId) {
                stateSnap.selectedCollectionBooks.filterNot { it.id in bookIds }
            } else null
            applyCloudCollectionUpdateToState(nextCol, optimisticBooks)
            try {
                withFreshAuth { fresh ->
                    if (bookIds.size > 3 && nextCol.bookIds.none { it.startsWith("local_") }) {
                        api.replaceCloudCollectionBooks(collectionId, nextCol.bookIds, fresh.accessToken).getOrThrow()
                    } else {
                        coroutineScope {
                            bookIds.map { bid ->
                                async {
                                    api.removeBookFromCloudCollection(collectionId, bid, fresh.accessToken)
                                }
                            }.awaitAll()
                        }
                    }
                }
                val msg = if (count == 1) {
                    if (isBn) "বইটি লিস্ট থেকে সরানো হয়েছে" else "Removed from booklist"
                } else {
                    if (isBn) "${Formatters.number(count, _uiState.value.useBnDigits)}টি বই লিস্ট থেকে সরানো হয়েছে" else "Removed $count books from \"${targetCol.name}\""
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
            } catch (e: SessionExpiredException) {
                logCloudSyncFailure("BooklistCloudBatchRemove", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                logCloudSyncFailure("BooklistCloudBatchRemove", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not remove books.", "বইগুলো সরানো যায়নি।"))
                }
            }
        }
    }

    fun removeBookFromManagedCollection(collectionId: String, bookId: String) {
        removeBooksFromManagedCollection(collectionId, setOf(bookId))
    }

    fun reorderBooksInManagedCollection(collectionId: String, orderedBookIds: List<String>) {
        val stateSnap = _uiState.value
        if (isLocalOnlyCollection(stateSnap, collectionId)) {
            reorderBooksInLocalCollection(collectionId, orderedBookIds)
            return
        }
        val targetCol = findEditableCloudCollection(stateSnap, collectionId) ?: return
        val cleanIds = orderedBookIds.distinct()
        val preserved = cleanIds.filter { it in targetCol.bookIds } + targetCol.bookIds.filterNot { it in cleanIds }
        viewModelScope.launch {
            val lookup = coverLookupFromState(stateSnap)
            val nextCol = targetCol.copy(
                bookIds = preserved,
                bookCount = preserved.size,
                previewCovers = BooklistAssignmentLogic.buildPreviewCovers(preserved, lookup, targetCol.previewCovers),
            )
            val byId = stateSnap.selectedCollectionBooks.associateBy { it.id }
            val reorderedBooks = if (stateSnap.selectedCollection?.id == collectionId) {
                preserved.mapNotNull { byId[it] }
            } else null
            applyCloudCollectionUpdateToState(nextCol, reorderedBooks)
            try {
                withFreshAuth { fresh ->
                    api.replaceCloudCollectionBooks(collectionId, preserved, fresh.accessToken).getOrThrow()
                }
            } catch (e: SessionExpiredException) {
                logCloudSyncFailure("BooklistCloudReorder", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                logCloudSyncFailure("BooklistCloudReorder", e)
                applyCloudCollectionUpdateToState(targetCol, stateSnap.selectedCollectionBooks)
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not reorder booklist.", "বুকলিস্ট সাজানো যায়নি।"))
                }
            }
        }
    }

    fun updateManagedCollectionMetadata(
        collectionId: String,
        newName: String,
        newDescription: String? = null,
        newAccentTone: String? = null,
    ) {
        val cleanName = newName.trim()
        if (cleanName.isEmpty()) return
        val cleanDesc = newDescription?.trim()?.ifBlank { null }
        val stateSnap = _uiState.value
        val isBn = stateSnap.prefs.lang == AppLang.BN

        if (isLocalOnlyCollection(stateSnap, collectionId)) {
            viewModelScope.launch {
                val updated = _uiState.value.localCollections.map { col ->
                    if (col.id == collectionId) {
                        col.copy(
                            name = cleanName,
                            description = if (newDescription != null) cleanDesc else col.description,
                            accentTone = newAccentTone?.takeIf { it.isNotBlank() } ?: col.accentTone,
                        )
                    } else col
                }
                persistCollectionsToDisk(updated, currentUserId())
                _uiState.update { state ->
                    val activeCol = state.selectedCollection
                    state.copy(
                        localCollections = updated,
                        selectedCollection = if (activeCol?.id == collectionId) {
                            updated.firstOrNull { it.id == collectionId }
                        } else activeCol,
                        snackbarMessage = if (isBn) "বুকলিস্টের তথ্য আপডেট হয়েছে" else "Booklist updated",
                    )
                }
            }
            return
        }

        val targetCol = findEditableCloudCollection(stateSnap, collectionId) ?: return
        viewModelScope.launch {
            val nextCol = targetCol.copy(
                name = cleanName,
                description = if (newDescription != null) cleanDesc else targetCol.description,
                accentTone = newAccentTone?.takeIf { it.isNotBlank() } ?: targetCol.accentTone,
            )
            applyCloudCollectionUpdateToState(nextCol)
            try {
                withFreshAuth { fresh ->
                    api.updateCloudCollection(
                        collectionId = collectionId,
                        name = cleanName,
                        description = if (newDescription != null) cleanDesc else targetCol.description,
                        accentTone = newAccentTone?.takeIf { it.isNotBlank() } ?: targetCol.accentTone,
                        accessToken = fresh.accessToken,
                    ).getOrThrow()
                }
                _uiState.update {
                    it.copy(snackbarMessage = if (isBn) "বুকলিস্টের তথ্য আপডেট হয়েছে" else "Booklist updated")
                }
            } catch (e: SessionExpiredException) {
                logCloudSyncFailure("BooklistCloudUpdateMeta", e)
                applyCloudCollectionUpdateToState(targetCol)
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                logCloudSyncFailure("BooklistCloudUpdateMeta", e)
                applyCloudCollectionUpdateToState(targetCol)
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not update booklist.", "বুকলিস্ট আপডেট করা যায়নি।"))
                }
            }
        }
    }

    fun deleteManagedCollection(collectionId: String) {
        val stateSnap = _uiState.value
        if (isLocalOnlyCollection(stateSnap, collectionId)) {
            deleteLocalCollection(collectionId)
            return
        }
        val targetCol = findEditableCloudCollection(stateSnap, collectionId) ?: return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh ->
                    api.deleteCloudCollection(collectionId, fresh.accessToken)
                }
                var updatedLocalCols: List<BookCollection>? = null
                _uiState.update { state ->
                    val nextLocal = state.localCollections.filterNot { it.id == collectionId }
                    if (nextLocal != state.localCollections) {
                        updatedLocalCols = nextLocal
                    }
                    state.copy(
                        localCollections = nextLocal,
                        publicCollections = state.publicCollections.filterNot { it.id == collectionId },
                        savedPublicCollections = state.savedPublicCollections.filterNot { it.id == collectionId },
                        publicProfileCollections = state.publicProfileCollections.filterNot { it.id == collectionId },
                        activeAuthorMiniAppCollections = state.activeAuthorMiniAppCollections.filterNot { it.id == collectionId },
                        selectedCollection = if (state.selectedCollection?.id == collectionId) null else state.selectedCollection,
                        selectedCollectionBooks = if (state.selectedCollection?.id == collectionId) emptyList() else state.selectedCollectionBooks,
                        snackbarMessage = if (isBn) "বুকলিস্ট মুছে ফেলা হয়েছে" else "Booklist deleted",
                    )
                }
                updatedLocalCols?.let { cols ->
                    persistCollectionsToDisk(cols, currentUserId())
                }
            } catch (e: SessionExpiredException) {
                logCloudSyncFailure("BooklistCloudDelete", e)
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                logCloudSyncFailure("BooklistCloudDelete", e)
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not delete booklist.", "বুকলিস্ট মুছে ফেলা যায়নি।"))
                }
            }
        }
    }

    fun duplicatePublicCollectionToPersonal(source: BookCollection, loadedBooks: List<Book>) {
        viewModelScope.launch {
            val orderedBooks = if (loadedBooks.isNotEmpty()) loadedBooks.distinctBy { it.id } else emptyList()
            val bookIds = if (orderedBooks.isNotEmpty()) {
                (orderedBooks.map { it.id } + source.bookIds).distinct()
            } else {
                source.bookIds.distinct()
            }
            val lookup = coverLookupFromState(_uiState.value) + orderedBooks.associate { it.id to it.coverUrl }
            val covers = BooklistAssignmentLogic.buildPreviewCovers(bookIds, lookup, source.previewCovers)
            val uid = currentUserId()
            val created = BookCollection(
                id = "local_${UUID.randomUUID()}",
                name = source.name,
                description = source.description,
                kind = "reading_list",
                authorFocus = source.authorFocus,
                accentTone = source.accentTone,
                isPublic = false,
                isLocal = true,
                ownerId = uid.orEmpty(),
                bookIds = bookIds,
                previewCovers = covers,
                bookCount = bookIds.size,
            )
            val updated = listOf(created) + _uiState.value.localCollections
            persistCollectionsToDisk(updated, uid)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update { state ->
                state.copy(
                    localCollections = updated,
                    selectedCollection = created,
                    selectedCollectionBooks = orderedBooks,
                    snackbarMessage = if (isBn) {
                        "\"${created.name}\"-এর কপি তৈরি হয়েছে — এখন বই যোগ, বাদ ও সাজাতে পারবেন"
                    } else {
                        "Editable copy saved — you can now add, remove & reorder books"
                    },
                )
            }
            if (uid != null) {
                syncPendingLocalCollectionToCloud(created, uid, notifyOnError = true)
            }
        }
    }

    fun quickEditUploadedBook(
        book: Book,
        newTitle: String,
        newAuthor: String,
        newCategory: String,
        newDescription: String,
        newLanguage: String,
    ) {
        val cleanTitle = newTitle.trim()
        val cleanAuthor = newAuthor.trim()
        if (cleanTitle.isEmpty() || cleanAuthor.isEmpty()) return
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                val updatedRemote = withFreshAuth { fresh ->
                    api.updateBookMetadata(
                        bookId = book.id,
                        title = cleanTitle,
                        author = cleanAuthor,
                        category = newCategory.trim().ifBlank { book.category },
                        description = newDescription.trim().ifBlank { null },
                        language = newLanguage.trim().ifBlank { book.language },
                        accessToken = fresh.accessToken,
                    ).getOrThrow()
                }
                val updatedBook = (updatedRemote ?: book).copy(
                    title = cleanTitle,
                    author = cleanAuthor,
                    category = newCategory.trim().ifBlank { book.category },
                    description = newDescription.trim().ifBlank { null },
                    language = newLanguage.trim().ifBlank { book.language },
                    localFilePath = book.localFilePath ?: updatedRemote?.localFilePath,
                )
                _uiState.update { state ->
                    fun List<Book>.patchList() = map { if (it.id == book.id) updatedBook else it }
                    state.copy(
                        myUploads = state.myUploads.patchList(),
                        allCachedBooks = state.allCachedBooks.patchList(),
                        trendingBooks = state.trendingBooks.patchList(),
                        newestBooks = state.newestBooks.patchList(),
                        browseResults = state.browseResults.patchList(),
                        bookmarks = state.bookmarks.patchList(),
                        selectedCollectionBooks = state.selectedCollectionBooks.patchList(),
                        selectedBook = if (state.selectedBook?.id == book.id) updatedBook else state.selectedBook,
                        snackbarMessage = if (isBn) "বইয়ের তথ্য আপডেট হয়েছে" else "Book updated",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Could not update book details.", "বইয়ের তথ্য আপডেট করা যায়নি।"))
                }
            }
        }
    }

    // --- Customizable Author Profile Mini-App ---

    fun showcaseKeyForAuthor(authorName: String): String =
        "author_${authorName.trim().lowercase(Locale.US)}"

    fun openAuthorMiniApp(authorName: String, forceRefresh: Boolean = false) {
        val cleanName = authorName.trim()
        if (cleanName.isEmpty()) return
        val state = _uiState.value
        val norm = cleanName.lowercase(Locale.US)
        val cachedMatches = (state.allCachedBooks + state.myUploads + state.bookmarks + state.browseResults)
            .distinctBy { it.id }
            .filter { it.author.trim().lowercase(Locale.US) == norm || it.author.trim().lowercase(Locale.US).contains(norm) }
        val freshAuthorCache = if (!forceRefresh) {
            authorMiniAppCache[norm]?.takeIf { System.currentTimeMillis() - it.cachedAtMs <= 5 * 60 * 1000L }
        } else null
        val initialAuthorBooks = if (freshAuthorCache != null) {
            (freshAuthorCache.books + cachedMatches).distinctBy { it.id }
        } else {
            cachedMatches
        }
        val initialBookIds = initialAuthorBooks.map { it.id }.toSet()
        val matchingCols = BooklistAssignmentLogic.filterAuthorCollections(
            publicCollections = state.publicCollections,
            localCollections = state.localCollections,
            authorName = cleanName,
            authorBookIds = initialBookIds,
        )
        _uiState.update {
            it.copy(
                activeAuthorMiniApp = cleanName,
                activeAuthorMiniAppBooks = initialAuthorBooks,
                activeAuthorMiniAppCollections = matchingCols,
                activeAuthorMiniAppTab = 0,
                isLoadingAuthorMiniApp = freshAuthorCache == null,
            )
        }
        if (freshAuthorCache != null) return
        viewModelScope.launch {
            val remoteBooks = runCatching {
                api.fetchBooks(author = cleanName, sort = BookSort.POPULAR, limit = 40)
            }.getOrDefault(emptyList())
            val queryFallback = if (remoteBooks.isEmpty()) {
                runCatching {
                    api.fetchBooks(query = cleanName, sort = BookSort.POPULAR, limit = 24)
                        .filter { it.author.trim().lowercase(Locale.US).contains(norm) }
                }.getOrDefault(emptyList())
            } else emptyList()

            val mergedBooks = (remoteBooks + queryFallback + cachedMatches).distinctBy { it.id }
            authorMiniAppCache[norm] = CachedAuthorMiniApp(mergedBooks, System.currentTimeMillis())
            val mergedBookIds = mergedBooks.map { it.id }.toSet()
            val refreshedCols = BooklistAssignmentLogic.filterAuthorCollections(
                publicCollections = _uiState.value.publicCollections,
                localCollections = _uiState.value.localCollections,
                authorName = cleanName,
                authorBookIds = mergedBookIds,
            )
            _uiState.update { cur ->
                if (cur.activeAuthorMiniApp == cleanName) {
                    cur.copy(
                        activeAuthorMiniAppBooks = mergedBooks,
                        activeAuthorMiniAppCollections = refreshedCols,
                        allCachedBooks = mergeCatalogBooks(cur.allCachedBooks, mergedBooks),
                        isLoadingAuthorMiniApp = false,
                    )
                } else cur
            }
        }
    }

    fun closeAuthorMiniApp() {
        _uiState.update {
            it.copy(
                activeAuthorMiniApp = null,
                activeAuthorMiniAppBooks = emptyList(),
                activeAuthorMiniAppCollections = emptyList(),
                isLoadingAuthorMiniApp = false,
            )
        }
    }

    fun selectAuthorMiniAppTab(tab: Int) {
        _uiState.update { it.copy(activeAuthorMiniAppTab = tab.coerceIn(0, 3)) }
    }

    fun saveShowcasePrefs(key: String, prefs: AuthorShowcasePrefs) {
        viewModelScope.launch {
            val updated = _uiState.value.showcasePrefsMap.toMutableMap().apply {
                put(key, prefs.copy(top10BookIds = prefs.top10BookIds.distinct().take(10)))
            }
            store.saveShowcasePrefsMap(updated)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    showcasePrefsMap = updated,
                    snackbarMessage = if (isBn) "প্রোফাইল সাজানো সংরক্ষিত হয়েছে" else "Mini-app showcase updated",
                )
            }
        }
    }

    fun toggleSavePublicCollection(col: BookCollection) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val currentlySaved = col.iSaved || _uiState.value.savedPublicCollections.any { it.id == col.id }
            try {
                val (nowSaved, newCount) = withFreshAuth { fresh ->
                    api.toggleCollectionSave(
                        collectionId = col.id,
                        userId = fresh.userId,
                        currentlySaved = currentlySaved,
                        accessToken = fresh.accessToken,
                    )
                }
                fun patchCol(c: BookCollection): BookCollection {
                    if (c.id != col.id) return c
                    val resolvedCount = newCount ?: if (nowSaved) c.saveCount + 1 else (c.saveCount - 1).coerceAtLeast(0)
                    return c.copy(iSaved = nowSaved, saveCount = resolvedCount)
                }
                _uiState.update { state ->
                    val nextSaved = if (nowSaved) {
                        val patched = patchCol(col)
                        (listOf(patched) + state.savedPublicCollections.filterNot { it.id == col.id })
                    } else {
                        state.savedPublicCollections.filterNot { it.id == col.id }
                    }
                    state.copy(
                        savedPublicCollections = nextSaved,
                        publicCollections = state.publicCollections.map(::patchCol),
                        publicProfileCollections = state.publicProfileCollections.map(::patchCol),
                        selectedCollection = state.selectedCollection?.let(::patchCol),
                        snackbarMessage = if (nowSaved) {
                            if (isBn) "বুকলিস্ট সেভ করা হয়েছে" else "Booklist saved"
                        } else {
                            if (isBn) "সেভ তালিকা থেকে সরানো হয়েছে" else "Removed from saved booklists"
                        },
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update booklist save.", "বুকলিস্ট সেভ আপডেট করা যায়নি।"))
                }
            }
        }
    }

    fun toggleAuthorFollow(authorName: String) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val key = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
        if (key.isEmpty()) return
        val wasFollowing = key in _uiState.value.followedAuthors
        val nowFollow = !wasFollowing
        val nowNotify = if (nowFollow) key in _uiState.value.notifiedAuthors else false
        _uiState.update { state ->
            state.copy(
                followedAuthors = if (nowFollow) state.followedAuthors + key else state.followedAuthors - key,
                notifiedAuthors = if (nowFollow) state.notifiedAuthors else state.notifiedAuthors - key,
            )
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh ->
                    api.toggleAuthorFollowDB(
                        userId = fresh.userId,
                        authorName = authorName,
                        follow = nowFollow,
                        notifyNewBooks = nowNotify,
                        accessToken = fresh.accessToken,
                    )
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (nowFollow) {
                            if (isBn) "${authorName.trim()} অনুসরণ করছেন" else "Following ${authorName.trim()}"
                        } else {
                            if (isBn) "${authorName.trim()}-কে আনফলো করেছেন" else "Unfollowed ${authorName.trim()}"
                        },
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        followedAuthors = if (wasFollowing) state.followedAuthors + key else state.followedAuthors - key,
                    )
                }
            }
        }
    }

    fun toggleAuthorNotify(authorName: String) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val key = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
        if (key.isEmpty()) return
        val wasNotified = key in _uiState.value.notifiedAuthors
        val nowNotify = !wasNotified
        _uiState.update { state ->
            state.copy(
                followedAuthors = state.followedAuthors + key,
                notifiedAuthors = if (nowNotify) state.notifiedAuthors + key else state.notifiedAuthors - key,
            )
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh ->
                    api.toggleAuthorNotifyDB(
                        userId = fresh.userId,
                        authorName = authorName,
                        notifyNewBooks = nowNotify,
                        accessToken = fresh.accessToken,
                    )
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (nowNotify) {
                            if (isBn) "নতুন বই এলে নোটিফিকেশন পাবেন" else "Release alerts turned on"
                        } else {
                            if (isBn) "নতুন বইয়ের নোটিফিকেশন বন্ধ হয়েছে" else "Release alerts turned off"
                        },
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        notifiedAuthors = if (wasNotified) state.notifiedAuthors + key else state.notifiedAuthors - key,
                    )
                }
            }
        }
    }

    fun saveAuthorBioAndPhoto(authorName: String, avatarUrl: String?, bio: String?) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                val saved = withFreshAuth { fresh ->
                    api.saveAuthorMeta(
                        authorName = authorName,
                        avatarUrl = avatarUrl,
                        bio = bio,
                        accessToken = fresh.accessToken,
                    )
                }
                val normKey = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
                authorMiniAppCache.remove(normKey)
                _uiState.update { state ->
                    val updatedRemote = if (state.remoteAuthors.any { BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normKey }) {
                        state.remoteAuthors.map {
                            if (BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normKey) {
                                it.copy(avatarUrl = saved.avatarUrl ?: it.avatarUrl, bio = saved.bio)
                            } else it
                        }
                    } else {
                        listOf(saved) + state.remoteAuthors
                    }
                    val updatedCreated = state.createdAuthors.map {
                        if (BookArchiveMetaCodec.normalizeAuthorKey(it.name) == normKey) {
                            it.copy(avatarUrl = saved.avatarUrl ?: it.avatarUrl, bio = saved.bio)
                        } else it
                    }
                    state.copy(
                        remoteAuthors = updatedRemote,
                        createdAuthors = updatedCreated,
                        snackbarMessage = if (isBn) "লেখকের তথ্য সংরক্ষিত হয়েছে" else "Author profile updated",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't save author info.", "লেখকের তথ্য সংরক্ষণ করা যায়নি।"))
                }
            }
        }
    }

    // --- Native PDF Reader Opening & Progress ---

    private fun clearCachedTicketsForBook(bookId: String) {
        val uid = _uiState.value.prefs.session?.userId.orEmpty()
        if (uid.isNotBlank()) {
            cachedPdfTickets.remove("$uid:$bookId:read")
            cachedPdfTickets.remove("$uid:$bookId:download")
        }
    }

    private suspend fun forceRefreshReadTicket(bookId: String): PdfTicket {
        clearCachedTicketsForBook(bookId)
        val freshTicket = withFreshAuth { fresh ->
            try {
                api.requestPdfTicket(bookId, "read", fresh.accessToken)
            } catch (e: OpenShelfApiException) {
                if (e.statusCode in 500..599 || e.statusCode == 404 || e.statusCode == 410) {
                    api.requestPdfTicket(bookId, "download", fresh.accessToken)
                } else {
                    throw e
                }
            }
        }
        val finalUid = _uiState.value.prefs.session?.userId.orEmpty()
        if (finalUid.isNotBlank()) {
            cachedPdfTickets["$finalUid:$bookId:${freshTicket.scope}"] =
                CachedPdfTicket(freshTicket, System.currentTimeMillis() / 1000L)
        }
        return freshTicket
    }

    suspend fun retryPdfDescriptorForSession(session: ActiveReaderSession): OpenedPdfDescriptor {
        if (session.localPdfFile != null) {
            return openPdfDescriptorForSession(session)
        }
        clearCachedTicketsForBook(session.book.id)
        val freshToken = _uiState.value.prefs.session?.accessToken
        val freshTicket = if (!freshToken.isNullOrBlank()) {
            runCatching { forceRefreshReadTicket(session.book.id) }.getOrNull()
        } else null
        val freshDirectUrl = session.directStreamUrl?.takeIf { it.isNotBlank() }
            ?: runCatching {
                api.fetchBookById(session.book.id, freshToken)?.fileUrl
                    ?.takeIf { it.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(it) }
            }.getOrNull()
        val refreshedSession = session.copy(
            streamTicket = freshTicket ?: session.streamTicket,
            directStreamUrl = freshDirectUrl,
        )
        _uiState.update { cur ->
            if (cur.activeReader?.sessionKey == session.sessionKey) {
                cur.copy(activeReader = refreshedSession)
            } else cur
        }
        return openPdfDescriptorForSession(refreshedSession)
    }

    suspend fun refreshEbookReaderSession(session: ActiveReaderSession): ActiveReaderSession {
        if (session.localPdfFile != null) return session
        clearCachedTicketsForBook(session.book.id)
        val freshToken = _uiState.value.prefs.session?.accessToken
        val freshTicket = if (!freshToken.isNullOrBlank()) {
            forceRefreshReadTicket(session.book.id)
        } else null
        val freshDirectUrl = session.directStreamUrl?.takeIf { it.isNotBlank() }
            ?: runCatching {
                api.fetchBookById(session.book.id, freshToken)?.fileUrl
                    ?.takeIf { it.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(it) }
            }.getOrNull()
        val resolvedFmt = BookFormatSupport.resolveBookFormat(ticket = freshTicket ?: session.streamTicket, book = session.book)
        val updatedBook = if (session.book.format.isNullOrBlank()) session.book.copy(format = resolvedFmt) else session.book
        val refreshedSession = session.copy(
            book = updatedBook,
            streamTicket = freshTicket ?: session.streamTicket,
            directStreamUrl = freshDirectUrl,
            resolvedFormat = resolvedFmt,
        )
        _uiState.update { cur ->
            if (cur.activeReader?.sessionKey == session.sessionKey) {
                cur.copy(activeReader = refreshedSession)
            } else cur
        }
        return refreshedSession
    }

    /**
     * Loads a local, offline-cached, or read-ticket-streamed ebook file (`EPUB`, `MOBI`, `AZW3`, `FB2`, `CBZ`)
     * onto disk for smooth paginated viewing:
     * - If `ticket.allowFullRead == true`, `OpenShelfApiClient` fetches directly with ticket headers.
     * - If `ticket.allowFullRead == false`, `OpenShelfApiClient` loops over `ticket.maxChunkBytes` Range slices.
     * - Automatically refreshes expired `401`/`403`/`410` tickets in the background via [downloadWithTicketRetry].
     */
    suspend fun prepareEbookFileForSession(
        session: ActiveReaderSession,
        onProgress: (Float) -> Unit,
    ): File = withContext(Dispatchers.IO) {
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        session.localPdfFile?.takeIf { it.exists() && it.length() > 16L }?.let { return@withContext it }

        val fmt = BookFormatSupport.normalizeFormatToken(session.resolvedFormat).ifBlank { "epub" }
        val offlineFile = store.getCachedBookFile(session.book.id, fmt)
        if (offlineFile.exists() && offlineFile.length() > 100L && BookFormatSupport.isCachedFileReadable(offlineFile, fmt)) {
            onProgress(1f)
            return@withContext offlineFile
        }

        val streamFile = File(store.pdfCacheDir, "stream_${session.book.id}.$fmt")
        if (streamFile.exists() && streamFile.length() > 100L && BookFormatSupport.isCachedFileReadable(streamFile, fmt)) {
            onProgress(1f)
            return@withContext streamFile
        }
        if (streamFile.exists()) streamFile.delete()

        val partFile = File(streamFile.parentFile, "${streamFile.name}.part")
        val resumeBytes = if (partFile.exists() && partFile.length() > 0L) partFile.length() else 0L

        when {
            session.streamTicket != null -> {
                val usedTicket = downloadWithTicketRetry(
                    bookId = session.book.id,
                    initialTicket = session.streamTicket,
                    targetFile = streamFile,
                    resumeFromBytes = resumeBytes,
                    onProgress = onProgress,
                )
                if (usedTicket.url != session.streamTicket.url) {
                    val refreshed = session.copy(streamTicket = usedTicket)
                    _uiState.update { cur ->
                        if (cur.activeReader?.book?.id == session.book.id) {
                            cur.copy(activeReader = refreshed)
                        } else cur
                    }
                }
                streamFile
            }
            !session.directStreamUrl.isNullOrBlank() -> {
                api.downloadPdfToFile(
                    url = session.directStreamUrl,
                    targetFile = streamFile,
                    resumeFromBytes = resumeBytes,
                    onProgress = onProgress,
                )
                streamFile
            }
            else -> throw IllegalStateException(
                if (isBn) "বইটি লোড করার জন্য কোনো বৈধ টিকিট পাওয়া যায়নি।"
                else "No valid stream ticket is available for this book."
            )
        }
    }

    /**
     * Opens a seekable [ParcelFileDescriptor] for [session] on `Dispatchers.IO`:
     * - Offline / local PDFs open directly via `ParcelFileDescriptor.open`.
     * - Cloud PDFs (API 26+) stream on-demand 512 KB Range chunks via [PdfGateRangeStreamSource]
     *   and `StorageManager.openProxyFileDescriptor` — ZERO upfront full-file download!
     */
    suspend fun openPdfDescriptorForSession(session: ActiveReaderSession): OpenedPdfDescriptor =
        withContext(Dispatchers.IO) {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            val localFile = session.localPdfFile
            if (localFile != null) {
                val probe = BoooqdNativeCore.probePdfFile(localFile)
                if (!probe.isValidHeader) {
                    throw IllegalStateException(
                        if (isBn) "ফাইলটি সঠিক PDF ফরম্যাটে নেই বা ক্ষতিগ্রস্ত।"
                        else "Invalid or corrupted PDF file header."
                    )
                }
                if (BookFormatSupport.isPdfPasswordProtectedToOpen(localFile)) {
                    throw IllegalStateException(
                        if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF ফাইল সাপোর্টেড নয়।"
                        else "Password-protected PDF files are not supported."
                    )
                }
                return@withContext OpenedPdfDescriptor(
                    pfd = ParcelFileDescriptor.open(localFile, ParcelFileDescriptor.MODE_READ_ONLY),
                    streamCloser = null,
                )
            }

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                throw IllegalStateException(
                    if (isBn) "এই ডিভাইসে সরাসরি স্ট্রিমিং সাপোর্টেড নয়।"
                    else "Direct range streaming requires Android 8.0 or higher."
                )
            }

            val streamSource = PdfGateRangeStreamSource(
                bookId = session.book.id,
                httpClient = api.httpClient,
                blocksRootDir = store.pdfStreamBlocksDir,
                initialTicket = session.streamTicket,
                directUrl = session.directStreamUrl,
                accessTokenProvider = { _uiState.value.prefs.session?.accessToken },
                ticketRefresher = if (_uiState.value.prefs.session != null || session.streamTicket != null) {
                    { forceRefreshReadTicket(session.book.id) }
                } else {
                    null
                },
            )
            try {
                streamSource.initializeAndWarmTrailer()
                val pfd = streamSource.openProxyParcelFileDescriptor(getApplication())
                OpenedPdfDescriptor(pfd = pfd, streamCloser = streamSource)
            } catch (t: Throwable) {
                clearCachedTicketsForBook(session.book.id)
                runCatching { streamSource.close() }
                throw t
            }
        }

    fun openBookInReader(book: Book) {
        viewModelScope.launch {
            val savedPage = _uiState.value.readingProgress.firstOrNull { it.bookId == book.id }?.lastPage ?: 0

            // 1. If already imported locally or explicitly cached offline, open immediately offline
            val resolvedOfflineFile = withContext(Dispatchers.IO) {
                val localPath = book.localFilePath
                if (!localPath.isNullOrBlank()) {
                    val f = File(localPath)
                    if (f.exists() && f.length() > 100L) return@withContext f
                }
                val cachedFile = store.getCachedBookFile(book.id, book.format)
                if (cachedFile.exists()) {
                    if (cachedFile.length() > 100L && BookFormatSupport.isCachedFileReadable(cachedFile, book.format)) {
                        return@withContext cachedFile
                    } else {
                        cachedFile.delete()
                    }
                }
                null
            }
            if (resolvedOfflineFile != null) {
                val offlineFmt = BookFormatSupport.resolveBookFormat(book = book, file = resolvedOfflineFile)
                val resolvedBookWithFmt = if (book.format.isNullOrBlank()) book.copy(format = offlineFmt) else book
                loadAnnotationsForBook(book.id)
                _uiState.update {
                    it.copy(
                        activeReader = ActiveReaderSession(
                            book = resolvedBookWithFmt,
                            localPdfFile = resolvedOfflineFile,
                            initialPage = savedPage,
                            resolvedFormat = offlineFmt,
                        ),
                    )
                }
                return@launch
            }
            val cachedFile = store.getCachedBookFile(book.id, book.format)

            // 2. Instant On-Demand HTTP Range Streaming via PDFGate v5.1.1 (API 26+) — NO full download upfront!
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            if (computeCurrentOfflineState()) {
                _uiState.update {
                    it.copy(
                        isOffline = true,
                        snackbarMessage = if (isBn) {
                            "আপনি অফলাইনে আছেন। বইটি ডাউনলোড করা নেই।"
                        } else {
                            "You're offline and this book isn't saved on your device."
                        },
                    )
                }
                return@launch
            }
            val session = _uiState.value.prefs.session
            val resolvedBook = if (book.fileUrl.isBlank()) {
                val fetched = runCatching { api.fetchBookById(book.id, session?.accessToken) }.getOrNull()
                if (fetched != null) {
                    fetched.copy(localFilePath = book.localFilePath ?: fetched.localFilePath)
                } else book
            } else book
            val publicDirectUrl = resolvedBook.fileUrl.takeIf {
                it.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(it)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (session != null) {
                    _pdfPrepareProgressFlow.value = 0.25f
                    _uiState.update {
                        it.copy(
                            isPreparingPdf = true,
                            preparingBook = resolvedBook,
                            isPreparingForDownload = false,
                        )
                    }
                    try {
                        val ticket = try {
                            getOrRequestPdfTicket(resolvedBook.id, "read")
                        } catch (e: OpenShelfApiException) {
                            if (e.statusCode in 500..599 || e.statusCode == 404 || e.statusCode == 410) {
                                getOrRequestPdfTicket(resolvedBook.id, "download")
                            } else throw e
                        }
                        val resolvedFmt = BookFormatSupport.resolveBookFormat(ticket = ticket, book = resolvedBook)
                        val bookWithFmt = if (resolvedBook.format.isNullOrBlank()) resolvedBook.copy(format = resolvedFmt) else resolvedBook
                        val initialPage = if (savedPage == 0 && ticket.lastPage > 1) ticket.lastPage - 1 else savedPage
                        _pdfPrepareProgressFlow.value = 0.85f
                        loadAnnotationsForBook(resolvedBook.id)
                        _pdfPrepareProgressFlow.value = 0f
                        _uiState.update {
                            it.copy(
                                isPreparingPdf = false,
                                preparingBook = null,
                                isPreparingForDownload = false,
                                pdfDownloadProgress = 0f,
                                activeReader = ActiveReaderSession(
                                    book = bookWithFmt,
                                    localPdfFile = null,
                                    streamTicket = ticket,
                                    directStreamUrl = publicDirectUrl,
                                    initialPage = initialPage,
                                    resolvedFormat = resolvedFmt,
                                ),
                            )
                        }
                        return@launch
                    } catch (e: SessionExpiredException) {
                        if (publicDirectUrl != null) {
                            loadAnnotationsForBook(resolvedBook.id)
                            _pdfPrepareProgressFlow.value = 0f
                            _uiState.update {
                                it.copy(
                                    isPreparingPdf = false,
                                    preparingBook = null,
                                    isPreparingForDownload = false,
                                    pdfDownloadProgress = 0f,
                                    activeReader = ActiveReaderSession(
                                        book = resolvedBook,
                                        localPdfFile = null,
                                        directStreamUrl = publicDirectUrl,
                                        initialPage = savedPage,
                                    ),
                                )
                            }
                            return@launch
                        }
                        _pdfPrepareProgressFlow.value = 0f
                        _uiState.update {
                            it.copy(
                                isPreparingPdf = false,
                                preparingBook = null,
                                isPreparingForDownload = false,
                                pdfDownloadProgress = 0f,
                                showAuthDialog = true,
                                snackbarMessage = e.message,
                            )
                        }
                        return@launch
                    } catch (e: OpenShelfApiException) {
                        val promptSignIn = e.statusCode == 401 && shouldPromptSignInOn401()
                        val lang = _uiState.value.prefs.lang
                        val msg = if (isBookNewlyUploadedStandby(resolvedBook, e.statusCode)) {
                            standbyErrorMessage(isBn)
                        } else {
                            HumanMessages.fromThrowable(
                                throwable = e,
                                lang = lang,
                                fallbackEn = "We couldn't open this book right now. Please try again.",
                                fallbackBn = "এই মুহূর্তে বইটি খোলা যায়নি। আবার চেষ্টা করুন।",
                            )
                        }
                        _pdfPrepareProgressFlow.value = 0f
                        _uiState.update {
                            it.copy(
                                isPreparingPdf = false,
                                preparingBook = null,
                                isPreparingForDownload = false,
                                pdfDownloadProgress = 0f,
                                showAuthDialog = promptSignIn,
                                snackbarMessage = msg,
                            )
                        }
                        return@launch
                    } catch (e: Exception) {
                        val lang = _uiState.value.prefs.lang
                        _pdfPrepareProgressFlow.value = 0f
                        _uiState.update {
                            it.copy(
                                isPreparingPdf = false,
                                preparingBook = null,
                                isPreparingForDownload = false,
                                pdfDownloadProgress = 0f,
                                snackbarMessage = HumanMessages.pdfOpenError(e, lang),
                            )
                        }
                        return@launch
                    }
                } else if (resolvedBook.fileUrl.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(resolvedBook.fileUrl)) {
                    _pdfPrepareProgressFlow.value = 0.28f
                    _uiState.update {
                        it.copy(
                            isPreparingPdf = true,
                            preparingBook = resolvedBook,
                            isPreparingForDownload = false,
                        )
                    }
                    loadAnnotationsForBook(resolvedBook.id)
                    delay(260L)
                    _pdfPrepareProgressFlow.value = 0.78f
                    delay(260L)
                    _pdfPrepareProgressFlow.value = 1f
                    delay(110L)
                    _pdfPrepareProgressFlow.value = 0f
                    _uiState.update {
                        it.copy(
                            isPreparingPdf = false,
                            preparingBook = null,
                            isPreparingForDownload = false,
                            pdfDownloadProgress = 0f,
                            activeReader = ActiveReaderSession(
                                book = resolvedBook,
                                localPdfFile = null,
                                directStreamUrl = resolvedBook.fileUrl,
                                initialPage = savedPage,
                            ),
                        )
                    }
                    return@launch
                } else {
                    _uiState.update {
                        it.copy(
                            showAuthDialog = true,
                            snackbarMessage = if (isBn) "বইটি পড়তে অনুগ্রহ করে সাইন ইন করুন।"
                            else "Please sign in to read this book.",
                        )
                    }
                    return@launch
                }
            }

            // 3. Fallback for legacy Android 7.x (API 24–25) where ProxyFileDescriptorCallback is unavailable
            _pdfPrepareProgressFlow.value = 0.05f
            _uiState.update {
                it.copy(
                    isPreparingPdf = true,
                    preparingBook = resolvedBook,
                    isPreparingForDownload = false,
                )
            }
            try {
                var initialPage = savedPage
                var finalCachedFile = cachedFile
                var resolvedFmt = BookFormatSupport.resolveBookFormat(book = resolvedBook)
                if (session != null) {
                    val initialTicket = getOrRequestPdfTicket(resolvedBook.id, "read")
                    resolvedFmt = BookFormatSupport.resolveBookFormat(ticket = initialTicket, book = resolvedBook)
                    finalCachedFile = store.getCachedBookFile(resolvedBook.id, resolvedFmt)
                    val usedTicket = downloadWithTicketRetry(resolvedBook.id, initialTicket, finalCachedFile)
                    if (initialPage == 0 && usedTicket.lastPage > 1) {
                        initialPage = usedTicket.lastPage - 1
                    }
                } else if (resolvedBook.fileUrl.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(resolvedBook.fileUrl)) {
                    api.downloadPdfToFile(resolvedBook.fileUrl, finalCachedFile) { prog ->
                        _pdfPrepareProgressFlow.value = prog
                    }
                } else {
                    throw OpenShelfApiException(
                        401,
                        if (isBn) "বইটি পড়তে অনুগ্রহ করে সাইন ইন করুন।"
                        else "Please sign in to read this book.",
                    )
                }
                val bookWithFmt = if (book.format.isNullOrBlank()) book.copy(format = resolvedFmt) else book
                refreshCacheStats()
                loadAnnotationsForBook(book.id)
                _pdfPrepareProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isPreparingPdf = false,
                        preparingBook = null,
                        isPreparingForDownload = false,
                        pdfDownloadProgress = 0f,
                        activeReader = ActiveReaderSession(
                            book = bookWithFmt,
                            localPdfFile = finalCachedFile,
                            initialPage = initialPage,
                            resolvedFormat = resolvedFmt,
                        ),
                    )
                }
            } catch (e: SessionExpiredException) {
                _pdfPrepareProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isPreparingPdf = false,
                        preparingBook = null,
                        isPreparingForDownload = false,
                        pdfDownloadProgress = 0f,
                        showAuthDialog = true,
                        snackbarMessage = e.message,
                    )
                }
            } catch (e: OpenShelfApiException) {
                val promptSignIn = e.statusCode == 401 && shouldPromptSignInOn401()
                val lang = _uiState.value.prefs.lang
                val msg = if (isBookNewlyUploadedStandby(resolvedBook, e.statusCode)) {
                    standbyErrorMessage(isBn)
                } else {
                    HumanMessages.fromThrowable(e, lang)
                }
                _pdfPrepareProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isPreparingPdf = false,
                        preparingBook = null,
                        isPreparingForDownload = false,
                        pdfDownloadProgress = 0f,
                        showAuthDialog = promptSignIn,
                        snackbarMessage = msg,
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _pdfPrepareProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isPreparingPdf = false,
                        preparingBook = null,
                        isPreparingForDownload = false,
                        pdfDownloadProgress = 0f,
                        snackbarMessage = HumanMessages.pdfOpenError(e, lang),
                    )
                }
            }
        }
    }

    /**
     * Seamlessly saves the currently streaming book to offline storage without interrupting reading.
     */
    fun saveCurrentBookOfflineInReader(book: Book) {
        if (_uiState.value.isSavingReaderOffline) return
        viewModelScope.launch {
            val activeSession = _uiState.value.activeReader?.takeIf { it.book.id == book.id }
            val initialFmt = BookFormatSupport.resolveBookFormat(
                ticket = activeSession?.streamTicket,
                book = book,
            )
            var cachedFile = store.getCachedBookFile(book.id, initialFmt)
            val alreadyCached = withContext(Dispatchers.IO) {
                cachedFile.exists() && cachedFile.length() > 100L && BookFormatSupport.isCachedFileReadable(cachedFile, initialFmt)
            }
            if (alreadyCached) {
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (isBn) "বইটি আগেই অফলাইনে সংরক্ষিত আছে।" else "Already saved for offline reading.",
                    )
                }
                refreshCacheStats()
                return@launch
            }
            val lang = _uiState.value.prefs.lang
            val isBn = lang == AppLang.BN
            _readerOfflineSaveProgressFlow.value = 0.05f
            _uiState.update { it.copy(isSavingReaderOffline = true) }
            try {
                val session = _uiState.value.prefs.session
                val resolvedBook = if (session == null && book.fileUrl.isBlank()) {
                    val fetched = runCatching { api.fetchBookById(book.id) }.getOrNull()
                    if (fetched != null) {
                        fetched.copy(localFilePath = book.localFilePath ?: fetched.localFilePath)
                    } else book
                } else book
                var finalFmt = initialFmt
                var lastReaderUiBytes = 0L
                val onReaderByteProgress: (Long, Long) -> Unit = { dlBytes, totalBytes ->
                    val resolvedTotal = maxOf(totalBytes, book.sizeBytes, dlBytes)
                    if (shouldEmitDownloadUiProgress(dlBytes, lastReaderUiBytes, resolvedTotal)) {
                        lastReaderUiBytes = dlBytes
                        if (resolvedTotal > 0L) {
                            _readerOfflineSaveProgressFlow.value =
                                (dlBytes.toFloat() / resolvedTotal.toFloat()).coerceIn(0f, 1f)
                        }
                    }
                }
                if (session != null) {
                    val ticket = try {
                        getOrRequestPdfTicket(resolvedBook.id, "download")
                    } catch (e: OpenShelfApiException) {
                        if (e.statusCode == 403) getOrRequestPdfTicket(resolvedBook.id, "read") else throw e
                    }
                    finalFmt = BookFormatSupport.resolveBookFormat(ticket = ticket, book = resolvedBook)
                    cachedFile = store.getCachedBookFile(resolvedBook.id, finalFmt)
                    downloadWithTicketRetry(
                        bookId = resolvedBook.id,
                        initialTicket = ticket,
                        targetFile = cachedFile,
                        onByteProgress = onReaderByteProgress,
                        onProgress = {},
                    )
                } else if (resolvedBook.fileUrl.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(resolvedBook.fileUrl)) {
                    api.downloadPdfToFile(
                        url = resolvedBook.fileUrl,
                        targetFile = cachedFile,
                        onByteProgress = onReaderByteProgress,
                        onProgress = {},
                    )
                } else {
                    throw OpenShelfApiException(
                        401,
                        if (isBn) "অফলাইনে সংরক্ষণ করতে সাইন ইন করুন।" else "Please sign in to save this book offline.",
                    )
                }
                val completedSize = withContext(Dispatchers.IO) { cachedFile.length() }
                val bookWithFmt = if (book.format.isNullOrBlank()) book.copy(format = finalFmt) else book
                val completedRecord = BookDownloadRecord(
                    book = bookWithFmt,
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = completedSize,
                    totalBytes = maxOf(completedSize, book.sizeBytes),
                    localFilePath = cachedFile.absolutePath,
                    partFilePath = null,
                    errorMessage = null,
                    updatedAtMillis = System.currentTimeMillis(),
                )
                var updatedMap: Map<String, BookDownloadRecord> = emptyMap()
                _readerOfflineSaveProgressFlow.value = 0f
                _uiState.update {
                    updatedMap = it.downloadRecords + (book.id to completedRecord)
                    it.copy(
                        isSavingReaderOffline = false,
                        readerOfflineSaveProgress = 0f,
                        downloadRecords = updatedMap,
                        snackbarMessage = if (isBn) "অফলাইনে পড়ার জন্য সংরক্ষিত হয়েছে!" else "Saved for offline reading!",
                    )
                }
                persistDownloadRecordsAsync(updatedMap)
                refreshCacheStats()
            } catch (e: Exception) {
                _readerOfflineSaveProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isSavingReaderOffline = false,
                        readerOfflineSaveProgress = 0f,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't save this book offline right now.",
                            fallbackBn = "এই মুহূর্তে অফলাইনে সংরক্ষণ করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun pauseBookDownload(bookId: String) {
        activeDownloadJobs.remove(bookId)?.cancel()
        viewModelScope.launch {
            val formatHint = _uiState.value.downloadRecords[bookId]?.book?.format
            val partFile = store.getDownloadPartFile(bookId, formatHint)
            val (partExists, partBytes) = withContext(Dispatchers.IO) {
                val exists = partFile.exists()
                exists to if (exists) partFile.length() else 0L
            }
            var updatedMap: Map<String, BookDownloadRecord> = emptyMap()
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update { cur ->
                val existing = cur.downloadRecords[bookId]
                updatedMap = if (existing != null) {
                    val paused = existing.copy(
                        status = DownloadStatus.PAUSED,
                        downloadedBytes = maxOf(existing.downloadedBytes, partBytes),
                        partFilePath = if (partExists) partFile.absolutePath else null,
                        errorMessage = null,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    cur.downloadRecords + (bookId to paused)
                } else {
                    cur.downloadRecords
                }
                cur.copy(
                    downloadRecords = updatedMap,
                    isPreparingPdf = if (cur.preparingBook?.id == bookId && cur.isPreparingForDownload) false else cur.isPreparingPdf,
                    preparingBook = if (cur.preparingBook?.id == bookId && cur.isPreparingForDownload) null else cur.preparingBook,
                    isPreparingForDownload = if (cur.preparingBook?.id == bookId) false else cur.isPreparingForDownload,
                    snackbarMessage = if (isBn) "ডাউনলোড পজ করা হয়েছে" else "Download paused",
                )
            }
            persistDownloadRecordsAsync(updatedMap)
        }
    }

    fun deleteBookDownload(bookId: String) {
        activeDownloadJobs.remove(bookId)?.cancel()
        var updatedMap: Map<String, BookDownloadRecord> = emptyMap()
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        _uiState.update { cur ->
            updatedMap = cur.downloadRecords - bookId
            cur.copy(
                downloadRecords = updatedMap,
                cachedPdfIds = cur.cachedPdfIds - bookId,
                isPreparingPdf = if (cur.preparingBook?.id == bookId && cur.isPreparingForDownload) false else cur.isPreparingPdf,
                preparingBook = if (cur.preparingBook?.id == bookId && cur.isPreparingForDownload) null else cur.preparingBook,
                isPreparingForDownload = if (cur.preparingBook?.id == bookId) false else cur.isPreparingForDownload,
                snackbarMessage = if (isBn) "অফলাইন ফাইল ও ডাউনলোড মুছে ফেলা হয়েছে" else "Download removed from device storage",
            )
        }
        viewModelScope.launch {
            store.saveDownloadRecords(updatedMap.values.sortedByDescending { it.updatedAtMillis })
            store.deleteBookDownloadFiles(bookId)
            refreshCacheStats()
        }
    }

    fun startOrResumeBookDownload(
        book: Book,
        onReadyToExport: ((Book) -> Unit)? = null,
    ) {
        viewModelScope.launch {
            val (localFile, existingSize) = withContext(Dispatchers.IO) {
                val direct = book.localFilePath?.let { File(it) }?.takeIf { it.exists() && it.length() > 100L }
                if (direct != null) {
                    direct to direct.length()
                } else {
                    val cached = store.getCachedBookFile(book.id, book.format)
                    if (cached.exists() && cached.length() > 100L && BookFormatSupport.isCachedFileReadable(cached, book.format)) {
                        cached to cached.length()
                    } else {
                        if (cached.exists()) cached.delete()
                        null to 0L
                    }
                }
            }

            if (localFile != null) {
                val doneRec = BookDownloadRecord(
                    book = book,
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = existingSize,
                    totalBytes = maxOf(existingSize, book.sizeBytes),
                    localFilePath = localFile.absolutePath,
                    updatedAtMillis = System.currentTimeMillis(),
                )
                var updatedMap: Map<String, BookDownloadRecord> = emptyMap()
                _uiState.update {
                    updatedMap = it.downloadRecords + (book.id to doneRec)
                    it.copy(
                        downloadRecords = updatedMap,
                        pendingExportBook = if (onReadyToExport != null) book else it.pendingExportBook,
                    )
                }
                persistDownloadRecordsAsync(updatedMap)
                refreshCacheStats()
                onReadyToExport?.invoke(book)
                return@launch
            }

            if (activeDownloadJobs[book.id]?.isActive == true) {
                return@launch
            }

            val initialFormat = BookFormatSupport.resolveBookFormat(book = book)
            val partFile = store.getDownloadPartFile(book.id, initialFormat)
            val resumeBytes = withContext(Dispatchers.IO) {
                if (partFile.exists()) partFile.length() else 0L
            }
            val initialTotal = maxOf(_uiState.value.downloadRecords[book.id]?.totalBytes ?: 0L, book.sizeBytes)
            val startingRec = BookDownloadRecord(
                book = book,
                status = DownloadStatus.DOWNLOADING,
                downloadedBytes = resumeBytes,
                totalBytes = initialTotal,
                partFilePath = partFile.absolutePath,
                errorMessage = null,
                updatedAtMillis = System.currentTimeMillis(),
            )
            var initialMap: Map<String, BookDownloadRecord> = emptyMap()
            _uiState.update {
                initialMap = it.downloadRecords + (book.id to startingRec)
                it.copy(downloadRecords = initialMap)
            }
            persistDownloadRecordsAsync(initialMap)

            val job = viewModelScope.launch {
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                var targetFile = store.getCachedBookFile(book.id, initialFormat)
                var activePartFile = partFile
                var resolvedBookWithFormat = book
                var lastUiUpdateBytes = resumeBytes
                var lastPersistMs = System.currentTimeMillis()
                var lastPersistBytes = resumeBytes

                val onByteProgress: (Long, Long) -> Unit = { dlBytes, totalBytes ->
                    val resolvedTotal = maxOf(totalBytes, book.sizeBytes, dlBytes)
                    if (shouldEmitDownloadUiProgress(dlBytes, lastUiUpdateBytes, resolvedTotal)) {
                        lastUiUpdateBytes = dlBytes
                        val rec = BookDownloadRecord(
                            book = resolvedBookWithFormat,
                            status = DownloadStatus.DOWNLOADING,
                            downloadedBytes = dlBytes,
                            totalBytes = resolvedTotal,
                            partFilePath = activePartFile.absolutePath,
                            errorMessage = null,
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        var snapMap: Map<String, BookDownloadRecord> = emptyMap()
                        _uiState.update {
                            snapMap = it.downloadRecords + (book.id to rec)
                            it.copy(downloadRecords = snapMap)
                        }
                        val now = System.currentTimeMillis()
                        val reachedEnd = resolvedTotal > 0L && dlBytes >= resolvedTotal
                        if (dlBytes - lastPersistBytes >= DOWNLOAD_UI_PROGRESS_STEP_BYTES || now - lastPersistMs >= 650L || reachedEnd) {
                            lastPersistBytes = dlBytes
                            lastPersistMs = now
                            persistDownloadRecordsAsync(snapMap)
                        }
                    }
                }

                try {
                    val session = _uiState.value.prefs.session
                    val resolvedBook = if (session == null && book.fileUrl.isBlank()) {
                        val fetched = runCatching { api.fetchBookById(book.id) }.getOrNull()
                        if (fetched != null) {
                            fetched.copy(localFilePath = book.localFilePath ?: fetched.localFilePath)
                        } else book
                    } else book
                    if (session != null) {
                        val ticket = try {
                            getOrRequestPdfTicket(resolvedBook.id, "download")
                        } catch (e: OpenShelfApiException) {
                            if (e.statusCode == 403) {
                                getOrRequestPdfTicket(resolvedBook.id, "read")
                            } else {
                                throw e
                            }
                        }
                        val ticketFmt = BookFormatSupport.resolveBookFormat(ticket = ticket, book = resolvedBook)
                        if (ticketFmt != initialFormat) {
                            targetFile = store.getCachedBookFile(resolvedBook.id, ticketFmt)
                            val desiredPart = store.getDownloadPartFile(resolvedBook.id, ticketFmt)
                            withContext(Dispatchers.IO) {
                                if (activePartFile.exists() && activePartFile != desiredPart) {
                                    activePartFile.renameTo(desiredPart)
                                }
                            }
                            activePartFile = desiredPart
                        }
                        resolvedBookWithFormat = if (resolvedBook.format.isNullOrBlank()) {
                            resolvedBook.copy(format = ticketFmt)
                        } else resolvedBook
                        downloadWithTicketRetry(
                            bookId = resolvedBook.id,
                            initialTicket = ticket,
                            targetFile = targetFile,
                            resumeFromBytes = resumeBytes,
                            onByteProgress = onByteProgress,
                            onProgress = {},
                        )
                    } else if (resolvedBook.fileUrl.startsWith("http") && !OpenShelfApiClient.isProtectedOrPrivateFileUrl(resolvedBook.fileUrl)) {
                        api.downloadPdfToFile(
                            url = resolvedBook.fileUrl,
                            targetFile = targetFile,
                            resumeFromBytes = resumeBytes,
                            onByteProgress = onByteProgress,
                            onProgress = {},
                        )
                    } else {
                        throw OpenShelfApiException(
                            401,
                            if (isBn) "বই ডাউনলোড করতে প্রথমে সাইন ইন করুন"
                            else "Please sign in to download this book",
                        )
                    }

                    val finalBytes = withContext(Dispatchers.IO) { targetFile.length() }
                    val completedRec = BookDownloadRecord(
                        book = resolvedBookWithFormat,
                        status = DownloadStatus.COMPLETED,
                        downloadedBytes = finalBytes,
                        totalBytes = maxOf(finalBytes, book.sizeBytes),
                        localFilePath = targetFile.absolutePath,
                        partFilePath = null,
                        errorMessage = null,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    var completedMap: Map<String, BookDownloadRecord> = emptyMap()
                    _uiState.update {
                        completedMap = it.downloadRecords + (book.id to completedRec)
                        it.copy(
                            downloadRecords = completedMap,
                            pendingExportBook = if (onReadyToExport != null) resolvedBookWithFormat else it.pendingExportBook,
                            snackbarMessage = if (onReadyToExport != null) {
                                if (isBn) "অফলাইনে সংরক্ষিত হয়েছে — এখন ফোনে এক্সপোর্ট করুন" else "Saved offline — choose folder to export"
                            } else {
                                if (isBn) "অফলাইনে সংরক্ষিত হয়েছে: ${book.title}" else "Saved offline: ${book.title}"
                            },
                        )
                    }
                    persistDownloadRecordsAsync(completedMap)
                    refreshCacheStats()
                    _uiState.value.prefs.session?.accessToken?.takeIf { it.isNotBlank() }?.let { tok ->
                        viewModelScope.launch {
                            api.reportBookEvent(bookId = book.id, action = "download", accessToken = tok)
                            runCatching { api.fetchMyQuota(tok) }.getOrNull()?.let { quota ->
                                _uiState.update { it.copy(userQuota = quota) }
                            }
                        }
                    }
                    onReadyToExport?.invoke(resolvedBookWithFormat)
                } catch (_: CancellationException) {
                    val (partExists, savedPartBytes) = withContext(Dispatchers.IO) {
                        val exists = activePartFile.exists()
                        exists to if (exists) activePartFile.length() else 0L
                    }
                    val existing = _uiState.value.downloadRecords[book.id]
                    if (existing != null && existing.status != DownloadStatus.COMPLETED) {
                        val pausedRec = existing.copy(
                            status = DownloadStatus.PAUSED,
                            downloadedBytes = maxOf(existing.downloadedBytes, savedPartBytes),
                            partFilePath = if (partExists) activePartFile.absolutePath else null,
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        var pausedMap: Map<String, BookDownloadRecord> = emptyMap()
                        _uiState.update {
                            pausedMap = it.downloadRecords + (book.id to pausedRec)
                            it.copy(downloadRecords = pausedMap)
                        }
                        persistDownloadRecordsAsync(pausedMap)
                    }
                } catch (e: SessionExpiredException) {
                    val errMsg = e.message
                    val (partExists, savedPartBytes) = withContext(Dispatchers.IO) {
                        val exists = activePartFile.exists()
                        exists to if (exists) activePartFile.length() else 0L
                    }
                    val failedRec = BookDownloadRecord(
                        book = resolvedBookWithFormat,
                        status = DownloadStatus.FAILED,
                        downloadedBytes = savedPartBytes,
                        totalBytes = initialTotal,
                        partFilePath = if (partExists) activePartFile.absolutePath else null,
                        errorMessage = errMsg,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    var failedMap: Map<String, BookDownloadRecord> = emptyMap()
                    _uiState.update {
                        failedMap = it.downloadRecords + (book.id to failedRec)
                        it.copy(
                            downloadRecords = failedMap,
                            showAuthDialog = true,
                            snackbarMessage = errMsg,
                        )
                    }
                    persistDownloadRecordsAsync(failedMap)
                } catch (e: OpenShelfApiException) {
                    val promptSignIn = e.statusCode == 401 && shouldPromptSignInOn401()
                    val lang = _uiState.value.prefs.lang
                    val errMsg = if (isBookNewlyUploadedStandby(book, e.statusCode)) {
                        standbyErrorMessage(isBn)
                    } else {
                        HumanMessages.fromThrowable(e, lang)
                    }
                    val (partExists, savedPartBytes) = withContext(Dispatchers.IO) {
                        val exists = activePartFile.exists()
                        exists to if (exists) activePartFile.length() else 0L
                    }
                    val failedRec = BookDownloadRecord(
                        book = resolvedBookWithFormat,
                        status = DownloadStatus.FAILED,
                        downloadedBytes = savedPartBytes,
                        totalBytes = initialTotal,
                        partFilePath = if (partExists) activePartFile.absolutePath else null,
                        errorMessage = errMsg,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    var failedMap: Map<String, BookDownloadRecord> = emptyMap()
                    _uiState.update {
                        failedMap = it.downloadRecords + (book.id to failedRec)
                        it.copy(
                            downloadRecords = failedMap,
                            showAuthDialog = promptSignIn,
                            snackbarMessage = errMsg,
                        )
                    }
                    persistDownloadRecordsAsync(failedMap)
                } catch (e: Exception) {
                    val lang = _uiState.value.prefs.lang
                    val errMsg = HumanMessages.fromThrowable(
                        throwable = e,
                        lang = lang,
                        fallbackEn = "Couldn't download this book right now. Please try again.",
                        fallbackBn = "বইটি ডাউনলোড করা যায়নি। আবার চেষ্টা করুন।",
                    )
                    val (partExists, savedPartBytes) = withContext(Dispatchers.IO) {
                        val exists = activePartFile.exists()
                        exists to if (exists) activePartFile.length() else 0L
                    }
                    val failedRec = BookDownloadRecord(
                        book = resolvedBookWithFormat,
                        status = DownloadStatus.FAILED,
                        downloadedBytes = savedPartBytes,
                        totalBytes = initialTotal,
                        partFilePath = if (partExists) activePartFile.absolutePath else null,
                        errorMessage = errMsg,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    var failedMap: Map<String, BookDownloadRecord> = emptyMap()
                    _uiState.update {
                        failedMap = it.downloadRecords + (book.id to failedRec)
                        it.copy(
                            downloadRecords = failedMap,
                            snackbarMessage = errMsg,
                        )
                    }
                    persistDownloadRecordsAsync(failedMap)
                } finally {
                    activeDownloadJobs.remove(book.id)
                }
            }
            activeDownloadJobs[book.id] = job
        }
    }

    fun downloadBookForOfflineOrExport(book: Book, onReadyToExport: (Book) -> Unit) {
        startOrResumeBookDownload(book, onReadyToExport)
    }

    fun exportPendingBookToUri(targetUri: Uri?) {
        val book = _uiState.value.pendingExportBook
        _uiState.update { it.copy(pendingExportBook = null) }
        if (book == null || targetUri == null) return
        viewModelScope.launch {
            val source = withContext(Dispatchers.IO) {
                book.localFilePath?.let { File(it) }?.takeIf { it.exists() }
                    ?: store.getCachedBookFile(book.id, book.format).takeIf { it.exists() }
            }
            if (source == null) return@launch
            val lang = _uiState.value.prefs.lang
            val isBn = lang == AppLang.BN
            runCatching {
                store.exportFileToUri(source, targetUri)
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (isBn) "বইটি ফোনে সেভ হয়েছে" else "Book saved to your device",
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = err,
                            lang = lang,
                            fallbackEn = "Couldn't save the file to that folder.",
                            fallbackBn = "নির্বাচিত ফোল্ডারে ফাইলটি সেভ করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun openLocalPdfFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPreparingPdf = true) }
            try {
                val (file, name) = store.importLocalPdfUri(uri)
                val fileSize = withContext(Dispatchers.IO) { file.length() }
                val detectedFormat = withContext(Dispatchers.IO) {
                    BookFormatSupport.resolveBookFormat(fileName = name, file = file)
                }
                val cleanTitle = run {
                    val dot = name.lastIndexOf('.')
                    if (dot > 0 && name.substring(dot + 1).lowercase(Locale.US) in BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS) {
                        name.substring(0, dot)
                    } else name
                }.ifBlank { file.nameWithoutExtension }
                val badge = BookFormatSupport.formatDisplayBadge(detectedFormat)
                val localBook = Book(
                    id = "local_${file.name.hashCode()}",
                    title = cleanTitle,
                    author = if (_uiState.value.prefs.lang == AppLang.BN) "লোকাল $badge" else "Local $badge",
                    category = "Local",
                    sizeBytes = fileSize,
                    localFilePath = file.absolutePath,
                    format = detectedFormat,
                )
                recordHistory(localBook)
                loadAnnotationsForBook(localBook.id)
                _uiState.update {
                    it.copy(
                        isPreparingPdf = false,
                        activeReader = ActiveReaderSession(
                            book = localBook,
                            localPdfFile = file,
                            initialPage = 0,
                            resolvedFormat = detectedFormat,
                        ),
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(isPreparingPdf = false, snackbarMessage = HumanMessages.pdfOpenError(e, lang))
                }
            }
        }
    }

    fun closeReader() {
        saveMarksJob?.cancel()
        readingEventJob?.cancel()
        viewModelScope.launch(kotlinx.coroutines.NonCancellable) {
            flushPendingReadingEvent()
        }
        _uiState.value.activeBookAnnotations?.let { ann ->
            viewModelScope.launch { store.saveBookAnnotations(ann) }
        }
        markUndoStack.clear()
        markRedoStack.clear()
        _uiState.update {
            it.copy(
                activeReader = null,
                activeBookAnnotations = null,
                canUndoMark = false,
                canRedoMark = false,
            )
        }
    }

    private fun pageMarkColorToCloud(argb: Long): String {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return when {
            g >= r && g >= b -> "emerald"
            b > r && b >= g -> "sky"
            r > g + 45 && b >= g -> "rose"
            else -> "amber"
        }
    }

    private fun cloudColorToArgb(color: String): Long = when (color.lowercase(Locale.US)) {
        "emerald" -> 0xFF10B981
        "sky" -> 0xFF38BDF8
        "rose" -> 0xFFF43F5E
        else -> 0xFFF59E0B
    }

    fun loadAnnotationsForBook(bookId: String) {
        viewModelScope.launch {
            markUndoStack.clear()
            markRedoStack.clear()
            val loaded = store.loadBookAnnotations(bookId)
            _uiState.update {
                it.copy(
                    activeBookAnnotations = loaded,
                    canUndoMark = false,
                    canRedoMark = false,
                )
            }
            val session = _uiState.value.prefs.session
            if (session != null && !bookId.startsWith("local_") && !computeCurrentOfflineState()) {
                val cloudMarks = runCatching {
                    val fresh = runCatching { ensureFreshSession(forceRefresh = false) }.getOrNull() ?: session
                    api.fetchBookPageMarks(bookId, fresh.userId, fresh.accessToken)
                }.getOrDefault(emptyList())
                if (cloudMarks.isNotEmpty()) {
                    val current = _uiState.value.activeBookAnnotations
                    if (current != null && current.bookId == bookId) {
                        val nextBookmarks = current.bookmarkedPages.toMutableSet()
                        val mergedMarks = current.marks.toMutableList()
                        val existingIds = mergedMarks.map { it.id }.toMutableSet()
                        for (cm in cloudMarks) {
                            val pageIdx = (cm.pageNumber - 1).coerceAtLeast(0)
                            if (cm.markType == "bookmark") {
                                nextBookmarks.add(pageIdx)
                            } else if (cm.markType == "highlight") {
                                val localId = "cloud_${cm.id}"
                                markCloudIdMap[localId] = cm.id
                                if (localId !in existingIds) {
                                    val rectObj = cm.rectJson?.let { runCatching { JSONObject(it) }.getOrNull() }
                                    val rect = if (rectObj != null) {
                                        PageMarkRect(
                                            x = rectObj.optDouble("x", 0.1).toFloat().coerceIn(0f, 1f),
                                            y = rectObj.optDouble("y", 0.1).toFloat().coerceIn(0f, 1f),
                                            width = rectObj.optDouble("width", 0.25).toFloat().coerceIn(0.01f, 1f),
                                            height = rectObj.optDouble("height", 0.05).toFloat().coerceIn(0.01f, 1f),
                                        )
                                    } else null
                                    val kind = if (!cm.note.isNullOrBlank() && rect == null) {
                                        PageMarkKind.STICKY
                                    } else {
                                        PageMarkKind.HIGHLIGHT_RECT
                                    }
                                    mergedMarks.add(
                                        PageMark(
                                            id = localId,
                                            pageIndex = pageIdx,
                                            scope = "reader",
                                            kind = kind,
                                            colorArgb = cloudColorToArgb(cm.color),
                                            opacity = 0.45f,
                                            rect = rect,
                                            text = cm.note,
                                        ),
                                    )
                                    existingIds.add(localId)
                                }
                            }
                        }
                        val mergedAnn = current.copy(
                            marks = mergedMarks,
                            bookmarkedPages = nextBookmarks,
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        if (mergedAnn.marks != current.marks || mergedAnn.bookmarkedPages != current.bookmarkedPages) {
                            store.saveBookAnnotations(mergedAnn)
                            _uiState.update { st ->
                                if (st.activeBookAnnotations?.bookId == bookId) {
                                    st.copy(activeBookAnnotations = mergedAnn)
                                } else st
                            }
                        }
                    }
                }
            }
        }
    }

    private fun schedulePersistAnnotations(next: BookReaderAnnotations) {
        saveMarksJob?.cancel()
        saveMarksJob = viewModelScope.launch {
            delay(280L)
            store.saveBookAnnotations(next)
        }
    }

    private fun commitMarksMutation(
        pushUndo: Boolean,
        transform: (BookReaderAnnotations) -> BookReaderAnnotations,
    ) {
        val current = _uiState.value.activeBookAnnotations ?: return
        val updated = transform(current).copy(updatedAtMillis = System.currentTimeMillis())
        if (pushUndo && updated.marks != current.marks) {
            markUndoStack.addLast(current.marks)
            if (markUndoStack.size > 60) markUndoStack.removeFirst()
            markRedoStack.clear()
        }
        _uiState.update {
            it.copy(
                activeBookAnnotations = updated,
                canUndoMark = markUndoStack.isNotEmpty(),
                canRedoMark = markRedoStack.isNotEmpty(),
            )
        }
        schedulePersistAnnotations(updated)
    }

    fun addPageMark(mark: PageMark) {
        val bookId = _uiState.value.activeBookAnnotations?.bookId.orEmpty()
        commitMarksMutation(pushUndo = true) { cur ->
            cur.copy(marks = cur.marks + mark)
        }
        val session = _uiState.value.prefs.session
        if (session != null &&
            bookId.isNotBlank() &&
            !bookId.startsWith("local_") &&
            mark.scope == "reader" &&
            (mark.kind == PageMarkKind.HIGHLIGHT_RECT || mark.kind == PageMarkKind.TEXT || mark.kind == PageMarkKind.STICKY)
        ) {
            viewModelScope.launch {
                runCatching {
                    val fresh = ensureFreshSession(forceRefresh = false) ?: return@runCatching
                    val rectJson = JSONObject().apply {
                        val r = mark.rect
                        put("x", (r?.x ?: 0.1f).toDouble())
                        put("y", (r?.y ?: 0.1f).toDouble())
                        put("width", (r?.width ?: 0.28f).toDouble())
                        put("height", (r?.height ?: 0.05f).toDouble())
                    }
                    val cloudId = api.createCloudPageHighlight(
                        userId = fresh.userId,
                        bookId = bookId,
                        pageNumberOneBased = mark.pageIndex + 1,
                        color = pageMarkColorToCloud(mark.colorArgb),
                        note = mark.text,
                        rect = rectJson,
                        accessToken = fresh.accessToken,
                    )
                    if (!cloudId.isNullOrBlank()) {
                        markCloudIdMap[mark.id] = cloudId
                    }
                }
            }
        }
    }

    fun updatePageMark(mark: PageMark, pushUndo: Boolean = false) {
        commitMarksMutation(pushUndo = pushUndo) { cur ->
            cur.copy(marks = cur.marks.map { if (it.id == mark.id) mark else it })
        }
    }

    fun erasePageMarks(
        pageIndex: Int,
        scope: String,
        prev: PageMarkPoint,
        curr: PageMarkPoint,
        radiusNorm: Float,
    ) {
        val current = _uiState.value.activeBookAnnotations ?: return
        val res = NotebookGeometry.computeEraseStep(
            marks = current.marks,
            pageIndex = pageIndex,
            scope = scope,
            ePrev = prev,
            eCurr = curr,
            radius = radiusNorm,
        )
        if (!res.changed) return
        commitMarksMutation(pushUndo = true) { it.copy(marks = res.marks) }
    }

    fun deletePageMark(markId: String) {
        commitMarksMutation(pushUndo = true) { cur ->
            cur.copy(marks = cur.marks.filterNot { it.id == markId })
        }
        val cloudId = markCloudIdMap.remove(markId) ?: markId.removePrefix("cloud_").takeIf { markId.startsWith("cloud_") }
        if (cloudId != null && _uiState.value.prefs.session != null) {
            viewModelScope.launch {
                runCatching {
                    val fresh = ensureFreshSession(forceRefresh = false) ?: return@runCatching
                    api.deleteCloudPageMark(cloudId, fresh.accessToken)
                }
            }
        }
    }

    fun clearScopeMarks(pageIndex: Int, scope: String) {
        val removedCloudIds = _uiState.value.activeBookAnnotations?.marks
            ?.filter { it.pageIndex == pageIndex && it.scope == scope }
            ?.mapNotNull { m -> markCloudIdMap.remove(m.id) ?: m.id.removePrefix("cloud_").takeIf { m.id.startsWith("cloud_") } }
            .orEmpty()
        commitMarksMutation(pushUndo = true) { cur ->
            cur.copy(marks = cur.marks.filterNot { it.pageIndex == pageIndex && it.scope == scope })
        }
        if (removedCloudIds.isNotEmpty() && _uiState.value.prefs.session != null) {
            viewModelScope.launch {
                runCatching {
                    val fresh = ensureFreshSession(forceRefresh = false) ?: return@runCatching
                    for (cid in removedCloudIds) {
                        api.deleteCloudPageMark(cid, fresh.accessToken)
                    }
                }
            }
        }
    }

    fun undoPageMark() {
        val current = _uiState.value.activeBookAnnotations ?: return
        val prevMarks = markUndoStack.removeLastOrNull() ?: return
        markRedoStack.addLast(current.marks)
        val updated = current.copy(marks = prevMarks, updatedAtMillis = System.currentTimeMillis())
        _uiState.update {
            it.copy(
                activeBookAnnotations = updated,
                canUndoMark = markUndoStack.isNotEmpty(),
                canRedoMark = markRedoStack.isNotEmpty(),
            )
        }
        schedulePersistAnnotations(updated)
    }

    fun redoPageMark() {
        val current = _uiState.value.activeBookAnnotations ?: return
        val nextMarks = markRedoStack.removeLastOrNull() ?: return
        markUndoStack.addLast(current.marks)
        val updated = current.copy(marks = nextMarks, updatedAtMillis = System.currentTimeMillis())
        _uiState.update {
            it.copy(
                activeBookAnnotations = updated,
                canUndoMark = markUndoStack.isNotEmpty(),
                canRedoMark = markRedoStack.isNotEmpty(),
            )
        }
        schedulePersistAnnotations(updated)
    }

    fun toggleBookPageBookmark(pageIndex: Int) {
        val current = _uiState.value.activeBookAnnotations ?: return
        val wasBookmarked = current.bookmarkedPages.contains(pageIndex)
        commitMarksMutation(pushUndo = false) { cur ->
            val nextSet = if (wasBookmarked) {
                cur.bookmarkedPages - pageIndex
            } else {
                cur.bookmarkedPages + pageIndex
            }
            cur.copy(bookmarkedPages = nextSet)
        }
        val bookId = current.bookId
        val session = _uiState.value.prefs.session
        if (session != null && bookId.isNotBlank() && !bookId.startsWith("local_")) {
            viewModelScope.launch {
                runCatching {
                    val fresh = ensureFreshSession(forceRefresh = false) ?: return@runCatching
                    if (wasBookmarked) {
                        api.deleteCloudPageBookmark(fresh.userId, bookId, pageIndex + 1, fresh.accessToken)
                    } else {
                        api.upsertCloudPageBookmark(
                            userId = fresh.userId,
                            bookId = bookId,
                            pageNumberOneBased = pageIndex + 1,
                            color = "amber",
                            accessToken = fresh.accessToken,
                        )
                    }
                }
            }
        }
    }

    fun addNotebookExtraPage() {
        commitMarksMutation(pushUndo = false) { cur ->
            cur.copy(extraPages = cur.extraPages + 1)
        }
    }

    fun saveReadingPage(book: Book, pageIndex: Int, totalPages: Int) {
        viewModelScope.launch {
            val entry = ReadingProgress(
                bookId = book.id,
                bookTitle = book.title,
                bookAuthor = book.author,
                coverUrl = book.coverUrl,
                lastPage = pageIndex,
                totalPages = totalPages.coerceAtLeast(1),
                updatedAtMillis = System.currentTimeMillis(),
                localFilePath = book.localFilePath,
            )
            val updated = listOf(entry) + _uiState.value.readingProgress.filterNot { it.bookId == book.id }
            store.saveReadingProgress(updated, currentUserId())
            _uiState.update { it.copy(readingProgress = updated) }

            if (_uiState.value.prefs.session != null && !book.id.startsWith("local_")) {
                pendingReadingEvent = book.id to (pageIndex + 1)
                readingEventJob?.cancel()
                readingEventJob = viewModelScope.launch {
                    delay(4_000L)
                    flushPendingReadingEvent()
                }
            }
        }
    }

    private suspend fun flushPendingReadingEvent() {
        val pending = pendingReadingEvent ?: return
        if (pending == lastReportedReadingEvent) {
            pendingReadingEvent = null
            return
        }
        pendingReadingEvent = null
        lastReportedReadingEvent = pending
        runCatching {
            val fresh = ensureFreshSession(forceRefresh = false)
            if (fresh != null) {
                api.reportReadingProgress(pending.first, pending.second, fresh.accessToken)
            }
        }
    }

    // --- Reviews & Demand Requests ---

    fun postReview(bookId: String, rating: Int, body: String) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            try {
                withFreshAuth { fresh -> api.submitReview(bookId, fresh, rating, body) }
                val freshReviews = api.fetchReviews(bookId)
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                _uiState.update {
                    it.copy(
                        bookReviews = freshReviews,
                        snackbarMessage = if (isBn) "রিভিউ প্রকাশিত হয়েছে" else "Review published",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        snackbarMessage = HumanMessages.fromThrowable(
                            e, lang,
                            fallbackEn = "Couldn't publish your review right now.",
                            fallbackBn = "এই মুহূর্তে রিভিউ পোস্ট করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun toggleRequestVote(req: BookRequest) {
        viewModelScope.launch {
            val voted = _uiState.value.votedRequestIds.contains(req.id)
            val nextVoted = if (voted) _uiState.value.votedRequestIds - req.id else _uiState.value.votedRequestIds + req.id
            val delta = if (voted) -1 else 1
            store.saveVotedRequestIds(nextVoted, currentUserId())
            _uiState.update { state ->
                state.copy(
                    votedRequestIds = nextVoted,
                    bookRequests = state.bookRequests.map {
                        if (it.id == req.id) it.copy(voteCount = (it.voteCount + delta).coerceAtLeast(0)) else it
                    },
                )
            }
            if (_uiState.value.prefs.session != null) {
                runCatching {
                    val fresh = ensureFreshSession(forceRefresh = false)
                    if (fresh != null) api.toggleRequestVote(req.id, fresh, !voted)
                }
            }
        }
    }

    suspend fun fetchRequestLinkMetadata(url: String): Result<OpenShelfApiClient.LinkMetadataResult> =
        runCatching { api.fetchLinkMetadata(url) }

    private suspend fun resolveRequestPhotoUrls(
        rawRefs: List<String>,
        accessToken: String,
        newlyUploadedPhotoIds: MutableList<String>,
    ): List<String> {
        if (rawRefs.isEmpty()) return emptyList()
        val out = ArrayList<String>(rawRefs.size.coerceAtMost(4))
        for (raw in rawRefs.take(4)) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) continue
            val parsed = runCatching { Uri.parse(trimmed) }.getOrNull()
            val scheme = parsed?.scheme?.lowercase(Locale.US)
            if (scheme == "http" || scheme == "https") {
                out.add(trimmed)
                continue
            }
            if (parsed == null || (scheme != "content" && scheme != "file")) continue
            val tempFile = withContext(Dispatchers.IO) {
                prepareCompressedPhotoFile(
                    uri = parsed,
                    prefix = "req_photo_",
                    maxSide = 1280,
                    maxTargetBytes = 420L * 1024L,
                )
            } ?: throw IllegalArgumentException("Unsupported or unreadable image format (use JPG, PNG, or WebP)")
            try {
                val uploadedUrl = api.uploadPublicPhoto(
                    imageFile = tempFile,
                    accessToken = accessToken,
                    purpose = "requests",
                    maxBytes = (_uiState.value.workerAppConfig?.maxCoverMb ?: 5)
                        .coerceIn(1, 5)
                        .toLong() * 1024L * 1024L,
                )
                OpenShelfApiClient.extractWorkerPhotoId(uploadedUrl)?.let { newlyUploadedPhotoIds.add(it) }
                out.add(uploadedUrl)
            } finally {
                runCatching { tempFile.delete() }
            }
        }
        return out
    }

    fun createBookRequest(
        title: String,
        author: String,
        categoryId: Int?,
        note: String?,
        resourceLink: String? = null,
        customNiche: String? = null,
        coverUrl: String? = null,
        referenceImageUrls: List<String> = emptyList(),
    ) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRequest = true) }
            val uploadedPhotoIds = mutableListOf<String>()
            var lastToken: String? = null
            try {
                withFreshAuth { fresh ->
                    lastToken = fresh.accessToken
                    val resolvedRefs = resolveRequestPhotoUrls(referenceImageUrls, fresh.accessToken, uploadedPhotoIds)
                    api.submitBookRequest(
                        session = fresh,
                        title = title,
                        author = author,
                        categoryId = categoryId,
                        note = note,
                        resourceLink = resourceLink,
                        customNiche = customNiche,
                        coverUrl = coverUrl,
                        referenceImageUrls = resolvedRefs,
                    )
                }
                val fresh = api.fetchBookRequests(40, forceRefresh = true)
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                _uiState.update {
                    it.copy(
                        bookRequests = fresh,
                        isSubmittingRequest = false,
                        snackbarMessage = if (isBn) "বইয়ের অনুরোধ জমা হয়েছে" else "Book request submitted",
                    )
                }
            } catch (e: SessionExpiredException) {
                val tok = lastToken
                if (!tok.isNullOrBlank()) {
                    uploadedPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, tok) } }
                }
                _uiState.update { it.copy(isSubmittingRequest = false, showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val tok = lastToken
                if (!tok.isNullOrBlank()) {
                    uploadedPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, tok) } }
                }
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        isSubmittingRequest = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            e, lang,
                            fallbackEn = "Couldn't submit your request right now.",
                            fallbackBn = "এই মুহূর্তে অনুরোধ পাঠানো যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun updateBookRequest(
        requestId: String,
        title: String,
        author: String,
        categoryId: Int?,
        note: String?,
        resourceLink: String? = null,
        customNiche: String? = null,
        coverUrl: String? = null,
        referenceImageUrls: List<String> = emptyList(),
    ) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val previousPhotoIds = _uiState.value.bookRequests
            .firstOrNull { it.id == requestId }
            ?.referenceImageUrls
            .orEmpty()
            .mapNotNull { OpenShelfApiClient.extractWorkerPhotoId(it) }
            .toSet()
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmittingRequest = true) }
            val uploadedPhotoIds = mutableListOf<String>()
            var lastToken: String? = null
            try {
                var removedPhotoIds: Set<String> = emptySet()
                withFreshAuth { fresh ->
                    lastToken = fresh.accessToken
                    val resolvedRefs = resolveRequestPhotoUrls(referenceImageUrls, fresh.accessToken, uploadedPhotoIds)
                    val keptIds = resolvedRefs.mapNotNull { OpenShelfApiClient.extractWorkerPhotoId(it) }.toSet()
                    removedPhotoIds = previousPhotoIds - keptIds
                    api.updateBookRequest(
                        session = fresh,
                        requestId = requestId,
                        title = title,
                        author = author,
                        categoryId = categoryId,
                        note = note,
                        resourceLink = resourceLink,
                        customNiche = customNiche,
                        coverUrl = coverUrl,
                        referenceImageUrls = resolvedRefs,
                    )
                }
                val tok = lastToken
                if (!tok.isNullOrBlank() && removedPhotoIds.isNotEmpty()) {
                    removedPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, tok) } }
                }
                val fresh = api.fetchBookRequests(40, forceRefresh = true)
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                _uiState.update {
                    it.copy(
                        bookRequests = fresh,
                        isSubmittingRequest = false,
                        snackbarMessage = if (isBn) "অনুরোধ আপডেট হয়েছে" else "Request updated",
                    )
                }
            } catch (e: SessionExpiredException) {
                val tok = lastToken
                if (!tok.isNullOrBlank()) {
                    uploadedPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, tok) } }
                }
                _uiState.update { it.copy(isSubmittingRequest = false, showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val tok = lastToken
                if (!tok.isNullOrBlank()) {
                    uploadedPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, tok) } }
                }
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        isSubmittingRequest = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            e, lang,
                            fallbackEn = "Couldn't update your request right now.",
                            fallbackBn = "এই মুহূর্তে অনুরোধ আপডেট করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun deleteBookRequest(request: BookRequest) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val lang = _uiState.value.prefs.lang
        val isBn = lang == AppLang.BN
        val photoIds = request.referenceImageUrls
            .mapNotNull { OpenShelfApiClient.extractWorkerPhotoId(it) }
            .distinct()
        viewModelScope.launch {
            try {
                var tok: String? = null
                withFreshAuth { fresh ->
                    tok = fresh.accessToken
                    api.deleteBookRequest(request.id, fresh)
                }
                val safeTok = tok
                if (!safeTok.isNullOrBlank() && photoIds.isNotEmpty()) {
                    photoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, safeTok) } }
                }
                _uiState.update { st ->
                    st.copy(
                        bookRequests = st.bookRequests.filterNot { it.id == request.id },
                        adminRequests = st.adminRequests.filterNot { it.id == request.id },
                        pendingFulfillRequest = if (st.pendingFulfillRequest?.id == request.id) null else st.pendingFulfillRequest,
                        snackbarMessage = if (isBn) "অনুরোধটি মুছে ফেলা হয়েছে" else "Request deleted",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        snackbarMessage = HumanMessages.fromThrowable(
                            e, lang,
                            fallbackEn = "Couldn't delete your request right now.",
                            fallbackBn = "অনুরোধটি মুছে ফেলা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun startFulfillRequestUpload(request: BookRequest) {
        _uiState.update {
            it.copy(
                showRequestsScreen = false,
                activeTab = OpenShelfTab.UPLOAD,
                selectedBook = null,
                selectedCollection = null,
                uploadError = null,
                existingDuplicateBook = null,
                pendingEditionParentBook = null,
                pendingFulfillRequest = request,
            )
        }
    }

    fun clearPendingFulfillRequest() {
        _uiState.update { it.copy(pendingFulfillRequest = null) }
    }

    // --- Native Google Sign-In & Clean One-Way Email/Password Auth ---

    fun setAuthDialogOpen(open: Boolean) {
        _uiState.update { it.copy(showAuthDialog = open, authError = null) }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val remoteClientId = runCatching { api.fetchPublicGoogleClientId() }.getOrNull()
                val googlePayload = NativeGoogleAuthManager.signInWithGoogle(
                    activityContext = activityContext,
                    remoteClientId = remoteClientId,
                )
                val session = api.signInWithGoogleIdToken(
                    idToken = googlePayload.idToken,
                    rawNonce = googlePayload.rawNonce,
                    fallbackEmail = googlePayload.email,
                    fallbackName = googlePayload.displayName,
                )
                if (OpenShelfConfig.isAdminEmail(session.email)) {
                    runCatching {
                        api.promoteAdminRoleIfNeeded(session.userId, session.email, session.accessToken)
                    }
                }
                store.saveSession(session)
                _uiState.update {
                    it.copy(
                        prefs = it.prefs.copy(session = session),
                        authLoading = false,
                        showAuthDialog = false,
                        snackbarMessage = if (it.prefs.lang == AppLang.BN) {
                            "স্বাগতম, ${session.displayName}!"
                        } else {
                            "Welcome, ${session.displayName}!"
                        },
                    )
                }
            } catch (_: GoogleSignInCancelledException) {
                _uiState.update { it.copy(authLoading = false, authError = null) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authError = HumanMessages.googleSignInError(e, lang),
                    )
                }
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        val validationError = NativeGoogleAuthManager.validateEmailPassword(email, password, isBn)
        if (validationError != null) {
            _uiState.update { it.copy(authError = validationError) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val cleanEmail = email.trim()
                var signedUpNewAccount = false
                val session = try {
                    api.signInWithEmailPassword(email = cleanEmail, password = password)
                } catch (signInErr: OpenShelfApiException) {
                    if (signInErr.statusCode != 400 && signInErr.statusCode != 401 && signInErr.statusCode != 404) throw signInErr
                    val defaultDisplayName = cleanEmail.substringBefore("@")
                        .ifBlank { "Reader" }
                    try {
                        api.signUpWithEmailPassword(
                            email = cleanEmail,
                            password = password,
                            displayName = defaultDisplayName,
                        ).also { signedUpNewAccount = true }
                    } catch (signUpErr: OpenShelfApiException) {
                        val msgLow = signUpErr.message.orEmpty().lowercase()
                        if (msgLow.contains("already registered") || msgLow.contains("already exists")) {
                            throw OpenShelfApiException(
                                401,
                                if (isBn) "ইমেইল বা পাসওয়ার্ড সঠিক নয়।" else "Incorrect password for this account.",
                            )
                        }
                        throw signUpErr
                    }
                }
                if (signedUpNewAccount && OpenShelfConfig.isAdminEmail(session.email)) {
                    runCatching {
                        api.promoteAdminRoleIfNeeded(session.userId, session.email, session.accessToken)
                    }
                }
                store.saveSession(session)
                _uiState.update {
                    it.copy(
                        prefs = it.prefs.copy(session = session),
                        authLoading = false,
                        showAuthDialog = false,
                        snackbarMessage = if (it.prefs.lang == AppLang.BN) {
                            "স্বাগতম, ${session.displayName}!"
                        } else {
                            "Welcome, ${session.displayName}!"
                        },
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        authLoading = false,
                        authError = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't sign in right now. Please check your email and password.",
                            fallbackBn = "সাইন ইন করা যায়নি। ইমেইল ও পাসওয়ার্ড যাচাই করে আবার চেষ্টা করুন।",
                        ),
                    )
                }
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            cachedPdfTickets.clear()
            authorMiniAppCache.clear()
            api.clearSessionCaches()
            store.saveSession(null)
            NativeGoogleAuthManager.clearGoogleCredentialState(getApplication())
            _uiState.update {
                it.copy(
                    prefs = it.prefs.copy(session = null),
                    snackbarMessage = if (it.prefs.lang == AppLang.BN) "সাইন আউট সম্পন্ন" else "Signed out",
                )
            }
        }
    }

    fun setLangSetting(setting: AppLangSetting) {
        viewModelScope.launch { store.setLangSetting(setting) }
    }

    fun setLang(lang: AppLang) {
        viewModelScope.launch { store.setLang(lang) }
    }

    fun syncSystemLanguage(languageCode: String) {
        val clean = languageCode.trim().ifBlank { "en" }
        if (systemLanguageFlow.value != clean) {
            systemLanguageFlow.value = clean
        }
    }

    fun setTheme(theme: AppThemeSetting) {
        viewModelScope.launch { store.setTheme(theme) }
    }

    fun setPalette(palette: BrandPalette) {
        viewModelScope.launch { store.setPalette(palette) }
    }

    fun setColorTone(tone: ColorTone) {
        viewModelScope.launch { store.setColorTone(tone) }
    }

    fun setBottomNavGlassStyle(style: com.example.openshelf.model.BottomNavGlassStyle) {
        _uiState.update {
            it.copy(prefs = it.prefs.copy(bottomNavGlassStyle = style))
        }
        viewModelScope.launch { store.setBottomNavGlassStyle(style) }
    }

    fun setGlassFrostLevel(level: Float) {
        val clamped = level.coerceIn(0.25f, 1.0f)
        _uiState.update {
            it.copy(prefs = it.prefs.copy(glassFrostLevel = clamped))
        }
        viewModelScope.launch { store.setGlassFrostLevel(clamped) }
    }

    fun setBottomNavPrefs(prefs: com.example.openshelf.model.BottomNavPrefs) {
        val safe = prefs.clamped()
        _uiState.update {
            it.copy(prefs = it.prefs.copy(bottomNavPrefs = safe))
        }
        viewModelScope.launch { store.setBottomNavPrefs(safe) }
    }

    fun resetBottomNavPrefs() {
        val defaults = com.example.openshelf.model.BottomNavPrefs()
        _uiState.update {
            it.copy(prefs = it.prefs.copy(bottomNavPrefs = defaults))
        }
        viewModelScope.launch { store.setBottomNavPrefs(defaults) }
    }

    fun setBengaliDigits(enabled: Boolean) {
        viewModelScope.launch { store.setBengaliDigits(enabled) }
    }

    fun setUploadCloudAnimationEnabled(enabled: Boolean) {
        _uiState.update {
            it.copy(prefs = it.prefs.copy(uploadCloudAnimationEnabled = enabled))
        }
        viewModelScope.launch { store.setUploadCloudAnimationEnabled(enabled) }
    }

    fun setOpenWithFilePref(pref: ExternalFileActionPref) {
        _uiState.update {
            it.copy(prefs = it.prefs.copy(openWithFilePref = pref))
        }
        viewModelScope.launch { store.setOpenWithFilePref(pref) }
    }

    fun setShareToFilePref(pref: ExternalFileActionPref) {
        _uiState.update {
            it.copy(prefs = it.prefs.copy(shareToFilePref = pref))
        }
        viewModelScope.launch { store.setShareToFilePref(pref) }
    }

    fun setReaderTheme(theme: ReaderTheme) {
        viewModelScope.launch { store.setReaderTheme(theme) }
    }

    fun setReaderViewMode(mode: PdfViewMode) {
        viewModelScope.launch { store.setReaderViewMode(mode) }
    }

    fun setReaderFitMode(fit: PdfFitMode) {
        viewModelScope.launch { store.setReaderFitMode(fit) }
    }

    fun setReaderInvertDark(invert: Boolean) {
        viewModelScope.launch { store.setReaderInvertDark(invert) }
    }

    fun setReaderInvertMode(mode: PdfInvertMode) {
        viewModelScope.launch { store.setReaderInvertMode(mode) }
    }

    fun setReaderKeepScreenOn(keepOn: Boolean) {
        viewModelScope.launch { store.setReaderKeepScreenOn(keepOn) }
    }

    fun setReaderWarmth(warmth: Float) {
        viewModelScope.launch { store.setReaderWarmth(warmth) }
    }

    fun setReaderDoubleTapZoom(zoom: Float) {
        viewModelScope.launch { store.setReaderDoubleTapZoom(zoom) }
    }

    fun setReaderTapZones(enabled: Boolean) {
        viewModelScope.launch { store.setReaderTapZones(enabled) }
    }

    fun setNotebookPrefs(prefs: NotebookWorkspacePrefs) {
        viewModelScope.launch { store.setNotebookPrefs(prefs) }
    }

    private fun updateFeedPrefs(transform: (FeedPreferences) -> FeedPreferences) {
        val next = transform(_uiState.value.prefs.feedPrefs)
        _uiState.update { it.copy(prefs = it.prefs.copy(feedPrefs = next)) }
        viewModelScope.launch { store.setFeedPreferences(next) }
    }

    private fun <T> moveListItem(list: List<T>, item: T, direction: Int): List<T> {
        val idx = list.indexOf(item)
        if (idx < 0) return list
        val target = idx + direction
        if (target !in list.indices) return list
        val mutable = list.toMutableList()
        mutable[idx] = mutable[target]
        mutable[target] = item
        return mutable
    }

    fun setHeroFeedMode(mode: HeroFeedMode) {
        updateFeedPrefs { it.copy(heroMode = mode) }
    }

    fun setShowHomeAnnouncements(show: Boolean) {
        updateFeedPrefs { it.copy(showHomeAnnouncements = show) }
    }

    fun moveHomeFeedSection(id: HomeFeedSectionId, direction: Int) {
        updateFeedPrefs { prefs ->
            prefs.copy(homeOrder = moveListItem(prefs.homeOrder, id, direction))
        }
    }

    fun toggleHomeFeedSection(id: HomeFeedSectionId) {
        updateFeedPrefs { prefs ->
            val hidden = prefs.homeHidden.toMutableSet()
            if (id in hidden) {
                hidden.remove(id)
            } else {
                val visibleCount = prefs.homeOrder.count { it !in hidden }
                if (visibleCount <= 1) return@updateFeedPrefs prefs
                hidden.add(id)
            }
            prefs.copy(homeHidden = hidden)
        }
    }

    fun resetHomeFeedPrefs() {
        updateFeedPrefs {
            it.copy(
                heroMode = HeroFeedMode.MIXED,
                showHomeAnnouncements = true,
                homeOrder = HomeFeedSectionId.entries,
                homeHidden = emptySet(),
            )
        }
    }

    fun moveExploreFeedSection(id: ExploreFeedSectionId, direction: Int) {
        updateFeedPrefs { prefs ->
            prefs.copy(exploreOrder = moveListItem(prefs.exploreOrder, id, direction))
        }
    }

    fun toggleExploreFeedSection(id: ExploreFeedSectionId) {
        updateFeedPrefs { prefs ->
            val hidden = prefs.exploreHidden.toMutableSet()
            if (id in hidden) {
                hidden.remove(id)
            } else {
                val visibleCount = prefs.exploreOrder.count { it !in hidden }
                if (visibleCount <= 1) return@updateFeedPrefs prefs
                hidden.add(id)
            }
            prefs.copy(exploreHidden = hidden)
        }
    }

    fun resetExploreFeedPrefs() {
        updateFeedPrefs {
            it.copy(
                exploreOrder = ExploreFeedSectionId.entries,
                exploreHidden = emptySet(),
                feedLangFilter = FeedLangFilter.ALL,
                defaultBrowseSort = BookSort.POPULAR,
                preferredCategories = emptySet(),
            )
        }
        hasUserChangedBrowseSort = false
        _uiState.update { it.copy(browseSort = BookSort.POPULAR, browseLanguage = null) }
        if (_uiState.value.browseResults.isNotEmpty() || _uiState.value.activeTab == OpenShelfTab.BROWSE) {
            reloadBrowse()
        }
    }

    fun moveLibraryFeedSection(id: LibraryFeedId, direction: Int) {
        updateFeedPrefs { prefs ->
            prefs.copy(libraryOrder = moveListItem(prefs.libraryOrder, id, direction))
        }
    }

    fun toggleLibraryFeedSection(id: LibraryFeedId) {
        updateFeedPrefs { prefs ->
            val hidden = prefs.libraryHidden.toMutableSet()
            if (id in hidden) {
                hidden.remove(id)
            } else {
                val visibleCount = prefs.libraryOrder.count { it !in hidden }
                if (visibleCount <= 1) return@updateFeedPrefs prefs
                hidden.add(id)
            }
            prefs.copy(libraryHidden = hidden)
        }
    }

    fun resetLibraryFeedPrefs() {
        updateFeedPrefs {
            it.copy(
                libraryOrder = LibraryFeedId.entries,
                libraryHidden = emptySet(),
            )
        }
    }

    fun moveMenuShortcut(id: MenuShortcutId, direction: Int) {
        updateFeedPrefs { prefs ->
            prefs.copy(menuOrder = moveListItem(prefs.menuOrder, id, direction))
        }
    }

    fun toggleMenuShortcut(id: MenuShortcutId) {
        updateFeedPrefs { prefs ->
            val hidden = prefs.menuHidden.toMutableSet()
            if (id in hidden) {
                hidden.remove(id)
            } else {
                val visibleCount = prefs.menuOrder.count { it !in hidden }
                if (visibleCount <= 1) return@updateFeedPrefs prefs
                hidden.add(id)
            }
            prefs.copy(menuHidden = hidden)
        }
    }

    fun resetMenuShortcuts() {
        updateFeedPrefs {
            it.copy(
                menuOrder = MenuShortcutId.entries,
                menuHidden = setOf(MenuShortcutId.CONTINUE_READING, MenuShortcutId.TOGGLE_THEME),
            )
        }
    }

    fun setFeedLangFilter(filter: FeedLangFilter) {
        updateFeedPrefs { it.copy(feedLangFilter = filter) }
        val langCode = when (filter) {
            FeedLangFilter.ALL -> null
            FeedLangFilter.BN -> "bn"
            FeedLangFilter.EN -> "en"
        }
        _uiState.update { it.copy(browseLanguage = langCode) }
        if (_uiState.value.browseResults.isNotEmpty() || _uiState.value.activeTab == OpenShelfTab.BROWSE) {
            reloadBrowse()
        }
    }

    fun setDefaultBrowseSort(sort: BookSort) {
        hasUserChangedBrowseSort = true
        updateFeedPrefs { it.copy(defaultBrowseSort = sort) }
        _uiState.update { it.copy(browseSort = sort) }
        if (_uiState.value.browseResults.isNotEmpty() || _uiState.value.activeTab == OpenShelfTab.BROWSE) {
            reloadBrowse()
        }
    }

    fun togglePreferredCategory(categoryName: String) {
        val clean = categoryName.trim()
        if (clean.isEmpty()) return
        updateFeedPrefs { prefs ->
            val next = prefs.preferredCategories.toMutableSet()
            if (clean in next) next.remove(clean) else next.add(clean)
            prefs.copy(preferredCategories = next)
        }
    }

    fun clearPreferredCategories() {
        updateFeedPrefs { it.copy(preferredCategories = emptySet()) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            store.saveHistory(emptyList(), currentUserId())
            _uiState.update { it.copy(history = emptyList()) }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // --- Account Data, Profile Editing, Quotas, Uploads, Reports, Public Profile, Legal, Mood & Admin ---

    fun loadAccountData(
        session: UserSession? = _uiState.value.prefs.session,
        forceRefresh: Boolean = false,
    ) {
        if (session == null) return
        viewModelScope.launch {
            runCatching {
                val activeSession = runCatching { ensureFreshSession(forceRefresh = false) }.getOrNull() ?: session
                val isAdminEmail = OpenShelfConfig.isAdminEmail(activeSession.email)
                if (isAdminEmail) {
                    runCatching {
                        api.promoteAdminRoleIfNeeded(
                            userId = activeSession.userId,
                            email = activeSession.email,
                            accessToken = activeSession.accessToken,
                        )
                    }
                }
                supervisorScope {
                    val profileDef = async { runCatching { api.fetchUserProfile(activeSession.userId, activeSession.accessToken, forceRefresh = forceRefresh) }.getOrNull() }
                    val quotaDef = async { runCatching { api.fetchMyQuota(activeSession.accessToken) }.getOrNull() }
                    val uploadsDef = async { runCatching { api.fetchMyUploads(activeSession.userId, activeSession.accessToken, forceRefresh = forceRefresh) }.getOrDefault(emptyList()) }
                    val notifsDef = async { runCatching { api.fetchUserNotifications(activeSession.userId, activeSession.accessToken) }.getOrDefault(emptyList()) }
                    val cloudBookmarksDef = async { runCatching { api.fetchUserBookmarks(activeSession.userId, activeSession.accessToken) }.getOrNull() }
                    val cloudLikesDef = async { runCatching { api.fetchUserLikedBookIds(activeSession.userId, activeSession.accessToken) }.getOrNull() }
                    val cloudVotesDef = async { runCatching { api.fetchUserVotedRequestIds(activeSession.userId, activeSession.accessToken) }.getOrNull() }
                    val continueDef = async { runCatching { api.fetchContinueReading(activeSession.userId, activeSession.accessToken) }.getOrNull() }
                    val myColsDef = async {
                        runCatching {
                            val coverLookup = coverLookupFromState(_uiState.value)
                            api.fetchMyCollections(activeSession.userId, activeSession.accessToken, coverLookup)
                        }.onFailure { err ->
                            logCloudSyncFailure("BooklistCloudFetch", err)
                        }.getOrNull()
                    }
                    val authorFollowsDef = async { runCatching { api.fetchUserAuthorFollows(activeSession.userId, activeSession.accessToken) }.getOrNull() }

                    val rawProfile = profileDef.await()
                    val profile = if (isAdminEmail && rawProfile != null && !rawProfile.isAdminOrMod) {
                        rawProfile.copy(role = "admin")
                    } else if (isAdminEmail && rawProfile == null) {
                        UserProfile(
                            id = activeSession.userId,
                            displayName = activeSession.displayName,
                            role = "admin",
                        )
                    } else {
                        rawProfile
                    }
                    val quota = quotaDef.await()
                    var uploads = uploadsDef.await()
                    val notifs = notifsDef.await()
                    val cloudBookmarkIds = cloudBookmarksDef.await()
                    val cloudLikedIds = cloudLikesDef.await()
                    val cloudVotedIds = cloudVotesDef.await()
                    val cloudContinueMap = continueDef.await()
                    val myColsPair = myColsDef.await()
                    val authorFollowsPair = authorFollowsDef.await()

                    // Resolve any missing Books referenced by cloud bookmarks / continue reading
                    val currentState = _uiState.value
                    val knownPool = (currentState.allCachedBooks + currentState.trendingBooks +
                        currentState.newestBooks + currentState.bookmarks + uploads).associateBy { it.id }
                    val neededIds = LinkedHashSet<String>()
                    cloudBookmarkIds?.forEach { id -> if (!knownPool.containsKey(id)) neededIds.add(id) }
                    cloudContinueMap?.keys?.forEach { id -> if (!knownPool.containsKey(id)) neededIds.add(id) }
                    val hydratedBooks = if (neededIds.isNotEmpty()) {
                        runCatching { api.fetchBooksByIds(neededIds.take(40)) }.getOrDefault(emptyList())
                    } else emptyList()
                    val fullPool = knownPool + hydratedBooks.associateBy { it.id }

                    // Whenever admin email is signed in/up, automatically approve pending books
                    if (isAdminEmail || profile?.isAdminOrMod == true) {
                        val pendingOwn = uploads.filter { it.status.equals("pending", ignoreCase = true) }
                        if (pendingOwn.isNotEmpty()) {
                            var approvedCount = 0
                            for (pending in pendingOwn) {
                                val ok = runCatching {
                                    api.approveBookAsAdminBestEffort(pending.id, activeSession.accessToken)
                                }.getOrDefault(false)
                                if (ok) approvedCount++
                            }
                            if (approvedCount > 0) {
                                uploads = runCatching {
                                    api.fetchMyUploads(activeSession.userId, activeSession.accessToken, forceRefresh = true)
                                }.getOrDefault(
                                    uploads.map { b ->
                                        if (b.status.equals("pending", ignoreCase = true)) b.copy(status = "approved") else b
                                    },
                                )
                                refreshHome(isUserPull = true)
                            }
                        }
                    }

                        var finalMergedColsForDisk: List<BookCollection>? = null
                        var pendingToUploadCols: List<BookCollection> = emptyList()
                        _uiState.update { state ->
                            val syncedAuthors = syncCreatedAuthorsFromUploads(state.createdAuthors, uploads)
                            if (syncedAuthors != state.createdAuthors) {
                                launch { store.saveCreatedAuthors(syncedAuthors, activeSession.userId) }
                            }
                            val mergedBookmarks = if (cloudBookmarkIds != null) {
                                val localOnly = state.bookmarks.filter { it.id.startsWith("local_") }
                                val byId = LinkedHashMap<String, Book>()
                                state.bookmarks.forEach { byId[it.id] = it }
                                cloudBookmarkIds.forEach { id ->
                                    fullPool[id]?.let { b -> byId.putIfAbsent(id, b) }
                                }
                                val combined = (localOnly + byId.values.filterNot { it.id.startsWith("local_") }).distinctBy { it.id }
                                if (combined != state.bookmarks) {
                                    launch { store.saveBookmarks(combined, activeSession.userId) }
                                }
                                combined
                            } else state.bookmarks

                            val mergedLikes = if (cloudLikedIds != null) {
                                val next = state.likedBookIds + cloudLikedIds
                                if (next != state.likedBookIds) {
                                    launch { store.saveLikedIds(next, activeSession.userId) }
                                }
                                next
                            } else state.likedBookIds

                            val mergedVoted = if (cloudVotedIds != null) {
                                val next = state.votedRequestIds + cloudVotedIds
                                if (next != state.votedRequestIds) {
                                    launch { store.saveVotedRequestIds(next, activeSession.userId) }
                                }
                                next
                            } else state.votedRequestIds

                            val mergedProgress = if (!cloudContinueMap.isNullOrEmpty()) {
                                val byBookId = state.readingProgress.associateBy { it.bookId }.toMutableMap()
                                var changed = false
                                cloudContinueMap.forEach { (bookId, pageOneBased) ->
                                    val zeroBased = (pageOneBased - 1).coerceAtLeast(0)
                                    val existing = byBookId[bookId]
                                    if (existing == null) {
                                        fullPool[bookId]?.let { b ->
                                            byBookId[bookId] = ReadingProgress(
                                                bookId = b.id,
                                                bookTitle = b.title,
                                                bookAuthor = b.author,
                                                coverUrl = b.coverUrl,
                                                lastPage = zeroBased,
                                                totalPages = (b.pages ?: 1).coerceAtLeast(zeroBased + 1),
                                                updatedAtMillis = System.currentTimeMillis(),
                                                localFilePath = b.localFilePath,
                                            )
                                            changed = true
                                        }
                                    }
                                }
                                if (changed) {
                                    val list = byBookId.values.sortedByDescending { it.updatedAtMillis }
                                    launch { store.saveReadingProgress(list, activeSession.userId) }
                                    list
                                } else state.readingProgress
                            } else state.readingProgress

                            val mergedLocalCols = if (myColsPair != null) {
                                val localOnes = state.localCollections.filter { it.isLocal || it.id.startsWith("local_") }
                                val cloudOwned = myColsPair.first
                                val combined = (cloudOwned + localOnes).distinctBy { it.id }
                                finalMergedColsForDisk = combined
                                pendingToUploadCols = localOnes
                                combined
                            } else state.localCollections

                            state.copy(
                                userProfile = profile,
                                userQuota = quota,
                                myUploads = uploads,
                                notifications = notifs,
                                createdAuthors = syncedAuthors,
                                bookmarks = mergedBookmarks,
                                likedBookIds = mergedLikes,
                                votedRequestIds = mergedVoted,
                                readingProgress = mergedProgress,
                                localCollections = mergedLocalCols,
                                savedPublicCollections = myColsPair?.second ?: state.savedPublicCollections,
                                followedAuthors = authorFollowsPair?.first ?: state.followedAuthors,
                                notifiedAuthors = authorFollowsPair?.second ?: state.notifiedAuthors,
                                allCachedBooks = if (hydratedBooks.isNotEmpty()) {
                                    mergeCatalogBooks(state.allCachedBooks, hydratedBooks)
                                } else state.allCachedBooks,
                            )
                        }

                        finalMergedColsForDisk?.let { combined ->
                            launch { persistCollectionsToDisk(combined, activeSession.userId) }
                        }
                        if (pendingToUploadCols.isNotEmpty()) {
                            launch {
                                pendingToUploadCols.forEach { pendingCol ->
                                    syncPendingLocalCollectionToCloud(
                                        tempCollection = pendingCol,
                                        userId = activeSession.userId,
                                        notifyOnError = false,
                                    )
                                }
                            }
                        }
                }
            }
        }
    }

    private fun syncCreatedAuthorsFromUploads(
        existing: List<CreatedAuthorEntry>,
        uploads: List<Book>,
    ): List<CreatedAuthorEntry> {
        if (uploads.isEmpty()) return existing
        val byKey = LinkedHashMap<String, CreatedAuthorEntry>()
        existing.forEach { entry ->
            val clean = entry.name.trim()
            if (clean.isNotBlank() && !clean.equals("Unknown", ignoreCase = true)) {
                byKey[clean.lowercase(Locale.US)] = entry
            }
        }
        uploads.forEach { book ->
            val clean = book.author.trim()
            if (clean.isNotBlank() && !clean.equals("Unknown", ignoreCase = true)) {
                val key = clean.lowercase(Locale.US)
                val cur = byKey[key]
                val bestAvatar = cur?.avatarUrl ?: book.authorAvatarUrl ?: book.coverUrl
                byKey[key] = if (cur == null) {
                    CreatedAuthorEntry(
                        name = clean,
                        avatarUrl = bestAvatar,
                        bookCount = 1,
                    )
                } else {
                    cur.copy(
                        avatarUrl = cur.avatarUrl ?: bestAvatar,
                        bookCount = maxOf(cur.bookCount, 1),
                    )
                }
            }
        }
        return byKey.values.toList()
    }

    fun updateProfile(displayName: String, username: String?, bio: String?) {
        if (_uiState.value.prefs.session == null) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                val usedSession = withFreshAuth { fresh ->
                    api.updateUserProfile(fresh.userId, displayName, username, bio, fresh.accessToken)
                    fresh.copy(displayName = displayName.trim().ifBlank { fresh.displayName })
                }
                store.saveSession(usedSession)
                _uiState.update { it.copy(prefs = it.prefs.copy(session = usedSession)) }
                loadAccountData(usedSession, forceRefresh = true)
                _uiState.update {
                    it.copy(snackbarMessage = if (isBn) "প্রোফাইল আপডেট হয়েছে" else "Profile updated")
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        snackbarMessage = HumanMessages.fromThrowable(
                            e, lang,
                            fallbackEn = "Couldn't update your profile right now.",
                            fallbackBn = "প্রোফাইল আপডেট করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun clearUploadError() {
        _uiState.update { it.copy(uploadError = null) }
    }

    fun clearExistingDuplicateBook() {
        duplicateCheckJob?.cancel()
        _uiState.update { it.copy(existingDuplicateBook = null, isCheckingDuplicatePdf = false) }
    }

    fun checkExistingBookByPdfHash(
        sha256: String?,
        titleGuess: String? = null,
        authorGuess: String? = null,
    ) {
        duplicateCheckJob?.cancel()
        val cleanSha = sha256?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.length == 64 }
        lastCheckedUploadSha256 = cleanSha
        if (cleanSha == null) {
            _uiState.update { it.copy(existingDuplicateBook = null, isCheckingDuplicatePdf = false) }
            return
        }
        duplicateCheckJob = viewModelScope.launch {
            _uiState.update { it.copy(isCheckingDuplicatePdf = true, existingDuplicateBook = null) }
            val tok = _uiState.value.prefs.session?.accessToken
            val found = runCatching {
                api.findExistingBookBySha256OrMetadata(
                    sha256 = cleanSha,
                    title = titleGuess,
                    author = authorGuess,
                    accessToken = tok,
                    allowTitleFallback = false,
                )
            }.getOrNull()
            _uiState.update { state ->
                val updatedCache = if (found != null && state.allCachedBooks.none { it.id == found.id }) {
                    mergeCatalogBooks(state.allCachedBooks, listOf(found), prioritizeIncoming = true)
                } else state.allCachedBooks
                state.copy(
                    isCheckingDuplicatePdf = false,
                    existingDuplicateBook = found,
                    allCachedBooks = updatedCache,
                )
            }
        }
    }

    fun receiveSharedPdfForUpload(uri: Uri, displayName: String? = null) {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.UPLOAD,
                activeReader = null,
                selectedBook = null,
                selectedCollection = null,
                showSpotlightSearch = false,
                uploadError = null,
                existingDuplicateBook = null,
                pendingUploadSource = PendingUploadSource.SharedUri(uri, displayName),
            )
        }
    }

    fun sendLocalPdfToUpload(file: File, displayName: String) {
        closeReader()
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.UPLOAD,
                selectedBook = null,
                selectedCollection = null,
                uploadError = null,
                existingDuplicateBook = null,
                pendingUploadSource = PendingUploadSource.LocalFile(file, displayName),
            )
        }
    }

    fun consumePendingUploadSource(token: Long) {
        _uiState.update { state ->
            if (state.pendingUploadSource?.token == token) {
                state.copy(pendingUploadSource = null)
            } else {
                state
            }
        }
    }

    fun cancelActiveUpload() {
        WorkManager.getInstance(getApplication()).cancelUniqueWork(BookUploadWorker.UNIQUE_WORK_NAME)
        pendingUploadSuccessCallback = null
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        _uploadProgressFlow.value = 0f
        _uiState.update {
            it.copy(
                isUploadingBook = false,
                uploadProgress = 0f,
                activeUploadTitle = null,
                activeUploadAuthor = null,
                activeUploadBytes = 0L,
                activeUploadPages = 0,
                snackbarMessage = if (isBn) "আপলোড বাতিল করা হয়েছে" else "Upload cancelled",
            )
        }
    }

    fun startNewEditionUpload(parentBook: Book) {
        _uiState.update {
            it.copy(
                activeTab = OpenShelfTab.UPLOAD,
                selectedBook = null,
                selectedCollection = null,
                uploadError = null,
                existingDuplicateBook = null,
                pendingEditionParentBook = parentBook,
            )
        }
    }

    fun clearPendingEditionParentBook() {
        _uiState.update { it.copy(pendingEditionParentBook = null) }
    }

    fun uploadBook(
        pdfFile: File,
        coverFile: File?,
        title: String,
        author: String,
        category: String,
        categoryId: Int?,
        language: String,
        description: String,
        publishedYear: Int?,
        editionLabel: String?,
        isPrivate: Boolean,
        hashtags: List<String> = emptyList(),
        precomputedSha256: String? = null,
        precomputedHeadHex: String? = null,
        ownedByStaging: Boolean = true,
        pageCount: Int = 0,
        authorAvatarUrl: String? = null,
        publishedDate: String? = null,
        editionNumber: Int? = null,
        parentBookId: String? = null,
        workGroupId: String? = null,
        onSuccess: () -> Unit,
    ) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }

        val cleanCategory = HashtagUtils.normalizeNicheName(category)
        val cleanAuthor = author.trim()
        val resolvedAuthorAvatar = authorAvatarUrl?.takeIf { it.isNotBlank() }
            ?: _uiState.value.authorDirectory.firstOrNull {
                it.name.equals(cleanAuthor, ignoreCase = true)
            }?.avatarUrl
        val cleanTags = hashtags
            .map(HashtagUtils::normalizeTagName)
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        val isBn = _uiState.value.prefs.lang == AppLang.BN

        // Auto-create/persist author & niche/tags immediately in local state & storage
        if (cleanAuthor.isNotBlank() && !cleanAuthor.equals("Unknown", ignoreCase = true)) {
            viewModelScope.launch {
                val uid = currentUserId()
                val existing = _uiState.value.createdAuthors
                val key = cleanAuthor.lowercase(Locale.US)
                val currentMatch = existing.firstOrNull { it.name.trim().lowercase(Locale.US) == key }
                val updatedCreated = if (currentMatch == null) {
                    listOf(
                        CreatedAuthorEntry(
                            name = cleanAuthor,
                            avatarUrl = resolvedAuthorAvatar,
                            bookCount = 1,
                        ),
                    ) + existing
                } else {
                    existing.map { entry ->
                        if (entry.name.trim().lowercase(Locale.US) == key) {
                            entry.copy(
                                avatarUrl = resolvedAuthorAvatar ?: entry.avatarUrl,
                                bookCount = entry.bookCount + 1,
                            )
                        } else entry
                    }
                }
                store.saveCreatedAuthors(updatedCreated, uid)
                _uiState.update { it.copy(createdAuthors = updatedCreated) }
            }
        }

        // Immediately surface any newly typed niche & hashtags in app suggestions/feed
        if (cleanCategory.isNotBlank() || cleanTags.isNotEmpty()) {
            _uiState.update { state ->
                val updatedCats = if (cleanCategory.isNotBlank() &&
                    state.categories.none { it.name.equals(cleanCategory, ignoreCase = true) }
                ) {
                    val slug = HashtagUtils.toSafeAsciiSlug(cleanCategory, prefix = "niche")
                    val localId = -(kotlin.math.abs(slug.hashCode()).coerceAtLeast(1))
                    state.categories + Category(id = localId, name = cleanCategory, slug = slug)
                } else {
                    state.categories
                }
                val existingTagLow = state.availableTags.map { it.name.lowercase() }.toSet()
                val extraTags = cleanTags
                    .filterNot { it.lowercase() in existingTagLow }
                    .map { t -> BookTag(id = 0L, slug = HashtagUtils.toSafeAsciiSlug(t, prefix = "tag"), name = t) }
                state.copy(
                    categories = updatedCats,
                    availableTags = (extraTags + state.availableTags).distinctBy { it.name.lowercase() }.take(120),
                )
            }
        }

        pendingUploadSuccessCallback = onSuccess
        val parentRef = parentBookId ?: _uiState.value.pendingEditionParentBook?.id
        val groupRef = workGroupId ?: _uiState.value.pendingEditionParentBook?.workGroupId ?: parentRef

        val inputData = BookUploadWorker.buildInputData(
            pdfFile = pdfFile,
            coverFile = coverFile,
            title = title.trim(),
            author = cleanAuthor,
            category = cleanCategory.ifBlank { "General" },
            categoryId = categoryId?.takeIf { it > 0 },
            language = language,
            description = description.trim(),
            hashtags = cleanTags,
            publishedYear = publishedYear,
            editionLabel = editionLabel?.trim()?.ifBlank { null },
            isPrivate = isPrivate,
            precomputedSha256 = precomputedSha256,
            precomputedHeadHex = precomputedHeadHex,
            ownedByStaging = ownedByStaging,
            isBn = isBn,
            pageCount = pageCount,
            authorAvatarUrl = resolvedAuthorAvatar,
            publishedDate = publishedDate?.trim()?.ifBlank { null },
            editionNumber = editionNumber,
            parentBookId = parentRef,
            workGroupId = groupRef,
        )

        val request = OneTimeWorkRequestBuilder<BookUploadWorker>()
            .setInputData(inputData)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .build()

        precomputedSha256?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.length == 64 }?.let {
            lastCheckedUploadSha256 = it
        }
        activeUploadWorkId = request.id
        _uploadProgressFlow.value = 0.05f
        _uiState.update {
            it.copy(
                isUploadingBook = true,
                uploadProgress = 0.05f,
                uploadError = null,
                existingDuplicateBook = null,
                activeUploadTitle = title.trim(),
                activeUploadAuthor = cleanAuthor,
                activeUploadPages = pageCount,
            )
        }
        viewModelScope.launch {
            val fileBytes = withContext(Dispatchers.IO) { pdfFile.length() }
            if (activeUploadWorkId == request.id) {
                _uiState.update { it.copy(activeUploadBytes = fileBytes) }
            }
        }

        WorkManager.getInstance(getApplication()).enqueueUniqueWork(
            BookUploadWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private fun handleUploadWorkInfo(info: WorkInfo) {
        val isBn = _uiState.value.prefs.lang == AppLang.BN
        when (info.state) {
            WorkInfo.State.ENQUEUED,
            WorkInfo.State.RUNNING,
            WorkInfo.State.BLOCKED,
            -> {
                activeUploadWorkId = info.id
                val prog = info.progress.getFloat(BookUploadWorker.KEY_PROGRESS, _uploadProgressFlow.value)
                    .coerceIn(0.05f, 0.99f)
                _uploadProgressFlow.value = prog
                val title = info.progress.getString(BookUploadWorker.KEY_TITLE)?.takeIf { it.isNotBlank() }
                    ?: _uiState.value.activeUploadTitle
                val author = info.progress.getString(BookUploadWorker.KEY_AUTHOR)
                    ?: _uiState.value.activeUploadAuthor
                val bytes = info.progress.getLong(BookUploadWorker.KEY_BYTES_TOTAL, _uiState.value.activeUploadBytes)
                val pages = info.progress.getInt(BookUploadWorker.KEY_PAGE_COUNT, _uiState.value.activeUploadPages)
                val current = _uiState.value
                if (!current.isUploadingBook ||
                    current.uploadError != null ||
                    current.activeUploadTitle != title ||
                    current.activeUploadAuthor != author ||
                    current.activeUploadBytes != bytes ||
                    current.activeUploadPages != pages
                ) {
                    _uiState.update {
                        it.copy(
                            isUploadingBook = true,
                            uploadError = null,
                            activeUploadTitle = title,
                            activeUploadAuthor = author,
                            activeUploadBytes = bytes,
                            activeUploadPages = pages,
                        )
                    }
                }
            }

            WorkInfo.State.SUCCEEDED -> {
                if (handledUploadWorkId == info.id) return
                val isOurActiveWork = activeUploadWorkId == info.id || _uiState.value.isUploadingBook
                handledUploadWorkId = info.id
                if (!isOurActiveWork) return
                activeUploadWorkId = null
                val cb = pendingUploadSuccessCallback
                pendingUploadSuccessCallback = null
                val autoApproved = info.outputData.getBoolean(BookUploadWorker.KEY_AUTO_APPROVED, false)
                val uploadedBookId = info.outputData.getString(BookUploadWorker.KEY_BOOK_ID)?.takeIf { it.isNotBlank() }
                val fulfillReq = _uiState.value.pendingFulfillRequest
                val isStaff = _uiState.value.userProfile?.isAdminOrMod == true
                if (uploadedBookId != null) {
                    newlyUploadedBookTimes[uploadedBookId] = System.currentTimeMillis()
                }
                _uploadProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isUploadingBook = false,
                        uploadProgress = 0f,
                        uploadError = null,
                        existingDuplicateBook = null,
                        pendingEditionParentBook = null,
                        pendingFulfillRequest = null,
                        activeUploadTitle = null,
                        activeUploadAuthor = null,
                        activeUploadBytes = 0L,
                        activeUploadPages = 0,
                        uploadSuccessToken = it.uploadSuccessToken + 1,
                        snackbarMessage = when {
                            fulfillReq != null && isStaff && isBn -> "বই আপলোড হয়েছে ও অনুরোধ পূরণ করা হচ্ছে!"
                            fulfillReq != null && isStaff -> "Uploaded & fulfilling request!"
                            fulfillReq != null && isBn -> "বই জমা হয়েছে — অনুমোদনের পর অনুরোধ পূরণ হবে।"
                            fulfillReq != null -> "Book submitted to fulfill '${fulfillReq.title}' (pending review)."
                            autoApproved && isBn -> "বইটি আপলোড ও স্বয়ংক্রিয়ভাবে অনুমোদিত হয়েছে!"
                            autoApproved -> "Book uploaded & automatically approved!"
                            isBn -> "বইটি সফলভাবে জমা হয়েছে!"
                            else -> "Book submitted successfully!"
                        },
                    )
                }
                if (fulfillReq != null && uploadedBookId != null && isStaff) {
                    adminFulfillRequest(fulfillReq.id, uploadedBookId)
                }
                cb?.invoke()
                api.invalidateBookCaches()
                api.invalidateCatalogMetadataCaches()
                authorMiniAppCache.clear()
                _uiState.value.prefs.session?.let { loadAccountData(it, forceRefresh = true) }
                refreshHome(isUserPull = true)
            }

            WorkInfo.State.FAILED -> {
                if (handledUploadWorkId == info.id) return
                val isOurActiveWork = activeUploadWorkId == info.id || _uiState.value.isUploadingBook
                handledUploadWorkId = info.id
                if (!isOurActiveWork) return
                val activeTitle = _uiState.value.activeUploadTitle
                val activeAuthor = _uiState.value.activeUploadAuthor
                activeUploadWorkId = null
                pendingUploadSuccessCallback = null
                val msg = info.outputData.getString(BookUploadWorker.KEY_ERROR)?.takeIf { it.isNotBlank() }
                    ?: if (isBn) "বইটি আপলোড করা যায়নি। আবার চেষ্টা করুন।" else "Couldn't upload your book right now. Please try again."
                val expired = info.outputData.getBoolean(BookUploadWorker.KEY_SESSION_EXPIRED, false)
                val existingBookId = info.outputData.getString(BookUploadWorker.KEY_EXISTING_BOOK_ID)
                    ?.takeIf { it.isNotBlank() }
                val cachedMatch = existingBookId?.let { targetId ->
                    val s = _uiState.value
                    (s.allCachedBooks + s.myUploads + s.bookmarks + s.trendingBooks + s.newestBooks + s.browseResults)
                        .firstOrNull { it.id == targetId }
                }
                _uploadProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isUploadingBook = false,
                        uploadProgress = 0f,
                        uploadError = msg,
                        existingDuplicateBook = cachedMatch ?: it.existingDuplicateBook,
                        showAuthDialog = it.showAuthDialog || expired,
                        snackbarMessage = msg,
                    )
                }
                val looksDuplicate = existingBookId != null ||
                    msg.contains("already", ignoreCase = true) ||
                    msg.contains("duplicate", ignoreCase = true) ||
                    msg.contains("database", ignoreCase = true) ||
                    msg.contains("ইতিমধ্যেই") ||
                    msg.contains("ডাটাবেসে")
                if (looksDuplicate) {
                    viewModelScope.launch {
                        val tok = _uiState.value.prefs.session?.accessToken
                        val resolved = existingBookId?.let { id ->
                            runCatching { api.fetchBookById(id, tok) }.getOrNull()
                        } ?: runCatching {
                            api.findExistingBookBySha256OrMetadata(
                                sha256 = lastCheckedUploadSha256,
                                title = activeTitle,
                                author = activeAuthor,
                                accessToken = tok,
                                allowTitleFallback = true,
                            )
                        }.getOrNull()
                        if (resolved != null) {
                            _uiState.update { state ->
                                val mergedCache = if (state.allCachedBooks.none { it.id == resolved.id }) {
                                    mergeCatalogBooks(state.allCachedBooks, listOf(resolved), prioritizeIncoming = true)
                                } else state.allCachedBooks
                                state.copy(
                                    existingDuplicateBook = resolved,
                                    allCachedBooks = mergedCache,
                                )
                            }
                        }
                    }
                }
            }

            WorkInfo.State.CANCELLED -> {
                if (handledUploadWorkId == info.id) return
                val isOurActiveWork = activeUploadWorkId == info.id || _uiState.value.isUploadingBook
                handledUploadWorkId = info.id
                if (!isOurActiveWork) return
                activeUploadWorkId = null
                pendingUploadSuccessCallback = null
                _uploadProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isUploadingBook = false,
                        uploadProgress = 0f,
                        activeUploadTitle = null,
                        activeUploadAuthor = null,
                        activeUploadBytes = 0L,
                        activeUploadPages = 0,
                    )
                }
            }
        }
    }

    private fun mergeDynamicCategories(
        dbCategories: List<Category>,
        books: List<Book>,
        existing: List<Category>,
    ): List<Category> {
        val byLower = LinkedHashMap<String, Category>()
        dbCategories.forEach { cat ->
            val key = cat.name.trim().lowercase()
            if (key.isNotEmpty()) byLower[key] = cat
        }
        // Preserve any real or user-created categories from books & previous state
        books.forEach { b ->
            val clean = HashtagUtils.normalizeNicheName(b.category)
            val key = clean.lowercase()
            if (key.isNotEmpty() && key != "local" && key !in byLower) {
                val slug = HashtagUtils.toSafeAsciiSlug(clean, prefix = "niche")
                val syntheticId = -(kotlin.math.abs(slug.hashCode()).coerceAtLeast(1))
                byLower[key] = Category(id = syntheticId, name = clean, slug = slug)
            }
        }
        existing.forEach { cat ->
            val key = cat.name.trim().lowercase()
            if (key.isNotEmpty() && key !in byLower) {
                byLower[key] = cat
            }
        }
        return byLower.values.toList()
    }

    private fun mergeDynamicTags(
        dbTags: List<BookTag>,
        books: List<Book>,
        existing: List<BookTag>,
    ): List<BookTag> {
        val byLower = LinkedHashMap<String, BookTag>()
        dbTags.forEach { t ->
            val key = t.name.trim().lowercase()
            if (key.isNotEmpty()) byLower[key] = t
        }
        books.forEach { b ->
            HashtagUtils.extractHashtags(b.description).forEach { tagName ->
                val key = tagName.lowercase()
                if (key.isNotEmpty() && key !in byLower) {
                    byLower[key] = BookTag(
                        id = 0L,
                        slug = HashtagUtils.toSafeAsciiSlug(tagName, prefix = "tag"),
                        name = tagName,
                    )
                }
            }
        }
        existing.forEach { t ->
            val key = t.name.trim().lowercase()
            if (key.isNotEmpty() && key !in byLower) {
                byLower[key] = t
            }
        }
        return byLower.values.take(120)
    }

    fun toggleBookVisibility(bookId: String, isPrivate: Boolean) {
        if (_uiState.value.prefs.session == null) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.setBookVisibility(bookId, isPrivate, fresh.accessToken) }
                _uiState.update { state ->
                    state.copy(
                        myUploads = state.myUploads.map { if (it.id == bookId) it.copy(isPrivate = isPrivate) else it },
                        selectedBook = if (state.selectedBook?.id == bookId) state.selectedBook.copy(isPrivate = isPrivate) else state.selectedBook,
                        snackbarMessage = if (isPrivate) {
                            if (isBn) "বইটি প্রাইভেট করা হয়েছে" else "Book set to Private"
                        } else {
                            if (isBn) "বইটি পাবলিক করা হয়েছে" else "Book set to Public"
                        },
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update book privacy.", "প্রাইভেসি পরিবর্তন করা যায়নি।"))
                }
            }
        }
    }

    fun deleteOwnBook(bookId: String) {
        if (_uiState.value.prefs.session == null) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.deleteOwnBook(bookId, fresh.accessToken) }
                _uiState.update { state ->
                    state.copy(
                        myUploads = state.myUploads.filterNot { it.id == bookId },
                        snackbarMessage = if (isBn) "বইটি মুছে ফেলা হয়েছে" else "Book permanently deleted",
                    )
                }
                authorMiniAppCache.clear()
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't delete this book.", "বইটি মুছে ফেলা যায়নি।"))
                }
            }
        }
    }

    fun submitBookReport(bookId: String, reason: String, details: String) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.submitBookReport(bookId, reason, details, fresh) }
                _uiState.update {
                    it.copy(snackbarMessage = if (isBn) "রিপোর্ট জমা হয়েছে। ধন্যবাদ!" else "Report submitted. Thank you!")
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't submit your report.", "রিপোর্ট পাঠানো যায়নি।"))
                }
            }
        }
    }

    fun openPublicProfile(idOrUsername: String) {
        _uiState.update {
            it.copy(
                publicProfile = null,
                publicProfileBooks = emptyList(),
                publicProfileCollections = emptyList(),
                publicProfileFollowerCount = 0,
                publicProfileIFollow = false,
                isLoadingPublicProfile = true,
            )
        }
        viewModelScope.launch {
            val session = _uiState.value.prefs.session
            val tok = session?.accessToken
            val profile = api.fetchPublicProfile(idOrUsername, tok)
            if (profile == null) {
                _uiState.update { it.copy(publicProfile = null, isLoadingPublicProfile = false) }
                return@launch
            }
            supervisorScope {
                val booksDef = async { runCatching { api.fetchPublicUploaderBooks(profile.id) }.getOrDefault(emptyList()) }
                val followDef = async { runCatching { api.fetchCreatorFollowState(profile.id, session?.userId, tok) }.getOrDefault(profile.followerCount to profile.iFollow) }
                val colsDef = async { runCatching { api.fetchPublicCollectionsByOwner(profile.id, tok) }.getOrDefault(emptyList()) }
                val books = booksDef.await().distinctBy { it.id }
                val (followers, iFollow) = followDef.await()
                val cols = colsDef.await().distinctBy { it.id }
                _uiState.update {
                    it.copy(
                        publicProfile = profile.copy(followerCount = followers, iFollow = iFollow),
                        publicProfileBooks = books,
                        publicProfileCollections = cols,
                        publicProfileFollowerCount = followers,
                        publicProfileIFollow = iFollow,
                        isLoadingPublicProfile = false,
                    )
                }
            }
        }
    }

    fun closePublicProfile() {
        _uiState.update {
            it.copy(
                publicProfile = null,
                publicProfileBooks = emptyList(),
                publicProfileCollections = emptyList(),
                publicProfileFollowerCount = 0,
                publicProfileIFollow = false,
                isLoadingPublicProfile = false,
            )
        }
    }

    fun toggleCreatorFollow() {
        val target = _uiState.value.publicProfile ?: return
        val session = _uiState.value.prefs.session
        if (session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        if (target.id == session.userId) return
        val wasFollowing = _uiState.value.publicProfileIFollow
        val prevCount = _uiState.value.publicProfileFollowerCount
        val nextFollowing = !wasFollowing
        val nextCount = if (nextFollowing) prevCount + 1 else (prevCount - 1).coerceAtLeast(0)
        _uiState.update {
            it.copy(
                publicProfileIFollow = nextFollowing,
                publicProfileFollowerCount = nextCount,
                publicProfile = it.publicProfile?.copy(iFollow = nextFollowing, followerCount = nextCount),
            )
        }
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                val confirmed = withFreshAuth { fresh ->
                    api.toggleCreatorFollow(
                        creatorId = target.id,
                        viewerUserId = fresh.userId,
                        currentlyFollowing = wasFollowing,
                        accessToken = fresh.accessToken,
                    )
                }
                _uiState.update {
                    it.copy(
                        snackbarMessage = if (confirmed) {
                            if (isBn) "${target.displayName}-কে অনুসরণ করছেন" else "Following ${target.displayName}"
                        } else {
                            if (isBn) "আনফলো করা হয়েছে" else "Unfollowed ${target.displayName}"
                        },
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update {
                    it.copy(
                        showAuthDialog = true,
                        publicProfileIFollow = wasFollowing,
                        publicProfileFollowerCount = prevCount,
                        snackbarMessage = e.message,
                    )
                }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update {
                    it.copy(
                        publicProfileIFollow = wasFollowing,
                        publicProfileFollowerCount = prevCount,
                        snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update follow state.", "অনুসরণ আপডেট করা যায়নি।"),
                    )
                }
            }
        }
    }

    fun loadAdminQueue(isUserPull: Boolean = false) {
        val session = _uiState.value.prefs.session ?: return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoadingAdmin = !isUserPull,
                    isRefreshingAdmin = isUserPull,
                )
            }
            runCatching {
                val activeSession = runCatching { ensureFreshSession(forceRefresh = false) }.getOrNull() ?: session
                supervisorScope {
                    val statsDef = async { runCatching { api.fetchAdminStats(activeSession.accessToken) }.getOrNull() }
                    val pendingDef = async { runCatching { api.fetchPendingBooks(activeSession.accessToken) }.getOrDefault(emptyList()) }
                    val reportsDef = async { runCatching { api.fetchAdminReports(activeSession.accessToken) }.getOrDefault(emptyList()) }
                    val catalogDef = async { runCatching { api.fetchAdminCatalogBooks(_uiState.value.adminCatalogQuery, activeSession.accessToken) }.getOrDefault(emptyList()) }
                    val requestsDef = async { runCatching { api.fetchBookRequests(60) }.getOrDefault(emptyList()) }
                    val catsDef = async { runCatching { api.adminGetAllCategories(activeSession.accessToken) }.getOrDefault(emptyList()) }
                    val usersDef = async { runCatching { api.adminGetAllUsers(_uiState.value.adminUsersQuery, activeSession.accessToken) }.getOrDefault(emptyList()) }

                    val isFullAdmin = _uiState.value.userProfile?.role?.equals("admin", ignoreCase = true) == true
                    val hfDef = if (isFullAdmin) {
                        async { runCatching { api.fetchAdminHfAccounts(activeSession.accessToken) }.getOrNull() }
                    } else null

                    _uiState.update {
                        it.copy(
                            adminStats = statsDef.await() ?: it.adminStats,
                            adminPendingBooks = pendingDef.await(),
                            adminReports = reportsDef.await(),
                            adminCatalogBooks = catalogDef.await(),
                            adminRequests = requestsDef.await(),
                            adminCategories = catsDef.await(),
                            adminUsers = usersDef.await(),
                            adminHfAccounts = hfDef?.await() ?: it.adminHfAccounts,
                            isLoadingAdmin = false,
                            isRefreshingAdmin = false,
                        )
                    }
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingAdmin = false, isRefreshingAdmin = false) }
            }
        }
    }

    fun searchAdminCatalogBooks(query: String) {
        _uiState.update { it.copy(adminCatalogQuery = query) }
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            runCatching {
                val list = withFreshAuth { fresh -> api.fetchAdminCatalogBooks(query, fresh.accessToken) }
                _uiState.update { it.copy(adminCatalogBooks = list) }
            }
        }
    }

    fun adminToggleBookVisibility(bookId: String, isPrivate: Boolean) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.setBookVisibility(bookId, isPrivate, fresh.accessToken) }
                _uiState.update { state ->
                    state.copy(
                        adminCatalogBooks = state.adminCatalogBooks.map { if (it.id == bookId) it.copy(isPrivate = isPrivate) else it },
                        adminPendingBooks = state.adminPendingBooks.map { if (it.id == bookId) it.copy(isPrivate = isPrivate) else it },
                        selectedBook = if (state.selectedBook?.id == bookId) state.selectedBook.copy(isPrivate = isPrivate) else state.selectedBook,
                        snackbarMessage = if (isPrivate) {
                            if (isBn) "বইটি প্রাইভেট করা হয়েছে" else "Book set to Private"
                        } else {
                            if (isBn) "বইটি পাবলিক করা হয়েছে" else "Book set to Public"
                        },
                    )
                }
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update visibility.", "দৃশ্যমানতা পরিবর্তন করা যায়নি।")) }
            }
        }
    }

    fun adminApproveBook(bookId: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminApproveBook(bookId, fresh.accessToken) }
                newlyUploadedBookTimes[bookId] = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        adminPendingBooks = it.adminPendingBooks.filterNot { b -> b.id == bookId },
                        adminCatalogBooks = it.adminCatalogBooks.map { b -> if (b.id == bookId) b.copy(status = "approved") else b },
                        snackbarMessage = if (isBn) "বইটি অনুমোদিত হয়েছে" else "Book approved",
                    )
                }
                authorMiniAppCache.clear()
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't approve this book.", "বইটি অনুমোদন করা যায়নি।")) }
            }
        }
    }

    fun adminRejectBook(bookId: String, reason: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminRejectBook(bookId, reason, fresh.accessToken) }
                _uiState.update {
                    it.copy(
                        adminPendingBooks = it.adminPendingBooks.filterNot { b -> b.id == bookId },
                        adminCatalogBooks = it.adminCatalogBooks.map { b -> if (b.id == bookId) b.copy(status = "rejected", rejectionReason = reason) else b },
                        snackbarMessage = if (isBn) "বইটি বাতিল করা হয়েছে" else "Book rejected",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't reject this book.", "বইটি বাতিল করা যায়নি।")) }
            }
        }
    }

    fun adminDeleteBook(bookId: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminDeleteBook(bookId, fresh.accessToken) }
                _uiState.update {
                    it.copy(
                        adminPendingBooks = it.adminPendingBooks.filterNot { b -> b.id == bookId },
                        adminCatalogBooks = it.adminCatalogBooks.filterNot { b -> b.id == bookId },
                        snackbarMessage = if (isBn) "বইটি স্থায়ীভাবে মুছে ফেলা হয়েছে" else "Book deleted",
                    )
                }
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't delete this book.", "বইটি মুছে ফেলা যায়নি।")) }
            }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminResolveReport(reportId, status, fresh.accessToken) }
                _uiState.update {
                    it.copy(
                        adminReports = it.adminReports.filterNot { r -> r.id == reportId },
                        snackbarMessage = if (isBn) "রিপোর্ট আপডেট হয়েছে" else "Report updated",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update this report.", "রিপোর্ট আপডেট করা যায়নি।")) }
            }
        }
    }

    fun adminFulfillRequest(requestId: String, bookId: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminFulfillRequest(requestId, bookId, fresh.accessToken) }
                _uiState.update { st ->
                    st.copy(
                        adminRequests = st.adminRequests.map { r ->
                            if (r.id == requestId) r.copy(status = "fulfilled", fulfilledBookId = bookId) else r
                        },
                        bookRequests = st.bookRequests.map { r ->
                            if (r.id == requestId) r.copy(status = "fulfilled", fulfilledBookId = bookId) else r
                        },
                        snackbarMessage = if (isBn) "অনুরোধটি পূরণ করা হয়েছে" else "Request fulfilled",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't fulfill request.", "অনুরোধটি পূরণ করা যায়নি।")) }
            }
        }
    }

    fun adminRejectRequest(requestId: String, reason: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        val targetPhotoIds = (_uiState.value.adminRequests + _uiState.value.bookRequests)
            .firstOrNull { it.id == requestId }
            ?.referenceImageUrls
            .orEmpty()
            .mapNotNull { OpenShelfApiClient.extractWorkerPhotoId(it) }
            .distinct()
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                var tok: String? = null
                withFreshAuth { fresh ->
                    tok = fresh.accessToken
                    api.adminRejectRequest(requestId, reason, fresh.accessToken)
                }
                val safeTok = tok
                if (!safeTok.isNullOrBlank() && targetPhotoIds.isNotEmpty()) {
                    targetPhotoIds.forEach { pid -> runCatching { api.deletePublicPhoto(pid, safeTok) } }
                }
                _uiState.update { st ->
                    st.copy(
                        adminRequests = st.adminRequests.map { r ->
                            if (r.id == requestId) r.copy(status = "rejected", rejectReason = reason) else r
                        },
                        bookRequests = st.bookRequests.map { r ->
                            if (r.id == requestId) r.copy(status = "rejected", rejectReason = reason) else r
                        },
                        snackbarMessage = if (isBn) "অনুরোধটি বাতিল করা হয়েছে" else "Request rejected",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't reject request.", "অনুরোধটি বাতিল করা যায়নি।")) }
            }
        }
    }

    fun adminCreateCategory(name: String, slug: String, kind: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        if (name.trim().isEmpty()) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                val updatedCats = withFreshAuth { fresh ->
                    api.adminCreateCategory(name, slug, kind, fresh.accessToken)
                    api.adminGetAllCategories(fresh.accessToken)
                }
                _uiState.update {
                    it.copy(
                        adminCategories = updatedCats,
                        snackbarMessage = if (isBn) "ক্যাটাগরি তৈরি হয়েছে" else "Category created",
                    )
                }
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't create category.", "ক্যাটাগরি তৈরি করা যায়নি।")) }
            }
        }
    }

    fun adminToggleCategoryActive(categoryId: Int, isActive: Boolean) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminUpdateCategoryActive(categoryId, isActive, fresh.accessToken) }
                _uiState.update { st ->
                    st.copy(
                        adminCategories = st.adminCategories.map { c ->
                            if (c.id == categoryId) c.copy(isActive = isActive) else c
                        },
                        snackbarMessage = if (isBn) "ক্যাটাগরি আপডেট হয়েছে" else "Category updated",
                    )
                }
                refreshHome(isUserPull = true)
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't update category.", "ক্যাটাগরি আপডেট করা যায়নি।")) }
            }
        }
    }

    fun searchAdminUsers(query: String) {
        _uiState.update { it.copy(adminUsersQuery = query) }
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            runCatching {
                val users = withFreshAuth { fresh -> api.adminGetAllUsers(query, fresh.accessToken) }
                _uiState.update { it.copy(adminUsers = users) }
            }
        }
    }

    fun adminBanUser(userId: String, reason: String?) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminBanUser(userId, reason, fresh.accessToken) }
                _uiState.update { st ->
                    st.copy(
                        adminUsers = st.adminUsers.map { u ->
                            if (u.id == userId) u.copy(banned = true, bannedReason = reason) else u
                        },
                        snackbarMessage = if (isBn) "ব্যবহারকারী ব্যান করা হয়েছে" else "Reader banned",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't ban reader.", "ব্যবহারকারী ব্যান করা যায়নি।")) }
            }
        }
    }

    fun adminUnbanUser(userId: String) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.isAdminOrMod != true) return
        viewModelScope.launch {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            try {
                withFreshAuth { fresh -> api.adminUnbanUser(userId, fresh.accessToken) }
                _uiState.update { st ->
                    st.copy(
                        adminUsers = st.adminUsers.map { u ->
                            if (u.id == userId) u.copy(banned = false, bannedReason = null) else u
                        },
                        snackbarMessage = if (isBn) "ব্যান তুলে নেওয়া হয়েছে" else "Reader unbanned",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                val lang = _uiState.value.prefs.lang
                _uiState.update { it.copy(snackbarMessage = HumanMessages.fromThrowable(e, lang, "Couldn't unban reader.", "ব্যান তুলে নেওয়া যায়নি।")) }
            }
        }
    }

    fun markAllNotificationsRead() {
        val session = _uiState.value.prefs.session ?: return
        viewModelScope.launch {
            val fresh = runCatching { ensureFreshSession(forceRefresh = false) }.getOrNull() ?: session
            api.markAllNotificationsRead(fresh.userId, fresh.accessToken)
            _uiState.update { state ->
                state.copy(notifications = state.notifications.map { it.copy(isRead = true) })
            }
        }
    }

    fun applyMoodPreset(preset: MoodPreset) {
        viewModelScope.launch {
            store.setPalette(preset.palette)
            store.setColorTone(preset.recommendedTone)
            _uiState.update { it.copy(showMoodModal = false) }
        }
    }

    fun dismissAnnouncement() {
        _uiState.update { it.copy(announcementDismissed = true) }
    }

    fun setMoodModalOpen(open: Boolean) {
        _uiState.update { it.copy(showMoodModal = open) }
    }

    fun setNotificationsOpen(open: Boolean) {
        _uiState.update { it.copy(showNotificationsDialog = open) }
    }

    fun openLegalDoc(doc: LegalDocKind) {
        _uiState.update { it.copy(activeLegalDoc = doc) }
    }

    fun closeLegalDoc() {
        _uiState.update { it.copy(activeLegalDoc = null) }
    }

    fun checkForAppUpdate(manual: Boolean = true) {
        if (!AppUpdateChecker.isConfigured() || _uiState.value.isCheckingUpdate) return
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            val app = getApplication<Application>()
            val result = AppUpdateChecker.checkLatestRelease(app)
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            result.onSuccess { info ->
                val (existingApk, existingApkLen) = withContext(Dispatchers.IO) {
                    val apk = if (info.isUpdateAvailable) AppUpdateChecker.findExistingValidApk(app, info) else null
                    apk to (apk?.length() ?: 0L)
                }
                val hasPerm = AppUpdateChecker.canRequestPackageInstalls(app)
                _uiState.update { state ->
                    val shouldOpenDialog = info.isUpdateAvailable &&
                        (manual || info.latestVersionCode > state.prefs.dismissedUpdateVersionCode)
                    val toast = if (!manual) {
                        state.snackbarMessage
                    } else if (info.isUpdateAvailable && info.certMatches) {
                        if (isBn) "নতুন ভার্সন পাওয়া গেছে: v${info.latestVersionName}" else "Update available: v${info.latestVersionName}"
                    } else if (info.isUpdateAvailable && !info.certMatches) {
                        if (isBn) "নতুন ভার্সন পাওয়া গেছে — ইনস্টলের আগে পুরোনো অ্যাপ মুছে নিন।" else "New version available — fresh install needed."
                    } else {
                        if (isBn) "আপনি সর্বশেষ ভার্সনটি ব্যবহার করছেন" else "You're already on the latest version"
                    }
                    state.copy(
                        isCheckingUpdate = false,
                        appUpdateInfo = info,
                        showUpdateDialog = shouldOpenDialog || state.showUpdateDialog,
                        downloadedUpdateApkPath = existingApk?.absolutePath
                            ?: if (state.appUpdateInfo?.latestVersionCode == info.latestVersionCode) state.downloadedUpdateApkPath else null,
                        updateTotalBytes = if (existingApk != null) existingApkLen else info.apkSizeBytes,
                        updateDownloadedBytes = existingApkLen,
                        updateDownloadProgress = if (existingApk != null) 1f else 0f,
                        updateDownloadError = null,
                        needsInstallPermission = existingApk != null && !hasPerm,
                        hasInstallPermission = hasPerm,
                        snackbarMessage = toast,
                    )
                }
            }.onFailure { err ->
                val lang = _uiState.value.prefs.lang
                _uiState.update { state ->
                    state.copy(
                        isCheckingUpdate = false,
                        snackbarMessage = if (manual) {
                            HumanMessages.fromThrowable(
                                throwable = err,
                                lang = lang,
                                fallbackEn = "Couldn't check for updates right now. Please try again later.",
                                fallbackBn = "এই মুহূর্তে আপডেট যাচাই করা যায়নি। একটু পর আবার চেষ্টা করুন।",
                            )
                        } else state.snackbarMessage,
                    )
                }
            }
        }
    }

    fun openUpdateDialog() {
        val info = _uiState.value.appUpdateInfo
        if (info != null && info.isUpdateAvailable) {
            _uiState.update { it.copy(showUpdateDialog = true) }
            val app = getApplication<Application>()
            viewModelScope.launch {
                val existingApk = withContext(Dispatchers.IO) {
                    AppUpdateChecker.findExistingValidApk(app, info)
                }
                val hasPerm = AppUpdateChecker.canRequestPackageInstalls(app)
                _uiState.update { state ->
                    state.copy(
                        downloadedUpdateApkPath = existingApk?.absolutePath ?: state.downloadedUpdateApkPath,
                        needsInstallPermission = (existingApk != null || state.downloadedUpdateApkPath != null) && !hasPerm,
                        hasInstallPermission = hasPerm,
                    )
                }
            }
        } else {
            checkForAppUpdate(manual = true)
        }
    }

    fun startInAppUpdateDownload() {
        val info = _uiState.value.appUpdateInfo ?: return
        if (_uiState.value.isDownloadingUpdate) return

        val app = getApplication<Application>()
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            val (existingApk, existingApkLen) = withContext(Dispatchers.IO) {
                val apk = AppUpdateChecker.findExistingValidApk(app, info)
                apk to (apk?.length() ?: 0L)
            }
            if (existingApk != null) {
                _uiState.update {
                    it.copy(
                        downloadedUpdateApkPath = existingApk.absolutePath,
                        updateDownloadProgress = 1f,
                        updateDownloadedBytes = existingApkLen,
                        updateTotalBytes = existingApkLen,
                        updateDownloadError = null,
                    )
                }
                installDownloadedUpdate(app)
                return@launch
            }
            BoooqdApkInstaller.reset()
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = true,
                    updateDownloadProgress = 0f,
                    updateDownloadedBytes = 0L,
                    updateTotalBytes = info.apkSizeBytes,
                    downloadedUpdateApkPath = null,
                    updateDownloadError = null,
                    needsInstallPermission = false,
                )
            }
            val result = AppUpdateChecker.downloadUpdateApk(
                context = app,
                info = info,
                onProgress = { downloaded, total ->
                    val frac = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _uiState.update { st ->
                        st.copy(
                            updateDownloadedBytes = downloaded,
                            updateTotalBytes = if (total > 0L) total else st.updateTotalBytes,
                            updateDownloadProgress = frac,
                        )
                    }
                },
            )
            result.onSuccess { apkFile ->
                val apkLen = withContext(Dispatchers.IO) { apkFile.length() }
                val hasPerm = AppUpdateChecker.canRequestPackageInstalls(app)
                _uiState.update { st ->
                    st.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 1f,
                        updateDownloadedBytes = apkLen,
                        updateTotalBytes = maxOf(st.updateTotalBytes, apkLen),
                        downloadedUpdateApkPath = apkFile.absolutePath,
                        updateDownloadError = null,
                        needsInstallPermission = !hasPerm,
                        hasInstallPermission = hasPerm,
                    )
                }
                if (hasPerm) {
                    installDownloadedUpdate(app)
                }
            }.onFailure { err ->
                val isBn = _uiState.value.prefs.lang == AppLang.BN
                val msg = HumanMessages.fromThrowable(
                    throwable = err,
                    lang = _uiState.value.prefs.lang,
                    fallbackEn = err.message?.takeIf { it.isNotBlank() && !it.contains("Exception") }
                        ?: "Update download failed. Please try again.",
                    fallbackBn = if (isBn) "আপডেট ডাউনলোড করা যায়নি। আবার চেষ্টা করুন।" else "Update download failed.",
                )
                _uiState.update { st ->
                    st.copy(
                        isDownloadingUpdate = false,
                        updateDownloadProgress = 0f,
                        updateDownloadError = msg,
                    )
                }
            }
        }
    }

    fun cancelInAppUpdateDownload() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _uiState.update {
            it.copy(
                isDownloadingUpdate = false,
                updateDownloadProgress = 0f,
                updateDownloadedBytes = 0L,
                updateDownloadError = null,
            )
        }
    }

    fun refreshInstallPermissionState(context: Context = getApplication()) {
        val hasPerm = AppUpdateChecker.canRequestPackageInstalls(context)
        val snap = _uiState.value
        val wasBlockedByPermission = snap.needsInstallPermission || (!snap.hasInstallPermission && !snap.downloadedUpdateApkPath.isNullOrBlank())
        val shouldAutoInstall = hasPerm && wasBlockedByPermission &&
            snap.updateInstallState.stage != InstallStage.INSTALLING &&
            snap.updateInstallState.stage != InstallStage.STAGING_APK &&
            snap.updateInstallState.stage != InstallStage.AWAITING_CONFIRMATION &&
            snap.updateInstallState.stage != InstallStage.SUCCEEDED
        _uiState.update { st ->
            st.copy(
                hasInstallPermission = hasPerm,
                needsInstallPermission = if (hasPerm) false else st.needsInstallPermission,
            )
        }
        if (shouldAutoInstall) {
            installDownloadedUpdate(context)
        }
    }

    fun openInstallPermissionSettings(context: Context) {
        val opened = AppUpdateChecker.launchInstallPermissionSettings(context)
        if (!opened) {
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            _uiState.update {
                it.copy(
                    snackbarMessage = if (isBn) "সেটিংস খোলা যায়নি।" else "Could not open install permission settings.",
                )
            }
        }
    }

    fun installDownloadedUpdate(context: Context) {
        val path = _uiState.value.downloadedUpdateApkPath
        val info = _uiState.value.appUpdateInfo
        viewModelScope.launch {
            val apkFile = withContext(Dispatchers.IO) {
                path?.let { java.io.File(it) }?.takeIf { it.exists() }
                    ?: info?.let { AppUpdateChecker.findExistingValidApk(context, it) }
            }

            if (apkFile == null) {
                _uiState.update {
                    it.copy(
                        downloadedUpdateApkPath = null,
                        updateDownloadProgress = 0f,
                    )
                }
                startInAppUpdateDownload()
                return@launch
            }

            if (!AppUpdateChecker.canRequestPackageInstalls(context)) {
                _uiState.update { it.copy(needsInstallPermission = true, hasInstallPermission = false) }
                return@launch
            }

            _uiState.update {
                it.copy(
                    needsInstallPermission = false,
                    hasInstallPermission = true,
                    updateDownloadError = null,
                )
            }
            val isBn = _uiState.value.prefs.lang == AppLang.BN
            BoooqdApkInstaller.installApk(context, apkFile, isBn = isBn)
        }
    }

    fun fallbackToSystemApkInstaller(context: Context) {
        val path = _uiState.value.downloadedUpdateApkPath ?: return
        val apkFile = File(path).takeIf { it.exists() } ?: return
        BoooqdApkInstaller.reset()
        AppUpdateChecker.launchApkInstaller(context, apkFile).onFailure { err ->
            val lang = _uiState.value.prefs.lang
            _uiState.update {
                it.copy(
                    updateDownloadError = HumanMessages.fromThrowable(
                        throwable = err,
                        lang = lang,
                        fallbackEn = "Couldn't open the Android installer.",
                        fallbackBn = "অ্যান্ড্রয়েড ইনস্টলার চালু করা যায়নি।",
                    ),
                )
            }
        }
    }

    fun consumePendingInstallConfirmIntent() {
        BoooqdApkInstaller.clearPendingConfirmIntent()
    }

    fun dismissUpdateDialog(suppressForVersion: Boolean = false) {
        val vc = _uiState.value.appUpdateInfo?.latestVersionCode ?: 0
        _uiState.update { it.copy(showUpdateDialog = false) }
        if (suppressForVersion && vc > 0) {
            viewModelScope.launch {
                store.setDismissedUpdateVersionCode(vc)
            }
        }
    }

    private fun recordHistory(book: Book) {
        viewModelScope.launch {
            val updated = listOf(book) + _uiState.value.history.filterNot { it.id == book.id }
            store.saveHistory(updated, currentUserId())
            _uiState.update { it.copy(history = updated) }
        }
    }

    private data class Tuple5<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )

    private fun existingPartSizeSafe(partFile: File): Long =
        _uiState.value.downloadRecords[partFile.name.removePrefix("book_").removeSuffix(".pdf.part")]?.downloadedBytes ?: 0L

    fun updateBookCover(book: Book, coverUri: Uri) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val lang = _uiState.value.prefs.lang
        val isBn = lang == AppLang.BN
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingBookCover = true) }
            var tempFile: File? = null
            try {
                tempFile = withContext(Dispatchers.IO) { prepareCompressedCoverFile(coverUri) }
                val coverFile = tempFile
                if (coverFile == null || !coverFile.exists() || coverFile.length() <= 0L) {
                    _uiState.update {
                        it.copy(
                            isUpdatingBookCover = false,
                            snackbarMessage = if (isBn) "ছবিটি পড়া যায়নি।" else "Couldn't read the selected image.",
                        )
                    }
                    return@launch
                }
                val maxCoverBytes = (_uiState.value.workerAppConfig?.maxCoverMb ?: 5)
                    .coerceAtLeast(1)
                    .toLong() * 1024L * 1024L
                val uploadedUrl = withFreshAuth { fresh ->
                    api.uploadBookCoverImage(
                        bookId = book.id,
                        imageFile = coverFile,
                        accessToken = fresh.accessToken,
                        maxCoverBytes = maxCoverBytes,
                    )
                }
                if (uploadedUrl.isNullOrBlank()) {
                    _uiState.update {
                        it.copy(
                            isUpdatingBookCover = false,
                            snackbarMessage = if (isBn) "কভার আপলোড ব্যর্থ হয়েছে।" else "Couldn't upload the cover image.",
                        )
                    }
                    return@launch
                }
                applyUpdatedCoverUrl(book.id, uploadedUrl)
                _uiState.update {
                    it.copy(
                        isUpdatingBookCover = false,
                        snackbarMessage = if (isBn) "বইয়ের কভার আপডেট হয়েছে।" else "Book cover updated.",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update {
                    it.copy(isUpdatingBookCover = false, showAuthDialog = true, snackbarMessage = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingBookCover = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't update cover.",
                            fallbackBn = "কভার আপডেট করা যায়নি।",
                        ),
                    )
                }
            } finally {
                runCatching { tempFile?.delete() }
            }
        }
    }

    fun deleteBookCover(book: Book) {
        if (_uiState.value.prefs.session == null) {
            _uiState.update { it.copy(showAuthDialog = true) }
            return
        }
        val lang = _uiState.value.prefs.lang
        val isBn = lang == AppLang.BN
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingBookCover = true) }
            try {
                withFreshAuth { fresh -> api.deleteBookCoverImage(book.id, fresh.accessToken) }
                applyUpdatedCoverUrl(book.id, null)
                _uiState.update {
                    it.copy(
                        isUpdatingBookCover = false,
                        snackbarMessage = if (isBn) "বইয়ের কভার সরানো হয়েছে।" else "Book cover removed.",
                    )
                }
            } catch (e: SessionExpiredException) {
                _uiState.update {
                    it.copy(isUpdatingBookCover = false, showAuthDialog = true, snackbarMessage = e.message)
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUpdatingBookCover = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't remove cover.",
                            fallbackBn = "কভার সরানো যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    private fun applyUpdatedCoverUrl(bookId: String, newCoverUrl: String?) {
        _uiState.update { state ->
            fun patch(b: Book): Book = if (b.id == bookId) b.copy(coverUrl = newCoverUrl) else b
            state.copy(
                selectedBook = state.selectedBook?.let(::patch),
                allCachedBooks = state.allCachedBooks.map(::patch),
                trendingBooks = state.trendingBooks.map(::patch),
                newestBooks = state.newestBooks.map(::patch),
                homeFeedBooks = state.homeFeedBooks.map(::patch),
                browseResults = state.browseResults.map(::patch),
                spotlightResults = state.spotlightResults.map(::patch),
                selectedCollectionBooks = state.selectedCollectionBooks.map(::patch),
                publicProfileBooks = state.publicProfileBooks.map(::patch),
                myUploads = state.myUploads.map(::patch),
                bookmarks = state.bookmarks.map(::patch),
                history = state.history.map(::patch),
                adminPendingBooks = state.adminPendingBooks.map(::patch),
                adminCatalogBooks = state.adminCatalogBooks.map(::patch),
                relatedBooks = state.relatedBooks.map(::patch),
                selectedBookEditions = state.selectedBookEditions.map(::patch),
            )
        }
    }

    private fun prepareCompressedCoverFile(uri: Uri): File? =
        prepareCompressedPhotoFile(
            uri = uri,
            prefix = "cover_edit_",
            maxSide = 960,
            maxTargetBytes = 220L * 1024L,
        )

    private fun prepareCompressedPhotoFile(
        uri: Uri,
        prefix: String,
        maxSide: Int,
        maxTargetBytes: Long,
    ): File? {
        val resolver = getApplication<Application>().contentResolver
        val mimeType = resolver.getType(uri)?.lowercase(Locale.US).orEmpty()
        if (mimeType.contains("svg")) return null
        val pathLower = uri.lastPathSegment?.lowercase(Locale.US).orEmpty()
        if (pathLower.endsWith(".svg") || pathLower.endsWith(".svgz")) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return null
        var sample = 1
        while (srcW / sample > maxSide * 2 || srcH / sample > maxSide * 2) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null
        val scale = minOf(maxSide.toFloat() / decoded.width, maxSide.toFloat() / decoded.height, 1f)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }
        val useWebp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R
        val ext = if (useWebp) "webp" else "jpg"
        val format = if (useWebp) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.JPEG
        val outFile = File(getApplication<Application>().cacheDir, "${prefix}${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(6)}.$ext")
        try {
            var quality = 86
            while (quality >= 52) {
                outFile.outputStream().use { fos -> scaled.compress(format, quality, fos) }
                if (outFile.length() <= maxTargetBytes) break
                quality -= 10
            }
            return outFile
        } finally {
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
        }
    }

    fun refreshAdminHfAccounts() {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.role?.equals("admin", ignoreCase = true) != true) return
        val lang = _uiState.value.prefs.lang
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHfAccounts = true) }
            try {
                val summary = withFreshAuth { fresh -> api.fetchAdminHfAccounts(fresh.accessToken) }
                _uiState.update { it.copy(adminHfAccounts = summary, isLoadingHfAccounts = false) }
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(isLoadingHfAccounts = false, showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingHfAccounts = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't load HF storage accounts.",
                            fallbackBn = "HF স্টোরেজ অ্যাকাউন্ট লোড করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun saveAdminHfAccount(
        token: String? = null,
        repo: String? = null,
        capacityGb: Double? = null,
        usedGb: Double? = null,
        label: String? = null,
        active: Boolean? = null,
        onSuccess: (() -> Unit)? = null,
    ) {
        if (_uiState.value.prefs.session == null) return
        if (_uiState.value.userProfile?.role?.equals("admin", ignoreCase = true) != true) return
        val lang = _uiState.value.prefs.lang
        val isBn = lang == AppLang.BN
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingHfAccount = true) }
            try {
                val savedRepo = withFreshAuth { fresh ->
                    api.upsertAdminHfAccount(
                        accessToken = fresh.accessToken,
                        token = token,
                        repo = repo,
                        capacityGb = capacityGb,
                        usedGb = usedGb,
                        label = label,
                        active = active,
                    )
                }
                _uiState.update {
                    it.copy(
                        isSavingHfAccount = false,
                        snackbarMessage = if (isBn) "HF স্টোরেজ সেভ হয়েছে: $savedRepo" else "Saved HF storage: $savedRepo",
                    )
                }
                onSuccess?.invoke()
                refreshAdminHfAccounts()
            } catch (e: SessionExpiredException) {
                _uiState.update { it.copy(isSavingHfAccount = false, showAuthDialog = true, snackbarMessage = e.message) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSavingHfAccount = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't save HF storage account.",
                            fallbackBn = "HF স্টোরেজ সেভ করা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    fun checkWorkerHealth(healthKey: String) {
        if (_uiState.value.userProfile?.role?.equals("admin", ignoreCase = true) != true) return
        val lang = _uiState.value.prefs.lang
        viewModelScope.launch {
            _uiState.update { it.copy(isCheckingHealth = true) }
            try {
                val status = api.fetchWorkerHealth(healthKey)
                _uiState.update { it.copy(workerHealth = status, isCheckingHealth = false) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isCheckingHealth = false,
                        snackbarMessage = HumanMessages.fromThrowable(
                            throwable = e,
                            lang = lang,
                            fallbackEn = "Couldn't check Worker health.",
                            fallbackBn = "সার্ভার স্ট্যাটাস দেখা যায়নি।",
                        ),
                    )
                }
            }
        }
    }

    companion object {
        private const val HOME_FEED_PAGE_SIZE = 10
        private const val MAX_CACHED_CATALOG_BOOKS = 600
        const val DOWNLOAD_UI_PROGRESS_STEP_BYTES = 5L * 1024L * 1024L

        fun shouldEmitDownloadUiProgress(
            downloadedBytes: Long,
            lastUpdatedBytes: Long,
            totalBytes: Long,
            minStepBytes: Long = DOWNLOAD_UI_PROGRESS_STEP_BYTES,
        ): Boolean {
            if (downloadedBytes <= lastUpdatedBytes) return false
            val reachedEnd = totalBytes > 0L && downloadedBytes >= totalBytes
            return reachedEnd || (downloadedBytes - lastUpdatedBytes) >= minStepBytes
        }

        private val UTC_ISO_SECONDS_FORMAT = ThreadLocal.withInitial {
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
                timeZone = java.util.TimeZone.getTimeZone("UTC")
            }
        }
    }
}
