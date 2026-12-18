package com.example

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import com.example.openshelf.core.PdfUploadStaging
import com.example.openshelf.core.UriFileMeta
import com.example.openshelf.data.ExternalFileActionPref
import com.example.openshelf.data.LocalShelfStore
import com.example.openshelf.data.OpenShelfConfig
import com.example.openshelf.data.ShelfPrefs
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.resolveAppLang
import com.example.openshelf.ui.components.BoooqdBrandLogo
import com.example.openshelf.ui.components.BoooqdWarningIcon
import com.example.openshelf.ui.components.BoooqdWarningKind
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.OpenShelfTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Lightweight translucent floating chooser shown directly over Telegram or any sender app
 * when a PDF is shared/opened with boooqd. The full boooqd app only launches after the user
 * picks either "View in boooqd" or "Upload to Library".
 */
class PdfShareChooserActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val uri = extractIncomingUri(intent)
        if (uri == null) {
            finish()
            return
        }

        val initialMeta = PdfUploadStaging.queryUriMetadata(this, uri)
        val isShareIntent = intent?.action == Intent.ACTION_SEND
        val store = LocalShelfStore(applicationContext)

        setContent {
            var prefs by remember { mutableStateOf(ShelfPrefs()) }
            var isValidPdf by remember { mutableStateOf<Boolean?>(null) }
            var sheetVisible by remember { mutableStateOf(false) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                val loaded = runCatching { store.prefsFlow.first() }.getOrNull()
                if (loaded != null) {
                    val resolvedLang = resolveAppLang(loaded.langSetting, Locale.getDefault().language)
                    prefs = loaded.copy(lang = resolvedLang)
                    val savedPref = if (isShareIntent) loaded.shareToFilePref else loaded.openWithFilePref
                    val exceedsUploadLimit = initialMeta.sizeBytes > OpenShelfConfig.MAX_UPLOAD_PDF_BYTES
                    when {
                        savedPref == ExternalFileActionPref.VIEW -> {
                            launchMainWithAction(uri, initialMeta.displayName, PdfLaunchAction.VIEW)
                            return@LaunchedEffect
                        }
                        savedPref == ExternalFileActionPref.UPLOAD && !exceedsUploadLimit -> {
                            launchMainWithAction(uri, initialMeta.displayName, PdfLaunchAction.UPLOAD)
                            return@LaunchedEffect
                        }
                    }
                }
                sheetVisible = true
                isValidPdf = withContext(Dispatchers.IO) {
                    sniffPdfMagicHeader(uri)
                }
            }

            OpenShelfTheme(
                themeSetting = prefs.themeSetting,
                palette = prefs.palette,
                colorTone = prefs.colorTone,
                lang = prefs.lang,
            ) {
                BackHandler { finish() }
                ShareChooserOverlay(
                    visible = sheetVisible,
                    meta = initialMeta,
                    isValidPdf = isValidPdf,
                    lang = prefs.lang,
                    useBnDigits = prefs.lang == AppLang.BN && prefs.bengaliDigits,
                    onChooseView = { rememberChoice ->
                        scope.launch {
                            if (rememberChoice) {
                                runCatching {
                                    if (isShareIntent) {
                                        store.setShareToFilePref(ExternalFileActionPref.VIEW)
                                    } else {
                                        store.setOpenWithFilePref(ExternalFileActionPref.VIEW)
                                    }
                                }
                            }
                            launchMainWithAction(uri, initialMeta.displayName, PdfLaunchAction.VIEW)
                        }
                    },
                    onChooseUpload = { rememberChoice ->
                        scope.launch {
                            if (rememberChoice) {
                                runCatching {
                                    if (isShareIntent) {
                                        store.setShareToFilePref(ExternalFileActionPref.UPLOAD)
                                    } else {
                                        store.setOpenWithFilePref(ExternalFileActionPref.UPLOAD)
                                    }
                                }
                            }
                            launchMainWithAction(uri, initialMeta.displayName, PdfLaunchAction.UPLOAD)
                        }
                    },
                    onDismiss = { finish() },
                )
            }
        }
    }

    private fun extractIncomingUri(intent: Intent?): Uri? {
        if (intent == null) return null
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
            else -> intent.data
        } ?: return null
        val scheme = uri.scheme?.lowercase(Locale.US).orEmpty()
        return if (scheme == "content" || scheme == "file") uri else null
    }

    private fun sniffPdfMagicHeader(uri: Uri): Boolean {
        val meta = PdfUploadStaging.queryUriMetadata(this, uri)
        val extHint = com.example.openshelf.core.BookFormatSupport.extractExtensionFromPathOrUrl(meta.displayName)
        return runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                val head = ByteArray(4096)
                var filled = 0
                while (filled < head.size) {
                    val n = input.read(head, filled, head.size - filled)
                    if (n < 0) break
                    filled += n
                }
                if (filled < 4) return@use false
                val sniffed = com.example.openshelf.core.BookFormatSupport.sniffFormatFromHead(
                    head = head,
                    length = filled,
                    fileNameHint = meta.displayName,
                )
                sniffed != null || extHint in com.example.openshelf.core.BookFormatSupport.SUPPORTED_UPLOAD_EXTENSIONS
            } ?: true
        }.getOrDefault(true)
    }

    private fun launchMainWithAction(uri: Uri, displayName: String, action: PdfLaunchAction) {
        val launch = Intent(this, MainActivity::class.java).apply {
            this.action = MainActivity.ACTION_OPEN_SHARED_PDF
            data = uri
            clipData = ClipData.newRawUri("pdf", uri)
            putExtra(MainActivity.EXTRA_PDF_ACTION, action.name)
            putExtra(MainActivity.EXTRA_PDF_DISPLAY_NAME, displayName)
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP,
            )
        }
        startActivity(launch)
        finish()
    }
}

