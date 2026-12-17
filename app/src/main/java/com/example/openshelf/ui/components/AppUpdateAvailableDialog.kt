package com.example.openshelf.ui.components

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.openshelf.data.AppUpdateChecker
import com.example.openshelf.data.BoooqdApkInstaller
import com.example.openshelf.data.InstallProgressState
import com.example.openshelf.data.InstallStage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdPill
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.viewmodel.AppUpdateInfo

@Composable
fun AppUpdateAvailableDialog(
    updateInfo: AppUpdateInfo,
    isDownloading: Boolean,
    downloadProgress: Float,
    downloadedBytes: Long,
    totalBytes: Long,
    downloadError: String?,
    hasInstallPermission: Boolean,
    downloadedApkPath: String?,
    installState: InstallProgressState,
    lang: AppLang,
    useBnDigits: Boolean,
    onStartDownload: () -> Unit,
    onRetryInstall: () -> Unit,
    onFallbackSystemInstaller: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val glass = LocalBoooqdGlass.current
    val isBn = lang == AppLang.BN

    DisposableEffect(Unit) {
        BoooqdApkInstaller.setForegroundUiActive(true)
        onDispose {
            BoooqdApkInstaller.setForegroundUiActive(false)
        }
    }

    LaunchedEffect(installState.stage, installState.pendingConfirmIntent) {
        if (installState.stage == InstallStage.AWAITING_CONFIRMATION && installState.pendingConfirmIntent != null) {
            val intent = BoooqdApkInstaller.consumePendingConfirmIntent() ?: return@LaunchedEffect
            runCatching {
                context.startActivity(intent)
            }.onFailure { err ->
                BoooqdApkInstaller.markConfirmationLaunchFailed(err.message)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        BoooqdGlassSurface(
            shape = RoundedCornerShape(26.dp),
            tone = BoooqdGlassTone.SHEET,
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .testTag("app_update_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "নতুন আপডেট পাওয়া গেছে" else "App Update Available",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} → v${updateInfo.latestVersionName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (isBn) "বন্ধ করুন" else "Close",
                        )
                    }
                }

                HorizontalDivider(color = glass.borderSubtle)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val sizeBytes = updateInfo.assetSizeBytes.takeIf { it > 0L } ?: totalBytes
                        if (sizeBytes > 0L) {
                            BoooqdPill(label = Formatters.fileSize(sizeBytes, useBnDigits))
                        }
                        if (!updateInfo.publishedAt.isNullOrBlank()) {
                            BoooqdPill(label = updateInfo.publishedAt.take(10))
                        }
                    }

                    val notes = updateInfo.releaseNotes?.trim().orEmpty()
                    if (notes.isNotBlank()) {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }

                    if (!hasInstallPermission) {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = if (isBn) {
                                        "অ্যাপের ভেতরেই ইনস্টল করতে অজানা উৎস থেকে অ্যাপ ইনস্টলের অনুমতি দিন।"
                                    } else {
                                        "Allow installing updates from boooqd in system settings to update smoothly in-app."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    if (isDownloading) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val pct = (downloadProgress * 100f).toInt().coerceIn(0, 100)
                            Text(
                                text = if (isBn) {
                                    "ডাউনলোড হচ্ছে... ${Formatters.number(pct, useBnDigits)}%"
                                } else {
                                    "Downloading APK... $pct%"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            M3ExpressiveLinearProgress(
                                progress = { downloadProgress },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (totalBytes > 0L) {
                                Text(
                                    text = "${Formatters.fileSize(downloadedBytes, useBnDigits)} / ${Formatters.fileSize(totalBytes, useBnDigits)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else if (installState.stage != InstallStage.IDLE) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                when (installState.stage) {
                                    InstallStage.SUCCEEDED -> Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    InstallStage.FAILED -> Icon(
                                        Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    else -> Unit
                                }
                                Text(
                                    text = installState.message ?: when (installState.stage) {
                                        InstallStage.STAGING_APK -> if (isBn) "প্যাকেজ প্রস্তুত হচ্ছে..." else "Preparing package..."
                                        InstallStage.AWAITING_CONFIRMATION -> if (isBn) "আপডেট নিশ্চিত করুন" else "Confirm installation"
                                        InstallStage.INSTALLING -> if (isBn) "ইনস্টল হচ্ছে..." else "Installing..."
                                        InstallStage.SUCCEEDED -> if (isBn) "আপডেট সম্পন্ন হয়েছে!" else "Update installed!"
                                        InstallStage.FAILED -> if (isBn) "ইনস্টল ব্যর্থ হয়েছে" else "Install failed"
                                        InstallStage.IDLE -> ""
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (installState.stage == InstallStage.FAILED) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                            if (installState.stage == InstallStage.STAGING_APK || installState.stage == InstallStage.INSTALLING) {
                                M3ExpressiveLinearProgress(
                                    progress = { installState.progress },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }

                    if (!downloadError.isNullOrBlank()) {
                        Text(
                            text = downloadError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                HorizontalDivider(color = glass.borderSubtle)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("update_dialog_later_button"),
                    ) {
                        Text(if (isBn) "পরে" else "Later")
                    }

                    Spacer(Modifier.weight(1f))

                    if (installState.stage == InstallStage.FAILED && downloadedApkPath != null) {
                        if (installState.canFallbackToSystem) {
                            OutlinedButton(
                                onClick = onFallbackSystemInstaller,
                                shape = CircleShape,
                                modifier = Modifier.height(48.dp),
                            ) {
                                Text(if (isBn) "সিস্টেম ইনস্টলার" else "System Installer")
                            }
                        }
                        Button(
                            onClick = onRetryInstall,
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_retry_install_button"),
                        ) {
                            Text(if (isBn) "আবার চেষ্টা করুন" else "Retry Install")
                        }
                    } else if (!hasInstallPermission && downloadedApkPath != null) {
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(AppUpdateChecker.buildInstallPermissionIntent(context))
                                }
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("update_dialog_grant_permission_button"),
                        ) {
                            Text(if (isBn) "অনুমতি দিন" else "Allow Installs")
                        }
                    } else if (downloadedApkPath != null && installState.stage == InstallStage.IDLE) {
                        Button(
                            onClick = onRetryInstall,
                            shape = CircleShape,
                            modifier = Modifier.height(48.dp),
                        ) {
                            Text(if (isBn) "এখনই ইনস্টল করুন" else "Install Now")
                        }
                    } else {
                        Button(
                            onClick = {
                                if (!hasInstallPermission && downloadedApkPath != null) {
                                    runCatching {
                                        context.startActivity(AppUpdateChecker.buildInstallPermissionIntent(context))
                                    }
                                } else {
                                    onStartDownload()
                                }
                            },
                            enabled = !isDownloading &&
                                installState.stage != InstallStage.STAGING_APK &&
                                installState.stage != InstallStage.INSTALLING,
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
                            Text(
                                text = when {
                                    isDownloading -> if (isBn) "ডাউনলোড হচ্ছে..." else "Downloading..."
                                    !hasInstallPermission -> if (isBn) "ডাউনলোড ও অনুমতি" else "Download Update"
                                    else -> if (isBn) "ডাউনলোড ও ইনস্টল" else "Download & Install"
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
