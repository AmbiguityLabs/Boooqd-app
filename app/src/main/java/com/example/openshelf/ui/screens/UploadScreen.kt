package com.example.openshelf.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import coil.compose.AsyncImage
import com.example.openshelf.core.BookFormatSupport
import com.example.openshelf.core.BoooqdNativeCore
import com.example.openshelf.core.EbookDocumentEngine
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
import com.example.openshelf.ui.components.CloudHeartBookUploadStage
import com.example.openshelf.ui.components.LearnMoreAccordionCard
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.PinnedUploadLoadingBar
import com.example.openshelf.ui.components.UploadChoreographyPhase
import com.example.openshelf.ui.components.boooqdErrorShake
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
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

private data class StagedUploadFile(
    val file: File,
    val displayName: String,
    val format: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val sha256: String,
    val headHex: String,
    val ownedByStaging: Boolean,
    val autoCoverBitmap: Bitmap? = null,
)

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
    discardDraftToken: Int = 0,
    onUnsavedDraftChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val isBn = lang == AppLang.BN

    var stagedFile by remember { mutableStateOf<StagedUploadFile?>(null) }
    var isStagingFile by remember { mutableStateOf(false) }
    var localValidationError by remember { mutableStateOf<String?>(null) }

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
    var submitErrorShake by remember { mutableIntStateOf(0) }
    var uploadSuccessCheck by remember { mutableStateOf(false) }
    var customCoverUri by remember { mutableStateOf<Uri?>(null) }
    var customCoverFile by remember { mutableStateOf<File?>(null) }

    fun resetFormDraft() {
        val old = stagedFile
        if (old != null && old.ownedByStaging) {
            runCatching { old.file.delete() }
        }
        stagedFile = null
        customCoverFile?.let { runCatching { it.delete() } }
        customCoverFile = null
        customCoverUri = null
        localValidationError = null
        title = ""
        author = ""
        selectedAuthorAvatarUrl = null
        nicheText = ""
        hashtagInput = ""
        hashtags = emptyList()
        description = ""
        language = "bn"
        publishedYearText = ""
        publishedDateText = ""
        editionNumberText = ""
        editionLabel = ""
        isPrivate = false
        rightsConfirmed = false
        attemptedSubmit = false
        onClearExistingDuplicateBook()
        onClearUploadError()
    }

    suspend fun stageBookFile(
        file: File,
        displayName: String,
        ownedByStaging: Boolean,
    ) {
        isStagingFile = true
        localValidationError = null
        onClearUploadError()
        onClearExistingDuplicateBook()
        try {
            val result = withContext(Dispatchers.IO) {
                if (!BookFormatSupport.supportsUploadFile(file, displayName)) {
                    throw IllegalStateException(
                        if (isBn) "সমর্থিত নয় এমন ফাইল ফরম্যাট। PDF, EPUB, MOBI, AZW3, FB2 বা CBZ বাছুন।"
                        else "Unsupported file format. Please select a PDF, EPUB, MOBI, AZW3, FB2, or CBZ file.",
                    )
                }
                val fmt = BookFormatSupport.resolveBookFormat(fileName = displayName, file = file)
                var pageCount = 0
                var autoTitle: String? = null
                var autoAuthor: String? = null
                var coverBmp: Bitmap? = null

                val stagingDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
                val tmpCover = File(stagingDir, "preview_${System.currentTimeMillis()}.jpg")

                if (fmt == "pdf") {
                    val probe = BoooqdNativeCore.probePdfFile(file)
                    if (!probe.isValidHeader) {
                        throw IllegalStateException(
                            if (isBn) "ফাইলটি বৈধ PDF নয়।" else "Selected file is not a valid PDF document.",
                        )
                    }
                    if (probe.isPasswordProtected) {
                        throw IllegalStateException(
                            if (isBn) "পাসওয়ার্ড-সুরক্ষিত PDF আপলোড করা যাবে না।"
                            else "Password-protected PDFs cannot be uploaded.",
                        )
                    }
                    pageCount = probe.pageCount
                    val coverFile = BoooqdNativeCore.extractFirstPageCoverJpeg(file, tmpCover, targetWidthPx = 420)
                    if (coverFile != null) {
                        coverBmp = BitmapFactory.decodeFile(coverFile.absolutePath)
                    }
                    runCatching { tmpCover.delete() }
                } else {
                    val (meta, extractedBmp) = EbookDocumentEngine.extractStagingMetadataAndCover(
                        file = file,
                        formatRaw = fmt,
                        coverTargetFile = tmpCover,
                    )
                    pageCount = meta.estimatedPages
                    autoTitle = meta.title?.takeIf { it.isNotBlank() }
                    autoAuthor = meta.author?.takeIf { it.isNotBlank() }
                    coverBmp = extractedBmp
                    runCatching { tmpCover.delete() }
                }

                val sha256 = BoooqdNativeCore.sha256Hex(file)
                val (headHex, _) = BoooqdNativeCore.readHeadHexAndBase64(file, 4096)

                StagedUploadFile(
                    file = file,
                    displayName = displayName,
                    format = fmt,
                    sizeBytes = file.length(),
                    pageCount = pageCount,
                    sha256 = sha256,
                    headHex = headHex,
                    ownedByStaging = ownedByStaging,
                    autoCoverBitmap = coverBmp,
                ) to (autoTitle to autoAuthor)
            }

            val prev = stagedFile
            if (prev != null && prev.ownedByStaging && prev.file.absolutePath != result.first.file.absolutePath) {
                runCatching { prev.file.delete() }
            }
            stagedFile = result.first
            val (metaTitle, metaAuthor) = result.second
            if (title.isBlank()) {
                val cleanedFilenameTitle = displayName
                    .substringBeforeLast('.')
                    .replace(Regex("[_]+"), " ")
                    .trim()
                title = (metaTitle ?: cleanedFilenameTitle).take(140)
            }
            if (author.isBlank() && !metaAuthor.isNullOrBlank()) {
                author = metaAuthor.take(80)
            }
            onCheckDuplicatePdf(result.first.sha256, title.ifBlank { null }, author.ifBlank { null })
        } catch (t: Throwable) {
            if (ownedByStaging) runCatching { file.delete() }
            localValidationError = t.message
                ?: if (isBn) "ফাইলটি প্রস্তুত করা যায়নি।" else "Failed to prepare selected file."
            pdfShake++
        } finally {
            isStagingFile = false
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isStagingFile = true
                localValidationError = null
                try {
                    val displayName = withContext(Dispatchers.IO) {
                        BoooqdNativeCore.resolveDisplayName(context, uri) ?: "book_${System.currentTimeMillis()}.pdf"
                    }
                    val stagingDir = File(context.cacheDir, "upload_staging")
                    val copied = BoooqdNativeCore.copyUriToTempFile(
                        context = context,
                        uri = uri,
                        destDir = stagingDir,
                        fileNameHint = displayName,
                    )
                    stageBookFile(copied, displayName, ownedByStaging = true)
                } catch (t: Throwable) {
                    isStagingFile = false
                    localValidationError = t.message
                        ?: if (isBn) "ফাইল পড়া যায়নি।" else "Could not read selected file."
                    pdfShake++
                }
            }
        }
    }

    val coverPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            customCoverUri = uri
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: return@runCatching
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@runCatching
                    val maxDim = 900
                    val scaled = if (bmp.width > maxDim || bmp.height > maxDim) {
                        val ratio = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height)
                        Bitmap.createScaledBitmap(
                            bmp,
                            (bmp.width * ratio).toInt().coerceAtLeast(1),
                            (bmp.height * ratio).toInt().coerceAtLeast(1),
                            true,
                        )
                    } else {
                        bmp
                    }
                    val outDir = File(context.cacheDir, "upload_staging").apply { mkdirs() }
                    val outFile = File(outDir, "custom_cover_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(outFile).use { fos ->
                        scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
                        fos.flush()
                    }
                    if (scaled !== bmp) scaled.recycle()
                    bmp.recycle()
                    withContext(Dispatchers.Main) {
                        customCoverFile?.let { runCatching { it.delete() } }
                        customCoverFile = outFile
                    }
                }
            }
        }
    }

    LaunchedEffect(discardDraftToken) {
        if (discardDraftToken > 0) {
            resetFormDraft()
        }
    }

    LaunchedEffect(uploadSuccessToken) {
        if (uploadSuccessToken > 0) {
            uploadSuccessCheck = true
            delay(1800L)
            uploadSuccessCheck = false
            resetFormDraft()
        }
    }

    LaunchedEffect(pendingEditionParentBook?.id) {
        val parent = pendingEditionParentBook ?: return@LaunchedEffect
        if (title.isBlank()) title = parent.title
        if (author.isBlank() && parent.author.isNotBlank()) {
            author = parent.author
            selectedAuthorAvatarUrl = parent.authorAvatarUrl
        }
        if (nicheText.isBlank() && parent.category.isNotBlank()) {
            nicheText = parent.category
        }
        if (parent.language.isNotBlank()) {
            language = parent.language
        }
        if (editionNumberText.isBlank()) {
            val nextEd = ((parent.editionNumber ?: 1) + 1).coerceAtLeast(2)
            editionNumberText = nextEd.toString()
        }
        moreOptionsExpanded = true
    }

    LaunchedEffect(session?.userId, pendingUploadSource?.token) {
        val pending = pendingUploadSource ?: return@LaunchedEffect
        if (session == null) return@LaunchedEffect
        when (pending) {
            is PendingUploadSource.SharedUri -> {
                onConsumePendingUploadSource(pending.token)
                val stagingDir = File(context.cacheDir, "upload_staging")
                val name = pending.displayName
                    ?: withContext(Dispatchers.IO) { BoooqdNativeCore.resolveDisplayName(context, pending.uri) }
                    ?: "shared_${System.currentTimeMillis()}.pdf"
                runCatching {
                    BoooqdNativeCore.copyUriToTempFile(context, pending.uri, stagingDir, name)
                }.onSuccess { copied ->
                    stageBookFile(copied, name, ownedByStaging = true)
                }.onFailure { err ->
                    localValidationError = err.message
                        ?: if (isBn) "শেয়ার করা ফাইল পড়া যায়নি।" else "Failed to read shared file."
                }
            }
            is PendingUploadSource.LocalFile -> {
                onConsumePendingUploadSource(pending.token)
                stageBookFile(pending.file, pending.displayName, ownedByStaging = false)
            }
        }
    }

    val hasAnyDraft = stagedFile != null ||
        title.isNotBlank() ||
        author.isNotBlank() ||
        nicheText.isNotBlank() ||
        description.isNotBlank() ||
        hashtags.isNotEmpty() ||
        customCoverUri != null
    LaunchedEffect(hasAnyDraft, isUploading) {
        onUnsavedDraftChanged(hasAnyDraft && !isUploading)
    }

    val choreographyPhase = if (isUploading) UploadChoreographyPhase.UPLOADING else UploadChoreographyPhase.IDLE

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

    val cleanNiche = nicheText.trim().replace(Regex("\\s+"), " ")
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

    val isFormHiddenForChoreography = uploadCloudAnimationEnabled && isUploading
    val showPinnedBar = isUploading
    val formTopPadding by animateDpAsState(
        targetValue = if (!uploadCloudAnimationEnabled && showPinnedBar) 92.dp else 8.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "upload_form_top_clearance",
    )
    val formAlpha by animateFloatAsState(
        targetValue = if (isFormHiddenForChoreography) 0f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "upload_form_vanish_alpha",
    )
    val formScale by animateFloatAsState(
        targetValue = if (isFormHiddenForChoreography) 0.94f else 1f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "upload_form_vanish_scale",
    )

    val combinedError = localValidationError ?: uploadError

    Box(modifier = modifier.fillMaxSize()) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (isBn) "বই আপলোড" else "Upload Book",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (quota != null && !quota.unlimited) {
                            val used = Formatters.digits(quota.uploads.used.toString(), useBnDigits)
                            val limit = Formatters.digits(quota.uploads.limit.toString(), useBnDigits)
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = if (isBn) "আজ $used/$limit" else "$used/$limit today",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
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

                item(key = "upload_pdf_picker") {
                    val accentColor = MaterialTheme.colorScheme.primary
                    val activeFile = stagedFile
                    BoooqdGlassSurface(
                        onClick = {
                            if (!isUploading && !isStagingFile) {
                                documentPickerLauncher.launch(BookFormatSupport.UPLOAD_ACCEPT_MIME_TYPES)
                            }
                        },
                        enabled = !isUploading && !isStagingFile,
                        shape = RoundedCornerShape(24.dp),
                        tone = if (activeFile != null) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
                        borderColor = if (attemptedSubmit && activeFile == null) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        } else if (activeFile != null) {
                            accentColor.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        },
                        borderWidth = if (activeFile != null || (attemptedSubmit && activeFile == null)) 1.1.dp else 0.75.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .boooqdErrorShake(pdfShake)
                            .testTag("upload_pick_pdf_card"),
                    ) {
                        if (isStagingFile) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                                Text(
                                    text = if (isBn) "ফাইল যাচাই ও কভার তৈরি হচ্ছে..."
                                    else "Validating document and preparing cover...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        } else if (activeFile != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 58.dp, height = 80.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        customCoverUri != null -> AsyncImage(
                                            model = customCoverUri,
                                            contentDescription = activeFile.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        activeFile.autoCoverBitmap != null -> Image(
                                            bitmap = activeFile.autoCoverBitmap.asImageBitmap(),
                                            contentDescription = activeFile.displayName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Outlined.PictureAsPdf,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = accentColor.copy(alpha = 0.14f),
                                        ) {
                                            Text(
                                                text = BookFormatSupport.formatDisplayBadge(activeFile.format),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = accentColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = null,
                                            tint = accentColor,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Text(
                                        text = activeFile.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val statsLine = buildList {
                                        add(Formatters.fileSize(activeFile.sizeBytes, useBnDigits))
                                        if (activeFile.pageCount > 0) {
                                            val pStr = Formatters.digits(activeFile.pageCount.toString(), useBnDigits)
                                            add(if (isBn) "$pStr পৃষ্ঠা" else "$pStr pages")
                                        }
                                        if (isCheckingDuplicatePdf) {
                                            add(if (isBn) "ডুপ্লিকেট পরীক্ষা চলছে..." else "Checking library...")
                                        }
                                    }.joinToString(" • ")
                                    Text(
                                        text = statsLine,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        documentPickerLauncher.launch(BookFormatSupport.UPLOAD_ACCEPT_MIME_TYPES)
                                    },
                                    enabled = !isUploading,
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("upload_replace_file_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.SwapHoriz,
                                        contentDescription = if (isBn) "ফাইল বদলান" else "Replace",
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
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
                                    text = if (isBn) "বই ফাইল বাছাই করুন *" else "Pick Book File *",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                                Text(
                                    text = if (isBn) "PDF, EPUB, MOBI, AZW3, FB2, CBZ, DJVU • সর্বোচ্চ ৫০০ MB"
                                    else "PDF, EPUB, MOBI, AZW3, FB2, CBZ, DJVU • Max 500 MB",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                coverPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            },
                            enabled = !isUploading,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upload_pick_cover_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = when {
                                    customCoverUri != null -> if (isBn) "কভার পরিবর্তন করুন" else "Change Cover Image"
                                    else -> if (isBn) "ঐচ্ছিক কভার ছবি বাছুন" else "Optional Custom Cover"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (customCoverUri != null) {
                            TextButton(
                                onClick = {
                                    customCoverUri = null
                                    customCoverFile?.let { runCatching { it.delete() } }
                                    customCoverFile = null
                                },
                                enabled = !isUploading,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(if (isBn) "সরান" else "Reset")
                            }
                        }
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
                }

                item(key = "upload_metadata") {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                localValidationError = null
                                onClearUploadError()
                            },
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
                                localValidationError = null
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
                                localValidationError = null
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
                                val norm = rawTag.trim().removePrefix("#").trim().replace(Regex("\\s+"), "_")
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

                item(key = "upload_more_options") {
                    LearnMoreAccordionCard(
                        title = if (isBn) "আরও অপশন • ভাষা ও প্রাইভেসি"
                        else "More Options • Language & Privacy",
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
                            enabled = !isUploading,
                        )
                    }
                }

                item(key = "upload_rights") {
                    BoooqdGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        borderColor = if (attemptedSubmit && !rightsConfirmed) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        },
                        borderWidth = if (attemptedSubmit && !rightsConfirmed) 1.dp else 0.75.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AnimatedCheckToggle(
                            checked = rightsConfirmed,
                            onCheckedChange = {
                                if (!isUploading) {
                                    rightsConfirmed = it
                                    localValidationError = null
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

                item(key = "upload_submit") {
                    val submitInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(visible = !combinedError.isNullOrBlank()) {
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tone = BoooqdGlassTone.SUBTLE,
                                borderColor = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                borderWidth = 0.9.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upload_error_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = combinedError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                attemptedSubmit = true
                                val currentStaged = stagedFile
                                when {
                                    currentStaged == null -> {
                                        localValidationError = if (isBn) {
                                            "প্রথমে একটি বইয়ের ফাইল বাছাই করুন।"
                                        } else {
                                            "Please select a book file to upload."
                                        }
                                        pdfShake++
                                        submitErrorShake++
                                    }
                                    title.trim().length < 2 -> {
                                        localValidationError = if (isBn) {
                                            "অনুগ্রহ করে বইয়ের নাম লিখুন।"
                                        } else {
                                            "Please enter a valid book title."
                                        }
                                        submitErrorShake++
                                    }
                                    cleanNiche.length < 2 -> {
                                        localValidationError = if (isBn) {
                                            "একটি ক্যাটাগরি বা নিশ নির্বাচন করুন।"
                                        } else {
                                            "Please pick or type a category or niche."
                                        }
                                        submitErrorShake++
                                    }
                                    !rightsConfirmed -> {
                                        localValidationError = if (isBn) {
                                            "আপলোড করার আগে কপিরাইট ও শেয়ারিং সম্মতি নিশ্চিত করুন।"
                                        } else {
                                            "Please confirm your rights/permission checkbox before uploading."
                                        }
                                        submitErrorShake++
                                    }
                                    else -> {
                                        localValidationError = null
                                        val matchedCatId = categories.firstOrNull {
                                            it.name.equals(cleanNiche, ignoreCase = true)
                                        }?.id
                                        val pubYear = publishedYearText.trim().toIntOrNull()
                                        val edNum = editionNumberText.trim().toIntOrNull()
                                        onUploadBook(
                                            currentStaged.file,
                                            customCoverFile,
                                            title.trim(),
                                            author.trim().ifBlank { "Unknown" },
                                            cleanNiche,
                                            matchedCatId,
                                            language,
                                            description.trim(),
                                            hashtags,
                                            pubYear,
                                            editionLabel.trim().ifBlank { null },
                                            isPrivate,
                                            currentStaged.sha256,
                                            currentStaged.headHex,
                                            currentStaged.ownedByStaging,
                                            currentStaged.pageCount,
                                            selectedAuthorAvatarUrl,
                                            publishedDateText.trim().ifBlank { null },
                                            edNum,
                                            pendingEditionParentBook?.id,
                                            pendingEditionParentBook?.workGroupId ?: pendingEditionParentBook?.id,
                                        ) {
                                            // Reset handled cleanly via uploadSuccessToken LaunchedEffect
                                        }
                                    }
                                }
                            },
                            enabled = !isUploading && !isStagingFile,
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

        if (uploadCloudAnimationEnabled && isUploading) {
            CloudHeartBookUploadStage(
                phase = choreographyPhase,
                progress = uploadProgress,
                bookTitle = activeUploadTitle ?: title,
                bookAuthor = activeUploadAuthor ?: author,
                coverBitmap = stagedFile?.autoCoverBitmap,
                coverUri = customCoverUri,
                lang = lang,
                onAscendFinished = {},
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 74.dp, bottom = boooqdBottomNavClearance(80.dp)),
            )
        }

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
                title = activeUploadTitle ?: title,
                bytesTotal = activeUploadBytes,
                lang = lang,
                useBnDigits = useBnDigits,
                onCancelUpload = onCancelUpload,
            )
        }
    }
}
