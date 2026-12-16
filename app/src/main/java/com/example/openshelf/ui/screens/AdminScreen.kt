package com.example.openshelf.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.UserProfile
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdChipBorder
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.viewmodel.OpenShelfTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    userProfile: UserProfile?,
    pendingBooks: List<Book>,
    reports: List<BookReport>,
    isLoading: Boolean,
    isRefreshing: Boolean,
    lang: AppLang,
    useBnDigits: Boolean,
    onInitialLoad: () -> Unit,
    onRefresh: () -> Unit,
    onApproveBook: (String) -> Unit,
    onRejectBook: (String, String) -> Unit,
    onDeleteBook: (String) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onOpenBookById: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isBn = lang == AppLang.BN
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Pending Books, 1 = Reports
    var rejectTargetBook by remember { mutableStateOf<Book?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var deleteTargetBook by remember { mutableStateOf<Book?>(null) }

    LaunchedEffect(userProfile?.isAdminOrMod) {
        if (userProfile?.isAdminOrMod == true) {
            onInitialLoad()
        }
    }

    if (userProfile?.isAdminOrMod != true) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            BoooqdGlassSurface(
                shape = RoundedCornerShape(22.dp),
                tone = BoooqdGlassTone.CARD,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        Icons.Outlined.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(40.dp),
                    )
                    Text(
                        text = if (isBn) "অ্যাডমিন অনুমোদন প্রয়োজন" else "Admin Access Required",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isBn) {
                            "এই মডারেশন প্যানেল শুধুমাত্র অ্যাডমিন ও মডারেটর অ্যাকাউন্টের জন্য সংরক্ষিত।"
                        } else {
                            "This moderation panel is restricted to verified admin and moderator accounts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        state = pullState,
        modifier = modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = pullState,
                isRefreshing = isRefreshing,
                containerColor = glass.orbBg,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.align(Alignment.TopCenter),
            )
        },
    ) {
        val adminListState = rememberLazyListState()
        val collapseFraction by remember {
            derivedStateOf {
                if (adminListState.firstVisibleItemIndex > 0) 1f
                else (adminListState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
            }
        }
        LaunchedEffect(collapseFraction, isBn) {
            scrollCollapse?.reportScroll(
                OpenShelfTab.ADMIN,
                if (isBn) "অ্যাডমিন" else "Admin",
                collapseFraction,
            )
        }

        LazyColumn(
            state = adminListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = boooqdBottomNavClearance(108.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isBn) "অ্যাডমিন মডারেশন" else "Admin Moderation",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${userProfile.displayName} • ${userProfile.role.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (isLoading && !isRefreshing) {
                        com.example.openshelf.ui.components.M3ExpressiveLoadingIndicator(
                            size = 24.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = activeSubTab == 0,
                        onClick = { activeSubTab = 0 },
                        border = boooqdChipBorder(selected = activeSubTab == 0),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(if (isBn) "অপেক্ষমান বই" else "Pending Books")
                                RollingNumberText(
                                    text = Formatters.number(pendingBooks.size, useBnDigits),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        modifier = Modifier.testTag("admin_tab_pending"),
                    )
                    FilterChip(
                        selected = activeSubTab == 1,
                        onClick = { activeSubTab = 1 },
                        border = boooqdChipBorder(selected = activeSubTab == 1),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = glass.orbBg,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                        label = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(if (isBn) "রিপোর্ট" else "Reports")
                                RollingNumberText(
                                    text = Formatters.number(reports.size, useBnDigits),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        },
                        modifier = Modifier.testTag("admin_tab_reports"),
                    )
                }
            }

            if (activeSubTab == 0) {
                if (isLoading && pendingBooks.isEmpty()) {
                    item(key = "admin_pending_skeleton") {
                        BookListSkeletonRows(count = 4)
                    }
                } else if (pendingBooks.isEmpty()) {
                    item {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isBn) "কোনো অপেক্ষমান বই নেই।" else "Moderation queue is clear — no pending books.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(pendingBooks, key = { _, b -> b.id }) { idx, book ->
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdStaggeredEntrance(idx),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    BookCoverVisual(book = book, modifier = Modifier.width(56.dp), cornerRadius = 6.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = book.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${book.author} • ${book.category}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = "${Formatters.langLabel(book.language, lang)} • ${Formatters.fileSize(book.sizeBytes, useBnDigits)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val approveInteraction = remember { MutableInteractionSource() }
                                    Button(
                                        onClick = {
                                            onApproveBook(book.id)
                                            celebration?.fireConfetti()
                                        },
                                        interactionSource = approveInteraction,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .boooqdPressScale(approveInteraction)
                                            .weight(1f),
                                    ) {
                                        Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "অনুমোদন" else "Approve")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            rejectTargetBook = book
                                            rejectReason = ""
                                        },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Close,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "বাতিল" else "Reject")
                                    }
                                    IconButton(
                                        onClick = { deleteTargetBook = book },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Delete,
                                            contentDescription = if (isBn) "মুছুন" else "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (reports.isEmpty()) {
                    item {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(18.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (isBn) "কোনো অমীমাংসিত রিপোর্ট নেই।" else "No open reports right now.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(reports, key = { _, r -> r.id }) { idx, report ->
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdStaggeredEntrance(idx),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = report.reason,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    TextButton(onClick = { onOpenBookById(report.bookId) }) {
                                        Icon(Icons.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(if (isBn) "বই দেখুন" else "Inspect")
                                    }
                                }
                                if (!report.details.isNullOrBlank()) {
                                    Text(
                                        text = report.details,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onResolveReport(report.id, "resolved") },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(if (isBn) "সমাধান হয়েছে" else "Resolve")
                                    }
                                    OutlinedButton(
                                        onClick = { onResolveReport(report.id, "dismissed") },
                                        shape = CircleShape,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(if (isBn) "বাতিল করুন" else "Dismiss")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTargetBook?.let { book ->
        var showUnsavedRejectWarning by remember(book.id) { mutableStateOf(false) }
        fun attemptCloseReject() {
            if (rejectReason.trim().isNotEmpty()) {
                showUnsavedRejectWarning = true
            } else {
                rejectTargetBook = null
            }
        }

        AlertDialog(
            onDismissRequest = ::attemptCloseReject,
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বই বাতিলের কারণ" else "Reject Book") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(book.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text(if (isBn) "কারণ লিখুন" else "Reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectBook(book.id, rejectReason.ifBlank { "Does not meet guidelines" })
                        rejectReason = ""
                        rejectTargetBook = null
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "বাতিল নিশ্চিত করুন" else "Confirm Reject")
                }
            },
            dismissButton = {
                TextButton(onClick = ::attemptCloseReject) {
                    Text(if (isBn) "বন্ধ করুন" else "Cancel")
                }
            },
        )

        if (showUnsavedRejectWarning) {
            com.example.openshelf.ui.components.UnsavedChangesDialog(
                warningContext = com.example.openshelf.ui.components.UnsavedWarningContext.ADMIN_REJECT_NOTE,
                lang = lang,
                onKeepEditing = { showUnsavedRejectWarning = false },
                onDiscard = {
                    showUnsavedRejectWarning = false
                    rejectReason = ""
                    rejectTargetBook = null
                },
                onSaveAndLeave = {
                    showUnsavedRejectWarning = false
                    onRejectBook(book.id, rejectReason.ifBlank { "Does not meet guidelines" })
                    rejectReason = ""
                    rejectTargetBook = null
                },
            )
        }
    }

    deleteTargetBook?.let { book ->
        AlertDialog(
            onDismissRequest = { deleteTargetBook = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "বই স্থায়ীভাবে মুছবেন?" else "Delete Book Permanently?") },
            text = { Text(book.title) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteBook(book.id)
                        deleteTargetBook = null
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "মুছে ফেলুন" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargetBook = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}
