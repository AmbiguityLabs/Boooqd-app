package com.example.openshelf.ui.viewmodel

import androidx.lifecycle.viewModelScope
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.data.BoooqdApkInstaller
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.data.UploadBookRequest
import com.example.openshelf.model.AppLangSetting
import com.example.openshelf.model.AppThemeSetting
import com.example.openshelf.model.AuthorShowcasePrefs
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookArchiveEmbeddedMeta
import com.example.openshelf.model.BookArchiveMetaCodec
import com.example.openshelf.model.BookSort
import com.example.openshelf.model.BrandPalette
import com.example.openshelf.model.ColorTone
import com.example.openshelf.model.CreatedAuthorEntry
import com.example.openshelf.model.ExploreFeedSectionId
import com.example.openshelf.model.FeedLangFilter
import com.example.openshelf.model.FeedPreferences
import com.example.openshelf.model.HeroFeedMode
import com.example.openshelf.model.HomeFeedSectionId
import com.example.openshelf.model.LibraryFeedId
import com.example.openshelf.model.MenuShortcutId
import com.example.openshelf.model.MoodPreset
import com.example.openshelf.model.NotebookWorkspacePrefs
import com.example.openshelf.model.PdfFitMode
import com.example.openshelf.model.PdfInvertMode
import com.example.openshelf.model.PdfViewMode
import com.example.openshelf.model.ReaderTheme
import com.example.openshelf.model.resolveAppLang
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.File
import java.util.Locale

// ── Upload Flow ──

