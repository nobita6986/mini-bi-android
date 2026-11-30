package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PartnerFinanceAvailableProject
import com.example.data.PartnerFinanceContract
import com.example.data.PartnerFinanceError
import com.example.data.PartnerFinanceErrorKind
import com.example.data.PartnerFinanceMonthlyLegacyRow
import com.example.data.PartnerFinanceMonthlyReport
import com.example.data.PartnerFinanceMonthlyRow
import com.example.data.PartnerFinanceOverview
import com.example.data.PartnerFinanceSubLedger
import com.example.data.PartnerFinanceSubTab
import com.example.data.PartnerFinanceTransactionItem
import com.example.data.PartnerFinanceTransactionsPage
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpCompactFilterChipRow
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFilterChipItem
import com.example.ui.components.HrpHaptics
import com.example.ui.components.HrpSkeletonCard
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums

@Composable
fun PartnerFinanceScreen(viewModel: MiniBiViewModel) {
    val actor by viewModel.currentActor.collectAsStateWithLifecycle()
    val loginBusy by viewModel.loginBusy.collectAsStateWithLifecycle()

    val availableProjects by viewModel.partnerFinanceAvailableProjects.collectAsStateWithLifecycle()

    val overview by viewModel.partnerFinanceOverview.collectAsStateWithLifecycle()
    val overviewLoading by viewModel.partnerFinanceOverviewLoading.collectAsStateWithLifecycle()
    val overviewError by viewModel.partnerFinanceOverviewError.collectAsStateWithLifecycle()

    val transactionsPage by viewModel.partnerFinanceTransactions.collectAsStateWithLifecycle()
    val transactionsLoading by viewModel.partnerFinanceTransactionsLoading.collectAsStateWithLifecycle()
    val transactionsError by viewModel.partnerFinanceTransactionsError.collectAsStateWithLifecycle()

    val monthlyReport by viewModel.partnerFinanceMonthly.collectAsStateWithLifecycle()
    val monthlyLoading by viewModel.partnerFinanceMonthlyLoading.collectAsStateWithLifecycle()
    val monthlyError by viewModel.partnerFinanceMonthlyError.collectAsStateWithLifecycle()

    val actorScopeKey = actor?.appUserId.orEmpty()
    val haptic = LocalHapticFeedback.current

    var selectedSubTab by rememberSaveable(actorScopeKey) {
        mutableStateOf(PartnerFinanceSubTab.OVERVIEW)
    }

    // Sub-tab 1 (Overview) filters
    var overviewProjectId by rememberSaveable(actorScopeKey) { mutableStateOf<String?>(null) }
    var overviewContractType by rememberSaveable(actorScopeKey) { mutableStateOf("all") }

    // Sub-tab 2 (Transactions) filters
    var txProjectId by rememberSaveable(actorScopeKey) { mutableStateOf<String?>(null) }
    var txContractType by rememberSaveable(actorScopeKey) { mutableStateOf("all") }
    var txCategory by rememberSaveable(actorScopeKey) { mutableStateOf("all") }
    var txMonthInput by rememberSaveable(actorScopeKey) { mutableStateOf("") }
    var txAppliedMonth by rememberSaveable(actorScopeKey) { mutableStateOf<String?>(null) }
    var txPage by rememberSaveable(actorScopeKey) { mutableIntStateOf(1) }

    // Sub-tab 3 (Monthly) filters
    var monthlyMonth by rememberSaveable(actorScopeKey) {
        mutableStateOf(PartnerFinanceContract.currentVietnamYearMonth())
    }
    var monthlyProjectId by rememberSaveable(actorScopeKey) { mutableStateOf<String?>(null) }
    var monthlyContractType by rememberSaveable(actorScopeKey) { mutableStateOf("all") }

    fun loadActiveSubTab() {
        val current = actor ?: return
        if (!current.isVendor || loginBusy) return
        when (selectedSubTab) {
            PartnerFinanceSubTab.OVERVIEW -> {
                viewModel.loadPartnerFinanceOverview(
                    projectId = overviewProjectId,
                    contractType = overviewContractType
                )
            }
            PartnerFinanceSubTab.TRANSACTIONS -> {
                viewModel.loadPartnerFinanceTransactions(
                    projectId = txProjectId,
                    contractType = txContractType,
                    month = txAppliedMonth,
                    category = txCategory,
                    page = txPage
                )
            }
            PartnerFinanceSubTab.MONTHLY -> {
                viewModel.loadPartnerFinanceMonthly(
                    month = monthlyMonth,
                    projectId = monthlyProjectId,
                    contractType = monthlyContractType
                )
            }
        }
    }

    // Strict Lazy Load: only trigger the currently active sub-tab + its active filters.
    val activeRequestKey: Any = when (selectedSubTab) {
        PartnerFinanceSubTab.OVERVIEW -> listOf("overview", overviewProjectId, overviewContractType)
        PartnerFinanceSubTab.TRANSACTIONS -> listOf(
            "transactions",
            txProjectId,
            txContractType,
            txCategory,
            txAppliedMonth,
            txPage
        )
        PartnerFinanceSubTab.MONTHLY -> listOf(
            "monthly",
            monthlyMonth,
            monthlyProjectId,
            monthlyContractType
        )
    }

    LaunchedEffect(actor?.appUserId, loginBusy, selectedSubTab, activeRequestKey) {
        loadActiveSubTab()
    }

    val subTabItems = remember {
        listOf(
            HrpFilterChipItem(
                key = PartnerFinanceSubTab.OVERVIEW.route,
                label = PartnerFinanceSubTab.OVERVIEW.label,
                testTag = "partner_finance_tab_overview"
            ),
            HrpFilterChipItem(
                key = PartnerFinanceSubTab.TRANSACTIONS.route,
                label = PartnerFinanceSubTab.TRANSACTIONS.label,
                testTag = "partner_finance_tab_transactions"
            ),
            HrpFilterChipItem(
                key = PartnerFinanceSubTab.MONTHLY.route,
                label = PartnerFinanceSubTab.MONTHLY.label,
                testTag = "partner_finance_tab_monthly"
            )
        )
    }

    val projectOptions = remember(availableProjects) {
        buildProjectFilterOptions(availableProjects)
    }

    val contractTypeOptions = remember {
        PartnerFinanceContract.CONTRACT_TYPES.map { code ->
            DropdownOptionItem(
                id = code,
                label = PartnerFinanceContract.contractTypeLabel(code)
            )
        }
    }

    val transactionCategoryOptions = remember {
        PartnerFinanceContract.TRANSACTION_CATEGORIES.map { code ->
            DropdownOptionItem(
                id = code,
                label = PartnerFinanceContract.transactionCategoryLabel(code)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("partner_finance_screen")
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sổ công nợ",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )

                HrpCompactFilterChipRow(
                    items = subTabItems,
                    selectedKey = selectedSubTab.route,
                    onSelect = { key ->
                        val nextTab = PartnerFinanceSubTab.entries.firstOrNull { it.route == key }
                            ?: PartnerFinanceSubTab.OVERVIEW
                        selectedSubTab = nextTab
                    },
                    equalWeight = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_finance_subtabs")
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)

        when (selectedSubTab) {
            PartnerFinanceSubTab.OVERVIEW -> {
                PartnerFinanceOverviewTab(
                    overview = overview,
                    loading = overviewLoading,
                    error = overviewError,
                    projectOptions = projectOptions,
                    contractTypeOptions = contractTypeOptions,
                    selectedProjectId = overviewProjectId,
                    selectedContractType = overviewContractType,
                    onSelectProject = { nextProjectId -> overviewProjectId = nextProjectId },
                    onSelectContractType = { nextType -> overviewContractType = nextType },
                    onRetry = { loadActiveSubTab() }
                )
            }
            PartnerFinanceSubTab.TRANSACTIONS -> {
                PartnerFinanceTransactionsTab(
                    pageData = transactionsPage,
                    loading = transactionsLoading,
                    error = transactionsError,
                    projectOptions = projectOptions,
                    contractTypeOptions = contractTypeOptions,
                    categoryOptions = transactionCategoryOptions,
                    selectedProjectId = txProjectId,
                    selectedContractType = txContractType,
                    selectedCategory = txCategory,
                    monthInput = txMonthInput,
                    onSelectProject = { nextProjectId ->
                        txProjectId = nextProjectId
                        txPage = 1
                    },
                    onSelectContractType = { nextType ->
                        txContractType = nextType
                        txPage = 1
                    },
                    onSelectCategory = { nextCategory ->
                        txCategory = nextCategory
                        txPage = 1
                    },
                    onMonthInputChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '-' }.take(7)
                        txMonthInput = cleaned
                        val trimmed = cleaned.trim()
                        when {
                            trimmed.isEmpty() -> {
                                if (txAppliedMonth != null) {
                                    txAppliedMonth = null
                                    txPage = 1
                                }
                            }
                            PartnerFinanceContract.isValidYearMonth(trimmed) -> {
                                if (txAppliedMonth != trimmed) {
                                    txAppliedMonth = trimmed
                                    txPage = 1
                                }
                            }
                        }
                    },
                    onStepMonth = { delta ->
                        HrpHaptics.tick(haptic)
                        val currentMonth = txAppliedMonth
                        val nextMonth = if (currentMonth == null) {
                            PartnerFinanceContract.currentVietnamYearMonth()
                        } else {
                            PartnerFinanceContract.shiftYearMonth(currentMonth, delta)
                        }
                        txMonthInput = nextMonth
                        txAppliedMonth = nextMonth
                        txPage = 1
                    },
                    onClearMonth = {
                        HrpHaptics.tick(haptic)
                        txMonthInput = ""
                        if (txAppliedMonth != null) {
                            txAppliedMonth = null
                            txPage = 1
                        }
                    },
                    onChangePage = { nextPage ->
                        HrpHaptics.tick(haptic)
                        txPage = nextPage.coerceAtLeast(1)
                    },
                    onRetry = { loadActiveSubTab() }
                )
            }
            PartnerFinanceSubTab.MONTHLY -> {
                PartnerFinanceMonthlyTab(
                    report = monthlyReport,
                    loading = monthlyLoading,
                    error = monthlyError,
                    selectedMonth = monthlyMonth,
                    projectOptions = projectOptions,
                    contractTypeOptions = contractTypeOptions,
                    selectedProjectId = monthlyProjectId,
                    selectedContractType = monthlyContractType,
                    onPreviousMonth = {
                        HrpHaptics.tick(haptic)
                        monthlyMonth = PartnerFinanceContract.shiftYearMonth(monthlyMonth, -1)
                    },
                    onNextMonth = {
                        HrpHaptics.tick(haptic)
                        monthlyMonth = PartnerFinanceContract.shiftYearMonth(monthlyMonth, 1)
                    },
                    onSelectProject = { nextProjectId -> monthlyProjectId = nextProjectId },
                    onSelectContractType = { nextType -> monthlyContractType = nextType },
                    onRetry = { loadActiveSubTab() }
                )
            }
        }
    }
}

