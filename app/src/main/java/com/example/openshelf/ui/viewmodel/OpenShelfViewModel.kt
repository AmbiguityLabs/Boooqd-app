package com.example.openshelf.ui.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.openshelf.auth.GoogleIdResult
import com.example.openshelf.auth.NativeGoogleAuthManager
import com.example.openshelf.core.ActivePdfDocument
import com.example.openshelf.core.AnnotationHistoryController
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.PdfGateRangeStreamSource
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.data.BoooqdApkInstaller
import com.example.openshelf.data.CatalogDomainEvent
import com.example.openshelf.data.CrashLogEntry
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.HumanMessages
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.data.OpenShelfServiceRegistry
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.CreatedAuthorWithBooks
import com.example.openshelf.model.ReadingProgress
import com.example.openshelf.model.RemoteAppConfig
import com.example.openshelf.model.SiteSettings
import com.example.openshelf.model.UserSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class PendingExternalUri(
    val uri: Uri,
    val displayName: String,
    val isShareAction: Boolean,
)

class OpenShelfViewModel(application: Application) : AndroidViewModel(application) {
    internal val app = application
    internal val services = OpenShelfServiceRegistry.getInstance(application)
    internal val http = services.http
    internal val cache = services.cache
    internal val store = services.store
    internal val authRepo = services.authRepo
    internal val catalogRepo = services.catalogRepo
    internal val communityRepo = services.communityRepo
    internal val workerClient = services.workerClient
    internal val uploadCoordinator = services.uploadCoordinator

    internal val _uiState = MutableStateFlow(OpenShelfUiState(isLoadingHome = true))
    val uiState: StateFlow<OpenShelfUiState> = _uiState.asStateFlow()

    internal val _uploadProgressFlow = MutableStateFlow(0f)
    val uploadProgressFlow: StateFlow<Float> = _uploadProgressFlow.asStateFlow()

    internal val _activePdfDocument = MutableStateFlow<ActivePdfDocument?>(null)
    val activePdfDocument: StateFlow<ActivePdfDocument?> = _activePdfDocument.asStateFlow()

    internal val _isPdfLoading = MutableStateFlow(false)
    val isPdfLoading: StateFlow<Boolean> = _isPdfLoading.asStateFlow()

    internal val _pdfLoadError = MutableStateFlow<String?>(null)
    val pdfLoadError: StateFlow<String?> = _pdfLoadError.asStateFlow()

    internal val _crashLogCount = MutableStateFlow(0)
    val crashLogCount: StateFlow<Int> = _crashLogCount.asStateFlow()

    internal val _unreadCrashEntry = MutableStateFlow<CrashLogEntry?>(null)
    val unreadCrashEntry: StateFlow<CrashLogEntry?> = _unreadCrashEntry.asStateFlow()

    internal val _showCrashLogViewer = MutableStateFlow(false)
    val showCrashLogViewer: StateFlow<Boolean> = _showCrashLogViewer.asStateFlow()

    internal val _pendingExternalFilePrompt = MutableStateFlow<PendingExternalUri?>(null)
    val pendingExternalFilePrompt: StateFlow<PendingExternalUri?> = _pendingExternalFilePrompt.asStateFlow()

    internal val _openAuthUrlEvent = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val openAuthUrlEvent: SharedFlow<String> = _openAuthUrlEvent.asSharedFlow()

    internal val _shareFileEvent = MutableSharedFlow<Pair<File, String>>(extraBufferCapacity = 4)
    val shareFileEvent: SharedFlow<Pair<File, String>> = _shareFileEvent.asSharedFlow()

    internal val _exportBookFileEvent = MutableSharedFlow<Pair<Book, File>>(extraBufferCapacity = 4)
    val exportBookFileEvent: SharedFlow<Pair<Book, File>> = _exportBookFileEvent.asSharedFlow()

    internal val annotationController = AnnotationHistoryController()
    internal var remoteAppConfig: RemoteAppConfig = RemoteAppConfig()
    internal var siteSettings: SiteSettings = SiteSettings()

    internal var browseJob: Job? = null
    internal var spotlightJob: Job? = null
    internal var readerLoadJob: Job? = null
    internal var progressSyncJob: Job? = null
    internal var uploadJob: Job? = null
    internal val activeDownloadJobs = HashMap<String, Job>()
    internal var lastLoadedUserId: String? = null
    private var connectivityCallback: ConnectivityManager.NetworkCallback? = null

    init {
        observeStorePrefs()
        observeConnectivity()
        observeCacheInvalidations()
        observeInstallerState()
        bootstrapInitialData()
    }

    internal val isBn: Boolean
        get() = _uiState.value.prefs.lang == AppLang.BN

