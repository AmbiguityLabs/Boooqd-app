package com.example.openshelf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.Formatters
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.BoooqdMotion
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdGlassStroke
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.ui.theme.MonoFontFamily

/**
 * 1. Standard Material 3 Loading Indicator.
 */
@Composable
fun BookOpeningLoader(
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp,
) {
    CircularProgressIndicator(
        modifier = modifier.size(sizeDp),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        strokeWidth = 3.5.dp,
        strokeCap = StrokeCap.Round,
    )
}

/**
 * 2. Lightweight Material 3 Book Opening Progress Dialog (replaces custom book opening animation).
 */
@Composable
fun BookReadOpeningStageOverlay(
    book: Book,
    progress: Float,
    lang: AppLang,
    useBnDigits: Boolean,
    onDismiss: (() -> Unit)? = null,
) {
    val isBn = lang == AppLang.BN
    val clampedProgress = progress.coerceIn(0f, 1f)
    val pct = (clampedProgress * 100f).toInt()
    val statusText = when {
        clampedProgress < 0.35f -> if (isBn) "আর্কাইভের সাথে সংযুক্ত হচ্ছে..." else "Connecting to archive..."
        clampedProgress < 0.72f -> if (isBn) "বইয়ের পাতা প্রস্তুত হচ্ছে..." else "Preparing pages..."
        else -> if (isBn) "রিডার খোলা হচ্ছে..." else "Opening reader..."
    }

    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
                .testTag("m3_book_opening_dialog"),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeWidth = 3.5.dp,
                    strokeCap = StrokeCap.Round,
                )

                Text(
                    text = book.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                if (book.author.isNotBlank()) {
                    Text(
                        text = book.author,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (clampedProgress > 0.02f) {
                    LinearProgressIndicator(
                        progress = { clampedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = buildString {
                            append(Formatters.digits("$pct%", useBnDigits))
                            if (book.sizeBytes > 0L) {
                                append(" · ")
                                append(Formatters.fileSize(book.sizeBytes, useBnDigits))
                            }
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                    )
                }

                if (onDismiss != null) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(if (isBn) "পেছনে যান" else "Hide")
                    }
                }
            }
        }
    }
}

/**
 * 3. Material You Inline Download Progress Card.
 */