private fun buildProjectFilterOptions(
    projects: List<PartnerFinanceAvailableProject>
): List<DropdownOptionItem> = buildList {
    add(DropdownOptionItem(id = "", label = "Tất cả dự án"))
    projects.forEach { proj ->
        val label = if (proj.active) {
            proj.displayName
        } else {
            "${proj.displayName} (Ngừng hoạt động)"
        }
        add(DropdownOptionItem(id = proj.projectId, label = label))
    }
}

@Composable
private fun PartnerFinanceOverviewTab(
    overview: PartnerFinanceOverview?,
    loading: Boolean,
    error: PartnerFinanceError?,
    projectOptions: List<DropdownOptionItem>,
    contractTypeOptions: List<DropdownOptionItem>,
    selectedProjectId: String?,
    selectedContractType: String,
    onSelectProject: (String?) -> Unit,
    onSelectContractType: (String) -> Unit,
    onRetry: () -> Unit
) {
    val selectedProjectLabel = projectOptions.firstOrNull {
        it.id == selectedProjectId.orEmpty()
    }?.label ?: "Tất cả dự án"
    val selectedContractLabel = contractTypeOptions.firstOrNull {
        it.id == selectedContractType
    }?.label ?: PartnerFinanceContract.contractTypeLabel(selectedContractType)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyedSelectDropdownField(
                    label = "Dự án",
                    selectedLabel = selectedProjectLabel,
                    placeholder = "Tất cả dự án",
                    options = projectOptions,
                    onSelect = { opt -> onSelectProject(opt.id.ifBlank { null }) },
                    testTag = "partner_finance_overview_project_filter"
                )
                KeyedSelectDropdownField(
                    label = "Loại hợp đồng",
                    selectedLabel = selectedContractLabel,
                    placeholder = PartnerFinanceContract.contractTypeLabel("all"),
                    options = contractTypeOptions,
                    onSelect = { opt -> onSelectContractType(opt.id.ifBlank { "all" }) },
                    testTag = "partner_finance_overview_contract_filter"
                )
                if (loading && overview != null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = SemanticColors.SurfaceBorder
                    )
                }
            }
        }

        if (loading && overview == null && error == null) {
            item { HrpSkeletonCard(lineCount = 3) }
            item { HrpSkeletonCard(lineCount = 3) }
        }

        if (error != null) {
            item {
                PartnerFinanceErrorCard(
                    error = error,
                    loading = loading,
                    onRetry = onRetry
                )
            }
        }

        overview?.let { data ->
            val summary = data.summary
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_finance_overview_summary"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 3 strictly separate KPI cards (never net or offset across buckets)
                    FinanceKpiCard(
                        title = "HRP còn phải trả",
                        amountText = PartnerFinanceContract.formatVndMinor(summary.payableMinor),
                        subtitle = null,
                        containerColor = SemanticColors.SuccessBg,
                        borderColor = SemanticColors.SuccessBorder,
                        accentColor = SemanticColors.SuccessText,
                        testTag = "partner_finance_kpi_payable"
                    )
                    FinanceKpiCard(
                        title = "Dư ứng theo sổ",
                        amountText = PartnerFinanceContract.formatVndMinor(summary.subLedgerAdvanceMinor),
                        subtitle = null,
                        containerColor = SemanticColors.WarningBg,
                        borderColor = SemanticColors.WarningBorder,
                        accentColor = SemanticColors.WarningText,
                        testTag = "partner_finance_kpi_sub_advance"
                    )
                    FinanceKpiCard(
                        title = "Dư ứng chung chưa phân bổ",
                        amountText = PartnerFinanceContract.formatVndMinor(summary.sharedAdvanceBalanceMinor),
                        subtitle = "${summary.sharedAdvanceMovementCount} giao dịch",
                        containerColor = SemanticColors.InfoBg,
                        borderColor = SemanticColors.InfoBorder,
                        accentColor = SemanticColors.InfoText,
                        testTag = "partner_finance_kpi_shared_advance"
                    )
                    Text(
                        text = "Cập nhật đến ${PartnerFinanceContract.formatDateVi(data.authorizationDate)} · ${summary.subLedgerCount} sổ",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextMuted,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                }
            }

            if (!summary.hasAnyLedger || data.subLedgers.isEmpty()) {
                if (error == null) {
                    item {
                        FinanceEmptyStateCard(
                            title = "Chưa có dữ liệu sổ công nợ",
                            description = if (!summary.hasAnyLedger) {
                                "Tài khoản Vendor hiện chưa phát sinh sổ công nợ nào."
                            } else {
                                "Không có sổ công nợ nào phù hợp với bộ lọc hiện tại."
                            },
                            testTag = "partner_finance_overview_empty"
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Danh sách sổ công nợ (${data.subLedgers.size})",
                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                }
                items(data.subLedgers, key = { it.bookKey }) { ledger ->
                    PartnerFinanceSubLedgerCard(ledger = ledger)
                }
            }
        }
    }
}

