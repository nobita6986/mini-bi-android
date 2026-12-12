package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AppActor
import com.example.data.AttendanceAreaTab
import com.example.data.BackendHttpClient
import com.example.data.CrmContract
import com.example.data.CrmNotificationItem
import com.example.data.CrmPendingHandoffItem
import com.example.data.CrmQldaPendingDisputeItem
import com.example.data.DirectEntryContract
import com.example.ui.TemporaryLoanDecisionTarget
import com.example.data.HOME_QUICK_LAUNCH_MAX_PINS
import com.example.data.HOME_QUICK_LAUNCH_MAX_SLOTS
import com.example.data.HomeCardAdmin
import com.example.data.HomeCardAttendanceSelf
import com.example.data.HomeCardBod0Pii
import com.example.data.HomeCardCrmManage
import com.example.data.HomeCardCrmOperate
import com.example.data.HomeCardManagerPeople
import com.example.data.HomeCardPartnerFinance
import com.example.data.HomeCardRecruitOps
import com.example.data.HomeCardStatus
import com.example.data.HomeCardTier
import com.example.data.HomeContract
import com.example.data.HomeProfileBanner
import com.example.data.HomeRankedCard
import com.example.data.HomeSummaryPayload
import com.example.data.HrpProfilePayload
import com.example.data.MANDATORY_PROFILE_READ_ONLY_COPY
import com.example.data.QuickLaunchStoredState
import com.example.data.WorkerTransferNotificationItem
import com.example.ui.MainDestination
import com.example.ui.MiniBiViewModel
import com.example.ui.canAccessWorkersDestination
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import java.util.Locale

internal fun openBiWebCustomTab(
    context: Context,
    serverUrl: String,
    webPath: String,
    onError: (String) -> Unit
) {
    val cleanPath = webPath.trim().let { if (it.startsWith("/")) it else "/$it" }
    val base = runCatching {
        BackendHttpClient.normalizeBaseUrl(
            rawUrl = serverUrl,
            allowCleartextHttp = BuildConfig.DEBUG
        )
    }.getOrElse {
        onError("Địa chỉ máy chủ Web không hợp lệ.")
        return
    }
    val uri = runCatching { Uri.parse("$base$cleanPath") }.getOrNull()
    val scheme = uri?.scheme?.lowercase(Locale.ROOT)
    if (uri == null || (scheme != "https" && !(BuildConfig.DEBUG && scheme == "http"))) {
        onError("Không thể mở đường dẫn Web không an toàn.")
        return
    }
    runCatching {
        val customTabs = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        customTabs.launchUrl(context, uri)
    }.recoverCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        onError("Thiết bị không có trình duyệt để mở trang Web.")
    }
}

internal fun launchCrmDialer(
    context: Context,
    viewModel: MiniBiViewModel,
    careCycleId: String,
    leadName: String,
    rawPhone: String?,
    phoneMasked: Boolean,
    expectedVersion: Int
) {
    val phone = rawPhone?.trim().orEmpty()
    if (!viewModel.beginPendingCrmDial(
            careCycleId = careCycleId,
            leadName = leadName,
            phone = phone,
            phoneMasked = phoneMasked,
            expectedVersion = expectedVersion
        )
    ) {
        return
    }
    val dialDigits = CrmContract.sanitizeDialDigits(phone)
    runCatching {
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$dialDigits"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(dialIntent)
    }.onFailure {
        viewModel.clearPendingCrmDial()
        viewModel.showBanner("Không thể mở ứng dụng Điện thoại trên thiết bị.", isError = true)
    }
}

internal fun executeHomeRouteAction(
    context: Context,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    serverUrl: String,
    routeOrPath: String,
    onOpenBulletins: () -> Unit = {}
) {
    val clean = routeOrPath.trim()
    val pathOnly = clean.substringBefore('?')
    val query = clean.substringAfter('?', "")
    when {
        pathOnly == "/profile" -> viewModel.openMyHrpProfileSheet()
        pathOnly == "/bulletins" -> onOpenBulletins()
        pathOnly == "/dashboard" -> {
            if (viewModel.homeSummary.value?.capabilities?.hasRecruitmentReportingScope == true) {
                viewModel.setHomeOverviewMode("reporting")
                if (query.contains("cccd-review")) {
                    viewModel.selectDashboardTab("overview", actor)
                }
            } else {
                openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
            }
        }
        pathOnly == "/crm/leads" -> viewModel.openCrmHub(tab = "leads")
        pathOnly == "/crm/inbox" -> viewModel.openCrmHub(tab = "inbox")
        pathOnly == "/crm/management" -> viewModel.openCrmHub(tab = "management")
        pathOnly == "/direct-entry" -> {
            if (actor.canAccessNewEntryScreen()) {
                viewModel.navigateTo(MainDestination.NEW_ENTRY)
            } else if (canAccessWorkersDestination(actor)) {
                viewModel.navigateTo(MainDestination.WORKERS)
            } else {
                openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
            }
        }
        pathOnly == "/direct-entry/workers" -> {
            if (canAccessWorkersDestination(actor)) {
                viewModel.navigateTo(MainDestination.WORKERS)
                if (query.contains("scope=managed") && "managed" in actor.safeAllowedWorkerTabs) {
                    viewModel.selectWorkerTab("managed", actorOverride = actor)
                } else if (query.contains("scope=recruited") && "recruited" in actor.safeAllowedWorkerTabs) {
                    viewModel.selectWorkerTab("recruited", actorOverride = actor)
                }
            } else {
                openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
            }
        }
        pathOnly.startsWith("/recruitment-posts") -> viewModel.navigateTo(MainDestination.RECRUITMENT)
        pathOnly.startsWith("/work-reports") -> viewModel.navigateTo(MainDestination.WORK_REPORTS)
        pathOnly == "/leave" -> {
            when {
                query.contains("tab=approvals") -> viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_APPROVAL)
                query.contains("tab=explanations") -> viewModel.selectAttendanceSubTab(AttendanceAreaTab.EXPLANATION)
                else -> viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_REQUEST)
            }
        }
        pathOnly == "/salary-advances" -> {
            if (actor.canAttemptPmSalaryAdvanceContext() && canAccessWorkersDestination(actor)) {
                viewModel.navigateTo(MainDestination.WORKERS)
                viewModel.openSalaryAdvanceDialog()
            } else {
                openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
            }
        }
        else -> {
            openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
        }
    }
}

/**
 * 50% / 50% equal-width single-row switcher (`Không gian của tôi` | `Báo cáo chuyên sâu`).
 * Enforces `minHeight = 44.dp`, 1-line `tabularNums()`, 0px horizontal overflow at `360dp`,
 * and renders ONLY when `hasRecruitmentReportingScope == true`.
 */
