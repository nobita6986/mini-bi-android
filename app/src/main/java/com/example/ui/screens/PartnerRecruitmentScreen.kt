package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.hrpCardSurface
import com.example.ui.components.hrpMutedTile
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums

@Composable
fun PartnerRecruitmentScreen(viewModel: MiniBiViewModel) {
    val summary by viewModel.partnerRecruitmentSummary.collectAsStateWithLifecycle()
    val loading by viewModel.partnerRecruitmentLoading.collectAsStateWithLifecycle()
    val error by viewModel.partnerRecruitmentError.collectAsStateWithLifecycle()

    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var groupBy by remember { mutableStateOf("month") }

    LaunchedEffect(Unit) {
        viewModel.loadPartnerRecruitmentSummary(groupBy = groupBy)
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("month" to "Theo tháng", "week" to "Theo tuần", "day" to "Theo ngày").forEach { (key, label) ->
                        FilterChip(
                            selected = groupBy == key,
                            onClick = {
                                groupBy = key
                                viewModel.loadPartnerRecruitmentSummary(
                                    fromDate = fromDate.ifBlank { null },
                                    toDate = toDate.ifBlank { null },
                                    projectId = selectedProjectId,
                                    groupBy = key
                                )
                            },
                            label = { Text(label) }
                        )
                    }
                }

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
                            viewModel.loadPartnerRecruitmentSummary(
                                fromDate = fromDate.ifBlank { null },
                                toDate = toDate.ifBlank { null },
                                projectId = nextId,
                                groupBy = groupBy
                            )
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
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = toDate,
                        onValueChange = { toDate = it.take(10) },
                        label = { Text("Đến ngày") },
                        placeholder = { Text("YYYY-MM-DD") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Button(
                    onClick = {
                        viewModel.loadPartnerRecruitmentSummary(
                            fromDate = fromDate.ifBlank { null },
                            toDate = toDate.ifBlank { null },
                            projectId = selectedProjectId,
                            groupBy = groupBy
                        )
                    },
                    enabled = !loading,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Áp dụng bộ lọc")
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
                    Text(
                        text = errMsg,
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        summary?.let { data ->
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .hrpCardSurface()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Tổng quan (${data.dateFrom.ifBlank { "—" }} → ${data.dateTo.ifBlank { "—" }})",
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
                                text = period.periodKey,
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
