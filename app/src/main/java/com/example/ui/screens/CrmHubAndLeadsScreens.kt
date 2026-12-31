package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppActor
import com.example.data.CccdDecodedQrPayload
import com.example.data.CrmAccess
import com.example.data.CrmCareCycleDetail
import com.example.data.CrmCareCycleItem
import com.example.data.CrmCatalogs
import com.example.data.CrmContract
import com.example.data.CrmInboxContract
import com.example.data.CrmConvertByCccdInput
import com.example.data.CrmCreateLeadInput
import com.example.data.CrmDisputeLookupItem
import com.example.data.CrmDisputesPage
import com.example.data.CrmFilterPreset
import com.example.data.CrmLeadsFilterState
import com.example.data.CrmPhoneCheckResult
import com.example.data.CrmRecordAttemptInput
import com.example.data.CrmTagRef
import com.example.data.CrmUpsertAppointmentInput
import com.example.data.DirectEntryContract
import com.example.data.HomeContract
import com.example.data.PendingCrmDialSession
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpCompactFab
import com.example.ui.components.HrpSegmentedTabItem
import com.example.ui.components.HrpSoftTextArea
import com.example.ui.components.HrpSoftTonalButton
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.HrpTonalChip
import com.example.ui.components.HrpTonalToggleRow
import com.example.ui.components.HrpUnderlineTabs
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums

@Composable
fun CrmTagPill(
    tag: CrmTagRef,
    selected: Boolean = true,
    onClick: (() -> Unit)? = null
) {
    val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val hex = CrmContract.TAG_COLOR_HEX[tag.colorKey] ?: 0xFF2563EB
    val tone = Color(hex)
    val bgColor = if (selected) {
        tone.copy(alpha = 0.12f)
    } else if (isLightSurface) {
        Color(0xFFF1F3F7)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    }
    val borderStroke = if (selected) BorderStroke(1.dp, tone.copy(alpha = 0.36f)) else null
    val textColor = if (selected) {
        tone
    } else if (isLightSurface) {
        Color(0xFF334155)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bgColor,
        border = borderStroke,
        modifier = Modifier
            .then(
                if (onClick != null) {
                    Modifier
                        .heightIn(min = 34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (onClick != null) 11.dp else 9.dp,
                vertical = if (onClick != null) 6.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tone)
            )
            Text(
                text = tag.label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (onClick != null) 12.5.sp else 11.5.sp
                ),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = textColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun crmStageBadgeColors(stage: String?): Pair<Color, Color> = when (stage?.trim()?.uppercase()) {
    "NEW" -> Color(0xFFFFF1E6) to Color(0xFFC2410C)
    "CONTACTING" -> SemanticColors.InfoBg to SemanticColors.InfoText
    "INTERVIEW_SCHEDULED" -> Color(0xFFECFDF5) to Color(0xFF047857)
    "PENDING_INTAKE" -> SemanticColors.WarningBg to SemanticColors.WarningText
    "CONVERTED" -> SemanticColors.SuccessBg to SemanticColors.SuccessText
    else -> Color(0xFFF1F3F7) to SemanticColors.TextSecondary
}

@Composable
fun CrmHubScreen(
    actor: AppActor,
    viewModel: MiniBiViewModel
) {
    if (actor.isPartner) return
    val context = LocalContext.current
    val access by viewModel.crmAccess.collectAsStateWithLifecycle()
    val activeTab by viewModel.crmActiveHubTab.collectAsStateWithLifecycle()
    val catalogs by viewModel.crmCatalogs.collectAsStateWithLifecycle()
    val filter by viewModel.crmLeadsFilter.collectAsStateWithLifecycle()
    val leadsPage by viewModel.crmLeadsPage.collectAsStateWithLifecycle()
    val leadsLoading by viewModel.crmLeadsLoading.collectAsStateWithLifecycle()
    val leadsError by viewModel.crmLeadsError.collectAsStateWithLifecycle()
    val presets by viewModel.crmSavedPresets.collectAsStateWithLifecycle()
    val selectedDetail by viewModel.crmSelectedLeadDetail.collectAsStateWithLifecycle()
    val detailLoading by viewModel.crmLeadDetailLoading.collectAsStateWithLifecycle()
    val mutationBusy by viewModel.crmMutationBusy.collectAsStateWithLifecycle()
    val phoneCheckResult by viewModel.crmPhoneCheckResult.collectAsStateWithLifecycle()
    val phoneCheckLoading by viewModel.crmPhoneCheckLoading.collectAsStateWithLifecycle()
    val disputeLookupResults by viewModel.crmDisputeLookupResults.collectAsStateWithLifecycle()
    val disputesPage by viewModel.crmDisputesPage.collectAsStateWithLifecycle()
    val disputesLoading by viewModel.crmDisputesLoading.collectAsStateWithLifecycle()
    val externalDisputesSheetOpen by viewModel.crmDisputesSheetOpen.collectAsStateWithLifecycle()
    val activeInboxConversationId by viewModel.crmInboxActiveConversationId.collectAsStateWithLifecycle()
    val inboxPage by viewModel.crmInboxPage.collectAsStateWithLifecycle()
    val inboxReadWatermarks by viewModel.crmInboxReadWatermarks.collectAsStateWithLifecycle()
    val serverUrl by viewModel.serverUrl.collectAsStateWithLifecycle()

    var newLeadSheetOpen by remember { mutableStateOf(false) }
    var filtersSheetOpen by remember { mutableStateOf(false) }
    var presetsSheetOpen by remember { mutableStateOf(false) }
    var disputesSheetOpen by remember { mutableStateOf(false) }
    var disputePrefillCycleId by remember { mutableStateOf<String?>(null) }

    val resolvedAccess = access
    if (resolvedAccess == null || !resolvedAccess.canAccess) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Tài khoản chưa được cấp quyền truy cập phân hệ CRM.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    // Pure `CRM_BOD_VIEWER`: Strict 0-PII mode, ZERO calls to `/leads*` or PII endpoints!
    if (resolvedAccess.isPureBodViewer) {
        CrmPureBodManagementOverview(
            serverUrl = serverUrl,
            onOpenWeb = { webPath ->
                openBiWebCustomTab(context, serverUrl, webPath) {
                    viewModel.showBanner(it, isError = true)
                }
            }
        )
        return
    }

    val showManagementTab = resolvedAccess.canManageCrm || resolvedAccess.canResolveDisputes || resolvedAccess.canViewBodAnalytics
    val visibleTabs = remember(resolvedAccess.canOperateLeads, showManagementTab, resolvedAccess.isResolverOnly) {
        buildList {
            if (resolvedAccess.canOperateLeads) {
                add("leads" to "Hồ sơ")
                add("inbox" to "Hộp thư")
            }
            if (showManagementTab) {
                add("management" to if (resolvedAccess.isResolverOnly) "Khiếu nại" else "Quản lý")
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("crm_hub_screen")
    ) {
        // Row 1: Unified sleek HrpUnderlineTabs (`Hồ sơ` | `Hộp thư` | `Quản lý`, minHeight >= 44.dp)
        // Hidden while an active native chat thread is expanded full-pane on Tab `Hộp thư` to maximize vertical chat area.
        val isFullPaneInboxThread = activeTab == "inbox" && !activeInboxConversationId.isNullOrBlank()
        if (!isFullPaneInboxThread) {
            val inboxEffectiveUnread = remember(inboxPage, inboxReadWatermarks) {
                CrmInboxContract.totalEffectiveUnreadCount(
                    items = inboxPage?.items.orEmpty(),
                    readWatermarks = inboxReadWatermarks
                )
            }
            val crmUnderlineTabs = remember(visibleTabs, inboxEffectiveUnread) {
                visibleTabs.map { (key, label) ->
                    HrpSegmentedTabItem(
                        key = key,
                        label = label,
                        badgeCount = if (key == "inbox" && inboxEffectiveUnread > 0) inboxEffectiveUnread else null,
                        testTag = "crm_hub_tab_$key"
                    )
                }
            }
            HrpUnderlineTabs(
                items = crmUnderlineTabs,
                selectedKey = activeTab,
                onSelect = { key -> viewModel.selectCrmHubTab(key) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_hub_segmented_bar")
            )
            CrmContract.formatBranchLeaderScopeBadge(resolvedAccess)?.let { scopeBadge ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    HrpStatusBadge(
                        text = scopeBadge,
                        containerColor = SemanticColors.InfoBg,
                        contentColor = SemanticColors.InfoText,
                        modifier = Modifier.testTag("crm_branch_leader_scope_badge")
                    )
                }
            }
        }

        when (activeTab) {
            "inbox" -> {
                CrmInboxWorkspaceContent(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    actor = actor,
                    access = resolvedAccess,
                    catalogs = catalogs,
                    viewModel = viewModel
                )
            }
            "management" -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (resolvedAccess.canResolveDisputes || resolvedAccess.canManageCrm) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .hrpCardSurface()
                                .padding(16.dp)
                                .testTag("crm_resolver_disputes_card"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Giải quyết khiếu nại ghi công",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Xem danh sách khiếu nại đang mở, phản hồi từ QLDA và duyệt hoặc bác khiếu nại ngay trên ứng dụng.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    disputePrefillCycleId = null
                                    viewModel.openCrmDisputesSheet()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("crm_management_open_disputes_button")
                            ) {
                                Text("Mở danh sách khiếu nại ghi công")
                            }
                        }
                    }
                    if (!resolvedAccess.isResolverOnly) {
                        CrmBatch2WebHandoffCard(
                            title = "Quản lý CRM & Đối soát",
                            description = "Điều phối kho, đối soát ghi công, báo cáo hiệu suất và cấu hình trọng số trực tiếp trên ứng dụng sẽ mở trong Đợt 2. Bấm Mở trên Web để thao tác ngay.",
                            webPath = "/crm/management",
                            serverUrl = serverUrl,
                            onOpenWeb = { path ->
                                openBiWebCustomTab(context, serverUrl, path) {
                                    viewModel.showBanner(it, isError = true)
                                }
                            }
                        )
                    }
                }
            }
            else -> {
                CrmLeadsWorkspaceContent(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    access = resolvedAccess,
                    catalogs = catalogs,
                    filter = filter,
                    leadsPage = leadsPage,
                    loading = leadsLoading,
                    error = leadsError,
                    viewModel = viewModel,
                    onOpenFilters = {
                        viewModel.loadCrmSavedPresets()
                        filtersSheetOpen = true
                    },
                    onOpenNewLead = {
                        viewModel.clearCrmPhoneCheck()
                        newLeadSheetOpen = true
                    },
                    onOpenDisputes = {
                        disputePrefillCycleId = null
                        viewModel.loadCrmDisputes()
                        disputesSheetOpen = true
                    },
                    onOpenPresets = {
                        viewModel.loadCrmSavedPresets()
                        presetsSheetOpen = true
                    }
                )
            }
        }
    }

    if (filtersSheetOpen) {
        CrmFiltersBottomSheet(
            catalogs = catalogs,
            filter = filter,
            presets = presets,
            onApplyFilter = { onlyOverdue, scheduleFilter, stage, tagIds, sourceBranchId, sourceChannelAccountId ->
                viewModel.updateCrmLeadsFilter { cur ->
                    cur.copy(
                        onlyOverdue = onlyOverdue,
                        scheduleFilter = scheduleFilter,
                        stage = stage,
                        tagIds = tagIds,
                        sourceBranchId = sourceBranchId,
                        sourceChannelAccountId = sourceChannelAccountId,
                        page = 1
                    )
                }
                filtersSheetOpen = false
            },
            onApplyPreset = { preset ->
                viewModel.applyCrmFilterPreset(preset)
                filtersSheetOpen = false
            },
            onOpenManagePresets = {
                filtersSheetOpen = false
                viewModel.loadCrmSavedPresets()
                presetsSheetOpen = true
            },
            onDismiss = { filtersSheetOpen = false }
        )
    }

    if (newLeadSheetOpen) {
        CrmNewLeadBottomSheet(
            catalogs = catalogs,
            phoneCheckResult = phoneCheckResult,
            phoneCheckLoading = phoneCheckLoading,
            busy = mutationBusy,
            onPhoneChanged = { viewModel.scheduleCrmPhoneCheck(it) },
            onSubmit = { input ->
                viewModel.createCrmManualLead(input) {
                    newLeadSheetOpen = false
                }
            },
            onDismiss = {
                viewModel.clearCrmPhoneCheck()
                newLeadSheetOpen = false
            }
        )
    }

    if (presetsSheetOpen) {
        CrmPresetsBottomSheet(
            presets = presets,
            busy = mutationBusy,
            onSaveCurrent = { name -> viewModel.saveCurrentCrmFilterAsPreset(name) },
            onApply = { preset ->
                viewModel.applyCrmFilterPreset(preset)
                presetsSheetOpen = false
            },
            onDelete = { preset -> viewModel.deleteCrmFilterPreset(preset) },
            onDismiss = { presetsSheetOpen = false }
        )
    }

    if (disputesSheetOpen || externalDisputesSheetOpen) {
        CrmDisputesBottomSheet(
            prefillCareCycleId = disputePrefillCycleId,
            canOperateLeads = resolvedAccess.canOperateLeads,
            canResolveDisputes = resolvedAccess.canResolveDisputes || resolvedAccess.canManageCrm,
            lookupItems = disputeLookupResults,
            disputesPage = disputesPage,
            loading = disputesLoading,
            busy = mutationBusy,
            onLookup = { phoneOrCccd, cycleId ->
                viewModel.lookupCrmDisputeEntries(phoneOrCccd = phoneOrCccd, careCycleId = cycleId)
            },
            onSubmitDispute = { entryId, reason, cycleId ->
                viewModel.submitCrmDispute(entryId = entryId, reason = reason, careCycleId = cycleId)
            },
            onResolveDispute = { disputeId, decision, note, version ->
                viewModel.submitResolveCrmDispute(
                    disputeId = disputeId,
                    decision = decision,
                    resolutionNote = note,
                    expectedVersion = version
                )
            },
            onDismiss = {
                disputesSheetOpen = false
                viewModel.closeCrmDisputesSheet()
            }
        )
    }

    if (detailLoading && selectedDetail == null) {
        AlertLoadingOverlay()
    }

    selectedDetail?.let { detail ->
        CrmLead360BottomSheet(
            detail = detail,
            access = resolvedAccess,
            catalogs = catalogs,
            busy = mutationBusy,
            viewModel = viewModel,
            onOpenDisputeForLead = { cycleId ->
                disputePrefillCycleId = cycleId
                viewModel.lookupCrmDisputeEntries(careCycleId = cycleId)
                viewModel.loadCrmDisputes()
                disputesSheetOpen = true
            },
            onDismiss = { viewModel.closeCrmLeadDetail() }
        )
    }
}

@Composable
private fun AlertLoadingOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(strokeWidth = 2.dp)
    }
}

