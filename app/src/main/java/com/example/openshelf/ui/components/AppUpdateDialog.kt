package com.example.openshelf.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.data.AppUpdateInfo
import com.example.openshelf.data.BoooqdApkInstaller
import com.example.openshelf.data.InstallProgressState
import com.example.openshelf.data.InstallStage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import kotlin.math.roundToInt

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

private enum class UpdateDialogStage {
    READY_TO_DOWNLOAD,
    DOWNLOADING,
    NEEDS_PERMISSION,
    READY_TO_INSTALL,
    INSTALLING,
    INSTALLED,
    ERROR,
}

@Composable
fun AppUpdateAvailableDialog(
    updateInfo: AppUpdateInfo,
    lang: AppLang,
    useBnDigits: Boolean,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    downloadedApkPath: String?,
    downloadError: String?,
    needsInstallPermission: Boolean,
    hasInstallPermission: Boolean = true,
    installState: InstallProgressState = InstallProgressState(),
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onFallbackSystemInstall: () -> Unit = {},
    onConsumePendingInstallIntent: () -> Unit = {},
    onOpenPermissionSettings: () -> Unit,
    onRefreshPermission: () -> Unit,
    onDismissLater: () -> Unit,
    onDismissClose: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN

    DisposableEffect(Unit) {
        BoooqdApkInstaller.setForegroundUiActive(true)
        onDispose { BoooqdApkInstaller.setForegroundUiActive(false) }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshPermission()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(installState.pendingConfirmIntent) {
        if (installState.pendingConfirmIntent == null) return@LaunchedEffect
        val confirmIntent = BoooqdApkInstaller.consumePendingConfirmIntent() ?: return@LaunchedEffect
        onConsumePendingInstallIntent()
        val hostActivity = context.findHostActivity()
        val launchIntent = Intent(confirmIntent).apply {
            if (hostActivity == null) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        runCatching {
            (hostActivity ?: context).startActivity(launchIntent)
        }.onFailure { err ->
            BoooqdApkInstaller.markConfirmationLaunchFailed(err.message)
        }
    }

    val isInstallerActive = installState.stage == InstallStage.STAGING_APK ||
        installState.stage == InstallStage.AWAITING_CONFIRMATION ||
        installState.stage == InstallStage.INSTALLING
    val combinedError = when {
        !downloadError.isNullOrBlank() -> downloadError
        installState.stage == InstallStage.FAILED && !installState.message.isNullOrBlank() -> installState.message
        else -> null
    }

    val stage = when {
        isDownloading -> UpdateDialogStage.DOWNLOADING
        installState.stage == InstallStage.SUCCEEDED -> UpdateDialogStage.INSTALLED
        isInstallerActive -> UpdateDialogStage.INSTALLING
        combinedError != null -> UpdateDialogStage.ERROR
        needsInstallPermission -> UpdateDialogStage.NEEDS_PERMISSION
        !downloadedApkPath.isNullOrBlank() -> UpdateDialogStage.READY_TO_INSTALL
        else -> UpdateDialogStage.READY_TO_DOWNLOAD
    }

    val canDownloadInApp = updateInfo.hasDirectApkAsset ||
        AppUpdateChecker.isLikelyDirectApkUrl(updateInfo.apkDownloadUrl)

    AlertDialog(
        onDismissRequest = onDismissClose,
        containerColor = glass.sheetBg,
        icon = {
            Surface(
                shape = CircleShape,
                color = when (stage) {
                    UpdateDialogStage.ERROR -> MaterialTheme.colorScheme.errorContainer
                    UpdateDialogStage.READY_TO_INSTALL,
                    UpdateDialogStage.INSTALLED,
                    -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (stage) {
                        UpdateDialogStage.DOWNLOADING,
                        UpdateDialogStage.INSTALLING,
                        -> M3ExpressiveLoadingIndicator(
                            size = 28.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        UpdateDialogStage.READY_TO_INSTALL -> Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(26.dp),
                        )
                        UpdateDialogStage.INSTALLED -> Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(26.dp),
                        )
                        UpdateDialogStage.NEEDS_PERMISSION -> Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                        UpdateDialogStage.ERROR -> Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(26.dp),
                        )
                        UpdateDialogStage.READY_TO_DOWNLOAD -> Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            }
        },
        title = {
            Text(
                text = when (stage) {
                    UpdateDialogStage.DOWNLOADING -> if (isBn) "আপডেট ডাউনলোড হচ্ছে" else "Downloading Update"
                    UpdateDialogStage.INSTALLING -> if (isBn) "অ্যাপ ইনস্টল হচ্ছে" else "Installing Update"
                    UpdateDialogStage.INSTALLED -> if (isBn) "ইনস্টল সম্পন্ন হয়েছে" else "Update Installed"
                    UpdateDialogStage.READY_TO_INSTALL -> if (isBn) "ইনস্টল করার জন্য প্রস্তুত" else "Ready to Install"
                    UpdateDialogStage.NEEDS_PERMISSION -> if (isBn) "ইনস্টল অনুমতি প্রয়োজন" else "Allow App Installs"
                    UpdateDialogStage.ERROR -> if (isBn) "আপডেটে সমস্যা হয়েছে" else "Update Couldn't Finish"
                    UpdateDialogStage.READY_TO_DOWNLOAD -> if (isBn) "নতুন আপডেট পাওয়া গেছে" else "New Update Available"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                // Version comparison card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glass.orbBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Column {
                            Text(
                                text = if (isBn) "বর্তমান" else "Installed",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "v${Formatters.digits(BuildConfig.VERSION_NAME, useBnDigits)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = "→",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isBn) "নতুন" else "Latest",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "v${Formatters.digits(updateInfo.latestVersionName, useBnDigits)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = stage,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "update_stage_panel",
                ) { currentStage ->
                    when (currentStage) {
                        UpdateDialogStage.DOWNLOADING -> {
                            val pct = (downloadProgress * 100f).roundToInt().coerceIn(0, 100)
                            val sizeLabel = if (totalBytes > 0L) {
                                "${Formatters.fileSize(downloadedBytes, useBnDigits)} / ${Formatters.fileSize(totalBytes, useBnDigits)}"
                            } else {
                                Formatters.fileSize(downloadedBytes, useBnDigits)
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = sizeLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Text(
                                            text = "${Formatters.digits(pct.toString(), useBnDigits)}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    M3ExpressiveLinearProgress(
                                        progress = { downloadProgress.coerceIn(0.03f, 1f) },
                                        wavy = true,
                                    )
                                    Text(
                                        text = if (isBn) {
                                            "অ্যাপের ভেতরেই প্যাকেজটি ডাউনলোড হচ্ছে। শেষ হলে আমাদের নিজস্ব ইনস্টলার দিয়ে ইনস্টল হবে।"
                                        } else {
                                            "Downloading inside boooqd. Built-in app installer will apply it once verified."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        UpdateDialogStage.INSTALLING -> {
                            val pct = (installState.progress * 100f).roundToInt().coerceIn(0, 100)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(14.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = when (installState.stage) {
                                                InstallStage.STAGING_APK ->
                                                    if (isBn) "প্যাকেজ যাচাই ও প্রস্তুত হচ্ছে" else "Verifying & staging package"
                                                InstallStage.AWAITING_CONFIRMATION ->
                                                    if (isBn) "ইনস্টল নিশ্চিত করুন" else "Awaiting confirmation"
                                                else ->
                                                    if (isBn) "ইন-অ্যাপ ইনস্টলার চালু আছে" else "boooqd In-App Installer"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "${Formatters.digits(pct.toString(), useBnDigits)}%",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    M3ExpressiveLinearProgress(
                                        progress = { installState.progress.coerceIn(0.06f, 1f) },
                                        wavy = true,
                                    )
                                    Text(
                                        text = installState.message ?: if (isBn) {
                                            "আপনার বই ও সেটিংস অক্ষত রেখে অ্যাপটি আপডেট হচ্ছে..."
                                        } else {
                                            "Updating boooqd in-place — your shelf and bookmarks remain intact."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        UpdateDialogStage.INSTALLED -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f))
                                    .padding(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isBn) {
                                        "আপডেটটি সফলভাবে ইনস্টল হয়েছে!"
                                    } else {
                                        "Update installed successfully via boooqd installer!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        UpdateDialogStage.READY_TO_INSTALL -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f))
                                    .padding(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isBn) {
                                        "প্যাকেজ যাচাই সম্পন্ন। অ্যাপের নিজস্ব ইনস্টলার দিয়ে এখনই ইনস্টল করুন।"
                                    } else {
                                        "Package verified. Ready to install with boooqd's built-in installer."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        UpdateDialogStage.NEEDS_PERMISSION -> {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f))
                                    .padding(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isBn) {
                                        "ডাউনলোড শেষ! সেটিংস থেকে ‘এই উৎস থেকে ইনস্টল করুন’ চালু করে ফিরে এলেই অ্যাপের নিজস্ব ইনস্টলার দিয়ে ইনস্টল শুরু হবে।"
                                    } else {
                                        "Package ready! Allow “Install unknown apps” once and return here — boooqd will install it automatically using its own installer."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }

                        UpdateDialogStage.ERROR -> {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
                                    .padding(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = combinedError.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }

                        UpdateDialogStage.READY_TO_DOWNLOAD -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (updateInfo.certMatches) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        val sizeHint = if (updateInfo.apkSizeBytes > 0L) {
                                            " (${Formatters.fileSize(updateInfo.apkSizeBytes, useBnDigits)})"
                                        } else {
                                            ""
                                        }
                                        Text(
                                            text = if (isBn) {
                                                "অ্যাপের নিজস্ব ইনস্টলার দিয়ে আপডেট$sizeHint হবে — আপনার সব বই ও বুকমার্ক সুরক্ষিত থাকবে।"
                                            } else {
                                                "Installs directly via boooqd's own updater$sizeHint — bookmarks and saved books stay safe."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f))
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "এই নতুন ভার্সনটি ইনস্টল করার আগে আপনার ফোনের পুরোনো boooqd অ্যাপটি একবার আনইনস্টল করে নিন।"
                                            } else {
                                                "This version needs a fresh install. Please uninstall your current boooqd app before installing the new one."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }

                                if (!hasInstallPermission && canDownloadInApp) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(glass.cardSubtleBg)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AdminPanelSettings,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (isBn) {
                                                "ইনস্টল অনুমতি এখনো চালু নয় — এখনই অনুমতি দিলে সরাসরি ইনস্টল হবে।"
                                            } else {
                                                "Install permission isn't enabled yet — allow once for direct in-app installs."
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = onOpenPermissionSettings,
                                            modifier = Modifier.testTag("update_dialog_pre_permission_button"),
                                        ) {
                                            Text(if (isBn) "অনুমতি" else "Allow")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (updateInfo.releaseNotes.isNotBlank() &&
                    stage != UpdateDialogStage.DOWNLOADING &&
                    stage != UpdateDialogStage.INSTALLING
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isBn) "নতুন যা আছে" else "Release notes",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = updateInfo.releaseNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (updateInfo.releasePageUrl.isNotBlank() && stage == UpdateDialogStage.READY_TO_DOWNLOAD) {
                    TextButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.releasePageUrl)))
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.testTag("update_dialog_release_notes_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "বিস্তারিত পরিবর্তন দেখুন" else "See what's new")
                    }
                }
            }
        },
        confirmButton = {
            when (stage) {
                UpdateDialogStage.DOWNLOADING -> {
                    OutlinedButton(
                        onClick = onCancelDownload,
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_cancel_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "বাতিল" else "Cancel")
                    }
                }

                UpdateDialogStage.INSTALLING -> {
                    val confirmIntent = installState.pendingConfirmIntent
                    if (confirmIntent != null) {
                        Button(
                            onClick = {
                                val consumed = BoooqdApkInstaller.consumePendingConfirmIntent() ?: confirmIntent
                                onConsumePendingInstallIntent()
                                val hostActivity = context.findHostActivity()
                                val launchIntent = Intent(consumed).apply {
                                    if (hostActivity == null) {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                }
                                runCatching {
                                    (hostActivity ?: context).startActivity(launchIntent)
                                }.onFailure { err ->
                                    BoooqdApkInstaller.markConfirmationLaunchFailed(err.message)
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_confirm_install_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.InstallMobile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isBn) "ইনস্টল নিশ্চিত করুন" else "Confirm Install")
                        }
                    } else {
                        TextButton(
                            onClick = onDismissClose,
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(if (isBn) "লুকান" else "Hide")
                        }
                    }
                }

                UpdateDialogStage.INSTALLED -> {
                    Button(
                        onClick = onDismissClose,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_done_button"),
                    ) {
                        Text(if (isBn) "ঠিক আছে" else "Done")
                    }
                }

                UpdateDialogStage.NEEDS_PERMISSION -> {
                    Button(
                        onClick = onOpenPermissionSettings,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_permission_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "অনুমতি দিন ও ইনস্টল করুন" else "Allow & Install")
                    }
                }

                UpdateDialogStage.READY_TO_INSTALL -> {
                    Button(
                        onClick = onInstallNow,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_install_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.InstallMobile,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "এখনই ইনস্টল করুন" else "Install Now")
                    }
                }

                UpdateDialogStage.ERROR -> {
                    val hasApk = !downloadedApkPath.isNullOrBlank()
                    Button(
                        onClick = if (hasApk && downloadError.isNullOrBlank()) onInstallNow else onStartDownload,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_retry_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "আবার চেষ্টা করুন" else "Retry")
                    }
                }

                UpdateDialogStage.READY_TO_DOWNLOAD -> {
                    Button(
                        onClick = {
                            if (canDownloadInApp) {
                                onStartDownload()
                            } else {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.apkDownloadUrl)))
                                }
                                onDismissClose()
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_download_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (isBn) "আপডেট ও ইনস্টল" else "Download & Install")
                    }
                }
            }
        },
        dismissButton = {
            when (stage) {
                UpdateDialogStage.DOWNLOADING -> {
                    TextButton(
                        onClick = onDismissClose,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_hide_button"),
                    ) {
                        Text(if (isBn) "লুকান" else "Hide")
                    }
                }

                UpdateDialogStage.INSTALLING -> {
                    if (installState.stage == InstallStage.AWAITING_CONFIRMATION && !downloadedApkPath.isNullOrBlank()) {
                        TextButton(
                            onClick = onFallbackSystemInstall,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_system_fallback_button"),
                        ) {
                            Text(if (isBn) "সিস্টেম ইনস্টলার" else "System Installer")
                        }
                    }
                }

                UpdateDialogStage.INSTALLED -> Unit

                UpdateDialogStage.ERROR -> {
                    if (installState.canFallbackToSystem && !downloadedApkPath.isNullOrBlank()) {
                        TextButton(
                            onClick = onFallbackSystemInstall,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_system_fallback_button"),
                        ) {
                            Text(if (isBn) "সিস্টেম ইনস্টলার" else "System Installer")
                        }
                    } else if (updateInfo.apkDownloadUrl.isNotBlank()) {
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.apkDownloadUrl)))
                                }
                                onDismissClose()
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_browser_fallback_button"),
                        ) {
                            Text(if (isBn) "ব্রাউজারে খুলুন" else "Open Browser")
                        }
                    } else {
                        TextButton(
                            onClick = onDismissLater,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_later_button"),
                        ) {
                            Text(if (isBn) "পরে" else "Later")
                        }
                    }
                }

                else -> {
                    TextButton(
                        onClick = onDismissLater,
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_later_button"),
                    ) {
                        Text(if (isBn) "পরে" else "Later")
                    }
                }
            }
        },
    )
}