@Composable
private fun ShareChooserOverlay(
    visible: Boolean,
    meta: UriFileMeta,
    isValidPdf: Boolean?,
    lang: AppLang,
    useBnDigits: Boolean,
    onChooseView: (rememberChoice: Boolean) -> Unit,
    onChooseUpload: (rememberChoice: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val exceedsUploadLimit = meta.sizeBytes > OpenShelfConfig.MAX_UPLOAD_PDF_BYTES
    val invalidHeader = isValidPdf == false
    var rememberChoice by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)) + slideInVertically(tween(220)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(160)) { it / 2 },
        ) {
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 20.dp,
                border = BorderStroke(0.85.dp, glass.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Drag pill
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)),
                    )

                    // Brand + File identity strip
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureAsPdf,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                BoooqdBrandLogo(modifier = Modifier.size(16.dp))
                                Text(
                                    text = "boooqd",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (meta.sizeBytes > 0L) {
                                    Text(
                                        text = "• ${Formatters.fileSize(meta.sizeBytes, useBnDigits)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = meta.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (invalidHeader || exceedsUploadLimit) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val shareWarningKind = if (invalidHeader) {
                                    BoooqdWarningKind.INVALID_PDF_FORMAT
                                } else {
                                    BoooqdWarningKind.FILE_TOO_LARGE
                                }
                                BoooqdWarningIcon(
                                    kind = shareWarningKind,
                                    size = 18.dp,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = when {
                                        invalidHeader && isBn -> "এটি বৈধ PDF ফাইল নয়। অনুগ্রহ করে একটি PDF শেয়ার করুন।"
                                        invalidHeader -> "This file does not look like a valid PDF document."
                                        isBn -> "ফাইলটি ২৫০ এমবি সীমার বেশি — পড়তে পারবেন, তবে আপলোড করা যাবে না।"
                                        else -> "File exceeds 250 MB — you can still read it locally, but upload is limited to 250 MB."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }

                    // Option 1: View in boooqd
                    ShareChooserActionRow(
                        icon = Icons.Outlined.AutoStories,
                        title = if (isBn) "অ্যাপে পড়ুন" else "View in boooqd",
                        subtitle = if (isBn) "সরাসরি PDF রিডারে খুলুন ও নোট নিন" else "Open immediately in the native PDF reader",
                        accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                        accentContent = MaterialTheme.colorScheme.onSecondaryContainer,
                        enabled = !invalidHeader,
                        onClick = { onChooseView(rememberChoice) },
                        testTag = "share_chooser_view_button",
                    )

                    // Option 2: Upload to boooqd
                    ShareChooserActionRow(
                        icon = Icons.Outlined.CloudUpload,
                        title = if (isBn) "লাইব্রেরিতে আপলোড করুন" else "Upload to boooqd",
                        subtitle = if (isBn) "অটো-ফিল ফর্ম ও ব্যাকগ্রাউন্ড আপলোডসহ শেয়ার করুন" else "Auto-fill title & author and publish to your niche",
                        accentContainer = MaterialTheme.colorScheme.primaryContainer,
                        accentContent = MaterialTheme.colorScheme.primary,
                        enabled = !invalidHeader && !exceedsUploadLimit,
                        highlighted = true,
                        onClick = { onChooseUpload(rememberChoice) },
                        testTag = "share_chooser_upload_button",
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .minimumInteractiveComponentSize()
                            .clickable { rememberChoice = !rememberChoice }
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                            .testTag("share_chooser_remember_row"),
                    ) {
                        Checkbox(
                            checked = rememberChoice,
                            onCheckedChange = null,
                        )
                        Text(
                            text = if (isBn) {
                                "সবসময় এই পছন্দ মনে রাখুন (পরের বার আর জিজ্ঞাসা করবে না)"
                            } else {
                                "Remember my choice (don't ask every time)"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .height(48.dp)
                            .testTag("share_chooser_cancel_button"),
                    ) {
                        Text(
                            text = if (isBn) "বাতিল" else "Cancel",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShareChooserActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentContainer: Color,
    accentContent: Color,
    enabled: Boolean,
    highlighted: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val glass = LocalBoooqdGlass.current
    BoooqdGlassSurface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        tone = if (highlighted) BoooqdGlassTone.CARD else BoooqdGlassTone.SUBTLE,
        borderColor = if (highlighted && enabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else glass.border,
        borderWidth = if (highlighted && enabled) 1.dp else 0.75.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (enabled) accentContainer else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) accentContent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.5f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.7f else 0.3f),
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