@Composable
fun BookDownloadSignatureCard(
    bookTitle: String,
    progress: Float,
    totalBytes: Long,
    lang: AppLang,
    useBnDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.04f, 1f),
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "download_progress",
    )
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()
    val isComplete = progress >= 0.99f

    BoooqdGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(44.dp),
                ) {
                    if (isComplete) {
                        AnimatedSuccessCheck(
                            visible = true,
                            size = 38.dp,
                            accentColor = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        CircularProgressIndicator(
                            progress = { animatedProgress },
                            modifier = Modifier.fillMaxSize(),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            strokeWidth = 3.dp,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    if (isComplete) {
                        SwappingStateText(
                            text = if (isBn) "অফলাইন সংরক্ষণ সম্পন্ন" else "Saved Offline",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        ShimmerSweepText(
                            text = if (isBn) "ডিজিটাল কপি ডাউনলোড হচ্ছে..." else "Downloading PDF...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            baseColor = MaterialTheme.colorScheme.onSurface,
                            highlightColor = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = bookTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                RollingNumberText(
                    text = Formatters.digits("$pct%", useBnDigits),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            M3ExpressiveLinearProgress(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            )

            if (totalBytes > 0L) {
                Text(
                    text = if (isBn) {
                        "মোট আকার: ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    } else {
                        "Archive size: ${Formatters.fileSize(totalBytes, useBnDigits)}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * 4. Material You Upload Progress Card.
 */
@Composable
fun BookUploadManuscriptCard(
    title: String,
    author: String,
    progress: Float,
    bytesTotal: Long,
    pageCount: Int,
    lang: AppLang,
    useBnDigits: Boolean,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0.05f, 1f),
        animationSpec = BoooqdMotion.effectsSpring(),
        label = "upload_progress",
    )
    val pct = (progress.coerceIn(0f, 1f) * 100f).toInt()

    BoooqdGlassSurface(
        shape = RoundedCornerShape(22.dp),
        tone = BoooqdGlassTone.CARD,
        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CloudUpload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    ShimmerSweepText(
                        text = if (isBn) "পাণ্ডুলিপি আর্কাইভে জমা হচ্ছে..." else "Uploading Manuscript to Archive...",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        baseColor = MaterialTheme.colorScheme.primary,
                        highlightColor = MaterialTheme.colorScheme.tertiary,
                    )
                    Text(
                        text = title.ifBlank { if (isBn) "শিরোনামহীন পাণ্ডুলিপি" else "Untitled Book" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (author.isNotBlank()) {
                        Text(
                            text = author,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            M3ExpressiveLinearProgress(
                progress = { animatedProgress },
                modifier = Modifier.fillMaxWidth(),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = listOfNotNull(
                        if (pageCount > 0) "${Formatters.number(pageCount, useBnDigits)} ${if (isBn) "পৃষ্ঠা" else "pages"}" else null,
                        if (bytesTotal > 0L) Formatters.fileSize(bytesTotal, useBnDigits) else null,
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                RollingNumberText(
                    text = Formatters.digits("$pct%", useBnDigits),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

// =====================================================================
// 5. CreatorHeroCard + HexBadgeMedallion (`CreatorHeroCard.tsx`)
// =====================================================================

enum class CreatorBadgeTone { INDIGO, AMBER, EMERALD, CRIMSON, TEAL, SLATE }

data class CreatorStatSpec(
    val label: String,
    val value: String,
)

data class CreatorBadgeSpec(
    val id: String,
    val title: String,
    val description: String,
    val tone: CreatorBadgeTone,
    val unlocked: Boolean,
    val icon: ImageVector = Icons.Filled.WorkspacePremium,
)

data class CreatorTabSpec(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val count: Int? = null,
)

data class CreatorMenuSpec(
    val label: String,
    val onClick: () -> Unit,
    val isDanger: Boolean = false,
)

@Composable
fun HexBadgeMedallion(
    badge: CreatorBadgeSpec,
    modifier: Modifier = Modifier,
    sizeDp: Dp = 44.dp,
    onClick: (() -> Unit)? = null,
) {
    val activeToneColor = when (if (badge.unlocked) badge.tone else CreatorBadgeTone.SLATE) {
        CreatorBadgeTone.INDIGO -> Color(0xFF818CF8)
        CreatorBadgeTone.AMBER -> Color(0xFFFCD34D)
        CreatorBadgeTone.EMERALD -> Color(0xFF6EE7B7)
        CreatorBadgeTone.CRIMSON -> Color(0xFFFDA4AF)
        CreatorBadgeTone.TEAL -> Color(0xFF5EEAD4)
        CreatorBadgeTone.SLATE -> Color(0xFFA1A1AA)
    }
    val alphaMod = if (badge.unlocked) 1f else 0.45f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = activeToneColor.copy(alpha = if (badge.unlocked) 0.18f else 0.08f),
        tonalElevation = if (badge.unlocked) 2.dp else 0.dp,
        modifier = modifier
            .size(sizeDp)
            .alpha(alphaMod)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = badge.icon,
                contentDescription = badge.title,
                tint = activeToneColor,
                modifier = Modifier.size(sizeDp * 0.46f),
            )
        }
    }
}

@Composable
fun CreatorHeroCard(
    displayName: String,
    avatarFallbackLetter: String,
    stats: List<CreatorStatSpec>,
    modifier: Modifier = Modifier,
    tabs: List<CreatorTabSpec> = emptyList(),
    activeTabId: String = "",
    onSelectTab: ((String) -> Unit)? = null,
    avatarUrl: String? = null,
    backdropCoverUrls: List<String?> = emptyList(),
    subtitle: String? = null,
    handleText: String? = null,
    bio: String? = null,
    verified: Boolean = false,
    onEditAvatar: (() -> Unit)? = null,
    onShare: (() -> Unit)? = null,
    menuOptions: List<CreatorMenuSpec> = emptyList(),
    primaryActionLabel: String? = null,
    primaryActionIcon: ImageVector? = null,
    onPrimaryAction: (() -> Unit)? = null,
    sideActionIcon: ImageVector? = null,
    sideActionBadgeCount: Int = 0,
    onSideAction: (() -> Unit)? = null,
    secondaryLeftLabel: String? = null,
    secondaryLeftIcon: ImageVector? = null,
    onSecondaryLeftAction: (() -> Unit)? = null,
    secondaryRightLabel: String? = null,
    secondaryRightIcon: ImageVector? = null,
    onSecondaryRightAction: (() -> Unit)? = null,
    badges: List<CreatorBadgeSpec> = emptyList(),
    badgesTitle: String = "Badges",
    showAllBadgesLabel: ((Int) -> String)? = null,
    hideBadgesLabel: String = "Show less",
    compact: Boolean = false,
    footerSlot: (@Composable () -> Unit)? = null,
) {
    val glass = LocalBoooqdGlass.current
    var menuExpanded by remember { mutableStateOf(false) }
    var badgesExpanded by remember { mutableStateOf(false) }
    var inspectedBadge by remember { mutableStateOf<CreatorBadgeSpec?>(null) }

    val validCovers = remember(backdropCoverUrls) {
        backdropCoverUrls.filterNotNull().filter { it.isNotBlank() }.take(4)
    }
    val unlockedCount = remember(badges) { badges.count { it.unlocked } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Optional Top Horizontal Frosted Dock Tab Strip (minimal, borderless)
        if (tabs.isNotEmpty() && onSelectTab != null) {
            Surface(
                shape = CircleShape,
                color = glass.barBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .horizontalScroll(rememberScrollState())
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    tabs.forEach { tab ->
                        val active = tab.id == activeTabId
                        val tabInteraction = remember(tab.id) { MutableInteractionSource() }
                        Surface(
                            onClick = { onSelectTab(tab.id) },
                            interactionSource = tabInteraction,
                            shape = CircleShape,
                            color = if (active) glass.lensBg else Color.Transparent,
                            modifier = Modifier
                                .boooqdPressScale(tabInteraction)
                                .testTag("creator_tab_${tab.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                tab.icon?.let { ic ->
                                    BoooqdIconSwap(
                                        icon = ic,
                                        contentDescription = null,
                                        tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 15.dp,
                                    )
                                }
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                                if ((tab.count ?: 0) > 0) {
                                    RollingNumberText(
                                        text = tab.count.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Main Vector Creator Showcase Card
        BoooqdGlassSurface(
            shape = RoundedCornerShape(22.dp),
            tone = BoooqdGlassTone.CARD,
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = BoooqdMotion.spatialSpring()),
        ) {
            if (compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CreatorAvatarCircle(
                        avatarUrl = avatarUrl,
                        fallbackLetter = avatarFallbackLetter,
                        sizeDp = 44.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = displayName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (verified) {
                                Icon(
                                    Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                        if (!handleText.isNullOrBlank()) {
                            Text(
                                text = handleText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    if (onShare != null) {
                        Surface(
                            onClick = onShare,
                            shape = CircleShape,
                            color = glass.orbBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Banner + Floating Top-Right Actions + Overlapping Circular Avatar
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(104.dp)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                            MaterialTheme.colorScheme.primaryContainer,
                                            MaterialTheme.colorScheme.surfaceVariant,
                                        )
                                    )
                                ),
                        ) {
                            if (validCovers.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .alpha(0.24f),
                                ) {
                                    validCovers.forEach { cover ->
                                        AsyncImage(
                                            model = cover,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize(),
                                        )
                                    }
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                glass.cardBg.copy(alpha = 0.88f),
                                            )
                                        )
                                    ),
                            )

                            // Top-right Share & Overflow menu orbs
                            Row(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (onShare != null) {
                                    Surface(
                                        onClick = onShare,
                                        shape = CircleShape,
                                        color = glass.orbBg,
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(38.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Share, contentDescription = "Share", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                                if (menuOptions.isNotEmpty()) {
                                    Box(contentAlignment = Alignment.TopEnd) {
                                        Surface(
                                            onClick = { menuExpanded = !menuExpanded },
                                            shape = CircleShape,
                                            color = glass.orbBg,
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(38.dp)
                                                .testTag("creator_overflow_menu_button"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.Outlined.MoreVert, contentDescription = "Options", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false },
                                            shape = RoundedCornerShape(18.dp),
                                            containerColor = glass.sheetBg,
                                            shadowElevation = 10.dp,
                                            border = boooqdGlassStroke(),
                                        ) {
                                            menuOptions.forEach { opt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            text = opt.label,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (opt.isDanger) {
                                                                MaterialTheme.colorScheme.error
                                                            } else {
                                                                MaterialTheme.colorScheme.onSurface
                                                            },
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    },
                                                    onClick = {
                                                        menuExpanded = false
                                                        opt.onClick()
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Overlapping Circular Avatar on Left
                        Box(
                            modifier = Modifier
                                .padding(start = 18.dp, top = 56.dp)
                                .align(Alignment.TopStart)
                                .then(
                                    if (onEditAvatar != null) {
                                        Modifier.clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = onEditAvatar,
                                        )
                                    } else {
                                        Modifier
                                    }
                                ),
                        ) {
                            CreatorAvatarCircle(
                                avatarUrl = avatarUrl,
                                fallbackLetter = avatarFallbackLetter,
                                sizeDp = 80.dp,
                                borderColor = glass.cardBg,
                            )
                            if (onEditAvatar != null) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .offset(x = 8.dp, y = 8.dp)
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onEditAvatar),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        border = BorderStroke(2.dp, glass.cardBg),
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.CameraAlt, contentDescription = "Edit photo", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Identity Info + Actions + Stats + Badges
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (verified) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Verified",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                            if (!handleText.isNullOrBlank() || !subtitle.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!handleText.isNullOrBlank()) {
                                        Text(
                                            text = handleText,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (!subtitle.isNullOrBlank()) {
                                        Text(
                                            text = subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                    }
                                }
                            }
                            if (!bio.isNullOrBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = bio,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Primary CTA + Bell/Side Orb
                        if (primaryActionLabel != null && onPrimaryAction != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Button(
                                    onClick = onPrimaryAction,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("creator_primary_action"),
                                ) {
                                    if (primaryActionIcon != null) {
                                        Icon(primaryActionIcon, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(Modifier.width(7.dp))
                                    }
                                    Text(primaryActionLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (sideActionIcon != null && onSideAction != null) {
                                    Surface(
                                        onClick = onSideAction,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("creator_side_action"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = sideActionIcon,
                                                contentDescription = "Notifications",
                                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.size(20.dp),
                                            )
                                            if (sideActionBadgeCount > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(9.dp)
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(MaterialTheme.colorScheme.error),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 2-Column Tinted Secondary Actions
                        if (secondaryLeftLabel != null || secondaryRightLabel != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (secondaryLeftLabel != null && onSecondaryLeftAction != null) {
                                    Surface(
                                        onClick = onSecondaryLeftAction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (secondaryLeftIcon != null) {
                                                Icon(
                                                    secondaryLeftIcon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = secondaryLeftLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (secondaryRightLabel != null && onSecondaryRightAction != null) {
                                    Surface(
                                        onClick = onSecondaryRightAction,
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 46.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center,
                                        ) {
                                            if (secondaryRightIcon != null) {
                                                Icon(
                                                    secondaryRightIcon,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(Modifier.width(6.dp))
                                            }
                                            Text(
                                                text = secondaryRightLabel,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 4-Column Metrics Strip
                        if (stats.isNotEmpty()) {
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(16.dp),
                                tone = BoooqdGlassTone.SUBTLE,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    stats.take(4).forEach { st ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            RollingNumberText(
                                                text = st.value,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = st.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Material You Achievement Badges Shelf
                        if (badges.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "$badgesTitle ($unlockedCount/${badges.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    TextButton(
                                        onClick = { badgesExpanded = !badgesExpanded },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    ) {
                                        Text(
                                            text = if (badgesExpanded) {
                                                hideBadgesLabel
                                            } else {
                                                showAllBadgesLabel?.invoke(badges.size) ?: "All"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                        Icon(
                                            imageVector = if (badgesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                if (!badgesExpanded) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        badges.forEach { b ->
                                            HexBadgeMedallion(
                                                badge = b,
                                                onClick = {
                                                    inspectedBadge = if (inspectedBadge?.id == b.id) null else b
                                                },
                                            )
                                        }
                                    }
                                } else {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        badges.forEachIndexed { bIdx, b ->
                                            BoooqdGlassSurface(
                                                shape = RoundedCornerShape(12.dp),
                                                tone = BoooqdGlassTone.SUBTLE,
                                                borderWidth = 0.dp,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .boooqdStaggeredEntrance(bIdx),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                ) {
                                                    HexBadgeMedallion(badge = b, sizeDp = 36.dp)
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = b.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            fontWeight = FontWeight.SemiBold,
                                                        )
                                                        Text(
                                                            text = b.description,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                AnimatedVisibility(
                                    visible = !badgesExpanded && inspectedBadge != null,
                                    enter = BoooqdMotion.expandPanelEnter(),
                                    exit = BoooqdMotion.collapsePanelExit(),
                                ) {
                                    inspectedBadge?.let { b ->
                                        BoooqdGlassSurface(
                                            shape = RoundedCornerShape(12.dp),
                                            tone = BoooqdGlassTone.SUBTLE,
                                            borderColor = glass.lensBorder,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(b.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(b.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                androidx.compose.material3.IconButton(
                                                    onClick = { inspectedBadge = null },
                                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Close,
                                                        contentDescription = "Close",
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (footerSlot != null) {
                            footerSlot()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatorAvatarCircle(
    avatarUrl: String?,
    fallbackLetter: String,
    sizeDp: Dp,
    borderColor: Color = MaterialTheme.colorScheme.surface,
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(3.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = Modifier.size(sizeDp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val avatarLoaded = remember(avatarUrl) { mutableStateOf(false) }
            if (!avatarLoaded.value || avatarUrl.isNullOrBlank()) {
                Text(
                    text = fallbackLetter,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = avatarUrl,
                    contentDescription = fallbackLetter,
                    contentScale = ContentScale.Crop,
                    onSuccess = { avatarLoaded.value = true },
                    onError = { avatarLoaded.value = false },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}
