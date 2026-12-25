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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Inventory2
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
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.AppActor
import com.example.data.AssetHoldingsContract
import com.example.data.AssetNotificationItem
import com.example.data.AttendanceAreaTab
import com.example.data.BackendHttpClient
import com.example.data.CrmContract
import com.example.data.CrmInboxContract
import com.example.data.CrmNotificationItem
import com.example.data.CrmPendingHandoffItem
import com.example.data.CrmQldaPendingDisputeItem
import com.example.data.DirectEntryContract
import com.example.data.HomeMyAssetsSummary
import com.example.data.PersonAssetHoldingItem
import com.example.data.PersonAssetHoldingsPayload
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
        pathOnly == "/crm/inbox" || pathOnly.startsWith("/crm/inbox/") -> {
            val route = CrmInboxContract.parseInboxDeepLinkRoute(clean)
            viewModel.openCrmHub(
                tab = "inbox",
                conversationId = route.conversationId,
                inboxBucket = route.bucket,
                inboxCareCycleId = route.careCycleId
            )
        }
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
            if (!actor.isPartner) {
                val preferredQueue = when {
                    query.contains("queue=accountant", ignoreCase = true) -> "ACCOUNTANT"
                    query.contains("queue=supervisory", ignoreCase = true) -> "SUPERVISORY"
                    query.contains("queue=pm", ignoreCase = true) -> "PM"
                    else -> null
                }
                val initialTab = if (preferredQueue != null && preferredQueue != "PM") "LIST" else "CREATE"
                viewModel.openSalaryAdvanceDialog(
                    initialTab = initialTab,
                    preferredQueue = preferredQueue
                )
            } else {
                openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
            }
        }
        pathOnly == "/assets" || pathOnly.startsWith("/assets/") -> {
            viewModel.openMyAssetsSheet()
        }
        else -> {
            openBiWebCustomTab(context, serverUrl, clean) { viewModel.showBanner(it, isError = true) }
        }
    }
}

