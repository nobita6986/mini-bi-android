package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.data.AppActor
import com.example.data.CrmAccess
import com.example.data.CrmCareCycleDetail
import com.example.data.CrmCatalogs
import com.example.data.CrmContract
import com.example.data.CrmInboxAttachmentMeta
import com.example.data.CrmInboxContract
import com.example.data.CrmInboxConversationSummary
import com.example.data.CrmInboxConversationsFilter
import com.example.data.CrmInboxConversationsPage
import com.example.data.CrmInboxMessageItem
import com.example.data.CrmInboxQuickReplySnippet
import com.example.data.CrmInboxThreadContact
import com.example.data.CrmInboxThreadCycle
import com.example.data.CrmInboxThreadDetail
import com.example.data.CrmInboxWindowKind
import com.example.data.CrmInboxWindowStatus
import com.example.data.CrmInboxZnsInviteInput
import com.example.data.CrmPushRuntimeBridge
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpSoftTonalButton
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpTonalChip
import com.example.ui.components.HrpTonalToggleRow
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import java.util.Locale

private fun channelBadgeColors(channelKind: String?): Pair<Color, Color> =
    when (channelKind?.trim()?.uppercase(Locale.ROOT)) {
        "FACEBOOK_PAGE", "FACEBOOK" -> Color(0xFFEEF2FF) to Color(0xFF4338CA)
        else -> Color(0xFFE0F2FE) to Color(0xFF0369A1)
    }

@Composable
fun CrmInboxWorkspaceContent(
    modifier: Modifier = Modifier,
    actor: AppActor,
    access: CrmAccess,
    catalogs: CrmCatalogs,
    viewModel: MiniBiViewModel
) {
    if (actor.isPartner || !access.canAccess || !access.canOperateLeads || access.isPureBodViewer) {
        return
    }
    val activeConversationId by viewModel.crmInboxActiveConversationId.collectAsStateWithLifecycle()
    val filter by viewModel.crmInboxFilter.collectAsStateWithLifecycle()
    val page by viewModel.crmInboxPage.collectAsStateWithLifecycle()
    val loading by viewModel.crmInboxLoading.collectAsStateWithLifecycle()
    val error by viewModel.crmInboxError.collectAsStateWithLifecycle()
    val thread by viewModel.crmInboxActiveThread.collectAsStateWithLifecycle()
    val threadLoading by viewModel.crmInboxThreadLoading.collectAsStateWithLifecycle()
    val threadError by viewModel.crmInboxThreadError.collectAsStateWithLifecycle()
    val sendingMessage by viewModel.crmInboxSendingMessage.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.crmMutationBusy.collectAsStateWithLifecycle()
    val windowExpiredAlert by viewModel.crmInboxWindowExpiredAlert.collectAsStateWithLifecycle()
    val protectedReassignBanner by viewModel.crmInboxProtectedReassignBanner.collectAsStateWithLifecycle()
    val quickReplies by viewModel.crmInboxQuickReplies.collectAsStateWithLifecycle()

    val currentConvId = activeConversationId
    if (!currentConvId.isNullOrBlank()) {
        CrmInboxThreadPane(
            modifier = modifier,
            conversationId = currentConvId,
            access = access,
            catalogs = catalogs,
            thread = thread,
            loading = threadLoading,
            error = threadError,
            sendingMessage = sendingMessage,
            mutationBusy = mutationBusy,
            windowExpiredAlert = windowExpiredAlert,
            protectedReassignBanner = protectedReassignBanner,
            quickReplies = quickReplies,
            viewModel = viewModel
        )
    } else {
        CrmInboxConversationsListPane(
            modifier = modifier,
            access = access,
            catalogs = catalogs,
            filter = filter,
            page = page,
            loading = loading,
            error = error,
            mutationBusy = mutationBusy,
            protectedReassignBanner = protectedReassignBanner,
            viewModel = viewModel
        )
    }
}

private fun countActiveInboxFilters(
    filter: CrmInboxConversationsFilter,
    canManageCrm: Boolean
): Int {
    var count = 0
    if (!filter.channelKind.isNullOrBlank()) count += 1
    if (filter.onlySlaBreached) count += 1
    if (canManageCrm && !filter.assignedAppUserId.isNullOrBlank()) count += 1
    return count
}