@Composable
fun OverviewModeSwitcherBar(
    activeMode: String,
    canViewReporting: Boolean,
    onSelectMode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!canViewReporting) return
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SemanticColors.SurfaceSubtle,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_overview_mode_switcher")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                "home" to "Không gian của tôi",
                "reporting" to "Báo cáo chuyên sâu"
            ).forEach { (key, label) ->
                val selected = activeMode == key
                val tag = if (key == "home") "home_mode_tab_workspace" else "home_mode_tab_reporting"
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelectMode(key) }
                        .testTag(tag)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp).tabularNums(),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeWorkspaceSection(
    actor: AppActor,
    viewModel: MiniBiViewModel,
    summary: HomeSummaryPayload?,
    loading: Boolean,
    errorCode: String?,
    errorMessage: String?,
    activeOverviewMode: String,
    quickLaunchState: QuickLaunchStoredState,
    isCrmAvailable: Boolean,
    serverUrl: String,
    onOpenBulletins: () -> Unit = {}
) {
    val context = LocalContext.current
    var quickLaunchPinSheetOpen by remember { mutableStateOf(false) }

    val rankedCards = remember(summary) {
        summary?.let { HomeContract.rankHomeCards(it) }.orEmpty()
    }
    val activeCardIds = remember(rankedCards, summary?.profileBanner) {
        buildList {
            rankedCards.forEach { add(it.id) }
            if (summary?.profileBanner != null) add("profile_banner")
        }
    }
    val referenceNowMs = remember(summary?.generatedAt) {
        HomeContract.parseIsoInstantMillisOrNow(summary?.generatedAt)
    }

    PullToRefreshBox(
        isRefreshing = loading,
        onRefresh = { viewModel.loadHomeSummary(fresh = true, actorOverride = actor) },
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_workspace_pull_box")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_workspace_lazy_column"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (summary == null) {
                item(key = "home_unavailable_or_loading") {
                    if (loading) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpCardSurface()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Đang tải không gian làm việc…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpCardSurface()
                                .padding(16.dp)
                                .testTag("home_unavailable_alert"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.WarningAmber,
                                    contentDescription = null,
                                    tint = SemanticColors.WarningText
                                )
                                Text(
                                    text = "Chưa tải được dữ liệu không gian làm việc",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = errorMessage
                                    ?: "Dữ liệu tổng hợp tạm thời gián đoạn. Vui lòng thử lại sau ít giây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { viewModel.loadHomeSummary(fresh = true, actorOverride = actor) },
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("home_retry_button"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tải lại ngay")
                            }
                        }
                    }
                }
                return@LazyColumn
            }

            val urgentCount = rankedCards.count { it.tier == HomeCardTier.P0 }
            val degradedCount = rankedCards.count { it.status == HomeCardStatus.DEGRADED }

            // 1. Hero Card + 50/50 Switcher
            item(key = "home_hero_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .padding(16.dp)
                        .testTag("home_hero_card"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Xin chào, ${summary.actor.displayName}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                if (!summary.actor.employeeCode.isNullOrBlank()) {
                                    HrpStatusBadge(
                                        text = summary.actor.employeeCode,
                                        containerColor = SemanticColors.SurfaceSubtle,
                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val statusText = buildString {
                                append("Ngày ${HomeContract.formatShortDateVi(summary.todayVn)} · ")
                                if (urgentCount > 0) {
                                    append("$urgentCount nhóm việc ưu tiên cao cần xử lý ngay")
                                } else {
                                    append("Các nhóm việc trong ngày đang ở trạng thái ổn định")
                                }
                                if (degradedCount > 0) {
                                    append(" · $degradedCount mục đang tạm gián đoạn")
                                }
                            }
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = { viewModel.loadHomeSummary(fresh = true, actorOverride = actor) },
                            enabled = !loading,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .testTag("home_refresh_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Làm mới", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Làm mới", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    OverviewModeSwitcherBar(
                        activeMode = activeOverviewMode,
                        canViewReporting = summary.capabilities.hasRecruitmentReportingScope,
                        onSelectMode = { viewModel.setHomeOverviewMode(it) }
                    )
                }
            }

            // 2. Smart Quick-Launch (max 5 visible, max 2 pinned)
            item(key = "home_smart_quick_launch") {
                val allowedEntries = remember(summary.capabilities, isCrmAvailable) {
                    HomeContract.filterZeroLeakEntries(summary.capabilities, isCrmAvailable)
                }
                if (allowedEntries.isNotEmpty()) {
                    val allowedIds = remember(allowedEntries) { allowedEntries.map { it.entryId }.toSet() }
                    val effectivePins = remember(quickLaunchState.pinnedIds, allowedIds) {
                        quickLaunchState.pinnedIds.filter { it in allowedIds }.distinct().take(HOME_QUICK_LAUNCH_MAX_PINS)
                    }
                    val slots = remember(summary.capabilities, quickLaunchState, activeCardIds, referenceNowMs, isCrmAvailable) {
                        HomeContract.resolveQuickLaunchSlots(
                            capabilities = summary.capabilities,
                            storedState = quickLaunchState,
                            activeCardIds = activeCardIds,
                            nowMs = referenceNowMs,
                            isCrmAvailable = isCrmAvailable,
                            maxSlots = HOME_QUICK_LAUNCH_MAX_SLOTS,
                            maxPins = HOME_QUICK_LAUNCH_MAX_PINS
                        )
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(14.dp)
                            .testTag("home_quick_launch_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Truy cập nhanh",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedButton(
                                onClick = { quickLaunchPinSheetOpen = true },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .testTag("home_quick_launch_customize_button")
                            ) {
                                Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Ghim (${effectivePins.size}/2)",
                                    style = MaterialTheme.typography.labelMedium.tabularNums()
                                )
                            }
                        }
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quick_launch_row"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(slots, key = { it.entry.entryId }) { slot ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (slot.pinned) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        SemanticColors.SurfaceSubtle
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (slot.pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                        else SemanticColors.SurfaceBorder
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.recordQuickLaunchShortcutVisit(slot.entry.entryId)
                                            executeHomeRouteAction(
                                                context = context,
                                                actor = actor,
                                                viewModel = viewModel,
                                                serverUrl = serverUrl,
                                                routeOrPath = slot.entry.webPath,
                                                onOpenBulletins = onOpenBulletins
                                            )
                                        }
                                        .testTag("home_ql_slot_${slot.entry.entryId}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (slot.pinned) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.entry.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Card 0: profile_banner (above ranked business cards)
            summary.profileBanner?.let { banner ->
                item(key = "home_card_0_profile_banner") {
                    ProfileBannerCardContent(
                        banner = banner,
                        onOpenProfile = { viewModel.openMyHrpProfileSheet() }
                    )
                }
            }

            // 4. Ranked Business Cards (`card_attendance_self` and `card_bod_0pii` NEVER collapse to quiet bar)
            val expandedCards = rankedCards.filter { !it.quiet || it.id == "card_attendance_self" || it.id == "card_bod_0pii" }
            val quietCards = rankedCards.filter { it.quiet && it.id != "card_attendance_self" && it.id != "card_bod_0pii" }

            if (rankedCards.isEmpty()) {
                item(key = "home_empty_business_cards") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(16.dp)
                            .testTag("home_empty_state")
                    ) {
                        Text(
                            text = "Hiện chưa có khối công việc nào được kích hoạt cho tài khoản này. Vui lòng bấm Làm mới hoặc liên hệ Quản trị viên nếu bạn cần cấp thêm quyền.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(expandedCards, key = { it.id }) { card ->
                    RenderExpandedHomeBusinessCard(
                        card = card,
                        summary = summary,
                        actor = actor,
                        viewModel = viewModel,
                        serverUrl = serverUrl,
                        onOpenBulletins = onOpenBulletins
                    )
                }

                if (quietCards.isNotEmpty()) {
                    item(key = "home_quiet_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quiet_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Không có việc tồn đọng",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            quietCards.forEach { card ->
                                RenderQuietHomeCardBar(
                                    card = card,
                                    summary = summary,
                                    actor = actor,
                                    viewModel = viewModel,
                                    serverUrl = serverUrl
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (quickLaunchPinSheetOpen && summary != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val allowedEntries = HomeContract.filterZeroLeakEntries(summary.capabilities, isCrmAvailable)
        val allowedIds = allowedEntries.map { it.entryId }.toSet()
        val effectivePins = quickLaunchState.pinnedIds.filter { it in allowedIds }.distinct().take(HOME_QUICK_LAUNCH_MAX_PINS)
        val pinsFull = effectivePins.size >= HOME_QUICK_LAUNCH_MAX_PINS
        ModalBottomSheet(
            onDismissRequest = { quickLaunchPinSheetOpen = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .verticalScroll(rememberScrollState())
                    .testTag("home_quick_launch_pin_sheet"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Ghim lối tắt ưu tiên",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Chọn tối đa 2 lối tắt cố định đầu hàng.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                allowedEntries.forEach { entry ->
                    val isPinned = entry.entryId in effectivePins
                    val rowEnabled = isPinned || !pinsFull
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .hrpMutedTile(
                                cornerRadius = 12.dp,
                                containerColor = if (isPinned) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                } else {
                                    SemanticColors.SurfaceSubtle
                                }
                            )
                            .clickable(enabled = rowEnabled) {
                                viewModel.toggleQuickLaunchShortcutPin(entry.entryId)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("home_ql_pin_option_${entry.entryId}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = entry.fullLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isPinned) FontWeight.Bold else FontWeight.Medium,
                            color = if (rowEnabled) MaterialTheme.colorScheme.onSurface
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        HrpStatusBadge(
                            text = if (isPinned) "Bỏ ghim" else "Ghim",
                            containerColor = if (isPinned) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceLight,
                            contentColor = if (isPinned) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProfileBannerCardContent(
    banner: HomeProfileBanner,
    onOpenProfile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_profile_banner"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Hồ sơ nhân sự cá nhân",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!banner.employeeCode.isNullOrBlank()) {
                        HrpStatusBadge(
                            text = banner.employeeCode,
                            containerColor = SemanticColors.SurfaceSubtle,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (!banner.jobTitle.isNullOrBlank()) {
                        HrpStatusBadge(
                            text = banner.jobTitle,
                            containerColor = SemanticColors.SurfaceSubtle,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HrpStatusBadge(
                        text = "Chỉ đọc",
                        containerColor = SemanticColors.InfoBg,
                        contentColor = SemanticColors.InfoText
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("home_profile_banner_open_button")
            ) {
                Text("Xem hồ sơ", style = MaterialTheme.typography.labelMedium)
            }
        }
        Text(
            text = HomeContract.buildProfileBannerDescriptionVi(banner),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HrpReadOnlyProfileBottomSheet(
    banner: HomeProfileBanner?,
    detail: HrpProfilePayload?,
    loading: Boolean,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
                .testTag("hrp_readonly_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Hồ sơ nhân sự cá nhân",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SemanticColors.InfoBg,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = MANDATORY_PROFILE_READ_ONLY_COPY,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.InfoText,
                    modifier = Modifier.padding(10.dp)
                )
            }
            if (loading && detail == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
            val person = detail?.person
            val fullName = person?.fullName ?: detail?.accountDisplayName
            val empCode = person?.employeeCode ?: banner?.employeeCode
            val jobTitle = person?.jobTitle ?: banner?.jobTitle
            val profileState = detail?.profileState ?: banner?.profileState ?: "LINKED"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 12.dp)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ProfileReadOnlyRow("Trạng thái liên kết", if (profileState == "UNLINKED_ACCOUNT") "Chưa liên kết hồ sơ" else "Đã liên kết hồ sơ")
                if (!fullName.isNullOrBlank()) ProfileReadOnlyRow("Họ và tên", fullName)
                if (!empCode.isNullOrBlank()) ProfileReadOnlyRow("Mã nhân viên", empCode)
                if (!jobTitle.isNullOrBlank()) ProfileReadOnlyRow("Chức danh", jobTitle)
                if (!detail?.activeDepartmentName.isNullOrBlank()) ProfileReadOnlyRow("Phòng ban", detail?.activeDepartmentName.orEmpty())
                if (!person?.phone.isNullOrBlank()) ProfileReadOnlyRow("Số điện thoại", person?.phone.orEmpty())
                if (!person?.contactEmail.isNullOrBlank()) ProfileReadOnlyRow("Email liên hệ", person?.contactEmail.orEmpty())
                if (!person?.address.isNullOrBlank()) ProfileReadOnlyRow("Địa chỉ", person?.address.orEmpty())
                if (!detail?.joinedOn.isNullOrBlank()) ProfileReadOnlyRow("Ngày vào làm", HomeContract.formatShortDateVi(detail?.joinedOn))
                if (!detail?.leaveOfficialEffectiveDate.isNullOrBlank()) {
                    ProfileReadOnlyRow("Ngày chính thức", HomeContract.formatShortDateVi(detail?.leaveOfficialEffectiveDate))
                }
                detail?.leaveAvailableUnits?.let {
                    ProfileReadOnlyRow("Quỹ phép khả dụng", HomeContract.formatHalfDaysVi(it))
                }
                if (detail?.managedProjectNames?.isNotEmpty() == true) {
                    ProfileReadOnlyRow("Dự án QLDA", detail.managedProjectNames.joinToString(", "))
                }
            }

            val missingFields = person?.missingFields ?: banner?.missingFields.orEmpty()
            if (missingFields.isNotEmpty()) {
                Text(
                    text = "Mục còn thiếu: " + missingFields.joinToString(", ") { HomeContract.profileFieldLabelVi(it) },
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.WarningText
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProfileReadOnlyRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun RenderExpandedHomeBusinessCard(
    card: HomeRankedCard,
    summary: HomeSummaryPayload,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    serverUrl: String,
    onOpenBulletins: () -> Unit
) {
    val context = LocalContext.current
    if (card.status == HomeCardStatus.DEGRADED) {
        HomeDegradedCard(
            cardId = card.id,
            onRetry = { viewModel.loadHomeSummary(fresh = true, actorOverride = actor) }
        )
        return
    }
    when (card.id) {
        "card_crm_operate" -> summary.cardCrmOperate?.let {
            HomeCrmOperateCardView(it, actor, viewModel, context, serverUrl)
        }
        "card_crm_manage" -> summary.cardCrmManage?.let {
            HomeCrmManageCardView(it, actor, viewModel, context, serverUrl)
        }
        "card_recruit_ops" -> summary.cardRecruitOps?.let {
            HomeRecruitOpsCardView(it, summary.capabilities.canDirectEntry, actor, viewModel, context, serverUrl)
        }
        "card_manager_people" -> summary.cardManagerPeople?.let {
            HomeManagerPeopleCardView(it, actor, viewModel, context, serverUrl)
        }
        "card_attendance_self" -> summary.cardAttendanceSelf?.let {
            HomeAttendanceSelfCardView(it, summary.capabilities.canAccessLeave, actor, viewModel, onOpenBulletins)
        }
        "card_partner_finance" -> summary.cardPartnerFinance?.let {
            HomePartnerFinanceCardView(it, actor, viewModel, context, serverUrl)
        }
        "card_admin" -> summary.cardAdmin?.let {
            HomeAdminCardView(it, actor, viewModel, context, serverUrl)
        }
        "card_bod_0pii" -> summary.cardBod0Pii?.let {
            HomeBod0PiiCardView(
                data = it,
                canViewReporting = summary.capabilities.hasRecruitmentReportingScope,
                actor = actor,
                viewModel = viewModel,
                context = context,
                serverUrl = serverUrl
            )
        }
    }
}

@Composable
private fun HomeDegradedCard(cardId: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_degraded_$cardId"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = SemanticColors.WarningText)
            Text(
                text = "Dữ liệu phân hệ tạm thời gián đoạn",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "Không thể tải số liệu mới nhất cho mục này. Các phân hệ khác trên trang vẫn hoạt động bình thường.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(
            onClick = onRetry,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.heightIn(min = 44.dp)
        ) {
            Text("Thử lại")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCrmOperateCardView(
    data: HomeCardCrmOperate,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_crm_operate"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Chăm sóc hồ sơ CRM của tôi",
            actions = {
                HomeCompactCtaButton("Hồ sơ & CS") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/leads")
                }
                HomeCompactCtaButton("Hộp thư") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/inbox")
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeKpiChip("Quá hạn", data.overdueCount.toString(), highlightDanger = data.overdueCount > 0)
            HomeKpiChip("Đến hạn hôm nay", data.dueTodayCount.toString())
            HomeKpiChip("Lịch hẹn hôm nay", data.todayAppointmentsCount.toString())
            HomeKpiChip("Quá hạn 10 phút", data.slaBreachedCount.toString(), highlightDanger = data.slaBreachedCount > 0)
            HomeKpiChip("Tổng hồ sơ mở", data.totalActiveCount.toString())
            if (data.mismatchOrDisputeCount > 0) {
                HomeKpiChip("Lệch / Khiếu nại", data.mismatchOrDisputeCount.toString(), highlightDanger = true)
            }
        }
        data.disputeAttentionItems.take(4).forEach { attention ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp, containerColor = SemanticColors.WarningBg)
                    .padding(10.dp)
                    .testTag("home_crm_dispute_attention_${attention.disputeId ?: attention.careCycleId ?: attention.fullName}"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(attention.fullName)
                            attention.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = if (attention.itemKind == "OPEN_DISPUTE") {
                            CrmContract.qldaDisputeStatusLabelVi(attention.qldaResponseStatus)
                        } else {
                            "Lệch tiếp nhận dự án"
                        },
                        containerColor = SemanticColors.ErrorBg,
                        contentColor = SemanticColors.ErrorText
                    )
                }
                val projectInfo = listOfNotNull(
                    attention.targetProjectName?.let { "Dự kiến: $it" },
                    attention.projectName?.let { "Thực tế: $it" },
                    attention.actualRecruiterName?.let { "NVTD: $it" }
                ).joinToString(" · ")
                if (projectInfo.isNotBlank()) {
                    Text(projectInfo, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                }
                attention.qldaResponseNote?.takeIf { it.isNotBlank() }?.let { note ->
                    Text("Phản hồi QLDA: $note", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextPrimary)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!attention.careCycleId.isNullOrBlank()) {
                        HomeCompactCtaButton("Xử lý ngay") {
                            viewModel.openCrmHub(tab = "leads", careCycleId = attention.careCycleId)
                        }
                    } else {
                        HomeCompactCtaButton("Mở khiếu nại") {
                            viewModel.openCrmHub(tab = "leads", careCycleId = null)
                            viewModel.openCrmDisputesSheet()
                        }
                    }
                }
            }
        }
        data.items.take(4).forEach { item ->
            val phoneMasked = item.primaryPhone?.contains('*') == true
            val canDial = CrmContract.isDialablePhone(item.primaryPhone, phoneMasked, false)
            val isMutableStage = item.stage in setOf("NEW", "CONTACTING", "INTERVIEW_SCHEDULED")
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 12.dp)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = HomeContract.CRM_HOME_STAGE_LABELS[item.stage] ?: "Đang chăm sóc",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }
                if (!item.primaryPhone.isNullOrBlank()) {
                    Text(
                        text = item.primaryPhone,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (item.protectionKind == "OFFBOARDING") {
                        HrpStatusBadge("Bảo hộ NLĐ nghỉ", SemanticColors.InfoBg, SemanticColors.InfoText)
                    } else if (item.protectionKind == "WEB") {
                        HrpStatusBadge("Bảo hộ đơn Web", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
                    }
                    if (item.stopCareProposed) {
                        HrpStatusBadge("Đề xuất ngừng chăm sóc", SemanticColors.WarningBg, SemanticColors.WarningText)
                    }
                    if (item.hasNewInboundTouch) {
                        HrpStatusBadge("Tin nhắn mới", SemanticColors.SuccessBg, SemanticColors.SuccessText)
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canDial) {
                        HomeCompactCtaButton(
                            label = "Gọi",
                            icon = Icons.Default.Call,
                            testTag = "home_crm_call_${item.careCycleId}"
                        ) {
                            launchCrmDialer(
                                context = context,
                                viewModel = viewModel,
                                careCycleId = item.careCycleId,
                                leadName = item.fullName,
                                rawPhone = item.primaryPhone,
                                phoneMasked = phoneMasked,
                                expectedVersion = item.version
                            )
                        }
                    }
                    if (isMutableStage) {
                        HomeCompactCtaButton(
                            label = "Ghi nhanh kết quả",
                            icon = Icons.Default.EditNote,
                            testTag = "home_crm_quicklog_${item.careCycleId}"
                        ) {
                            viewModel.openManualCrmQuickLog(
                                careCycleId = item.careCycleId,
                                leadName = item.fullName,
                                phoneDisplay = item.primaryPhone.orEmpty(),
                                expectedVersion = item.version
                            )
                        }
                    } else {
                        HomeCompactCtaButton("Chi tiết") {
                            viewModel.openCrmHub(tab = "leads", careCycleId = item.careCycleId)
                        }
                    }
                }
            }
        }
        data.inboxItems.take(4).forEach { conv ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val channelLabel = if (conv.channelKind == "FACEBOOK_PAGE") "Facebook" else "Zalo OA"
                    Text(
                        text = "$channelLabel · ${conv.contactFullName ?: conv.externalDisplayName ?: "Khách hàng"}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (conv.slaBreached) {
                        Text("Quá hạn 10 phút", style = MaterialTheme.typography.labelSmall, color = SemanticColors.ErrorText)
                    } else if (conv.unreadCount > 0) {
                        Text("${conv.unreadCount} chưa đọc", style = MaterialTheme.typography.labelSmall, color = SemanticColors.WarningText)
                    }
                }
                HomeCompactCtaButton("Trả lời") {
                    viewModel.openCrmHub(tab = "inbox")
                }
            }
        }
        data.managedProjectAppointments.take(4).forEach { appt ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(appt.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${appt.projectName ?: appt.projectId.orEmpty()} · ${HomeContract.formatShortDateVi(appt.scheduledAt)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HomeCompactCtaButton("Xem lịch") {
                    viewModel.openCrmHub(tab = "leads", careCycleId = appt.careCycleId)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeCrmManageCardView(
    data: HomeCardCrmManage,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_crm_manage"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = if (data.resolverOnlyMode) "Giải quyết khiếu nại ghi công" else "Điều hành & Đối soát CRM",
            actions = {
                if (data.resolverOnlyMode) {
                    HomeCompactCtaButton(
                        label = "Khiếu nại mở",
                        testTag = "home_crm_resolver_open_disputes_cta"
                    ) {
                        viewModel.openCrmHub(tab = "management")
                        viewModel.openCrmDisputesSheet()
                    }
                } else {
                    HomeCompactCtaButton("Đối soát") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=reconcile")
                    }
                    HomeCompactCtaButton("Điều phối kho") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=queue")
                    }
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (data.resolverOnlyMode) {
                HomeKpiChip("Khiếu nại mở", data.openDisputesCount.toString(), highlightDanger = data.openDisputesCount > 0)
            } else {
                HomeKpiChip("Kho Lead chung", data.commonPoolQueued.toString())
                HomeKpiChip("Chờ gán hộp thư", data.inboxNeedsAssignmentCount.toString(), highlightDanger = data.inboxNeedsAssignmentCount > 0)
                HomeKpiChip("Chờ đối soát", data.pendingReconcileCount.toString(), highlightDanger = data.pendingReconcileCount > 0)
                HomeKpiChip("Khiếu nại mở", data.openDisputesCount.toString(), highlightDanger = data.openDisputesCount > 0)
                HomeKpiChip("Đề xuất ngừng chăm sóc", data.stopCareProposedCount.toString())
            }
        }
        data.openDisputeItems.take(4).forEach { dispute ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp)
                    .testTag("home_crm_manage_dispute_${dispute.disputeId}"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = buildString {
                            append(dispute.fullName)
                            dispute.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = CrmContract.qldaDisputeStatusLabelVi(dispute.qldaResponseStatus),
                        containerColor = if (dispute.qldaResponseStatus == "DECLINED") SemanticColors.ErrorBg else SemanticColors.WarningBg,
                        contentColor = if (dispute.qldaResponseStatus == "DECLINED") SemanticColors.ErrorText else SemanticColors.WarningText
                    )
                }
                Text(
                    text = "NVTV: ${dispute.claimantDisplayName} · Dự án: ${dispute.projectName ?: dispute.employeeCode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                dispute.qldaResponseNote?.takeIf { it.isNotBlank() }?.let { note ->
                    Text("QLDA: $note", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                }
                HomeCompactCtaButton("Mở duyệt khiếu nại") {
                    viewModel.openCrmHub(tab = "management")
                    viewModel.openCrmDisputesSheet()
                }
            }
        }
        if (!data.resolverOnlyMode) {
            data.reconcileItems.take(4).forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.fullName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = HomeContract.RECONCILE_TIER_LABELS[item.matchTier] ?: "Chờ đối soát",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HomeCompactCtaButton("Mở đối soát") {
                        viewModel.openCrmHub(tab = "management")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeRecruitOpsCardView(
    data: HomeCardRecruitOps,
    canDirectEntry: Boolean,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_recruit_ops"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Vận hành Tuyển dụng & QLDA",
            actions = {
                if (canDirectEntry) {
                    HomeCompactCtaButton("+ Nhập hồ sơ") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/direct-entry")
                    }
                }
                HomeCompactCtaButton(if (data.isProjectManager) "+ Đăng tin" else "Tin đang tuyển") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/recruitment-posts")
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeKpiChip("Tuyển tuần", data.myHiredWeekCount.toString())
            HomeKpiChip("Tuyển tháng", data.myHiredMonthCount.toString())
            HomeKpiChip("Chờ xác nhận", data.pendingConfirmationCount.toString())
            HomeKpiChip("Cần rà soát CCCD", data.cccdNeedsReviewCount.toString(), highlightDanger = data.cccdNeedsReviewCount > 0)
            HomeKpiChip("Điều chuyển", data.transferUnreadCount.toString(), highlightDanger = data.transferUnreadCount > 0)
        }
        var rejectHandoffTarget by remember { mutableStateOf<CrmPendingHandoffItem?>(null) }
        var rejectHandoffReason by remember { mutableStateOf("") }
        var declineDisputeTarget by remember { mutableStateOf<CrmQldaPendingDisputeItem?>(null) }
        var declineDisputeNote by remember { mutableStateOf("") }

        data.pendingItems.take(4).forEach { item ->
            if (item.isTemporaryLoan) {
                val loanTargetId = item.targetEntryId?.trim().orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp, containerColor = SemanticColors.InfoBg)
                        .padding(10.dp)
                        .testTag("home_recruit_loan_item_${loanTargetId.ifBlank { item.entryId }}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${item.workerName} (${item.employeeCode})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = HomeContract.RECRUIT_ISSUE_LABELS[item.issueKind] ?: "Đề nghị tăng cường tạm thời",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.InfoText
                    )
                    val routeLine = listOfNotNull(
                        item.sourceProjectName?.let { "Dự án chính: $it" },
                        (item.targetProjectName ?: item.projectName)?.let { "Tăng cường: $it" }
                    ).joinToString(" → ")
                    if (routeLine.isNotBlank()) {
                        Text(routeLine, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeCompactCtaButton(
                            label = "Đồng ý tăng cường",
                            testTag = "home_loan_approve_$loanTargetId"
                        ) {
                            if (loanTargetId.isNotEmpty()) {
                                viewModel.submitTemporaryLoanDecision(
                                    targetEntryId = loanTargetId,
                                    decision = "APPROVE",
                                    notificationId = item.notificationId
                                )
                            } else {
                                viewModel.openTemporaryLoanDecisionFromHomeItem(item)
                            }
                        }
                        HomeCompactCtaButton(
                            label = "Từ chối tăng cường",
                            testTag = "home_loan_reject_$loanTargetId"
                        ) {
                            viewModel.openTemporaryLoanDecisionFromHomeItem(item)
                        }
                    }
                }
            } else {
                val ctaLabel = when (item.issueKind) {
                    "TRANSFER_NOTIFICATION" -> "Mở & Cho nghỉ"
                    "CCCD_MISMATCH", "CCCD_QR_UNREADABLE", "CCCD_PENDING" -> "Rà soát"
                    else -> "Xem hồ sơ"
                }
                val targetPath = when (item.issueKind) {
                    "TRANSFER_NOTIFICATION" -> "/direct-entry/workers?scope=managed"
                    "CCCD_MISMATCH", "CCCD_QR_UNREADABLE", "CCCD_PENDING" -> "/dashboard?tab=cccd-review"
                    else -> "/direct-entry/workers?scope=recruited"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${item.workerName} (${item.employeeCode})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = HomeContract.RECRUIT_ISSUE_LABELS[item.issueKind] ?: "Chờ xác nhận đầu vào",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.WarningText
                        )
                    }
                    HomeCompactCtaButton(ctaLabel) {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, targetPath)
                    }
                }
            }
        }
        data.crmPendingHandoffs?.takeIf { it.actionableTotalCount > 0 || it.items.isNotEmpty() || it.qldaDisputes.isNotEmpty() }?.let { handoffs ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp)
                    .testTag("home_recruit_crm_handoffs_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bàn giao CRM & Khiếu nại QLDA (${handoffs.actionableTotalCount})",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    HomeCompactCtaButton("Xem hàng đợi") {
                        viewModel.openCrmHandoffsSheet()
                    }
                }
                handoffs.items.take(4).forEach { h ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SemanticColors.SurfaceLight, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(h.fullName)
                                h.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Dự án: ${h.targetProjectName ?: h.targetProjectId} · NVTV: ${h.advisorDisplayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeCompactCtaButton("Tiếp nhận") {
                                viewModel.acceptCrmHandoffToNewEntry(h)
                            }
                            HomeCompactCtaButton("Từ chối") {
                                rejectHandoffTarget = h
                                rejectHandoffReason = ""
                            }
                        }
                    }
                }
                handoffs.qldaDisputes.take(4).forEach { d ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SemanticColors.WarningBg, RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Khiếu nại: ${d.fullName}${d.workerCode?.let { " · $it" }.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "NVTV: ${d.claimantDisplayName} · ${d.reason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeCompactCtaButton("Đã xử lý") {
                                viewModel.submitQldaDisputeResponse(d.disputeId, "HANDLED")
                            }
                            HomeCompactCtaButton("Từ chối") {
                                declineDisputeTarget = d
                                declineDisputeNote = ""
                            }
                        }
                    }
                }
            }
        }
        rejectHandoffTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { rejectHandoffTarget = null },
                title = { Text("Từ chối bàn giao nhận việc", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Ứng viên: ${target.fullName}", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = rejectHandoffReason,
                            onValueChange = { rejectHandoffReason = it.take(500) },
                            label = { Text("Lý do từ chối (3–500 ký tự) *") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = rejectHandoffReason.trim().length in 3..500,
                        onClick = {
                            val r = rejectHandoffReason.trim()
                            rejectHandoffTarget = null
                            viewModel.rejectCrmHandoff(target.conversionId, r)
                        }
                    ) { Text("Xác nhận từ chối") }
                },
                dismissButton = {
                    TextButton(onClick = { rejectHandoffTarget = null }) { Text("Hủy") }
                }
            )
        }
        declineDisputeTarget?.let { target ->
            AlertDialog(
                onDismissRequest = { declineDisputeTarget = null },
                title = { Text("Từ chối khiếu nại ghi công", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("NLĐ: ${target.fullName} · NVTV: ${target.claimantDisplayName}", style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(
                            value = declineDisputeNote,
                            onValueChange = { declineDisputeNote = it.take(1000) },
                            label = { Text("Lý do từ chối (3–1000 ký tự) *") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = declineDisputeNote.trim().length in 3..1000,
                        onClick = {
                            val n = declineDisputeNote.trim()
                            declineDisputeTarget = null
                            viewModel.submitQldaDisputeResponse(target.disputeId, "DECLINED", n)
                        }
                    ) { Text("Gửi từ chối") }
                },
                dismissButton = {
                    TextButton(onClick = { declineDisputeTarget = null }) { Text("Hủy") }
                }
            )
        }
        data.qldaSalaryAdvanceAttention?.items?.take(4)?.forEach { adv ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${adv.workerName} · ${HomeContract.formatVndVi(adv.requestedAmountVnd)}",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = HomeContract.formatSalaryAdvanceStateVi(adv.requestState, adv.evidenceReviewState),
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.WarningText
                    )
                }
                HomeCompactCtaButton("Xử lý") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/salary-advances")
                }
            }
        }
        data.workerAttendanceAnomalies?.takeIf { it.openCount > 0 }?.let { anom ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bất thường chấm công NLĐ: ${anom.openCount} mục",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    modifier = Modifier.weight(1f)
                )
                HomeWebFallbackButton {
                    openBiWebCustomTab(context, serverUrl, "/attendance/workers") {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeManagerPeopleCardView(
    data: HomeCardManagerPeople,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_manager_people"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Quản lý Nhân sự & Phê duyệt",
            actions = {
                if (data.canApproveLeave) {
                    HomeCompactCtaButton("Duyệt phép") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/leave?tab=approvals")
                    }
                }
                if (data.canViewLeaveAdmin || data.canViewAttendanceReport) {
                    val webTarget = if (data.canViewAttendanceReport) "/admin/attendance" else "/leave/admin"
                    HomeWebFallbackButton {
                        openBiWebCustomTab(context, serverUrl, webTarget) {
                            viewModel.showBanner(it, isError = true)
                        }
                    }
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeKpiChip("Chờ duyệt phép", data.leavePendingCount.toString(), highlightDanger = data.leavePendingCount > 0)
            HomeKpiChip("Chờ duyệt giải trình", data.explanationPendingCount.toString(), highlightDanger = data.explanationPendingCount > 0)
            HomeKpiChip("Chờ duyệt báo cáo", data.workReportPendingCount.toString(), highlightDanger = data.workReportPendingCount > 0)
        }
        data.leavePendingItems.take(4).forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.employeeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${HomeContract.LEAVE_PAY_LABELS[item.payTreatment] ?: "Nghỉ phép"} · ${HomeContract.formatHalfDaysVi(item.requestedUnits)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HomeCompactCtaButton("Duyệt phép") {
                    viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_APPROVAL)
                }
            }
        }
        data.explanationPendingItems.take(4).forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.employeeName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${HomeContract.SLOT_STATUS_LABELS[item.originalSlotStatus] ?: "Cần giải trình"} · ${HomeContract.formatShortDateVi(item.businessDate)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HomeCompactCtaButton("Duyệt giải trình") {
                    viewModel.selectAttendanceSubTab(AttendanceAreaTab.EXPLANATION_APPROVAL)
                }
            }
        }
        data.workReportPendingItems.take(4).forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${item.assigneeName} · ${item.templateName}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(item.periodKey, style = MaterialTheme.typography.labelSmall.tabularNums(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HomeCompactCtaButton("Duyệt báo cáo") {
                    viewModel.navigateTo(MainDestination.WORK_REPORTS)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeAttendanceSelfCardView(
    data: HomeCardAttendanceSelf,
    canAccessLeave: Boolean,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    onOpenBulletins: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_attendance_self"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Công việc & Cá nhân",
            actions = {
                HomeCompactCtaButton("Chấm công") {
                    viewModel.selectAttendanceSubTab(AttendanceAreaTab.CHECK_IN)
                }
                if (canAccessLeave) {
                    HomeCompactCtaButton("Nghỉ phép") {
                        viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_REQUEST)
                    }
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeKpiChip(
                label = "Hôm nay",
                value = if (data.todayCheckin.checkedIn) "${data.todayCheckin.checkinCount} lượt" else "Chưa chấm",
                highlightDanger = !data.todayCheckin.checkedIn
            )
            HomeKpiChip("Ngày công tháng", "${data.monthAttendance.checkedInDays} ngày")
            HomeKpiChip(
                label = "Phép còn lại",
                value = if (data.leave.profileConfigured) HomeContract.formatHalfDaysVi(data.leave.availableUnits) else "Chưa thiết lập"
            )
        }
        if (canAccessLeave && (data.myExplanations.todayEligibleMissingOrLateCount > 0 || data.myExplanations.pendingCount > 0)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Giải trình chấm công: ${data.myExplanations.todayEligibleMissingOrLateCount} cần gửi · ${data.myExplanations.pendingCount} chờ duyệt",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    modifier = Modifier.weight(1f)
                )
                HomeCompactCtaButton("Giải trình công") {
                    viewModel.selectAttendanceSubTab(AttendanceAreaTab.EXPLANATION)
                }
            }
        }
        if (data.myWorkReports.hasObligations) {
            data.myWorkReports.items.take(3).forEach { wr ->
                val stateLabel = if (wr.isOverdue) "Quá hạn"
                else HomeContract.WORK_REPORT_STATE_LABELS[wr.submissionState] ?: wr.submissionState
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 10.dp)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(wr.templateName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("$stateLabel · ${wr.periodKey}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HomeCompactCtaButton(if (wr.submissionState == "REJECTED") "Sửa & nộp lại" else "Mở") {
                        viewModel.navigateTo(MainDestination.WORK_REPORTS)
                    }
                }
            }
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bản tin HRPartner (${data.bulletins.unreadCount} mới)", style = MaterialTheme.typography.labelLarge.tabularNums(), fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (data.bulletins.unreadCount > 0) {
                    TextButton(onClick = { viewModel.markAllHomeBulletinsReadAndRefresh() }) {
                        Text("Đọc tất cả", style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(onClick = onOpenBulletins) {
                    Text("Xem kho tin", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomePartnerFinanceCardView(
    data: HomeCardPartnerFinance,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_partner_finance"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Tài chính Đối tác & Ứng lương",
            actions = {
                val targetPath = if (data.vendorFinance != null) "/finance/vendors" else "/salary-advances"
                HomeWebFallbackButton {
                    openBiWebCustomTab(context, serverUrl, targetPath) {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            data.vendorFinance?.let { vf ->
                HomeKpiChip("Quá hạn đối tác", HomeContract.formatVndVi(vf.overduePayableMinor), highlightDanger = vf.overdueEntryCount > 0)
                HomeKpiChip("Đến hạn hôm nay", HomeContract.formatVndVi(vf.dueTodayPayableMinor))
            }
            data.salaryAdvanceAccountant?.let { sa ->
                HomeKpiChip("Ứng lương mở", "${sa.openCount} đơn", highlightDanger = sa.openCount > 0)
                HomeKpiChip("Chờ đối chiếu", "${sa.pendingReviewCount} đơn")
            }
        }
        data.vendorFinance?.hotSubledgers?.take(4)?.forEach { ledger ->
            val targetPath = if (ledger.partnerKind == "VENDOR") {
                "/finance/vendors/${Uri.encode(ledger.partnerId)}"
            } else {
                "/finance/vendors"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpMutedTile(cornerRadius = 10.dp)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(ledger.partnerDisplayName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        text = "${HomeContract.DUE_STATUS_LABELS[ledger.dueStatus] ?: "Phải trả"} · ${HomeContract.formatVndVi(ledger.currentBalanceMinor)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HomeWebFallbackButton {
                    openBiWebCustomTab(context, serverUrl, targetPath) {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeAdminCardView(
    data: HomeCardAdmin,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_admin"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Quản trị Hệ thống",
            actions = {
                HomeWebFallbackButton {
                    openBiWebCustomTab(context, serverUrl, "/admin/organization/persons") {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HomeKpiChip(
                label = "Bảo trì BI",
                value = if (data.maintenance.biEnabled) "Đang bật" else "Hoạt động",
                highlightDanger = data.maintenance.biEnabled
            )
            HomeKpiChip("Tài khoản hoạt động", "${data.activeUsersCount}/${data.totalUsersCount}")
            HomeKpiChip("Chưa gắn nhân sự", data.unlinkedActiveUsersCount.toString())
            HomeKpiChip("Đối soát định danh", data.openReviewHoldsCount.toString(), highlightDanger = data.openReviewHoldsCount > 0)
        }
    }
}

/**
 * Card 8: `card_bod_0pii` — STRICT ZERO PII!
 * Renders aggregate workforce, CRM 30d funnel, omnichannel, and finance counts ONLY.
 * Never renders names, phones, CCCDs, emails, codes, or the literal token `"0-PII"`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeBod0PiiCardView(
    data: HomeCardBod0Pii,
    canViewReporting: Boolean,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    context: Context,
    serverUrl: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("home_card_bod_0pii"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        HomeCardHeaderRow(
            title = "Tổng hợp Điều hành Ban Giám đốc",
            actions = {
                if (canViewReporting) {
                    HomeCompactCtaButton("Báo cáo chuyên sâu") {
                        viewModel.setHomeOverviewMode("reporting")
                    }
                }
            }
        )
        data.workforce3Channels?.let { wf ->
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeKpiChip("Tuyển mới 30 ngày", wf.hired30dTotal.toString())
                HomeKpiChip("Đang làm việc", wf.workingOnCount.toString())
                HomeKpiChip("Chờ nhận việc", wf.waitingPendingCount.toString())
                wf.d7RetentionPct?.let {
                    HomeKpiChip("Giữ chân 7 ngày", "${String.format(Locale.US, "%.1f", it)}%")
                }
            }
            wf.channels.forEach { ch ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = HomeContract.BOD_CHANNEL_KEY_LABELS[ch.channelKey] ?: ch.channelKey,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        text = "30 ngày: ${ch.hired30d} · Đang làm: ${ch.workingOn}",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        data.crm30dAndOmnichannel?.let { crm ->
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HomeKpiChip("Chu kỳ CRM 30 ngày", crm.totalCycles30d.toString())
                HomeKpiChip("Hẹn phỏng vấn", crm.interviewScheduled30d.toString())
                HomeKpiChip("Đã chuyển đổi", crm.converted30d.toString())
                HomeKpiChip("Tỷ lệ chuyển đổi", "${String.format(Locale.US, "%.1f", crm.conversionRatePct)}%")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeCompactCtaButton("Báo cáo hiệu suất") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=analytics")
                }
                if (crm.canEditDispatchWeights) {
                    HomeCompactCtaButton("Trọng số chia Lead") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=weights")
                    }
                }
            }
        }
        data.vendorFinanceOverdue?.let { vf ->
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Công nợ quá hạn: ${HomeContract.formatVndVi(vf.totalOverduePayableMinor)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    fontWeight = FontWeight.SemiBold
                )
                HomeWebFallbackButton {
                    openBiWebCustomTab(context, serverUrl, "/finance/reports") {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun RenderQuietHomeCardBar(
    card: HomeRankedCard,
    summary: HomeSummaryPayload,
    actor: AppActor,
    viewModel: MiniBiViewModel,
    serverUrl: String
) {
    val context = LocalContext.current
    val (title, ctaLabel, targetPath, isWebOnly) = when (card.id) {
        "card_crm_operate" -> QuietCardMeta("Chăm sóc hồ sơ CRM", "Hồ sơ & Chăm sóc", "/crm/leads", false)
        "card_crm_manage" -> QuietCardMeta("Điều hành CRM", "Mở Quản lý CRM", "/crm/management", false)
        "card_recruit_ops" -> QuietCardMeta("Vận hành Tuyển dụng", "Tin tuyển dụng", "/recruitment-posts", false)
        "card_manager_people" -> QuietCardMeta(
            "Quản lý Nhân sự",
            if (summary.cardManagerPeople?.canApproveLeave == true) "Duyệt phép" else "Mở trên Web",
            if (summary.cardManagerPeople?.canApproveLeave == true) "/leave?tab=approvals" else "/admin/attendance",
            summary.cardManagerPeople?.canApproveLeave != true
        )
        "card_partner_finance" -> QuietCardMeta("Tài chính Đối tác", "Mở trên Web", "/finance/vendors", true)
        "card_admin" -> QuietCardMeta("Quản trị Hệ thống", "Mở trên Web", "/admin/organization/persons", true)
        else -> return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("home_quiet_${card.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        if (isWebOnly) {
            HomeWebFallbackButton {
                openBiWebCustomTab(context, serverUrl, targetPath) {
                    viewModel.showBanner(it, isError = true)
                }
            }
        } else {
            HomeCompactCtaButton(ctaLabel) {
                executeHomeRouteAction(context, actor, viewModel, serverUrl, targetPath)
            }
        }
    }
}

private data class QuietCardMeta(
    val title: String,
    val ctaLabel: String,
    val targetPath: String,
    val isWebOnly: Boolean
)

@Composable
private fun HomeCardHeaderRow(
    title: String,
    actions: @Composable () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            actions()
        }
    }
}

@Composable
private fun HomeKpiChip(
    label: String,
    value: String,
    highlightDanger: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlightDanger) SemanticColors.ErrorBg else SemanticColors.SurfaceSubtle,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightDanger) SemanticColors.ErrorText else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                fontWeight = FontWeight.ExtraBold,
                color = if (highlightDanger) SemanticColors.ErrorText else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
internal fun HomeCompactCtaButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    testTag: String? = null,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(15.dp))
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
internal fun HomeWebFallbackButton(
    label: String = "Mở trên Web",
    testTag: String? = null,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier
            .heightIn(min = 44.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/**
 * Unified TopBar Notifications Dialog combining CRM Notifications (`/api/crm/notifications`)
 * and Worker Transfer Notifications (`/api/direct-entry/worker-profiles/notifications`).
 * Preserves existing `transfer_notif_mark_all_read_button` and `transfer_notif_item_<id>` testTags,
 * and enforces strict 0-PII redaction for pure BoD viewers.
 */
@Composable
fun UnifiedNotificationsDialog(
    transferItems: List<WorkerTransferNotificationItem>,
    transferUnreadCount: Int,
    crmItems: List<CrmNotificationItem>,
    crmUnreadCount: Int,
    isPureBodViewer: Boolean,
    onDismiss: () -> Unit,
    onMarkAllRead: () -> Unit,
    onClickTransferItem: (WorkerTransferNotificationItem) -> Unit,
    onClickCrmItem: (CrmNotificationItem) -> Unit,
    onApproveTemporaryLoan: ((WorkerTransferNotificationItem) -> Unit)? = null,
    onRejectTemporaryLoan: ((WorkerTransferNotificationItem) -> Unit)? = null,
    loanDecisionBusy: Boolean = false
) {
    val totalUnread = transferUnreadCount + (if (isPureBodViewer) 0 else crmUnreadCount)
    val visibleCrmItems = if (isPureBodViewer) emptyList() else crmItems

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SemanticColors.SurfaceLight,
        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
        modifier = Modifier.testTag("unified_notifications_dialog"),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thông báo hệ thống",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (totalUnread > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("transfer_notif_mark_all_read_button")
                    ) {
                        Text("Đọc hết", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (visibleCrmItems.isEmpty() && transferItems.isEmpty()) {
                    Text(
                        text = "Hiện không có thông báo mới cần xử lý.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                if (visibleCrmItems.isNotEmpty()) {
                    Text(
                        text = "Thông báo CRM & Lịch hẹn dự án",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    visibleCrmItems.forEach { item ->
                        val isUnread = !item.isRead
                        val kindLabel = CrmContract.notificationKindLabelVi(item.kind)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (isUnread) SemanticColors.WarningBg else SemanticColors.SurfaceSubtle
                                )
                                .clickable { onClickCrmItem(item) }
                                .padding(10.dp)
                                .testTag("crm_notif_item_${item.notificationId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HrpStatusBadge(
                                    text = kindLabel,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.primary
                                )
                                if (isUnread) {
                                    HrpStatusBadge(
                                        text = "Mới",
                                        containerColor = SemanticColors.ErrorBg,
                                        contentColor = SemanticColors.ErrorText
                                    )
                                }
                            }
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                            if (item.body.isNotBlank()) {
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary
                                )
                            }
                        }
                    }
                }
                if (transferItems.isNotEmpty()) {
                    Text(
                        text = "Điều chuyển & Tăng cường nhân sự",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    transferItems.forEach { notif ->
                        val isUnread = notif.readAt == null
                        val timeUi = DirectEntryContract.formatIsoTimestampHcmUi(notif.createdAt)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (notif.isTemporaryLoan) SemanticColors.InfoBg
                                    else if (isUnread) SemanticColors.WarningBg
                                    else SemanticColors.SurfaceSubtle
                                )
                                .clickable { onClickTransferItem(notif) }
                                .padding(10.dp)
                                .testTag("transfer_notif_item_${notif.notificationId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    HrpStatusBadge(
                                        text = if (notif.isTemporaryLoan) "Tăng cường" else "Điều chuyển",
                                        containerColor = if (notif.isTemporaryLoan) MaterialTheme.colorScheme.primaryContainer else SemanticColors.WarningBg,
                                        contentColor = if (notif.isTemporaryLoan) MaterialTheme.colorScheme.primary else SemanticColors.WarningText
                                    )
                                    Text(
                                        text = notif.workerDisplayName.ifBlank { "NLĐ chuyển dự án" },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isUnread) {
                                    HrpStatusBadge(
                                        text = "Mới",
                                        containerColor = SemanticColors.ErrorBg,
                                        contentColor = SemanticColors.ErrorText
                                    )
                                }
                            }
                            if (!notif.sourceProjectName.isNullOrBlank()) {
                                val targetSuffix = notif.targetProjectName?.takeIf { it.isNotBlank() }?.let { " → $it" }.orEmpty()
                                Text(
                                    text = (if (notif.isTemporaryLoan) "Dự án chính: " else "Dự án nguồn: ") +
                                        notif.sourceProjectName + targetSuffix,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary
                                )
                            }
                            Text(
                                text = notif.actionSummary.ifBlank {
                                    if (notif.isTemporaryLoan) {
                                        "Đề nghị tăng cường tạm thời — vui lòng xác nhận đồng ý hoặc từ chối."
                                    } else {
                                        "Nhân sự đã được gắn sang dự án mới — cần chốt nghỉ ở dự án nguồn."
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            if (notif.isTemporaryLoan && !notif.targetEntryId.isNullOrBlank() && notif.resolvedAt == null) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Button(
                                        enabled = !loanDecisionBusy,
                                        onClick = { onApproveTemporaryLoan?.invoke(notif) ?: onClickTransferItem(notif) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .testTag("notif_loan_approve_${notif.targetEntryId}")
                                    ) {
                                        Text("Đồng ý tăng cường", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        enabled = !loanDecisionBusy,
                                        onClick = { onRejectTemporaryLoan?.invoke(notif) ?: onClickTransferItem(notif) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .heightIn(min = 34.dp)
                                            .testTag("notif_loan_reject_${notif.targetEntryId}")
                                    ) {
                                        Text("Từ chối tăng cường", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            if (timeUi.isNotBlank()) {
                                Text(
                                    text = timeUi,
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = SemanticColors.TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Đóng")
            }
        }
    )
}

@Composable
fun TemporaryLoanDecisionDialog(
    target: TemporaryLoanDecisionTarget,
    busy: Boolean,
    onDismiss: () -> Unit,
    onApprove: (String?) -> Unit,
    onReject: (String?) -> Unit
) {
    var note by remember(target.targetEntryId) { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = SemanticColors.SurfaceLight,
        shape = RoundedCornerShape(HrpDesignTokens.RadiusHero),
        modifier = Modifier.testTag("temporary_loan_decision_dialog"),
        title = {
            Text(
                text = "Duyệt đề nghị tăng cường tạm thời",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "NLĐ: ${target.workerDisplayName}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                val projectsLine = listOfNotNull(
                    target.sourceProjectName?.takeIf { it.isNotBlank() }?.let { "Dự án chính: $it" },
                    target.targetProjectName?.takeIf { it.isNotBlank() }?.let { "Dự án tăng cường: $it" }
                ).joinToString("\n")
                if (projectsLine.isNotBlank()) {
                    Text(
                        text = projectsLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextPrimary
                    )
                }
                if (target.actionSummary.isNotBlank()) {
                    Text(
                        text = target.actionSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Text(
                    text = "Lưu ý: Xác nhận tăng cường vẫn giữ nguyên biên chế tại dự án chính và không chốt nghỉ hồ sơ gốc.",
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticColors.InfoText
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(1000) },
                    label = { Text("Ghi chú (không bắt buộc, tối đa 1000 ký tự)") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !busy,
                    minLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !busy,
                onClick = { onApprove(note.trim().ifEmpty { null }) },
                modifier = Modifier.testTag("loan_decision_approve_btn")
            ) {
                Text("Đồng ý tăng cường")
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(enabled = !busy, onClick = onDismiss) {
                    Text("Đóng")
                }
                OutlinedButton(
                    enabled = !busy,
                    onClick = { onReject(note.trim().ifEmpty { null }) },
                    modifier = Modifier.testTag("loan_decision_reject_btn")
                ) {
                    Text("Từ chối tăng cường", color = SemanticColors.ErrorText)
                }
            }
        }
    )
}