/**
 * 50% / 50% equal-width single-row switcher (`Không gian của tôi` | `Báo cáo chuyên sâu`).
 * Calm neutral pill track (`#ECEFF4`) with crisp white elevated active thumb,
 * enforcing `minHeight = 44.dp`, 1-line `tabularNums()`, and 0px horizontal overflow at `360dp`.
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
        shape = RoundedCornerShape(14.dp),
        color = SemanticColors.SwitcherTrackBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_overview_mode_switcher")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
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
                    shape = RoundedCornerShape(11.dp),
                    color = if (selected) SemanticColors.SurfaceLight else Color.Transparent,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .clip(RoundedCornerShape(11.dp))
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
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp).tabularNums(),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) SemanticColors.TextPrimary else SemanticColors.TextSecondary,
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
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (summary == null) {
                item(key = "home_unavailable_or_loading") {
                    if (loading) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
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
                                .padding(horizontal = 16.dp)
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

            val profileBio = summary.profileBanner?.jobTitle?.trim().orEmpty()
            val canAddProfileBio = profileBio.isEmpty() && summary.profileBanner?.readOnly == false

            // 1. Breathable Canvas Hero Header (NO outer card box, FULL user name, Bio matching Web BI, borderless refresh icon) + Soft Switcher
            item(key = "home_hero_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 2.dp)
                        .testTag("home_hero_card"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Xin chào, ${summary.actor.displayName}",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    lineHeight = 26.sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (profileBio.isNotEmpty() || canAddProfileBio) {
                                Text(
                                    text = if (profileBio.isNotEmpty()) profileBio else "+ Thêm Bio cá nhân…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (profileBio.isNotEmpty()) SemanticColors.TextSecondary else SemanticColors.TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            viewModel.openMyHrpProfileSheet(
                                                startInEditMode = summary.profileBanner?.readOnly == false
                                            )
                                        }
                                        .testTag("home_hero_bio")
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.loadHomeSummary(fresh = true, actorOverride = actor) },
                            enabled = !loading,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("home_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Làm mới",
                                tint = SemanticColors.TextMuted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    OverviewModeSwitcherBar(
                        activeMode = activeOverviewMode,
                        canViewReporting = summary.capabilities.hasRecruitmentReportingScope,
                        onSelectMode = { viewModel.setHomeOverviewMode(it) }
                    )
                }
            }

            // 2. Smart Quick-Launch (borderless directly on soft canvas — NO outer card box!)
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
                            .testTag("home_quick_launch_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Truy cập nhanh",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextSecondary
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { quickLaunchPinSheetOpen = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("home_quick_launch_customize_button"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = SemanticColors.TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Ghim (${effectivePins.size}/2)",
                                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                                    fontWeight = FontWeight.Medium,
                                    color = SemanticColors.TextMuted
                                )
                            }
                        }
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quick_launch_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(slots, key = { it.entry.entryId }) { slot ->
                                Surface(
                                    shape = CircleShape,
                                    color = if (slot.pinned) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        SemanticColors.ChipNeutralBg
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 38.dp)
                                        .clip(CircleShape)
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
                                            .heightIn(min = 38.dp)
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (slot.pinned) {
                                            Icon(
                                                imageVector = Icons.Default.PushPin,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            text = slot.entry.shortLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (slot.pinned) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                SemanticColors.TextPrimary
                                            },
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
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        ProfileBannerCardContent(
                            banner = banner,
                            onOpenProfile = { viewModel.openMyHrpProfileSheet() }
                        )
                    }
                }
            }

            // 3b. Card "Tài sản của tôi" (`my_assets_summary`) when activeCount > 0 or unacknowledgedCount > 0
            val myAssets = summary.myAssetsSummary
            if (myAssets != null && (myAssets.activeCount > 0 || myAssets.unacknowledgedCount > 0)) {
                item(key = "home_my_assets_summary_card") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        MyAssetsHomeSummaryCard(
                            summary = myAssets,
                            onOpenMyAssets = { viewModel.openMyAssetsSheet() }
                        )
                    }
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
                            .padding(horizontal = 16.dp)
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
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        RenderExpandedHomeBusinessCard(
                            card = card,
                            summary = summary,
                            actor = actor,
                            viewModel = viewModel,
                            serverUrl = serverUrl,
                            onOpenBulletins = onOpenBulletins
                        )
                    }
                }

                if (quietCards.isNotEmpty()) {
                    item(key = "home_quiet_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .testTag("home_quiet_section"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Không có việc tồn đọng",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextMuted
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .hrpCardSurface()
                            ) {
                                quietCards.forEachIndexed { idx, card ->
                                    if (idx > 0) {
                                        HorizontalDivider(
                                            thickness = 0.5.dp,
                                            color = SemanticColors.HairlineDivider,
                                            modifier = Modifier.padding(horizontal = 14.dp)
                                        )
                                    }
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

@Composable
private fun ProfileBannerCardContent(
    banner: HomeProfileBanner,
    onOpenProfile: () -> Unit
) {
    val statusSuffix = when {
        banner.profileState == "UNLINKED_ACCOUNT" -> "Chưa liên kết"
        banner.missingCount > 0 -> "Thiếu ${banner.missingCount} mục"
        else -> "Đầy đủ"
    }
    val statusColor = when {
        banner.profileState == "UNLINKED_ACCOUNT" || banner.missingCount > 0 -> SemanticColors.WarningLight
        else -> SemanticColors.SuccessLight
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .testTag("home_card_profile_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenProfile)
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("home_profile_banner_open_button"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Hồ sơ nhân sự",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextMuted
                    )
                    Text(
                        text = statusSuffix,
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
                Text(
                    text = if (banner.readOnly) {
                        MANDATORY_PROFILE_READ_ONLY_COPY
                    } else {
                        "Chạm để cập nhật SĐT, email, địa chỉ & Bio cá nhân"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    ),
                    color = SemanticColors.TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("home_profile_banner_readonly_subtitle")
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Xem hồ sơ",
                tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HrpReadOnlyProfileBottomSheet(
    banner: HomeProfileBanner?,
    detail: HrpProfilePayload?,
    loading: Boolean,
    onDismiss: () -> Unit,
    initialEditMode: Boolean = false,
    saving: Boolean = false,
    saveError: String? = null,
    saveSuccess: String? = null,
    onClearFeedback: () -> Unit = {},
    onSaveFields: ((phone: String, contactEmail: String, address: String, jobTitle: String, onSaved: () -> Unit) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val person = detail?.person
    val canEdit = detail?.canEditFields == true && person != null && onSaveFields != null
    var editMode by remember { mutableStateOf(false) }
    var bioInput by remember(person?.personId, person?.version) { mutableStateOf(person?.jobTitle.orEmpty()) }
    var phoneInput by remember(person?.personId, person?.version) { mutableStateOf(person?.phone.orEmpty()) }
    var emailInput by remember(person?.personId, person?.version) { mutableStateOf(person?.contactEmail.orEmpty()) }
    var addressInput by remember(person?.personId, person?.version) { mutableStateOf(person?.address.orEmpty()) }

    LaunchedEffect(canEdit, initialEditMode) {
        if (canEdit && initialEditMode) {
            bioInput = person?.jobTitle.orEmpty()
            phoneInput = person?.phone.orEmpty()
            emailInput = person?.contactEmail.orEmpty()
            addressInput = person?.address.orEmpty()
            editMode = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!saving) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .verticalScroll(rememberScrollState())
                .testTag("hrp_readonly_profile_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (canEdit) Icons.Default.Edit else Icons.Default.Lock,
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
                if (canEdit && !editMode) {
                    TextButton(
                        onClick = {
                            onClearFeedback()
                            bioInput = person?.jobTitle.orEmpty()
                            phoneInput = person?.phone.orEmpty()
                            emailInput = person?.contactEmail.orEmpty()
                            addressInput = person?.address.orEmpty()
                            editMode = true
                        },
                        modifier = Modifier.testTag("hrp_profile_edit_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Chỉnh sửa", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!canEdit && !(loading && banner?.readOnly == false)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticColors.InfoBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = MANDATORY_PROFILE_READ_ONLY_COPY,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.InfoText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!saveSuccess.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticColors.SuccessBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hrp_profile_save_success")
                ) {
                    Text(
                        text = saveSuccess,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.SuccessText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!saveError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SemanticColors.ErrorBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hrp_profile_save_error")
                ) {
                    Text(
                        text = saveError,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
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

            if (canEdit && editMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile(cornerRadius = 12.dp)
                        .padding(12.dp)
                        .testTag("hrp_profile_edit_form"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Cập nhật thông tin liên hệ & Bio cá nhân",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = {
                            if (it.length <= 120) {
                                bioInput = it
                                onClearFeedback()
                            }
                        },
                        label = { Text("Bio cá nhân / Chức danh") },
                        placeholder = { Text("VD: Trưởng nhóm tuyển dụng · KCN Bắc Giang") },
                        singleLine = true,
                        enabled = !saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hrp_profile_edit_bio")
                    )
                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = {
                            if (it.length <= 32) {
                                phoneInput = it
                                onClearFeedback()
                            }
                        },
                        label = { Text("Số điện thoại") },
                        placeholder = { Text("VD: 0912345678") },
                        singleLine = true,
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hrp_profile_edit_phone")
                    )
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = {
                            if (it.length <= 254) {
                                emailInput = it
                                onClearFeedback()
                            }
                        },
                        label = { Text("Email liên hệ") },
                        placeholder = { Text("VD: ten@hrpartner.vn") },
                        singleLine = true,
                        enabled = !saving,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hrp_profile_edit_email")
                    )
                    OutlinedTextField(
                        value = addressInput,
                        onValueChange = {
                            if (it.length <= 400) {
                                addressInput = it
                                onClearFeedback()
                            }
                        },
                        label = { Text("Địa chỉ") },
                        minLines = 2,
                        maxLines = 3,
                        enabled = !saving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hrp_profile_edit_address")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onClearFeedback()
                                editMode = false
                            },
                            enabled = !saving,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hrp_profile_cancel_edit_button")
                        ) {
                            Text("Hủy")
                        }
                        Button(
                            onClick = {
                                onSaveFields?.invoke(
                                    phoneInput,
                                    emailInput,
                                    addressInput,
                                    bioInput
                                ) {
                                    editMode = false
                                }
                            },
                            enabled = !saving,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("hrp_profile_save_button")
                        ) {
                            if (saving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(if (saving) "Đang lưu…" else "Lưu thay đổi")
                        }
                    }
                }
            }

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
                if (!jobTitle.isNullOrBlank()) ProfileReadOnlyRow("Bio cá nhân", jobTitle)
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
            actionLabel = "Mở CRM",
            onActionClick = {
                executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/leads")
            }
        )
        HomeKpiStatStrip(
            metrics = buildList {
                add(HomeKpiMetric("Quá hạn", data.overdueCount.toString(), highlightDanger = data.overdueCount > 0))
                add(HomeKpiMetric("Đến hạn hôm nay", data.dueTodayCount.toString()))
                add(HomeKpiMetric("Hẹn hôm nay", data.todayAppointmentsCount.toString()))
                add(
                    HomeKpiMetric(
                        label = "Quá hạn 10 phút",
                        value = data.slaBreachedCount.toString(),
                        highlightDanger = data.slaBreachedCount > 0,
                        onClick = {
                            viewModel.openCrmHub(
                                tab = "inbox",
                                onlySlaBreached = if (data.slaBreachedCount > 0) true else null
                            )
                        }
                    )
                )
                add(HomeKpiMetric("Hồ sơ mở", data.totalActiveCount.toString()))
                if (data.mismatchOrDisputeCount > 0) {
                    add(HomeKpiMetric("Lệch / Khiếu nại", data.mismatchOrDisputeCount.toString(), highlightDanger = true))
                }
            }
        )
        data.disputeAttentionItems.take(4).forEach { attention ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (!attention.careCycleId.isNullOrBlank()) {
                            viewModel.openCrmHub(tab = "leads", careCycleId = attention.careCycleId)
                        } else {
                            viewModel.openCrmHub(tab = "leads", careCycleId = null)
                            viewModel.openCrmDisputesSheet()
                        }
                    }
                    .padding(vertical = 8.dp)
                    .testTag("home_crm_dispute_attention_${attention.disputeId ?: attention.careCycleId ?: attention.fullName}"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(attention.fullName)
                                attention.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        HrpStatusBadge(
                            text = if (attention.itemKind == "OPEN_DISPUTE") {
                                CrmContract.qldaDisputeStatusLabelVi(attention.qldaResponseStatus)
                            } else {
                                "Lệch dự án"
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
                        Text(projectInfo, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextMuted)
                    }
                    attention.qldaResponseNote?.takeIf { it.isNotBlank() }?.let { note ->
                        Text("Phản hồi QLDA: $note", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        data.items.take(4).forEach { item ->
            val phoneMasked = item.primaryPhone?.contains('*') == true
            val canDial = CrmContract.isDialablePhone(item.primaryPhone, phoneMasked, false)
            val isMutableStage = item.stage in setOf("NEW", "CONTACTING", "INTERVIEW_SCHEDULED")
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.openCrmHub(tab = "leads", careCycleId = item.careCycleId) }
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.fullName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = HomeContract.CRM_HOME_STAGE_LABELS[item.stage] ?: "Đang chăm sóc",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                if (!item.primaryPhone.isNullOrBlank()) {
                    Text(
                        text = item.primaryPhone,
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = SemanticColors.TextMuted
                    )
                }
                if (item.assignmentOrigin == "PRIORITY_OFFBOARDING_VENDOR_PM" || item.protectionKind == "OFFBOARDING" || item.protectionKind == "WEB" || item.stopCareProposed || item.hasNewInboundTouch) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.assignmentOrigin == "PRIORITY_OFFBOARDING_VENDOR_PM") {
                            HrpStatusBadge("Bảo hộ QLDA (NLĐ Vendor nghỉ)", SemanticColors.InfoBg, SemanticColors.InfoText)
                        } else if (item.protectionKind == "OFFBOARDING") {
                            HrpStatusBadge("Bảo hộ NLĐ nghỉ", SemanticColors.InfoBg, SemanticColors.InfoText)
                        } else if (item.protectionKind == "WEB") {
                            HrpStatusBadge("Bảo hộ đơn Web", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        if (item.stopCareProposed) {
                            HrpStatusBadge("Đề xuất ngừng CS", SemanticColors.WarningBg, SemanticColors.WarningText)
                        }
                        if (item.hasNewInboundTouch) {
                            HrpStatusBadge("Tin nhắn mới", SemanticColors.SuccessBg, SemanticColors.SuccessText)
                        }
                    }
                }
                if (canDial || isMutableStage) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (canDial) {
                            HomeTonalInlineAction(
                                label = "Gọi",
                                icon = Icons.Default.Call,
                                highlightPrimary = true,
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
                            HomeTonalInlineAction(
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
                        }
                    }
                }
            }
        }
        val inboxReadWatermarks by viewModel.crmInboxReadWatermarks.collectAsStateWithLifecycle()
        data.inboxItems.take(4).forEach { conv ->
            val effUnread = CrmInboxContract.effectiveUnreadCount(
                rawUnreadCount = conv.unreadCount,
                watermarkMs = inboxReadWatermarks[conv.conversationId],
                latestServerMsgMs = CrmInboxContract.parseServerTimestampMillisOrNull(conv.lastMessageAt)
                    ?: CrmInboxContract.parseServerTimestampMillisOrNull(conv.waitingAgentReplySince)
            )
            val channelLabel = if (conv.channelKind == "FACEBOOK_PAGE") "Fanpage" else "Zalo OA"
            val subText = when {
                conv.slaBreached -> "Quá hạn 10 phút · Trả lời"
                effUnread > 0 -> "$effUnread chưa đọc · Trả lời"
                else -> "Hộp thư · Trả lời"
            }
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "$channelLabel · ${conv.contactFullName ?: conv.externalDisplayName ?: "Khách hàng"}",
                subtitle = subText,
                subtitleColor = if (conv.slaBreached) SemanticColors.ErrorText else if (effUnread > 0) SemanticColors.WarningText else SemanticColors.TextMuted,
                testTag = "home_crm_operate_inbox_${conv.conversationId}",
                onClick = {
                    executeHomeRouteAction(
                        context = context,
                        actor = actor,
                        viewModel = viewModel,
                        serverUrl = serverUrl,
                        routeOrPath = "/crm/inbox?conversation_id=${Uri.encode(conv.conversationId)}"
                    )
                }
            )
        }
        data.managedProjectAppointments.take(4).forEach { appt ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = appt.fullName,
                subtitle = "${appt.projectName ?: appt.projectId.orEmpty()} · ${HomeContract.formatShortDateVi(appt.scheduledAt)}",
                onClick = { viewModel.openCrmHub(tab = "leads", careCycleId = appt.careCycleId) }
            )
        }
    }
}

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
            actionLabel = if (data.resolverOnlyMode) "Khiếu nại mở" else "Quản lý CRM",
            actionTestTag = if (data.resolverOnlyMode) "home_crm_resolver_open_disputes_cta" else null,
            onActionClick = {
                if (data.resolverOnlyMode) {
                    viewModel.openCrmHub(tab = "management")
                    viewModel.openCrmDisputesSheet()
                } else {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=reconcile")
                }
            }
        )
        HomeKpiStatStrip(
            metrics = if (data.resolverOnlyMode) {
                listOf(HomeKpiMetric("Khiếu nại mở", data.openDisputesCount.toString(), highlightDanger = data.openDisputesCount > 0))
            } else {
                listOf(
                    HomeKpiMetric("Kho chung", data.commonPoolQueued.toString()),
                    HomeKpiMetric(
                        label = "Chờ gán thư",
                        value = data.inboxNeedsAssignmentCount.toString(),
                        highlightDanger = data.inboxNeedsAssignmentCount > 0,
                        onClick = {
                            executeHomeRouteAction(
                                context = context,
                                actor = actor,
                                viewModel = viewModel,
                                serverUrl = serverUrl,
                                routeOrPath = "/crm/inbox?bucket=NEEDS_ASSIGNMENT"
                            )
                        }
                    ),
                    HomeKpiMetric("Chờ đối soát", data.pendingReconcileCount.toString(), highlightDanger = data.pendingReconcileCount > 0),
                    HomeKpiMetric("Khiếu nại mở", data.openDisputesCount.toString(), highlightDanger = data.openDisputesCount > 0),
                    HomeKpiMetric("Ngừng CS", data.stopCareProposedCount.toString())
                )
            }
        )
        data.openDisputeItems.take(4).forEach { dispute ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.openCrmHub(tab = "management")
                        viewModel.openCrmDisputesSheet()
                    }
                    .padding(vertical = 8.dp)
                    .testTag("home_crm_manage_dispute_${dispute.disputeId}"),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(dispute.fullName)
                                dispute.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary,
                            modifier = Modifier.weight(1f, fill = false)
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
                        color = SemanticColors.TextMuted
                    )
                    dispute.qldaResponseNote?.takeIf { it.isNotBlank() }?.let { note ->
                        Text("QLDA: $note", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                    }
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (!data.resolverOnlyMode) {
            data.unassignedInboxItems.take(4).forEach { conv ->
                val channelLabel = if (conv.channelKind == "FACEBOOK_PAGE") "Fanpage" else "Zalo OA"
                HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
                HomeTappableRowItem(
                    title = "$channelLabel · ${conv.contactFullName ?: conv.externalDisplayName ?: "Khách hàng"}",
                    subtitle = if (conv.slaBreached) "Quá hạn 10 phút · Phân công" else "Chưa gán · Phân công",
                    subtitleColor = if (conv.slaBreached) SemanticColors.ErrorText else SemanticColors.WarningText,
                    testTag = "home_crm_manage_inbox_${conv.conversationId}",
                    onClick = {
                        executeHomeRouteAction(
                            context = context,
                            actor = actor,
                            viewModel = viewModel,
                            serverUrl = serverUrl,
                            routeOrPath = "/crm/inbox?bucket=NEEDS_ASSIGNMENT&conversation_id=${Uri.encode(conv.conversationId)}"
                        )
                    }
                )
            }
            data.reconcileItems.take(4).forEach { item ->
                HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
                HomeTappableRowItem(
                    title = item.fullName,
                    subtitle = HomeContract.RECONCILE_TIER_LABELS[item.matchTier] ?: "Chờ đối soát",
                    onClick = { viewModel.openCrmHub(tab = "management") }
                )
            }
        }
    }
}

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
            actionLabel = if (canDirectEntry) "+ Nhập hồ sơ" else "Tin tuyển dụng",
            onActionClick = {
                val target = if (canDirectEntry) "/direct-entry" else "/recruitment-posts"
                executeHomeRouteAction(context, actor, viewModel, serverUrl, target)
            }
        )
        HomeKpiStatStrip(
            metrics = listOf(
                HomeKpiMetric("Tuyển tuần", data.myHiredWeekCount.toString()),
                HomeKpiMetric("Tuyển tháng", data.myHiredMonthCount.toString()),
                HomeKpiMetric("Chờ xác nhận", data.pendingConfirmationCount.toString()),
                HomeKpiMetric(
                    label = "Rà soát CCCD",
                    value = data.cccdNeedsReviewCount.toString(),
                    highlightDanger = data.cccdNeedsReviewCount > 0,
                    onClick = if (data.cccdNeedsReviewCount > 0) {
                        { executeHomeRouteAction(context, actor, viewModel, serverUrl, "/dashboard?tab=cccd-review") }
                    } else null
                ),
                HomeKpiMetric(
                    label = "Điều chuyển",
                    value = data.transferUnreadCount.toString(),
                    highlightDanger = data.transferUnreadCount > 0,
                    onClick = if (data.transferUnreadCount > 0) {
                        { executeHomeRouteAction(context, actor, viewModel, serverUrl, "/direct-entry/workers?scope=managed") }
                    } else null
                )
            )
        )
        var rejectHandoffTarget by remember { mutableStateOf<CrmPendingHandoffItem?>(null) }
        var rejectHandoffReason by remember { mutableStateOf("") }
        var declineDisputeTarget by remember { mutableStateOf<CrmQldaPendingDisputeItem?>(null) }
        var declineDisputeNote by remember { mutableStateOf("") }

        data.pendingItems.take(4).forEach { item ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            if (item.isTemporaryLoan) {
                val loanTargetId = item.targetEntryId?.trim().orEmpty()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("home_recruit_loan_item_${loanTargetId.ifBlank { item.entryId }}"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${item.workerName} (${item.employeeCode})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = HomeContract.RECRUIT_ISSUE_LABELS[item.issueKind] ?: "Đề nghị tăng cường tạm thời",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = SemanticColors.InfoText
                    )
                    val routeLine = listOfNotNull(
                        item.sourceProjectName?.let { "Dự án chính: $it" },
                        (item.targetProjectName ?: item.projectName)?.let { "Tăng cường: $it" }
                    ).joinToString(" → ")
                    if (routeLine.isNotBlank()) {
                        Text(routeLine, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextMuted)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HomeTonalInlineAction(
                            label = "Đồng ý tăng cường",
                            highlightPrimary = true,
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
                        HomeTonalInlineAction(
                            label = "Từ chối tăng cường",
                            testTag = "home_loan_reject_$loanTargetId"
                        ) {
                            viewModel.openTemporaryLoanDecisionFromHomeItem(item)
                        }
                    }
                }
            } else {
                val targetPath = when (item.issueKind) {
                    "TRANSFER_NOTIFICATION" -> "/direct-entry/workers?scope=managed"
                    "CCCD_MISMATCH", "CCCD_QR_UNREADABLE", "CCCD_PENDING" -> "/dashboard?tab=cccd-review"
                    else -> "/direct-entry/workers?scope=recruited"
                }
                HomeTappableRowItem(
                    title = "${item.workerName} (${item.employeeCode})",
                    subtitle = HomeContract.RECRUIT_ISSUE_LABELS[item.issueKind] ?: "Chờ xác nhận đầu vào",
                    subtitleColor = SemanticColors.WarningText,
                    onClick = { executeHomeRouteAction(context, actor, viewModel, serverUrl, targetPath) }
                )
            }
        }
        data.crmPendingHandoffs?.takeIf { it.actionableTotalCount > 0 || it.items.isNotEmpty() || it.qldaDisputes.isNotEmpty() }?.let { handoffs ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .testTag("home_recruit_crm_handoffs_section"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.openCrmHandoffsSheet() },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bàn giao CRM & Khiếu nại QLDA (${handoffs.actionableTotalCount})",
                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                handoffs.items.take(4).forEach { h ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(cornerRadius = 10.dp)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = buildString {
                                append(h.fullName)
                                h.workerCode?.takeIf { it.isNotBlank() }?.let { append(" · $it") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Dự án: ${h.targetProjectName ?: h.targetProjectId} · NVTV: ${h.advisorDisplayName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextMuted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeTonalInlineAction("Tiếp nhận", highlightPrimary = true) {
                                viewModel.acceptCrmHandoffToNewEntry(h)
                            }
                            HomeTonalInlineAction("Từ chối") {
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
                            .hrpMutedTile(cornerRadius = 10.dp, containerColor = SemanticColors.WarningBg)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Khiếu nại: ${d.fullName}${d.workerCode?.let { " · $it" }.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "NVTV: ${d.claimantDisplayName} · ${d.reason}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HomeTonalInlineAction("Đã xử lý", highlightPrimary = true) {
                                viewModel.submitQldaDisputeResponse(d.disputeId, "HANDLED")
                            }
                            HomeTonalInlineAction("Từ chối") {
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
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "${adv.workerName} · ${HomeContract.formatVndVi(adv.requestedAmountVnd)}",
                subtitle = HomeContract.formatSalaryAdvanceStateVi(adv.requestState, adv.evidenceReviewState),
                subtitleColor = SemanticColors.WarningText,
                onClick = { executeHomeRouteAction(context, actor, viewModel, serverUrl, "/salary-advances") }
            )
        }
        data.workerAttendanceAnomalies?.takeIf { it.openCount > 0 }?.let { anom ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "Bất thường chấm công NLĐ",
                subtitle = "${anom.openCount} mục cần xử lý trên Web",
                subtitleColor = SemanticColors.WarningText,
                isExternalWeb = true,
                onClick = {
                    openBiWebCustomTab(context, serverUrl, "/attendance/workers") {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            )
        }
    }
}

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
            actionLabel = when {
                data.canApproveLeave -> "Duyệt phép"
                data.canViewAttendanceReport || data.canViewLeaveAdmin -> "Mở Web"
                else -> null
            },
            onActionClick = {
                if (data.canApproveLeave) {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/leave?tab=approvals")
                } else {
                    val webTarget = if (data.canViewAttendanceReport) "/admin/attendance" else "/leave/admin"
                    openBiWebCustomTab(context, serverUrl, webTarget) {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            }
        )
        HomeKpiStatStrip(
            metrics = listOf(
                HomeKpiMetric("Duyệt phép", data.leavePendingCount.toString(), highlightDanger = data.leavePendingCount > 0),
                HomeKpiMetric("Giải trình", data.explanationPendingCount.toString(), highlightDanger = data.explanationPendingCount > 0),
                HomeKpiMetric("Duyệt báo cáo", data.workReportPendingCount.toString(), highlightDanger = data.workReportPendingCount > 0)
            )
        )
        data.leavePendingItems.take(3).forEach { item ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = item.employeeName,
                subtitle = "${HomeContract.LEAVE_PAY_LABELS[item.payTreatment] ?: "Nghỉ phép"} · ${HomeContract.formatHalfDaysVi(item.requestedUnits)}",
                onClick = { viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_APPROVAL) }
            )
        }
        data.explanationPendingItems.take(3).forEach { item ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = item.employeeName,
                subtitle = "${HomeContract.SLOT_STATUS_LABELS[item.originalSlotStatus] ?: "Cần giải trình"} · ${HomeContract.formatShortDateVi(item.businessDate)}",
                onClick = { viewModel.selectAttendanceSubTab(AttendanceAreaTab.EXPLANATION_APPROVAL) }
            )
        }
        data.workReportPendingItems.take(3).forEach { item ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "${item.assigneeName} · ${item.templateName}",
                subtitle = HomeContract.formatPeriodKeyVi(item.periodKey),
                onClick = { viewModel.navigateTo(MainDestination.WORK_REPORTS) }
            )
        }
    }
}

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
            actionLabel = "Chấm công",
            onActionClick = { viewModel.selectAttendanceSubTab(AttendanceAreaTab.CHECK_IN) }
        )
        HomeKpiStatStrip(
            metrics = listOf(
                HomeKpiMetric(
                    label = "Hôm nay",
                    value = if (data.todayCheckin.checkedIn) "${data.todayCheckin.checkinCount} lượt" else "Chưa chấm công",
                    highlightDanger = !data.todayCheckin.checkedIn,
                    valueTestTag = "home_kpi_today_checkin_value",
                    onClick = { viewModel.selectAttendanceSubTab(AttendanceAreaTab.CHECK_IN) }
                ),
                HomeKpiMetric(
                    label = "Ngày công tháng",
                    value = "${data.monthAttendance.checkedInDays} ngày"
                ),
                HomeKpiMetric(
                    label = "Phép còn lại",
                    value = if (data.leave.profileConfigured) HomeContract.formatHalfDaysVi(data.leave.availableUnits) else "Chưa cài",
                    onClick = if (canAccessLeave) {
                        { viewModel.selectAttendanceSubTab(AttendanceAreaTab.LEAVE_REQUEST) }
                    } else null
                )
            )
        )
        if (canAccessLeave && (data.myExplanations.todayEligibleMissingOrLateCount > 0 || data.myExplanations.pendingCount > 0)) {
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "Giải trình chấm công",
                subtitle = "${data.myExplanations.todayEligibleMissingOrLateCount} cần gửi · ${data.myExplanations.pendingCount} chờ duyệt",
                subtitleColor = if (data.myExplanations.todayEligibleMissingOrLateCount > 0) SemanticColors.WarningText else SemanticColors.TextMuted,
                onClick = { viewModel.selectAttendanceSubTab(AttendanceAreaTab.EXPLANATION) }
            )
        }
        if (data.myWorkReports.hasObligations && data.myWorkReports.items.isNotEmpty()) {
            val visibleReports = data.myWorkReports.items.take(2)
            val totalReportCount = maxOf(data.myWorkReports.items.size, data.myWorkReports.activeCount)
            visibleReports.forEach { wr ->
                val stateLabel = if (wr.isOverdue) "Quá hạn"
                else HomeContract.WORK_REPORT_STATE_LABELS[wr.submissionState] ?: wr.submissionState
                val formattedDate = HomeContract.formatPeriodKeyVi(wr.periodKey)
                HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
                HomeTappableRowItem(
                    title = wr.templateName,
                    subtitle = "$stateLabel · $formattedDate",
                    subtitleColor = if (wr.isOverdue || wr.submissionState == "REJECTED") SemanticColors.ErrorText else SemanticColors.TextMuted,
                    onClick = { viewModel.navigateTo(MainDestination.WORK_REPORTS) },
                    testTag = "home_work_report_row_${wr.obligationId}"
                )
            }
            if (totalReportCount > visibleReports.size) {
                HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.navigateTo(MainDestination.WORK_REPORTS) }
                        .padding(vertical = 8.dp)
                        .testTag("home_work_reports_view_all_row"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Xem tất cả báo cáo ($totalReportCount)",
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenBulletins)
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Bản tin HRPartner",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
                Text(
                    text = if (data.bulletins.unreadCount > 0) "${data.bulletins.unreadCount} bản tin mới" else "Không có tin mới",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = if (data.bulletins.unreadCount > 0) MaterialTheme.colorScheme.primary else SemanticColors.TextMuted
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (data.bulletins.unreadCount > 0) {
                    Text(
                        text = "Đọc tất cả",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { viewModel.markAllHomeBulletinsReadAndRefresh() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "Xem kho tin",
                    tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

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
            actionLabel = if (data.vendorFinance != null) "Mở Web" else "Ứng lương",
            onActionClick = {
                if (data.vendorFinance != null) {
                    openBiWebCustomTab(context, serverUrl, "/finance/vendors") {
                        viewModel.showBanner(it, isError = true)
                    }
                } else {
                    viewModel.openSalaryAdvanceDialog(
                        initialTab = "LIST",
                        preferredQueue = "ACCOUNTANT"
                    )
                }
            }
        )
        HomeKpiStatStrip(
            metrics = buildList {
                data.vendorFinance?.let { vf ->
                    add(HomeKpiMetric("Quá hạn đối tác", HomeContract.formatVndVi(vf.overduePayableMinor), highlightDanger = vf.overdueEntryCount > 0))
                    add(HomeKpiMetric("Đến hạn hôm nay", HomeContract.formatVndVi(vf.dueTodayPayableMinor)))
                }
                data.salaryAdvanceAccountant?.let { sa ->
                    add(HomeKpiMetric("Ứng lương mở", "${sa.openCount} đơn", highlightDanger = sa.openCount > 0))
                    add(HomeKpiMetric("Chờ đối chiếu", "${sa.pendingReviewCount} đơn"))
                }
            }
        )
        if (data.vendorFinance != null && data.salaryAdvanceAccountant != null) {
            val sa = data.salaryAdvanceAccountant
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "Hàng đợi Ứng lương Kế toán",
                subtitle = "${sa.openCount} đơn mở · ${sa.pendingReviewCount} chờ đối chiếu chứng từ",
                isExternalWeb = false,
                onClick = {
                    viewModel.openSalaryAdvanceDialog(
                        initialTab = "LIST",
                        preferredQueue = "ACCOUNTANT"
                    )
                }
            )
        }
        data.vendorFinance?.hotSubledgers?.take(4)?.forEach { ledger ->
            val targetPath = if (ledger.partnerKind == "VENDOR") {
                "/finance/vendors/${Uri.encode(ledger.partnerId)}"
            } else {
                "/finance/vendors"
            }
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = ledger.partnerDisplayName,
                subtitle = "${HomeContract.DUE_STATUS_LABELS[ledger.dueStatus] ?: "Phải trả"} · ${HomeContract.formatVndVi(ledger.currentBalanceMinor)}",
                isExternalWeb = true,
                onClick = {
                    openBiWebCustomTab(context, serverUrl, targetPath) {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            )
        }
    }
}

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
            actionLabel = "Mở Web",
            onActionClick = {
                openBiWebCustomTab(context, serverUrl, "/admin/organization/persons") {
                    viewModel.showBanner(it, isError = true)
                }
            }
        )
        HomeKpiStatStrip(
            metrics = listOf(
                HomeKpiMetric(
                    label = "Bảo trì BI",
                    value = if (data.maintenance.biEnabled) "Đang bật" else "Hoạt động",
                    highlightDanger = data.maintenance.biEnabled
                ),
                HomeKpiMetric("Tài khoản", "${data.activeUsersCount}/${data.totalUsersCount}"),
                HomeKpiMetric("Chưa gắn NS", data.unlinkedActiveUsersCount.toString()),
                HomeKpiMetric("Đối soát ĐD", data.openReviewHoldsCount.toString(), highlightDanger = data.openReviewHoldsCount > 0)
            )
        )
    }
}

/**
 * Card 8: `card_bod_0pii` — STRICT ZERO PII!
 * Renders aggregate workforce, CRM 30d funnel, omnichannel, and finance counts ONLY.
 * Never renders names, phones, CCCDs, emails, codes, or the literal token `"0-PII"`.
 */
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
            actionLabel = if (canViewReporting) "Báo cáo" else null,
            onActionClick = { viewModel.setHomeOverviewMode("reporting") }
        )
        data.workforce3Channels?.let { wf ->
            HomeKpiStatStrip(
                metrics = buildList {
                    add(HomeKpiMetric("Tuyển mới 30N", wf.hired30dTotal.toString()))
                    add(HomeKpiMetric("Đang làm việc", wf.workingOnCount.toString()))
                    add(HomeKpiMetric("Chờ nhận việc", wf.waitingPendingCount.toString()))
                    wf.d7RetentionPct?.let {
                        add(HomeKpiMetric("Giữ chân 7N", "${String.format(Locale.US, "%.1f", it)}%"))
                    }
                }
            )
            wf.channels.forEach { ch ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = HomeContract.BOD_CHANNEL_KEY_LABELS[ch.channelKey] ?: ch.channelKey,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                    Text(
                        text = "30 ngày: ${ch.hired30d} · Đang làm: ${ch.workingOn}",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                }
            }
        }
        data.crm30dAndOmnichannel?.let { crm ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeKpiStatStrip(
                metrics = listOf(
                    HomeKpiMetric("Chu kỳ CRM 30N", crm.totalCycles30d.toString()),
                    HomeKpiMetric("Hẹn PV", crm.interviewScheduled30d.toString()),
                    HomeKpiMetric("Chuyển đổi", crm.converted30d.toString()),
                    HomeKpiMetric("Tỷ lệ CĐ", "${String.format(Locale.US, "%.1f", crm.conversionRatePct)}%")
                )
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeTonalInlineAction("Báo cáo hiệu suất") {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=analytics")
                }
                if (crm.canEditDispatchWeights) {
                    HomeTonalInlineAction("Trọng số chia Lead") {
                        executeHomeRouteAction(context, actor, viewModel, serverUrl, "/crm/management?tab=weights")
                    }
                }
            }
        }
        data.salaryAdvanceSupervisory?.let { sup ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "Giám sát Ứng lương NLĐ",
                subtitle = "${sup.openCount} chờ duyệt · ${sup.pendingReviewCount} chờ đối chiếu",
                isExternalWeb = false,
                onClick = {
                    viewModel.openSalaryAdvanceDialog(
                        initialTab = "LIST",
                        preferredQueue = "SUPERVISORY"
                    )
                }
            )
        }
        data.vendorFinanceOverdue?.let { vf ->
            HorizontalDivider(thickness = 0.5.dp, color = SemanticColors.HairlineDivider)
            HomeTappableRowItem(
                title = "Công nợ quá hạn",
                subtitle = HomeContract.formatVndVi(vf.totalOverduePayableMinor),
                isExternalWeb = true,
                onClick = {
                    openBiWebCustomTab(context, serverUrl, "/finance/reports") {
                        viewModel.showBanner(it, isError = true)
                    }
                }
            )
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
    val (title, _, targetPath, isWebOnly) = when (card.id) {
        "card_crm_operate" -> QuietCardMeta("Chăm sóc hồ sơ CRM", "Hồ sơ & Chăm sóc", "/crm/leads", false)
        "card_crm_manage" -> QuietCardMeta("Điều hành CRM", "Mở Quản lý CRM", "/crm/management", false)
        "card_recruit_ops" -> QuietCardMeta("Vận hành Tuyển dụng", "Tin tuyển dụng", "/recruitment-posts", false)
        "card_manager_people" -> QuietCardMeta(
            "Quản lý Nhân sự",
            if (summary.cardManagerPeople?.canApproveLeave == true) "Duyệt phép" else "Mở trên Web",
            if (summary.cardManagerPeople?.canApproveLeave == true) "/leave?tab=approvals" else "/admin/attendance",
            summary.cardManagerPeople?.canApproveLeave != true
        )
        "card_partner_finance" -> if (
            summary.cardPartnerFinance?.vendorFinance == null &&
            summary.cardPartnerFinance?.salaryAdvanceAccountant != null
        ) {
            QuietCardMeta("Ứng lương Kế toán", "Ứng lương", "/salary-advances", false)
        } else {
            QuietCardMeta("Tài chính Đối tác", "Mở trên Web", "/finance/vendors", true)
        }
        "card_admin" -> QuietCardMeta("Quản trị Hệ thống", "Mở trên Web", "/admin/organization/persons", true)
        else -> return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                if (isWebOnly) {
                    openBiWebCustomTab(context, serverUrl, targetPath) {
                        viewModel.showBanner(it, isError = true)
                    }
                } else {
                    executeHomeRouteAction(context, actor, viewModel, serverUrl, targetPath)
                }
            }
            .padding(horizontal = 14.dp, vertical = 13.dp)
            .testTag("home_quiet_${card.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Icon(
            imageVector = if (isWebOnly) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.ChevronRight,
            contentDescription = null,
            tint = SemanticColors.TextMuted.copy(alpha = 0.75f),
            modifier = Modifier.size(if (isWebOnly) 15.dp else 18.dp)
        )
    }
}