    internal fun currentScreenLabel(): String {
        val st = _uiState.value
        return when {
            st.activeReader != null -> "Reader: ${st.activeReader.book.title}"
            st.selectedBook != null -> "BookDetail: ${st.selectedBook.title}"
            st.selectedCollection != null -> "Collection: ${st.selectedCollection.name}"
            st.activeAuthorMiniApp != null -> "Author: ${st.activeAuthorMiniApp}"
            st.publicProfile != null -> "Profile: ${st.publicProfile.displayName}"
            st.activeLegalDoc != null -> "Legal: ${st.activeLegalDoc.name}"
            else -> "Tab: ${st.activeTab.name}"
        }
    }

    private fun observeStorePrefs() {
        viewModelScope.launch {
            val localCols = runCatching { store.getLocalCollections() }.getOrDefault(emptyList())
            val followed = runCatching { store.getFollowedAuthors() }.getOrDefault(emptySet())
            val notified = runCatching { store.getNotifiedAuthors() }.getOrDefault(emptySet())
            val created = runCatching { store.getCreatedAuthors() }.getOrDefault(emptyList())
            val showcase = runCatching { store.getShowcasePrefsMap() }.getOrDefault(emptyMap())
            val localProgress = runCatching { store.getLocalReadingProgress() }.getOrDefault(emptyList())
            _uiState.update { st ->
                st.copy(
                    localCollections = localCols,
                    followedAuthors = followed,
                    notifiedAuthors = notified,
                    createdAuthors = created,
                    showcasePrefsMap = showcase,
                    readingProgress = st.readingProgress.ifEmpty { localProgress },
                )
            }
            recomputeAuthorGroups()

            store.prefsFlow.collect { prefs ->
                cache.setAuthCacheScope(prefs.session?.userId)
                val prevUserId = lastLoadedUserId
                val nextUserId = prefs.session?.userId
                _uiState.update { it.copy(prefs = prefs) }
                if (nextUserId != prevUserId) {
                    lastLoadedUserId = nextUserId
                    if (nextUserId != null) {
                        refreshAuthenticatedUserState(prefs.session)
                    } else {
                        clearSignedInUserState()
                    }
                }
            }
        }
    }

    private fun observeConnectivity() {
        val cm = app.getSystemService(ConnectivityManager::class.java) ?: return
        val currentlyOffline = !isNetworkConnected(cm)
        _uiState.update { it.copy(isOffline = currentlyOffline) }
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val wasOffline = _uiState.value.isOffline
                _uiState.update { it.copy(isOffline = false) }
                if (wasOffline) {
                    viewModelScope.launch { refreshHome(silent = true) }
                }
            }

