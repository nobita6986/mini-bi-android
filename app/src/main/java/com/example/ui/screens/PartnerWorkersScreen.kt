package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DirectEntryContract
import com.example.data.PartnerFinanceContract
import com.example.data.PartnerWorkerItem
import com.example.ui.MiniBiViewModel
import com.example.ui.components.HrpDesignTokens
import com.example.ui.components.HrpInitialsAvatar
import com.example.ui.components.HrpStatusBadge
import com.example.ui.components.hrpCardSurface
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SemanticColors
import com.example.ui.theme.tabularNums
import kotlin.math.ceil

@Composable
fun PartnerWorkersScreen(viewModel: MiniBiViewModel) {
    val actor by viewModel.currentActor.collectAsStateWithLifecycle()
    val loginBusy by viewModel.loginBusy.collectAsStateWithLifecycle()
    val workersPage by viewModel.partnerWorkersPage.collectAsStateWithLifecycle()
    val loading by viewModel.partnerWorkersLoading.collectAsStateWithLifecycle()
    val error by viewModel.partnerWorkersError.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }
    var fromDate by remember { mutableStateOf("") }
    var toDate by remember { mutableStateOf("") }

    fun fetchPage(page: Int, proj: String? = selectedProjectId) {
        val fromIso = fromDate.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrDefault(raw)
        }
        val toIso = toDate.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            runCatching { DirectEntryContract.uiDateToIsoDate(raw) }.getOrDefault(raw)
        }
        viewModel.loadPartnerWorkers(
            page = page,
            pageSize = 20,
            search = searchQuery.trim().ifEmpty { null },
            projectId = proj,
            fromDate = fromIso,
            toDate = toIso
        )
    }

    LaunchedEffect(actor?.appUserId, loginBusy) {
        if (actor != null && !loginBusy && !loading) {
            fetchPage(page = 1)
        }
    }

    val projectOptions = remember(workersPage) {
        buildList {
            add(DropdownOptionItem("", "Tất cả dự án"))
            workersPage?.availableProjects?.forEach { proj ->
                add(DropdownOptionItem(proj.projectId, proj.projectName))
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .hrpCardSurface()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    label = { Text("Tìm theo tên hoặc mã NLĐ…") },
                    singleLine = true,
                    shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_workers_search")
                )

                if (projectOptions.size > 1) {
                    KeyedSelectDropdownField(
                        label = "Dự án",
                        selectedLabel = projectOptions.firstOrNull {
                            it.id == selectedProjectId.orEmpty()
                        }?.label ?: "Tất cả dự án",
                        placeholder = "Tất cả dự án",
                        options = projectOptions,
                        onSelect = { opt ->
                            val nextProj = opt.id.ifBlank { null }
                            selectedProjectId = nextProj
                            fetchPage(page = 1, proj = nextProj)
                        },
                        testTag = "partner_workers_project_dropdown"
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            searchQuery = ""
                            selectedProjectId = null
                            fromDate = ""
                            toDate = ""
                            viewModel.loadPartnerWorkers(page = 1, pageSize = 20)
                        },
                        enabled = !loading,
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Xóa lọc")
                    }
                    Button(
                        onClick = { fetchPage(page = 1) },
                        enabled = !loading,
                        shape = RoundedCornerShape(HrpDesignTokens.RadiusMD),
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("partner_workers_search_button")
                    ) {
                        Text("Tìm kiếm")
                    }
                }

                if (loading && workersPage != null) {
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

        if (loading && workersPage == null) {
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
                            onClick = { fetchPage(page = workersPage?.page ?: 1) },
                            enabled = !loading,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Thử lại", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        workersPage?.let { pageData ->
            val totalPages = ceil(pageData.total.toDouble() / pageData.pageSize.toDouble())
                .toInt()
                .coerceAtLeast(1)

            item {
                Text(
                    text = "Tổng: ${pageData.total} NLĐ · Trang ${pageData.page}/$totalPages",
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }

            if (pageData.items.isEmpty() && !loading) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .hrpCardSurface()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Không có người lao động phù hợp",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                    }
                }
            } else {
                items(pageData.items, key = { it.entryId.ifBlank { it.employeeCode } }) { item ->
                    PartnerWorkerRowCard(item = item)
                }

                if (totalPages > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { fetchPage(page = (pageData.page - 1).coerceAtLeast(1)) },
                                enabled = !loading && pageData.page > 1
                            ) {
                                Text("Trang trước")
                            }
                            Text(
                                text = "${pageData.page} / $totalPages",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                fontWeight = FontWeight.SemiBold
                            )
                            OutlinedButton(
                                onClick = { fetchPage(page = pageData.page + 1) },
                                enabled = !loading && pageData.page < totalPages
                            ) {
                                Text("Trang sau")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerWorkerRowCard(item: PartnerWorkerItem) {
    val displayTitle = item.fullName?.takeIf { it.isNotBlank() }
        ?: item.employeeCode.ifBlank { "Chưa rõ tên" }
    val statusCode = item.employmentStatus.trim().uppercase()
    val statusLabel = when (statusCode) {
        "ON" -> "Đang làm"
        "OFF" -> "Đã nghỉ"
        "UNCONFIRMED" -> "Chưa xác nhận"
        else -> item.employmentStatus.ifBlank { "—" }
    }
    val (statusBg, statusFg) = when (statusCode) {
        "ON" -> SemanticColors.SuccessBg to SemanticColors.SuccessText
        "OFF" -> SemanticColors.ErrorBg to SemanticColors.ErrorText
        else -> SemanticColors.WarningBg to SemanticColors.WarningText
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .hrpCardSurface()
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HrpInitialsAvatar(fullName = displayTitle, size = 40.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = displayTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.employeeCode.isNotBlank()) {
                Text(
                    text = item.employeeCode,
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    fontFamily = JetBrainsMono,
                    color = SemanticColors.TextSecondary
                )
            }
            Text(
                text = listOfNotNull(
                    item.projectName.takeIf { it.isNotBlank() },
                    item.firstWorkDate.takeIf { it.isNotBlank() }?.let { "Vào: ${PartnerFinanceContract.formatDateVi(it)}" }
                ).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        HrpStatusBadge(
            text = statusLabel,
            containerColor = statusBg,
            contentColor = statusFg
        )
    }
}