private data class QuietCardMeta(
    val title: String,
    val ctaLabel: String,
    val targetPath: String,
    val isWebOnly: Boolean
)

private data class HomeKpiMetric(
    val label: String,
    val value: String,
    val highlightDanger: Boolean = false,
    val valueTestTag: String? = null,
    val onClick: (() -> Unit)? = null
)

internal fun isCompactNumericKpiValue(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.first().isDigit() && trimmed.length <= 8
}

@Composable
private fun HomeCardHeaderRow(
    title: String,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!actionLabel.isNullOrBlank() && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier)
            )
        }
    }
}

/**
 * Borderless 3-column typographic KPI stat strip (`tabular-nums`):
 * highlights non-zero alerts with subtle semantic tint/text instead of mini bordered boxes.
 */
@Composable
private fun HomeKpiStatStrip(
    metrics: List<HomeKpiMetric>
) {
    if (metrics.isEmpty()) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        metrics.chunked(3).forEach { rowMetrics ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Top
            ) {
                rowMetrics.forEach { metric ->
                    val isNumeric = isCompactNumericKpiValue(metric.value)
                    val cellMod = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .then(
                            if (metric.highlightDanger) {
                                Modifier.background(SemanticColors.ErrorBg.copy(alpha = 0.55f))
                            } else {
                                Modifier
                            }
                        )
                        .then(if (metric.onClick != null) Modifier.clickable(onClick = metric.onClick) else Modifier)
                        .padding(horizontal = if (metric.highlightDanger) 6.dp else 2.dp, vertical = 7.dp)
                    Column(
                        modifier = cellMod,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = metric.value,
                            style = if (isNumeric) {
                                MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 17.sp,
                                    lineHeight = 22.sp
                                ).tabularNums()
                            } else {
                                MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 17.sp
                                ).tabularNums()
                            },
                            fontWeight = FontWeight.Bold,
                            color = if (metric.highlightDanger) SemanticColors.ErrorText else SemanticColors.TextPrimary,
                            maxLines = if (isNumeric) 1 else 2,
                            overflow = if (isNumeric) TextOverflow.Ellipsis else TextOverflow.Clip,
                            modifier = if (metric.valueTestTag != null) Modifier.testTag(metric.valueTestTag) else Modifier
                        )
                        Text(
                            text = metric.label,
                            style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                            color = if (metric.highlightDanger) SemanticColors.ErrorText.copy(alpha = 0.85f) else SemanticColors.TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                repeat(3 - rowMetrics.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Clean full-row tappable list item with subtle trailing chevron `›` (replaces repetitive `[Mở]` buttons).
 */
@Composable
private fun HomeTappableRowItem(
    title: String,
    subtitle: String,
    subtitleColor: Color = SemanticColors.TextMuted,
    isExternalWeb: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = if (isExternalWeb) Icons.AutoMirrored.Filled.OpenInNew else Icons.Default.ChevronRight,
            contentDescription = null,
            tint = SemanticColors.TextMuted.copy(alpha = 0.7f),
            modifier = Modifier.size(if (isExternalWeb) 15.dp else 18.dp)
        )
    }
}

/**
 * Borderless soft tonal inline action chip used strictly for multi-choice decisions
 * (e.g. Temporary Loan Approve/Reject, CRM Call/Quick-Log).
 */
@Composable
private fun HomeTonalInlineAction(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlightPrimary: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlightPrimary) MaterialTheme.colorScheme.primaryContainer else SemanticColors.ChipNeutralBg,
        modifier = Modifier
            .heightIn(min = 34.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlightPrimary) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (highlightPrimary) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextPrimary,
                maxLines = 1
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
    HomeTonalInlineAction(
        label = label,
        icon = icon,
        highlightPrimary = false,
        testTag = testTag,
        onClick = onClick
    )
}