            override fun onLost(network: Network) {
                _uiState.update { it.copy(isOffline = !isNetworkConnected(cm)) }
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                _uiState.update { it.copy(isOffline = !isNetworkConnected(cm)) }
            }
        }
        connectivityCallback = cb
        runCatching { cm.registerDefaultNetworkCallback(cb) }
    }

    private fun isNetworkConnected(cm: ConnectivityManager): Boolean {
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun observeCacheInvalidations() {
        viewModelScope.launch {
            cache.events.collect { event ->
                when (event) {
                    CatalogDomainEvent.BOOKS_CHANGED -> {
                        delay(280L)
                        refreshHome(silent = true)
                        refreshBrowse(reset = true, silent = true)
                        _uiState.value.prefs.session?.let { s ->
                            val uploads = runCatching { catalogRepo.getMyUploads(s.userId) }.getOrNull()
                            if (uploads != null) {
                                _uiState.update { it.copy(myUploads = uploads) }
                            }
                        }
                    }
                    CatalogDomainEvent.COLLECTIONS_CHANGED -> {
                        delay(250L)
                        val pubCols = runCatching { communityRepo.getPublicCollections() }.getOrNull()
                        val session = _uiState.value.prefs.session
                        val mine = if (session != null) {
                            runCatching { communityRepo.getMyCollections(session.userId) }.getOrNull()
                        } else null
                        _uiState.update { st ->
                            val mergedLocal = if (mine != null) {
                                (mine.owned + st.localCollections.filter { it.isLocal }).distinctBy { it.id }
                            } else st.localCollections
                            st.copy(
                                publicCollections = pubCols ?: st.publicCollections,
                                localCollections = mergedLocal,
                                savedPublicCollections = mine?.saved ?: st.savedPublicCollections,
                            )
                        }
                    }
                    CatalogDomainEvent.REQUESTS_CHANGED -> {
                        delay(250L)
                        val reqs = runCatching { communityRepo.getTopRequests() }.getOrNull()
                        if (reqs != null) {
                            _uiState.update { it.copy(bookRequests = reqs, adminRequests = reqs) }
                        }
                    }
                    CatalogDomainEvent.CATEGORIES_CHANGED -> {
                        val cats = runCatching { catalogRepo.getCategories() }.getOrNull()
                        if (cats != null) {
                            _uiState.update { it.copy(categories = cats) }
                        }
                    }
                    CatalogDomainEvent.SITE_SETTINGS_CHANGED -> Unit
                }
            }
        }
    }

    private fun observeInstallerState() {
        viewModelScope.launch {
            BoooqdApkInstaller.state.collect { installState ->
                _uiState.update { it.copy(updateInstallState = installState) }
            }
        }
    }

    private fun bootstrapInitialData() {
        viewModelScope.launch {
            refreshOfflineStorageSnapshot()
            refreshCrashLogs(checkUnreadPrompt = true)
            refreshHome(silent = false)
            refreshBrowse(reset = true, silent = true)
            checkForAppUpdate(silent = true)
        }
    }

    fun setActiveTab(tab: OpenShelfTab, hubSection: Int? = null) {
        _uiState.update { st ->
            st.copy(
                activeTab = tab,
                activeHubSection = hubSection ?: st.activeHubSection,
            )
        }
        CrashLogStore.updateLastScreen(currentScreenLabel())
        if (tab == OpenShelfTab.ADMIN && _uiState.value.userProfile?.isAdminOrMod == true) {
            loadAdminDashboard(refresh = false)
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null, snackbarIsError = false) }
    }

    internal fun showSnackbar(message: String, isError: Boolean = false) {
        _uiState.update {
            it.copy(
                snackbarMessage = message,
                snackbarIsError = isError,
                snackbarToken = System.nanoTime(),
            )
        }
    }

    internal fun showErrorSnackbar(err: Throwable?, fallback: String? = null) {
        showSnackbar(friendlyError(err, fallback), isError = true)
    }

    internal fun friendlyError(err: Throwable?, fallback: String? = null): String =
        HumanMessages.toUserFriendlyError(
            err = err,
            lang = _uiState.value.prefs.lang,
            isOffline = _uiState.value.isOffline,
            fallback = fallback,
        )

    // ── Home, Catalog & Discovery ──

    fun refreshHome(silent: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isLoadingHome = it.homeFeedBooks.isEmpty() && it.trendingBooks.isEmpty(),
                        isRefreshingHome = it.homeFeedBooks.isNotEmpty() || it.trendingBooks.isNotEmpty(),
                        homeError = null,
                    )
                }
            }
            try {
                coroutineScope {
                    val cfgDeferred = async { runCatching { workerClient.getAppConfig() }.getOrNull() }
                    val siteDeferred = async { runCatching { catalogRepo.getSiteSettings() }.getOrNull() }
                    val catDeferred = async { runCatching { catalogRepo.getCategories() }.getOrNull() }
                    val tagsDeferred = async { runCatching { catalogRepo.getTags() }.getOrNull() }
                    val annDeferred = async { runCatching { catalogRepo.getActiveAnnouncement() }.getOrNull() }
                    val dismissedDeferred = async { runCatching { store.getDismissedAnnouncementId() }.getOrNull() }
                    val trendingDeferred = async { runCatching { catalogRepo.getTopDownloadedBooks(12) }.getOrNull() }
                    val newestDeferred = async { runCatching { catalogRepo.getRecentlyAddedBooks(12) }.getOrNull() }
                    val feedDeferred = async {
                        runCatching { catalogRepo.searchBooks(sort = BookSort.NEWEST, limit = 20, offset = 0) }.getOrNull()
                    }
                    val colDeferred = async { runCatching { communityRepo.getPublicCollections() }.getOrNull() }
                    val authorsDeferred = async { runCatching { communityRepo.getHomeAuthorsSummary(16) }.getOrNull() }
                    val reqDeferred = async { runCatching { communityRepo.getTopRequests(limit = 30) }.getOrNull() }
                    val topUsersDeferred = async { runCatching { communityRepo.getTopUsers(20) }.getOrNull() }

                    cfgDeferred.await()?.let { remoteAppConfig = it }
                    siteDeferred.await()?.let { siteSettings = it }
                    val categories = catDeferred.await()
                    val tags = tagsDeferred.await()
                    val announcement = annDeferred.await()
                    val dismissedId = dismissedDeferred.await()
                    val trending = trendingDeferred.await().orEmpty()
                    val newest = newestDeferred.await().orEmpty()
                    val feed = feedDeferred.await().orEmpty()
                    val collections = colDeferred.await()
                    val authors = authorsDeferred.await()
                    val requests = reqDeferred.await()
                    val topUsers = topUsersDeferred.await()

                    _uiState.update { st ->
                        val mergedCache = (trending + newest + feed + st.allCachedBooks).distinctBy { it.id }.take(180)
                        val remoteAuthorEntries = (authors ?: st.authors).map { a ->
                            CreatedAuthorEntry(
                                name = a.name,
                                avatarUrl = a.avatarUrl,
                                bookCount = a.bookCount,
                            )
                        }
                        st.copy(
                            isLoadingHome = false,
                            isRefreshingHome = false,
                            homeError = if (trending.isEmpty() && newest.isEmpty() && feed.isEmpty() && st.isOffline) {
                                friendlyError(null)
                            } else null,
                            trendingBooks = trending.ifEmpty { st.trendingBooks },
                            newestBooks = newest.ifEmpty { st.newestBooks },
                            homeFeedBooks = feed.ifEmpty { st.homeFeedBooks },
                            homeFeedOffset = feed.size,
                            hasMoreHomeFeed = feed.size >= 20,
                            allCachedBooks = mergedCache,
                            categories = categories ?: st.categories,
                            availableTags = tags ?: st.availableTags,
                            publicCollections = collections ?: st.publicCollections,
                            authors = authors ?: st.authors,
                            authorDirectory = authors ?: st.authorDirectory,
                            remoteAuthors = remoteAuthorEntries,
                            bookRequests = requests ?: st.bookRequests,
                            adminRequests = requests ?: st.adminRequests,
                            topUsers = topUsers ?: st.topUsers,
                            activeAnnouncement = announcement,
                            announcementDismissed = announcement != null && announcement.id == dismissedId,
                        )
                    }
                    recomputeAuthorGroups()
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update {
                    it.copy(
                        isLoadingHome = false,
                        isRefreshingHome = false,
                        homeError = friendlyError(t),
                    )
                }
            }
        }
    }

    fun loadMoreHomeFeed() {
        val current = _uiState.value
        if (current.isLoadingHomeFeed || !current.hasMoreHomeFeed) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHomeFeed = true, homeFeedError = null) }
            try {
                val next = catalogRepo.searchBooks(
                    sort = BookSort.NEWEST,
                    limit = 20,
                    offset = current.homeFeedOffset,
                )
                _uiState.update { st ->
                    val merged = (st.homeFeedBooks + next).distinctBy { it.id }
                    val allMerged = (st.allCachedBooks + next).distinctBy { it.id }.take(220)
                    st.copy(
                        homeFeedBooks = merged,
                        allCachedBooks = allMerged,
                        homeFeedOffset = st.homeFeedOffset + next.size,
                        hasMoreHomeFeed = next.size >= 20,
                        isLoadingHomeFeed = false,
                    )
                }
                recomputeAuthorGroups()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoadingHomeFeed = false, homeFeedError = friendlyError(t)) }
            }
        }
    }

    fun retryHomeFeed() {
        if (_uiState.value.homeFeedBooks.isEmpty()) refreshHome(silent = false) else loadMoreHomeFeed()
    }

    // ── Browse & Spotlight Search ──

    fun setBrowseQuery(query: String) {
        _uiState.update { it.copy(browseQuery = query) }
        refreshBrowse(reset = true, debounceMs = 240L)
    }

    fun setBrowseCategory(category: String?, switchToBrowse: Boolean = false) {
        _uiState.update { st ->
            st.copy(
                browseCategory = category,
                activeTab = if (switchToBrowse) OpenShelfTab.BROWSE else st.activeTab,
                preferBrowseCatalogToken = if (switchToBrowse) st.preferBrowseCatalogToken + 1 else st.preferBrowseCatalogToken,
            )
        }
        refreshBrowse(reset = true)
    }

    fun setBrowseLanguage(langCode: String?) {
        _uiState.update { it.copy(browseLanguage = langCode) }
        refreshBrowse(reset = true)
    }

    fun clearBrowseAuthor() {
        _uiState.update { it.copy(browseAuthor = null) }
        refreshBrowse(reset = true)
    }

    fun setBrowseSort(sort: BookSort) {
        _uiState.update { it.copy(browseSort = sort) }
        refreshBrowse(reset = true)
    }

    fun refreshBrowse(reset: Boolean = true, silent: Boolean = false, debounceMs: Long = 0L) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            val st = _uiState.value
            val offset = if (reset) 0 else st.browseResults.size
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isLoadingBrowse = reset && it.browseResults.isEmpty(),
                        isRefreshingBrowse = !reset || it.browseResults.isNotEmpty(),
                    )
                }
            }
            try {
                val cleanQ = st.browseQuery.trim()
                val tagFilter = if (cleanQ.startsWith("#") && cleanQ.length > 1) cleanQ.removePrefix("#") else null
                val textQuery = if (tagFilter != null) "" else cleanQ
                val catObj = st.categories.firstOrNull { it.name.equals(st.browseCategory, ignoreCase = true) }
                val rows = catalogRepo.searchBooks(
                    query = textQuery,
                    category = if (catObj == null) st.browseCategory else null,
                    categoryId = catObj?.id,
                    language = st.browseLanguage,
                    tag = tagFilter,
                    sort = st.browseSort,
                    limit = 24,
                    offset = offset,
                )
                _uiState.update { cur ->
                    val merged = if (reset) rows else (cur.browseResults + rows).distinctBy { it.id }
                    cur.copy(
                        browseResults = merged,
                        allCachedBooks = (cur.allCachedBooks + rows).distinctBy { it.id }.take(240),
                        hasMoreBrowse = rows.size >= 24,
                        isLoadingBrowse = false,
                        isRefreshingBrowse = false,
                    )
                }
                recomputeAuthorGroups()
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(isLoadingBrowse = false, isRefreshingBrowse = false) }
                if (!silent) showErrorSnackbar(t)
            }
        }
    }

    fun loadMoreBrowse() {
        val st = _uiState.value
        if (st.isLoadingBrowse || st.isRefreshingBrowse || !st.hasMoreBrowse) return
        refreshBrowse(reset = false)
    }

    fun setSpotlightOpen(open: Boolean) {
        _uiState.update { it.copy(showSpotlightSearch = open) }
        if (open && _uiState.value.spotlightQuery.isNotBlank()) {
            setSpotlightQuery(_uiState.value.spotlightQuery)
        }
    }

    fun setSpotlightQuery(query: String) {
        _uiState.update { it.copy(spotlightQuery = query) }
        spotlightJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            _uiState.update { it.copy(spotlightResults = emptyList(), isSpotlightSearching = false) }
            return
        }
        spotlightJob = viewModelScope.launch {
            _uiState.update { it.copy(isSpotlightSearching = true) }
            delay(220L)
            try {
                val tagFilter = if (trimmed.startsWith("#") && trimmed.length > 1) trimmed.removePrefix("#") else null
                val res = catalogRepo.searchBooks(
                    query = if (tagFilter != null) "" else trimmed,
                    tag = tagFilter,
                    sort = BookSort.POPULAR,
                    limit = 12,
                )
                _uiState.update { it.copy(spotlightResults = res, isSpotlightSearching = false) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(isSpotlightSearching = false) }
            }
        }
    }

    // ── Auth & Profile ──

    fun setAuthDialogOpen(open: Boolean) {
        _uiState.update { it.copy(showAuthDialog = open, authError = null) }
    }

    fun continueWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val session = authRepo.continueWithEmail(email, password)
                _uiState.update { it.copy(authLoading = false, showAuthDialog = false) }
                refreshAuthenticatedUserState(session)
                showSnackbar(if (isBn) "সফলভাবে সাইন ইন হয়েছে" else "Signed in successfully")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(authLoading = false, authError = friendlyError(t)) }
            }
        }
    }

    fun continueWithGoogle(activity: Activity?) {
        viewModelScope.launch {
            _uiState.update { it.copy(authLoading = true, authError = null) }
            try {
                val clientId = OpenShelfConfig.resolveGoogleClientId(
                    siteClientId = siteSettings.googleClientId,
                    workerClientId = remoteAppConfig.googleClientId,
                )
                if (activity != null && clientId.isNotBlank()) {
                    when (val res = NativeGoogleAuthManager.requestGoogleIdToken(activity, clientId)) {
                        is GoogleIdResult.Success -> {
                            val session = authRepo.signInWithGoogleIdToken(res.idToken, res.rawNonce)
                            _uiState.update { it.copy(authLoading = false, showAuthDialog = false) }
                            refreshAuthenticatedUserState(session)
                            showSnackbar(if (isBn) "Google দিয়ে সাইন ইন হয়েছে" else "Signed in with Google")
                            return@launch
                        }
                        is GoogleIdResult.Cancelled -> {
                            _uiState.update { it.copy(authLoading = false) }
                            return@launch
                        }
                        is GoogleIdResult.Failure -> {
                            // Fall through to OAuth PKCE in browser when Google ID token fails
                        }
                        is GoogleIdResult.NoCredentialsOrUnavailable -> Unit
                    }
                }
                val pkceUrl = authRepo.createGooglePkceAuthorizeUrl()
                _openAuthUrlEvent.tryEmit(pkceUrl)
                _uiState.update { it.copy(authLoading = false) }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { it.copy(authLoading = false, authError = friendlyError(t)) }
            }
        }
    }

    fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        val data = intent.data
        if (data != null && data.scheme == "boooqd" && data.host == "auth") {
            viewModelScope.launch {
                _uiState.update { it.copy(authLoading = true, authError = null) }
                try {
                    val session = authRepo.handleOAuthCallbackUri(data)
                    _uiState.update { it.copy(authLoading = false, showAuthDialog = false) }
                    if (session != null) {
                        refreshAuthenticatedUserState(session)
                        showSnackbar(if (isBn) "সফলভাবে সাইন ইন হয়েছে" else "Signed in successfully")
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (t: Throwable) {
                    _uiState.update { it.copy(authLoading = false, authError = friendlyError(t)) }
                }
            }
            return
        }

        val action = intent.action
        if (action == Intent.ACTION_VIEW && data != null) {
            handleExternalUri(data, isShareAction = false)
        } else if (action == Intent.ACTION_SEND) {
            @Suppress("DEPRECATION")
            val streamUri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM) ?: data
            if (streamUri != null) {
                handleExternalUri(streamUri, isShareAction = true)
            }
        }
    }

    fun signOut() {
        viewModelScope.launch {
            runCatching { authRepo.signOut() }
            clearSignedInUserState()
            showSnackbar(if (isBn) "সাইন আউট করা হয়েছে" else "Signed out")
        }
    }

    fun updateProfile(displayName: String, bio: String?, unusedAvatar: String? = null) {
        val session = _uiState.value.prefs.session ?: return
        viewModelScope.launch {
            try {
                val updated = authRepo.updateProfileDetails(session, displayName, bio)
                if (updated != null) {
                    _uiState.update { it.copy(userProfile = updated) }
                    showSnackbar(if (isBn) "প্রোফাইল আপডেট হয়েছে" else "Profile updated")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                showErrorSnackbar(t)
            }
        }
    }

    internal suspend fun refreshAuthenticatedUserState(session: UserSession) {
        try {
            val activeSession = authRepo.getValidSession() ?: session
            coroutineScope {
                val profileDef = async { runCatching { authRepo.getOrCreateProfile(activeSession) }.getOrNull() }
                val quotaDef = async { runCatching { workerClient.getMyQuota(activeSession.userId, activeSession.accessToken) }.getOrNull() }
                val bmIdsDef = async { runCatching { catalogRepo.getBookmarkedIds(session.userId) }.getOrNull() }
                val bmDef = async { runCatching { catalogRepo.getBookmarks(session.userId) }.getOrNull() }
                val lkDef = async { runCatching { catalogRepo.getLikedBookIds(session.userId) }.getOrNull() }
                val progDef = async { runCatching { catalogRepo.getContinueReading(session.userId) }.getOrNull() }
                val localProgDef = async { runCatching { store.getLocalReadingProgress() }.getOrDefault(emptyList()) }
                val histDef = async { runCatching { catalogRepo.getUserHistory(session.userId) }.getOrNull() }
                val uploadsDef = async { runCatching { catalogRepo.getMyUploads(session.userId) }.getOrNull() }
                val colsDef = async { runCatching { communityRepo.getMyCollections(session.userId) }.getOrNull() }
                val votesDef = async { runCatching { communityRepo.getVotedRequestIds(session.userId) }.getOrNull() }
                val followsDef = async { runCatching { communityRepo.getUserAuthorFollows(session.userId) }.getOrNull() }
                val notifsDef = async { runCatching { catalogRepo.getUserNotifications(session.userId) }.getOrNull() }

                val profile = profileDef.await()
                val quota = quotaDef.await()
                val bmIds = bmIdsDef.await() ?: emptySet()
                val bmBooks = bmDef.await() ?: emptyList()
                val lkIds = lkDef.await() ?: emptySet()
                val mergedProgress = ((progDef.await().orEmpty()) + localProgDef.await()).distinctBy { it.bookId }
                val hist = histDef.await() ?: emptyList()
                val uploads = uploadsDef.await() ?: emptyList()
                val myCols = colsDef.await()
                val votes = votesDef.await() ?: emptySet()
                val authorFollows = followsDef.await()
                val notifs = notifsDef.await() ?: emptyList()

                if (authorFollows != null && authorFollows.fromDb) {
                    store.saveFollowedAuthors(authorFollows.followed)
                    store.saveNotifiedAuthors(authorFollows.notified)
                }

                _uiState.update { st ->
                    val mergedLocalCols = if (myCols != null) {
                        (myCols.owned + st.localCollections.filter { it.isLocal }).distinctBy { it.id }
                    } else st.localCollections
                    st.copy(
                        userProfile = profile ?: st.userProfile,
                        userQuota = quota ?: st.userQuota,
                        bookmarkedIds = bmIds + bmBooks.map { it.id },
                        bookmarks = bmBooks,
                        likedBookIds = lkIds,
                        readingProgress = mergedProgress,
                        history = hist,
                        myUploads = uploads,
                        localCollections = mergedLocalCols,
                        savedPublicCollections = myCols?.saved ?: st.savedPublicCollections,
                        votedRequestIds = votes,
                        followedAuthors = authorFollows?.takeIf { it.fromDb }?.followed ?: st.followedAuthors,
                        notifiedAuthors = authorFollows?.takeIf { it.fromDb }?.notified ?: st.notifiedAuthors,
                        notifications = notifs,
                    )
                }
                recomputeAuthorGroups()
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            // Non-fatal auth hydration failure
        }
    }

    private fun clearSignedInUserState() {
        _uiState.update { st ->
            st.copy(
                userProfile = null,
                userQuota = null,
                bookmarkedIds = emptySet(),
                bookmarks = emptyList(),
                likedBookIds = emptySet(),
                history = emptyList(),
                myUploads = emptyList(),
                savedPublicCollections = emptyList(),
                localCollections = st.localCollections.filter { it.isLocal },
                votedRequestIds = emptySet(),
                notifications = emptyList(),
            )
        }
    }

    // ── Book Detail & Actions ──

    fun openBookDetail(book: Book) {
        _uiState.update {
            it.copy(
                selectedBook = book,
                isLoadingDetail = true,
                showSpotlightSearch = false,
                relatedBooks = emptyList(),
                bookReviews = emptyList(),
                selectedBookEditions = emptyList(),
                selectedBookPublicCollections = emptyList(),
            )
        }
        CrashLogStore.updateLastScreen(currentScreenLabel())
        viewModelScope.launch {
            try {
                coroutineScope {
                    val freshDef = async { runCatching { catalogRepo.getBookById(book.id) }.getOrNull() }
                    val relatedDef = async { runCatching { catalogRepo.getRelatedBooks(book.id) }.getOrDefault(emptyList()) }
                    val reviewsDef = async { runCatching { catalogRepo.getReviews(book.id) }.getOrDefault(emptyList()) }
                    val editionsDef = async { runCatching { catalogRepo.getBookEditions(book) }.getOrDefault(emptyList()) }
                    val pubColsDef = async { runCatching { communityRepo.getBookPublicCollections(book.id) }.getOrDefault(emptyList()) }
                    val userId = _uiState.value.prefs.session?.userId
                    val likedDef = async {
                        if (userId != null) runCatching { catalogRepo.isBookLiked(userId, book.id) }.getOrNull() else null
                    }

                    val fresh = freshDef.await() ?: book
                    val related = relatedDef.await()
                    val reviews = reviewsDef.await()
                    val editions = editionsDef.await()
                    val pubCols = pubColsDef.await()
                    val liked = likedDef.await()

                    _uiState.update { st ->
                        if (st.selectedBook?.id != book.id) st
                        else st.copy(
                            selectedBook = fresh,
                            relatedBooks = related,
                            bookReviews = reviews,
                            selectedBookEditions = editions,
                            selectedBookPublicCollections = pubCols,
                            likedBookIds = if (liked == true) st.likedBookIds + fresh.id else st.likedBookIds,
                            isLoadingDetail = false,
                        )
                    }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                _uiState.update { it.copy(isLoadingDetail = false) }
            }
        }
    }

    fun openBookById(bookId: String) {
        val cleanId = bookId.trim()
        if (cleanId.isEmpty()) return
        val cached = findBookInState(cleanId)
        if (cached != null) {
            openBookDetail(cached)
            return
        }
        viewModelScope.launch {
            val loaded = runCatching { catalogRepo.getBookById(cleanId) }.getOrNull()
            if (loaded != null) openBookDetail(loaded)
            else showSnackbar(if (isBn) "বইটি পাওয়া যায়নি" else "Book not found", isError = true)
        }
    }

    fun closeBookDetail() {
        _uiState.update { it.copy(selectedBook = null) }
        CrashLogStore.updateLastScreen(currentScreenLabel())
    }

    fun toggleBookmark(book: Book) {
        val session = _uiState.value.prefs.session
        if (session == null) {
            setAuthDialogOpen(true)
            return
        }
        val wasBookmarked = book.id in _uiState.value.bookmarkedIds
        val target = !wasBookmarked
        _uiState.update { st ->
            val nextIds = if (target) st.bookmarkedIds + book.id else st.bookmarkedIds - book.id
            val nextList = if (target) (listOf(book) + st.bookmarks).distinctBy { it.id } else st.bookmarks.filterNot { it.id == book.id }
            st.copy(bookmarkedIds = nextIds, bookmarks = nextList)
        }
        viewModelScope.launch {
            try {
                catalogRepo.setBookmark(session.userId, book.id, target)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { st ->
                    val revertIds = if (wasBookmarked) st.bookmarkedIds + book.id else st.bookmarkedIds - book.id
                    st.copy(bookmarkedIds = revertIds)
                }
                showErrorSnackbar(t)
            }
        }
    }

    fun toggleLike(book: Book) {
        val session = _uiState.value.prefs.session
        if (session == null) {
            setAuthDialogOpen(true)
            return
        }
        val wasLiked = book.id in _uiState.value.likedBookIds
        val target = !wasLiked
        _uiState.update { st ->
            val nextIds = if (target) st.likedBookIds + book.id else st.likedBookIds - book.id
            val delta = if (target) 1 else -1
            val updatedSel = st.selectedBook?.takeIf { it.id == book.id }?.let {
                it.copy(likeCount = (it.likeCount + delta).coerceAtLeast(0))
            }
            st.copy(likedBookIds = nextIds, selectedBook = updatedSel ?: st.selectedBook)
        }
        viewModelScope.launch {
            try {
                catalogRepo.setLike(session.userId, book.id, target)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                _uiState.update { st ->
                    val revertIds = if (wasLiked) st.likedBookIds + book.id else st.likedBookIds - book.id
                    st.copy(likedBookIds = revertIds)
                }
                showErrorSnackbar(t)
            }
        }
    }

    fun submitReview(rating: Int, body: String) {
        val session = _uiState.value.prefs.session ?: run {
            setAuthDialogOpen(true)
            return
        }
        val targetBook = _uiState.value.selectedBook ?: return
        viewModelScope.launch {
            try {
                val authorName = _uiState.value.userProfile?.displayName ?: session.displayName.ifBlank { "Reader" }
                val review = catalogRepo.addReview(targetBook.id, session.userId, authorName, rating, body)
                _uiState.update { st ->
                    if (st.selectedBook?.id != targetBook.id) st
                    else st.copy(bookReviews = listOf(review) + st.bookReviews)
                }
                showSnackbar(if (isBn) "রিভিউ প্রকাশিত হয়েছে" else "Review submitted")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                showErrorSnackbar(t)
            }
        }
    }

    fun reportBook(targetId: String, reason: String, details: String) {
        val session = _uiState.value.prefs.session ?: run {
            setAuthDialogOpen(true)
            return
        }
        viewModelScope.launch {
            try {
                catalogRepo.submitReport(session.userId, "book", targetId, reason, details)
                showSnackbar(if (isBn) "রিপোর্ট পাঠানো হয়েছে" else "Report submitted")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                showErrorSnackbar(t)
            }
        }
    }

    fun toggleBookPrivacy(bookId: String, isPrivate: Boolean) {
        viewModelScope.launch {
            try {
                val token = authRepo.getValidAccessToken() ?: run {
                    setAuthDialogOpen(true)
                    return@launch
                }
                val actual = workerClient.setBookVisibility(token, bookId, isPrivate)
                _uiState.update { st ->
                    st.copy(
                        selectedBook = st.selectedBook?.takeIf { it.id == bookId }?.copy(isPrivate = actual) ?: st.selectedBook,
                        myUploads = st.myUploads.map { if (it.id == bookId) it.copy(isPrivate = actual) else it },
                    )
                }
                showSnackbar(
                    if (actual) (if (isBn) "বইটি প্রাইভেট করা হয়েছে" else "Book set to private")
                    else (if (isBn) "বইটি পাবলিক করা হয়েছে" else "Book set to public"),
                )
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                showErrorSnackbar(t)
            }
        }
    }

    fun deleteOwnBook(bookId: String) {
        viewModelScope.launch {
            try {
                val token = authRepo.getValidAccessToken() ?: run {
                    setAuthDialogOpen(true)
                    return@launch
                }
                workerClient.deleteOwnBook(token, bookId)
                _uiState.update { st ->
                    st.copy(
                        selectedBook = st.selectedBook?.takeIf { it.id != bookId },
                        myUploads = st.myUploads.filterNot { it.id == bookId },
                        homeFeedBooks = st.homeFeedBooks.filterNot { it.id == bookId },
                        browseResults = st.browseResults.filterNot { it.id == bookId },
                    )
                }
                showSnackbar(if (isBn) "বই মুছে ফেলা হয়েছে" else "Book deleted")
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                showErrorSnackbar(t)
            }
        }
    }

    fun openUploadForEdition(parentBook: Book) {
        _uiState.update {
            it.copy(
                pendingEditionParentBook = parentBook,
                selectedBook = null,
                activeTab = OpenShelfTab.UPLOAD,
            )
        }
    }

    internal fun findBookInState(bookId: String): Book? {
        val st = _uiState.value
        val pools = listOf(
            listOfNotNull(st.selectedBook),
            st.homeFeedBooks,
            st.trendingBooks,
            st.newestBooks,
            st.browseResults,
            st.bookmarks,
            st.history,
            st.myUploads,
            st.allCachedBooks,
            st.selectedCollectionBooks,
            st.activeAuthorMiniAppBooks,
            st.publicProfileBooks,
        )
        for (pool in pools) {
            pool.firstOrNull { it.id == bookId }?.let { return it }
        }
        return st.downloadRecords[bookId]?.book
    }

    internal fun recomputeAuthorGroups() {
        val st = _uiState.value
        val allBooks = (st.homeFeedBooks + st.trendingBooks + st.newestBooks + st.browseResults + st.myUploads + st.allCachedBooks)
            .distinctBy { it.id }
        val byAuthorKey = allBooks.groupBy { BookArchiveMetaCodec.normalizeAuthorKey(it.author) }
        val combinedMeta = (st.remoteAuthors + st.createdAuthors).distinctBy {
            BookArchiveMetaCodec.normalizeAuthorKey(it.name)
        }
        val groups = combinedMeta.mapNotNull { entry ->
            val key = BookArchiveMetaCodec.normalizeAuthorKey(entry.name)
            if (key.isEmpty()) return@mapNotNull null
            val books = byAuthorKey[key].orEmpty()
            CreatedAuthorWithBooks(
                name = entry.name,
                avatarUrl = entry.avatarUrl ?: books.firstOrNull { !it.authorAvatarUrl.isNullOrBlank() }?.authorAvatarUrl,
                books = books,
            )
        }
        _uiState.update { it.copy(userCreatedAuthorGroups = groups) }
    }

    override fun onCleared() {
        super.onCleared()
        connectivityCallback?.let { cb ->
            runCatching {
                app.getSystemService(ConnectivityManager::class.java)?.unregisterNetworkCallback(cb)
            }
        }
        _activePdfDocument.value?.close()
    }
}
