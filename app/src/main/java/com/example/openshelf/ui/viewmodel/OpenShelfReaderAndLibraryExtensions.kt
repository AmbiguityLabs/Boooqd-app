package com.example.openshelf.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.viewModelScope
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.PdfGateRangeStreamSource
import com.example.openshelf.core.PdfPageCacheEngine
import com.example.openshelf.core.ReaderEngineKind
import com.example.openshelf.data.AppApiException
import com.example.openshelf.data.CrashLogStore
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookCollection
import com.example.openshelf.model.BookDownloadRecord
import com.example.openshelf.model.BookReaderAnnotations
import com.example.openshelf.model.BooklistAssignmentLogic
import com.example.openshelf.model.BooklistCandidateSource
import com.example.openshelf.model.BooklistSearchCandidate
import com.example.openshelf.model.DownloadStatus
import com.example.openshelf.model.PageMark
import com.example.openshelf.model.PageMarkPoint
import com.example.openshelf.model.PdfTicket
import com.example.openshelf.model.ReadingProgress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

// ── Streaming & Offline Reader ──

fun OpenShelfViewModel.readBookOnline(book: Book) {
    val offlineFile = PdfPageCacheEngine.offlinePdfFile(app, book.id)
    val hasLocalFile = offlineFile.exists() && offlineFile.length() > 16L
    if (!hasLocalFile && _uiState.value.prefs.session == null) {
        setAuthDialogOpen(true)
        return
    }
    readerLoadJob?.cancel()
    readerLoadJob = viewModelScope.launch {
        _pdfLoadError.value = null
        _isPdfLoading.value = true
        _uiState.update {
            it.copy(
                isPreparingPdf = !hasLocalFile,
                preparingBook = if (hasLocalFile) null else book,
                isPreparingForDownload = false,
            )
        }
        try {
            val savedZeroPage = _uiState.value.readingProgress
                .firstOrNull { it.bookId == book.id }
                ?.lastPage
                ?.coerceAtLeast(0)
                ?: 0

            if (hasLocalFile) {
                val fmt = BookFormatSupport.resolveBookFormat(book = book, file = offlineFile)
                val session = ActiveReaderSession(
                    book = book.copy(localFilePath = offlineFile.absolutePath, format = fmt),
                    localPdfFile = offlineFile,
                    initialPage = savedZeroPage,
                    resolvedFormat = fmt,
                )
                activateReaderSession(session)
            } else {
                val (ticket, freshToken) = requestPdfTicketWithRecovery(book.id, scope = "read")
                val fmt = BookFormatSupport.resolveBookFormat(ticket = ticket, book = book)
                val initialPage = maxOf(savedZeroPage, (ticket.lastPage - 1).coerceAtLeast(0))
                val session = ActiveReaderSession(
                    book = book.copy(format = fmt),
                    streamTicket = ticket,
                    directStreamUrl = ticket.url,
                    initialPage = initialPage,
                    resolvedFormat = fmt,
                )
                activateReaderSession(session)
                viewModelScope.launch {
                    workerClient.recordBookEvent(book.id, "view", lastPage = initialPage + 1, accessToken = freshToken)
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            val msg = friendlyError(t)
            _pdfLoadError.value = msg
            _isPdfLoading.value = false
            _uiState.update { it.copy(isPreparingPdf = false, preparingBook = null) }
            showSnackbar(msg, isError = true)
        }
    }
}

internal suspend fun OpenShelfViewModel.requestPdfTicketWithRecovery(
    bookId: String,
    scope: String,
): Pair<PdfTicket, String> {
    val initialSession = authRepo.getValidSession()
        ?: throw AppApiException(401, code = "not_authenticated", message = "Please sign in to continue.")
    return try {
        val ticket = workerClient.requestPdfTicket(
            bookId = bookId,
            scope = scope,
            accessToken = initialSession.accessToken,
        )
        ticket to initialSession.accessToken
    } catch (err: AppApiException) {
        when {
            err.statusCode == 401 -> {
                val refreshed = authRepo.forceRefreshSession()
                    ?: throw AppApiException(401, code = "session_expired", message = "Your session has expired. Please sign in again.")
                val ticket = workerClient.requestPdfTicket(
                    bookId = bookId,
                    scope = scope,
                    accessToken = refreshed.accessToken,
                )
                ticket to refreshed.accessToken
            }
            err.statusCode == 403 && err.detail?.trim() == "অনুমতি নেই" -> {
                val refreshed = authRepo.forceRefreshSession() ?: initialSession
                val profile = runCatching { authRepo.getOrCreateProfile(refreshed, forceRefresh = true) }.getOrNull()
                if (profile != null) {
                    _uiState.update { it.copy(userProfile = profile) }
                    if (profile.banned) {
                        throw AppApiException(403, code = "account_banned", detail = "আপনার অ্যাকাউন্ট নিষিদ্ধ")
                    }
                }
                val ticket = workerClient.requestPdfTicket(
                    bookId = bookId,
                    scope = scope,
                    accessToken = refreshed.accessToken,
                )
                ticket to refreshed.accessToken
            }
            else -> throw err
        }
    }
}

fun OpenShelfViewModel.resumeReadingProgress(progress: ReadingProgress) {
    val existing = findBookInState(progress.bookId) ?: Book(
        id = progress.bookId,
        title = progress.bookTitle,
        author = progress.bookAuthor,
        category = "",
        coverUrl = progress.coverUrl,
        pages = progress.totalPages.takeIf { it > 0 },
        localFilePath = progress.localFilePath,
    )
    readBookOnline(existing)
}

private suspend fun OpenShelfViewModel.activateReaderSession(session: ActiveReaderSession) {
    _activePdfDocument.value?.close()
    _activePdfDocument.value = null
    _pdfLoadError.value = null
    _uiState.update {
        it.copy(
            activeReader = session,
            isPreparingPdf = false,
            preparingBook = null,
        )
    }
    CrashLogStore.updateLastScreen(currentScreenLabel())
    loadAnnotationsForBook(session.book.id)

    if (session.engineKind == ReaderEngineKind.PDF) {
        _isPdfLoading.value = true
        try {
            val doc = if (session.localPdfFile != null) {
                PdfPageCacheEngine.openLocalFile(session.sessionKey, session.localPdfFile)
            } else {
                val ticket = session.streamTicket
                    ?: throw AppApiException(500, message = "PDF stream ticket missing")
                val source = PdfGateRangeStreamSource(
                    context = app,
                    bookId = session.book.id,
                    initialTicket = ticket,
                    workerClient = workerClient,
                    http = http,
                    accessTokenProvider = { authRepo.getValidAccessToken() },
                )
                PdfPageCacheEngine.openStreamingSource(session.sessionKey, source)
            }
            _activePdfDocument.value = doc
            _isPdfLoading.value = false
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            _isPdfLoading.value = false
            _pdfLoadError.value = friendlyError(t)
        }
    } else {
        _isPdfLoading.value = false
    }
}

fun OpenShelfViewModel.retryActivePdf() {
    val session = _uiState.value.activeReader ?: return
    readBookOnline(session.book)
}

fun OpenShelfViewModel.closeReader() {
    readerLoadJob?.cancel()
    _activePdfDocument.value?.close()
    _activePdfDocument.value = null
    _isPdfLoading.value = false
    _pdfLoadError.value = null
    _uiState.update { it.copy(activeReader = null, activeBookAnnotations = null, canUndoMark = false, canRedoMark = false) }
    CrashLogStore.updateLastScreen(currentScreenLabel())
}

suspend fun OpenShelfViewModel.prepareEbookFile(
    session: ActiveReaderSession,
    onProgress: (Float) -> Unit,
): File {
    session.localPdfFile?.takeIf { it.exists() && it.length() > 16L }?.let {
        onProgress(1f)
        return it
    }
    val offlineFile = PdfPageCacheEngine.offlinePdfFile(app, session.book.id)
    if (offlineFile.exists() && offlineFile.length() > 16L) {
        onProgress(1f)
        return offlineFile
    }
    val (ticket, token) = requestPdfTicketWithRecovery(session.book.id, scope = "download")
    val file = PdfPageCacheEngine.downloadBookOffline(
        context = app,
        book = session.book,
        accessToken = token,
        workerClient = workerClient,
        http = http,
        preAcquiredTicket = ticket,
        onProgress = { dl, total ->
            val frac = if (total > 0L) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
            onProgress(frac)
        },
    )
    refreshOfflineStorageSnapshot()
    return file
}

suspend fun OpenShelfViewModel.retryEbookSession(session: ActiveReaderSession): ActiveReaderSession {
    val (ticket, _) = requestPdfTicketWithRecovery(bookId = session.book.id, scope = "read")
    return session.copy(streamTicket = ticket, directStreamUrl = ticket.url).also { refreshed ->
        _uiState.update { it.copy(activeReader = refreshed) }
    }
}

fun OpenShelfViewModel.onReaderPageChanged(book: Book, zeroBasedPage: Int, totalPages: Int) {
    val entry = ReadingProgress(
        bookId = book.id,
        bookTitle = book.title,
        bookAuthor = book.author,
        coverUrl = book.coverUrl,
        lastPage = zeroBasedPage.coerceAtLeast(0),
        totalPages = totalPages.coerceAtLeast(1),
        updatedAtMillis = System.currentTimeMillis(),
        localFilePath = book.localFilePath,
    )
    _uiState.update { st ->
        val updated = (listOf(entry) + st.readingProgress.filterNot { it.bookId == book.id }).take(40)
        st.copy(readingProgress = updated)
    }
    progressSyncJob?.cancel()
    progressSyncJob = viewModelScope.launch {
        delay(900L)
        runCatching { store.upsertLocalReadingProgress(entry) }
        val userId = _uiState.value.prefs.session?.userId ?: return@launch
        runCatching { catalogRepo.upsertReadingProgress(userId, book.id, zeroBasedPage) }
    }
}

// ── External Intents (Open With / Share To) ──

internal fun OpenShelfViewModel.handleExternalUri(uri: Uri, isShareAction: Boolean) {
    val name = BoooqdNativeCore.resolveDisplayName(app, uri) ?: "document.pdf"
    val pref = if (isShareAction) _uiState.value.prefs.shareToFilePref else _uiState.value.prefs.openWithFilePref
    when (pref) {
        ExternalFileActionPref.VIEW -> openExternalUriInReader(uri, name)
        ExternalFileActionPref.UPLOAD -> _uiState.update {
            it.copy(
                pendingUploadSource = PendingUploadSource.SharedUri(uri, name),
                activeTab = OpenShelfTab.UPLOAD,
            )
        }
        ExternalFileActionPref.ASK -> _pendingExternalFilePrompt.value = PendingExternalUri(uri, name, isShareAction)
    }
}

fun OpenShelfViewModel.resolveExternalFilePrompt(openAsReader: Boolean) {
    val pending = _pendingExternalFilePrompt.value ?: return
    _pendingExternalFilePrompt.value = null
    if (openAsReader) {
        openExternalUriInReader(pending.uri, pending.displayName)
    } else {
        _uiState.update {
            it.copy(
                pendingUploadSource = PendingUploadSource.SharedUri(pending.uri, pending.displayName),
                activeTab = OpenShelfTab.UPLOAD,
            )
        }
    }
}

fun OpenShelfViewModel.dismissExternalFilePrompt() {
    _pendingExternalFilePrompt.value = null
}

private fun OpenShelfViewModel.openExternalUriInReader(uri: Uri, displayName: String) {
    viewModelScope.launch {
        try {
            val destDir = File(app.cacheDir, "pdfs")
            val localFile = BoooqdNativeCore.copyUriToTempFile(app, uri, destDir, displayName)
            openLocalBookFile(localFile, displayName)
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showErrorSnackbar(t)
        }
    }
}

fun OpenShelfViewModel.openLocalBookFile(file: File, displayName: String) {
    viewModelScope.launch {
        val fmt = BookFormatSupport.resolveBookFormat(fileName = displayName, file = file)
        val book = Book(
            id = "local_${file.name.hashCode()}",
            title = displayName.substringBeforeLast('.').ifBlank { displayName },
            author = if (isBn) "লোকাল ফাইল" else "Local File",
            category = "",
            localFilePath = file.absolutePath,
            format = fmt,
            sizeBytes = file.length(),
        )
        activateReaderSession(
            ActiveReaderSession(
                book = book,
                localPdfFile = file,
                initialPage = 0,
                resolvedFormat = fmt,
            ),
        )
    }
}

// ── Notebook & Annotations ──

private fun OpenShelfViewModel.loadAnnotationsForBook(bookId: String) {
    viewModelScope.launch {
        val local = runCatching { store.loadBookAnnotations(bookId) }.getOrDefault(BookReaderAnnotations(bookId))
        val userId = _uiState.value.prefs.session?.userId
        val cloudBookmarks = if (userId != null) {
            runCatching {
                catalogRepo.getBookPageMarks(userId, bookId)
                    .filter { it.markType == "bookmark" }
                    .map { (it.pageNumber - 1).coerceAtLeast(0) }
            }.getOrDefault(emptyList())
        } else emptyList()
        val merged = local.copy(bookmarkedPages = local.bookmarkedPages + cloudBookmarks)
        annotationController.load(merged)
        publishAnnotationsState()
    }
}

private fun OpenShelfViewModel.publishAnnotationsState(persist: Boolean = false) {
    val cur = annotationController.current
    _uiState.update {
        it.copy(
            activeBookAnnotations = cur,
            canUndoMark = annotationController.canUndo,
            canRedoMark = annotationController.canRedo,
        )
    }
    if (persist && cur.bookId.isNotBlank()) {
        viewModelScope.launch { runCatching { store.saveBookAnnotations(cur) } }
    }
}

fun OpenShelfViewModel.toggleReaderBookmarkPage(pageIndex: Int) {
    val updated = annotationController.toggleBookmarkPage(pageIndex)
    publishAnnotationsState(persist = true)
    val userId = _uiState.value.prefs.session?.userId ?: return
    val bookId = _uiState.value.activeReader?.book?.id ?: return
    val isMarked = pageIndex in updated.bookmarkedPages
    viewModelScope.launch {
        runCatching {
            if (isMarked) catalogRepo.upsertPageBookmark(userId, bookId, pageIndex + 1)
            else catalogRepo.deletePageBookmark(userId, bookId, pageIndex + 1)
        }
    }
}

fun OpenShelfViewModel.addPageMark(mark: PageMark) {
    annotationController.addMark(mark)
    publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.updatePageMark(mark: PageMark) {
    annotationController.updateMark(mark)
    publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.erasePageMarkStep(
    pageIndex: Int,
    scope: String,
    prev: PageMarkPoint,
    curr: PageMarkPoint,
    radiusNorm: Float,
) {
    val (_, changed) = annotationController.eraseStep(pageIndex, scope, prev, curr, radiusNorm)
    if (changed) publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.deletePageMark(markId: String) {
    annotationController.deleteMark(markId)
    publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.clearScopeMarks(pageIndex: Int, scope: String) {
    annotationController.clearScopeMarks(pageIndex, scope)
    publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.undoPageMark() {
    if (annotationController.undo() != null) publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.redoPageMark() {
    if (annotationController.redo() != null) publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.addExtraNotebookPage() {
    annotationController.addExtraNotebookPage()
    publishAnnotationsState(persist = true)
}

fun OpenShelfViewModel.shareAnnotatedPage(pageIndex: Int, renderedBitmap: Bitmap?) {
    if (renderedBitmap == null) return
    val bookTitle = _uiState.value.activeReader?.book?.title?.take(32) ?: "page"
    viewModelScope.launch {
        val outFile = withContext(Dispatchers.IO) {
            val exportsDir = File(app.cacheDir, "exports").apply { mkdirs() }
            val file = File(exportsDir, "${bookTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_")}_p${pageIndex + 1}.png")
            FileOutputStream(file).use { fos ->
                renderedBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
                fos.flush()
            }
            file
        }
        _shareFileEvent.tryEmit(outFile to "image/png")
    }
}

// ── Offline Downloads & Cache Management ──

fun OpenShelfViewModel.refreshOfflineStorageSnapshot() {
    viewModelScope.launch {
        val snap = PdfPageCacheEngine.scanOfflineStorage(app)
        val (streamCount, streamBytes) = withContext(Dispatchers.IO) {
            PdfGateRangeStreamSource.getStreamCacheMetrics(app)
        }
        _uiState.update { st ->
            val mergedRecords = HashMap(snap.downloadRecords)
            st.downloadRecords.forEach { (id, rec) ->
                if (rec.status == DownloadStatus.DOWNLOADING || rec.status == DownloadStatus.QUEUED) {
                    mergedRecords[id] = rec
                }
            }
            st.copy(
                cachedPdfIds = snap.cachedPdfIds,
                cachedPdfSizes = snap.cachedPdfSizes,
                cachedPdfCount = snap.cachedPdfIds.size,
                cachedPdfBytes = snap.totalBytes,
                offlineReadyCount = snap.cachedPdfIds.size,
                streamCacheBookCount = streamCount,
                streamCacheBytes = streamBytes,
                downloadRecords = mergedRecords,
            )
        }
    }
}

fun OpenShelfViewModel.startBookDownload(book: Book, fromActiveReader: Boolean = false) {
    val session = _uiState.value.prefs.session ?: run {
        setAuthDialogOpen(true)
        return
    }
    if (activeDownloadJobs[book.id]?.isActive == true) return
    val job = viewModelScope.launch {
        _uiState.update { st ->
            val rec = BookDownloadRecord(
                book = book,
                status = DownloadStatus.DOWNLOADING,
                totalBytes = book.sizeBytes,
            )
            st.copy(
                isSavingReaderOffline = if (fromActiveReader) true else st.isSavingReaderOffline,
                readerOfflineSaveProgress = if (fromActiveReader) 0f else st.readerOfflineSaveProgress,
                downloadRecords = st.downloadRecords + (book.id to rec),
            )
        }
        try {
            val (ticket, token) = requestPdfTicketWithRecovery(book.id, scope = "download")
            val file = PdfPageCacheEngine.downloadBookOffline(
                context = app,
                book = book,
                accessToken = token,
                workerClient = workerClient,
                http = http,
                preAcquiredTicket = ticket,
                onProgress = { dl, total ->
                    val frac = if (total > 0L) (dl.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    _uiState.update { st ->
                        val prev = st.downloadRecords[book.id] ?: BookDownloadRecord(book = book)
                        val updated = prev.copy(
                            status = DownloadStatus.DOWNLOADING,
                            downloadedBytes = dl,
                            totalBytes = maxOf(total, prev.totalBytes),
                            updatedAtMillis = System.currentTimeMillis(),
                        )
                        st.copy(
                            pdfDownloadProgress = if (st.selectedBook?.id == book.id) frac else st.pdfDownloadProgress,
                            readerOfflineSaveProgress = if (fromActiveReader) frac else st.readerOfflineSaveProgress,
                            downloadRecords = st.downloadRecords + (book.id to updated),
                        )
                    }
                },
            )
            viewModelScope.launch { workerClient.recordBookEvent(book.id, "download", accessToken = token) }
            _uiState.update { st ->
                val doneRec = BookDownloadRecord(
                    book = book.copy(localFilePath = file.absolutePath, sizeBytes = file.length()),
                    status = DownloadStatus.COMPLETED,
                    downloadedBytes = file.length(),
                    totalBytes = file.length(),
                    localFilePath = file.absolutePath,
                )
                st.copy(
                    isSavingReaderOffline = false,
                    readerOfflineSaveProgress = if (fromActiveReader) 1f else st.readerOfflineSaveProgress,
                    downloadRecords = st.downloadRecords + (book.id to doneRec),
                )
            }
            refreshOfflineStorageSnapshot()
            showSnackbar(if (isBn) "অফলাইনে সংরক্ষিত হয়েছে" else "Saved for offline reading")
        } catch (ce: CancellationException) {
            _uiState.update { st ->
                val cur = st.downloadRecords[book.id]
                val paused = cur?.copy(status = DownloadStatus.PAUSED, updatedAtMillis = System.currentTimeMillis())
                st.copy(
                    isSavingReaderOffline = false,
                    downloadRecords = if (paused != null) st.downloadRecords + (book.id to paused) else st.downloadRecords,
                )
            }
            throw ce
        } catch (t: Throwable) {
            val msg = friendlyError(t)
            _uiState.update { st ->
                val cur = st.downloadRecords[book.id] ?: BookDownloadRecord(book = book)
                st.copy(
                    isSavingReaderOffline = false,
                    downloadRecords = st.downloadRecords + (book.id to cur.copy(status = DownloadStatus.FAILED, errorMessage = msg)),
                )
            }
            showSnackbar(msg, isError = true)
        } finally {
            activeDownloadJobs.remove(book.id)
        }
    }
    activeDownloadJobs[book.id] = job
}

fun OpenShelfViewModel.pauseBookDownload(bookId: String) {
    activeDownloadJobs[bookId]?.cancel()
    activeDownloadJobs.remove(bookId)
}

fun OpenShelfViewModel.deleteBookDownload(bookId: String) {
    activeDownloadJobs[bookId]?.cancel()
    activeDownloadJobs.remove(bookId)
    viewModelScope.launch {
        PdfPageCacheEngine.deleteOfflineBook(app, bookId)
        _uiState.update { it.copy(downloadRecords = it.downloadRecords - bookId) }
        refreshOfflineStorageSnapshot()
    }
}

fun OpenShelfViewModel.exportBookToDevice(book: Book) {
    val file = PdfPageCacheEngine.offlinePdfFile(app, book.id)
    if (file.exists() && file.length() > 16L) {
        _exportBookFileEvent.tryEmit(book to file)
    } else {
        showSnackbar(if (isBn) "আগে বইটি ডাউনলোড করুন" else "Download the book first to export")
    }
}

fun OpenShelfViewModel.clearPdfCache() {
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            File(app.cacheDir, "pdfs").deleteRecursively()
        }
        showSnackbar(if (isBn) "অস্থায়ী PDF ক্যাশ পরিষ্কার হয়েছে" else "Temporary PDF cache cleared")
    }
}

fun OpenShelfViewModel.clearStreamCache() {
    viewModelScope.launch {
        withContext(Dispatchers.IO) {
            PdfGateRangeStreamSource.clearAllStreamCache(app)
        }
        refreshOfflineStorageSnapshot()
        showSnackbar(if (isBn) "স্ট্রিম ক্যাশ পরিষ্কার হয়েছে" else "Stream cache cleared")
    }
}

fun OpenShelfViewModel.clearAllOfflineDownloads() {
    activeDownloadJobs.values.forEach { it.cancel() }
    activeDownloadJobs.clear()
    viewModelScope.launch {
        PdfPageCacheEngine.clearAllOfflineBooks(app)
        _uiState.update { it.copy(downloadRecords = emptyMap()) }
        refreshOfflineStorageSnapshot()
        showSnackbar(if (isBn) "সব অফলাইন ডাউনলোড মুছে ফেলা হয়েছে" else "Offline downloads cleared")
    }
}

// ── Collections & Booklists ──

fun OpenShelfViewModel.openCollection(collection: BookCollection) {
    _uiState.update {
        it.copy(
            selectedCollection = collection,
            selectedCollectionBooks = emptyList(),
            isLoadingCollectionBooks = true,
        )
    }
    viewModelScope.launch {
        try {
            val detail = if (!collection.isLocal) {
                runCatching { communityRepo.getCollectionDetail(collection.id) }.getOrNull()
            } else null
            val resolvedCol = detail?.collection ?: collection
            val resolvedBooks = if (detail != null && detail.books.isNotEmpty()) {
                detail.books
            } else {
                loadBooksByIds(resolvedCol.bookIds)
            }
            _uiState.update { st ->
                if (st.selectedCollection?.id != collection.id) st
                else st.copy(
                    selectedCollection = resolvedCol,
                    selectedCollectionBooks = resolvedBooks,
                    isLoadingCollectionBooks = false,
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Throwable) {
            _uiState.update { it.copy(isLoadingCollectionBooks = false) }
        }
    }
}

fun OpenShelfViewModel.closeCollection() {
    _uiState.update { it.copy(selectedCollection = null, selectedCollectionBooks = emptyList()) }
}

suspend fun OpenShelfViewModel.loadBooksByIds(ids: List<String>): List<Book> {
    if (ids.isEmpty()) return emptyList()
    val out = ArrayList<Book>(ids.size)
    for (id in ids.distinct()) {
        val local = findBookInState(id)
        if (local != null) {
            out += local
        } else {
            val remote = runCatching { catalogRepo.getBookById(id) }.getOrNull()
            if (remote != null) out += remote
        }
    }
    return out
}

fun OpenShelfViewModel.saveBooklist(
    existingId: String?,
    name: String,
    desc: String,
    accentTone: String,
    orderedBooks: List<Book>,
) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    val bookIds = orderedBooks.map { it.id }.distinct()
    val previews = orderedBooks.mapNotNull { it.coverUrl }.take(8)
    val session = _uiState.value.prefs.session

    viewModelScope.launch {
        try {
            val existing = _uiState.value.localCollections.firstOrNull { it.id == existingId }
            if (existing == null) {
                val created = if (session != null) {
                    val col = communityRepo.createCollection(
                        ownerId = session.userId,
                        name = cleanName,
                        description = desc.trim().ifBlank { null },
                        accentTone = accentTone,
                        isPublic = false,
                    )
                    bookIds.forEachIndexed { idx, bid ->
                        runCatching { communityRepo.addBookToCollection(col.id, bid, session.userId, position = idx) }
                    }
                    col.copy(bookIds = bookIds, bookCount = bookIds.size, previewCovers = previews)
                } else {
                    BookCollection(
                        id = "local_${UUID.randomUUID()}",
                        name = cleanName,
                        description = desc.trim().ifBlank { null },
                        accentTone = accentTone,
                        isPublic = false,
                        isLocal = true,
                        bookIds = bookIds,
                        bookCount = bookIds.size,
                        previewCovers = previews,
                    )
                }
                val nextCols = listOf(created) + _uiState.value.localCollections
                persistLocalCollections(nextCols)
            } else {
                val updated = existing.copy(
                    name = cleanName,
                    description = desc.trim().ifBlank { null },
                    accentTone = accentTone,
                    bookIds = bookIds,
                    bookCount = bookIds.size,
                    previewCovers = previews,
                )
                if (!existing.isLocal && session != null) {
                    communityRepo.updateCollection(existing.id, session.userId, name = cleanName, description = desc, accentTone = accentTone)
                    val removed = existing.bookIds.filterNot { it in bookIds }
                    val added = bookIds.filterNot { it in existing.bookIds }
                    removed.forEach { bid -> runCatching { communityRepo.removeBookFromCollection(existing.id, bid, session.userId) } }
                    added.forEach { bid -> runCatching { communityRepo.addBookToCollection(existing.id, bid, session.userId) } }
                    runCatching { communityRepo.reorderCollectionBooks(existing.id, bookIds, session.userId) }
                }
                val nextCols = _uiState.value.localCollections.map { if (it.id == updated.id) updated else it }
                persistLocalCollections(nextCols)
            }
            showSnackbar(if (isBn) "বুকলিস্ট সংরক্ষিত হয়েছে" else "Booklist saved")
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showErrorSnackbar(t)
        }
    }
}

fun OpenShelfViewModel.toggleCollectionBooks(collectionId: String, books: List<Book>) {
    val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId } ?: return
    val (updated, added) = BooklistAssignmentLogic.toggleBooksInCollection(target, books)
    val next = _uiState.value.localCollections.map { if (it.id == collectionId) updated else it }
    viewModelScope.launch {
        persistLocalCollections(next)
        val session = _uiState.value.prefs.session
        if (!target.isLocal && session != null) {
            books.forEach { b ->
                runCatching {
                    if (added) communityRepo.addBookToCollection(collectionId, b.id, session.userId)
                    else communityRepo.removeBookFromCollection(collectionId, b.id, session.userId)
                }
            }
        }
    }
}

fun OpenShelfViewModel.createCollectionWithBooks(name: String, books: List<Book>) {
    saveBooklist(existingId = null, name = name, desc = "", accentTone = "evergreen", orderedBooks = books)
}

fun OpenShelfViewModel.reorderCollectionBooks(collectionId: String, orderedIds: List<String>) {
    val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId } ?: return
    val updated = target.copy(bookIds = orderedIds, bookCount = orderedIds.size)
    val next = _uiState.value.localCollections.map { if (it.id == collectionId) updated else it }
    viewModelScope.launch {
        persistLocalCollections(next)
        val session = _uiState.value.prefs.session
        if (!target.isLocal && session != null) {
            runCatching { communityRepo.reorderCollectionBooks(collectionId, orderedIds, session.userId) }
        }
    }
}

fun OpenShelfViewModel.renameCollection(collectionId: String, newName: String) {
    updateCollectionMetadata(collectionId, newName, _uiState.value.localCollections.firstOrNull { it.id == collectionId }?.description.orEmpty())
}

fun OpenShelfViewModel.updateCollectionMetadata(collectionId: String, name: String, desc: String) {
    val cleanName = name.trim()
    if (cleanName.isEmpty()) return
    val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId } ?: return
    val updated = target.copy(name = cleanName, description = desc.trim().ifBlank { null })
    val next = _uiState.value.localCollections.map { if (it.id == collectionId) updated else it }
    viewModelScope.launch {
        persistLocalCollections(next)
        val session = _uiState.value.prefs.session
        if (!target.isLocal && session != null) {
            runCatching { communityRepo.updateCollection(collectionId, session.userId, name = cleanName, description = desc) }
        }
    }
}

fun OpenShelfViewModel.removeBookFromCollection(collectionId: String, bookId: String) {
    val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId } ?: return
    val remaining = target.bookIds.filterNot { it == bookId }
    val updated = target.copy(bookIds = remaining, bookCount = remaining.size)
    val next = _uiState.value.localCollections.map { if (it.id == collectionId) updated else it }
    viewModelScope.launch {
        persistLocalCollections(next)
        val session = _uiState.value.prefs.session
        if (!target.isLocal && session != null) {
            runCatching { communityRepo.removeBookFromCollection(collectionId, bookId, session.userId) }
        }
    }
}

fun OpenShelfViewModel.deleteCollection(collectionId: String) {
    val target = _uiState.value.localCollections.firstOrNull { it.id == collectionId }
    val next = _uiState.value.localCollections.filterNot { it.id == collectionId }
    viewModelScope.launch {
        persistLocalCollections(next)
        if (_uiState.value.selectedCollection?.id == collectionId) {
            closeCollection()
        }
        val session = _uiState.value.prefs.session
        if (target != null && !target.isLocal && session != null) {
            runCatching { communityRepo.deleteCollection(collectionId, session.userId) }
        }
    }
}

fun OpenShelfViewModel.toggleSavePublicCollection(collection: BookCollection) {
    val session = _uiState.value.prefs.session ?: run {
        setAuthDialogOpen(true)
        return
    }
    viewModelScope.launch {
        try {
            val (saved, newCount) = communityRepo.toggleCollectionSave(collection.id, session.userId)
            _uiState.update { st ->
                val updatedCol = collection.copy(iSaved = saved, saveCount = newCount)
                val nextSavedList = if (saved) (listOf(updatedCol) + st.savedPublicCollections).distinctBy { it.id }
                else st.savedPublicCollections.filterNot { it.id == collection.id }
                st.copy(
                    savedPublicCollections = nextSavedList,
                    selectedCollection = if (st.selectedCollection?.id == collection.id) updatedCol else st.selectedCollection,
                    publicCollections = st.publicCollections.map { if (it.id == collection.id) updatedCol else it },
                )
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (t: Throwable) {
            showErrorSnackbar(t)
        }
    }
}

fun OpenShelfViewModel.customizeCopyOfCollection(collection: BookCollection) {
    val books = _uiState.value.selectedCollectionBooks
    val copyName = if (isBn) "${collection.name} (কপি)" else "${collection.name} (Copy)"
    saveBooklist(existingId = null, name = copyName, desc = collection.description.orEmpty(), accentTone = collection.accentTone, orderedBooks = books)
}

fun OpenShelfViewModel.clearReadingHistory() {
    val userId = _uiState.value.prefs.session?.userId ?: return
    _uiState.update { it.copy(history = emptyList()) }
    viewModelScope.launch {
        runCatching { catalogRepo.clearUserHistory(userId) }
        showSnackbar(if (isBn) "পড়ার ইতিহাস মুছে ফেলা হয়েছে" else "Reading history cleared")
    }
}

fun OpenShelfViewModel.setBooklistSearchQuery(query: String) {
    _uiState.update { it.copy(booklistSearchQuery = query) }
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        _uiState.update { it.copy(booklistSearchResults = emptyList(), isBooklistSearching = false) }
        return
    }
    viewModelScope.launch {
        _uiState.update { it.copy(isBooklistSearching = true) }
        delay(200L)
        val st = _uiState.value
        val qLower = trimmed.lowercase(Locale.US)
        val map = LinkedHashMap<String, Pair<Book, MutableSet<BooklistCandidateSource>>>()
        fun addPool(pool: List<Book>, src: BooklistCandidateSource) {
            for (b in pool) {
                if (b.title.lowercase(Locale.US).contains(qLower) || b.author.lowercase(Locale.US).contains(qLower)) {
                    val entry = map.getOrPut(b.id) { b to LinkedHashSet() }
                    entry.second.add(src)
                }
            }
        }
        addPool(st.history, BooklistCandidateSource.HISTORY)
        addPool(st.bookmarks + st.myUploads, BooklistCandidateSource.ACTIVITY)
        val remote = runCatching { catalogRepo.searchBooks(query = trimmed, limit = 14) }.getOrDefault(emptyList())
        addPool(remote, BooklistCandidateSource.CATALOG)
        _uiState.update {
            it.copy(
                booklistSearchResults = map.values.map { (b, srcs) -> BooklistSearchCandidate(b, srcs) },
                isBooklistSearching = false,
            )
        }
    }
}

private suspend fun OpenShelfViewModel.persistLocalCollections(collections: List<BookCollection>) {
    store.saveLocalCollections(collections.filter { it.isLocal })
    _uiState.update { st ->
        st.copy(
            localCollections = collections,
            selectedCollection = st.selectedCollection?.let { cur -> collections.firstOrNull { it.id == cur.id } ?: cur },
        )
    }
}