@Composable
private fun CrmInboxConversationsListPane(
    modifier: Modifier,
    access: CrmAccess,
    catalogs: CrmCatalogs,
    filter: CrmInboxConversationsFilter,
    page: CrmInboxConversationsPage?,
    loading: Boolean,
    error: String?,
    mutationBusy: Boolean,
    protectedReassignBanner: String?,
    viewModel: MiniBiViewModel
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val readWatermarks by viewModel.crmInboxReadWatermarks.collectAsStateWithLifecycle()
    var searchDraft by remember(filter.search) { mutableStateOf(filter.search) }
    var filterSheetOpen by remember { mutableStateOf(false) }

    // Lifecycle-safe 6s foreground polling ONLY while composed AND RESUMED (`0` background battery drain!)
    DisposableEffect(lifecycleOwner, access.canOperateLeads) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            viewModel.startCrmInboxListForegroundPolling()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startCrmInboxListForegroundPolling()
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> {
                    viewModel.stopCrmInboxListForegroundPolling()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopCrmInboxListForegroundPolling()
        }
    }

    val roleTabs = remember(access.canManageCrm) {
        CrmInboxContract.getInboxTabsForRole(access.canManageCrm)
    }
    val activeFilterCount = remember(filter, access.canManageCrm) {
        countActiveInboxFilters(filter, access.canManageCrm)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("crm_inbox_lazy_column"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!protectedReassignBanner.isNullOrBlank()) {
            item(key = "crm_inbox_protected_banner") {
                CrmInboxProtectedReassignAlert(
                    message = protectedReassignBanner,
                    onDismiss = { viewModel.dismissCrmInboxProtectedReassignBanner() },
                    testTag = "crm_inbox_protected_reassign_banner"
                )
            }
        }

        // Row 1: Single unified tonal Search bar + Filter button (with active badge) + Refresh
        item(key = "crm_inbox_unified_bar") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SemanticColors.ChipNeutralBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 46.dp)
                    .testTag("crm_inbox_unified_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Tìm kiếm hội thoại",
                        tint = SemanticColors.TextMuted,
                        modifier = Modifier
                            .size(19.dp)
                            .clickable {
                                viewModel.updateCrmInboxFilter {
                                    it.copy(search = searchDraft, page = 1)
                                }
                            }
                    )
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (searchDraft.isEmpty()) {
                            Text(
                                text = "Tìm khách hàng, SĐT, tin nhắn…",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = SemanticColors.TextMuted
                            )
                        }
                        BasicTextField(
                            value = searchDraft,
                            onValueChange = { next ->
                                searchDraft = CrmInboxContract.sanitizeSingleLineSearch(next)
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    viewModel.updateCrmInboxFilter {
                                        it.copy(search = searchDraft, page = 1)
                                    }
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                                .testTag("crm_inbox_search_input")
                        )
                    }
                    if (searchDraft.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchDraft = ""
                                if (filter.search.isNotEmpty()) {
                                    viewModel.updateCrmInboxFilter { it.copy(search = "", page = 1) }
                                }
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa tìm kiếm",
                                tint = SemanticColors.TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .height(22.dp)
                            .background(SemanticColors.HairlineDivider)
                    )
                    Row(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { filterSheetOpen = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("crm_inbox_filter_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Bộ lọc hộp thư",
                            tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        if (activeFilterCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEA580C))
                                    .testTag("crm_inbox_active_filter_badge"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = activeFilterCount.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = { viewModel.loadCrmInboxConversations(silent = false) },
                        enabled = !loading,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("crm_inbox_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới hộp thư",
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Row 2: Slim horizontal tonal bucket chip row (strictly 1 tab for CRM_AGENT, 4 tabs + Nhận tiếp theo for Manager)
        item(key = "crm_inbox_bucket_chips") {
            val counts = page?.bucketCounts
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_inbox_bucket_row")
            ) {
                items(roleTabs, key = { it.bucket }) { tab ->
                    val selected = filter.bucket == tab.bucket
                    val count = counts?.let { CrmInboxContract.countForBucket(tab.bucket, it) } ?: 0
                    Surface(
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else SemanticColors.ChipNeutralBg,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .clickable {
                                viewModel.updateCrmInboxFilter { cur ->
                                    cur.copy(bucket = tab.bucket, page = 1)
                                }
                            }
                            .testTag("crm_inbox_bucket_chip_${tab.bucket}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextPrimary,
                                maxLines = 1
                            )
                            if (count > 0) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                if (access.canManageCrm) {
                    item(key = "crm_inbox_manager_claim_next") {
                        HrpSoftTonalButton(
                            label = "Nhận tiếp theo",
                            enabled = !mutationBusy,
                            containerColor = SemanticColors.InfoBg,
                            contentColor = SemanticColors.InfoText,
                            minHeight = 38.dp,
                            cornerRadius = 999.dp,
                            onClick = { viewModel.claimNextCrmInboxConversation() },
                            testTag = "crm_inbox_claim_next_button"
                        )
                    }
                }
            }
        }

        if (activeFilterCount > 0) {
            item(key = "crm_inbox_active_filter_strip") {
                val summaryParts = buildList {
                    filter.channelKind?.let { add(CrmInboxContract.channelBadgeLabelVi(it)) }
                    if (filter.onlySlaBreached) add("Quá hạn 10 phút")
                    if (access.canManageCrm && !filter.assignedAppUserId.isNullOrBlank()) {
                        val staffName = catalogs.crmAssignees.firstOrNull { it.appUserId == filter.assignedAppUserId }?.displayName
                            ?: "Nhân viên đã chọn"
                        add(staffName)
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("crm_inbox_active_filter_strip"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summaryParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = SemanticColors.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Xóa lọc",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable {
                                viewModel.updateCrmInboxFilter { cur ->
                                    cur.copy(
                                        channelKind = null,
                                        onlySlaBreached = false,
                                        assignedAppUserId = null,
                                        page = 1
                                    )
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("crm_inbox_clear_filters_button")
                    )
                }
            }
        }

        when {
            loading && page == null -> {
                items(3) { idx ->
                    HrpSkeletonCard(lineCount = 2, showAvatar = true, modifier = Modifier.testTag("crm_inbox_skeleton_$idx"))
                }
            }
            !error.isNullOrBlank() && page == null -> {
                item(key = "crm_inbox_error_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(16.dp)
                            .testTag("crm_inbox_error_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SemanticColors.ErrorText
                        )
                        HrpSoftTonalButton(
                            label = "Thử lại",
                            minHeight = 42.dp,
                            onClick = { viewModel.loadCrmInboxConversations(silent = false) },
                            testTag = "crm_inbox_retry_button"
                        )
                    }
                }
            }
            page != null && page.items.isEmpty() -> {
                item(key = "crm_inbox_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(20.dp)
                            .testTag("crm_inbox_empty_card"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Chưa có hội thoại nào trong mục này",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = "Tin nhắn mới từ Zalo OA và Fanpage sẽ hiển thị tự động tại đây.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            page != null -> {
                items(page.items, key = { it.conversationId }) { conv ->
                    val effectiveUnread = CrmInboxContract.effectiveUnreadCount(conv, readWatermarks)
                    CrmInboxConversationCard(
                        conv = conv,
                        effectiveUnreadCount = effectiveUnread,
                        showAssignee = access.canManageCrm,
                        onClick = { viewModel.openCrmInboxThread(conv.conversationId) }
                    )
                }
                if (page.pagination.totalPages > 1) {
                    item(key = "crm_inbox_pagination_row") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                enabled = !loading && page.pagination.page > 1,
                                onClick = {
                                    viewModel.updateCrmInboxFilter { it.copy(page = (page.pagination.page - 1).coerceAtLeast(1)) }
                                },
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) { Text("Trang trước") }
                            Text(
                                text = "Trang ${page.pagination.page}/${page.pagination.totalPages}",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = SemanticColors.TextMuted
                            )
                            OutlinedButton(
                                enabled = !loading && page.pagination.page < page.pagination.totalPages,
                                onClick = {
                                    viewModel.updateCrmInboxFilter { it.copy(page = page.pagination.page + 1) }
                                },
                                modifier = Modifier.heightIn(min = 40.dp)
                            ) { Text("Trang sau") }
                        }
                    }
                }
            }
        }
    }

    if (filterSheetOpen) {
        CrmInboxFilterBottomSheet(
            access = access,
            catalogs = catalogs,
            current = filter,
            onApply = { channelKind, onlySla, assignedUserId, bucketOverride ->
                viewModel.updateCrmInboxFilter { cur ->
                    cur.copy(
                        bucket = bucketOverride ?: cur.bucket,
                        channelKind = channelKind,
                        onlySlaBreached = onlySla,
                        assignedAppUserId = if (access.canManageCrm) assignedUserId else null,
                        page = 1
                    )
                }
                filterSheetOpen = false
            },
            onDismiss = { filterSheetOpen = false }
        )
    }
}

@Composable
private fun CrmInboxConversationCard(
    conv: CrmInboxConversationSummary,
    effectiveUnreadCount: Int,
    showAssignee: Boolean,
    onClick: () -> Unit
) {
    val (chBg, chFg) = remember(conv.channelKind) { channelBadgeColors(conv.channelKind) }
    val channelLabel = remember(conv.channelKind) { CrmInboxContract.channelBadgeLabelVi(conv.channelKind) }
    val formattedTime = remember(conv.lastMessageAt) { CrmInboxContract.formatTimestampHcmVi(conv.lastMessageAt) }
    val hasUnread = effectiveUnreadCount > 0
    val cardBorderColor = when {
        conv.slaBreached -> SemanticColors.WarningLight.copy(alpha = 0.55f)
        hasUnread -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        else -> null
    }
    val cardContainerColor = if (conv.slaBreached) SemanticColors.WarningBg.copy(alpha = 0.25f) else null

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .hrpCardSurface(
                containerColor = cardContainerColor,
                borderColor = cardBorderColor
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag("crm_inbox_conv_card_${conv.conversationId}"),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        HrpInitialsAvatar(
            fullName = conv.customerDisplayName,
            size = 42.dp,
            cornerRadius = 13.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conv.customerDisplayName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (formattedTime.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = if (conv.slaBreached) SemanticColors.ErrorText else SemanticColors.TextMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = conv.lastMessagePreview?.takeIf { it.isNotBlank() } ?: "Chưa có tin nhắn",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasUnread) SemanticColors.TextPrimary else SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (hasUnread) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("crm_inbox_unread_${conv.conversationId}")
                    ) {
                        Text(
                            text = effectiveUnreadCount.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp).tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HrpStatusBadge(
                    text = channelLabel,
                    containerColor = chBg,
                    contentColor = chFg
                )
                HrpStatusBadge(
                    text = if (conv.botPaused || conv.humanActive) "Bot tạm dừng" else "Bot trực",
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary
                )
                if (conv.slaBreached) {
                    HrpStatusBadge(
                        text = "Quá hạn > 10p",
                        containerColor = SemanticColors.ErrorBg,
                        contentColor = SemanticColors.ErrorText,
                        modifier = Modifier.testTag("crm_inbox_sla_badge_${conv.conversationId}")
                    )
                }
                if (showAssignee && !conv.assignedDisplayName.isNullOrBlank()) {
                    Text(
                        text = "· ${conv.assignedDisplayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CrmInboxFilterBottomSheet(
    access: CrmAccess,
    catalogs: CrmCatalogs,
    current: CrmInboxConversationsFilter,
    onApply: (channelKind: String?, onlySlaBreached: Boolean, assignedAppUserId: String?, bucketOverride: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var channelKind by remember(current.channelKind) { mutableStateOf(current.channelKind) }
    var onlySla by remember(current.onlySlaBreached) { mutableStateOf(current.onlySlaBreached) }
    var assignedUserId by remember(current.assignedAppUserId) { mutableStateOf(current.assignedAppUserId) }
    var managerAllBucket by remember(current.bucket) { mutableStateOf(current.bucket == "ALL") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .testTag("crm_inbox_filter_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Bộ lọc hộp thư đa kênh",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "Kênh kết nối",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    null to "Tất cả kênh",
                    "ZALO_OA" to "Zalo OA",
                    "FACEBOOK_PAGE" to "Fanpage"
                ).forEach { (kind, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = channelKind == kind,
                        showSelectedCheck = true,
                        onClick = { channelKind = kind },
                        testTag = "crm_inbox_filter_channel_${kind ?: "ALL"}"
                    )
                }
            }

            HrpTonalToggleRow(
                label = "Quá hạn 10 phút",
                checked = onlySla,
                onCheckedChange = { onlySla = it },
                checkedTrackColor = SemanticColors.WarningLight,
                testTag = "crm_inbox_filter_sla_toggle"
            )

            if (access.canManageCrm) {
                HrpTonalToggleRow(
                    label = "Xem gộp tất cả phân nhóm hội thoại",
                    checked = managerAllBucket,
                    onCheckedChange = { managerAllBucket = it },
                    testTag = "crm_inbox_filter_all_bucket_toggle"
                )

                if (catalogs.crmAssignees.isNotEmpty()) {
                    Text(
                        text = "Nhân viên tư vấn",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextSecondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HrpTonalChip(
                            label = "Tất cả nhân viên",
                            selected = assignedUserId == null,
                            showSelectedCheck = true,
                            onClick = { assignedUserId = null },
                            testTag = "crm_inbox_filter_staff_ALL"
                        )
                        catalogs.crmAssignees.take(25).forEach { staff ->
                            HrpTonalChip(
                                label = staff.displayName,
                                selected = assignedUserId == staff.appUserId,
                                showSelectedCheck = true,
                                onClick = { assignedUserId = staff.appUserId },
                                testTag = "crm_inbox_filter_staff_${staff.appUserId}"
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        onApply(
                            null,
                            false,
                            null,
                            if (access.canManageCrm) CrmInboxContract.defaultBucketForRole(true) else null
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                ) {
                    Text("Đặt lại")
                }
                Button(
                    onClick = {
                        val bucketOverride = when {
                            !access.canManageCrm -> null
                            managerAllBucket -> "ALL"
                            current.bucket == "ALL" -> CrmInboxContract.defaultBucketForRole(true)
                            else -> null
                        }
                        onApply(channelKind, onlySla, assignedUserId, bucketOverride)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("crm_inbox_filter_apply_button")
                ) {
                    Text("Áp dụng", fontWeight = FontWeight.SemiBold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun CrmInboxThreadPane(
    modifier: Modifier,
    conversationId: String,
    access: CrmAccess,
    catalogs: CrmCatalogs,
    thread: CrmInboxThreadDetail?,
    loading: Boolean,
    error: String?,
    sendingMessage: Boolean,
    mutationBusy: Boolean,
    windowExpiredAlert: String?,
    protectedReassignBanner: String?,
    quickReplies: List<CrmInboxQuickReplySnippet>,
    viewModel: MiniBiViewModel,
    onBackClick: () -> Unit = { viewModel.closeCrmInboxThread() },
    onOpenFullAppClick: (() -> Unit)? = null,
    onOpenLead360ClickOverride: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val foregroundOwnerToken = remember(conversationId) { "thread_pane_${java.util.UUID.randomUUID()}" }

    BackHandler { onBackClick() }

    // Lifecycle-safe 4.5s foreground polling ONLY while thread is composed AND RESUMED (`0` background battery drain!)
    DisposableEffect(lifecycleOwner, conversationId) {
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            CrmPushRuntimeBridge.registerForegroundConversation(foregroundOwnerToken, conversationId)
            viewModel.startCrmInboxThreadForegroundPolling(conversationId)
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    CrmPushRuntimeBridge.registerForegroundConversation(foregroundOwnerToken, conversationId)
                    viewModel.startCrmInboxThreadForegroundPolling(conversationId)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> {
                    CrmPushRuntimeBridge.unregisterForegroundConversation(foregroundOwnerToken)
                    viewModel.stopCrmInboxThreadForegroundPolling()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            CrmPushRuntimeBridge.unregisterForegroundConversation(foregroundOwnerToken)
            viewModel.stopCrmInboxThreadForegroundPolling()
        }
    }

    var composerDraft by remember(conversationId) { mutableStateOf("") }
    var manualQuickReplyOpen by remember(conversationId) { mutableStateOf(false) }
    var headerMenuExpanded by remember(conversationId) { mutableStateOf(false) }
    var staffPickerMode by remember(conversationId) { mutableStateOf<String?>(null) } // "ASSIGN" | "REASSIGN"
    var attachPhoneDialogOpen by remember(conversationId) { mutableStateOf(false) }
    var znsDialogOpen by remember(conversationId) { mutableStateOf(false) }

    val listState = rememberLazyListState()
    var lastMessageCount by remember(conversationId) { mutableIntStateOf(0) }
    var pendingForceBottomScroll by remember(conversationId) { mutableStateOf(true) }

    val isNearBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= (total - 2).coerceAtLeast(0)
            }
        }
    }

    val messages = thread?.messages.orEmpty()
    LaunchedEffect(conversationId, messages.size, messages.lastOrNull()?.messageId) {
        if (messages.isNotEmpty()) {
            val shouldScroll = pendingForceBottomScroll || (messages.size > lastMessageCount && isNearBottom)
            lastMessageCount = messages.size
            if (shouldScroll) {
                pendingForceBottomScroll = false
                runCatching { listState.scrollToItem(messages.lastIndex) }
            }
        }
    }

    val customerName = thread?.contact?.fullName?.takeIf { it.isNotBlank() }
        ?: thread?.conversation?.customerDisplayName
        ?: "Hội thoại khách hàng"
    val channelKind = thread?.conversation?.channelKind ?: "ZALO_OA"
    val (chBg, chFg) = channelBadgeColors(channelKind)
    val channelLabel = CrmInboxContract.channelBadgeLabelVi(channelKind)
    val primaryPhone = thread?.let(CrmInboxContract::resolveThreadPrimaryPhone)
    val canDial = thread != null && CrmInboxContract.canDialThreadPhone(thread, access.isPureBodViewer)
    val careCycleId = thread?.cycle?.careCycleId ?: thread?.conversation?.careCycleId

    val windowStatus = remember(thread, windowExpiredAlert) {
        when {
            !windowExpiredAlert.isNullOrBlank() -> CrmInboxWindowStatus(
                kind = CrmInboxWindowKind.WINDOW_EXPIRED,
                primaryText = windowExpiredAlert,
                secondaryText = null,
                canSendMessage = false,
                offerZnsInvite = true
            )
            thread != null -> CrmInboxContract.resolveInboxWindowStatus(thread)
            else -> null
        }
    }

    val requiresSec03ManagerClaim = thread != null &&
        CrmInboxContract.requiresManagerAssignmentBeforeSend(thread, access.canManageCrm)
    val isAssignedAndUnmasked = thread != null && CrmInboxContract.isThreadAssignedAndUnmasked(thread)
    val canComposeAndSend = windowStatus?.canSendMessage == true && isAssignedAndUnmasked && !sendingMessage
    val canSendZns = thread != null && CrmInboxContract.canSendZnsInvite(thread)
    val canManualAttachPhone = thread?.conversation != null &&
        !thread.conversation.hasPhone &&
        (access.canManageCrm || isAssignedAndUnmasked)

    val trailingSlashQuery = remember(composerDraft) {
        CrmInboxContract.extractTrailingSlashCommand(composerDraft)
    }
    val showQuickReplyTray = canComposeAndSend && (trailingSlashQuery != null || manualQuickReplyOpen)
    val preferredProjectId = thread?.cycle?.targetProjectId ?: thread?.contact?.desiredProjectId
    val filteredQuickReplies = remember(quickReplies, preferredProjectId, trailingSlashQuery) {
        CrmInboxContract.filterAndPrioritizeQuickReplies(
            allSnippets = quickReplies,
            preferredProjectId = preferredProjectId,
            slashQuery = trailingSlashQuery
        )
    }

    LaunchedEffect(showQuickReplyTray) {
        if (showQuickReplyTray) {
            viewModel.loadCrmInboxQuickRepliesIfNeeded()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("crm_inbox_thread_pane")
    ) {
        // 1. Thread Header
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 0.5.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .size(42.dp)
                        .testTag("crm_inbox_thread_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại danh sách hội thoại"
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = customerName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        HrpStatusBadge(
                            text = channelLabel,
                            containerColor = chBg,
                            contentColor = chFg
                        )
                    }
                    Text(
                        text = buildString {
                            append(primaryPhone ?: "Chưa gắn SĐT")
                            thread?.cycle?.assignedDisplayName?.takeIf { it.isNotBlank() }?.let {
                                append(" · Tư vấn: $it")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canDial && !primaryPhone.isNullOrBlank()) {
                    IconButton(
                        onClick = {
                            if (!careCycleId.isNullOrBlank()) {
                                launchCrmDialer(
                                    context = context,
                                    viewModel = viewModel,
                                    careCycleId = careCycleId,
                                    leadName = customerName,
                                    rawPhone = primaryPhone,
                                    phoneMasked = thread?.phoneMasked == true,
                                    expectedVersion = thread?.cycle?.version ?: 1
                                )
                            } else {
                                val digits = CrmContract.sanitizeDialDigits(primaryPhone)
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_DIAL, Uri.parse("tel:$digits"))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("crm_inbox_thread_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = "Gọi khách hàng",
                            tint = Color(0xFF047857)
                        )
                    }
                }

                if (onOpenFullAppClick != null) {
                    IconButton(
                        onClick = onOpenFullAppClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("crm_bubble_open_full_app_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Mở ứng dụng đầy đủ",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (canManualAttachPhone || canSendZns || (access.canManageCrm && thread?.cycle?.queueState == "ASSIGNED")) {
                    Box {
                        IconButton(
                            onClick = { headerMenuExpanded = true },
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("crm_inbox_thread_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = "Tùy chọn hội thoại"
                            )
                        }
                        DropdownMenu(
                            expanded = headerMenuExpanded,
                            onDismissRequest = { headerMenuExpanded = false }
                        ) {
                            if (canManualAttachPhone) {
                                DropdownMenuItem(
                                    text = { Text("Gắn SĐT") },
                                    leadingIcon = {
                                        Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        headerMenuExpanded = false
                                        attachPhoneDialogOpen = true
                                    },
                                    modifier = Modifier.testTag("crm_inbox_manual_attach_phone_button")
                                )
                            }
                            if (canSendZns) {
                                DropdownMenuItem(
                                    text = { Text("Gửi lời mời ZNS") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        headerMenuExpanded = false
                                        znsDialogOpen = true
                                    },
                                    modifier = Modifier.testTag("crm_inbox_header_zns_button")
                                )
                            }
                            if (access.canManageCrm && thread?.cycle?.queueState == "ASSIGNED") {
                                DropdownMenuItem(
                                    text = { Text("Giao nhân viên khác") },
                                    leadingIcon = {
                                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        headerMenuExpanded = false
                                        viewModel.loadCrmCatalogsIfNeeded()
                                        staffPickerMode = "REASSIGN"
                                    },
                                    modifier = Modifier.testTag("crm_inbox_header_reassign_button")
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)

        // 2. Protected-owner reassignment banner (if triggered in-thread)
        if (!protectedReassignBanner.isNullOrBlank()) {
            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                CrmInboxProtectedReassignAlert(
                    message = protectedReassignBanner,
                    onDismiss = { viewModel.dismissCrmInboxProtectedReassignBanner() },
                    testTag = "crm_inbox_thread_protected_banner"
                )
            }
        }

        // 3. Slim 1-line edge-to-edge Window Status strip + compact "Hồ sơ 360°" pill
        windowStatus?.let { status ->
            CrmInboxWindowStatusBanner(
                status = status,
                slaBreached = thread?.slaBreached == true,
                showZnsCta = status.offerZnsInvite && canSendZns,
                onSendZnsClick = { znsDialogOpen = true },
                onOpenLead360Click = if (!careCycleId.isNullOrBlank()) {
                    {
                        if (onOpenLead360ClickOverride != null) {
                            onOpenLead360ClickOverride(careCycleId)
                        } else {
                            viewModel.openCrmLeadDetail(careCycleId)
                        }
                    }
                } else null,
                edgeToEdge = true
            )
        }

        // 4. Body: Loading / Error / Messages LazyColumn
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                loading && thread == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                    }
                }
                !error.isNullOrBlank() && thread == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                            .hrpCardSurface()
                            .padding(16.dp)
                            .testTag("crm_inbox_thread_error_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = SemanticColors.ErrorText
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HrpSoftTonalButton(
                                label = "Thử lại",
                                minHeight = 40.dp,
                                onClick = { viewModel.loadCrmInboxThread(conversationId, silent = false) },
                                testTag = "crm_inbox_thread_retry_button"
                            )
                            TextButton(onClick = onBackClick) {
                                Text("Quay lại")
                            }
                        }
                    }
                }
                thread != null -> {
                    if (messages.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Chưa có tin nhắn nào trong hội thoại này.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("crm_inbox_messages_list"),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(messages, key = { it.messageId }) { msg ->
                                val showAttachChip = CrmInboxContract.canOfferExtractedPhoneAttach(
                                    thread = thread,
                                    message = msg,
                                    canManageCrm = access.canManageCrm
                                )
                                CrmInboxMessageBubble(
                                    message = msg,
                                    showExtractedPhoneChip = showAttachChip,
                                    mutationBusy = mutationBusy,
                                    onAttachExtractedPhone = { phone ->
                                        viewModel.attachPhoneToCrmInboxConversation(
                                            conversationId = conversationId,
                                            rawPhone = phone,
                                            isSharedPhone = false
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. SEC-03 Manager Unassigned Guard Action Bar (right above disabled composer!)
        if (requiresSec03ManagerClaim) {
            Surface(
                color = SemanticColors.WarningBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_inbox_sec03_guard_bar")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Nhận hoặc giao phụ trách hội thoại để bắt đầu gửi tin nhắn",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.WarningText
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            enabled = !mutationBusy,
                            onClick = {
                                viewModel.assignCrmInboxConversation(
                                    conversationId = conversationId,
                                    action = "CLAIM"
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("crm_inbox_sec03_claim_button")
                        ) {
                            Text("Nhận tư vấn ngay", fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            enabled = !mutationBusy,
                            onClick = {
                                viewModel.loadCrmCatalogsIfNeeded()
                                staffPickerMode = "ASSIGN"
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 42.dp)
                                .testTag("crm_inbox_sec03_assign_button")
                        ) {
                            Text("Giao nhân viên", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 6. `/` Quick Replies Tray
        if (showQuickReplyTray && filteredQuickReplies.isNotEmpty()) {
            Surface(
                color = SemanticColors.SurfaceSubtle,
                border = BorderStroke(0.5.dp, SemanticColors.HairlineDivider),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .testTag("crm_inbox_quick_replies_tray")
            ) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(filteredQuickReplies, key = { it.quickReplyId }) { snippet ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable {
                                    composerDraft = CrmInboxContract.replaceTrailingSlashCommand(
                                        currentText = composerDraft,
                                        snippetBody = snippet.body
                                    )
                                    manualQuickReplyOpen = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .testTag("crm_inbox_qr_item_${snippet.quickReplyId}"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HrpStatusBadge(
                                text = "/${snippet.shortcut}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                val metaHeader = listOfNotNull(
                                    snippet.projectName?.takeIf { it.isNotBlank() },
                                    snippet.title.takeIf { it.isNotBlank() && !it.equals(snippet.shortcut, ignoreCase = true) }
                                ).joinToString(" · ")
                                if (metaHeader.isNotBlank()) {
                                    Text(
                                        text = metaHeader,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = snippet.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Composer Bar
        HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("crm_inbox_composer_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    enabled = canComposeAndSend,
                    onClick = {
                        manualQuickReplyOpen = !manualQuickReplyOpen
                        if (manualQuickReplyOpen) {
                            viewModel.loadCrmInboxQuickRepliesIfNeeded()
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("crm_inbox_quick_reply_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = "Mẫu câu trả lời nhanh (/)",
                        tint = if (showQuickReplyTray) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (canComposeAndSend) SemanticColors.ChipNeutralBg else SemanticColors.SurfaceSubtle,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp, max = 120.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (composerDraft.isEmpty()) {
                            Text(
                                text = when {
                                    requiresSec03ManagerClaim -> "Nhận hoặc giao hội thoại để trả lời…"
                                    windowStatus?.canSendMessage == false -> "Cửa sổ chat đã đóng…"
                                    !isAssignedAndUnmasked -> "Hội thoại chưa được giao cho bạn…"
                                    else -> "Nhập tin nhắn hoặc gõ / để chèn mẫu nhanh…"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SemanticColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = composerDraft,
                            onValueChange = { next ->
                                if (next.length <= CrmInboxContract.MAX_MESSAGE_BODY_CHARS) {
                                    composerDraft = next
                                }
                            },
                            enabled = canComposeAndSend,
                            maxLines = 5,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("crm_inbox_composer_input")
                        )
                    }
                }

                val hasSendableBody = CrmInboxContract.sanitizeMessageBody(composerDraft).isNotEmpty()
                IconButton(
                    enabled = canComposeAndSend && hasSendableBody,
                    onClick = {
                        val toSend = composerDraft
                        pendingForceBottomScroll = true
                        viewModel.sendCrmInboxMessage(
                            conversationId = conversationId,
                            bodyText = toSend
                        ) {
                            composerDraft = ""
                            manualQuickReplyOpen = false
                        }
                    },
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (canComposeAndSend && hasSendableBody) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                SemanticColors.ChipNeutralBg
                            }
                        )
                        .testTag("crm_inbox_send_button")
                ) {
                    if (sendingMessage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Gửi tin nhắn",
                            tint = if (canComposeAndSend && hasSendableBody) Color.White else SemanticColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }

    staffPickerMode?.let { mode ->
        CrmInboxAssignStaffDialog(
            mode = mode,
            assignees = catalogs.crmAssignees,
            busy = mutationBusy,
            onSelectStaff = { targetUserId ->
                viewModel.assignCrmInboxConversation(
                    conversationId = conversationId,
                    action = mode,
                    targetAppUserId = targetUserId
                ) {
                    staffPickerMode = null
                }
            },
            onDismiss = { staffPickerMode = null }
        )
    }

    if (attachPhoneDialogOpen) {
        CrmInboxAttachPhoneDialog(
            busy = mutationBusy,
            onSubmit = { phone, isShared ->
                viewModel.attachPhoneToCrmInboxConversation(
                    conversationId = conversationId,
                    rawPhone = phone,
                    isSharedPhone = isShared
                ) {
                    attachPhoneDialogOpen = false
                }
            },
            onDismiss = { attachPhoneDialogOpen = false }
        )
    }

    if (znsDialogOpen && thread != null) {
        val authorizedPhones = remember(thread) { CrmInboxContract.resolveAuthorizedZnsPhones(thread) }
        val zaloChannelAccountId = thread.conversation
            ?.takeIf { it.channelKind == "ZALO_OA" }
            ?.channelAccountId
        CrmInboxZnsInviteDialog(
            customerName = customerName,
            authorizedPhones = authorizedPhones,
            busy = mutationBusy,
            onConfirm = { phone ->
                viewModel.sendCrmInboxZnsInvite(
                    input = CrmInboxZnsInviteInput(
                        careCycleId = careCycleId,
                        contactId = thread.contact?.contactId ?: thread.conversation?.contactId,
                        channelAccountId = zaloChannelAccountId,
                        phone = phone
                    )
                ) {
                    znsDialogOpen = false
                }
            },
            onDismiss = { znsDialogOpen = false }
        )
    }
}

@Composable
internal fun CrmInboxWindowStatusBanner(
    status: CrmInboxWindowStatus,
    slaBreached: Boolean,
    showZnsCta: Boolean,
    onSendZnsClick: () -> Unit,
    onOpenLead360Click: (() -> Unit)? = null,
    edgeToEdge: Boolean = true,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (status.kind) {
        CrmInboxWindowKind.NO_CONVERSATION -> SemanticColors.SurfaceSubtle to SemanticColors.TextSecondary
        CrmInboxWindowKind.WINDOW_EXPIRED -> SemanticColors.WarningBg to SemanticColors.WarningText
        CrmInboxWindowKind.HUMAN_HANDOFF_ACTIVE -> SemanticColors.InfoBg to SemanticColors.InfoText
        CrmInboxWindowKind.FREE_WINDOW_OPEN -> SemanticColors.SuccessBg to SemanticColors.SuccessText
        CrmInboxWindowKind.API_CS_WINDOW_OPEN -> SemanticColors.WarningBg to SemanticColors.WarningText
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (!edgeToEdge) Modifier.clip(RoundedCornerShape(8.dp)) else Modifier)
            .background(bg)
            .testTag("crm_inbox_window_banner")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = status.compactPrimaryText,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .testTag("crm_inbox_window_primary_text")
                    )
                    if (slaBreached) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = SemanticColors.ErrorBg
                        ) {
                            Text(
                                text = "Quá hạn >10p",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp).tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.ErrorText,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                if (onOpenLead360Click != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SemanticColors.SurfaceLight,
                        border = BorderStroke(0.5.dp, SemanticColors.HairlineDivider),
                        modifier = Modifier
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenLead360Click)
                            .testTag("crm_inbox_open_360_button")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                text = "Hồ sơ 360°",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
            if (!status.secondaryText.isNullOrBlank() || showZnsCta) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!status.secondaryText.isNullOrBlank()) {
                        Text(
                            text = status.secondaryText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp).tabularNums(),
                            color = fg.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("crm_inbox_window_secondary_text")
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    if (showZnsCta) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .height(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSendZnsClick)
                                .testTag("crm_inbox_banner_zns_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 9.dp)
                            ) {
                                Text(
                                    text = "Gửi lời mời ZNS",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
        if (edgeToEdge) {
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
        }
    }
}

@Composable
private fun CrmInboxMessageBubble(
    message: CrmInboxMessageItem,
    showExtractedPhoneChip: Boolean,
    mutationBusy: Boolean,
    onAttachExtractedPhone: (String) -> Unit
) {
    val context = LocalContext.current
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val timeText = remember(message.createdAt) { CrmInboxContract.formatTimestampHcmVi(message.createdAt) }

    if (message.directionKind == "SYSTEM_EVENT") {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp)
                .testTag("crm_msg_${message.messageId}"),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = SemanticColors.SurfaceSubtle
            ) {
                Text(
                    text = listOfNotNull(
                        message.bodyText?.takeIf { it.isNotBlank() } ?: message.attachmentMeta?.label ?: "Sự kiện hệ thống",
                        timeText.takeIf { it.isNotEmpty() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        return
    }

    val isInbound = message.directionKind == "INBOUND_CUSTOMER"
    val bubbleShape = if (isInbound) {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
    }

    val (bubbleBg, bubbleBorder) = when (message.directionKind) {
        "INBOUND_CUSTOMER" -> (if (isLightSurface) SemanticColors.SurfaceLight else MaterialTheme.colorScheme.surfaceVariant) to
            BorderStroke(0.5.dp, SemanticColors.HairlineDivider)
        "OUTBOUND_BOT" -> SemanticColors.SurfaceSubtle to BorderStroke(0.5.dp, SemanticColors.HairlineDivider)
        "OUTBOUND_ZNS" -> SemanticColors.InfoBg to BorderStroke(0.5.dp, SemanticColors.InfoLight.copy(alpha = 0.35f))
        else -> (if (isLightSurface) Color(0xFFFFF3EB) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)) to
            BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("crm_msg_${message.messageId}"),
        horizontalAlignment = if (isInbound) Alignment.Start else Alignment.End,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = bubbleShape,
            color = bubbleBg,
            border = bubbleBorder,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                when (message.directionKind) {
                    "OUTBOUND_BOT" -> {
                        HrpStatusBadge(
                            text = "Bot tự động",
                            containerColor = SemanticColors.ChipNeutralBg,
                            contentColor = SemanticColors.TextSecondary
                        )
                    }
                    "OUTBOUND_ZNS" -> {
                        HrpStatusBadge(
                            text = "Lời mời ZNS",
                            containerColor = SemanticColors.SurfaceLight,
                            contentColor = SemanticColors.InfoText
                        )
                    }
                    "OUTBOUND_AGENT" -> {
                        if (!message.senderDisplayName.isNullOrBlank()) {
                            Text(
                                text = message.senderDisplayName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                message.attachmentMeta?.let { meta ->
                    CrmInboxAttachmentBlock(
                        contentType = message.contentType,
                        meta = meta,
                        onOpenUrl = { url ->
                            val parsed = runCatching { Uri.parse(url) }.getOrNull()
                            val scheme = parsed?.scheme?.lowercase(Locale.ROOT)
                            if (parsed != null && (scheme == "https" || (BuildConfig.DEBUG && scheme == "http"))) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }
                        }
                    )
                }

                val displayBody = message.bodyText?.takeIf { it.isNotBlank() }
                    ?: if (message.attachmentMeta == null) {
                        when (message.contentType) {
                            "IMAGE" -> "[Hình ảnh]"
                            "STICKER" -> "[Nhãn dán]"
                            "FILE" -> "[Tệp đính kèm]"
                            "POSTBACK" -> "[Thao tác nút bấm]"
                            else -> null
                        }
                    } else null

                if (!displayBody.isNullOrBlank()) {
                    Text(
                        text = displayBody,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.TextPrimary
                    )
                }

                val deliveryVi = if (!isInbound) CrmInboxContract.deliveryStatusLabelVi(message.deliveryStatus) else null
                val isFailed = message.deliveryStatus == "FAILED"
                if (timeText.isNotEmpty() || deliveryVi != null) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (timeText.isNotEmpty()) {
                            Text(
                                text = timeText,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp).tabularNums(),
                                color = SemanticColors.TextMuted
                            )
                        }
                        if (deliveryVi != null) {
                            Text(
                                text = deliveryVi,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                                fontWeight = if (isFailed) FontWeight.Bold else FontWeight.Medium,
                                color = if (isFailed) SemanticColors.ErrorText else SemanticColors.TextMuted
                            )
                        }
                    }
                }
                if (isFailed && !message.deliveryError.isNullOrBlank()) {
                    Text(
                        text = message.deliveryError,
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.ErrorText
                    )
                }
            }
        }

        val extractedPhone = message.extractedPhoneNormalized
        if (showExtractedPhoneChip && !extractedPhone.isNullOrBlank()) {
            HrpSoftTonalButton(
                label = "Gắn SĐT $extractedPhone",
                leadingIcon = Icons.Default.PhoneAndroid,
                enabled = !mutationBusy,
                containerColor = SemanticColors.SuccessBg,
                contentColor = SemanticColors.SuccessText,
                minHeight = 36.dp,
                cornerRadius = 999.dp,
                onClick = { onAttachExtractedPhone(extractedPhone) },
                testTag = "crm_inbox_attach_phone_chip_$extractedPhone"
            )
        }
    }
}

@Composable
private fun CrmInboxAttachmentBlock(
    contentType: String,
    meta: CrmInboxAttachmentMeta,
    onOpenUrl: (String) -> Unit
) {
    val previewImageUrl = meta.thumbnailUrl ?: meta.url?.takeIf { contentType in setOf("IMAGE", "STICKER") }
    val clickUrl = meta.url ?: meta.thumbnailUrl
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SemanticColors.SurfaceSubtle)
            .then(if (!clickUrl.isNullOrBlank()) Modifier.clickable { onOpenUrl(clickUrl) } else Modifier)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (!previewImageUrl.isNullOrBlank() && contentType in setOf("IMAGE", "STICKER")) {
            AsyncImage(
                model = previewImageUrl,
                contentDescription = meta.label ?: meta.fileName ?: "Hình ảnh đính kèm",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 80.dp, max = 180.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
        }
        val caption = meta.fileName
            ?: meta.label
            ?: when (contentType) {
                "IMAGE" -> "Hình ảnh đính kèm"
                "STICKER" -> "Nhãn dán"
                "FILE" -> "Tệp đính kèm"
                "POSTBACK" -> "Nút phản hồi"
                else -> "Đính kèm"
            }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (contentType in setOf("IMAGE", "STICKER")) Icons.Default.Image else Icons.Default.AttachFile,
                contentDescription = null,
                tint = SemanticColors.TextSecondary,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = SemanticColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CrmInboxProtectedReassignAlert(
    message: String,
    onDismiss: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SemanticColors.WarningBg,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Default.WarningAmber,
                contentDescription = null,
                tint = SemanticColors.WarningText,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.WarningText,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Đóng thông báo",
                tint = SemanticColors.WarningText,
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onDismiss)
            )
        }
    }
}

@Composable
private fun CrmInboxAssignStaffDialog(
    mode: String, // "ASSIGN" | "REASSIGN"
    assignees: List<com.example.data.CrmAssigneeOption>,
    busy: Boolean,
    onSelectStaff: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedUserId by remember { mutableStateOf<String?>(assignees.firstOrNull()?.appUserId) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = {
            Text(
                text = if (mode == "REASSIGN") "Chuyển nhân viên tư vấn" else "Giao hội thoại cho nhân viên",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            if (assignees.isEmpty()) {
                Text(
                    text = "Chưa tải được danh sách nhân sự CRM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    assignees.forEach { staff ->
                        val isSelected = selectedUserId == staff.appUserId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        SemanticColors.SurfaceSubtle
                                    }
                                )
                                .clickable { selectedUserId = staff.appUserId }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("crm_inbox_assign_staff_item_${staff.appUserId}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = staff.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = SemanticColors.TextPrimary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && !selectedUserId.isNullOrBlank(),
                onClick = { selectedUserId?.let(onSelectStaff) },
                modifier = Modifier.testTag("crm_inbox_assign_confirm_button")
            ) {
                Text("Xác nhận")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

@Composable
private fun CrmInboxAttachPhoneDialog(
    busy: Boolean,
    onSubmit: (phone: String, isSharedPhone: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var phoneInput by remember { mutableStateOf("") }
    var isSharedPhone by remember { mutableStateOf(false) }
    val normalized = remember(phoneInput) { CrmContract.normalizeVietnamPhoneOrNull(phoneInput) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Gắn số điện thoại khách hàng", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it.take(20) },
                    label = { Text("Số điện thoại Việt Nam *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_inbox_attach_phone_input")
                )
                HrpTonalToggleRow(
                    label = "Số điện thoại dùng chung người thân",
                    checked = isSharedPhone,
                    onCheckedChange = { isSharedPhone = it }
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && normalized != null,
                onClick = { normalized?.let { onSubmit(it, isSharedPhone) } },
                modifier = Modifier.testTag("crm_inbox_attach_phone_confirm_button")
            ) {
                Text("Gắn SĐT")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

@Composable
internal fun CrmInboxZnsInviteDialog(
    customerName: String,
    authorizedPhones: List<String>,
    busy: Boolean,
    onConfirm: (phone: String) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedPhone by remember(authorizedPhones) { mutableStateOf(authorizedPhones.firstOrNull()) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        modifier = Modifier.testTag("crm_inbox_zns_dialog"),
        title = { Text("Gửi lời mời ZNS qua Zalo OA", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Gửi thẻ ZNS mời tư vấn tới $customerName để mở lại cửa sổ hội thoại trên Zalo OA.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
                if (authorizedPhones.isEmpty()) {
                    Text(
                        text = "Hồ sơ chưa gắn số điện thoại hợp lệ. Vui lòng gắn SĐT vào liên hệ trước khi gửi lời mời ZNS.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.WarningText
                    )
                } else {
                    Text(
                        text = "Số điện thoại đã gắn với hồ sơ",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextSecondary
                    )
                    authorizedPhones.forEach { phone ->
                        val isSelected = selectedPhone == phone
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (isSelected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        SemanticColors.SurfaceSubtle
                                    }
                                )
                                .clickable(enabled = !busy) { selectedPhone = phone }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("crm_inbox_zns_phone_option_$phone"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhoneAndroid,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = phone,
                                style = MaterialTheme.typography.bodyMedium.tabularNums(),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = SemanticColors.TextPrimary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !busy && !selectedPhone.isNullOrBlank() && selectedPhone in authorizedPhones,
                onClick = { selectedPhone?.let(onConfirm) },
                modifier = Modifier.testTag("crm_inbox_zns_confirm_button")
            ) {
                Text("Gửi lời mời ZNS")
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

/**
 * Embedded Omnichannel Chat Section inside `Hồ sơ 360°` (`GET /api/crm/inbox/thread?care_cycle_id={careCycleId}&limit=15`).
 * Shows recent Zalo OA / Fanpage messages, exact window status, and 1-tap `"Mở khung chat"` or `"Gửi lời mời ZNS"`.
 */
@Composable
fun CrmLead360EmbeddedChatSection(
    detail: CrmCareCycleDetail,
    embeddedThread: CrmInboxThreadDetail?,
    loading: Boolean,
    busy: Boolean,
    viewModel: MiniBiViewModel,
    onNavigateToConversation: (String) -> Unit
) {
    var znsDialogOpen by remember(detail.cycle.careCycleId) { mutableStateOf(false) }

    // Hydrate fallback cycle/contact from 360° detail when thread endpoint returns conversation == null with minimal payload
    val effectiveThread = remember(embeddedThread, detail) {
        val fallbackPhone = detail.cycle.primaryPhone
            ?: detail.phones.firstOrNull { it.isPrimary }?.phoneNormalized
            ?: detail.phones.firstOrNull()?.phoneNormalized
        val base = embeddedThread ?: CrmInboxThreadDetail(
            conversation = null,
            messages = emptyList(),
            contact = null,
            linkedWorkerProfile = detail.linkedWorkerProfile,
            cycle = null,
            freeWindowOpen = false,
            freeWindowExpiresAt = null,
            apiWindowOpen = false,
            apiWindowExpiresAt = null,
            humanActive = false,
            humanActiveUntil = null,
            slaBreached = false,
            phoneMasked = detail.cycle.phoneMasked
        )
        base.copy(
            contact = base.contact ?: CrmInboxThreadContact(
                contactId = detail.contact.contactId,
                fullName = detail.contact.fullName,
                primaryPhone = fallbackPhone,
                phones = detail.phones,
                doNotContact = detail.contact.doNotContact || detail.cycle.doNotContact,
                desiredProjectId = detail.contact.desiredProjectId
            ),
            cycle = base.cycle ?: CrmInboxThreadCycle(
                careCycleId = detail.cycle.careCycleId,
                queueState = detail.cycle.queueState,
                stage = detail.cycle.stage,
                assignedAppUserId = detail.cycle.assignedAppUserId,
                assignedDisplayName = detail.cycle.assignedDisplayName,
                targetProjectId = detail.cycle.targetProjectId,
                targetProjectName = detail.cycle.targetProjectName,
                version = detail.cycle.version,
                tags = detail.cycle.tags
            )
        )
    }

    val windowStatus = remember(effectiveThread) {
        CrmInboxContract.resolveInboxWindowStatus(effectiveThread)
    }
    val conv = effectiveThread.conversation
    val canSendZns = remember(effectiveThread) {
        CrmInboxContract.canSendZnsInvite(effectiveThread)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpMutedTile(cornerRadius = 12.dp)
            .padding(12.dp)
            .testTag("crm_360_embedded_chat_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Hội thoại Zalo OA & Fanpage",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                if (conv != null) {
                    val (bg, fg) = channelBadgeColors(conv.channelKind)
                    HrpStatusBadge(
                        text = CrmInboxContract.channelBadgeLabelVi(conv.channelKind),
                        containerColor = bg,
                        contentColor = fg
                    )
                }
            }
            if (loading && embeddedThread == null) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            }
        }

        CrmInboxWindowStatusBanner(
            status = windowStatus,
            slaBreached = effectiveThread.slaBreached,
            showZnsCta = false,
            onSendZnsClick = {},
            edgeToEdge = false
        )

        val recentMessages = effectiveThread.messages.takeLast(5)
        if (recentMessages.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                recentMessages.forEach { msg ->
                    val prefix = when (msg.directionKind) {
                        "INBOUND_CUSTOMER" -> "Khách"
                        "OUTBOUND_BOT" -> "Bot tự động"
                        "OUTBOUND_ZNS" -> "Lời mời ZNS"
                        "SYSTEM_EVENT" -> "Hệ thống"
                        else -> msg.senderDisplayName?.takeIf { it.isNotBlank() } ?: "Tư vấn"
                    }
                    val snippet = msg.bodyText?.takeIf { it.isNotBlank() }
                        ?: msg.attachmentMeta?.fileName
                        ?: msg.attachmentMeta?.label
                        ?: "[Đính kèm]"
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "$prefix: $snippet",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        val t = CrmInboxContract.formatTimestampHcmVi(msg.createdAt)
                        if (t.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = t,
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = SemanticColors.TextMuted
                            )
                        }
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (conv != null) {
                HrpSoftTonalButton(
                    label = "Mở khung chat",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    minHeight = 38.dp,
                    cornerRadius = 10.dp,
                    onClick = { onNavigateToConversation(conv.conversationId) },
                    testTag = "crm_360_open_chat_button"
                )
            }
            if ((conv == null || windowStatus.offerZnsInvite) && canSendZns) {
                HrpSoftTonalButton(
                    label = "Gửi lời mời ZNS",
                    enabled = !busy,
                    containerColor = SemanticColors.InfoBg,
                    contentColor = SemanticColors.InfoText,
                    minHeight = 38.dp,
                    cornerRadius = 10.dp,
                    onClick = { znsDialogOpen = true },
                    testTag = "crm_360_send_zns_button"
                )
            }
        }
    }

    if (znsDialogOpen) {
        val authorizedPhones = remember(effectiveThread) { CrmInboxContract.resolveAuthorizedZnsPhones(effectiveThread) }
        val zaloAccountId = conv?.takeIf { it.channelKind == "ZALO_OA" }?.channelAccountId
        CrmInboxZnsInviteDialog(
            customerName = detail.contact.fullName,
            authorizedPhones = authorizedPhones,
            busy = busy,
            onConfirm = { confirmedPhone ->
                viewModel.sendCrmInboxZnsInvite(
                    input = CrmInboxZnsInviteInput(
                        careCycleId = detail.cycle.careCycleId,
                        contactId = detail.contact.contactId,
                        channelAccountId = zaloAccountId,
                        phone = confirmedPhone
                    )
                ) { nextConvId ->
                    znsDialogOpen = false
                    if (!nextConvId.isNullOrBlank()) {
                        onNavigateToConversation(nextConvId)
                    }
                }
            },
            onDismiss = { znsDialogOpen = false }
        )
    }
}
