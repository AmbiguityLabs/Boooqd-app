package com.example.openshelf.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.openshelf.core.HashtagUtils
import com.example.openshelf.core.PdfUploadStaging
import com.example.openshelf.core.StagedUploadPdf
import com.example.openshelf.data.DraftAutosaveStore
import com.example.openshelf.data.UploadDraftSnapshot
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.AuthorSummary
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookTag
import com.example.openshelf.model.Category
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.UserQuota
import com.example.openshelf.model.UserSession
import com.example.openshelf.ui.components.AnimatedCheckToggle
import com.example.openshelf.ui.components.AnimatedSuccessCheck
import com.example.openshelf.ui.components.BoooqdAnimatedHeading
import com.example.openshelf.ui.components.BoooqdWarningIcon
import com.example.openshelf.ui.components.BorderBeam
import com.example.openshelf.ui.components.CloudHeartBookUploadStage
import com.example.openshelf.ui.components.DraftRestoredBanner
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.M3ExpressiveLinearProgress
import com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator
import com.example.openshelf.ui.components.PinnedUploadLoadingBar
import com.example.openshelf.ui.components.RegisterUnsavedGuard
import com.example.openshelf.ui.components.UnsavedWarningContext
import com.example.openshelf.ui.components.UploadChoreographyPhase
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.components.classifyUploadWarning
import com.example.openshelf.ui.components.tintColor
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.viewmodel.OpenShelfTab
import com.example.openshelf.ui.viewmodel.PendingUploadSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun UploadScreen(
    session: UserSession?,
    categories: List<Category>,
    authors: List<AuthorSummary> = emptyList(),
    availableTags: List<BookTag>,
    quota: UserQuota?,
    lang: AppLang,
    useBnDigits: Boolean,
    isUploading: Boolean,
    uploadProgress: Float,
    uploadCloudAnimationEnabled: Boolean = true,
    uploadError: String? = null,
    existingDuplicateBook: Book? = null,
    isCheckingDuplicatePdf: Boolean = false,
    activeUploadTitle: String? = null,
    activeUploadAuthor: String? = null,
    activeUploadBytes: Long = 0L,
    activeUploadPages: Int = 0,
    uploadSuccessToken: Int = 0,
    pendingUploadSource: PendingUploadSource? = null,
    onConsumePendingUploadSource: (Long) -> Unit = {},
    onCheckDuplicatePdf: (sha256: String?, titleGuess: String?, authorGuess: String?) -> Unit = { _, _, _ -> },
    onClearExistingDuplicateBook: () -> Unit = {},
    onOpenExistingBook: (Book) -> Unit = {},
    onReadExistingBook: (Book) -> Unit = {},
    onClearUploadError: () -> Unit = {},
    onCancelUpload: () -> Unit = {},
    onOpenAuth: () -> Unit,
    onUploadBook: (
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
        precomputedHeadHex: String?,
        ownedByStaging: Boolean,
        pageCount: Int,
        authorAvatarUrl: String?,
        publishedDate: String?,
        editionNumber: Int?,
        parentBookId: String?,
        workGroupId: String?,
        onSuccess: () -> Unit,
    ) -> Unit,
    pendingEditionParentBook: Book? = null,
    onClearPendingEdition: () -> Unit = {},
    pendingFulfillRequest: com.example.openshelf.model.BookRequest? = null,
    onClearPendingFulfillRequest: () -> Unit = {},
    discardDraftToken: Int = 0,
    onUnsavedDraftChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    val isBn = lang == AppLang.BN

    var stagedPdf by remember { mutableStateOf<StagedUploadPdf?>(null) }
    var isStagingPdf by remember { mutableStateOf(false) }
    var stagingDisplayName by remember { mutableStateOf<String?>(null) }
    var stagingCopiedBytes by remember { mutableLongStateOf(0L) }
    var stagingTotalBytes by remember { mutableLongStateOf(0L) }
    var pdfError by remember { mutableStateOf<String?>(null) }
    var customCoverFile by remember { mutableStateOf<File?>(null) }
    var customCoverUri by remember { mutableStateOf<Uri?>(null) }
    var showDocumentScanner by remember { mutableStateOf(false) }

    // Simple, zero-hardcode form fields
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var selectedAuthorAvatarUrl by remember { mutableStateOf<String?>(null) }
    var nicheText by remember { mutableStateOf("") }
    var hashtagInput by remember { mutableStateOf("") }
    var hashtags by remember { mutableStateOf<List<String>>(emptyList()) }
    var description by remember { mutableStateOf("") }
    var language by remember { mutableStateOf("bn") }
    var publishedYearText by remember { mutableStateOf("") }
    var publishedDateText by remember { mutableStateOf("") }
    var editionNumberText by remember { mutableStateOf("") }
    var editionLabel by remember { mutableStateOf("") }
    var isPrivate by remember { mutableStateOf(false) }
    var rightsConfirmed by remember { mutableStateOf(false) }
    var moreOptionsExpanded by remember { mutableStateOf(false) }

    var attemptedSubmit by remember { mutableStateOf(false) }
    var pdfShake by remember { mutableIntStateOf(0) }
    var metaShake by remember { mutableIntStateOf(0) }
    var rightsShake by remember { mutableIntStateOf(0) }
    var submitErrorShake by remember { mutableIntStateOf(0) }
    var uploadSuccessCheck by remember { mutableStateOf(false) }
    var lastHandledSuccessToken by remember { mutableIntStateOf(uploadSuccessToken) }
    var lastHandledDiscardToken by remember { mutableIntStateOf(discardDraftToken) }

    // Choreographed cloud-heart upload state + visual snapshots (preserved through exit ascent)
    var choreographyPhase by remember {
        mutableStateOf(if (isUploading) UploadChoreographyPhase.UPLOADING else UploadChoreographyPhase.IDLE)
    }
    var uploadCoverBitmapSnap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var uploadCoverUriSnap by remember { mutableStateOf<Uri?>(null) }
    var uploadTitleSnap by remember { mutableStateOf(activeUploadTitle.orEmpty()) }
    var uploadAuthorSnap by remember { mutableStateOf(activeUploadAuthor.orEmpty()) }
    var uploadBytesSnap by remember { mutableLongStateOf(activeUploadBytes) }
    var pendingSuccessReset by remember { mutableStateOf(false) }
    var hasObservedActiveUpload by remember { mutableStateOf(isUploading) }

    // Deferred action while waiting for optional Android 13+ notification permission prompt
    var pendingDispatchAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { _ ->
        // Always proceed with upload even if user declines notification permission
        pendingDispatchAction?.invoke()
        pendingDispatchAction = null
    }

    var restorableDraft by remember { mutableStateOf<UploadDraftSnapshot?>(null) }
    var draftPromptResolved by remember { mutableStateOf(false) }

    LaunchedEffect(pendingEditionParentBook?.id) {
        val parent = pendingEditionParentBook ?: return@LaunchedEffect
        title = parent.title
        author = parent.author
        selectedAuthorAvatarUrl = parent.authorAvatarUrl
        nicheText = parent.category
        language = parent.language
        val nextNum = (parent.editionNumber ?: 1) + 1
        editionNumberText = nextNum.toString()
        editionLabel = if (isBn) "${Formatters.number(nextNum, useBnDigits)}ম সংস্করণ" else "Edition $nextNum"
        moreOptionsExpanded = true
        restorableDraft = null
        draftPromptResolved = true
    }

    LaunchedEffect(pendingFulfillRequest?.id) {
        val req = pendingFulfillRequest ?: return@LaunchedEffect
        title = req.title
        if (req.author.isNotBlank()) author = req.author
        req.customNiche?.takeIf { it.isNotBlank() }?.let { nicheText = it }
        req.note?.takeIf { it.isNotBlank() }?.let { description = it }
        restorableDraft = null
        draftPromptResolved = true
    }

    fun clearDraft() {
        attemptedSubmit = false
        stagedPdf = null
        customCoverFile = null
        customCoverUri = null
        pdfError = null
        title = ""
        author = ""
        selectedAuthorAvatarUrl = null
        nicheText = ""
        hashtagInput = ""
        hashtags = emptyList()
        description = ""
        publishedYearText = ""
        publishedDateText = ""
        editionNumberText = ""
        editionLabel = ""
        isPrivate = false
        rightsConfirmed = false
        restorableDraft = null
        onClearPendingEdition()
        scope.launch { DraftAutosaveStore.clearUploadDraft(context) }
        onClearUploadError()
        onClearExistingDuplicateBook()
    }

    fun resetFormAfterSuccess() {
        uploadSuccessCheck = true
        clearDraft()
    }

    val hasUnsavedDraft = session != null && !isUploading && (
        stagedPdf != null ||
            isStagingPdf ||
            customCoverFile != null ||
            title.isNotBlank() ||
            author.isNotBlank() ||
            nicheText.isNotBlank() ||
            hashtagInput.isNotBlank() ||
            hashtags.isNotEmpty() ||
            description.isNotBlank() ||
            publishedYearText.isNotBlank() ||
            editionLabel.isNotBlank()
        )

    RegisterUnsavedGuard(
        key = "upload_draft",
        warningContext = UnsavedWarningContext.UPLOAD_DRAFT,
        isDirty = hasUnsavedDraft,
    )

    // Check for crash-safe autosaved draft on mount
    LaunchedEffect(session?.userId) {
        if (session != null && !draftPromptResolved && !hasUnsavedDraft && pendingUploadSource == null) {
            val saved = DraftAutosaveStore.loadUploadDraft(context)
            if (saved != null) {
                restorableDraft = saved
            } else {
                draftPromptResolved = true
            }
        }
    }

    // Debounced atomic autosave while editing
    LaunchedEffect(
        session?.userId,
        isUploading,
        restorableDraft,
        title,
        author,
        nicheText,
        hashtags,
        description,
        language,
        publishedYearText,
        editionLabel,
        isPrivate,
    ) {
        if (session == null || isUploading || restorableDraft != null) return@LaunchedEffect
        val snapshot = UploadDraftSnapshot(
            title = title,
            author = author,
            nicheText = nicheText,
            hashtags = hashtags,
            description = description,
            language = language,
            publishedYearText = publishedYearText,
            editionLabel = editionLabel,
            isPrivate = isPrivate,
        )
        if (!snapshot.hasMeaningfulContent) return@LaunchedEffect
        delay(500L)
        DraftAutosaveStore.saveUploadDraft(context, snapshot)
    }

    LaunchedEffect(hasUnsavedDraft) {
        onUnsavedDraftChanged(hasUnsavedDraft)
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onUnsavedDraftChanged(false) }
    }

    LaunchedEffect(discardDraftToken) {
        if (discardDraftToken > lastHandledDiscardToken) {
            lastHandledDiscardToken = discardDraftToken
            clearDraft()
        }
    }

    // Drive upload cloud-heart choreography transitions (or instant bar-only reset when toggled off in Settings)
    LaunchedEffect(
        isUploading,
        uploadSuccessToken,
        uploadCloudAnimationEnabled,
        activeUploadTitle,
        activeUploadAuthor,
        activeUploadBytes,
    ) {
        if (isUploading) {
            hasObservedActiveUpload = true
            uploadCoverBitmapSnap = stagedPdf?.autoCoverBitmap ?: uploadCoverBitmapSnap
            uploadCoverUriSnap = customCoverUri ?: uploadCoverUriSnap
            uploadTitleSnap = (activeUploadTitle ?: title).ifBlank { uploadTitleSnap }
            uploadAuthorSnap = (activeUploadAuthor ?: author).ifBlank { uploadAuthorSnap }
            uploadBytesSnap = activeUploadBytes.takeIf { it > 0L }
                ?: stagedPdf?.probe?.fileSizeBytes
                ?: uploadBytesSnap
            if (choreographyPhase == UploadChoreographyPhase.IDLE) {
                pendingSuccessReset = false
                choreographyPhase = UploadChoreographyPhase.UPLOADING
            }
        } else if (uploadSuccessToken > lastHandledSuccessToken) {
            lastHandledSuccessToken = uploadSuccessToken
            hasObservedActiveUpload = false
            if (uploadCloudAnimationEnabled && choreographyPhase == UploadChoreographyPhase.UPLOADING) {
                pendingSuccessReset = true
                choreographyPhase = UploadChoreographyPhase.ASCENDING
            } else {
                pendingSuccessReset = false
                choreographyPhase = UploadChoreographyPhase.IDLE
                uploadCoverBitmapSnap = null
                uploadCoverUriSnap = null
                uploadTitleSnap = ""
                uploadAuthorSnap = ""
                uploadBytesSnap = 0L
                resetFormAfterSuccess()
            }
        } else if (hasObservedActiveUpload && choreographyPhase == UploadChoreographyPhase.UPLOADING && !pendingSuccessReset) {
            // Upload failed or cancelled — return form UI cleanly so errors/matches are visible
            hasObservedActiveUpload = false
            choreographyPhase = UploadChoreographyPhase.IDLE
            uploadCoverBitmapSnap = null
            uploadCoverUriSnap = null
        } else if (!uploadCloudAnimationEnabled &&
            (choreographyPhase == UploadChoreographyPhase.ASCENDING || choreographyPhase == UploadChoreographyPhase.RESTORING_UI)
        ) {
            if (pendingSuccessReset) {
                pendingSuccessReset = false
                resetFormAfterSuccess()
            }
            hasObservedActiveUpload = false
            choreographyPhase = UploadChoreographyPhase.IDLE
            uploadCoverBitmapSnap = null
            uploadCoverUriSnap = null
            uploadTitleSnap = ""
            uploadAuthorSnap = ""
            uploadBytesSnap = 0L
        }
    }

    LaunchedEffect(choreographyPhase, isUploading, hasObservedActiveUpload) {
        if (choreographyPhase == UploadChoreographyPhase.UPLOADING && !isUploading && !hasObservedActiveUpload) {
            delay(1800L)
            if (!isUploading && !hasObservedActiveUpload && choreographyPhase == UploadChoreographyPhase.UPLOADING) {
                choreographyPhase = UploadChoreographyPhase.IDLE
            }
        }
        if (choreographyPhase == UploadChoreographyPhase.RESTORING_UI) {
            delay(460L)
            hasObservedActiveUpload = false
            choreographyPhase = UploadChoreographyPhase.IDLE
            uploadCoverBitmapSnap = null
            uploadCoverUriSnap = null
            uploadTitleSnap = ""
            uploadAuthorSnap = ""
            uploadBytesSnap = 0L
            pendingSuccessReset = false
        }
    }

    LaunchedEffect(uploadSuccessCheck) {
        if (uploadSuccessCheck) {
            delay(2400L)
            uploadSuccessCheck = false
        }
    }

    fun applyStagedResult(info: StagedUploadPdf, replaceTitleAuthor: Boolean) {
        stagedPdf = info
        pdfError = null
        if (replaceTitleAuthor || title.isBlank()) {
            title = info.autoFill.title
        }
        if (replaceTitleAuthor || author.isBlank()) {
            author = info.autoFill.author
        }
        language = info.autoFill.language
        onCheckDuplicatePdf(info.probe.sha256Hex, info.autoFill.title, info.autoFill.author)
    }

    fun stageFromUri(uri: Uri, fallbackName: String?, replaceTitleAuthor: Boolean) {
        isStagingPdf = true
        stagingDisplayName = fallbackName
        stagingCopiedBytes = 0L
        stagingTotalBytes = 0L
        pdfError = null
        onClearUploadError()
        onClearExistingDuplicateBook()
        customCoverFile = null
        customCoverUri = null

        scope.launch {
            try {
                val staged = PdfUploadStaging.stagePdfFromUri(
                    context = context,
                    uri = uri,
                    isBn = isBn,
                    fallbackDisplayName = fallbackName,
                    onCopyProgress = { copied, total ->
                        stagingCopiedBytes = copied
                        stagingTotalBytes = total
                    },
                )
                applyStagedResult(staged, replaceTitleAuthor = replaceTitleAuthor)
            } catch (t: Throwable) {
                pdfError = t.message ?: if (isBn) "বই ফাইলটি যাচাই করা যায়নি" else "Could not prepare book file"
            } finally {
                isStagingPdf = false
                stagingDisplayName = null
            }
        }
    }

    fun stageFromLocalFile(file: File, displayName: String) {
        isStagingPdf = true
        stagingDisplayName = displayName
        stagingCopiedBytes = 0L
        stagingTotalBytes = file.length()
        pdfError = null
        onClearUploadError()
        onClearExistingDuplicateBook()
        customCoverFile = null
        customCoverUri = null

        scope.launch {
            try {
                val staged = PdfUploadStaging.stageExistingLocalPdf(
                    context = context,
                    file = file,
                    displayName = displayName,
                    isBn = isBn,
                )
                applyStagedResult(staged, replaceTitleAuthor = true)
            } catch (t: Throwable) {
                pdfError = t.message ?: if (isBn) "বই ফাইলটি যাচাই করা যায়নি" else "Could not prepare book file"
            } finally {
                isStagingPdf = false
                stagingDisplayName = null
            }
        }
    }

    // Consume PDF handed off from Telegram / floating Share Chooser / Local Reader once signed in
    LaunchedEffect(pendingUploadSource?.token, session != null) {
        val src = pendingUploadSource ?: return@LaunchedEffect
        if (session == null) return@LaunchedEffect
        onConsumePendingUploadSource(src.token)
        when (src) {
            is PendingUploadSource.SharedUri -> stageFromUri(src.uri, src.displayName, replaceTitleAuthor = true)
            is PendingUploadSource.LocalFile -> stageFromLocalFile(src.file, src.displayName)
        }
    }

    // Zero-permission SAF PDF picker
    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        stageFromUri(uri, fallbackName = null, replaceTitleAuthor = true)
    }

    // Zero-permission Android Photo Picker for custom cover
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        customCoverUri = uri
        scope.launch(Dispatchers.IO) {
            runCatching {
                val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
                val out = File(stagingDir, "custom_cover_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(out).use { fos -> input.copyTo(fos, 131_072) }
                }
                customCoverFile = out
            }
        }
    }

    if (session == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(24.dp),
                tone = BoooqdGlassTone.CARD,
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    if (pendingUploadSource != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = if (isBn) "আপনার শেয়ার করা PDF প্রস্তুত আছে — সাইন ইন করলেই আপলোড ফর্ম খুলবে"
                                else "Your shared PDF is ready — sign in to continue uploading",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Outlined.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = if (isBn) "বই আপলোড করুন" else "Contribute a Book",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = if (isBn) {
                            "কমিউনিটি লাইব্রেরিতে বই শেয়ার করতে বা আপনার প্রাইভেট শেলফে পিডিএফ রাখতে Google দিয়ে সাইন ইন করুন।"
                        } else {
                            "Sign in with your Google account to share open books with the community or keep PDFs in your private shelf."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(
                        onClick = onOpenAuth,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("upload_signin_button"),
                    ) {
                        Text(if (isBn) "Google দিয়ে সাইন ইন করুন" else "Sign in with Google")
                    }
                }
            }
        }
        return
    }

    val cleanNiche = HashtagUtils.normalizeNicheName(nicheText)
    val matchedCategory = remember(cleanNiche, categories) {
        if (cleanNiche.isBlank()) null
        else categories.firstOrNull { it.name.equals(cleanNiche, ignoreCase = true) }
    }
    val effectivePdfFile = stagedPdf?.file?.takeIf { it.exists() && it.length() > 16L }

    val missingUploadReason = when {
        isStagingPdf -> if (isBn) "বই ফাইল প্রস্তুত হচ্ছে, একটু অপেক্ষা করুন..." else "Preparing your book file, please wait..."
        effectivePdfFile == null -> if (isBn) "প্রথমে একটি বই ফাইল নির্বাচন করুন।" else "Select a book file first."
        title.trim().length < 2 -> if (isBn) "বইয়ের নাম লিখুন (কমপক্ষে ২ অক্ষর)।" else "Enter the book title (minimum 2 characters)."
        cleanNiche.length < 2 -> if (isBn) "ক্যাটাগরি বা নতুন নিশের নাম লিখুন।" else "Pick or type a category / niche."
        !rightsConfirmed -> if (isBn) "উপরে শেয়ার করার অনুমতি বক্সটি টিক দিন।" else "Confirm the sharing permission checkbox above."
        else -> null
    }
    val canSubmit = !isUploading && !isStagingPdf && missingUploadReason == null

    val uploadListState = rememberLazyListState()
    val collapseFraction by remember {
        derivedStateOf {
            if (uploadListState.firstVisibleItemIndex > 0) 1f
            else (uploadListState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    LaunchedEffect(collapseFraction, isBn) {
        scrollCollapse?.reportScroll(
            OpenShelfTab.UPLOAD,
            if (isBn) "বই আপলোড" else "Upload",
            collapseFraction,
        )
    }

    val isFormHiddenForChoreography = uploadCloudAnimationEnabled && (
        choreographyPhase == UploadChoreographyPhase.UPLOADING ||
            choreographyPhase == UploadChoreographyPhase.ASCENDING
        )
    val showPinnedBar = choreographyPhase != UploadChoreographyPhase.IDLE || isUploading
    val formTopPadding by animateDpAsState(
        targetValue = if (!uploadCloudAnimationEnabled && showPinnedBar) 92.dp else 8.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "upload_form_top_clearance",
    )

    val formAlpha by animateFloatAsState(
        targetValue = if (isFormHiddenForChoreography) 0f else 1f,
        animationSpec = if (isFormHiddenForChoreography) {
            tween(durationMillis = 170, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "upload_form_vanish_alpha",
    )
    val formScale by animateFloatAsState(
        targetValue = if (isFormHiddenForChoreography) 0.94f else 1f,
        animationSpec = if (isFormHiddenForChoreography) {
            tween(durationMillis = 170, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 360, easing = FastOutSlowInEasing)
        },
        label = "upload_form_vanish_scale",
    )

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Upload Form UI Elements (vanish cleanly on submit when animation is ON, or stay visible when OFF)
        if (!isFormHiddenForChoreography || formAlpha > 0.01f) {
            LazyColumn(
                state = uploadListState,
                userScrollEnabled = !isFormHiddenForChoreography,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = formAlpha
                        scaleX = formScale
                        scaleY = formScale
                    },
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = formTopPadding,
                    bottom = boooqdBottomNavClearance(108.dp),
                ),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
        item(key = "upload_header") {
            BoooqdAnimatedHeading(
                text = if (isBn) "বই আপলোড" else "Upload Book",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        }

        if (pendingEditionParentBook != null && !isUploading) {
            item(key = "upload_edition_parent_banner") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    borderWidth = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_edition_parent_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isBn) "নতুন সংস্করণ আপলোড হচ্ছে" else "Uploading New Edition",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = pendingEditionParentBook.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onClearPendingEdition,
                            modifier = Modifier.testTag("upload_clear_edition_parent"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "নতুন সংস্করণ বাতিল" else "Clear parent edition",
                            )
                        }
                    }
                }
            }
        }

        if (pendingFulfillRequest != null && !isUploading) {
            item(key = "upload_fulfill_request_banner") {
                BoooqdGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    tone = BoooqdGlassTone.CARD,
                    borderColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f),
                    borderWidth = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_fulfill_request_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (isBn) "অনুরোধ পূরণে আপলোড হচ্ছে" else "Fulfilling Community Request",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                text = pendingFulfillRequest.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(
                            onClick = onClearPendingFulfillRequest,
                            modifier = Modifier.testTag("upload_clear_fulfill_request"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "লিঙ্ক বাতিল" else "Clear linked request",
                            )
                        }
                    }
                }
            }
        }

        // Crash-safe autosaved draft recovery banner
        val savedDraft = restorableDraft
        if (savedDraft != null && !isUploading) {
            item(key = "upload_restore_draft_banner") {
                val previewLabel = savedDraft.title.ifBlank { savedDraft.nicheText.ifBlank { savedDraft.author } }
                DraftRestoredBanner(
                    titleEn = "Unfinished upload draft found",
                    titleBn = "অসমাপ্ত আপলোড খসড়া পাওয়া গেছে",
                    subtitleEn = if (previewLabel.isNotBlank()) {
                        "Pick up where you left off on \"$previewLabel\"."
                    } else {
                        "We kept the book details you entered safe."
                    },
                    subtitleBn = if (previewLabel.isNotBlank()) {
                        "\"$previewLabel\"-এর কাজ যেখান থেকে ছেড়েছিলেন সেখান থেকেই শুরু করুন।"
                    } else {
                        "আপনার লেখা বইয়ের তথ্যগুলো নিরাপদে সংরক্ষিত আছে।"
                    },
                    lang = lang,
                    testTagPrefix = "upload_draft_restore",
                    onRestore = {
                        title = savedDraft.title
                        author = savedDraft.author
                        nicheText = savedDraft.nicheText
                        hashtags = savedDraft.hashtags
                        description = savedDraft.description
                        language = savedDraft.language
                        publishedYearText = savedDraft.publishedYearText
                        editionLabel = savedDraft.editionLabel
                        isPrivate = savedDraft.isPrivate
                        restorableDraft = null
                        draftPromptResolved = true
                    },
                    onDismiss = {
                        restorableDraft = null
                        draftPromptResolved = true
                        scope.launch { DraftAutosaveStore.clearUploadDraft(context) }
                    },
                )
            }
        }

        // Minimal centered PDF upload selector
        item(key = "upload_pdf_picker") {
            val showPdfMissing = attemptedSubmit && effectivePdfFile == null && !isStagingPdf
            val stripShape = RoundedCornerShape(24.dp)
            val accentColor = when {
                showPdfMissing || !pdfError.isNullOrBlank() -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.primary
            }
            BoooqdGlassSurface(
                onClick = { pdfPicker.launch(com.example.openshelf.core.BookFormatSupport.UPLOAD_ACCEPT_MIME_TYPES) },
                enabled = !isUploading && !isStagingPdf,
                shape = stripShape,
                tone = if (LocalBoooqdGlass.current.isDark) BoooqdGlassTone.SUBTLE else BoooqdGlassTone.CARD,
                enableBorderBeam = false,
                borderColor = when {
                    showPdfMissing || !pdfError.isNullOrBlank() -> MaterialTheme.colorScheme.error
                    stagedPdf != null -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                },
                borderWidth = if (showPdfMissing || !pdfError.isNullOrBlank() || stagedPdf != null) 1.dp else 0.75.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdErrorShake(pdfShake)
                    .testTag("upload_pick_pdf_card"),
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (!isStagingPdf && !showPdfMissing && pdfError.isNullOrBlank()) {
                        BorderBeam(
                            modifier = Modifier.matchParentSize(),
                            size = 64.dp,
                            durationMillis = 7000,
                            borderWidth = 1.dp,
                            cornerRadius = 24.dp,
                            colorFrom = accentColor,
                            colorTo = accentColor.copy(alpha = 0.18f),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                    ) {
                    if (stagedPdf != null && !isUploading && !isStagingPdf) {
                        IconButton(
                            onClick = {
                                stagedPdf = null
                                customCoverFile = null
                                customCoverUri = null
                                pdfError = null
                                onClearExistingDuplicateBook()
                                onClearUploadError()
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .testTag("upload_clear_pdf_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = if (isBn) "PDF সরান" else "Clear selected PDF",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when {
                            isStagingPdf -> {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
                                        .border(
                                            0.75.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                            RoundedCornerShape(20.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    M3ExpressiveLoadingIndicator(
                                        size = 28.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                Text(
                                    text = stagingDisplayName ?: if (isBn) "PDF প্রস্তুত হচ্ছে..." else "Preparing PDF...",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                )
                                if (stagingTotalBytes > 0L) {
                                    val frac = (stagingCopiedBytes.toFloat() / stagingTotalBytes.coerceAtLeast(1L).toFloat())
                                        .coerceIn(0.05f, 1f)
                                    val cStr = Formatters.fileSize(stagingCopiedBytes, useBnDigits)
                                    val tStr = Formatters.fileSize(stagingTotalBytes, useBnDigits)
                                    M3ExpressiveLinearProgress(
                                        progress = { frac },
                                        modifier = Modifier.fillMaxWidth(0.7f),
                                    )
                                    Text(
                                        text = "$cStr / $tStr",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            stagedPdf != null -> {
                                val info = stagedPdf!!
                                val sizeStr = Formatters.fileSize(effectivePdfFile?.length() ?: info.probe.fileSizeBytes, useBnDigits)
                                val pages = info.probe.estimatedPages
                                val pagesStr = if (pages > 0) " • ${Formatters.digits(pages.toString(), useBnDigits)}p" else ""

                                Box(
                                    modifier = Modifier
                                        .width(56.dp)
                                        .aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            0.75.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            RoundedCornerShape(11.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        customCoverUri != null -> {
                                            AsyncImage(
                                                model = customCoverUri,
                                                contentDescription = if (isBn) "নির্বাচিত কভার" else "Selected cover",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        info.autoCoverBitmap != null -> {
                                            val autoCoverImageBitmap = remember(info.autoCoverBitmap) {
                                                info.autoCoverBitmap.asImageBitmap()
                                            }
                                            Image(
                                                bitmap = autoCoverImageBitmap,
                                                contentDescription = if (isBn) "স্বয়ংক্রিয় কভার" else "Auto cover",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        else -> {
                                            Icon(
                                                Icons.Outlined.PictureAsPdf,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = info.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 11.5.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                )
                                Text(
                                    text = "$sizeStr$pagesStr",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )

                                OutlinedButton(
                                    onClick = {
                                        coverPicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    enabled = !isUploading,
                                    shape = RoundedCornerShape(16.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("upload_pick_cover_button"),
                                ) {
                                    Icon(
                                        Icons.Outlined.Image,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = if (customCoverUri != null) {
                                            if (isBn) "কভার বদলান" else "Change cover"
                                        } else {
                                            if (isBn) "কভার বাছুন" else "Cover"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    )
                                }
                            }

                            else -> {
                                // Centered decorative PDF upload emblem
                                Box(
                                    modifier = Modifier.size(72.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        accentColor.copy(alpha = 0.16f),
                                                        accentColor.copy(alpha = 0.06f),
                                                    ),
                                                ),
                                            )
                                            .border(
                                                1.dp,
                                                accentColor.copy(alpha = 0.34f),
                                                RoundedCornerShape(20.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PictureAsPdf,
                                            contentDescription = if (isBn) "PDF আপলোড" else "Upload PDF",
                                            tint = accentColor,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(accentColor)
                                            .border(
                                                1.5.dp,
                                                MaterialTheme.colorScheme.surface,
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ArrowUpward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }

                                Text(
                                    text = if (isBn) "বই ফাইল আপলোড *" else "Upload Book File *",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = if (showPdfMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = when {
                                        showPdfMissing -> if (isBn) "বইয়ের ফাইল বাছুন" else "Select book file"
                                        else -> if (isBn) "PDF, EPUB, MOBI, AZW3, FB2, CBZ, DJVU • সর্বোচ্চ ২৫০ MB"
                                        else "PDF, EPUB, MOBI, AZW3, FB2, CBZ, DJVU • Max 250 MB"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (showPdfMissing) {
                                        MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                                    },
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                    }
                }
            }
            if (!isUploading && !isStagingPdf) {
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { showDocumentScanner = true },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("upload_scan_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DocumentScanner,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isBn) {
                            "ক্যাম-স্ক্যান (ছবি থেকে PDF বানান)"
                        } else {
                            "Scan Pages to PDF"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (!pdfError.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = pdfError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            AnimatedVisibility(visible = existingDuplicateBook != null && !isUploading) {
                existingDuplicateBook?.let { match ->
                    Column {
                        Spacer(Modifier.height(10.dp))
                        ExistingDatabaseBookCard(
                            book = match,
                            currentUserId = session.userId,
                            lang = lang,
                            useBnDigits = useBnDigits,
                            onReadNow = { onReadExistingBook(match) },
                            onOpenDetails = { onOpenExistingBook(match) },
                            testTagPrefix = "upload_existing_book",
                        )
                    }
                }
            }
            AnimatedVisibility(visible = isCheckingDuplicatePdf && existingDuplicateBook == null && !isUploading) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (isBn) "ডাটাবেসে বইটি আগে থেকে আছে কিনা যাচাই হচ্ছে..." else "Checking if this book already exists in database...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Core Editorial Metadata Section: Title, Author (signature pill), Niche, Hashtags, Description
        item(key = "upload_metadata") {
            Column(
                modifier = Modifier.boooqdErrorShake(metaShake),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; onClearUploadError() },
                    label = { Text(if (isBn) "বইয়ের নাম *" else "Book Title *") },
                    isError = attemptedSubmit && title.trim().length < 2,
                    singleLine = true,
                    enabled = !isUploading,
                    shape = UploadEditorialFieldShape,
                    colors = uploadEditorialFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input"),
                )

                DynamicAuthorSelectorSection(
                    authorText = author,
                    selectedAvatarUrl = selectedAuthorAvatarUrl,
                    onAuthorSelected = { name, avatar ->
                        author = name
                        selectedAuthorAvatarUrl = avatar
                        onClearUploadError()
                    },
                    authors = authors,
                    enabled = !isUploading,
                    isBn = isBn,
                )

                DynamicNicheSelectorSection(
                    nicheText = nicheText,
                    onNicheTextChange = {
                        nicheText = it
                        onClearUploadError()
                    },
                    categories = categories,
                    isError = attemptedSubmit && cleanNiche.length < 2,
                    enabled = !isUploading,
                    isBn = isBn,
                )

                DynamicHashtagSelectorSection(
                    hashtagInput = hashtagInput,
                    onHashtagInputChange = { hashtagInput = it },
                    hashtags = hashtags,
                    onAddHashtag = { rawTag ->
                        val norm = HashtagUtils.normalizeTagName(rawTag)
                        if (norm.isNotEmpty() && hashtags.none { it.equals(norm, ignoreCase = true) }) {
                            hashtags = (hashtags + norm).take(15)
                        }
                    },
                    onRemoveHashtag = { tag ->
                        hashtags = hashtags.filterNot { it.equals(tag, ignoreCase = true) }
                    },
                    availableTags = availableTags,
                    enabled = !isUploading,
                    isBn = isBn,
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isBn) "সংক্ষিপ্ত বিবরণ" else "Description") },
                    placeholder = {
                        Text(
                            if (isBn) "বইটি সম্পর্কে ছোট নোট লিখুন (ঐচ্ছিক)"
                            else "Add a short note or summary (optional)",
                        )
                    },
                    minLines = 3,
                    maxLines = 5,
                    enabled = !isUploading,
                    shape = UploadEditorialFieldShape,
                    colors = uploadEditorialFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_description_input"),
                )
            }
        }

        // Collapsed More Options (Language, Privacy, Year/Edition)
        item(key = "upload_more_options") {
            LearnMoreAccordionCard(
                title = if (isBn) "আরও অপশন • ভাষা, প্রাইভেসি ও সংস্করণ"
                else "More Options • Language, Privacy & Edition",
                expanded = moreOptionsExpanded,
                onToggle = { moreOptionsExpanded = !moreOptionsExpanded },
                modifier = Modifier.testTag("upload_more_options_accordion"),
            ) {
                UploadMoreOptionsContent(
                    language = language,
                    onLanguageChange = { language = it; onClearUploadError() },
                    isPrivate = isPrivate,
                    onPrivateChange = { isPrivate = it },
                    publishedYearText = publishedYearText,
                    onPublishedYearChange = { publishedYearText = it },
                    editionLabel = editionLabel,
                    onEditionLabelChange = { editionLabel = it },
                    publishedDateText = publishedDateText,
                    onPublishedDateChange = { publishedDateText = it },
                    editionNumberText = editionNumberText,
                    onEditionNumberChange = { editionNumberText = it },
                    lang = lang,
                    useBnDigits = useBnDigits,
                    enabled = !isUploading,
                )
            }
        }

        // Rights Confirmation
        item(key = "upload_rights") {
            val showRightsMissing = attemptedSubmit && !rightsConfirmed
            BoooqdGlassSurface(
                shape = RoundedCornerShape(20.dp),
                tone = BoooqdGlassTone.SUBTLE,
                borderColor = if (showRightsMissing) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                borderWidth = if (showRightsMissing) 1.dp else 0.75.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .boooqdErrorShake(rightsShake),
            ) {
                AnimatedCheckToggle(
                    checked = rightsConfirmed,
                    onCheckedChange = {
                        if (!isUploading) {
                            rightsConfirmed = it
                            onClearUploadError()
                        }
                    },
                    label = if (isBn) {
                        "আমি নিশ্চিত করছি যে এই বইটি পাবলিক ডোমেইন, ওপেন-লাইসেন্সড অথবা শেয়ার করার অনুমতি আমার রয়েছে।"
                    } else {
                        "I confirm this work is public domain, openly licensed, or I hold permission to share it."
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                        .testTag("upload_rights_checkbox"),
                )
            }
        }

        // Submit CTA
        item(key = "upload_submit") {
            val submitInteraction = remember { MutableInteractionSource() }
            val activeBannerError = when {
                !uploadError.isNullOrBlank() -> uploadError
                attemptedSubmit && missingUploadReason != null -> missingUploadReason
                else -> null
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AnimatedVisibility(visible = !uploadError.isNullOrBlank() && existingDuplicateBook != null) {
                    existingDuplicateBook?.let { match ->
                        ExistingDatabaseBookCard(
                            book = match,
                            currentUserId = session.userId,
                            lang = lang,
                            useBnDigits = useBnDigits,
                            onReadNow = { onReadExistingBook(match) },
                            onOpenDetails = { onOpenExistingBook(match) },
                            testTagPrefix = "upload_error_existing_book",
                        )
                    }
                }
                AnimatedVisibility(
                    visible = !activeBannerError.isNullOrBlank() && (uploadError.isNullOrBlank() || existingDuplicateBook == null),
                ) {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                        borderWidth = 0.9.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_error_banner"),
                    ) {
                        val warningKind = classifyUploadWarning(
                            uploadError = uploadError,
                            hasPdfFile = effectivePdfFile != null,
                            hasRequiredMeta = title.trim().length >= 2 && cleanNiche.length >= 2,
                            rightsConfirmed = rightsConfirmed,
                            hasDuplicate = existingDuplicateBook != null && !uploadError.isNullOrBlank(),
                        )
                        val warningTint = warningKind.tintColor()
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            BoooqdWarningIcon(
                                kind = warningKind,
                                size = 18.dp,
                                tint = warningTint,
                            )
                            Text(
                                text = activeBannerError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = warningTint,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (!canSubmit) {
                            attemptedSubmit = true
                            submitErrorShake++
                            scope.launch {
                                val draftOffset = if (restorableDraft != null) 1 else 0
                                when {
                                    effectivePdfFile == null -> {
                                        pdfShake++
                                        uploadListState.animateScrollToItem(1 + draftOffset)
                                    }
                                    title.trim().length < 2 || cleanNiche.length < 2 -> {
                                        metaShake++
                                        uploadListState.animateScrollToItem(2 + draftOffset)
                                    }
                                    !rightsConfirmed -> {
                                        rightsShake++
                                        uploadListState.animateScrollToItem(4 + draftOffset)
                                    }
                                }
                            }
                            return@Button
                        }

                        // Commit any uncommitted hashtag still typed in the input box
                        val trailingTag = HashtagUtils.normalizeTagName(hashtagInput)
                        val finalTags = if (trailingTag.isNotEmpty() && hashtags.none { it.equals(trailingTag, ignoreCase = true) }) {
                            (hashtags + trailingTag).take(15)
                        } else {
                            hashtags
                        }
                        if (trailingTag.isNotEmpty()) {
                            hashtags = finalTags
                            hashtagInput = ""
                        }

                        attemptedSubmit = false
                        onClearUploadError()
                        val info = stagedPdf ?: return@Button
                        val submitFile = effectivePdfFile ?: info.file
                        val coverToUse = customCoverFile ?: info.autoCoverFile
                        val year = publishedYearText.toIntOrNull()?.takeIf { it in 1000..2100 }
                        val pages = info.probe.estimatedPages

                        val resolvedAvatar = selectedAuthorAvatarUrl
                            ?: authors.firstOrNull { it.name.trim().equals(author.trim(), ignoreCase = true) }?.avatarUrl

                        val dispatchUpload: () -> Unit = {
                            uploadCoverBitmapSnap = info.autoCoverBitmap
                            uploadCoverUriSnap = customCoverUri
                            uploadTitleSnap = title.trim()
                            uploadAuthorSnap = author.trim()
                            uploadBytesSnap = submitFile.length()
                            pendingSuccessReset = false
                            choreographyPhase = UploadChoreographyPhase.UPLOADING

                            onUploadBook(
                                submitFile,
                                coverToUse,
                                title.trim(),
                                author.trim(),
                                cleanNiche,
                                matchedCategory?.id?.takeIf { it > 0 },
                                language,
                                description.trim(),
                                finalTags,
                                year,
                                editionLabel.trim().ifBlank { null },
                                isPrivate,
                                info.probe.sha256Hex,
                                info.probe.headHex,
                                info.ownedByStaging,
                                pages,
                                resolvedAvatar,
                                publishedDateText.trim().ifBlank { null },
                                editionNumberText.toIntOrNull()?.takeIf { it > 0 },
                                pendingEditionParentBook?.id,
                                pendingEditionParentBook?.workGroupId ?: pendingEditionParentBook?.id,
                            ) {
                                // Handled via uploadSuccessToken -> ASCENDING -> RESTORING_UI choreography
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                        ) {
                            pendingDispatchAction = dispatchUpload
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            dispatchUpload()
                        }
                    },
                    enabled = !isUploading && !isStagingPdf,
                    interactionSource = submitInteraction,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier
                        .boooqdErrorShake(submitErrorShake)
                        .boooqdPressScale(submitInteraction)
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("upload_submit_button"),
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isUploading) {
                            if (isBn) "ব্যাকগ্রাউন্ডে আপলোড হচ্ছে..." else "Uploading in background..."
                        } else {
                            if (isBn) "লাইব্রেরিতে জমা দিন" else "Submit to Library"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                AnimatedSuccessCheck(
                    visible = uploadSuccessCheck,
                    size = 44.dp,
                    accentColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
            }
        }

        // 2. Three-Cloud Heart & Connector-Free Floating White Book Stage (only when enabled in Settings)
        if (uploadCloudAnimationEnabled && (
                choreographyPhase == UploadChoreographyPhase.UPLOADING ||
                    choreographyPhase == UploadChoreographyPhase.ASCENDING
                )
        ) {
            CloudHeartBookUploadStage(
                phase = choreographyPhase,
                progress = uploadProgress,
                bookTitle = uploadTitleSnap.ifBlank { activeUploadTitle ?: title },
                bookAuthor = uploadAuthorSnap.ifBlank { activeUploadAuthor ?: author },
                coverBitmap = uploadCoverBitmapSnap ?: stagedPdf?.autoCoverBitmap,
                coverUri = uploadCoverUriSnap ?: customCoverUri,
                lang = lang,
                onAscendFinished = {
                    if (pendingSuccessReset) {
                        resetFormAfterSuccess()
                        pendingSuccessReset = false
                    }
                    choreographyPhase = UploadChoreographyPhase.RESTORING_UI
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 74.dp, bottom = boooqdBottomNavClearance(80.dp)),
            )
        }

        // 3. Maintained Top Loading Bar across upload lifecycle
        AnimatedVisibility(
            visible = showPinnedBar,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(260)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            PinnedUploadLoadingBar(
                progress = uploadProgress,
                phase = choreographyPhase,
                title = uploadTitleSnap.ifBlank { activeUploadTitle ?: title },
                bytesTotal = uploadBytesSnap.takeIf { it > 0L }
                    ?: activeUploadBytes.takeIf { it > 0L }
                    ?: effectivePdfFile?.length()
                    ?: 0L,
                lang = lang,
                useBnDigits = useBnDigits,
                onCancelUpload = {
                    choreographyPhase = UploadChoreographyPhase.IDLE
                    onCancelUpload()
                },
            )
        }

        if (showDocumentScanner) {
            DocumentScannerSheet(
                lang = lang,
                useBnDigits = useBnDigits,
                onDismiss = { showDocumentScanner = false },
                onPdfCreated = { pdfFile, displayName ->
                    showDocumentScanner = false
                    stageFromLocalFile(pdfFile, displayName)
                },
            )
        }
    }
}
