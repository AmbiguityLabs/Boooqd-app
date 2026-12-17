package com.example.openshelf.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import java.io.File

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
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val isBn = lang == AppLang.BN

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
                    Text(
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

                item(key = "upload_pdf_picker") {
                    val accentColor = MaterialTheme.colorScheme.primary
                    BoooqdGlassSurface(
                        onClick = {},
                        enabled = !isUploading,
                        shape = RoundedCornerShape(24.dp),
                        tone = BoooqdGlassTone.SUBTLE,
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        borderWidth = 0.75.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .boooqdErrorShake(pdfShake)
                            .testTag("upload_pick_pdf_card"),
                    ) {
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
                                text = if (isBn) "বই ফাইল আপলোড *" else "Upload Book File *",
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
                        borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        borderWidth = 0.75.dp,
                        modifier = Modifier.fillMaxWidth(),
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

                item(key = "upload_submit") {
                    val submitInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        AnimatedVisibility(visible = !uploadError.isNullOrBlank()) {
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
                                        text = uploadError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { submitErrorShake++ },
                            enabled = !isUploading,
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
                coverBitmap = null,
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