/**
 * Pure `CRM_BOD_VIEWER` view: Strict zero-PII!
 * Shows ONLY the 2 allowed BoD Management destinations (`Trọng số chia Lead` & `Báo cáo hiệu suất`),
 * never displays `"0-PII"`, `"Số điện thoại"`, `"CCCD"`, or any applicant data, and makes ZERO `/leads*` calls.
 */
@Composable
private fun CrmPureBodManagementOverview(
    serverUrl: String,
    onOpenWeb: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("crm_bod_management_overview"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Quản lý CRM",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Báo cáo hiệu suất",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Theo dõi tỷ lệ chuyển đổi toàn phễu, năng suất đội ngũ tư vấn và hiệu quả kênh tiếp nhận.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HomeWebFallbackButton(testTag = "crm_bod_open_analytics_web") {
                onOpenWeb("/crm/management?tab=analytics")
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Trọng số chia Lead",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Điều chỉnh trọng số phân bổ tự động (0–10) và giới hạn hồ sơ mở cho từng nhân viên phụ trách.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HomeWebFallbackButton(testTag = "crm_bod_open_weights_web") {
                onOpenWeb("/crm/management?tab=weights")
            }
        }
    }
}

@Composable
private fun CrmBatch2WebHandoffCard(
    title: String,
    description: String,
    webPath: String,
    serverUrl: String,
    onOpenWeb: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .hrpCardSurface()
            .padding(16.dp)
            .testTag("crm_batch2_handoff_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HomeWebFallbackButton(testTag = "crm_handoff_open_web_button") {
            onOpenWeb(webPath)
        }
    }
}

private val CRM_SCHEDULE_OPTIONS = listOf(
    "OVERDUE" to "Quá hạn",
    "TODAY" to "Hôm nay",
    "TOMORROW" to "Ngày mai",
    "NEXT_7_DAYS" to "7 ngày tới",
    "UNWORKED" to "Chưa tác động"
)

private val CRM_STAGE_FILTER_OPTIONS = listOf(
    null to "Tất cả",
    "NEW" to "Mới tiếp nhận",
    "CONTACTING" to "Đang chăm sóc",
    "INTERVIEW_SCHEDULED" to "Hẹn phỏng vấn",
    "PENDING_INTAKE" to "Chờ dự án tiếp nhận",
    "CONVERTED" to "Đã chuyển đổi",
    "CLOSED_NO_CONVERT" to "Đã đóng"
)

private fun countActiveCrmSheetFilters(filter: CrmLeadsFilterState): Int {
    val scheduleCount = if (filter.onlyOverdue || !filter.scheduleFilter.isNullOrBlank()) 1 else 0
    val stageCount = if (!filter.stage.isNullOrBlank()) 1 else 0
    val branchCount = if (!filter.sourceBranchId.isNullOrBlank()) 1 else 0
    val channelCount = if (!filter.sourceChannelAccountId.isNullOrBlank()) 1 else 0
    return scheduleCount + stageCount + branchCount + channelCount + filter.tagIds.size
}

private fun buildActiveCrmFilterSummaryVi(filter: CrmLeadsFilterState, catalogs: CrmCatalogs): String {
    val parts = buildList {
        val scheduleKey = if (filter.onlyOverdue) "OVERDUE" else filter.scheduleFilter
        scheduleKey?.let { key ->
            val label = CRM_SCHEDULE_OPTIONS.firstOrNull { it.first == key }?.second ?: key
            add(label)
        }
        filter.stage?.takeIf { it.isNotBlank() }?.let { st ->
            add(CrmContract.stageLabelVi(st))
        }
        filter.sourceBranchId?.takeIf { it.isNotBlank() }?.let { bid ->
            val label = catalogs.branches.firstOrNull { it.branchId == bid }?.let { b ->
                if (b.branchCode.isNotBlank()) "${b.displayName} (${b.branchCode})" else b.displayName
            } ?: bid
            add(label)
        }
        filter.sourceChannelAccountId?.takeIf { it.isNotBlank() }?.let { cid ->
            val label = catalogs.channels.firstOrNull { it.channelAccountId == cid }?.displayName ?: cid
            add(label)
        }
        if (filter.tagIds.isNotEmpty()) {
            val tagNames = filter.tagIds.mapNotNull { id ->
                catalogs.tags.firstOrNull { it.tagId == id }?.label
            }
            if (tagNames.size == 1) {
                add(tagNames.single())
            } else {
                add("${filter.tagIds.size} nhãn")
            }
        }
    }
    return parts.joinToString(" · ")
}