@Composable
internal fun HomeWebFallbackButton(
    label: String = "Mở trên Web",
    testTag: String? = null,
    onClick: () -> Unit
) {
    HomeTonalInlineAction(
        label = label,
        icon = Icons.AutoMirrored.Filled.OpenInNew,
        highlightPrimary = false,
        testTag = testTag,
        onClick = onClick
    )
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
    loanDecisionBusy: Boolean = false,
    assetItems: List<AssetNotificationItem> = emptyList(),
    assetUnreadCount: Int = 0,
    unacknowledgedAssetsCount: Int = 0,
    onClickAssetItem: ((AssetNotificationItem) -> Unit)? = null,
    onOpenMyAssets: (() -> Unit)? = null
) {
    val totalUnread = transferUnreadCount + (if (isPureBodViewer) 0 else crmUnreadCount) + assetUnreadCount
    val visibleCrmItems = if (isPureBodViewer) emptyList() else crmItems

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SemanticColors.SurfaceLight,
        tonalElevation = 0.dp,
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
                if (onOpenMyAssets != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile(
                                cornerRadius = 10.dp,
                                containerColor = if (unacknowledgedAssetsCount > 0) {
                                    SemanticColors.WarningBg
                                } else {
                                    SemanticColors.SurfaceSubtle
                                }
                            )
                            .clickable { onOpenMyAssets() }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("unified_notif_open_my_assets_row"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Tài sản của tôi & Bàn giao",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                        }
                        if (unacknowledgedAssetsCount > 0) {
                            HrpStatusBadge(
                                text = "$unacknowledgedAssetsCount chờ ký nhận",
                                containerColor = SemanticColors.ErrorBg,
                                contentColor = SemanticColors.ErrorText
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = SemanticColors.TextMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (visibleCrmItems.isEmpty() && transferItems.isEmpty() && assetItems.isEmpty()) {
                    Text(
                        text = "Hiện không có thông báo mới cần xử lý.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                if (assetItems.isNotEmpty()) {
                    Text(
                        text = "Thông báo Tài sản & CCDC",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    assetItems.forEach { item ->
                        val isUnread = !item.isRead
                        val timeUi = DirectEntryContract.formatIsoTimestampHcmUi(item.createdAt)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .hrpMutedTile(
                                    cornerRadius = 10.dp,
                                    containerColor = if (isUnread) SemanticColors.WarningBg else SemanticColors.SurfaceSubtle
                                )
                                .clickable { onClickAssetItem?.invoke(item) }
                                .padding(10.dp)
                                .testTag("asset_notif_item_${item.notificationId}"),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                HrpStatusBadge(
                                    text = AssetHoldingsContract.notificationTypeLabelVi(item.notificationType),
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
                            if (timeUi.isNotBlank()) {
                                Text(
                                    text = timeUi,
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = SemanticColors.TextMuted
                                )
                            }
                        }
                    }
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

@Composable
fun MyAssetsHomeSummaryCard(
    summary: HomeMyAssetsSummary,
    onOpenMyAssets: () -> Unit
) {
    val hasPendingAck = summary.unacknowledgedCount > 0
    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
        color = if (hasPendingAck) SemanticColors.WarningBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (hasPendingAck) SemanticColors.WarningBorder else SemanticColors.SurfaceBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(HrpDesignTokens.RadiusCard))
            .clickable { onOpenMyAssets() }
            .testTag("home_my_assets_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (hasPendingAck) {
                    SemanticColors.WarningLight.copy(alpha = 0.2f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Inventory2,
                        contentDescription = null,
                        tint = if (hasPendingAck) SemanticColors.WarningText else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Tài sản của tôi",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    if (hasPendingAck) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = SemanticColors.ErrorBg,
                            modifier = Modifier.testTag("home_my_assets_unacknowledged_badge")
                        ) {
                            Text(
                                text = "${summary.unacknowledgedCount} chờ ký nhận",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.ErrorText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val valueSuffix = if (summary.totalEstimatedValueVnd > 0L) {
                    " · Giá trị: ${com.example.data.HomeContract.formatVndVi(summary.totalEstimatedValueVnd)}"
                } else {
                    ""
                }
                Text(
                    text = "Đang giữ ${summary.activeCount} tài sản$valueSuffix",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Xem tài sản của tôi",
                tint = SemanticColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MyAssetsBottomSheet(
    holdingsPayload: PersonAssetHoldingsPayload?,
    loading: Boolean,
    errorMessage: String?,
    activeTab: String,
    acknowledgingHoldingId: String?,
    assetNotifications: List<AssetNotificationItem>,
    assetUnreadCount: Int,
    onSelectTab: (String) -> Unit,
    onRefresh: () -> Unit,
    onAcknowledgeHolding: (PersonAssetHoldingItem) -> Unit,
    onClickNotification: (AssetNotificationItem) -> Unit,
    onMarkAllNotificationsRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeHoldings = remember(holdingsPayload) {
        holdingsPayload?.activeHoldings.orEmpty().sortedByDescending { it.isUnacknowledged }
    }
    val historicalHoldings = remember(holdingsPayload) {
        holdingsPayload?.historicalHoldings.orEmpty()
    }
    val unackCount = holdingsPayload?.summary?.unacknowledgedCount
        ?: activeHoldings.count { it.isUnacknowledged }

    ModalBottomSheet(
        onDismissRequest = { if (acknowledgingHoldingId == null) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("my_assets_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tài sản của tôi & Bàn giao",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    val summary = holdingsPayload?.summary
                    if (summary != null) {
                        val valText = if (summary.totalEstimatedValueVnd > 0L) {
                            " · ${com.example.data.HomeContract.formatVndVi(summary.totalEstimatedValueVnd)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "Đang giữ: ${summary.activeCount} · Chờ ký nhận: ${summary.unacknowledgedCount}$valText",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !loading && acknowledgingHoldingId == null,
                    modifier = Modifier.testTag("my_assets_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Làm mới",
                        tint = SemanticColors.TextSecondary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("ACTIVE", "Đang giữ (${activeHoldings.size})", unackCount),
                    Triple("HISTORY", "Lịch sử (${historicalHoldings.size})", 0),
                    Triple("NOTIFICATIONS", "Thông báo", assetUnreadCount)
                ).forEach { (tabKey, label, badge) ->
                    val selected = activeTab == tabKey
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            SemanticColors.SurfaceSubtle
                        },
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tabKey) }
                            .testTag("my_assets_tab_$tabKey")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (badge > 0 && tabKey == "NOTIFICATIONS") "$label ($badge)" else label,
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.primary else SemanticColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SemanticColors.ErrorBg,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_assets_error_banner")
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (loading && holdingsPayload == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    when (activeTab) {
                        "HISTORY" -> {
                            if (historicalHoldings.isEmpty()) {
                                item {
                                    Text(
                                        text = "Chưa có lịch sử tài sản đã thu hồi / hoàn trả.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            } else {
                                items(historicalHoldings, key = { it.holdingId }) { item ->
                                    AssetHoldingItemCard(
                                        item = item,
                                        isActiveHolding = false,
                                        isAcknowledging = false,
                                        acknowledgeDisabled = true,
                                        onAcknowledge = {}
                                    )
                                }
                            }
                        }

                        "NOTIFICATIONS" -> {
                            if (assetUnreadCount > 0) {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = onMarkAllNotificationsRead,
                                            modifier = Modifier.testTag("my_assets_notif_mark_all_read_btn")
                                        ) {
                                            Text("Đánh dấu đã đọc tất cả")
                                        }
                                    }
                                }
                            }
                            if (assetNotifications.isEmpty()) {
                                item {
                                    Text(
                                        text = "Chưa có thông báo bàn giao tài sản nào.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            } else {
                                items(assetNotifications, key = { it.notificationId }) { notif ->
                                    val timeUi = DirectEntryContract.formatIsoTimestampHcmUi(notif.createdAt)
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .hrpMutedTile(
                                                cornerRadius = 12.dp,
                                                containerColor = if (!notif.isRead) {
                                                    SemanticColors.WarningBg
                                                } else {
                                                    SemanticColors.SurfaceSubtle
                                                }
                                            )
                                            .clickable { onClickNotification(notif) }
                                            .padding(12.dp)
                                            .testTag("my_assets_notif_item_${notif.notificationId}"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            HrpStatusBadge(
                                                text = AssetHoldingsContract.notificationTypeLabelVi(notif.notificationType),
                                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                                contentColor = MaterialTheme.colorScheme.primary
                                            )
                                            if (!notif.isRead) {
                                                HrpStatusBadge(
                                                    text = "Mới",
                                                    containerColor = SemanticColors.ErrorBg,
                                                    contentColor = SemanticColors.ErrorText
                                                )
                                            }
                                        }
                                        Text(
                                            text = notif.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        if (notif.body.isNotBlank()) {
                                            Text(
                                                text = notif.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.TextSecondary
                                            )
                                        }
                                        if (timeUi.isNotBlank()) {
                                            Text(
                                                text = timeUi,
                                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                                color = SemanticColors.TextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            if (activeHoldings.isEmpty()) {
                                item {
                                    Text(
                                        text = "Hiện bạn chưa được bàn giao tài sản hoặc CCDC nào đang hoạt động.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary,
                                        modifier = Modifier
                                            .padding(vertical = 12.dp)
                                            .testTag("my_assets_empty_active")
                                    )
                                }
                            } else {
                                items(activeHoldings, key = { it.holdingId }) { item ->
                                    AssetHoldingItemCard(
                                        item = item,
                                        isActiveHolding = true,
                                        isAcknowledging = acknowledgingHoldingId == item.holdingId,
                                        acknowledgeDisabled = acknowledgingHoldingId != null,
                                        onAcknowledge = { onAcknowledgeHolding(item) }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetHoldingItemCard(
    item: PersonAssetHoldingItem,
    isActiveHolding: Boolean,
    isAcknowledging: Boolean,
    acknowledgeDisabled: Boolean,
    onAcknowledge: () -> Unit
) {
    val needsAck = isActiveHolding && item.isUnacknowledged
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (needsAck) SemanticColors.WarningBg.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (needsAck) 1.5.dp else 1.dp,
            color = if (needsAck) SemanticColors.WarningBorder else SemanticColors.SurfaceBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("my_asset_holding_card_${item.holdingId}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.displayName.ifBlank { "Tài sản ${item.assetCode}" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    if (item.assetCode.isNotBlank()) {
                        Text(
                            text = "Mã TS: ${item.assetCode} · SL: ${item.assignedQuantity}",
                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (isActiveHolding) {
                    if (needsAck) {
                        HrpStatusBadge(
                            text = "Chờ ký nhận",
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText
                        )
                    } else {
                        HrpStatusBadge(
                            text = "Đã ký nhận",
                            containerColor = SemanticColors.SuccessBg,
                            contentColor = SemanticColors.SuccessText
                        )
                    }
                } else {
                    HrpStatusBadge(
                        text = "Đã hoàn trả",
                        containerColor = SemanticColors.SurfaceSubtle,
                        contentColor = SemanticColors.TextSecondary
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                HrpStatusBadge(
                    text = AssetHoldingsContract.assetClassLabelVi(item.assetClass),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary
                )
                item.warehouseName?.takeIf { it.isNotBlank() }?.let { wh ->
                    HrpStatusBadge(
                        text = "Kho: $wh",
                        containerColor = SemanticColors.SurfaceSubtle,
                        contentColor = SemanticColors.TextSecondary
                    )
                }
                item.costCategoryCode?.takeIf { it.isNotBlank() }?.let { cat ->
                    HrpStatusBadge(
                        text = cat,
                        containerColor = SemanticColors.SurfaceSubtle,
                        contentColor = SemanticColors.TextSecondary
                    )
                }
            }

            val metaLines = buildList {
                item.serialOrImei?.takeIf { it.isNotBlank() }?.let { add("Serial / IMEI: $it") }
                if (!item.simPhoneNumber.isNullOrBlank()) {
                    val carrierPart = item.simCarrier?.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    add("Số SIM: ${item.simPhoneNumber}$carrierPart")
                }
                item.accountIdentifier?.takeIf { it.isNotBlank() }?.let { acc ->
                    val seatPart = item.seatOrSubIdentifier?.takeIf { it.isNotBlank() }?.let { " · Seat: $it" }.orEmpty()
                    add("Tài khoản: $acc$seatPart")
                } ?: item.seatOrSubIdentifier?.takeIf { it.isNotBlank() }?.let { add("Seat / Thuê bao: $it") }
                item.unitEstimatedValueVnd?.takeIf { it > 0L }?.let { unitVal ->
                    add("Đơn giá ước tính: ${com.example.data.HomeContract.formatVndVi(unitVal)}")
                }
                val assignedTimeUi = DirectEntryContract.formatIsoTimestampHcmUi(item.assignedAt)
                val assignerPart = item.assignedByDisplayName?.takeIf { it.isNotBlank() }
                if (assignedTimeUi.isNotBlank() || assignerPart != null) {
                    add(
                        listOfNotNull(
                            assignerPart?.let { "Người giao: $it" },
                            assignedTimeUi.takeIf { it.isNotBlank() }?.let { "Giao lúc: $it" }
                        ).joinToString(" · ")
                    )
                }
                if (!item.acknowledgedAt.isNullOrBlank()) {
                    val ackUi = DirectEntryContract.formatIsoTimestampHcmUi(item.acknowledgedAt)
                    add("Đã ký nhận lúc: ${ackUi.ifBlank { item.acknowledgedAt }}")
                }
                if (!item.returnedAt.isNullOrBlank()) {
                    val retUi = DirectEntryContract.formatIsoTimestampHcmUi(item.returnedAt)
                    add("Thu hồi lúc: ${retUi.ifBlank { item.returnedAt }}")
                }
                item.handoverNote?.takeIf { it.isNotBlank() }?.let { add("Ghi chú bàn giao: $it") }
            }

            metaLines.forEach { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }

            if (needsAck) {
                Button(
                    onClick = onAcknowledge,
                    enabled = !acknowledgeDisabled,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .testTag("my_assets_ack_btn_${item.holdingId}")
                ) {
                    if (isAcknowledging) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Đang xác nhận…")
                    } else {
                        Text("Xác nhận đã nhận bàn giao", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