@Composable
private fun FinanceKpiCard(
    title: String,
    amountText: String,
    subtitle: String?,
    containerColor: Color,
    borderColor: Color,
    accentColor: Color,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = accentColor,
                    modifier = Modifier.weight(1f)
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = accentColor.copy(alpha = 0.85f)
                    )
                }
            }
            Text(
                text = amountText,
                style = MaterialTheme.typography.titleLarge.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerFinanceSubLedgerCard(ledger: PartnerFinanceSubLedger) {
    val scopeTitle = PartnerFinanceContract.ledgerScopeLabel(
        ledgerScope = ledger.ledgerScope,
        projectDisplayName = ledger.projectDisplayName,
        projectId = ledger.projectId
    )
    val (dirBg, dirFg, dirBorder) = balanceDirectionBadgeColors(ledger.balanceDirection)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = scopeTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            HrpStatusBadge(
                text = PartnerFinanceContract.balanceDirectionLabel(ledger.balanceDirection),
                containerColor = dirBg,
                contentColor = dirFg,
                borderColor = dirBorder
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (ledger.contractType.isNotBlank() && ledger.contractType != "all") {
                HrpStatusBadge(
                    text = PartnerFinanceContract.contractTypeLabel(ledger.contractType),
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }
            if (ledger.ledgerScope == "PROJECT_ACCOUNTANT" && !ledger.projectActive) {
                HrpStatusBadge(
                    text = "(Ngừng hoạt động)",
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextMuted,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Số dư hiện tại",
                style = MaterialTheme.typography.labelMedium,
                color = SemanticColors.TextSecondary
            )
            Text(
                text = PartnerFinanceContract.formatVndMinor(ledger.currentBalanceMinor),
                style = MaterialTheme.typography.titleMedium.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${ledger.entryCount} bút toán",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
            Text(
                text = "Gần nhất: ${PartnerFinanceContract.formatDateVi(ledger.latestEffectiveDate)}",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }
    }
}

@Composable
private fun PartnerFinanceTransactionsTab(
    pageData: PartnerFinanceTransactionsPage?,
    loading: Boolean,
    error: PartnerFinanceError?,
    projectOptions: List<DropdownOptionItem>,
    contractTypeOptions: List<DropdownOptionItem>,
    categoryOptions: List<DropdownOptionItem>,
    selectedProjectId: String?,
    selectedContractType: String,
    selectedCategory: String,
    monthInput: String,
    onSelectProject: (String?) -> Unit,
    onSelectContractType: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onMonthInputChange: (String) -> Unit,
    onStepMonth: (Int) -> Unit,
    onClearMonth: () -> Unit,
    onChangePage: (Int) -> Unit,
    onRetry: () -> Unit
) {
    val selectedProjectLabel = projectOptions.firstOrNull {
        it.id == selectedProjectId.orEmpty()
    }?.label ?: "Tất cả dự án"
    val selectedContractLabel = contractTypeOptions.firstOrNull {
        it.id == selectedContractType
    }?.label ?: PartnerFinanceContract.contractTypeLabel(selectedContractType)
    val selectedCategoryLabel = categoryOptions.firstOrNull {
        it.id == selectedCategory
    }?.label ?: PartnerFinanceContract.transactionCategoryLabel(selectedCategory)
    val isMonthInvalid = monthInput.trim().isNotEmpty() &&
        !PartnerFinanceContract.isValidYearMonth(monthInput.trim())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KeyedSelectDropdownField(
                    label = "Dự án",
                    selectedLabel = selectedProjectLabel,
                    placeholder = "Tất cả dự án",
                    options = projectOptions,
                    onSelect = { opt -> onSelectProject(opt.id.ifBlank { null }) },
                    testTag = "partner_finance_tx_project_filter"
                )
                KeyedSelectDropdownField(
                    label = "Loại hợp đồng",
                    selectedLabel = selectedContractLabel,
                    placeholder = PartnerFinanceContract.contractTypeLabel("all"),
                    options = contractTypeOptions,
                    onSelect = { opt -> onSelectContractType(opt.id.ifBlank { "all" }) },
                    testTag = "partner_finance_tx_contract_filter"
                )
                KeyedSelectDropdownField(
                    label = "Loại giao dịch",
                    selectedLabel = selectedCategoryLabel,
                    placeholder = PartnerFinanceContract.transactionCategoryLabel("all"),
                    options = categoryOptions,
                    onSelect = { opt -> onSelectCategory(opt.id.ifBlank { "all" }) },
                    testTag = "partner_finance_tx_category_filter"
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Tháng (để trống = toàn kỳ)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onStepMonth(-1) },
                            modifier = Modifier.testTag("partner_finance_tx_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronLeft,
                                contentDescription = "Tháng trước",
                                tint = SemanticColors.TextPrimary
                            )
                        }
                        OutlinedTextField(
                            value = monthInput,
                            onValueChange = onMonthInputChange,
                            placeholder = { Text("YYYY-MM") },
                            singleLine = true,
                            isError = isMonthInvalid,
                            trailingIcon = if (monthInput.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = onClearMonth,
                                        modifier = Modifier.testTag("partner_finance_tx_clear_month")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Xóa tháng",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("partner_finance_tx_month_input")
                        )
                        IconButton(
                            onClick = { onStepMonth(1) },
                            modifier = Modifier.testTag("partner_finance_tx_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = "Tháng sau",
                                tint = SemanticColors.TextPrimary
                            )
                        }
                    }
                    if (isMonthInvalid) {
                        Text(
                            text = "Nhập đúng định dạng YYYY-MM (VD: 2026-11)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.ErrorText
                        )
                    }
                }

                if (loading && pageData != null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = SemanticColors.SurfaceBorder
                    )
                }
            }
        }

        if (loading && pageData == null && error == null) {
            item { HrpSkeletonCard(lineCount = 4) }
            item { HrpSkeletonCard(lineCount = 4) }
        }

        if (error != null) {
            item {
                PartnerFinanceErrorCard(
                    error = error,
                    loading = loading,
                    onRetry = onRetry
                )
            }
        }

        pageData?.let { data ->
            if (data.items.isEmpty()) {
                if (error == null) {
                    item {
                        FinanceEmptyStateCard(
                            title = "Chưa có giao dịch phù hợp",
                            description = "Không có giao dịch nào khớp với bộ lọc hiện tại.",
                            testTag = "partner_finance_tx_empty"
                        )
                    }
                }
            } else {
                items(data.items, key = { it.transactionId }) { item ->
                    PartnerFinanceTransactionCard(item = item)
                }

                val pagination = data.pagination
                val totalPages = pagination.totalPages.coerceAtLeast(1)
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Trang ${pagination.page} / $totalPages · ${pagination.totalCount} giao dịch",
                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onChangePage((pagination.page - 1).coerceAtLeast(1)) },
                                enabled = !loading && pagination.page > 1,
                                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("partner_finance_tx_prev_page")
                            ) {
                                Text("Trước")
                            }
                            OutlinedButton(
                                onClick = { onChangePage(pagination.page + 1) },
                                enabled = !loading && pagination.page < totalPages,
                                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("partner_finance_tx_next_page")
                            ) {
                                Text("Sau")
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
private fun PartnerFinanceTransactionCard(item: PartnerFinanceTransactionItem) {
    val scopeTitle = PartnerFinanceContract.ledgerScopeLabel(
        ledgerScope = item.ledgerScope,
        projectDisplayName = item.projectDisplayName,
        projectId = item.projectId
    )
    val typeLabel = PartnerFinanceContract.transactionTypeLabel(
        sourceKind = item.sourceKind,
        transactionType = item.transactionType
    )
    val isReversalHighlighted = item.isReversed ||
        item.transactionCategory == "REVERSAL" ||
        !item.reversedDocumentNo.isNullOrBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp)
            .testTag("partner_finance_tx_card_${item.transactionId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.documentNo.ifBlank { item.transactionId },
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = PartnerFinanceContract.formatDateVi(item.effectiveDate),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            HrpStatusBadge(
                text = typeLabel,
                containerColor = if (item.transactionCategory == "REVERSAL") {
                    SemanticColors.WarningBg
                } else {
                    SemanticColors.InfoBg
                },
                contentColor = if (item.transactionCategory == "REVERSAL") {
                    SemanticColors.WarningText
                } else {
                    SemanticColors.InfoText
                },
                borderColor = if (item.transactionCategory == "REVERSAL") {
                    SemanticColors.WarningBorder
                } else {
                    SemanticColors.InfoBorder
                }
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = scopeTitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = SemanticColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (!item.contractType.isNullOrBlank() && item.contractType != "all") {
                HrpStatusBadge(
                    text = PartnerFinanceContract.contractTypeLabel(item.contractType),
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }
        }

        if (isReversalHighlighted) {
            Surface(
                shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                color = SemanticColors.WarningBg,
                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.transactionCategory == "REVERSAL") {
                            HrpStatusBadge(
                                text = "Phiếu đảo",
                                containerColor = SemanticColors.WarningBorder.copy(alpha = 0.55f),
                                contentColor = SemanticColors.WarningText,
                                icon = Icons.Default.Warning
                            )
                        }
                        if (item.isReversed || item.transactionCategory != "REVERSAL") {
                            HrpStatusBadge(
                                text = "Đã đảo",
                                containerColor = SemanticColors.WarningBorder.copy(alpha = 0.55f),
                                contentColor = SemanticColors.WarningText,
                                icon = Icons.Default.Warning
                            )
                        }
                    }
                    if (!item.reversedDocumentNo.isNullOrBlank()) {
                        Text(
                            text = "Liên quan phiếu: ${item.reversedDocumentNo}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.WarningText
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FinanceKeyValueRow(
                label = "Số tiền",
                value = PartnerFinanceContract.formatVndMinor(item.amountMinor),
                valueColor = SemanticColors.TextPrimary
            )
            FinanceKeyValueRow(
                label = "Biến động",
                value = PartnerFinanceContract.formatSignedVndDelta(item.balanceDeltaMinor),
                valueColor = signedDeltaColor(item.balanceDeltaMinor)
            )
            FinanceKeyValueRow(
                label = "Số dư sau GD",
                value = PartnerFinanceContract.formatVndMinor(item.balanceAfterMinor),
                valueColor = SemanticColors.TextPrimary,
                boldValue = true
            )
        }
    }
}

@Composable
private fun PartnerFinanceMonthlyTab(
    report: PartnerFinanceMonthlyReport?,
    loading: Boolean,
    error: PartnerFinanceError?,
    selectedMonth: String,
    projectOptions: List<DropdownOptionItem>,
    contractTypeOptions: List<DropdownOptionItem>,
    selectedProjectId: String?,
    selectedContractType: String,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectProject: (String?) -> Unit,
    onSelectContractType: (String) -> Unit,
    onRetry: () -> Unit
) {
    val selectedProjectLabel = projectOptions.firstOrNull {
        it.id == selectedProjectId.orEmpty()
    }?.label ?: "Tất cả dự án"
    val selectedContractLabel = contractTypeOptions.firstOrNull {
        it.id == selectedContractType
    }?.label ?: PartnerFinanceContract.contractTypeLabel(selectedContractType)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onPreviousMonth,
                        modifier = Modifier.testTag("partner_finance_monthly_prev_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Tháng trước",
                            tint = SemanticColors.TextPrimary
                        )
                    }
                    Text(
                        text = "Tháng ${PartnerFinanceContract.formatMonthVi(selectedMonth)}",
                        style = MaterialTheme.typography.titleSmall.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        modifier = Modifier.testTag("partner_finance_monthly_month_label")
                    )
                    IconButton(
                        onClick = onNextMonth,
                        modifier = Modifier.testTag("partner_finance_monthly_next_month")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Tháng sau",
                            tint = SemanticColors.TextPrimary
                        )
                    }
                }

                KeyedSelectDropdownField(
                    label = "Dự án",
                    selectedLabel = selectedProjectLabel,
                    placeholder = "Tất cả dự án",
                    options = projectOptions,
                    onSelect = { opt -> onSelectProject(opt.id.ifBlank { null }) },
                    testTag = "partner_finance_monthly_project_filter"
                )
                KeyedSelectDropdownField(
                    label = "Loại hợp đồng",
                    selectedLabel = selectedContractLabel,
                    placeholder = PartnerFinanceContract.contractTypeLabel("all"),
                    options = contractTypeOptions,
                    onSelect = { opt -> onSelectContractType(opt.id.ifBlank { "all" }) },
                    testTag = "partner_finance_monthly_contract_filter"
                )

                if (loading && report != null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = SemanticColors.SurfaceBorder
                    )
                }
            }
        }

        if (loading && report == null && error == null) {
            item { HrpSkeletonCard(lineCount = 4) }
            item { HrpSkeletonCard(lineCount = 4) }
        }

        if (error != null) {
            item {
                PartnerFinanceErrorCard(
                    error = error,
                    loading = loading,
                    onRetry = onRetry
                )
            }
        }

        report?.let { data ->
            val totals = data.totals
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .padding(14.dp)
                        .testTag("partner_finance_monthly_totals"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tổng hợp tháng ${PartnerFinanceContract.formatMonthVi(data.filters.month)}",
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = "${totals.subLedgerCount} sổ",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = SemanticColors.TextMuted
                        )
                    }

                    FinanceKeyValueRow(
                        label = "Đầu kỳ phải trả",
                        value = PartnerFinanceContract.formatVndMinor(totals.openingPayableMinor)
                    )
                    FinanceKeyValueRow(
                        label = "Đầu kỳ dư ứng",
                        value = PartnerFinanceContract.formatVndMinor(totals.openingAdvanceMinor)
                    )

                    HorizontalDivider(color = SemanticColors.SurfaceBorder)

                    FinanceKeyValueRow(
                        label = "Phát sinh công nợ",
                        value = PartnerFinanceContract.formatVndMinor(totals.obligationsInMonthMinor),
                        boldValue = true
                    )
                    FinanceKeyValueRow(
                        label = "Thanh toán & tạm ứng",
                        value = PartnerFinanceContract.formatVndMinor(totals.paidAndAdvancedInMonthMinor),
                        boldValue = true
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        FinanceKeyValueRow(
                            label = "Thanh toán trong tháng",
                            value = PartnerFinanceContract.formatVndMinor(totals.paidInMonthMinor),
                            labelColor = SemanticColors.TextMuted,
                            valueColor = SemanticColors.TextSecondary
                        )
                        FinanceKeyValueRow(
                            label = "Tạm ứng trong tháng",
                            value = PartnerFinanceContract.formatVndMinor(totals.advancedInMonthMinor),
                            labelColor = SemanticColors.TextMuted,
                            valueColor = SemanticColors.TextSecondary
                        )
                        FinanceKeyValueRow(
                            label = "Cấn trừ ứng trong tháng",
                            value = PartnerFinanceContract.formatVndMinor(totals.advanceOffsetInMonthMinor),
                            labelColor = SemanticColors.TextMuted,
                            valueColor = SemanticColors.TextSecondary
                        )
                    }

                    HorizontalDivider(color = SemanticColors.SurfaceBorder)

                    FinanceKeyValueRow(
                        label = "Cuối kỳ phải trả",
                        value = PartnerFinanceContract.formatVndMinor(totals.closingPayableMinor),
                        valueColor = SemanticColors.SuccessText,
                        boldValue = true
                    )
                    FinanceKeyValueRow(
                        label = "Cuối kỳ dư ứng",
                        value = PartnerFinanceContract.formatVndMinor(totals.closingAdvanceMinor),
                        valueColor = SemanticColors.WarningText,
                        boldValue = true
                    )
                    Text(
                        text = "Cập nhật đến ${PartnerFinanceContract.formatDateVi(data.authorizationDate)}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextMuted
                    )
                }
            }

            if (data.rows.isEmpty() && data.legacyRows.isEmpty()) {
                if (error == null) {
                    item {
                        FinanceEmptyStateCard(
                            title = "Chưa có dữ liệu báo cáo tháng",
                            description = "Không có phát sinh hoặc số dư công nợ trong tháng ${PartnerFinanceContract.formatMonthVi(data.filters.month)}.",
                            testTag = "partner_finance_monthly_empty"
                        )
                    }
                }
            } else {
                if (data.rows.isNotEmpty()) {
                    item {
                        Text(
                            text = "Chi tiết theo dự án (${data.rows.size})",
                            style = MaterialTheme.typography.titleSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                    }
                    items(data.rows, key = { it.bookKey }) { row ->
                        PartnerFinanceMonthlyRowCard(row = row)
                    }
                }

                if (data.legacyRows.isNotEmpty()) {
                    item {
                        PartnerFinanceMonthlyLegacySection(legacyRows = data.legacyRows)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerFinanceMonthlyRowCard(row: PartnerFinanceMonthlyRow) {
    val (dirBg, dirFg, dirBorder) = balanceDirectionBadgeColors(row.closingDirection)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = row.projectDisplayName.ifBlank { row.projectId },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            HrpStatusBadge(
                text = PartnerFinanceContract.balanceDirectionLabel(row.closingDirection),
                containerColor = dirBg,
                contentColor = dirFg,
                borderColor = dirBorder
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (row.contractType.isNotBlank() && row.contractType != "all") {
                HrpStatusBadge(
                    text = PartnerFinanceContract.contractTypeLabel(row.contractType),
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }
            if (!row.projectActive) {
                HrpStatusBadge(
                    text = "(Ngừng hoạt động)",
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextMuted,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hrpMutedTile()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FinanceKeyValueRow(
                label = "Đầu kỳ",
                value = PartnerFinanceContract.formatVndMinor(row.balanceBeforeMonthMinor)
            )
            FinanceKeyValueRow(
                label = "Phát sinh",
                value = PartnerFinanceContract.formatVndMinor(row.obligationsInMonthMinor)
            )
            FinanceKeyValueRow(
                label = "Thanh toán & ứng",
                value = PartnerFinanceContract.formatVndMinor(row.paidAndAdvancedInMonthMinor)
            )
            FinanceKeyValueRow(
                label = "Biến động ròng",
                value = PartnerFinanceContract.formatSignedVndDelta(row.netChangeInMonthMinor),
                valueColor = signedDeltaColor(row.netChangeInMonthMinor)
            )
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            FinanceKeyValueRow(
                label = "Cuối kỳ",
                value = PartnerFinanceContract.formatVndMinor(row.closingBalanceMinor),
                valueColor = SemanticColors.TextPrimary,
                boldValue = true
            )
        }

        Text(
            text = "${row.inMonthEntryCount} bút toán trong tháng",
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            color = SemanticColors.TextMuted
        )
    }
}

@Composable
private fun PartnerFinanceMonthlyLegacySection(
    legacyRows: List<PartnerFinanceMonthlyLegacyRow>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("partner_finance_monthly_legacy_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Sổ tổng chưa phân bổ (Dữ liệu cũ)",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )

        legacyRows.forEachIndexed { index, legacyRow ->
            val (dirBg, dirFg, dirBorder) = balanceDirectionBadgeColors(legacyRow.closingDirection)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface(
                        borderColor = SemanticColors.WarningBorder
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (legacyRows.size > 1) {
                            "Sổ tổng chưa phân bổ #${index + 1}"
                        } else {
                            "Sổ tổng chưa phân bổ"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    HrpStatusBadge(
                        text = PartnerFinanceContract.balanceDirectionLabel(legacyRow.closingDirection),
                        containerColor = dirBg,
                        contentColor = dirFg,
                        borderColor = dirBorder
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpMutedTile()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FinanceKeyValueRow(
                        label = "Số dư trước tháng",
                        value = PartnerFinanceContract.formatVndMinor(legacyRow.balanceBeforeMonthMinor)
                    )
                    FinanceKeyValueRow(
                        label = "Phát sinh trong tháng",
                        value = PartnerFinanceContract.formatVndMinor(legacyRow.obligationsInMonthMinor)
                    )
                    FinanceKeyValueRow(
                        label = "Thanh toán & ứng trong tháng",
                        value = PartnerFinanceContract.formatVndMinor(legacyRow.paidAndAdvancedInMonthMinor)
                    )
                    HorizontalDivider(color = SemanticColors.SurfaceBorder)
                    FinanceKeyValueRow(
                        label = "Số dư cuối tháng",
                        value = PartnerFinanceContract.formatVndMinor(legacyRow.closingBalanceMinor),
                        boldValue = true
                    )
                }

                Text(
                    text = "${legacyRow.inMonthEntryCount} bút toán trong tháng",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )
            }
        }
    }
}

@Composable
fun PartnerFinanceErrorCard(
    error: PartnerFinanceError,
    loading: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isForbidden = error.kind == PartnerFinanceErrorKind.FORBIDDEN
    val isNotFound = error.kind == PartnerFinanceErrorKind.NOT_FOUND
    val showRetry = error.kind == PartnerFinanceErrorKind.UNAVAILABLE ||
        error.kind == PartnerFinanceErrorKind.INVALID

    val (bgColor, borderColor, fgColor, icon, title) = when (error.kind) {
        PartnerFinanceErrorKind.FORBIDDEN -> FinanceErrorVisuals(
            bgColor = SemanticColors.WarningBg,
            borderColor = SemanticColors.WarningBorder,
            fgColor = SemanticColors.WarningText,
            icon = Icons.Default.Lock,
            title = "Không có quyền truy cập"
        )
        PartnerFinanceErrorKind.NOT_FOUND -> FinanceErrorVisuals(
            bgColor = SemanticColors.InfoBg,
            borderColor = SemanticColors.InfoBorder,
            fgColor = SemanticColors.InfoText,
            icon = Icons.Default.Info,
            title = "Tính năng chưa sẵn sàng"
        )
        PartnerFinanceErrorKind.UNAVAILABLE,
        PartnerFinanceErrorKind.INVALID,
        PartnerFinanceErrorKind.UNAUTHENTICATED -> FinanceErrorVisuals(
            bgColor = SemanticColors.ErrorBg,
            borderColor = SemanticColors.ErrorBorder,
            fgColor = SemanticColors.ErrorText,
            icon = Icons.Default.ErrorOutline,
            title = "Không thể tải dữ liệu"
        )
    }

    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusCard),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag("partner_finance_error_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = fgColor
                )
            }
            Text(
                text = error.message.ifBlank {
                    when {
                        isForbidden -> "Tài khoản hiện không có quyền xem Sổ công nợ."
                        isNotFound -> "Máy chủ/môi trường hiện tại chưa hỗ trợ tính năng Sổ công nợ."
                        else -> "Không thể tải dữ liệu Sổ công nợ. Vui lòng thử lại."
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = fgColor
            )
            if (showRetry) {
                Button(
                    onClick = onRetry,
                    enabled = !loading,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_finance_retry_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Thử lại", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private data class FinanceErrorVisuals(
    val bgColor: Color,
    val borderColor: Color,
    val fgColor: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String
)

@Composable
private fun FinanceEmptyStateCard(
    title: String,
    description: String,
    testTag: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(22.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.AccountBalanceWallet,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun FinanceKeyValueRow(
    label: String,
    value: String,
    labelColor: Color = SemanticColors.TextSecondary,
    valueColor: Color = SemanticColors.TextPrimary,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = labelColor,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            fontWeight = if (boldValue) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor,
            textAlign = TextAlign.End
        )
    }
}

private fun balanceDirectionBadgeColors(direction: String): Triple<Color, Color, Color> = when (direction.trim().uppercase()) {
    "PAYABLE" -> Triple(SemanticColors.SuccessBg, SemanticColors.SuccessText, SemanticColors.SuccessBorder)
    "ADVANCE" -> Triple(SemanticColors.WarningBg, SemanticColors.WarningText, SemanticColors.WarningBorder)
    else -> Triple(SemanticColors.SurfaceSubtle, SemanticColors.TextSecondary, SemanticColors.SurfaceBorder)
}

private fun signedDeltaColor(rawMinor: String): Color {
    val trimmed = rawMinor.trim()
    if (!PartnerFinanceContract.isNonZeroMinor(trimmed)) {
        return SemanticColors.TextSecondary
    }
    return if (trimmed.startsWith("-")) {
        SemanticColors.ErrorText
    } else {
        SemanticColors.SuccessText
    }
}
