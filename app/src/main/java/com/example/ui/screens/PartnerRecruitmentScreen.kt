package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectEntryContract
import com.example.data.PartnerFinanceContract
import com.example.data.WorkReportsContract
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpCompactFilterChipRow
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpFilterChipItem
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums

@Composable
fun PartnerRecruitmentScreen(viewModel: MiniBiViewModel) {
    val actor by viewModel.currentActor.collectAsStateWithLifecycle()
    val loginBusy by viewModel.loginBusy.collectAsStateWithLifecycle()
    val summary by viewModel.partnerRecruitmentSummary.collectAsStateWithLifecycle()
    val loading by viewModel.partnerRecruitmentLoading.collectAsStateWithLifecycle()
    val error by viewModel.partnerRecruitmentError.collectAsStateWithLifecycle()

    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var groupBy by remember { mutableStateOf("month") }

    fun loadSummary(
        nextGroupBy: String = groupBy,
        nextProjectId: String? = selectedProjectId
    ) {
        val fromIso = fromDate.trim().takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrDefault(raw)
        }
        val toIso = toDate.trim().takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrDefault(raw)
        }
        viewModel.loadPartnerRecruitmentSummary(
            fromDate = fromIso,
            toDate = toIso,
            projectId = nextProjectId,
            groupBy = nextGroupBy
        )
    }

    LaunchedEffect(actor?.appUserId, loginBusy) {
        if (actor != null && !loginBusy && !loading && (
                summary == null ||
                summary?.groupBy != groupBy ||
                summary?.projectId != selectedProjectId
            )
        ) {
            loadSummary()
        }
    }

    val periodChipItems = remember {
        listOf(
            HrpFilterChipItem(
                key = "month",
                label = "Theo tháng",
                testTag = "partner_recruitment_group_month"
            ),
            HrpFilterChipItem(
                key = "week",
                label = "Theo tuần",
                testTag = "partner_recruitment_group_week"
            ),
            HrpFilterChipItem(
                key = "day",
                label = "Theo ngày",
                testTag = "partner_recruitment_group_day"
            )
        )
    }

    val projectOptions = remember(summary) {
        buildList {
            add(DropdownOptionItem("", "Tất cả dự án"))
            summary?.availableProjects?.forEach { proj ->
                add(DropdownOptionItem(proj.projectId, "${proj.projectName} (${proj.workerCount})"))
            }
        }
    }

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
                HrpCompactFilterChipRow(
                    items = periodChipItems,
                    selectedKey = groupBy,
                    onSelect = { key ->
                        groupBy = key
                        loadSummary(nextGroupBy = key)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_recruitment_period_chips"),
                    equalWeight = true
                )

                if (projectOptions.size > 1) {
                    KeyedSelectDropdownField(
                        label = "Lọc theo dự án",
                        selectedLabel = projectOptions.firstOrNull {
                            it.id == selectedProjectId.orEmpty()
                        }?.label ?: "Tất cả dự án",
                        placeholder = "Tất cả dự án",
                        options = projectOptions,
                        onSelect = { opt ->
                            val nextId = opt.id.ifBlank { null }
                            selectedProjectId = nextId
                            loadSummary(nextProjectId = nextId)
                        },
                        testTag = "partner_recruitment_project_dropdown"
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = fromDate,
                        onValueChange = { fromDate = it.take(10) },
                        label = { Text("Từ ngày") },
                        placeholder = { Text("DD/MM/YYYY") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { toDate = it.take(10) },
                        label = { Text("Đến ngày") },
                        placeholder = { Text("DD/MM/YYYY") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = { loadSummary() },
                    enabled = !loading,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Áp dụng bộ lọc")
                }

                if (loading && summary != null) {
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

        if (loading && summary == null) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        error?.let { errMsg ->
            item {
                Surface(
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = errMsg,
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.ErrorText,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { loadSummary() },
                            enabled = !loading,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Thử lại", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        summary?.let { data ->
            val rangeLabel = when {
                data.dateFrom.isNotBlank() && data.dateTo.isNotBlank() ->
                    "${PartnerFinanceContract.formatDateVi(data.dateFrom)} → ${PartnerFinanceContract.formatDateVi(data.dateTo)}"
                data.dateFrom.isNotBlank() -> "Từ ${PartnerFinanceContract.formatDateVi(data.dateFrom)}"
                data.dateTo.isNotBlank() -> "Đến ${PartnerFinanceContract.formatDateVi(data.dateTo)}"
                else -> "Tất cả thời gian"
            }
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tổng quan ($rangeLabel)",
                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecruitmentKpiBox("Tổng NLĐ", data.totalWorkers, SemanticColors.InfoBg, SemanticColors.InfoText, Modifier.weight(1f))
                        RecruitmentKpiBox("Đang làm", data.onCount, SemanticColors.SuccessBg, SemanticColors.SuccessText, Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RecruitmentKpiBox("Đã nghỉ", data.offCount, SemanticColors.ErrorBg, SemanticColors.ErrorText, Modifier.weight(1f))
                        RecruitmentKpiBox("Chưa xác nhận", data.unconfirmedCount, SemanticColors.WarningBg, SemanticColors.WarningText, Modifier.weight(1f))
                    }
                }
            }

            if (data.byProject.isNotEmpty()) {
                item {
                    Text(
                        text = "Theo dự án",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                }
                items(data.byProject, key = { it.projectId }) { row ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = row.projectName.ifBlank { row.projectId },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${row.totalWorkers} NLĐ",
                                style = MaterialTheme.typography.labelLarge.tabularNums(),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "Đang làm: ${row.onCount} · Đã nghỉ: ${row.offCount} · Chưa XN: ${row.unconfirmedCount}",
                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }

            if (data.byPeriod.isNotEmpty()) {
                val maxPeriod = data.byPeriod.maxOf { it.totalWorkers }.coerceAtLeast(1)
                item {
                    Text(
                        text = "Theo kỳ",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                }
                items(data.byPeriod, key = { it.periodKey }) { period ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpMutedTile()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = WorkReportsContract.formatPeriodKeyVi(period.periodKey),
                                style = MaterialTheme.typography.labelLarge.tabularNums(),
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = "${period.totalWorkers} NLĐ",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { period.totalWorkers.toFloat() / maxPeriod.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = SemanticColors.SurfaceBorder
                        )
                        Text(
                            text = "Đang làm: ${period.onCount} · Đã nghỉ: ${period.offCount} · Chưa XN: ${period.unconfirmedCount}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecruitmentKpiBox(
    label: String,
    count: Int,
    bgColor: Color,
    fgColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
        color = bgColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleLarge.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = fgColor
            )
        }
    }
}