@Composable
private fun CrmLeadsWorkspaceContent(
    modifier: Modifier = Modifier,
    access: CrmAccess,
    catalogs: CrmCatalogs,
    filter: CrmLeadsFilterState,
    leadsPage: com.example.data.CrmLeadsPage?,
    loading: Boolean,
    error: String?,
    viewModel: MiniBiViewModel,
    onOpenFilters: () -> Unit,
    onOpenNewLead: () -> Unit,
    onOpenDisputes: () -> Unit,
    onOpenPresets: () -> Unit
) {
    var searchDraft by remember(filter.search) { mutableStateOf(filter.search) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    val activeFilterCount = remember(filter) { countActiveCrmSheetFilters(filter) }
    val activeFilterSummary = remember(filter, catalogs) { buildActiveCrmFilterSummaryVi(filter, catalogs) }
    val showSummaryStrip = remember(filter, access.canManageCrm) {
        val hasStageOrTags = !filter.stage.isNullOrBlank() || filter.tagIds.isNotEmpty()
        val hasBranchOrChannel = !filter.sourceBranchId.isNullOrBlank() || !filter.sourceChannelAccountId.isNullOrBlank()
        val hasNonInlineSchedule = if (access.canManageCrm) {
            filter.onlyOverdue || !filter.scheduleFilter.isNullOrBlank()
        } else {
            !filter.scheduleFilter.isNullOrBlank() && filter.scheduleFilter != "TODAY"
        }
        hasStageOrTags || hasBranchOrChannel || hasNonInlineSchedule
    }

    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("crm_leads_lazy_column"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Row 2: Single unified borderless tonal Search pill + integrated Bộ lọc & (⋮) overflow
            item(key = "crm_leads_unified_bar") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SemanticColors.ChipNeutralBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .testTag("crm_leads_unified_action_bar")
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
                            contentDescription = "Tìm kiếm",
                            tint = SemanticColors.TextMuted,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable {
                                    viewModel.updateCrmLeadsFilter { it.copy(search = searchDraft.trim(), page = 1) }
                                }
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchDraft.isEmpty()) {
                                Text(
                                    text = "Tìm tên, SĐT, mã NLĐ…",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SemanticColors.TextMuted
                                )
                            }
                            BasicTextField(
                                value = searchDraft,
                                onValueChange = { next ->
                                    searchDraft = next.take(120)
                                },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        viewModel.updateCrmLeadsFilter { it.copy(search = searchDraft.trim(), page = 1) }
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .testTag("crm_leads_search_input")
                            )
                        }

                        if (searchDraft.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    searchDraft = ""
                                    if (filter.search.isNotEmpty()) {
                                        viewModel.updateCrmLeadsFilter { it.copy(search = "", page = 1) }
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
                                .clickable(onClick = onOpenFilters)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("crm_open_filter_sheet_button"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Bộ lọc",
                                tint = if (activeFilterCount > 0) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            if (activeFilterCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEA580C))
                                        .testTag("crm_active_filter_badge"),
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

                        Box {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { moreMenuExpanded = true }
                                    .testTag("crm_more_actions_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Thao tác khác",
                                    tint = SemanticColors.TextSecondary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = moreMenuExpanded,
                                onDismissRequest = { moreMenuExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Khiếu nại ghi công") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        onOpenDisputes()
                                    },
                                    modifier = Modifier.testTag("crm_open_disputes_sheet_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("Bộ lọc đã lưu") },
                                    leadingIcon = {
                                        Icon(Icons.Default.BookmarkBorder, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        onOpenPresets()
                                    },
                                    modifier = Modifier.testTag("crm_open_presets_sheet_button")
                                )
                                DropdownMenuItem(
                                    text = { Text("Tải lại danh sách") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    onClick = {
                                        moreMenuExpanded = false
                                        viewModel.loadCrmLeads()
                                    },
                                    modifier = Modifier.testTag("crm_leads_refresh_button")
                                )
                            }
                        }
                    }
                }
            }

            // Row 3 (Single slim borderless tonal chip row): Manager pools OR 3-chip Triage for CRM_AGENT
            if (access.canManageCrm) {
                item(key = "crm_manager_pool_chips") {
                    val counts = leadsPage?.poolCounts
                    val commonLabel = if ((counts?.commonPoolQueued ?: 0) > 0) {
                        "Kho chung (${counts?.commonPoolQueued})"
                    } else {
                        "Kho chung"
                    }
                    val poolChips = listOf(
                        "MINE" to "Của tôi",
                        "COMMON_POOL" to commonLabel,
                        "ASSIGNED" to "Đã giao",
                        "STOP_CARE" to "Ngừng chăm sóc"
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("crm_contextual_chip_row")
                    ) {
                        items(poolChips, key = { it.first }) { (poolKey, label) ->
                            HrpTonalChip(
                                label = label,
                                selected = filter.poolView == poolKey,
                                onClick = {
                                    viewModel.updateCrmLeadsFilter {
                                        it.copy(
                                            poolView = poolKey,
                                            onlyWithPhone = if (poolKey == "COMMON_POOL") true else null,
                                            page = 1
                                        )
                                    }
                                },
                                testTag = "crm_pool_chip_$poolKey"
                            )
                        }
                    }
                }
            } else {
                item(key = "crm_agent_triage_chips") {
                    val triageOptions = listOf(
                        Triple("ALL", "Tất cả", !filter.onlyOverdue && filter.scheduleFilter == null),
                        Triple("OVERDUE", "Quá hạn", filter.onlyOverdue),
                        Triple("TODAY", "Hôm nay", !filter.onlyOverdue && filter.scheduleFilter == "TODAY")
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("crm_contextual_chip_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        triageOptions.forEach { (key, label, isSelected) ->
                            HrpTonalChip(
                                label = label,
                                selected = isSelected,
                                onClick = {
                                    viewModel.updateCrmLeadsFilter { cur ->
                                        when (key) {
                                            "OVERDUE" -> cur.copy(onlyOverdue = true, scheduleFilter = null, page = 1)
                                            "TODAY" -> cur.copy(onlyOverdue = false, scheduleFilter = "TODAY", page = 1)
                                            else -> cur.copy(onlyOverdue = false, scheduleFilter = null, page = 1)
                                        }
                                    }
                                },
                                testTag = "crm_agent_triage_$key"
                            )
                        }
                    }
                }
            }

            if (showSummaryStrip && activeFilterSummary.isNotBlank()) {
                item(key = "crm_active_filter_summary") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("crm_active_filter_strip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Đang lọc: $activeFilterSummary",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Xóa",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable {
                                    viewModel.updateCrmLeadsFilter { cur ->
                                        cur.copy(
                                            onlyOverdue = false,
                                            scheduleFilter = null,
                                            stage = null,
                                            tagIds = emptyList(),
                                            sourceBranchId = null,
                                            sourceChannelAccountId = null,
                                            page = 1
                                        )
                                    }
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                                .testTag("crm_clear_filters_button")
                        )
                    }
                }
            }

        if (error != null) {
            item(key = "crm_leads_error") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
                    HrpSoftTonalButton(
                        label = "Thử lại",
                        onClick = { viewModel.loadCrmLeads() },
                        minHeight = 40.dp,
                        cornerRadius = 10.dp
                    )
                }
            }
        }

        if (loading && leadsPage == null) {
            item(key = "crm_leads_loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(strokeWidth = 2.dp)
                }
            }
        } else {
            val items = leadsPage?.items.orEmpty()
            if (items.isEmpty()) {
                item(key = "crm_leads_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(20.dp)
                            .testTag("crm_leads_empty_state"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Chưa có hồ sơ phù hợp bộ lọc hiện tại",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Bấm Thêm Lead để nhập hồ sơ mới hoặc điều chỉnh bộ lọc tìm kiếm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(items, key = { it.careCycleId }) { lead ->
                    CrmTelesaleLeadCard(
                        lead = lead,
                        canManageCrm = access.canManageCrm,
                        viewModel = viewModel
                    )
                }

                leadsPage?.pagination?.let { pag ->
                    item(key = "crm_leads_pagination") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HrpSoftTonalButton(
                                label = "Trước",
                                onClick = {
                                    viewModel.updateCrmLeadsFilter { it.copy(page = (pag.page - 1).coerceAtLeast(1)) }
                                },
                                enabled = pag.page > 1 && !loading,
                                minHeight = 40.dp,
                                cornerRadius = 10.dp
                            )
                            Text(
                                text = "Trang ${pag.page} / ${pag.totalPages} · ${pag.totalCount} hồ sơ",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HrpSoftTonalButton(
                                label = "Sau",
                                onClick = {
                                    viewModel.updateCrmLeadsFilter { it.copy(page = pag.page + 1) }
                                },
                                enabled = pag.page < pag.totalPages && !loading,
                                minHeight = 40.dp,
                                cornerRadius = 10.dp
                            )
                        }
                    }
                }
            }
        }
        }

        HrpCompactFab(
            label = "Thêm Lead",
            onClick = onOpenNewLead,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("crm_open_new_lead_sheet_button")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CrmFiltersBottomSheet(
    catalogs: CrmCatalogs,
    filter: CrmLeadsFilterState,
    presets: List<CrmFilterPreset>,
    onApplyFilter: (
        onlyOverdue: Boolean,
        scheduleFilter: String?,
        stage: String?,
        tagIds: List<String>,
        sourceBranchId: String?,
        sourceChannelAccountId: String?
    ) -> Unit,
    onApplyPreset: (CrmFilterPreset) -> Unit,
    onOpenManagePresets: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftOnlyOverdue by remember(filter) { mutableStateOf(filter.onlyOverdue) }
    var draftScheduleFilter by remember(filter) { mutableStateOf(filter.scheduleFilter) }
    var draftStage by remember(filter) { mutableStateOf(filter.stage) }
    var draftTagIds by remember(filter) { mutableStateOf(filter.tagIds) }
    var draftSourceBranchId by remember(filter) { mutableStateOf(filter.sourceBranchId) }
    var draftSourceChannelAccountId by remember(filter) { mutableStateOf(filter.sourceChannelAccountId) }
    val activeTags = remember(catalogs.tags) { catalogs.tags.filter { it.active } }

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
                .testTag("crm_filter_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Bộ lọc CRM",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            // 1. Lịch gọi
            Text(
                text = "Lịch gọi",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CRM_SCHEDULE_OPTIONS.forEach { (schedKey, label) ->
                    val isSelected = if (schedKey == "OVERDUE") {
                        draftOnlyOverdue
                    } else {
                        !draftOnlyOverdue && draftScheduleFilter == schedKey
                    }
                    HrpTonalChip(
                        label = label,
                        selected = isSelected,
                        showSelectedCheck = true,
                        onClick = {
                            if (schedKey == "OVERDUE") {
                                draftOnlyOverdue = !draftOnlyOverdue
                                draftScheduleFilter = null
                            } else {
                                draftOnlyOverdue = false
                                draftScheduleFilter = if (draftScheduleFilter == schedKey) null else schedKey
                            }
                        },
                        testTag = "crm_schedule_chip_$schedKey"
                    )
                }
            }

            // 2. Giai đoạn
            Text(
                text = "Giai đoạn",
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CRM_STAGE_FILTER_OPTIONS.forEach { (stageKey, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = draftStage == stageKey,
                        showSelectedCheck = true,
                        onClick = { draftStage = stageKey },
                        testTag = "crm_stage_chip_${stageKey ?: "ALL"}"
                    )
                }
            }

            // 3. Chi nhánh nguồn & Fanpage / Kênh cụ thể
            if (catalogs.branches.isNotEmpty()) {
                val branchOptions = remember(catalogs.branches) {
                    buildList {
                        add(DropdownOptionItem(id = "", label = "Tất cả chi nhánh"))
                        catalogs.branches.forEach { b ->
                            val lbl = if (b.branchCode.isNotBlank()) {
                                "${b.displayName} (${b.branchCode})"
                            } else {
                                b.displayName
                            }
                            add(DropdownOptionItem(id = b.branchId, label = lbl))
                        }
                    }
                }
                val selectedBranchLabel = branchOptions
                    .firstOrNull { it.id == draftSourceBranchId.orEmpty() }
                    ?.label ?: "Tất cả chi nhánh"
                KeyedSelectDropdownField(
                    label = "Chi nhánh nguồn",
                    selectedLabel = selectedBranchLabel,
                    placeholder = "Tất cả chi nhánh",
                    options = branchOptions,
                    onSelect = { opt -> draftSourceBranchId = opt.id.takeIf { it.isNotEmpty() } },
                    testTag = "crm_filter_source_branch_dropdown"
                )
            }
            if (catalogs.channels.isNotEmpty()) {
                val channelOptions = remember(catalogs.channels) {
                    buildList {
                        add(DropdownOptionItem(id = "", label = "Tất cả Fanpage / Kênh"))
                        catalogs.channels.forEach { ch ->
                            val lbl = if (!ch.branchCode.isNullOrBlank()) {
                                "${ch.displayName} · ${ch.branchCode}"
                            } else {
                                ch.displayName
                            }
                            add(DropdownOptionItem(id = ch.channelAccountId, label = lbl))
                        }
                    }
                }
                val selectedChannelLabel = channelOptions
                    .firstOrNull { it.id == draftSourceChannelAccountId.orEmpty() }
                    ?.label ?: "Tất cả Fanpage / Kênh"
                KeyedSelectDropdownField(
                    label = "Fanpage / Kênh cụ thể",
                    selectedLabel = selectedChannelLabel,
                    placeholder = "Tất cả Fanpage / Kênh",
                    options = channelOptions,
                    onSelect = { opt -> draftSourceChannelAccountId = opt.id.takeIf { it.isNotEmpty() } },
                    testTag = "crm_filter_source_channel_dropdown"
                )
            }

            // 4. Nhãn màu
            if (activeTags.isNotEmpty()) {
                Text(
                    text = "Nhãn phân loại",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeTags.forEach { tag ->
                        val selected = tag.tagId in draftTagIds
                        CrmTagPill(
                            tag = tag,
                            selected = selected,
                            onClick = {
                                draftTagIds = if (selected) {
                                    draftTagIds.filterNot { it == tag.tagId }
                                } else {
                                    (draftTagIds + tag.tagId).distinct()
                                }
                            }
                        )
                    }
                }
            }

            // 4. Bộ lọc đã lưu (Presets)
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bộ lọc đã lưu",
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = onOpenManagePresets,
                    modifier = Modifier.testTag("crm_filter_manage_presets_button")
                ) {
                    Text("Quản lý")
                }
            }
            if (presets.isEmpty()) {
                Text(
                    text = "Chưa có bộ lọc đã lưu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        HrpTonalChip(
                            label = preset.name,
                            selected = false,
                            onClick = { onApplyPreset(preset) },
                            testTag = "crm_filter_preset_${preset.presetId}"
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HrpSoftTonalButton(
                    label = "Đặt lại",
                    onClick = {
                        draftOnlyOverdue = false
                        draftScheduleFilter = null
                        draftStage = null
                        draftTagIds = emptyList()
                        draftSourceBranchId = null
                        draftSourceChannelAccountId = null
                    },
                    minHeight = 44.dp,
                    cornerRadius = 12.dp,
                    testTag = "crm_filter_reset_button",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onApplyFilter(
                            draftOnlyOverdue,
                            draftScheduleFilter,
                            draftStage,
                            draftTagIds,
                            draftSourceBranchId,
                            draftSourceChannelAccountId
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(44.dp)
                        .testTag("crm_filter_apply_button")
                ) {
                    Text("Áp dụng", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Calm, breathable Telesale Lead Card (`16.dp` radius, whisper `0.5.dp` hairline, sleek inline tonal actions).
 * Hides `Gọi` (`tel:`) whenever `lead.phoneMasked == true` or phone is non-dialable,
 * and redacts Vendor origin for `CRM_AGENT`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrmTelesaleLeadCard(
    lead: CrmCareCycleItem,
    canManageCrm: Boolean,
    viewModel: MiniBiViewModel
) {
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme
    val isLightSurface = colorScheme.surface.luminance() > 0.5f
    val canDial = CrmContract.isDialablePhone(
        rawPhone = lead.primaryPhone,
        phoneMasked = lead.phoneMasked,
        isPureBodViewer = false
    )
    val protectionBadge = remember(lead.assignmentOrigin, lead.priorityReclaimDueAt) {
        CrmContract.formatPriorityProtectionBadgeVi(lead.assignmentOrigin, lead.priorityReclaimDueAt)
    }
    val (stageBg, stageFg) = remember(lead.stage) { crmStageBadgeColors(lead.stage) }
    val originText = remember(
        canManageCrm,
        lead.offboardingOriginKind,
        lead.offboardingPartnerName,
        lead.latestSourceChannel
    ) {
        when {
            canManageCrm && lead.offboardingOriginKind == "VENDOR" ->
                if (!lead.offboardingPartnerName.isNullOrBlank()) {
                    "Nguồn Vendor · ${lead.offboardingPartnerName}"
                } else {
                    "Nguồn Vendor"
                }
            lead.offboardingOriginKind == "HRP_CTV" -> "NLĐ nghỉ · CTV"
            lead.latestSourceChannel != null -> CrmContract.sourceChannelLabelVi(lead.latestSourceChannel)
            else -> null
        }
    }
    val workerCodeClean = lead.workerCode?.trim()?.takeIf { it.isNotEmpty() }
    val fanpageBranchBadge = remember(lead.sourceChannelName, lead.sourceBranchName) {
        listOf(lead.sourceChannelName, lead.sourceBranchName)
            .mapNotNull { it?.trim()?.takeIf { s -> s.isNotEmpty() } }
            .joinToString(" · ")
            .takeIf { it.isNotEmpty() }
    }
    val adsSummary = remember(lead.latestEntryType, lead.latestFbCampaignName, lead.latestAdName, lead.latestAdId) {
        CrmContract.formatCrmAdsSummary(
            entryType = lead.latestEntryType,
            campaignName = lead.latestFbCampaignName,
            adName = lead.latestAdName,
            adId = lead.latestAdId
        )
    }
    val leadListEntryChip = remember(lead.latestEntryType, adsSummary.entryTypeLabel) {
        if (lead.latestEntryType?.trim().equals("ORGANIC_INBOX", ignoreCase = true)) {
            null
        } else {
            adsSummary.entryTypeLabel
        }
    }
    val hasFanpageAttributionRow = fanpageBranchBadge != null ||
        lead.unconfiguredFacebookPage ||
        leadListEntryChip != null
    val hasCriticalBadge = lead.intakeStatus?.hasMismatch == true ||
        !lead.intakeStatus?.openDisputeId.isNullOrBlank() ||
        protectionBadge != null ||
        !lead.stopCareProposedAt.isNullOrBlank() ||
        lead.hasNewInboundTouch ||
        lead.reappliedAfterDnc
    val hasWorkerOrOrigin = workerCodeClean != null || originText != null
    val hasTags = lead.tags.isNotEmpty()
    val hasProjectOrDue = !lead.targetProjectName.isNullOrBlank() || !lead.nextActionDueAt.isNullOrBlank()

    // Anchor compact action pills on the status-badge row (e.g. `Web/OA mới tương tác`), or pair cleanly with existing row below
    val actionsAnchor = when {
        hasCriticalBadge -> "CRITICAL"
        hasProjectOrDue -> "PROJECT"
        hasTags -> "TAGS"
        hasWorkerOrOrigin -> "WORKER"
        else -> "PHONE"
    }

    val callBg = if (isLightSurface) Color(0xFFECFDF5) else SemanticColors.SuccessDark.copy(alpha = 0.16f)
    val callFg = if (isLightSurface) Color(0xFF047857) else SemanticColors.SuccessDark
    val neutralBg = if (isLightSurface) Color(0xFFF1F5F9) else colorScheme.surfaceVariant.copy(alpha = 0.72f)
    val neutralFg = if (isLightSurface) Color(0xFF334155) else colorScheme.onSurface

    @Composable
    fun InlineLeadActionsCluster() {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (canDial) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = callBg,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            launchCrmDialer(
                                context = context,
                                viewModel = viewModel,
                                careCycleId = lead.careCycleId,
                                leadName = lead.fullName,
                                rawPhone = lead.primaryPhone,
                                phoneMasked = lead.phoneMasked,
                                expectedVersion = lead.version
                            )
                        }
                        .testTag("crm_lead_call_${lead.careCycleId}")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = callFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Gọi",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = callFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            if (CrmContract.canQuickMoveStage(lead.stage)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = neutralBg,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            viewModel.openManualCrmQuickLog(
                                careCycleId = lead.careCycleId,
                                leadName = lead.fullName,
                                phoneDisplay = lead.primaryPhone.orEmpty(),
                                expectedVersion = lead.version
                            )
                        }
                        .testTag("crm_lead_quicklog_${lead.careCycleId}")
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EditNote,
                            contentDescription = null,
                            tint = neutralFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Ghi nhanh",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = neutralFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = neutralBg,
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { viewModel.openCrmLeadDetail(lead.careCycleId) }
                        .testTag("crm_lead_detail_btn_${lead.careCycleId}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = "Chi tiết",
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.SemiBold,
                            color = neutralFg,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface(cornerRadius = 16.dp)
            .clickable { viewModel.openCrmLeadDetail(lead.careCycleId) }
            .padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 10.dp)
            .testTag("crm_lead_card_${lead.careCycleId}"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Line 1: Full lead name + 1 calm tonal stage pill on the right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = lead.fullName,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = if (isLightSurface) SemanticColors.TextPrimary else colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            HrpStatusBadge(
                text = CrmContract.stageLabelVi(lead.stage),
                containerColor = stageBg,
                contentColor = stageFg
            )
        }

        // Line 2: Clean tabular phone number (paired with inline actions only if card has no lower rows)
        val phoneText = lead.primaryPhone?.trim()?.takeIf { it.isNotEmpty() }
        val phoneColor = when {
            phoneText == null -> SemanticColors.TextMuted
            lead.phoneMasked -> SemanticColors.TextMuted
            isLightSurface -> Color(0xFF1E293B)
            else -> colorScheme.onSurface
        }
        if (actionsAnchor == "PHONE") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = phoneText ?: "Chưa có SĐT",
                    style = MaterialTheme.typography.bodyMedium.tabularNums().copy(fontSize = 14.sp),
                    fontWeight = if (phoneText != null && !lead.phoneMasked) FontWeight.Medium else FontWeight.Normal,
                    color = phoneColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                InlineLeadActionsCluster()
            }
        } else {
            Text(
                text = phoneText ?: "Chưa có SĐT",
                style = MaterialTheme.typography.bodyMedium.tabularNums().copy(fontSize = 14.sp),
                fontWeight = if (phoneText != null && !lead.phoneMasked) FontWeight.Medium else FontWeight.Normal,
                color = phoneColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasWorkerOrOrigin) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (workerCodeClean != null) {
                        Text(
                            text = workerCodeClean,
                            style = MaterialTheme.typography.labelSmall.tabularNums().copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Medium,
                            color = SemanticColors.TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.testTag("crm_lead_worker_code_${lead.careCycleId}")
                        )
                    }
                    if (workerCodeClean != null && originText != null) {
                        Text(
                            text = " · ",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            color = SemanticColors.TextMuted,
                            maxLines = 1
                        )
                    }
                    if (originText != null) {
                        Text(
                            text = originText,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                            fontWeight = FontWeight.Normal,
                            color = SemanticColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
                if (actionsAnchor == "WORKER") {
                    InlineLeadActionsCluster()
                }
            }
        }

        if (hasFanpageAttributionRow) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                fanpageBranchBadge?.let { badgeText ->
                    HrpStatusBadge(
                        text = badgeText,
                        containerColor = SemanticColors.InfoBg,
                        contentColor = SemanticColors.InfoText,
                        modifier = Modifier.testTag("crm_lead_fanpage_branch_badge_${lead.careCycleId}")
                    )
                }
                if (lead.unconfiguredFacebookPage) {
                    HrpStatusBadge(
                        text = "Page chưa gắn CN",
                        containerColor = SemanticColors.WarningBg,
                        contentColor = SemanticColors.WarningText,
                        modifier = Modifier.testTag("crm_lead_unconfigured_page_badge_${lead.careCycleId}")
                    )
                }
                leadListEntryChip?.let { chipText ->
                    HrpStatusBadge(
                        text = chipText,
                        containerColor = SemanticColors.ChipNeutralBg,
                        contentColor = SemanticColors.TextSecondary,
                        modifier = Modifier.testTag("crm_lead_entry_type_chip_${lead.careCycleId}")
                    )
                }
            }
        }

        // Delicate alert micro-badges (e.g. `Web/OA mới tương tác`) paired horizontally with compact `[Gọi]` + `[Ghi nhanh]` pills on the right
        if (hasCriticalBadge) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (lead.intakeStatus?.hasMismatch == true || !lead.intakeStatus?.openDisputeId.isNullOrBlank()) {
                        HrpStatusBadge(
                            text = if (!lead.intakeStatus?.openDisputeId.isNullOrBlank()) {
                                CrmContract.qldaDisputeStatusLabelVi(lead.intakeStatus?.openDisputeQldaStatus)
                            } else {
                                "Lệch tiếp nhận dự án"
                            },
                            containerColor = SemanticColors.ErrorBg,
                            contentColor = SemanticColors.ErrorText
                        )
                    }
                    protectionBadge?.let { (text, expired) ->
                        HrpStatusBadge(
                            text = text,
                            containerColor = if (expired) SemanticColors.ErrorBg else SemanticColors.InfoBg,
                            contentColor = if (expired) SemanticColors.ErrorText else SemanticColors.InfoText
                        )
                    }
                    if (!lead.stopCareProposedAt.isNullOrBlank()) {
                        HrpStatusBadge(
                            text = "Đề xuất ngừng chăm sóc",
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText
                        )
                    }
                    if (lead.hasNewInboundTouch) {
                        HrpStatusBadge(
                            text = "Web/OA mới tương tác",
                            containerColor = SemanticColors.SuccessBg,
                            contentColor = SemanticColors.SuccessText
                        )
                    }
                    if (lead.reappliedAfterDnc) {
                        HrpStatusBadge(
                            text = "Ứng tuyển lại sau ngừng liên hệ",
                            containerColor = SemanticColors.InfoBg,
                            contentColor = SemanticColors.InfoText
                        )
                    }
                }
                if (actionsAnchor == "CRITICAL") {
                    InlineLeadActionsCluster()
                }
            }
        }

        if (hasTags) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    lead.tags.forEach { tag ->
                        CrmTagPill(tag = tag)
                    }
                }
                if (actionsAnchor == "TAGS") {
                    InlineLeadActionsCluster()
                }
            }
        }

        if (adsSummary.headline != null) {
            Text(
                text = "Quảng cáo: ${adsSummary.headline}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                fontWeight = FontWeight.Medium,
                color = SemanticColors.InfoText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("crm_lead_ads_headline_${lead.careCycleId}")
            )
        }

        // Clean 1-line project name (+ optional callback date), paired with inline action pills when card has no status badges
        if (hasProjectOrDue) {
            val metaParts = buildList {
                lead.targetProjectName?.trim()?.takeIf { it.isNotEmpty() }?.let { add(it) }
                lead.nextActionDueAt?.takeIf { it.isNotBlank() }?.let {
                    add("Hẹn ${HomeContract.formatShortDateVi(it)}")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = metaParts.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.tabularNums().copy(fontSize = 13.sp),
                    color = SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (actionsAnchor == "PROJECT") {
                    InlineLeadActionsCluster()
                }
            }
        }

        val tsSummary = remember(lead.latestSourceAt, lead.createdAt, lead.assignedAt, lead.lastAttemptAt, lead.lastMeaningfulTouchAt, lead.queueState) {
            CrmContract.buildLeadTimestampsSummary(lead)
        }
        val tsParts = buildList {
            tsSummary.sourceText?.let { add(it) }
            tsSummary.assignedText?.let { add(it) }
            tsSummary.touchText?.let { add(it) }
        }
        if (tsParts.isNotEmpty()) {
            Text(
                text = tsParts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall.tabularNums().copy(fontSize = 11.5.sp),
                color = if (tsSummary.isUncontactedAssigned && tsSummary.sourceText == null) {
                    SemanticColors.WarningText
                } else {
                    SemanticColors.TextSecondary
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("crm_lead_timestamps_${lead.careCycleId}")
            )
        }
    }
}

