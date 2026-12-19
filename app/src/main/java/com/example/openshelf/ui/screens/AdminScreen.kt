package com.example.openshelf.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Locale
import com.example.openshelf.model.AdminStats
import com.example.openshelf.model.AppLang
import com.example.openshelf.model.Book
import com.example.openshelf.model.BookReport
import com.example.openshelf.model.BookRequest
import com.example.openshelf.model.Category
import com.example.openshelf.model.Formatters
import com.example.openshelf.model.HfAccountsSummary
import com.example.openshelf.model.HfStorageAccount
import com.example.openshelf.model.UserProfile
import com.example.openshelf.model.WorkerHealthStatus
import com.example.openshelf.ui.components.BookCoverVisual
import com.example.openshelf.ui.components.BookListSkeletonRows
import com.example.openshelf.ui.components.LocalBoooqdCelebration
import com.example.openshelf.ui.components.LocalBoooqdScrollCollapse
import com.example.openshelf.ui.components.RollingNumberText
import com.example.openshelf.ui.theme.BoooqdFilterChip
import com.example.openshelf.ui.theme.BoooqdGlassSurface
import com.example.openshelf.ui.theme.BoooqdGlassTone
import com.example.openshelf.ui.theme.LocalBoooqdGlass
import com.example.openshelf.ui.theme.boooqdBottomNavClearance
import com.example.openshelf.ui.theme.boooqdPressScale
import com.example.openshelf.ui.theme.boooqdStaggeredEntrance
import com.example.openshelf.ui.theme.boooqdTextFieldColors
import com.example.openshelf.ui.viewmodel.OpenShelfTab