fun OpenShelfViewModel.checkDuplicateForUpload(sha256: String?, titleGuess: String?, authorGuess: String?) {
    viewModelScope.launch {
        _uiState.update { it.copy(isCheckingDuplicatePdf = true) }
        try {
            val dup = catalogRepo.findDuplicateBook(sha256, titleGuess, authorGuess)
            _uiState.update { it.copy(existingDuplicateBook = dup, isCheckingDuplicatePdf = false) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _uiState.update { it.copy(isCheckingDuplicatePdf = false) }
        }
    }
}

fun OpenShelfViewModel.clearDuplicateUpload() {
    _uiState.update { it.copy(existingDuplicateBook = null) }
}

fun OpenShelfViewModel.clearUploadError() {
    _uiState.update { it.copy(uploadError = null) }
}

fun OpenShelfViewModel.consumePendingUploadSource(token: Long) {
    _uiState.update { st ->
        if (st.pendingUploadSource?.token == token || st.pendingUploadSource != null) {
            st.copy(pendingUploadSource = null)
        } else st
    }
}

fun OpenShelfViewModel.clearPendingEdition() {
    _uiState.update { it.copy(pendingEditionParentBook = null) }
}

fun OpenShelfViewModel.cancelActiveUpload() {
    uploadJob?.cancel()
    uploadJob = null
    _uploadProgressFlow.value = 0f
    _uiState.update {
        it.copy(
            isUploadingBook = false,
            activeUploadTitle = null,
            activeUploadAuthor = null,
            activeUploadBytes = 0L,
            activeUploadPages = 0,
        )
    }
}

fun OpenShelfViewModel.executeBookUpload(
    pdfFile: File,
    coverFile: File?,
    title: String,
    author: String,
    category: String,
    categoryId: Int?,
    language: String,
    description: String,
    hashtags: List<String>,
    publishedYear: Int?,
    editionLabel: String?,
    isPrivate: Boolean,
    precomputedSha256: String?,
    @Suppress("UNUSED_PARAMETER") precomputedHeadHex: String?,
    ownedByStaging: Boolean,
    pageCount: Int,
    authorAvatarUrl: String?,
    publishedDate: String?,
    editionNumber: Int?,
    parentBookId: String?,
    workGroupId: String?,
    onSuccess: () -> Unit,
) {
    if (_uiState.value.prefs.session == null) {
        setAuthDialogOpen(true)
        return
    }
    uploadJob?.cancel()
    uploadJob = viewModelScope.launch {
        _uploadProgressFlow.value = 0f
        _uiState.update {
            it.copy(
                isUploadingBook = true,
                uploadError = null,
                activeUploadTitle = title,
                activeUploadAuthor = author,
                activeUploadBytes = pdfFile.length(),
                activeUploadPages = pageCount,
            )
        }
        try {
            val req = UploadBookRequest(
                sourceFile = pdfFile,
                customCoverFile = coverFile,
                title = title,
                author = author,
                category = category,
                categoryId = categoryId,
                language = language,
                description = description,
                hashtags = hashtags,
                publishedYear = publishedYear,
                editionLabel = editionLabel,
                isPrivate = isPrivate,
                precomputedSha256 = precomputedSha256,
                ownedByStaging = ownedByStaging,
                pageCount = pageCount,
                authorAvatarUrl = authorAvatarUrl,
                publishedDate = publishedDate,
                editionNumber = editionNumber,
                parentBookId = parentBookId,
                workGroupId = workGroupId,
            )
            val result = uploadCoordinator.executeUpload(req) { p ->
                _uploadProgressFlow.value = p
            }
            if (result.alreadyExisted && result.existingBook != null) {
                _uploadProgressFlow.value = 0f
                _uiState.update {
                    it.copy(
                        isUploadingBook = false,
                        existingDuplicateBook = result.existingBook,
                        activeUploadTitle = null,
                    )
                }
                return@launch
            }
            val session = _uiState.value.prefs.session
            if (session != null) {
                val quota = runCatching { workerClient.getMyQuota(session.userId, session.accessToken, forceRefresh = true) }.getOrNull()
                val uploads = runCatching { catalogRepo.getMyUploads(session.userId) }.getOrNull()
                _uiState.update { st ->
                    st.copy(
                        userQuota = quota ?: st.userQuota,
                        myUploads = uploads ?: st.myUploads,
                    )
                }
            }
            _uploadProgressFlow.value = 1f
            _uiState.update {
                it.copy(
                    isUploadingBook = false,
                    pendingEditionParentBook = null,
                    uploadSuccessToken = it.uploadSuccessToken + 1,
                    activeUploadTitle = null,
                )
            }
            onSuccess()
            showSnackbar(if (isBn) "বই সফলভাবে আপলোড হয়েছে!" else "Book uploaded successfully!")
        } catch (ce: CancellationException) {
            _uploadProgressFlow.value = 0f
            _uiState.update { it.copy(isUploadingBook = false, activeUploadTitle = null) }
            throw ce
        } catch (t: Throwable) {
            val msg = friendlyError(t)
            _uploadProgressFlow.value = 0f
            _uiState.update {
                it.copy(
                    isUploadingBook = false,
                    uploadError = msg,
                    activeUploadTitle = null,
                )
            }
        }
    }
}

// ── Preferences, Mood, Theme & Feed Customization ──

fun OpenShelfViewModel.updateThemeSetting(theme: AppThemeSetting) {
    viewModelScope.launch { store.updateAppearance(themeSetting = theme) }
}

fun OpenShelfViewModel.updateBrandPalette(palette: BrandPalette) {
    viewModelScope.launch { store.updateAppearance(palette = palette) }
}

fun OpenShelfViewModel.updateColorTone(tone: ColorTone) {
    viewModelScope.launch { store.updateAppearance(colorTone = tone) }
}

fun OpenShelfViewModel.applyMoodPreset(preset: MoodPreset) {
    _uiState.update { it.copy(showMoodModal = false) }
    viewModelScope.launch {
        store.updateAppearance(palette = preset.palette, colorTone = preset.tone)
    }
}

fun OpenShelfViewModel.updateLangSetting(setting: AppLangSetting) {
    val resolved = resolveAppLang(setting)
    _uiState.update { it.copy(prefs = it.prefs.copy(langSetting = setting, lang = resolved)) }
    viewModelScope.launch { store.updateAppearance(langSetting = setting) }
}

fun OpenShelfViewModel.toggleBengaliDigits(enabled: Boolean) {
    viewModelScope.launch { store.updateAppearance(bengaliDigits = enabled) }
}

fun OpenShelfViewModel.toggleUploadCloudAnimation(enabled: Boolean) {
    viewModelScope.launch { store.updateAppearance(uploadCloudAnimationEnabled = enabled) }
}

fun OpenShelfViewModel.updateExternalFilePrefs(
    openWith: ExternalFileActionPref? = null,
    shareTo: ExternalFileActionPref? = null,
) {
    viewModelScope.launch { store.saveExternalFilePrefs(openWithPref = openWith, shareToPref = shareTo) }
}

fun OpenShelfViewModel.updateReaderPrefs(
    readerTheme: ReaderTheme? = null,
    viewMode: PdfViewMode? = null,
    fitMode: PdfFitMode? = null,
    invertMode: PdfInvertMode? = null,
    warmth: Float? = null,
    doubleTapZoom: Float? = null,
    tapZones: Boolean? = null,
    keepScreenOn: Boolean? = null,
) {
    viewModelScope.launch {
        store.saveReaderPrefs(
            readerTheme = readerTheme,
            viewMode = viewMode,
            fitMode = fitMode,
            invertMode = invertMode,
            warmth = warmth,
            doubleTapZoom = doubleTapZoom,
            tapZones = tapZones,
            keepScreenOn = keepScreenOn,
        )
    }
}

fun OpenShelfViewModel.updateNotebookPrefs(prefs: NotebookWorkspacePrefs) {
    viewModelScope.launch { store.saveNotebookPrefs(prefs) }
}

fun OpenShelfViewModel.updateFeedPrefs(transform: (FeedPreferences) -> FeedPreferences) {
    val next = transform(_uiState.value.prefs.feedPrefs)
    _uiState.update { it.copy(prefs = it.prefs.copy(feedPrefs = next)) }
    viewModelScope.launch {
        store.saveFeedPrefs(next)
        _uiState.value.prefs.session?.let { session ->
            val json = JSONObject()
                .put("heroMode", next.heroMode.name)
                .put("feedLangFilter", next.feedLangFilter.name)
                .put("defaultBrowseSort", next.defaultBrowseSort.name)
            runCatching { authRepo.updateProfilePreferences(session, json) }
        }
    }
}

fun <T> moveListItem(list: List<T>, item: T, delta: Int): List<T> {
    val idx = list.indexOf(item)
    val target = (idx + delta).coerceIn(0, list.lastIndex)
    if (idx < 0 || idx == target) return list
    val m = list.toMutableList()
    val moved = m.removeAt(idx)
    m.add(target, moved)
    return m
}

fun OpenShelfViewModel.moveHomeFeedSection(id: HomeFeedSectionId, delta: Int) =
    updateFeedPrefs { it.copy(homeOrder = moveListItem(it.homeOrder, id, delta)) }

fun OpenShelfViewModel.toggleHomeFeedSection(id: HomeFeedSectionId) =
    updateFeedPrefs { f ->
        val next = if (id in f.homeHidden) f.homeHidden - id else f.homeHidden + id
        f.copy(homeHidden = FeedPreferences.normalizeHidden(next, f.homeOrder))
    }

fun OpenShelfViewModel.resetHomeFeed() =
    updateFeedPrefs { it.copy(homeOrder = HomeFeedSectionId.entries, homeHidden = emptySet(), heroMode = HeroFeedMode.MIXED, showHomeAnnouncements = true) }

fun OpenShelfViewModel.moveExploreFeedSection(id: ExploreFeedSectionId, delta: Int) =
    updateFeedPrefs { it.copy(exploreOrder = moveListItem(it.exploreOrder, id, delta)) }

fun OpenShelfViewModel.toggleExploreFeedSection(id: ExploreFeedSectionId) =
    updateFeedPrefs { f ->
        val next = if (id in f.exploreHidden) f.exploreHidden - id else f.exploreHidden + id
        f.copy(exploreHidden = FeedPreferences.normalizeHidden(next, f.exploreOrder))
    }

fun OpenShelfViewModel.resetExploreFeed() =
    updateFeedPrefs { it.copy(exploreOrder = ExploreFeedSectionId.entries, exploreHidden = emptySet()) }

fun OpenShelfViewModel.moveLibraryFeedSection(id: LibraryFeedId, delta: Int) =
    updateFeedPrefs { it.copy(libraryOrder = moveListItem(it.libraryOrder, id, delta)) }

fun OpenShelfViewModel.toggleLibraryFeedSection(id: LibraryFeedId) =
    updateFeedPrefs { f ->
        val next = if (id in f.libraryHidden) f.libraryHidden - id else f.libraryHidden + id
        f.copy(libraryHidden = FeedPreferences.normalizeHidden(next, f.libraryOrder))
    }

fun OpenShelfViewModel.resetLibraryFeed() =
    updateFeedPrefs { it.copy(libraryOrder = LibraryFeedId.entries, libraryHidden = emptySet()) }

fun OpenShelfViewModel.moveMenuShortcut(id: MenuShortcutId, delta: Int) =
    updateFeedPrefs { it.copy(menuOrder = moveListItem(it.menuOrder, id, delta)) }

fun OpenShelfViewModel.toggleMenuShortcut(id: MenuShortcutId) =
    updateFeedPrefs { f ->
        val next = if (id in f.menuHidden) f.menuHidden - id else f.menuHidden + id
        f.copy(menuHidden = FeedPreferences.normalizeHidden(next, f.menuOrder))
    }

fun OpenShelfViewModel.resetMenuShortcuts() =
    updateFeedPrefs { it.copy(menuOrder = MenuShortcutId.entries, menuHidden = setOf(MenuShortcutId.CONTINUE_READING, MenuShortcutId.TOGGLE_THEME)) }

// ── Authors, Public Profile, Requests, Notifications ──

fun OpenShelfViewModel.openAuthorMiniApp(authorName: String) {
    val cleanName = authorName.trim()
    if (cleanName.isEmpty()) return
    _uiState.update {
        it.copy(
            activeAuthorMiniApp = cleanName,
            activeAuthorMiniAppBooks = emptyList(),
            activeAuthorMiniAppCollections = emptyList(),
            activeAuthorMiniAppTab = 0,
            isLoadingAuthorMiniApp = true,
        )
    }
    CrashLogStore.updateLastScreen(currentScreenLabel())
    viewModelScope.launch {
        try {
            val res = communityRepo.getBooksByAuthor(cleanName)
            val authorIds = res.books.mapTo(HashSet()) { it.id }
            val cols = com.example.openshelf.model.BooklistAssignmentLogic.filterAuthorCollections(
                publicCollections = _uiState.value.publicCollections,
                localCollections = _uiState.value.localCollections,
                authorName = cleanName,
                authorBookIds = authorIds,
            )
            _uiState.update { st ->
                if (st.activeAuthorMiniApp != cleanName) st
                else {
                    val norm = BookArchiveMetaCodec.normalizeAuthorKey(cleanName)
                    val mergedRemote = (
                        listOf(CreatedAuthorEntry(name = cleanName, avatarUrl = res.avatarUrl, bio = res.bio, bookCount = res.books.size)) +
                            st.remoteAuthors
                        ).distinctBy { BookArchiveMetaCodec.normalizeAuthorKey(it.name) }
                    st.copy(
                        activeAuthorMiniAppBooks = res.books,
                        activeAuthorMiniAppCollections = cols,
                        remoteAuthors = mergedRemote,
                        isLoadingAuthorMiniApp = false,
                    )
                }
            }
            recomputeAuthorGroups()
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _uiState.update { it.copy(isLoadingAuthorMiniApp = false) }
        }
    }
}

fun OpenShelfViewModel.closeAuthorMiniApp() {
    _uiState.update { it.copy(activeAuthorMiniApp = null) }
    CrashLogStore.updateLastScreen(currentScreenLabel())
}

fun OpenShelfViewModel.saveAuthorShowcasePrefs(key: String, prefs: AuthorShowcasePrefs) {
    val nextMap = _uiState.value.showcasePrefsMap + (key to prefs)
    _uiState.update { it.copy(showcasePrefsMap = nextMap) }
    viewModelScope.launch { store.saveShowcasePrefsMap(nextMap) }
}

fun OpenShelfViewModel.toggleFollowAuthor(authorName: String) {
    val norm = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
    if (norm.isEmpty()) return
    val currentlyFollowing = norm in _uiState.value.followedAuthors
    val shouldFollow = !currentlyFollowing
    val nextSet = if (shouldFollow) _uiState.value.followedAuthors + norm else _uiState.value.followedAuthors - norm
    _uiState.update { it.copy(followedAuthors = nextSet) }
    viewModelScope.launch {
        store.saveFollowedAuthors(nextSet)
        val userId = _uiState.value.prefs.session?.userId ?: return@launch
        runCatching { communityRepo.toggleAuthorFollow(userId, authorName, shouldFollow) }
    }
}

fun OpenShelfViewModel.toggleNotifyAuthor(authorName: String) {
    val norm = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
    if (norm.isEmpty()) return
    val currently = norm in _uiState.value.notifiedAuthors
    val shouldNotify = !currently
    val nextSet = if (shouldNotify) _uiState.value.notifiedAuthors + norm else _uiState.value.notifiedAuthors - norm
    _uiState.update { it.copy(notifiedAuthors = nextSet) }
    viewModelScope.launch {
        store.saveNotifiedAuthors(nextSet)
        val userId = _uiState.value.prefs.session?.userId ?: return@launch
        runCatching { communityRepo.toggleAuthorNotify(userId, authorName, shouldNotify) }
    }
}

fun OpenShelfViewModel.saveAuthorMeta(authorName: String, avatarUrl: String?, bio: String?) {
    viewModelScope.launch {
        try {
            communityRepo.saveAuthorPhoto(authorName, avatarUrl, bio)
            val norm = BookArchiveMetaCodec.normalizeAuthorKey(authorName)
            val entry = CreatedAuthorEntry(name = authorName, avatarUrl = avatarUrl, bio = bio)
            val nextCreated = (listOf(entry) + _uiState.value.createdAuthors).distinctBy { BookArchiveMetaCodec.normalizeAuthorKey(it.name) }
            store.saveCreatedAuthors(nextCreated)
            _uiState.update { st ->
                st.copy(
                    createdAuthors = nextCreated,
                    remoteAuthors = st.remoteAuthors.map {
                        if (BookArchiveMetaCodec.normalizeAuthorKey(it.name) == norm) it.copy(avatarUrl = avatarUrl ?: it.avatarUrl, bio = bio ?: it.bio) else it
                    },
                )
            }
            recomputeAuthorGroups()
            showSnackbar(if (isBn) "লেখকের তথ্য আপডেট হয়েছে" else "Author profile updated")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.openPublicProfile(idOrUsername: String) {
    _uiState.update {
        it.copy(
            isLoadingPublicProfile = true,
            publicProfile = null,
            publicProfileBooks = emptyList(),
            publicProfileCollections = emptyList(),
        )
    }
    viewModelScope.launch {
        try {
            val token = authRepo.getValidAccessToken()
            val profile = authRepo.getPublicProfile(idOrUsername, token)
            if (profile == null) {
                _uiState.update { it.copy(isLoadingPublicProfile = false) }
                showSnackbar(if (isBn) "প্রোফাইল পাওয়া যায়নি" else "Profile not found")
                return@launch
            }
            coroutineScope {
                val booksDef = async { runCatching { communityRepo.getPublicUploaderBooks(profile.id) }.getOrDefault(emptyList()) }
                val colsDef = async { runCatching { communityRepo.getPublicCollectionsByOwner(profile.id) }.getOrDefault(emptyList()) }
                val followDef = async {
                    runCatching {
                        authRepo.getCreatorFollowState(profile.id, _uiState.value.prefs.session?.userId, token)
                    }.getOrNull()
                }
                val followState = followDef.await()
                _uiState.update {
                    it.copy(
                        publicProfile = profile,
                        publicProfileBooks = booksDef.await(),
                        publicProfileCollections = colsDef.await(),
                        publicProfileFollowerCount = followState?.followerCount ?: profile.followerCount,
                        publicProfileIFollow = followState?.iFollow ?: profile.iFollow,
                        isLoadingPublicProfile = false,
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            _uiState.update { it.copy(isLoadingPublicProfile = false) }
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.closePublicProfile() {
    _uiState.update { it.copy(publicProfile = null, isLoadingPublicProfile = false) }
}

fun OpenShelfViewModel.toggleFollowCreator() {
    val profile = _uiState.value.publicProfile ?: return
    val session = _uiState.value.prefs.session ?: run {
        setAuthDialogOpen(true)
        return
    }
    val currentlyFollowing = _uiState.value.publicProfileIFollow
    viewModelScope.launch {
        try {
            val token = authRepo.getValidAccessToken() ?: session.accessToken
            val state = authRepo.toggleCreatorFollow(profile.id, session.userId, currentlyFollowing, token)
            _uiState.update {
                it.copy(
                    publicProfileIFollow = state.iFollow,
                    publicProfileFollowerCount = state.followerCount,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.toggleVoteRequest(requestId: String) {
    val session = _uiState.value.prefs.session ?: run {
        setAuthDialogOpen(true)
        return
    }
    val alreadyVoted = requestId in _uiState.value.votedRequestIds
    _uiState.update { st ->
        val nextVotes = if (alreadyVoted) st.votedRequestIds - requestId else st.votedRequestIds + requestId
        val delta = if (alreadyVoted) -1 else 1
        st.copy(
            votedRequestIds = nextVotes,
            bookRequests = st.bookRequests.map { r ->
                if (r.id == requestId) r.copy(voteCount = (r.voteCount + delta).coerceAtLeast(0), iVoted = !alreadyVoted) else r
            },
        )
    }
    viewModelScope.launch {
        try {
            if (alreadyVoted) communityRepo.unvoteRequest(requestId, session.userId)
            else communityRepo.voteRequest(requestId, session.userId)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.createBookRequest(title: String, author: String, categoryId: Int?, note: String?) {
    val session = _uiState.value.prefs.session ?: run {
        setAuthDialogOpen(true)
        return
    }
    viewModelScope.launch {
        try {
            val created = communityRepo.createBookRequest(
                title = title,
                author = author,
                categoryId = categoryId,
                note = note,
            )
            _uiState.update { st ->
                st.copy(
                    bookRequests = listOf(created) + st.bookRequests,
                    votedRequestIds = st.votedRequestIds + created.id,
                )
            }
            showSnackbar(if (isBn) "বইয়ের অনুরোধ যোগ হয়েছে" else "Book request submitted")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.markAllNotificationsRead() {
    val userId = _uiState.value.prefs.session?.userId ?: return
    _uiState.update { st ->
        st.copy(notifications = st.notifications.map { it.copy(isRead = true) })
    }
    viewModelScope.launch { runCatching { catalogRepo.markAllNotificationsRead(userId) } }
}

fun OpenShelfViewModel.dismissActiveAnnouncement() {
    val ann = _uiState.value.activeAnnouncement ?: return
    _uiState.update { it.copy(announcementDismissed = true) }
    viewModelScope.launch { store.setDismissedAnnouncementId(ann.id) }
}

fun OpenShelfViewModel.refreshExploreHub() {
    viewModelScope.launch {
        _uiState.update { it.copy(isRefreshingHub = true) }
        try {
            coroutineScope {
                val colDef = async { runCatching { communityRepo.getPublicCollections() }.getOrNull() }
                val authDef = async { runCatching { communityRepo.getHomeAuthorsSummary(18) }.getOrNull() }
                val reqDef = async { runCatching { communityRepo.getTopRequests(limit = 30) }.getOrNull() }
                val usrDef = async { runCatching { communityRepo.getTopUsers(20) }.getOrNull() }
                _uiState.update { st ->
                    st.copy(
                        publicCollections = colDef.await() ?: st.publicCollections,
                        authors = authDef.await() ?: st.authors,
                        authorDirectory = authDef.await() ?: st.authorDirectory,
                        bookRequests = reqDef.await() ?: st.bookRequests,
                        topUsers = usrDef.await() ?: st.topUsers,
                        isRefreshingHub = false,
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _uiState.update { it.copy(isRefreshingHub = false) }
        }
    }
}

fun OpenShelfViewModel.quickEditBook(
    book: Book,
    title: String,
    author: String,
    category: String,
    description: String,
    tagsCsv: String,
) {
    val tags = tagsCsv.split(',').map { it.trim().removePrefix("#") }.filter { it.isNotEmpty() }.take(8)
    val meta = BookArchiveEmbeddedMeta(
        slug = book.slug,
        publishedYear = book.publishedYear,
        publishedDate = book.publishedDate,
        editionNumber = book.editionNumber,
        editionLabel = book.editionLabel,
        parentBookId = book.parentBookId,
        workGroupId = book.workGroupId,
        authorAvatarUrl = book.authorAvatarUrl,
        tags = tags,
    )
    viewModelScope.launch {
        try {
            communityRepo.saveBookArchiveMeta(
                bookId = book.id,
                meta = meta,
                baseDescription = description,
                authorName = author,
            )
            val updated = book.copy(title = title, author = author, category = category, description = description, tags = tags)
            _uiState.update { st ->
                st.copy(
                    selectedBook = if (st.selectedBook?.id == book.id) updated else st.selectedBook,
                    selectedCollectionBooks = st.selectedCollectionBooks.map { if (it.id == book.id) updated else it },
                )
            }
            showSnackbar(if (isBn) "বইয়ের তথ্য আপডেট হয়েছে" else "Book updated")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

// ── Admin Moderation & Management ──

fun OpenShelfViewModel.loadAdminDashboard(refresh: Boolean = false) {
    if (_uiState.value.userProfile?.isAdminOrMod != true) return
    viewModelScope.launch {
        _uiState.update { it.copy(isLoadingAdmin = !refresh, isRefreshingAdmin = refresh) }
        try {
            coroutineScope {
                val statsDef = async { runCatching { communityRepo.getAdminStats() }.getOrNull() }
                val pendingDef = async { runCatching { communityRepo.getPendingBooks() }.getOrNull() }
                val catBooksDef = async { runCatching { communityRepo.getAdminCatalogBooks(_uiState.value.adminCatalogQuery) }.getOrNull() }
                val repDef = async { runCatching { communityRepo.getReports() }.getOrNull() }
                val reqDef = async { runCatching { communityRepo.getTopRequests(limit = 50) }.getOrNull() }
                val catsDef = async { runCatching { communityRepo.adminGetAllCategories() }.getOrNull() }
                val usersDef = async { runCatching { communityRepo.adminGetAllUsers(_uiState.value.adminUsersQuery) }.getOrNull() }

                _uiState.update { st ->
                    st.copy(
                        adminStats = statsDef.await() ?: st.adminStats,
                        adminPendingBooks = pendingDef.await() ?: st.adminPendingBooks,
                        adminCatalogBooks = catBooksDef.await() ?: st.adminCatalogBooks,
                        adminReports = repDef.await() ?: st.adminReports,
                        adminRequests = reqDef.await() ?: st.adminRequests,
                        adminCategories = catsDef.await() ?: st.adminCategories,
                        adminUsers = usersDef.await() ?: st.adminUsers,
                        isLoadingAdmin = false,
                        isRefreshingAdmin = false,
                    )
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            _uiState.update { it.copy(isLoadingAdmin = false, isRefreshingAdmin = false) }
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.approvePendingBook(bookId: String) {
    viewModelScope.launch {
        try {
            val token = authRepo.getValidAccessToken() ?: return@launch
            workerClient.adminApproveBook(token, bookId)
            _uiState.update { st -> st.copy(adminPendingBooks = st.adminPendingBooks.filterNot { it.id == bookId }) }
            showSnackbar(if (isBn) "বই অনুমোদন করা হয়েছে" else "Book approved")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.rejectPendingBook(bookId: String, reason: String) {
    viewModelScope.launch {
        try {
            val token = authRepo.getValidAccessToken() ?: return@launch
            workerClient.adminRejectBook(token, bookId, reason)
            _uiState.update { st -> st.copy(adminPendingBooks = st.adminPendingBooks.filterNot { it.id == bookId }) }
            showSnackbar(if (isBn) "বই বাতিল করা হয়েছে" else "Book rejected")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.deleteAdminBook(bookId: String) {
    viewModelScope.launch {
        try {
            val token = authRepo.getValidAccessToken() ?: return@launch
            workerClient.adminDeleteBook(token, bookId)
            _uiState.update { st ->
                st.copy(
                    adminPendingBooks = st.adminPendingBooks.filterNot { it.id == bookId },
                    adminCatalogBooks = st.adminCatalogBooks.filterNot { it.id == bookId },
                )
            }
            showSnackbar(if (isBn) "বই ডিলিট করা হয়েছে" else "Book deleted")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.resolveAdminReport(reportId: String, status: String) {
    viewModelScope.launch {
        try {
            communityRepo.adminResolveReport(reportId, status)
            _uiState.update { st -> st.copy(adminReports = st.adminReports.filterNot { it.id == reportId }) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.searchAdminCatalog(query: String) {
    _uiState.update { it.copy(adminCatalogQuery = query) }
    viewModelScope.launch {
        val rows = runCatching { communityRepo.getAdminCatalogBooks(query) }.getOrNull() ?: return@launch
        _uiState.update { it.copy(adminCatalogBooks = rows) }
    }
}

fun OpenShelfViewModel.fulfillAdminRequest(requestId: String, bookId: String) {
    viewModelScope.launch {
        try {
            communityRepo.fulfillBookRequest(requestId, bookId)
            loadAdminDashboard(refresh = true)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.rejectAdminRequest(requestId: String, reason: String) {
    viewModelScope.launch {
        try {
            communityRepo.rejectBookRequest(requestId, reason)
            loadAdminDashboard(refresh = true)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.createAdminCategory(name: String, slug: String, kind: String) {
    viewModelScope.launch {
        try {
            val cat = communityRepo.adminCreateCategory(name = name, slug = slug, kind = kind)
            _uiState.update { it.copy(adminCategories = it.adminCategories + cat) }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.toggleAdminCategoryActive(catId: Int, active: Boolean) {
    viewModelScope.launch {
        try {
            communityRepo.adminUpdateCategory(catId, isActive = active)
            _uiState.update { st ->
                st.copy(adminCategories = st.adminCategories.map { if (it.id == catId) it.copy(isActive = active) else it })
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.searchAdminUsers(query: String) {
    _uiState.update { it.copy(adminUsersQuery = query) }
    viewModelScope.launch {
        val rows = runCatching { communityRepo.adminGetAllUsers(query) }.getOrNull() ?: return@launch
        _uiState.update { it.copy(adminUsers = rows) }
    }
}

fun OpenShelfViewModel.banAdminUser(userId: String, reason: String?) {
    viewModelScope.launch {
        try {
            communityRepo.adminBanUser(userId, reason.orEmpty())
            _uiState.update { st ->
                st.copy(adminUsers = st.adminUsers.map { if (it.id == userId) it.copy(banned = true, bannedReason = reason) else it })
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.unbanAdminUser(userId: String) {
    viewModelScope.launch {
        try {
            communityRepo.adminUnbanUser(userId)
            _uiState.update { st ->
                st.copy(adminUsers = st.adminUsers.map { if (it.id == userId) it.copy(banned = false, bannedReason = null) else it })
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showSnackbar(friendlyError(t))
        }
    }
}

// ── Crash Logs & App Updates ──

fun OpenShelfViewModel.refreshCrashLogs(checkUnreadPrompt: Boolean = false) {
    val logs = CrashLogStore.loadLogs(app)
    _crashLogCount.value = logs.size
    if (checkUnreadPrompt) {
        _unreadCrashEntry.value = CrashLogStore.latestUnreadCrash(app)
    }
}

fun OpenShelfViewModel.openCrashLogViewer() {
    _unreadCrashEntry.value = null
    _showCrashLogViewer.value = true
}

fun OpenShelfViewModel.dismissCrashLogViewer() {
    _showCrashLogViewer.value = false
    refreshCrashLogs(checkUnreadPrompt = false)
}

fun OpenShelfViewModel.dismissUnreadCrashPrompt() {
    _unreadCrashEntry.value = null
    CrashLogStore.markAllRead(app)
    refreshCrashLogs(checkUnreadPrompt = false)
}

fun OpenShelfViewModel.checkForAppUpdate(silent: Boolean = false) {
    viewModelScope.launch {
        _uiState.update { it.copy(isCheckingUpdate = true, updateDownloadError = null) }
        try {
            val info = AppUpdateChecker.checkForUpdate(http)
            val canInstall = AppUpdateChecker.canRequestPackageInstalls(app)
            _uiState.update {
                it.copy(
                    isCheckingUpdate = false,
                    appUpdateInfo = info,
                    hasInstallPermission = canInstall,
                    needsInstallPermission = !canInstall,
                    showUpdateDialog = if (!silent && info.isUpdateAvailable) true else it.showUpdateDialog,
                )
            }
            if (!silent && !info.isUpdateAvailable) {
                showSnackbar(if (isBn) "আপনি সর্বশেষ সংস্করণ ব্যবহার করছেন" else "You are on the latest version")
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            _uiState.update { it.copy(isCheckingUpdate = false) }
            if (!silent) showSnackbar(friendlyError(t))
        }
    }
}

fun OpenShelfViewModel.openUpdateDialog() {
    val canInstall = AppUpdateChecker.canRequestPackageInstalls(app)
    _uiState.update {
        it.copy(
            showUpdateDialog = true,
            hasInstallPermission = canInstall,
            needsInstallPermission = !canInstall,
        )
    }
}

fun OpenShelfViewModel.dismissUpdateDialog() {
    _uiState.update { it.copy(showUpdateDialog = false) }
}

fun OpenShelfViewModel.downloadAndInstallUpdate() {
    val info = _uiState.value.appUpdateInfo ?: return
    if (info.apkDownloadUrl.isBlank()) return
    viewModelScope.launch {
        _uiState.update {
            it.copy(
                isDownloadingUpdate = true,
                updateDownloadProgress = 0f,
                updateDownloadError = null,
            )
        }
        try {
            val apk = AppUpdateChecker.downloadApk(
                context = app,
                http = http,
                url = info.apkDownloadUrl,
                versionName = info.versionName,
            ) { frac, dl, total ->
                _uiState.update {
                    it.copy(
                        updateDownloadProgress = frac,
                        updateDownloadedBytes = dl,
                        updateTotalBytes = total,
                    )
                }
            }
            val canInstall = AppUpdateChecker.canRequestPackageInstalls(app)
            _uiState.update {
                it.copy(
                    isDownloadingUpdate = false,
                    downloadedUpdateApkPath = apk.absolutePath,
                    hasInstallPermission = canInstall,
                    needsInstallPermission = !canInstall,
                )
            }
            if (canInstall) {
                BoooqdApkInstaller.installApk(app, apk, isBn = isBn)
            }
        } catch (ce: CancellationException) {
            _uiState.update { it.copy(isDownloadingUpdate = false) }
            throw ce
        } catch (t: Throwable) {
            _uiState.update { it.copy(isDownloadingUpdate = false, updateDownloadError = friendlyError(t)) }
        }
    }
}

fun OpenShelfViewModel.retryInstallDownloadedApk() {
    val path = _uiState.value.downloadedUpdateApkPath ?: return
    val file = File(path)
    if (!file.exists()) {
        downloadAndInstallUpdate()
        return
    }
    viewModelScope.launch {
        BoooqdApkInstaller.installApk(app, file, isBn = isBn)
    }
}

fun OpenShelfViewModel.fallbackToSystemApkInstaller() {
    val path = _uiState.value.downloadedUpdateApkPath ?: return
    AppUpdateChecker.openSystemApkInstaller(app, File(path))
}

fun OpenShelfViewModel.onAppResumed() {
    val canInstall = AppUpdateChecker.canRequestPackageInstalls(app)
    val prevNeeded = _uiState.value.needsInstallPermission
    val apkPath = _uiState.value.downloadedUpdateApkPath
    _uiState.update { it.copy(hasInstallPermission = canInstall, needsInstallPermission = !canInstall) }
    if (canInstall && prevNeeded && apkPath != null && _uiState.value.showUpdateDialog) {
        retryInstallDownloadedApk()
    }
}

fun OpenShelfViewModel.setMoodModalOpen(open: Boolean) {
    _uiState.update { it.copy(showMoodModal = open) }
}

fun OpenShelfViewModel.setThemeDialogOpen(open: Boolean) {
    _uiState.update { it.copy(showThemeDialog = open) }
}

fun OpenShelfViewModel.setNotificationsDialogOpen(open: Boolean) {
    _uiState.update { it.copy(showNotificationsDialog = open) }
}

fun OpenShelfViewModel.setActiveLegalDoc(doc: com.example.openshelf.model.LegalDocKind?) {
    _uiState.update { it.copy(activeLegalDoc = doc) }
}

fun OpenShelfViewModel.setAuthorMiniAppTab(tab: Int) {
    _uiState.update { it.copy(activeAuthorMiniAppTab = tab) }
}

fun OpenShelfViewModel.consumeRequestedLibraryFeed() {
    _uiState.update { it.copy(requestedLibraryFeed = null) }
}

fun OpenShelfViewModel.togglePreferredCategory(categoryName: String) {
    val clean = categoryName.trim()
    if (clean.isEmpty()) return
    updateFeedPrefs { f ->
        val next = if (clean in f.preferredCategories) f.preferredCategories - clean else f.preferredCategories + clean
        f.copy(preferredCategories = next)
    }
}

fun OpenShelfViewModel.clearPreferredCategories() {
    updateFeedPrefs { it.copy(preferredCategories = emptySet()) }
}

fun OpenShelfViewModel.openUploadWithLocalFile(file: File, displayName: String) {
    closeReader()
    _uiState.update {
        it.copy(
            pendingUploadSource = PendingUploadSource.LocalFile(file, displayName),
            activeTab = OpenShelfTab.UPLOAD,
        )
    }
}