/**
 * Auto-Pop & Manual Quick-Log Call Outcome Bottom Sheet (`POST /api/crm/leads/{careCycleId}/attempts`).
 * Hides DNC & `CLOSED_NO_CONVERT` for `CRM_AGENT` (`!canManageCrm`).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CrmQuickLogBottomSheet(
    target: PendingCrmDialSession,
    canManageCrm: Boolean,
    busy: Boolean,
    onSubmit: (CrmRecordAttemptInput) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var channel by remember(target.careCycleId) { mutableStateOf("CALL") }
    val outcomes = remember(canManageCrm) { CrmContract.visibleOutcomesForRole(canManageCrm) }
    var outcomeCode by remember(target.careCycleId) { mutableStateOf(outcomes.first().first) }
    var callbackPreset by remember(target.careCycleId) { mutableStateOf<String?>(null) }
    var newStage by remember(target.careCycleId) { mutableStateOf<String?>(null) }
    var markDnc by remember(target.careCycleId) { mutableStateOf(false) }
    var summaryNote by remember(target.careCycleId) { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .verticalScroll(rememberScrollState())
                .testTag("crm_quick_log_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Ghi nhanh kết quả liên hệ",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = buildString {
                        append(target.leadDisplayName)
                        if (target.phoneDisplay.isNotBlank()) append(" · ${target.phoneDisplay}")
                    },
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "Kênh liên hệ",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CrmContract.ATTEMPT_CHANNELS.forEach { (key, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = channel == key,
                            showSelectedCheck = true,
                            onClick = { channel = key },
                            testTag = "crm_quicklog_channel_$key"
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "Kết quả liên hệ",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    outcomes.forEach { (code, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = outcomeCode == code,
                            showSelectedCheck = true,
                            onClick = { outcomeCode = code },
                            testTag = "crm_quicklog_outcome_$code"
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "Lịch hẹn gọi lại",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        null to "Không đặt hẹn",
                        "PLUS_2H" to "+2 giờ",
                        "TODAY_15H" to "Chiều nay 15:00",
                        "TOMORROW_9H" to "Sáng mai 09:00"
                    ).forEach { (preset, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = callbackPreset == preset,
                            showSelectedCheck = true,
                            onClick = { callbackPreset = preset },
                            testTag = "crm_quicklog_callback_${preset ?: "NONE"}"
                        )
                    }
                }
            }

            val stageOptions = remember(canManageCrm) {
                buildList {
                    add(null to "Giữ nguyên / Tự động")
                    add("CONTACTING" to "Đang chăm sóc")
                    add("INTERVIEW_SCHEDULED" to "Hẹn phỏng vấn")
                    if (canManageCrm) {
                        add("CLOSED_NO_CONVERT" to "Đóng không chuyển đổi")
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(
                    text = "Cập nhật giai đoạn",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    stageOptions.forEach { (st, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = newStage == st,
                            showSelectedCheck = true,
                            onClick = { newStage = st },
                            testTag = "crm_quicklog_stage_${st ?: "AUTO"}"
                        )
                    }
                }
            }

            if (canManageCrm) {
                HrpTonalToggleRow(
                    label = "Ngừng liên hệ theo yêu cầu khách hàng",
                    checked = markDnc,
                    onCheckedChange = { markDnc = it },
                    checkedTrackColor = SemanticColors.ErrorLight,
                    testTag = "crm_quicklog_dnc_toggle"
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ghi chú trao đổi",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                HrpSoftTextArea(
                    value = summaryNote,
                    onValueChange = { summaryNote = it.take(2000) },
                    placeholder = "Nhập ghi chú trao đổi với khách hàng…",
                    minLines = 2,
                    inputTestTag = "crm_quicklog_note_input"
                )
            }

            Button(
                onClick = {
                    val nextDueIso = callbackPreset?.let { CrmContract.buildCallbackPresetIso(it) }
                    onSubmit(
                        CrmRecordAttemptInput(
                            expectedVersion = target.expectedVersion,
                            channel = channel,
                            direction = "OUTBOUND",
                            outcomeCode = outcomeCode,
                            summaryNote = summaryNote.trim().takeIf { it.isNotEmpty() },
                            nextActionDueAt = nextDueIso,
                            newStage = newStage,
                            markDoNotContact = canManageCrm && markDnc
                        )
                    )
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("crm_quicklog_submit_button")
            ) {
                Text(
                    text = if (busy) "Đang lưu…" else "Lưu kết quả liên hệ",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * `+ Thêm Lead` Sheet with debounced `POST /api/crm/leads/phone-check` (0 CCCD exposure) + `POST /api/crm/leads`.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CrmNewLeadBottomSheet(
    catalogs: CrmCatalogs,
    phoneCheckResult: CrmPhoneCheckResult?,
    phoneCheckLoading: Boolean,
    busy: Boolean,
    onPhoneChanged: (String) -> Unit,
    onSubmit: (CrmCreateLeadInput) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var phone by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var sourceChannel by remember { mutableStateOf("MANUAL") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var demandNote by remember { mutableStateOf("") }
    var assignToSelf by remember { mutableStateOf(true) }
    var isSharedPhone by remember { mutableStateOf(false) }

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
                .testTag("crm_new_lead_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Thêm hồ sơ khách hàng mới", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it.take(20)
                    onPhoneChanged(phone)
                },
                label = { Text("Số điện thoại Việt Nam *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_new_lead_phone_input")
            )

            if (phoneCheckLoading) {
                Text("Đang kiểm tra trùng số điện thoại…", style = MaterialTheme.typography.labelSmall)
            }
            phoneCheckResult?.let { check ->
                check.existingCrm?.takeIf { it.exists }?.let { ex ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SemanticColors.WarningBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val ownerNote = ex.assignedDisplayName?.let { " · Nhân viên phụ trách: $it" }.orEmpty()
                        Text(
                            text = "Số điện thoại đã có trong CRM$ownerNote" +
                                if (ex.isProtected) " (đang trong thời hạn bảo hộ)." else ".",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.WarningText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                check.formerWorker?.let { fw ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SemanticColors.InfoBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = buildString {
                                append("NLĐ từng làm việc: ${fw.displayName}")
                                fw.workerCode?.takeIf { it.isNotBlank() }?.let { append(" ($it)") }
                                fw.lastProjectName?.takeIf { it.isNotBlank() }?.let { append(" · Dự án gần nhất: $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.InfoText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    if (fullName.isBlank() && fw.displayName.isNotBlank()) {
                        LaunchedEffect(fw.workerId) {
                            if (fullName.isBlank()) fullName = fw.displayName
                        }
                    }
                }
            }

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it.take(160) },
                label = { Text("Họ và tên khách hàng *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_new_lead_name_input")
            )

            Text(
                text = "Nguồn tiếp nhận",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CrmContract.MANUAL_LEAD_SOURCE_OPTIONS.forEach { (key, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = sourceChannel == key,
                        showSelectedCheck = true,
                        onClick = { sourceChannel = key }
                    )
                }
            }

            if (catalogs.projects.isNotEmpty()) {
                Text(
                    text = "Dự án quan tâm",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(catalogs.projects.filter { it.active }.take(20), key = { it.projectId }) { prj ->
                        HrpTonalChip(
                            label = prj.displayName,
                            selected = selectedProjectId == prj.projectId,
                            showSelectedCheck = true,
                            onClick = {
                                selectedProjectId = if (selectedProjectId == prj.projectId) null else prj.projectId
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ghi chú nhu cầu tìm việc",
                    style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                HrpSoftTextArea(
                    value = demandNote,
                    onValueChange = { demandNote = it.take(1000) },
                    placeholder = "Nhập ghi chú nhu cầu tìm việc…",
                    minLines = 2
                )
            }

            HrpTonalToggleRow(
                label = "Giao ngay cho tôi chăm sóc sau khi tạo",
                checked = assignToSelf,
                onCheckedChange = { assignToSelf = it }
            )
            HrpTonalToggleRow(
                label = "Số điện thoại dùng chung (vợ/chồng/người thân cùng số)",
                checked = isSharedPhone,
                onCheckedChange = { isSharedPhone = it }
            )

            Button(
                onClick = {
                    onSubmit(
                        CrmCreateLeadInput(
                            fullName = fullName,
                            phone = phone,
                            sourceChannel = sourceChannel,
                            desiredProjectId = selectedProjectId,
                            demandNote = demandNote.trim().takeIf { it.isNotEmpty() },
                            assignToSelf = assignToSelf,
                            isSharedPhone = isSharedPhone
                        )
                    )
                },
                enabled = !busy,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("crm_new_lead_submit_button")
            ) {
                Text(
                    text = if (busy) "Đang lưu…" else "Tạo hồ sơ khách hàng",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Hồ sơ 360° Bottom Sheet (`GET /api/crm/leads/{careCycleId}`):
 * - Contact & protection summary, `Gọi` (hidden when `phoneMasked`), Quick-Log
 * - 10-Color Tags (`POST /api/crm/leads/tags`)
 * - Appointments (`POST /api/crm/leads/{careCycleId}/appointments` for BOTH create & update — NO `PATCH`!)
 * - `Chốt nhận việc theo CCCD (12 số)` (`POST /api/crm/leads/{careCycleId}/convert-tier1`) reusing `CccdQrScannerDialog` 100%!
 * - Stop-Care (`POST /api/crm/leads/stop-care` — 4 reasons for Agent, 5 for Manager)
 * - Attribution Dispute trigger & Contact History Timeline
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CrmLead360BottomSheet(
    detail: CrmCareCycleDetail,
    access: CrmAccess,
    catalogs: CrmCatalogs,
    busy: Boolean,
    viewModel: MiniBiViewModel,
    onOpenDisputeForLead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cycle = detail.cycle
    val canDial = CrmContract.isDialablePhone(cycle.primaryPhone, cycle.phoneMasked, false)
    val embeddedThread by viewModel.crmLeadEmbeddedThread.collectAsStateWithLifecycle()
    val embeddedThreadLoading by viewModel.crmLeadEmbeddedThreadLoading.collectAsStateWithLifecycle()

    // Tags local selection
    var selectedTagIds by remember(cycle.careCycleId, cycle.tags) {
        mutableStateOf(cycle.tags.map { it.tagId }.toSet())
    }

    // Appointment form state
    var apptKind by remember(cycle.careCycleId) { mutableStateOf("INTERVIEW") }
    var apptPreset by remember(cycle.careCycleId) { mutableStateOf("TOMORROW_9H") }
    var apptProjectId by remember(cycle.careCycleId, cycle.targetProjectId) { mutableStateOf(cycle.targetProjectId) }
    var apptHandoffPhone by remember(cycle.careCycleId) { mutableStateOf("") }
    var apptNote by remember(cycle.careCycleId) { mutableStateOf("") }

    // CCCD Convert form state + 100% reuse of `CccdQrScannerDialog`
    val linkedProfile = detail.linkedWorkerProfile
    val hasLinkedCccd = linkedProfile?.hasCccd12 == true
    var useLinkedWorkerCccd by remember(cycle.careCycleId, hasLinkedCccd) { mutableStateOf(hasLinkedCccd) }
    var convertProjectId by remember(cycle.careCycleId, cycle.targetProjectId, apptProjectId) {
        mutableStateOf(apptProjectId ?: cycle.targetProjectId)
    }
    var cccdInput by remember(cycle.careCycleId) { mutableStateOf("") }
    var cccdNameInput by remember(cycle.careCycleId, detail.contact.fullName) { mutableStateOf(detail.contact.fullName) }
    var cccdDobUi by remember(cycle.careCycleId) { mutableStateOf("") }
    var cccdGender by remember(cycle.careCycleId, detail.contact.gender) {
        mutableStateOf(CrmContract.normalizeWorkerGenderOrNull(detail.contact.gender).orEmpty())
    }
    var cccdSecondaryPhone by remember(cycle.careCycleId) { mutableStateOf("") }
    var cccdAddress by remember(cycle.careCycleId, detail.contact.areaText) { mutableStateOf(detail.contact.areaText.orEmpty()) }
    var cccdHandoffNote by remember(cycle.careCycleId) { mutableStateOf("") }
    var convertValidationError by remember(cycle.careCycleId) { mutableStateOf<String?>(null) }
    var showCccdScanner by remember(cycle.careCycleId) { mutableStateOf(false) }

    // Mismatch inline dispute dialog state
    var showInlineDisputeDialog by remember { mutableStateOf(false) }
    var inlineDisputeReason by remember { mutableStateOf("") }

    // Stop-Care form state
    val stopCareReasons = remember(access.canManageCrm) {
        CrmContract.visibleStopCareReasonsForRole(access.canManageCrm)
    }
    var stopCareReason by remember(stopCareReasons) { mutableStateOf(stopCareReasons.first().first) }
    var stopCareNote by remember { mutableStateOf("") }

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
                .testTag("crm_lead_360_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            val resolvedWorkerCode = detail.contact.workerCode
                ?: cycle.workerCode
                ?: linkedProfile?.workerCode
            val isLightSurface360 = MaterialTheme.colorScheme.surface.luminance() > 0.5f
            val (stageBg360, stageFg360) = remember(cycle.stage) { crmStageBadgeColors(cycle.stage) }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(detail.contact.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = cycle.primaryPhone ?: "Chưa có SĐT",
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            color = if (cycle.primaryPhone.isNullOrBlank() || cycle.phoneMasked) {
                                SemanticColors.TextMuted
                            } else if (isLightSurface360) {
                                Color(0xFF1E293B)
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (!resolvedWorkerCode.isNullOrBlank()) {
                            HrpStatusBadge(
                                text = resolvedWorkerCode,
                                containerColor = SemanticColors.InfoBg,
                                contentColor = SemanticColors.InfoText,
                                modifier = Modifier.testTag("crm_360_worker_code_badge")
                            )
                        }
                    }
                }
                HrpStatusBadge(
                    text = CrmContract.stageLabelVi(cycle.stage),
                    containerColor = stageBg360,
                    contentColor = stageFg360
                )
            }

            val leadSourcesNewestFirst = remember(detail.leadSources) {
                detail.leadSources.sortedByDescending { it.capturedAt }
            }
            val headerFanpageName = remember(cycle.sourceChannelName, leadSourcesNewestFirst) {
                cycle.sourceChannelName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: leadSourcesNewestFirst.firstNotNullOfOrNull { it.rawContext?.resolvedPageName }
            }
            val headerAdsSummary = remember(
                leadSourcesNewestFirst,
                cycle.latestEntryType,
                cycle.latestFbCampaignName,
                cycle.latestAdName,
                cycle.latestAdId
            ) {
                val latestAdsCtx = leadSourcesNewestFirst
                    .mapNotNull { it.rawContext }
                    .firstOrNull { it.hasAdsAttribution }
                if (latestAdsCtx != null) {
                    CrmContract.formatCrmAdsSummary(
                        entryType = latestAdsCtx.entryType ?: cycle.latestEntryType,
                        campaignName = latestAdsCtx.fbCampaignName,
                        adName = latestAdsCtx.adName,
                        quangCao = latestAdsCtx.quangCao,
                        adId = latestAdsCtx.adId,
                        quangCaoId = latestAdsCtx.quangCaoId
                    )
                } else {
                    CrmContract.formatCrmAdsSummary(
                        entryType = cycle.latestEntryType,
                        campaignName = cycle.latestFbCampaignName,
                        adName = cycle.latestAdName,
                        adId = cycle.latestAdId
                    )
                }
            }
            if (headerFanpageName != null || headerAdsSummary.headline != null || cycle.unconfiguredFacebookPage) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    headerFanpageName?.let { pageName ->
                        HrpStatusBadge(
                            text = pageName,
                            containerColor = SemanticColors.InfoBg,
                            contentColor = SemanticColors.InfoText,
                            modifier = Modifier.testTag("crm_360_fanpage_badge")
                        )
                    }
                    if (cycle.unconfiguredFacebookPage) {
                        HrpStatusBadge(
                            text = "Page chưa gắn CN",
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText,
                            modifier = Modifier.testTag("crm_360_unconfigured_page_badge")
                        )
                    }
                    headerAdsSummary.headline?.let { headline ->
                        HrpStatusBadge(
                            text = "Quảng cáo: $headline",
                            containerColor = SemanticColors.ChipNeutralBg,
                            contentColor = SemanticColors.TextPrimary,
                            modifier = Modifier.testTag("crm_360_ads_badge")
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (canDial) {
                    HrpSoftTonalButton(
                        label = "Gọi",
                        leadingIcon = Icons.Default.Call,
                        containerColor = if (isLightSurface360) Color(0xFFECFDF5) else SemanticColors.SuccessDark.copy(alpha = 0.16f),
                        contentColor = if (isLightSurface360) Color(0xFF047857) else SemanticColors.SuccessDark,
                        minHeight = 40.dp,
                        cornerRadius = 10.dp,
                        onClick = {
                            launchCrmDialer(
                                context = context,
                                viewModel = viewModel,
                                careCycleId = cycle.careCycleId,
                                leadName = detail.contact.fullName,
                                rawPhone = cycle.primaryPhone,
                                phoneMasked = cycle.phoneMasked,
                                expectedVersion = cycle.version
                            )
                        },
                        testTag = "crm_360_call_button"
                    )
                }
                if (CrmContract.canQuickMoveStage(cycle.stage)) {
                    HrpSoftTonalButton(
                        label = "Ghi nhanh",
                        leadingIcon = Icons.Default.EditNote,
                        minHeight = 40.dp,
                        cornerRadius = 10.dp,
                        onClick = {
                            viewModel.openManualCrmQuickLog(
                                careCycleId = cycle.careCycleId,
                                leadName = detail.contact.fullName,
                                phoneDisplay = cycle.primaryPhone.orEmpty(),
                                expectedVersion = cycle.version
                            )
                        }
                    )
                }
                HrpSoftTonalButton(
                    label = "Khiếu nại ghi công",
                    minHeight = 40.dp,
                    cornerRadius = 10.dp,
                    onClick = { onOpenDisputeForLead(cycle.careCycleId) },
                    testTag = "crm_360_dispute_button"
                )
            }

            // Embedded Omnichannel Chat Section (`GET /api/crm/inbox/thread?care_cycle_id={careCycleId}&limit=15`)
            CrmLead360EmbeddedChatSection(
                detail = detail,
                embeddedThread = embeddedThread,
                loading = embeddedThreadLoading,
                busy = busy,
                viewModel = viewModel,
                onNavigateToConversation = { convId ->
                    viewModel.closeCrmLeadDetail()
                    viewModel.openCrmHub(tab = "inbox", conversationId = convId)
                }
            )

            // PR #99 Intake Mismatch / Dispute 3-Button Card
            val intakeStatus = detail.intakeStatus ?: cycle.intakeStatus
            if (intakeStatus != null && (intakeStatus.hasMismatch || !intakeStatus.openDisputeId.isNullOrBlank())) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 12.dp, containerColor = SemanticColors.WarningBg)
                        .padding(12.dp)
                        .testTag("crm_360_mismatch_dispute_card"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (!intakeStatus.openDisputeId.isNullOrBlank()) "Đang khiếu nại ghi công" else "Cảnh báo lệch tiếp nhận dự án",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.ErrorText
                        )
                        HrpStatusBadge(
                            text = CrmContract.conversionStatusLabelVi(intakeStatus.conversionStatus),
                            containerColor = SemanticColors.SurfaceLight,
                            contentColor = SemanticColors.TextPrimary
                        )
                    }
                    val compareLine = buildString {
                        intakeStatus.targetProjectName?.let { append("Dự kiến: $it") }
                        intakeStatus.actualProjectName?.let {
                            if (isNotEmpty()) append(" · ")
                            append("Thực tế: $it")
                        }
                        intakeStatus.actualRecruiterName?.let {
                            if (isNotEmpty()) append(" · ")
                            append("NVTD: $it")
                        }
                    }
                    if (compareLine.isNotBlank()) {
                        Text(compareLine, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextPrimary)
                    }
                    intakeStatus.intakeConfirmationStatus?.let { conf ->
                        Text(
                            text = "Đầu vào: ${CrmContract.intakeConfirmationLabelVi(conf)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                    if (!intakeStatus.openDisputeQldaStatus.isNullOrBlank()) {
                        Text(
                            text = "Phản hồi QLDA: ${CrmContract.qldaDisputeStatusLabelVi(intakeStatus.openDisputeQldaStatus)}" +
                                (intakeStatus.openDisputeQldaNote?.let { " — $it" }.orEmpty()),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        HrpSoftTonalButton(
                            label = "Đồng ý kết quả",
                            onClick = { viewModel.acknowledgeCrmMismatch(cycle.careCycleId) },
                            enabled = !busy && intakeStatus.openDisputeId.isNullOrBlank() && intakeStatus.canAcknowledgeOrDispute,
                            containerColor = SemanticColors.SurfaceLight,
                            contentColor = SemanticColors.TextPrimary,
                            minHeight = 38.dp,
                            cornerRadius = 10.dp,
                            testTag = "crm_360_ack_mismatch_button"
                        )
                        Button(
                            onClick = {
                                if (!intakeStatus.candidateEntryId.isNullOrBlank()) {
                                    inlineDisputeReason = ""
                                    showInlineDisputeDialog = true
                                } else {
                                    onOpenDisputeForLead(cycle.careCycleId)
                                }
                            },
                            enabled = !busy && intakeStatus.openDisputeId.isNullOrBlank(),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .testTag("crm_360_open_mismatch_dispute_button")
                        ) {
                            Text("Khiếu nại ghi công", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        HrpSoftTonalButton(
                            label = "Kiểm tra lại",
                            onClick = { viewModel.recheckCrmDispute(cycle.careCycleId) },
                            enabled = !busy,
                            containerColor = SemanticColors.SurfaceLight,
                            contentColor = SemanticColors.TextPrimary,
                            minHeight = 38.dp,
                            cornerRadius = 10.dp,
                            testTag = "crm_360_recheck_dispute_button"
                        )
                    }
                }
            }

            // 1. 10-Color Tags Section
            if (catalogs.tags.isNotEmpty()) {
                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                Text("Danh mục Tag Chăm sóc Phân màu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    catalogs.tags.filter { it.active }.forEach { tag ->
                        val selected = tag.tagId in selectedTagIds
                        CrmTagPill(
                            tag = tag,
                            selected = selected,
                            onClick = {
                                selectedTagIds = if (selected) selectedTagIds - tag.tagId else selectedTagIds + tag.tagId
                            }
                        )
                    }
                }
                HrpSoftTonalButton(
                    label = "Lưu Tag chăm sóc",
                    onClick = {
                        viewModel.submitCrmCycleTags(
                            careCycleId = cycle.careCycleId,
                            tagIds = selectedTagIds.toList(),
                            mode = "SET"
                        )
                    },
                    enabled = !busy,
                    minHeight = 40.dp,
                    cornerRadius = 10.dp,
                    testTag = "crm_360_save_tags_button"
                )
            }

            // 2. Appointments (`POST /api/crm/leads/{careCycleId}/appointments` ONLY — NO `PATCH`!)
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            Text("Đặt lịch gọi lại & Hẹn phỏng vấn", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            detail.appointments.forEach { ap ->
                val kindVi = CrmContract.APPOINTMENT_KINDS.firstOrNull { it.first == ap.appointmentKind }?.second ?: "Lịch hẹn"
                val statusVi = CrmContract.appointmentStatusLabelVi(ap.status)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "$kindVi · $statusVi · ${HomeContract.formatShortDateVi(ap.scheduledDateVn)}",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold
                    )
                    if (ap.status == "SCHEDULED") {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "COMPLETED" to "Đã hoàn thành",
                                "NO_SHOW" to "Không đến / Trễ hẹn",
                                "CANCELLED" to "Đã hủy"
                            ).forEach { (nextStatus, label) ->
                                HrpSoftTonalButton(
                                    label = label,
                                    onClick = {
                                        viewModel.submitCrmAppointment(
                                            careCycleId = cycle.careCycleId,
                                            input = CrmUpsertAppointmentInput(
                                                appointmentId = ap.appointmentId,
                                                expectedVersion = ap.version,
                                                appointmentKind = ap.appointmentKind,
                                                status = nextStatus,
                                                scheduledAt = ap.scheduledAt,
                                                targetProjectId = ap.targetProjectId,
                                                note = ap.note
                                            )
                                        )
                                    },
                                    enabled = !busy,
                                    containerColor = SemanticColors.SurfaceLight,
                                    contentColor = if (nextStatus == "CANCELLED") SemanticColors.ErrorText else SemanticColors.TextPrimary,
                                    minHeight = 36.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    testTag = "crm_appt_update_${ap.appointmentId}_$nextStatus"
                                )
                            }
                        }
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CrmContract.APPOINTMENT_KINDS.forEach { (k, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = apptKind == k,
                        showSelectedCheck = true,
                        onClick = { apptKind = k }
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "PLUS_2H" to "+2 giờ",
                    "TODAY_15H" to "Chiều nay 15:00",
                    "TOMORROW_9H" to "Sáng mai 09:00"
                ).forEach { (preset, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = apptPreset == preset,
                        showSelectedCheck = true,
                        onClick = { apptPreset = preset }
                    )
                }
            }
            if (catalogs.projects.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(catalogs.projects.filter { it.active }.take(15), key = { it.projectId }) { prj ->
                        HrpTonalChip(
                            label = prj.displayName,
                            selected = apptProjectId == prj.projectId,
                            showSelectedCheck = true,
                            onClick = { apptProjectId = prj.projectId }
                        )
                    }
                }
            }
            OutlinedTextField(
                value = apptHandoffPhone,
                onValueChange = { apptHandoffPhone = it.take(20) },
                label = { Text("SĐT liên hệ tại dự án (tùy chọn)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = apptNote,
                onValueChange = { apptNote = it.take(500) },
                label = { Text("Ghi chú lịch hẹn") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            HrpSoftTonalButton(
                label = "Lưu lịch hẹn mới",
                onClick = {
                    viewModel.submitCrmAppointment(
                        careCycleId = cycle.careCycleId,
                        input = CrmUpsertAppointmentInput(
                            appointmentId = null,
                            expectedVersion = null,
                            appointmentKind = apptKind,
                            status = "SCHEDULED",
                            scheduledAt = CrmContract.buildCallbackPresetIso(apptPreset),
                            targetProjectId = apptProjectId,
                            handoffPhone = CrmContract.normalizeVietnamPhoneOrNull(apptHandoffPhone),
                            note = apptNote.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                },
                enabled = !busy,
                minHeight = 42.dp,
                cornerRadius = 12.dp,
                testTag = "crm_360_create_appt_button"
            )

            // 3. Chốt nhận việc theo CCCD (12 số) + 100% reuse of `CccdQrScannerDialog`
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            Text("Chốt nhận việc & Bàn giao dự án", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            detail.conversions.forEach { cv ->
                val tierVi = CrmContract.matchTierLabelVi(cv.matchTier)
                val statusVi = CrmContract.conversionStatusLabelVi(cv.status)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(tierVi, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    HrpStatusBadge(statusVi, SemanticColors.SuccessBg, SemanticColors.SuccessText)
                }
            }
            // Mandatory Target Project selector (PR #99: `target_project_id` is REQUIRED!)
            Text("Dự án bàn giao vào làm *", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            val activeProjects = remember(catalogs.projects) { catalogs.projects.filter { it.active } }
            if (activeProjects.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("crm_convert_project_picker")
                ) {
                    items(activeProjects.take(25), key = { it.projectId }) { prj ->
                        HrpTonalChip(
                            label = prj.displayName,
                            selected = convertProjectId == prj.projectId,
                            showSelectedCheck = true,
                            onClick = { convertProjectId = prj.projectId },
                            testTag = "crm_convert_project_chip_${prj.projectId}"
                        )
                    }
                }
            }
            if (convertProjectId.isNullOrBlank()) {
                Text(
                    text = "Vui lòng chọn dự án bàn giao vào làm trước khi gửi.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticColors.ErrorText
                )
            }
            if (hasLinkedCccd && linkedProfile != null) {
                HrpTonalToggleRow(
                    label = "Dùng CCCD hồ sơ NLĐ đã liên kết (${linkedProfile.workerCode ?: linkedProfile.workerId.take(8)})",
                    checked = useLinkedWorkerCccd,
                    onCheckedChange = { useLinkedWorkerCccd = it },
                    containerColor = SemanticColors.InfoBg,
                    contentColor = SemanticColors.InfoText,
                    checkedTrackColor = SemanticColors.InfoLight,
                    testTag = "crm_convert_use_linked_cccd_toggle"
                )
            }
            if (!useLinkedWorkerCccd || !hasLinkedCccd) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = cccdInput,
                        onValueChange = {
                            cccdInput = it.filter { ch -> ch.isDigit() }.take(12)
                            convertValidationError = null
                        },
                        label = { Text("CCCD 12 chữ số *") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crm_convert_cccd_input")
                    )
                    HrpSoftTonalButton(
                        label = "Quét QR",
                        leadingIcon = Icons.Default.QrCodeScanner,
                        onClick = { showCccdScanner = true },
                        minHeight = 46.dp,
                        cornerRadius = 12.dp,
                        testTag = "crm_convert_scan_cccd_button"
                    )
                }
                OutlinedTextField(
                    value = cccdNameInput,
                    onValueChange = {
                        cccdNameInput = it.take(160)
                        convertValidationError = null
                    },
                    label = { Text("Họ và tên công nhân *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_convert_name_input")
                )
                OutlinedTextField(
                    value = cccdDobUi,
                    onValueChange = {
                        cccdDobUi = it.take(10)
                        convertValidationError = null
                    },
                    label = { Text("Ngày sinh (DD/MM/YYYY) *") },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                showConstrainedIsoDatePickerDialog(
                                    context = context,
                                    currentUiOrIso = cccdDobUi,
                                    fallbackIso = "1998-01-01",
                                    minDateIso = "1940-01-01",
                                    maxDateIso = DirectEntryContract.todayIsoInHcm(),
                                    onPickedIso = { pickedIso ->
                                        cccdDobUi = DirectEntryContract.isoDateToUiDate(pickedIso)
                                        convertValidationError = null
                                    }
                                )
                            },
                            modifier = Modifier.testTag("crm_convert_dob_picker_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "Chọn ngày sinh"
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_convert_dob_input")
                )
                Text(
                    text = "Giới tính *",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "MALE" to "Nam",
                        "FEMALE" to "Nữ",
                        "OTHER" to "Khác"
                    ).forEach { (code, label) ->
                        HrpTonalChip(
                            label = label,
                            selected = cccdGender == code,
                            showSelectedCheck = true,
                            onClick = {
                                cccdGender = code
                                convertValidationError = null
                            },
                            testTag = "crm_convert_gender_chip_$code"
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SemanticColors.InfoBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_convert_primary_phone_notice")
                ) {
                    Text(
                        text = CrmContract.formatConvertPrimaryPhoneNoticeVi(
                            primaryPhone = cycle.primaryPhone,
                            phoneMasked = cycle.phoneMasked
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.InfoText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
                OutlinedTextField(
                    value = cccdSecondaryPhone,
                    onValueChange = {
                        cccdSecondaryPhone = it.take(32)
                        convertValidationError = null
                    },
                    label = { Text("SĐT phụ / bổ sung (không bắt buộc)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_convert_secondary_phone_input")
                )
                OutlinedTextField(
                    value = cccdAddress,
                    onValueChange = {
                        cccdAddress = it.take(500)
                        convertValidationError = null
                    },
                    label = { Text("Địa chỉ (không bắt buộc)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("crm_convert_address_input")
                )
            }
            OutlinedTextField(
                value = cccdHandoffNote,
                onValueChange = {
                    cccdHandoffNote = it.take(1000)
                    convertValidationError = null
                },
                label = { Text("Ghi chú bàn giao (không bắt buộc)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("crm_convert_note_input")
            )
            convertValidationError?.let { errText ->
                Text(
                    text = errText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.testTag("crm_convert_validation_error")
                )
            }
            val canSubmitConvert = !busy && !convertProjectId.isNullOrBlank()
            Button(
                onClick = {
                    val reuseLinked = hasLinkedCccd && useLinkedWorkerCccd
                    val candidateInput = CrmConvertByCccdInput(
                        cccd = if (reuseLinked) null else cccdInput.trim(),
                        displayName = if (reuseLinked) {
                            linkedProfile?.displayName ?: cccdNameInput.trim().takeIf { it.isNotEmpty() }
                        } else {
                            cccdNameInput.trim()
                        },
                        useLinkedWorkerCccd = reuseLinked,
                        dateOfBirthIso = if (reuseLinked) null else CrmContract.strictUiOrIsoDateToIsoOrNull(cccdDobUi),
                        gender = if (reuseLinked) null else CrmContract.normalizeWorkerGenderOrNull(cccdGender),
                        phone = if (reuseLinked) null else cccdSecondaryPhone.trim().takeIf { it.isNotEmpty() },
                        address = if (reuseLinked) null else cccdAddress.trim().takeIf { it.isNotEmpty() },
                        targetProjectId = convertProjectId,
                        note = cccdHandoffNote.trim().takeIf { it.isNotEmpty() }
                    )
                    val validationErr = CrmContract.validateConvertTier1Input(candidateInput)
                    if (validationErr != null) {
                        convertValidationError = validationErr.message
                        return@Button
                    }
                    convertValidationError = null
                    viewModel.submitCrmConvertByCccd(
                        careCycleId = cycle.careCycleId,
                        input = candidateInput
                    )
                },
                enabled = canSubmitConvert,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .testTag("crm_convert_submit_button")
            ) {
                Text(
                    text = if (hasLinkedCccd && useLinkedWorkerCccd) "Bàn giao vào làm (dùng CCCD đã liên kết)" else "Chốt nhận việc theo CCCD (12 số)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 4. Stop-Care (`Ngừng chăm sóc`: 4 Agent reasons vs 5 Manager reasons)
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Text("Ngừng chăm sóc hồ sơ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stopCareReasons.forEach { (code, label) ->
                    HrpTonalChip(
                        label = label,
                        selected = stopCareReason == code,
                        showSelectedCheck = true,
                        onClick = { stopCareReason = code },
                        testTag = "crm_stop_care_reason_$code"
                    )
                }
            }
            OutlinedTextField(
                value = stopCareNote,
                onValueChange = { stopCareNote = it.take(500) },
                label = { Text("Ghi chú ngừng chăm sóc") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!access.canManageCrm) {
                    if (cycle.stopCareProposedAt.isNullOrBlank()) {
                        HrpSoftTonalButton(
                            label = "Đề xuất ngừng chăm sóc",
                            onClick = {
                                viewModel.submitCrmStopCare(
                                    careCycleId = cycle.careCycleId,
                                    action = "PROPOSE_STOP_CARE",
                                    reasonCode = stopCareReason,
                                    note = stopCareNote.trim().takeIf { it.isNotEmpty() }
                                )
                            },
                            enabled = !busy,
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText,
                            minHeight = 42.dp,
                            cornerRadius = 12.dp,
                            testTag = "crm_propose_stop_care_button"
                        )
                    } else {
                        HrpSoftTonalButton(
                            label = "Hủy đề xuất",
                            onClick = {
                                viewModel.submitCrmStopCare(
                                    careCycleId = cycle.careCycleId,
                                    action = "CANCEL_STOP_CARE_PROPOSAL"
                                )
                            },
                            enabled = !busy,
                            minHeight = 42.dp,
                            cornerRadius = 12.dp
                        )
                    }
                } else {
                    if (cycle.archivedToStopCare) {
                        HrpSoftTonalButton(
                            label = "Khôi phục về Kho chung",
                            onClick = {
                                viewModel.submitCrmStopCare(
                                    careCycleId = cycle.careCycleId,
                                    action = "RESTORE_TO_POOL"
                                )
                            },
                            enabled = !busy,
                            minHeight = 42.dp,
                            cornerRadius = 12.dp
                        )
                    } else {
                        HrpSoftTonalButton(
                            label = "Lưu vào Kho ngừng chăm sóc",
                            onClick = {
                                viewModel.submitCrmStopCare(
                                    careCycleId = cycle.careCycleId,
                                    action = "MOVE_TO_STOP_CARE",
                                    reasonCode = stopCareReason,
                                    note = stopCareNote.trim().takeIf { it.isNotEmpty() }
                                )
                            },
                            enabled = !busy,
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText,
                            minHeight = 42.dp,
                            cornerRadius = 12.dp
                        )
                        if (!cycle.stopCareProposedAt.isNullOrBlank()) {
                            HrpSoftTonalButton(
                                label = "Từ chối đề xuất",
                                onClick = {
                                    viewModel.submitCrmStopCare(
                                        careCycleId = cycle.careCycleId,
                                        action = "REJECT_STOP_CARE_PROPOSAL"
                                    )
                                },
                                enabled = !busy,
                                containerColor = SemanticColors.ErrorBg,
                                contentColor = SemanticColors.ErrorText,
                                minHeight = 42.dp,
                                cornerRadius = 12.dp
                            )
                        }
                    }
                }
            }

            // 5. Contact & Source History Timeline
            if (detail.attempts.isNotEmpty() || detail.leadSources.isNotEmpty()) {
                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                val totalTimelineCount = detail.attempts.size + detail.leadSources.size
                Text(
                    text = "Lịch sử tương tác ($totalTimelineCount)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                detail.leadSources.sortedByDescending { it.capturedAt }.take(10).forEach { src ->
                    val srcLabel = CrmContract.sourceChannelLabelVi(src.sourceChannel)
                    val subtitle = CrmContract.formatLeadSourceTimelineSubtitle(src.rawContext)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(10.dp)
                            .testTag("crm_360_source_item_${src.leadSourceId}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Nguồn · $srcLabel",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.InfoText,
                                modifier = Modifier.testTag("crm_360_source_subtitle_${src.leadSourceId}")
                            )
                        }
                        if (src.capturedAt.isNotBlank()) {
                            Text(
                                text = HomeContract.formatShortDateVi(src.capturedAt),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                detail.attempts.take(15).forEach { at ->
                    val chLabel = CrmContract.ATTEMPT_CHANNELS.firstOrNull { it.first == at.channel }?.second ?: "Khác"
                    val outLabel = CrmContract.formatAttemptOutcomeLabelVi(at.outcomeCode)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "$chLabel · $outLabel",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${at.actorDisplayName} · ${HomeContract.formatShortDateVi(at.createdAt)}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!at.summaryNote.isNullOrBlank()) {
                            Text(at.summaryNote, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showCccdScanner) {
        CccdQrScannerDialog(
            onDismiss = { showCccdScanner = false },
            onDecoded = { qr: CccdDecodedQrPayload ->
                useLinkedWorkerCccd = false
                cccdInput = qr.cccd12
                qr.fullName?.takeIf { it.isNotBlank() }?.let { cccdNameInput = it }
                qr.dateOfBirthUi?.takeIf { it.isNotBlank() }?.let { cccdDobUi = it }
                CrmContract.normalizeWorkerGenderOrNull(qr.genderCanonical ?: qr.genderUi)?.let { cccdGender = it }
                qr.address?.takeIf { it.isNotBlank() }?.let { cccdAddress = it }
                convertValidationError = null
                showCccdScanner = false
            }
        )
    }

    val mismatchEntryId = (detail.intakeStatus ?: cycle.intakeStatus)?.candidateEntryId
    if (showInlineDisputeDialog && !mismatchEntryId.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = { showInlineDisputeDialog = false },
            title = { Text("Gửi khiếu nại ghi công", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = inlineDisputeReason,
                    onValueChange = { inlineDisputeReason = it.take(1500) },
                    label = { Text("Lý do khiếu nại (10–1500 ký tự) *") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy && inlineDisputeReason.trim().length in 10..1500,
                    onClick = {
                        val r = inlineDisputeReason.trim()
                        showInlineDisputeDialog = false
                        viewModel.submitCrmDispute(
                            entryId = mismatchEntryId,
                            reason = r,
                            careCycleId = cycle.careCycleId
                        )
                    }
                ) { Text("Gửi khiếu nại") }
            },
            dismissButton = {
                TextButton(onClick = { showInlineDisputeDialog = false }) { Text("Hủy") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrmPresetsBottomSheet(
    presets: List<CrmFilterPreset>,
    busy: Boolean,
    onSaveCurrent: (String) -> Unit,
    onApply: (CrmFilterPreset) -> Unit,
    onDelete: (CrmFilterPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var presetName by remember { mutableStateOf("") }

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
                .testTag("crm_presets_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bộ lọc đã lưu", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it.take(120) },
                    label = { Text("Tên bộ lọc hiện tại") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        onSaveCurrent(presetName)
                        presetName = ""
                    },
                    enabled = !busy && presetName.isNotBlank(),
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text("Lưu")
                }
            }
            if (presets.isEmpty()) {
                Text(
                    text = "Chưa có bộ lọc nào được lưu.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                presets.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .clickable { onApply(preset) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(preset.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        IconButton(onClick = { onDelete(preset) }, enabled = !busy) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Xóa bộ lọc")
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CrmDisputesBottomSheet(
    prefillCareCycleId: String?,
    canOperateLeads: Boolean = true,
    canResolveDisputes: Boolean = false,
    lookupItems: List<CrmDisputeLookupItem>,
    disputesPage: CrmDisputesPage?,
    loading: Boolean,
    busy: Boolean,
    onLookup: (String?, String?) -> Unit,
    onSubmitDispute: (String, String, String?) -> Unit,
    onResolveDispute: ((String, String, String, Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var lookupKey by remember { mutableStateOf("") }
    var selectedEntryId by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("") }
    var resolveTarget by remember { mutableStateOf<Pair<com.example.data.CrmDisputeItem, String>?>(null) }
    var resolveNote by remember { mutableStateOf("") }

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
                .testTag("crm_disputes_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Khiếu nại ghi công tuyển dụng", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (canOperateLeads) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = lookupKey,
                        onValueChange = { lookupKey = it.take(20) },
                        label = { Text("SĐT hoặc CCCD 12 số") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("crm_dispute_lookup_input")
                    )
                    HrpSoftTonalButton(
                        label = "Tra cứu",
                        onClick = { onLookup(lookupKey.trim().takeIf { it.isNotEmpty() }, prefillCareCycleId) },
                        enabled = !loading,
                        minHeight = 44.dp,
                        cornerRadius = 12.dp,
                        testTag = "crm_dispute_lookup_button"
                    )
                }
                lookupItems.forEach { item ->
                    val isSelected = selectedEntryId == item.entryId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(
                                cornerRadius = 10.dp,
                                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                else SemanticColors.SurfaceSubtle
                            )
                            .clickable(enabled = !item.hasOpenDisputeByMe) { selectedEntryId = item.entryId }
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buildString {
                                    append("${item.workerName ?: "NLĐ"} (${item.employeeCode})")
                                    item.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.projectName} · Ngày làm: ${HomeContract.formatShortDateVi(item.firstWorkDate)}",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.hasOpenDisputeByMe) {
                            HrpStatusBadge("Đang chờ duyệt", SemanticColors.WarningBg, SemanticColors.WarningText)
                        }
                    }
                }
                if (selectedEntryId != null) {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(1500) },
                        label = { Text("Lý do khiếu nại (10–1500 ký tự) *") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("crm_dispute_reason_input")
                    )
                    Button(
                        onClick = {
                            selectedEntryId?.let { eid ->
                                onSubmitDispute(eid, reason, prefillCareCycleId)
                                reason = ""
                                selectedEntryId = null
                            }
                        },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .testTag("crm_dispute_submit_button")
                    ) {
                        Text("Gửi khiếu nại ghi công")
                    }
                }
            }
            val disputes = disputesPage?.items.orEmpty()
            if (disputes.isNotEmpty()) {
                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                Text(
                    text = if (canResolveDisputes) {
                        "Danh sách khiếu nại ghi công (${disputesPage?.total ?: disputes.size})"
                    } else {
                        "Danh sách khiếu nại của tôi (${disputesPage?.total ?: disputes.size})"
                    },
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontWeight = FontWeight.Bold
                )
                disputes.forEach { d ->
                    val statusVi = CrmContract.disputeStatusLabelVi(d.status)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = buildString {
                                    append("${d.workerName ?: "NLĐ"} (${d.employeeCode})")
                                    d.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            HrpStatusBadge(statusVi, SemanticColors.SurfaceLight, MaterialTheme.colorScheme.onSurface)
                        }
                        if (!d.qldaResponseStatus.isNullOrBlank()) {
                            Text(
                                text = "QLDA: ${CrmContract.qldaDisputeStatusLabelVi(d.qldaResponseStatus)}" +
                                    (d.qldaResponseNote?.let { " — $it" }.orEmpty()),
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticColors.InfoText
                            )
                        }
                        Text(d.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (canResolveDisputes && d.status == "OPEN" && onResolveDispute != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    enabled = !busy,
                                    onClick = {
                                        resolveTarget = d to "APPROVE_CLAIMANT"
                                        resolveNote = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.heightIn(min = 36.dp)
                                ) {
                                    Text("Chấp nhận ghi công", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                                }
                                HrpSoftTonalButton(
                                    label = "Bác khiếu nại",
                                    enabled = !busy,
                                    onClick = {
                                        resolveTarget = d to "REJECT"
                                        resolveNote = ""
                                    },
                                    containerColor = SemanticColors.ErrorBg,
                                    contentColor = SemanticColors.ErrorText,
                                    minHeight = 36.dp,
                                    cornerRadius = 10.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    resolveTarget?.let { (item, decision) ->
        AlertDialog(
            onDismissRequest = { resolveTarget = null },
            title = {
                Text(
                    text = if (decision == "APPROVE_CLAIMANT") "Chấp nhận khiếu nại ghi công" else "Bác khiếu nại ghi công",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                OutlinedTextField(
                    value = resolveNote,
                    onValueChange = { resolveNote = it.take(1500) },
                    label = { Text("Ghi chú xử lý (3–1500 ký tự) *") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !busy && resolveNote.trim().length in 3..1500,
                    onClick = {
                        val note = resolveNote.trim()
                        resolveTarget = null
                        onResolveDispute?.invoke(item.disputeId, decision, note, item.version)
                    }
                ) { Text("Xác nhận") }
            },
            dismissButton = {
                TextButton(onClick = { resolveTarget = null }) { Text("Hủy") }
            }
        )
    }
}
