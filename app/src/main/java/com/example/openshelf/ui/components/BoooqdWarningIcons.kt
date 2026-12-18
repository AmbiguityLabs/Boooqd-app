package com.example.openshelf.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DiscFull
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.LibraryBooks
import androidx.compose.material.icons.outlined.LockClock
import androidx.compose.material.icons.outlined.Rule
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhonelinkErase
import androidx.compose.material.icons.rounded.SecurityUpdateWarning
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Semantic warning and error categories so every warning state displays its own
 * unmistakable icon and tonal emphasis rather than reusing a generic exclamation mark.
 */
enum class BoooqdWarningKind {
    OFFLINE,
    UPDATE_DOWNLOAD_ERROR,
    UPDATE_INSTALL_ERROR,
    UPDATE_SIGNATURE_MISMATCH,
    PERMISSION_REQUIRED,
    CRASH_DETECTED,
    UPLOAD_MISSING_FILE,
    UPLOAD_MISSING_RIGHTS,
    UPLOAD_VALIDATION,
    UPLOAD_FAILED,
    DUPLICATE_BOOK,
    INVALID_PDF_FORMAT,
    FILE_TOO_LARGE,
    STORAGE_FULL,
    AUTH_EXPIRED,
    QUOTA_LIMIT,
    INFO,
}

fun BoooqdWarningKind.icon(): ImageVector = when (this) {
    BoooqdWarningKind.OFFLINE -> Icons.Rounded.WifiOff
    BoooqdWarningKind.UPDATE_DOWNLOAD_ERROR -> Icons.Rounded.SyncProblem
    BoooqdWarningKind.UPDATE_INSTALL_ERROR -> Icons.Rounded.PhonelinkErase
    BoooqdWarningKind.UPDATE_SIGNATURE_MISMATCH -> Icons.Rounded.SecurityUpdateWarning
    BoooqdWarningKind.PERMISSION_REQUIRED -> Icons.Rounded.AdminPanelSettings
    BoooqdWarningKind.CRASH_DETECTED -> Icons.Rounded.BugReport
    BoooqdWarningKind.UPLOAD_MISSING_FILE -> Icons.Outlined.UploadFile
    BoooqdWarningKind.UPLOAD_MISSING_RIGHTS -> Icons.Outlined.Gavel
    BoooqdWarningKind.UPLOAD_VALIDATION -> Icons.Outlined.Rule
    BoooqdWarningKind.UPLOAD_FAILED -> Icons.Outlined.CloudOff
    BoooqdWarningKind.DUPLICATE_BOOK -> Icons.Outlined.LibraryBooks
    BoooqdWarningKind.INVALID_PDF_FORMAT -> Icons.Outlined.BrokenImage
    BoooqdWarningKind.FILE_TOO_LARGE -> Icons.Outlined.DataUsage
    BoooqdWarningKind.STORAGE_FULL -> Icons.Outlined.DiscFull
    BoooqdWarningKind.AUTH_EXPIRED -> Icons.Outlined.LockClock
    BoooqdWarningKind.QUOTA_LIMIT -> Icons.Outlined.HourglassEmpty
    BoooqdWarningKind.INFO -> Icons.Rounded.Info
}

@Composable
fun BoooqdWarningKind.tintColor(): Color = when (this) {
    BoooqdWarningKind.OFFLINE,
    BoooqdWarningKind.INFO,
    -> MaterialTheme.colorScheme.onSurfaceVariant

    BoooqdWarningKind.PERMISSION_REQUIRED,
    BoooqdWarningKind.AUTH_EXPIRED,
    -> MaterialTheme.colorScheme.primary

    BoooqdWarningKind.DUPLICATE_BOOK,
    BoooqdWarningKind.FILE_TOO_LARGE,
    BoooqdWarningKind.QUOTA_LIMIT,
    BoooqdWarningKind.UPLOAD_MISSING_RIGHTS,
    -> MaterialTheme.colorScheme.tertiary

    BoooqdWarningKind.UPDATE_DOWNLOAD_ERROR,
    BoooqdWarningKind.UPDATE_INSTALL_ERROR,
    BoooqdWarningKind.UPDATE_SIGNATURE_MISMATCH,
    BoooqdWarningKind.CRASH_DETECTED,
    BoooqdWarningKind.UPLOAD_MISSING_FILE,
    BoooqdWarningKind.UPLOAD_VALIDATION,
    BoooqdWarningKind.UPLOAD_FAILED,
    BoooqdWarningKind.INVALID_PDF_FORMAT,
    BoooqdWarningKind.STORAGE_FULL,
    -> MaterialTheme.colorScheme.error
}

@Composable
fun BoooqdWarningIcon(
    kind: BoooqdWarningKind,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    tint: Color = kind.tintColor(),
    contentDescription: String? = null,
) {
    Icon(
        imageVector = kind.icon(),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size),
    )
}

@Composable
fun BoooqdWarningBadge(
    kind: BoooqdWarningKind,
    modifier: Modifier = Modifier,
    containerSize: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    contentDescription: String? = null,
) {
    val tint = kind.tintColor()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f)),
    ) {
        Icon(
            imageVector = kind.icon(),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * Classifies a human-readable upload banner message into its matching semantic warning icon.
 */
fun classifyUploadWarning(
    uploadError: String?,
    hasPdfFile: Boolean,
    hasRequiredMeta: Boolean,
    rightsConfirmed: Boolean,
    hasDuplicate: Boolean,
): BoooqdWarningKind {
    if (hasDuplicate) return BoooqdWarningKind.DUPLICATE_BOOK
    if (!uploadError.isNullOrBlank()) {
        val lower = uploadError.lowercase()
        return when {
            lower.contains("offline") || lower.contains("network") || lower.contains("connection") ||
                lower.contains("ইন্টারনেট") || lower.contains("নেটওয়ার্ক") -> BoooqdWarningKind.OFFLINE
            lower.contains("sign in") || lower.contains("session") || lower.contains("expired") ||
                lower.contains("সাইন ইন") || lower.contains("সেশন") -> BoooqdWarningKind.AUTH_EXPIRED
            lower.contains("limit") || lower.contains("quota") || lower.contains("সীমা") || lower.contains("কোটা") ->
                BoooqdWarningKind.QUOTA_LIMIT
            lower.contains("250") || lower.contains("too large") || lower.contains("size") ||
                lower.contains("বড়") -> BoooqdWarningKind.FILE_TOO_LARGE
            lower.contains("not a valid pdf") || lower.contains("corrupt") || lower.contains("বৈধ pdf") ->
                BoooqdWarningKind.INVALID_PDF_FORMAT
            else -> BoooqdWarningKind.UPLOAD_FAILED
        }
    }
    return when {
        !hasPdfFile -> BoooqdWarningKind.UPLOAD_MISSING_FILE
        !hasRequiredMeta -> BoooqdWarningKind.UPLOAD_VALIDATION
        !rightsConfirmed -> BoooqdWarningKind.UPLOAD_MISSING_RIGHTS
        else -> BoooqdWarningKind.UPLOAD_VALIDATION
    }
}