private val CATEGORY_SLUG_REGEX = Regex("""[^a-z0-9]+""")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    adminStats: AdminStats? = null,
    catalogBooks: List<Book> = emptyList(),
    catalogQuery: String = "",
    requests: List<BookRequest> = emptyList(),
    categories: List<Category> = emptyList(),
    users: List<UserProfile> = emptyList(),
    usersQuery: String = "",
    onSearchCatalog: (String) -> Unit = {},
    onToggleBookVisibility: (String, Boolean) -> Unit = { _, _ -> },
    onFulfillRequest: (String, String) -> Unit = { _, _ -> },
    onRejectRequest: (String, String) -> Unit = { _, _ -> },
    onCreateCategory: (String, String, String) -> Unit = { _, _, _ -> },
    onToggleCategoryActive: (Int, Boolean) -> Unit = { _, _ -> },
    onSearchUsers: (String) -> Unit = {},
    onBanUser: (String, String?) -> Unit = { _, _ -> },
    onUnbanUser: (String) -> Unit = {},
    hfAccounts: HfAccountsSummary? = null,
    isLoadingHfAccounts: Boolean = false,
    isSavingHfAccount: Boolean = false,
    workerHealth: WorkerHealthStatus? = null,
    isCheckingHealth: Boolean = false,
    onRefreshHfAccounts: () -> Unit = {},
    onSaveHfAccount: (
        token: String?,
        repo: String?,
        capacityGb: Double?,
        usedGb: Double?,
        label: String?,
        active: Boolean?,
        onDone: () -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onCheckWorkerHealth: (String) -> Unit = {},
) {
    val isBn = lang == AppLang.BN
    val isFullAdmin = userProfile?.role?.equals("admin", ignoreCase = true) == true
    val glass = LocalBoooqdGlass.current
    val scrollCollapse = LocalBoooqdScrollCollapse.current
    val celebration = LocalBoooqdCelebration.current
    // 0 = Pending, 1 = All Books, 2 = Requests, 3 = Categories, 4 = Readers, 5 = Stats & Reports, 6 = Storage (HF) & Health
    var activeSubTab by remember { mutableIntStateOf(0) }
    var rejectTargetBook by remember { mutableStateOf<Book?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var deleteTargetBook by remember { mutableStateOf<Book?>(null) }

    var fulfillTargetRequest by remember { mutableStateOf<BookRequest?>(null) }
    var fulfillBookIdDraft by remember { mutableStateOf("") }
    var rejectTargetRequest by remember { mutableStateOf<BookRequest?>(null) }
    var rejectRequestReasonDraft by remember { mutableStateOf("") }

    var newCatName by remember { mutableStateOf("") }
    var newCatSlug by remember { mutableStateOf("") }
    var newCatKind by remember { mutableStateOf("general") }

    var banTargetUser by remember { mutableStateOf<UserProfile?>(null) }
    var banReasonDraft by remember { mutableStateOf("") }

    var showAddHfDialog by remember { mutableStateOf(false) }
    var hfTokenInput by remember { mutableStateOf("") }
    var hfRepoInput by remember { mutableStateOf("") }
    var hfLabelInput by remember { mutableStateOf("") }
    var hfCapacityInput by remember { mutableStateOf("") }
    var editHfTarget by remember { mutableStateOf<HfStorageAccount?>(null) }
    var editHfLabel by remember { mutableStateOf("") }
    var editHfCapacity by remember { mutableStateOf("") }
    var editHfUsed by remember { mutableStateOf("") }
    var healthKeyInput by remember { mutableStateOf("") }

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
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (isBn) {
                            "এই মডারেশন প্যানেল শুধুমাত্র অ্যাডমিন ও মডারেটর অ্যাকাউন্টের জন্য সংরক্ষিত।"
                        } else {
                            "This moderation panel is restricted to verified admin and moderator accounts."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AdminSubTabChip(
                        selected = activeSubTab == 0,
                        label = if (isBn) "অপেক্ষমান" else "Pending",
                        count = pendingBooks.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 0 },
                        tag = "admin_tab_pending",
                    )
                    AdminSubTabChip(
                        selected = activeSubTab == 1,
                        label = if (isBn) "সকল বই" else "All Books",
                        count = catalogBooks.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 1 },
                        tag = "admin_tab_catalog",
                    )
                    AdminSubTabChip(
                        selected = activeSubTab == 2,
                        label = if (isBn) "অনুরোধ" else "Requests",
                        count = requests.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 2 },
                        tag = "admin_tab_requests",
                    )
                    AdminSubTabChip(
                        selected = activeSubTab == 3,
                        label = if (isBn) "ক্যাটাগরি" else "Categories",
                        count = categories.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 3 },
                        tag = "admin_tab_categories",
                    )
                    AdminSubTabChip(
                        selected = activeSubTab == 4,
                        label = if (isBn) "পাঠক" else "Readers",
                        count = users.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 4 },
                        tag = "admin_tab_users",
                    )
                    AdminSubTabChip(
                        selected = activeSubTab == 5,
                        label = if (isBn) "পরিসংখ্যান ও রিপোর্ট" else "Stats & Reports",
                        count = reports.size,
                        useBnDigits = useBnDigits,
                        onClick = { activeSubTab = 5 },
                        tag = "admin_tab_reports",
                    )
                    if (isFullAdmin) {
                        AdminSubTabChip(
                            selected = activeSubTab == 6,
                            label = if (isBn) "স্টোরেজ (HF)" else "Storage (HF)",
                            count = hfAccounts?.totalKeys ?: 0,
                            useBnDigits = useBnDigits,
                            onClick = {
                                activeSubTab = 6
                                if (hfAccounts == null && !isLoadingHfAccounts) {
                                    onRefreshHfAccounts()
                                }
                            },
                            tag = "admin_tab_hf_storage",
                        )
                    }
                }
            }

            when (activeSubTab) {
                0 -> {
                    if (isLoading && pendingBooks.isEmpty()) {
                        item(key = "admin_pending_skeleton") {
                            BookListSkeletonRows(count = 4)
                        }
                    } else if (pendingBooks.isEmpty()) {
                        item {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো অপেক্ষমান বই নেই।" else "Moderation queue is clear — no pending books.",
                            )
                        }
                    } else {
                        itemsIndexed(pendingBooks, key = { idx, b -> "apend_${idx}_${b.id}" }) { idx, book ->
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
                }

                1 -> {
                    item(key = "admin_catalog_search") {
                        OutlinedTextField(
                            value = catalogQuery,
                            onValueChange = onSearchCatalog,
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            placeholder = { Text(if (isBn) "বই বা লেখক খুঁজুন..." else "Search books or authors...") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_catalog_search_input"),
                        )
                    }
                    if (catalogBooks.isEmpty()) {
                        item(key = "admin_catalog_empty") {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো বই পাওয়া যায়নি।" else "No catalog books match your search.",
                            )
                        }
                    } else {
                        itemsIndexed(catalogBooks, key = { idx, b -> "catbk_${idx}_${b.id}" }) { idx, book ->
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .boooqdStaggeredEntrance(idx),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        BookCoverVisual(book = book, modifier = Modifier.width(48.dp), cornerRadius = 6.dp)
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = book.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${book.author} • ${book.status.uppercase()}${if (book.isPrivate) " • PRIVATE" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        IconButton(
                                            onClick = { onOpenBookById(book.id) },
                                            modifier = Modifier.minimumInteractiveComponentSize(),
                                        ) {
                                            Icon(
                                                Icons.Outlined.OpenInNew,
                                                contentDescription = if (isBn) "বই দেখুন" else "Inspect",
                                                tint = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        OutlinedButton(
                                            onClick = { onToggleBookVisibility(book.id, !book.isPrivate) },
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (book.isPrivate) Icons.Outlined.LockOpen else Icons.Filled.Lock,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = if (book.isPrivate) {
                                                    if (isBn) "পাবলিক করুন" else "Make Public"
                                                } else {
                                                    if (isBn) "প্রাইভেট করুন" else "Make Private"
                                                },
                                                maxLines = 1,
                                            )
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
                }

                2 -> {
                    if (requests.isEmpty()) {
                        item(key = "admin_requests_empty") {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো বইয়ের অনুরোধ নেই।" else "No book requests in queue.",
                            )
                        }
                    } else {
                        itemsIndexed(requests, key = { idx, req -> "areq_${idx}_${req.id}" }) { idx, req ->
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
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${req.author} • ${req.status.uppercase(Locale.US)} • ${Formatters.number(req.voteCount, useBnDigits)} ${if (isBn) "ভোট" else "votes"}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    if (!req.note.isNullOrBlank()) {
                                        Text(
                                            text = req.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (req.status.equals("open", ignoreCase = true) || req.status.equals("pending", ignoreCase = true)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    fulfillTargetRequest = req
                                                    fulfillBookIdDraft = ""
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_fulfill_req_${req.id}"),
                                            ) {
                                                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isBn) "সম্পন্ন" else "Fulfill")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    rejectTargetRequest = req
                                                    rejectRequestReasonDraft = ""
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .testTag("admin_reject_req_${req.id}"),
                                            ) {
                                                Icon(Icons.Outlined.Close, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isBn) "বাতিল" else "Reject")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    item(key = "admin_create_category") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(20.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = if (isBn) "নতুন ক্যাটাগরি যোগ করুন" else "Create Category",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                )
                                OutlinedTextField(
                                    value = newCatName,
                                    onValueChange = { newCatName = it },
                                    label = { Text(if (isBn) "নাম" else "Name") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_new_cat_name"),
                                )
                                OutlinedTextField(
                                    value = newCatSlug,
                                    onValueChange = { newCatSlug = it },
                                    label = { Text(if (isBn) "স্লাগ (ঐচ্ছিক)" else "Slug (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("general" to (if (isBn) "সাধারণ" else "General"), "topic" to (if (isBn) "টপিক" else "Topic")).forEach { (k, lbl) ->
                                        BoooqdFilterChip(
                                            selected = newCatKind == k,
                                            onClick = { newCatKind = k },
                                            label = { Text(lbl) },
                                        )
                                    }
                                }
                                Button(
                                    onClick = {
                                        if (newCatName.trim().length >= 2) {
                                            val slugVal = newCatSlug.trim().ifBlank {
                                                newCatName.trim().lowercase(Locale.US).replace(CATEGORY_SLUG_REGEX, "-").trim('-')
                                            }
                                            onCreateCategory(newCatName.trim(), slugVal, newCatKind)
                                            newCatName = ""
                                            newCatSlug = ""
                                        }
                                    },
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_create_cat_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isBn) "ক্যাটাগরি তৈরি করুন" else "Create Category")
                                }
                            }
                        }
                    }

                    itemsIndexed(categories, key = { idx, cat -> "acat_${idx}_${cat.id}_${cat.slug}" }) { idx, cat ->
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier
                                .fillMaxWidth()
                                .boooqdStaggeredEntrance(idx),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${cat.slug} • ${cat.kind}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = cat.isActive,
                                    onCheckedChange = { onToggleCategoryActive(cat.id, it) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }
                }

                4 -> {
                    item(key = "admin_users_search") {
                        OutlinedTextField(
                            value = usersQuery,
                            onValueChange = onSearchUsers,
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            placeholder = { Text(if (isBn) "নাম বা ইউজারনেম খুঁজুন..." else "Search readers or usernames...") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_users_search_input"),
                        )
                    }
                    if (users.isEmpty()) {
                        item(key = "admin_users_empty") {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো পাঠক পাওয়া যায়নি।" else "No matching readers found.",
                            )
                        }
                    } else {
                        itemsIndexed(users, key = { idx, u -> "ausr_${idx}_${u.id}" }) { idx, reader ->
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(18.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .boooqdStaggeredEntrance(idx),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = reader.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = buildString {
                                                reader.username?.takeIf { it.isNotBlank() }?.let { append("@$it • ") }
                                                append(reader.role.uppercase(Locale.US))
                                                if (reader.banned) append(" • BANNED")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (reader.banned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (!reader.bannedReason.isNullOrBlank()) {
                                            Text(
                                                text = reader.bannedReason,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    if (!reader.isAdminOrMod && reader.id != userProfile.id) {
                                        if (reader.banned) {
                                            OutlinedButton(
                                                onClick = { onUnbanUser(reader.id) },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("admin_unban_${reader.id}"),
                                            ) {
                                                Text(if (isBn) "আনব্যান" else "Unban")
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    banTargetUser = reader
                                                    banReasonDraft = ""
                                                },
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("admin_ban_${reader.id}"),
                                            ) {
                                                Icon(Icons.Outlined.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (isBn) "ব্যান" else "Ban", color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                5 -> {
                    adminStats?.let { stats ->
                        item(key = "admin_stats_card") {
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (isBn) "প্ল্যাটফর্ম পরিসংখ্যান" else "Archive Overview",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        AdminStatMetric(Formatters.number(stats.totalBooks, useBnDigits), if (isBn) "মোট বই" else "Books")
                                        AdminStatMetric(Formatters.number(stats.approvedBooks, useBnDigits), if (isBn) "অনুমোদিত" else "Approved")
                                        AdminStatMetric(Formatters.number(stats.totalUsers, useBnDigits), if (isBn) "পাঠক" else "Readers")
                                        AdminStatMetric(Formatters.number(stats.totalDownloads, useBnDigits), if (isBn) "ডাউনলোড" else "Downloads")
                                    }
                                }
                            }
                        }
                    }
                    if (reports.isEmpty()) {
                        item(key = "admin_reports_empty") {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো অমীমাংসিত রিপোর্ট নেই।" else "No open reports right now.",
                            )
                        }
                    } else {
                        itemsIndexed(reports, key = { idx, r -> "arep_${idx}_${r.id}" }) { idx, report ->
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
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            Icon(Icons.Outlined.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = report.reason,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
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

                6 -> {
                    item(key = "admin_hf_summary") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Cloud,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = if (isBn) "HF স্টোরেজ পুল" else "HF Storage Pool",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        IconButton(
                                            onClick = onRefreshHfAccounts,
                                            enabled = !isLoadingHfAccounts,
                                            modifier = Modifier.testTag("admin_hf_refresh_button"),
                                        ) {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                contentDescription = if (isBn) "রিফ্রেশ" else "Refresh",
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Button(
                                            onClick = { showAddHfDialog = true },
                                            enabled = !isSavingHfAccount,
                                            shape = CircleShape,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                            modifier = Modifier.testTag("admin_hf_add_button"),
                                        ) {
                                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isBn) "যোগ করুন" else "Add")
                                        }
                                    }
                                }

                                if (isLoadingHfAccounts && hfAccounts == null) {
                                    Text(
                                        text = if (isBn) "স্টোরেজ পুল লোড হচ্ছে..." else "Loading HF storage accounts...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else if (hfAccounts != null) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                    ) {
                                        AdminStatMetric(
                                            value = Formatters.number(hfAccounts.activeKeys, useBnDigits),
                                            label = if (isBn) "সক্রিয়" else "Active",
                                        )
                                        AdminStatMetric(
                                            value = Formatters.number(hfAccounts.totalKeys, useBnDigits),
                                            label = if (isBn) "মোট কী" else "Total",
                                        )
                                        AdminStatMetric(
                                            value = Formatters.number(hfAccounts.invalidKeys, useBnDigits),
                                            label = if (isBn) "ত্রুটি" else "Invalid",
                                        )
                                        AdminStatMetric(
                                            value = "${Formatters.number(hfAccounts.reservePct, useBnDigits)}%",
                                            label = if (isBn) "রিজার্ভ" else "Reserve",
                                        )
                                    }
                                    Text(
                                        text = (if (isBn) "সোর্স: " else "Source: ") + hfAccounts.secretSource,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    Text(
                                        text = if (isBn) "স্টোরেজ তথ্য পাওয়া যায়নি। রিফ্রেশ চাপুন।" else "No storage data yet. Tap Refresh.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    val accounts = hfAccounts?.accounts.orEmpty()
                    if (accounts.isEmpty() && !isLoadingHfAccounts) {
                        item(key = "admin_hf_empty") {
                            AdminEmptyCard(
                                text = if (isBn) "কোনো HF স্টোরেজ অ্যাকাউন্ট পাওয়া যায়নি।" else "No Hugging Face storage accounts configured yet.",
                            )
                        }
                    } else {
                        itemsIndexed(accounts, key = { idx, acc -> "hf_${idx}_${acc.repo}_${acc.keyId}" }) { idx, acc ->
                            val usageFraction = (acc.usagePct / 100.0).toFloat().coerceIn(0f, 1f)
                            val capGb = if (acc.capacityBytes > 0L) acc.capacityBytes / (1024.0 * 1024.0 * 1024.0) else (acc.usedGb + acc.freeGb)
                            val isHealthy = acc.status.equals("ok", ignoreCase = true)
                            BoooqdGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                tone = BoooqdGlassTone.CARD,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .boooqdStaggeredEntrance(idx),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = acc.label.ifBlank { acc.repo.ifBlank { "Slot #${acc.slot}" } },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (acc.repo.isNotBlank()) {
                                                Text(
                                                    text = acc.repo,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Switch(
                                            checked = acc.active,
                                            enabled = !isSavingHfAccount && acc.repo.isNotBlank(),
                                            onCheckedChange = { checked ->
                                                onSaveHfAccount(null, acc.repo, null, null, null, checked) {}
                                            },
                                        )
                                    }

                                    LinearProgressIndicator(
                                        progress = { usageFraction },
                                        modifier = Modifier.fillMaxWidth().height(6.dp),
                                        color = if (isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = String.format(
                                                Locale.US,
                                                "%.1f / %.1f GB (%.0f%%) • %d books",
                                                acc.usedGb,
                                                capGb,
                                                acc.usagePct,
                                                acc.bookCount,
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        if (acc.repo.isNotBlank()) {
                                            IconButton(
                                                onClick = {
                                                    editHfTarget = acc
                                                    editHfLabel = acc.label
                                                    editHfCapacity = if (capGb > 0.0) String.format(Locale.US, "%.0f", capGb) else ""
                                                    editHfUsed = String.format(Locale.US, "%.2f", acc.usedGb)
                                                },
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Edit,
                                                    contentDescription = if (isBn) "সম্পাদনা" else "Edit",
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }

                                    if (!acc.error.isNullOrBlank()) {
                                        Text(
                                            text = acc.error,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (isHealthy) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                            } else {
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                            },
                                        ) {
                                            Text(
                                                text = acc.status.uppercase(Locale.US),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isHealthy) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        if (acc.envVar.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = acc.envVar,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        } else if (acc.source.isNotBlank()) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = acc.source,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item(key = "admin_worker_health") {
                        BoooqdGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            tone = BoooqdGlassTone.CARD,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        Icons.Outlined.HealthAndSafety,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = if (isBn) "ব্যাকএন্ড হেলথ চেক (/health)" else "Worker Health (/health)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                OutlinedTextField(
                                    value = healthKeyInput,
                                    onValueChange = { healthKeyInput = it },
                                    label = { Text("X-Health-Key") },
                                    singleLine = true,
                                    visualTransformation = PasswordVisualTransformation(),
                                    colors = boooqdTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_health_key_input"),
                                )
                                Button(
                                    onClick = { onCheckWorkerHealth(healthKeyInput) },
                                    enabled = !isCheckingHealth && healthKeyInput.isNotBlank(),
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_check_health_button"),
                                ) {
                                    Text(
                                        if (isCheckingHealth) {
                                            if (isBn) "চেক করা হচ্ছে..." else "Checking..."
                                        } else {
                                            if (isBn) "সার্ভার স্ট্যাটাস দেখুন" else "Run Health Check"
                                        },
                                    )
                                }

                                workerHealth?.let { h ->
                                    Text(
                                        text = "${h.version.ifBlank { "PDFGate" }} • ${if (h.ok) "OK" else "DEGRADED"}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (h.ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val diagPills = listOf(
                                            "R2: ${if (h.r2) "ON" else "OFF"}",
                                            "R2 Books: ${if (h.r2Books) "ON" else "OFF"}",
                                            "KV: ${if (h.kv) "ON" else "OFF"}",
                                            "HF Keys: ${h.hfKeysConfigured}",
                                            "Turnstile: ${if (h.turnstile) "ON" else "OFF"}",
                                            "Fast RPC: ${if (h.fastRpc) "ON" else "OFF"}",
                                            "Token v2: ${if (h.tokenV2Encrypted) "ENC" else "RAW"}",
                                            "RL IP/User: ${if (h.rlIp) "✓" else "✗"}/${if (h.rlUser) "✓" else "✗"}",
                                        )
                                        diagPills.forEach { pill ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                            ) {
                                                Text(
                                                    text = pill,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }
                                    if (h.timestamp.isNotBlank()) {
                                        Text(
                                            text = h.timestamp,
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
        }
    }

    if (showAddHfDialog) {
        AlertDialog(
            onDismissRequest = { if (!isSavingHfAccount) showAddHfDialog = false },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "নতুন HF স্টোরেজ যোগ করুন" else "Add HF Storage Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hfTokenInput,
                        onValueChange = { hfTokenInput = it },
                        label = { Text(if (isBn) "HF Write Token (hf_...)" else "HF Write Token (hf_...)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("admin_hf_token_input"),
                    )
                    OutlinedTextField(
                        value = hfRepoInput,
                        onValueChange = { hfRepoInput = it },
                        label = { Text(if (isBn) "Repo (ঐচ্ছিক, অটো-ডিটেক্ট)" else "Repo (optional, auto-detected)") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = hfLabelInput,
                        onValueChange = { hfLabelInput = it },
                        label = { Text(if (isBn) "লেবেল (ঐচ্ছিক)" else "Label (optional)") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = hfCapacityInput,
                        onValueChange = { hfCapacityInput = it },
                        label = { Text(if (isBn) "ক্ষমতা GB (ঐচ্ছিক)" else "Capacity GB (optional)") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingHfAccount && hfTokenInput.isNotBlank(),
                    onClick = {
                        onSaveHfAccount(
                            hfTokenInput.trim(),
                            hfRepoInput.trim().ifBlank { null },
                            hfCapacityInput.trim().toDoubleOrNull(),
                            null,
                            hfLabelInput.trim().ifBlank { null },
                            true,
                        ) {
                            showAddHfDialog = false
                            hfTokenInput = ""
                            hfRepoInput = ""
                            hfLabelInput = ""
                            hfCapacityInput = ""
                        }
                    },
                    modifier = Modifier.testTag("admin_hf_save_button"),
                ) {
                    Text(if (isSavingHfAccount) (if (isBn) "সেভ হচ্ছে..." else "Saving...") else (if (isBn) "সেভ" else "Save"))
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingHfAccount, onClick = { showAddHfDialog = false }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    editHfTarget?.let { acc ->
        AlertDialog(
            onDismissRequest = { if (!isSavingHfAccount) editHfTarget = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "HF অ্যাকাউন্ট সম্পাদনা" else "Edit HF Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(acc.repo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = editHfLabel,
                        onValueChange = { editHfLabel = it },
                        label = { Text(if (isBn) "লেবেল" else "Label") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editHfCapacity,
                        onValueChange = { editHfCapacity = it },
                        label = { Text(if (isBn) "ক্ষমতা GB" else "Capacity GB") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = editHfUsed,
                        onValueChange = { editHfUsed = it },
                        label = { Text(if (isBn) "ব্যবহৃত GB" else "Used GB") },
                        singleLine = true,
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingHfAccount,
                    onClick = {
                        onSaveHfAccount(
                            null,
                            acc.repo,
                            editHfCapacity.trim().toDoubleOrNull(),
                            editHfUsed.trim().toDoubleOrNull(),
                            editHfLabel.trim().ifBlank { null },
                            acc.active,
                        ) {
                            editHfTarget = null
                        }
                    },
                ) {
                    Text(if (isBn) "আপডেট" else "Update")
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingHfAccount, onClick = { editHfTarget = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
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

    fulfillTargetRequest?.let { req ->
        val suggestions = remember(req.id, catalogBooks) {
            catalogBooks.filter {
                it.title.contains(req.title.take(8), ignoreCase = true) ||
                    it.author.contains(req.author.take(8), ignoreCase = true)
            }.take(3)
        }
        AlertDialog(
            onDismissRequest = { fulfillTargetRequest = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "অনুরোধ সম্পন্ন করুন" else "Fulfill Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(req.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = fulfillBookIdDraft,
                        onValueChange = { fulfillBookIdDraft = it },
                        label = { Text(if (isBn) "ম্যাচিং বইয়ের ID" else "Matching Book ID") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (suggestions.isNotEmpty()) {
                        suggestions.forEach { match ->
                            BoooqdFilterChip(
                                selected = fulfillBookIdDraft == match.id,
                                onClick = { fulfillBookIdDraft = match.id },
                                label = { Text(match.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (fulfillBookIdDraft.isNotBlank()) {
                            onFulfillRequest(req.id, fulfillBookIdDraft.trim())
                            fulfillTargetRequest = null
                        }
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "সম্পন্ন" else "Confirm")
                }
            },
            dismissButton = {
                TextButton(onClick = { fulfillTargetRequest = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }

    rejectTargetRequest?.let { req ->
        AlertDialog(
            onDismissRequest = { rejectTargetRequest = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "অনুরোধ বাতিল করুন" else "Reject Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(req.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = rejectRequestReasonDraft,
                        onValueChange = { rejectRequestReasonDraft = it },
                        label = { Text(if (isBn) "কারণ লিখুন" else "Reason") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectRequest(req.id, rejectRequestReasonDraft.ifBlank { "Unable to source" })
                        rejectTargetRequest = null
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "বাতিল নিশ্চিত করুন" else "Reject")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTargetRequest = null }) {
                    Text(if (isBn) "বন্ধ করুন" else "Cancel")
                }
            },
        )
    }

    banTargetUser?.let { target ->
        AlertDialog(
            onDismissRequest = { banTargetUser = null },
            containerColor = glass.sheetBg,
            title = { Text(if (isBn) "পাঠককে ব্যান করুন?" else "Ban Reader?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(target.displayName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = banReasonDraft,
                        onValueChange = { banReasonDraft = it },
                        label = { Text(if (isBn) "কারণ (ঐচ্ছিক)" else "Reason (optional)") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        colors = boooqdTextFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onBanUser(target.id, banReasonDraft.trim().ifBlank { null })
                        banTargetUser = null
                    },
                    shape = CircleShape,
                ) {
                    Text(if (isBn) "ব্যান করুন" else "Ban User")
                }
            },
            dismissButton = {
                TextButton(onClick = { banTargetUser = null }) {
                    Text(if (isBn) "বাতিল" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun AdminSubTabChip(
    selected: Boolean,
    label: String,
    count: Int,
    useBnDigits: Boolean,
    onClick: () -> Unit,
    tag: String,
) {
    BoooqdFilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(label)
                RollingNumberText(
                    text = Formatters.number(count, useBnDigits),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        modifier = Modifier.testTag(tag),
    )
}

@Composable
private fun AdminEmptyCard(text: String) {
    BoooqdGlassSurface(
        shape = RoundedCornerShape(18.dp),
        tone = BoooqdGlassTone.CARD,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        )
    }
}

@Composable
private fun AdminStatMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        RollingNumberText(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
